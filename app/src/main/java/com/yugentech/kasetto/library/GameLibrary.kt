package com.yugentech.kasetto.library

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.net.toUri
import com.yugentech.kasetto.GameActivity
import com.yugentech.kasetto.GameSystem
import com.yugentech.kasetto.RomLibrary
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * The game library: games added one by one (copied into the app) plus every game in the folders
 * the user picked (read in place). Everything the UI shows comes from [games].
 *
 * Get it with [GameLibrary.get].
 */
class GameLibrary private constructor(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val store = File(context.filesDir, "library.json")

    private val _games = MutableStateFlow<List<Game>>(emptyList())
    private val _folders = MutableStateFlow<List<LibraryFolder>>(emptyList())
    private val _isScanning = MutableStateFlow(false)

    /** The whole library, sorted by title. */
    val games: StateFlow<List<Game>> = _games.asStateFlow()

    val folders: StateFlow<List<LibraryFolder>> = _folders.asStateFlow()

    /** True while folders are being scanned. */
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    // What the library remembers per game, beyond what the file system tells it
    private data class Meta(val favorite: Boolean, val lastPlayedAt: Long?, val addedAt: Long)

    private val meta = mutableMapOf<String, Meta>()
    private val hidden = mutableSetOf<String>()
    // Games found in folders, by folder, from the last scan
    private val scanned = mutableMapOf<String, List<Game>>()

    init {
        scope.launch {
            mutex.withLock { load() }
            publish()
            rescan()
        }
    }

    // region Adding and removing

    sealed interface ImportResult {
        data class Added(val game: Game) : ImportResult

        data class Unsupported(val fileName: String) : ImportResult

        data class Failed(val error: Throwable) : ImportResult
    }

    /** Copies one picked file into the app and adds it. */
    suspend fun import(uri: Uri): ImportResult =
        withContext(Dispatchers.IO) {
            runCatching {
                    val name = displayName(uri) ?: uri.lastPathSegment ?: "game"
                    if (GameSystem.ofName(name) == null) {
                        return@runCatching ImportResult.Unsupported(name)
                    }
                    val target = File(romsDir(context), File(name).name)
                    context.contentResolver.openInputStream(uri).use { input ->
                        requireNotNull(input) { "Could not open $name" }
                        target.outputStream().use { input.copyTo(it) }
                    }
                    mutex.withLock {
                        hidden -= target.absolutePath
                        touch(target.absolutePath)
                        save()
                    }
                    publish()
                    val added = games.value.firstOrNull { it.id == target.absolutePath }
                    if (added != null) ImportResult.Added(added)
                    else ImportResult.Failed(IllegalStateException("$name wasn't added"))
                }
                .getOrElse { ImportResult.Failed(it) }
        }

    /**
     * Adds a folder picked with ACTION_OPEN_DOCUMENT_TREE and scans it. Keeps read access across
     * restarts.
     */
    fun addFolder(treeUri: Uri) {
        context.contentResolver.takePersistableUriPermission(
            treeUri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
        scope.launch {
            mutex.withLock {
                if (_folders.value.none { it.uri == treeUri }) {
                    _folders.update { it + LibraryFolder(treeUri, folderName(treeUri)) }
                    save()
                }
            }
            rescan()
        }
    }

    fun removeFolder(folder: LibraryFolder) {
        scope.launch {
            mutex.withLock {
                _folders.update { list -> list.filterNot { it.uri == folder.uri } }
                scanned.remove(folder.uri.toString())
                runCatching {
                    context.contentResolver.releasePersistableUriPermission(
                        folder.uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
                save()
            }
            publish()
        }
    }

    /**
     * Takes a game out of the library. A game added on its own is deleted from the app's storage;
     * a game from a folder is only hidden (the file is the user's and stays where it is).
     */
    fun remove(game: Game) {
        scope.launch {
            mutex.withLock {
                when (val source = game.source) {
                    is GameSource.Local -> source.file.delete()
                    is GameSource.Document -> hidden += game.id
                }
                meta.remove(game.id)
                save()
            }
            publish()
        }
    }

    fun setFavorite(game: Game, favorite: Boolean) {
        scope.launch {
            mutex.withLock {
                val current = meta[game.id] ?: Meta(false, null, game.addedAt)
                meta[game.id] = current.copy(favorite = favorite)
                save()
            }
            publish()
        }
    }

    // endregion

    // region Playing

    /**
     * Starts [game] and records it as last played. Games from folders are copied to the cache
     * first, because the emulator cores load from a real file path.
     */
    fun play(context: Context, game: Game) {
        scope.launch {
            val file =
                when (val source = game.source) {
                    is GameSource.Local -> source.file
                    is GameSource.Document ->
                        runCatching { copyToCache(source.uri, game.fileName) }
                            .onFailure { Log.e(TAG, "Couldn't open ${game.fileName}", it) }
                            .getOrNull() ?: return@launch
                }
            mutex.withLock {
                val current = meta[game.id] ?: Meta(false, null, game.addedAt)
                meta[game.id] = current.copy(lastPlayedAt = System.currentTimeMillis())
                save()
            }
            publish()
            withContext(Dispatchers.Main) {
                context.startActivity(
                    GameActivity.intent(context, file).apply {
                        if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }

    private fun copyToCache(uri: Uri, fileName: String): File {
        val dir = File(context.cacheDir, "playing").apply { mkdirs() }
        // Only the game being played is kept
        dir.listFiles()?.filter { it.name != fileName }?.forEach { it.delete() }
        val target = File(dir, fileName)
        context.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "Could not open $fileName" }
            target.outputStream().use { input.copyTo(it) }
        }
        return target
    }

    // endregion

    // region Scanning

    /** Looks through every folder again for added or removed games. */
    fun rescan() {
        scope.launch {
            _isScanning.value = true
            try {
                val folders = mutex.withLock { _folders.value }
                val results = folders.associate { it.uri.toString() to scanFolder(it.uri) }
                mutex.withLock {
                    scanned.clear()
                    scanned.putAll(results)
                    results.values.flatten().forEach { touch(it.id) }
                    save()
                }
                publish()
            } finally {
                _isScanning.value = false
            }
        }
    }

    private fun scanFolder(treeUri: Uri): List<Game> {
        val found = mutableListOf<Game>()
        val rootId =
            runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
                ?: return found
        val pending = ArrayDeque(listOf(rootId))
        val columns =
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
            )
        while (pending.isNotEmpty()) {
            val parentId = pending.removeFirst()
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
            runCatching {
                    context.contentResolver.query(children, columns, null, null, null)?.use {
                        cursor ->
                        while (cursor.moveToNext()) {
                            val id = cursor.getString(0)
                            val name = cursor.getString(1) ?: continue
                            val mime = cursor.getString(2)
                            if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                                pending += id
                                continue
                            }
                            val system = GameSystem.ofName(name) ?: continue
                            val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                            found += game(uri.toString(), name, system, GameSource.Document(uri, treeUri))
                        }
                    }
                }
                .onFailure { Log.w(TAG, "Couldn't read part of $treeUri", it) }
        }
        return found
    }

    // endregion

    // region State

    private fun touch(id: String) {
        if (id !in meta) meta[id] = Meta(false, null, System.currentTimeMillis())
    }

    private fun game(id: String, fileName: String, system: GameSystem, source: GameSource): Game {
        val m = meta[id]
        return Game(
            id = id,
            title = GameNames.title(fileName),
            fileName = fileName,
            system = system,
            source = source,
            cover = GameNames.coverUrl(system, fileName),
            isFavorite = m?.favorite ?: false,
            lastPlayedAt = m?.lastPlayedAt,
            addedAt = m?.addedAt ?: System.currentTimeMillis(),
        )
    }

    private suspend fun publish() {
        val list =
            mutex.withLock {
                val local =
                    romsDir(context).listFiles().orEmpty().mapNotNull { file ->
                        val system = GameSystem.of(file) ?: return@mapNotNull null
                        touch(file.absolutePath)
                        game(file.absolutePath, file.name, system, GameSource.Local(file))
                    }
                val fromFolders =
                    scanned.values.flatten().map { game(it.id, it.fileName, it.system, it.source) }
                (local + fromFolders)
                    .filterNot { it.id in hidden }
                    .distinctBy { it.id }
                    .sortedBy { it.title.lowercase() }
            }
        _games.value = list
    }

    private fun load() {
        if (!store.exists()) return
        runCatching {
                val json = JSONObject(store.readText())
                json.optJSONArray("folders")?.let { array ->
                    _folders.value =
                        (0 until array.length()).map { i ->
                            val folder = array.getJSONObject(i)
                            LibraryFolder(folder.getString("uri").toUri(), folder.getString("name"))
                        }
                }
                json.optJSONObject("games")?.let { games ->
                    games.keys().forEach { id ->
                        val g = games.getJSONObject(id)
                        meta[id] =
                            Meta(
                                favorite = g.optBoolean("favorite"),
                                lastPlayedAt = g.optLong("lastPlayedAt", 0L).takeIf { it > 0 },
                                addedAt = g.optLong("addedAt", System.currentTimeMillis()),
                            )
                    }
                }
                json.optJSONArray("hidden")?.let { array ->
                    (0 until array.length()).forEach { hidden += array.getString(it) }
                }
                // Folder contents from the last scan, so the library shows at once on launch
                json.optJSONObject("scanned")?.let { folders ->
                    folders.keys().forEach { folderUri ->
                        val array = folders.getJSONArray(folderUri)
                        scanned[folderUri] =
                            (0 until array.length()).mapNotNull { i ->
                                val entry = array.getJSONObject(i)
                                val name = entry.getString("name")
                                val system = GameSystem.ofName(name) ?: return@mapNotNull null
                                val uri = entry.getString("uri").toUri()
                                game(uri.toString(), name, system, GameSource.Document(uri, folderUri.toUri()))
                            }
                    }
                }
            }
            .onFailure { Log.e(TAG, "Couldn't read the library, starting fresh", it) }
    }

    private fun save() {
        val json =
            JSONObject().apply {
                put(
                    "folders",
                    JSONArray().apply {
                        _folders.value.forEach {
                            put(JSONObject().put("uri", it.uri.toString()).put("name", it.name))
                        }
                    },
                )
                put(
                    "games",
                    JSONObject().apply {
                        meta.forEach { (id, m) ->
                            put(
                                id,
                                JSONObject()
                                    .put("favorite", m.favorite)
                                    .put("lastPlayedAt", m.lastPlayedAt ?: 0L)
                                    .put("addedAt", m.addedAt),
                            )
                        }
                    },
                )
                put("hidden", JSONArray(hidden.toList()))
                put(
                    "scanned",
                    JSONObject().apply {
                        scanned.forEach { (folder, games) ->
                            put(
                                folder,
                                JSONArray().apply {
                                    games.forEach {
                                        put(JSONObject().put("uri", it.id).put("name", it.fileName))
                                    }
                                },
                            )
                        }
                    },
                )
            }
        // Write then rename, so a crash mid-write can't corrupt the library
        val temp = File(store.parentFile, "library.json.tmp")
        temp.writeText(json.toString())
        temp.renameTo(store)
    }

    private fun displayName(uri: Uri): String? =
        context.contentResolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }

    private fun folderName(treeUri: Uri): String =
        runCatching {
                DocumentsContract.getTreeDocumentId(treeUri).substringAfterLast(':').substringAfterLast('/')
            }
            .getOrNull()
            ?.ifEmpty { null } ?: "Folder"

    // endregion

    companion object {
        private const val TAG = "KasettoLibrary"

        @Volatile private var instance: GameLibrary? = null

        fun get(context: Context): GameLibrary =
            instance
                ?: synchronized(this) {
                    instance ?: GameLibrary(context.applicationContext).also { instance = it }
                }

        /** Where games added one at a time are copied. */
        private fun romsDir(context: Context): File = RomLibrary.romsDir(context)
    }
}
