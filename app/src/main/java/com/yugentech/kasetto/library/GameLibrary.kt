package com.yugentech.kasetto.library

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.util.Log
import android.widget.Toast
import androidx.core.net.toUri
import com.yugentech.kasetto.GameActivity
import com.yugentech.kasetto.GameSystem
import com.yugentech.kasetto.RomLibrary
import com.yugentech.kasetto.game.GameLaunch
import com.yugentech.kasetto.game.STATE_SLOTS
import java.io.File
import java.io.InputStream
import java.util.UUID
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

    private val _sessions = MutableStateFlow<List<PlaySession>>(emptyList())

    /** Time played, a session per stretch of play, oldest first, kept for a year. */
    val sessions: StateFlow<List<PlaySession>> = _sessions.asStateFlow()

    private val _hiddenGames = MutableStateFlow<List<Game>>(emptyList())

    /** Folder games the player took out of the library, to bring back from Settings. */
    val hiddenGames: StateFlow<List<Game>> = _hiddenGames.asStateFlow()

    private val _incoming = MutableStateFlow<Uri?>(null)

    /** A game opened from another app (a file manager), waiting for the library screen to add it. */
    val incoming: StateFlow<Uri?> = _incoming.asStateFlow()

    fun openFrom(uri: Uri) {
        _incoming.value = uri
    }

    fun takeIncoming(): Uri? = _incoming.value.also { _incoming.value = null }

    /** Credits [durationMs] of play to [gameId]. Short blips (opening and leaving) don't count. */
    fun recordPlay(gameId: String, durationMs: Long) {
        if (durationMs < MIN_SESSION_MS) return
        scope.launch {
            mutex.withLock {
                val now = System.currentTimeMillis()
                _sessions.update { list ->
                    (list + PlaySession(gameId, now, durationMs)).filter {
                        now - it.endedAt < SESSION_KEEP_MS
                    }
                }
                save()
            }
        }
    }

    // What the library remembers per game, beyond what the file system tells it
    private data class Meta(
        val favorite: Boolean,
        val lastPlayedAt: Long?,
        val addedAt: Long,
        /** The player's own name for it, over the file's. */
        val title: String? = null,
        /** The player's own cover: a file name in [coversDir]. */
        val cover: String? = null,
    )

    private val meta = mutableMapOf<String, Meta>()
    private val hidden = mutableSetOf<String>()
    // Games found in folders, by folder, from the last scan
    private val scanned = mutableMapOf<String, List<Game>>()

    // What's inside zips and .bin files in app storage, by path and modification time
    private val localContents = mutableMapOf<String, Pair<String?, GameSystem>?>()
    private val pending = mutableMapOf<String, Pending>()

    // Below every field above: loading starts on another thread straight away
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
                    // A .cue or .m3u is useless without the files next to it: add the folder
                    if (DiscGames.isCueSheet(name) || DiscGames.isPlaylist(name)) {
                        return@runCatching ImportResult.Unsupported(name)
                    }
                    val playable =
                        if (Archives.isArchive(name)) {
                            Archives.gameIn { context.contentResolver.openInputStream(uri) } != null
                        } else {
                            GameSystem.ofName(name) != null ||
                                RomSniffer.system(name, -1) { context.contentResolver.openInputStream(uri) } != null
                        }
                    if (!playable) return@runCatching ImportResult.Unsupported(name)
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
                // A hidden game keeps its name, cover and history for when it's brought back
                if (game.source is GameSource.Local) meta.remove(game.id)?.cover?.let { File(coversDir, it).delete() }
                save()
            }
            publish()
        }
    }

    /** Puts a hidden game back in the library. */
    fun unhide(game: Game) {
        scope.launch {
            mutex.withLock {
                hidden -= game.id
                save()
            }
            publish()
        }
    }

    /** Names [game] what the player likes; blank goes back to the name from its file. */
    fun rename(game: Game, title: String) = updateMeta(game) { it.copy(title = title.trim().ifEmpty { null }) }

    /** Copies [image] in as the game's cover, or with null goes back to its box art. */
    suspend fun setCover(game: Game, image: Uri?): Boolean =
        withContext(Dispatchers.IO) {
            val saved =
                image?.let { uri ->
                    // A new name each time, so the image cache doesn't show the old one
                    val target = File(coversDir, "${UUID.randomUUID()}.img")
                    runCatching {
                            context.contentResolver.openInputStream(uri).use { input ->
                                requireNotNull(input) { "Couldn't open $uri" }
                                target.outputStream().use { input.copyTo(it) }
                            }
                            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeFile(target.path, bounds)
                            check(bounds.outWidth > 0) { "Not an image" }
                            target.name
                        }
                        .onFailure {
                            target.delete()
                            Log.e(TAG, "Couldn't use that cover", it)
                        }
                        .getOrNull() ?: return@withContext false
                }
            mutex.withLock {
                val current = meta[game.id] ?: Meta(false, null, game.addedAt)
                current.cover?.let { File(coversDir, it).delete() }
                meta[game.id] = current.copy(cover = saved)
                save()
            }
            publish()
            true
        }

    private fun updateMeta(game: Game, change: (Meta) -> Meta) {
        scope.launch {
            mutex.withLock {
                meta[game.id] = change(meta[game.id] ?: Meta(false, null, game.addedAt))
                save()
            }
            publish()
        }
    }

    private val coversDir: File
        get() = File(context.filesDir, "covers").apply { mkdirs() }

    /** What the game's saves, states and cheats are named after. */
    suspend fun saveNameOf(game: Game): String =
        withContext(Dispatchers.IO) {
            val name = game.fileName
            when {
                !game.system.usesDiscs -> File(game.archiveEntry ?: name).nameWithoutExtension
                DiscGames.isPlaylist(name) ->
                    runCatching { siblingsOf(game.source)[name]?.let { playlistSaveName(name, readText(it)) } }
                        .getOrNull() ?: DiscGames.groupName(name)
                DiscGames.discNumber(name) != null -> DiscGames.groupName(name)
                else -> name.substringBeforeLast('.')
            }
        }

    /** Named after the discs, so the game keeps the same saves opened from its playlist or a disc. */
    private fun playlistSaveName(fileName: String, text: String): String =
        DiscGames.playlistEntries(text).firstOrNull()?.let { DiscGames.groupName(File(it).name) }
            ?: DiscGames.groupName(fileName)

    /** The game's save states, newest first. */
    suspend fun savePoints(game: Game): List<SavePoint> {
        val name = saveNameOf(game)
        return withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "states/${game.system.name}")
            (1..STATE_SLOTS)
                .mapNotNull { slot ->
                    val state = File(dir, "$name.state$slot").takeIf { it.exists() } ?: return@mapNotNull null
                    SavePoint(slot, state.lastModified(), File(dir, "$name.state$slot.webp").takeIf { it.exists() })
                }
                .sortedByDescending { it.savedAt }
        }
    }

    /** The game as it looked when it was last paused, or null if it never has been. */
    suspend fun lastScreen(game: Game): File? {
        val name = saveNameOf(game)
        return withContext(Dispatchers.IO) {
            File(context.filesDir, "states/${game.system.name}/$name.screen.webp").takeIf { it.exists() }
        }
    }

    /** Deletes the game's in-game save and save states. True if there was anything to delete. */
    suspend fun deleteSaves(game: Game): Boolean {
        val name = saveNameOf(game)
        return withContext(Dispatchers.IO) {
            val saves = File(context.filesDir, "saves/${game.system.name}/$name.srm")
            val states =
                File(context.filesDir, "states/${game.system.name}").listFiles().orEmpty().filter {
                    it.name.startsWith("$name.state") || it.name == "$name.auto.state"
                }
            File(context.filesDir, "states/${game.system.name}/$name.screen.webp").delete()
            (states + saves).map { it.delete() }.any { it }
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
     * Starts [game] and records it as last played. Cartridge games from folders are copied to the
     * cache first, because those cores load from a real file path; disc games are read in place.
     */
    fun play(context: Context, game: Game, slot: Int? = null) {
        scope.launch {
            val launch =
                runCatching {
                        check(
                            !game.fileName.endsWith(".fds", ignoreCase = true) &&
                                game.archiveEntry?.endsWith(".fds", ignoreCase = true) != true ||
                                BiosFiles(this@GameLibrary.context).has(Bios.FAMICOM_DISK)
                        ) {
                            "Famicom Disk games need disksys.rom. Add it in Settings, under BIOS files"
                        }
                        if (game.system.usesDiscs) discLaunch(game)
                        else
                            checkNotNull(GameLaunch.forFile(fileToPlay(game), game.system)) {
                                "Kasetto doesn't know which console it's for"
                            }
                    }
                    .onFailure { error ->
                        Log.e(TAG, "Couldn't open ${game.fileName}", error)
                        // Say why when we know, e.g. a disc's track missing from the folder
                        val reason =
                            error.message?.takeIf {
                                error is IllegalStateException || error is IllegalArgumentException
                            }
                        val message =
                            if (reason != null) "Couldn't open ${game.title}. $reason."
                            else "Couldn't open ${game.title}."
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        }
                    }
                    .getOrNull() ?: return@launch
            mutex.withLock {
                val current = meta[game.id] ?: Meta(false, null, game.addedAt)
                meta[game.id] = current.copy(lastPlayedAt = System.currentTimeMillis())
                save()
            }
            publish()
            withContext(Dispatchers.Main) {
                context.startActivity(
                    GameActivity.intent(context, launch.forGame(game.id, slot)).apply {
                        if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }

    /**
     * A real file the core can load: the game itself when it's in app storage, otherwise a copy in
     * the cache (a folder game, or the game unpacked from its zip).
     */
    private fun fileToPlay(game: Game): File {
        val source = game.source
        val entry = game.archiveEntry
        if (entry == null && source is GameSource.Local) return source.file
        val open: () -> InputStream? =
            when (source) {
                is GameSource.Local -> { -> source.file.inputStream() }
                is GameSource.Document -> { -> context.contentResolver.openInputStream(source.uri) }
            }

        // Named after the game file itself, so saves and states match however it's opened
        val name = File(entry ?: game.fileName).name
        val dir = playingDir()
        // Only the game being played is kept
        dir.listFiles()?.filter { it.name != name }?.forEach { it.delete() }
        val target = File(dir, name)
        if (entry != null) {
            Archives.extract(open, entry, target)
        } else {
            open().use { input ->
                requireNotNull(input) { "Could not open ${game.fileName}" }
                target.outputStream().use { input.copyTo(it) }
            }
        }
        return target
    }

    /**
     * A disc game: the file to load plus every file it refers to, read in place. Separate discs
     * ("(Disc 1)", "(Disc 2)") without a playlist get one made for them, so the menu can swap
     * discs.
     */
    private fun discLaunch(game: Game): GameLaunch {
        val siblings = siblingsOf(game.source)
        val files = linkedMapOf<String, Uri>()

        fun addDisc(name: String) {
            val uri = siblings[name] ?: error("$name is missing from the folder")
            files[name] = uri
            if (DiscGames.isCueSheet(name)) {
                DiscGames.cueTracks(readText(uri)).forEach { track ->
                    files[track] = siblings[track] ?: error("$track (a track of $name) is missing")
                }
            }
        }

        val saveName: String
        val main = game.fileName
        when {
            DiscGames.isPlaylist(main) -> {
                val playlist = siblings[main] ?: error("$main is missing")
                files[main] = playlist
                val text = readText(playlist)
                DiscGames.playlistEntries(text).forEach(::addDisc)
                saveName = playlistSaveName(main, text)
            }
            DiscGames.discNumber(main) != null -> {
                val group = DiscGames.groupName(main)
                val discs =
                    siblings.keys
                        .filter {
                            GameSystem.ofName(it) == game.system &&
                                !DiscGames.isPlaylist(it) &&
                                DiscGames.discNumber(it) != null &&
                                DiscGames.groupName(it) == group
                        }
                        .sortedBy { DiscGames.discNumber(it) }
                if (discs.size > 1) {
                    val playlist = File(playingDir(), "$group.m3u")
                    playlist.writeText(discs.joinToString(separator = "\n", postfix = "\n"))
                    files[playlist.name] = Uri.fromFile(playlist)
                    discs.forEach(::addDisc)
                } else {
                    addDisc(main)
                }
                saveName = group
            }
            else -> {
                addDisc(main)
                saveName = main.substringBeforeLast('.')
            }
        }
        return GameLaunch.forFiles(game.system, saveName, files.toList())
    }

    /** Every file next to the game, by name. */
    private fun siblingsOf(source: GameSource): Map<String, Uri> =
        when (source) {
            is GameSource.Local ->
                source.file.parentFile
                    ?.listFiles()
                    .orEmpty()
                    .filter { it.isFile }
                    .associate { it.name to Uri.fromFile(it) }
            is GameSource.Document -> {
                val listed =
                    source.parentId?.let { parentId ->
                        val children =
                            DocumentsContract.buildChildDocumentsUriUsingTree(
                                source.folderUri,
                                parentId,
                            )
                        val columns =
                            arrayOf(
                                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                            )
                        context.contentResolver.query(children, columns, null, null, null)?.use {
                            cursor ->
                            val found = mutableMapOf<String, Uri>()
                            while (cursor.moveToNext()) {
                                val name = cursor.getString(1) ?: continue
                                found[name] =
                                    DocumentsContract.buildDocumentUriUsingTree(
                                        source.folderUri,
                                        cursor.getString(0),
                                    )
                            }
                            found
                        }
                    }
                listed
                    ?: mapOf(
                        (displayName(source.uri) ?: source.uri.lastPathSegment.orEmpty()) to
                            source.uri
                    )
            }
        }

    private fun readText(uri: Uri): String =
        if (uri.scheme == "file") {
            File(requireNotNull(uri.path)).readText()
        } else {
            requireNotNull(context.contentResolver.openInputStream(uri)) { "Couldn't open $uri" }
                .bufferedReader()
                .use { it.readText() }
        }

    private fun playingDir() = File(context.cacheDir, "playing").apply { mkdirs() }

    // endregion

    // region Scanning

    /** Looks through every folder again for added or removed games. */
    fun rescan() {
        scope.launch {
            _isScanning.value = true
            try {
                val (folders, known) =
                    mutex.withLock {
                        _folders.value to
                            scanned.values.flatten().associateBy { it.id }
                    }
                val results = folders.associate { it.uri.toString() to scanFolder(it.uri, known) }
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

    /** [known]: games from the last scan, by id, so zips and .bin files aren't opened again. */
    private fun scanFolder(treeUri: Uri, known: Map<String, Game>): List<Game> {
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
                DocumentsContract.Document.COLUMN_SIZE,
            )
        while (pending.isNotEmpty()) {
            val parentId = pending.removeFirst()
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
            runCatching {
                    context.contentResolver.query(children, columns, null, null, null)?.use {
                        cursor ->
                        val names = buildList { while (cursor.moveToNext()) cursor.getString(1)?.let(::add) }
                        // Next to a .cue, a .bin is one of its tracks: don't open them to look
                        val hasDiscs = names.any(DiscGames::isCueSheet)
                        cursor.moveToPosition(-1)
                        while (cursor.moveToNext()) {
                            val id = cursor.getString(0)
                            val name = cursor.getString(1) ?: continue
                            val mime = cursor.getString(2)
                            if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                                pending += id
                                continue
                            }
                            val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                            if (Bios.ofName(name) != null) {
                                importBios(name, uri)
                                continue
                            }
                            val seen = known[uri.toString()]
                            val open = { context.contentResolver.openInputStream(uri) }
                            val (entry, system) =
                                when {
                                    seen != null -> seen.archiveEntry to seen.system
                                    Archives.isArchive(name) -> Archives.gameIn(open) ?: continue
                                    RomSniffer.isAmbiguous(name) -> {
                                        if (hasDiscs) continue
                                        val size = if (cursor.isNull(3)) -1 else cursor.getLong(3)
                                        null to (RomSniffer.system(name, size, open) ?: continue)
                                    }
                                    else -> null to (GameSystem.ofName(name) ?: continue)
                                }
                            val source = GameSource.Document(uri, treeUri, parentId)
                            found += game(uri.toString(), name, system, source, entry)
                        }
                    }
                }
                .onFailure { Log.w(TAG, "Couldn't read part of $treeUri", it) }
        }
        return found
    }

    /** Copies a BIOS file (e.g. the PlayStation's scph5501.bin) to where the cores look, once. */
    private fun importBios(fileName: String, uri: Uri) {
        val target = File(RomLibrary.systemDir(context), fileName.lowercase())
        if (target.exists()) return
        runCatching {
                context.contentResolver.openInputStream(uri).use { input ->
                    requireNotNull(input) { "Couldn't open $fileName" }
                    target.outputStream().use { input.copyTo(it) }
                }
                Log.i(TAG, "Found BIOS $fileName")
            }
            .onFailure {
                target.delete()
                Log.w(TAG, "Couldn't copy BIOS $fileName", it)
            }
    }

    // endregion

    // region State

    private fun touch(id: String) {
        if (id !in meta) meta[id] = Meta(false, null, System.currentTimeMillis())
    }

    private fun game(
        id: String,
        fileName: String,
        system: GameSystem,
        source: GameSource,
        archiveEntry: String? = null,
    ): Game {
        val m = meta[id]
        return Game(
            id = id,
            title = m?.title ?: GameNames.title(fileName),
            fileName = fileName,
            system = system,
            source = source,
            cover =
                m?.cover?.let { Uri.fromFile(File(coversDir, it)).toString() }
                    ?: GameNames.coverUrl(system, archiveEntry?.let { File(it).name } ?: fileName),
            isFavorite = m?.favorite ?: false,
            lastPlayedAt = m?.lastPlayedAt,
            addedAt = m?.addedAt ?: System.currentTimeMillis(),
            archiveEntry = archiveEntry,
            hasCustomCover = m?.cover != null,
        )
    }

    /** The games copied into the app, as they are on disk now. Call with the mutex held. */
    private fun localGames(): List<Game> =
        romsDir(context).listFiles().orEmpty().mapNotNull { file ->
            val (entry, system) =
                if (Archives.isArchive(file.name) || RomSniffer.isAmbiguous(file.name)) {
                    localContents.getOrPut("${file.path}:${file.lastModified()}") {
                        if (Archives.isArchive(file.name)) Archives.gameIn { file.inputStream() }
                        else RomSniffer.system(file.name, file.length()) { file.inputStream() }?.let { null to it }
                    } ?: return@mapNotNull null
                } else {
                    null to (GameSystem.ofName(file.name) ?: return@mapNotNull null)
                }
            game(file.absolutePath, file.name, system, GameSource.Local(file), entry)
        }

    private suspend fun publish() {
        val list =
            mutex.withLock {
                // A restored game's favourite, history and so on, once it turns up here
                if (pending.isNotEmpty() && adopt(localGames() + scanned.values.flatten())) save()
                val local = localGames().onEach { touch(it.id) }
                val fromFolders =
                    scanned.values.flatten().map {
                        game(it.id, it.fileName, it.system, it.source, it.archiveEntry)
                    }
                _hiddenGames.value = fromFolders.filter { it.id in hidden }.distinctBy { it.id }.sortedBy { it.title.lowercase() }
                DiscGames.collapse((local + fromFolders).filterNot { it.id in hidden }) { game ->
                        when (val source = game.source) {
                            is GameSource.Local -> source.file.parent.orEmpty()
                            is GameSource.Document ->
                                source.parentId ?: source.folderUri.toString()
                        }
                    }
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
                                title = g.optString("title").ifEmpty { null },
                                cover = g.optString("cover").ifEmpty { null },
                            )
                    }
                }
                json.optJSONArray("sessions")?.let { array ->
                    _sessions.value =
                        (0 until array.length()).mapNotNull { i ->
                            val s = array.optJSONObject(i) ?: return@mapNotNull null
                            PlaySession(s.getString("id"), s.getLong("at"), s.getLong("ms"))
                        }
                }
                json.optJSONArray("hidden")?.let { array ->
                    (0 until array.length()).forEach { hidden += array.getString(it) }
                }
                json.optJSONObject("pending")?.let { waiting ->
                    waiting.keys().forEach { key -> pending[key] = pendingFrom(waiting.getJSONObject(key)) }
                }
                // Folder contents from the last scan, so the library shows at once on launch
                json.optJSONObject("scanned")?.let { folders ->
                    folders.keys().forEach { folderUri ->
                        val array = folders.getJSONArray(folderUri)
                        scanned[folderUri] =
                            (0 until array.length()).mapNotNull { i ->
                                val saved = array.getJSONObject(i)
                                val name = saved.getString("name")
                                val inside = saved.optString("entry").ifEmpty { null }
                                val system =
                                    saved.optString("system").let { s -> GameSystem.entries.firstOrNull { it.name == s } }
                                        ?: GameSystem.ofName(inside ?: name)
                                        ?: return@mapNotNull null
                                val uri = saved.getString("uri").toUri()
                                val parentId = saved.optString("parent").ifEmpty { null }
                                val source = GameSource.Document(uri, folderUri.toUri(), parentId)
                                game(uri.toString(), name, system, source, inside)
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
                                    .put("addedAt", m.addedAt)
                                    .put("title", m.title.orEmpty())
                                    .put("cover", m.cover.orEmpty()),
                            )
                        }
                    },
                )
                put("hidden", JSONArray(hidden.toList()))
                put(
                    "pending",
                    JSONObject().apply { pending.forEach { (key, p) -> put(key, pendingJson(p.meta, p.hidden)) } },
                )
                put(
                    "sessions",
                    JSONArray().apply {
                        _sessions.value.forEach {
                            put(
                                JSONObject()
                                    .put("id", it.gameId)
                                    .put("at", it.endedAt)
                                    .put("ms", it.durationMs)
                            )
                        }
                    },
                )
                put(
                    "scanned",
                    JSONObject().apply {
                        scanned.forEach { (folder, games) ->
                            put(
                                folder,
                                JSONArray().apply {
                                    games.forEach {
                                        put(
                                            JSONObject()
                                                .put("uri", it.id)
                                                .put("name", it.fileName)
                                                .put("system", it.system.name)
                                                .put("entry", it.archiveEntry ?: "")
                                                .put(
                                                    "parent",
                                                    (it.source as? GameSource.Document)?.parentId
                                                        ?: "",
                                                )
                                        )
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

    // region Backup

    // What a restored backup remembers about games not on this device yet, by [portableKey]:
    // applied when the game turns up (its folder is added, say)
    private data class Pending(val meta: Meta, val hidden: Boolean)

    /**
     * A game's name on any device: its console and file name. Ids don't travel (a folder game's
     * id is a content URI only this device can open), but the same file in the same console's
     * library is the same game.
     */
    private fun portableKey(game: Game) = "${game.system.name}/${game.fileName}"

    private fun pendingJson(m: Meta, isHidden: Boolean) =
        JSONObject()
            .put("favorite", m.favorite)
            .put("lastPlayedAt", m.lastPlayedAt ?: 0L)
            .put("addedAt", m.addedAt)
            .put("title", m.title.orEmpty())
            .put("cover", m.cover.orEmpty())
            .put("hidden", isHidden)

    private fun pendingFrom(json: JSONObject) =
        Pending(
            Meta(
                favorite = json.optBoolean("favorite"),
                lastPlayedAt = json.optLong("lastPlayedAt", 0L).takeIf { it > 0 },
                addedAt = json.optLong("addedAt", System.currentTimeMillis()),
                title = json.optString("title").ifEmpty { null },
                cover = json.optString("cover").ifEmpty { null },
            ),
            json.optBoolean("hidden"),
        )

    /**
     * Gives [games] whatever a restore left waiting for them, and moves their play sessions over.
     * True if any were matched. Call with the mutex held.
     */
    private fun adopt(games: List<Game>): Boolean {
        var any = false
        games.forEach { game ->
            val key = portableKey(game)
            val waiting = pending.remove(key) ?: return@forEach
            meta[game.id] = waiting.meta
            if (waiting.hidden) hidden += game.id else hidden -= game.id
            _sessions.update { list ->
                list.map { if (it.gameId == PENDING_PREFIX + key) it.copy(gameId = game.id) else it }
            }
            any = true
        }
        return any
    }

    /**
     * Everything the library remembers, keyed by console and file name so another device can match
     * it: favourites, when each game was added and last played, hidden games, play sessions, and
     * the names of the folders (their access can't move, so they're added again there).
     */
    suspend fun exportState(): JSONObject =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val known = (localGames() + scanned.values.flatten() + _games.value).associateBy { it.id }
                fun keyOf(id: String): String? =
                    known[id]?.let(::portableKey) ?: id.removePrefix(PENDING_PREFIX).takeIf { id.startsWith(PENDING_PREFIX) }

                JSONObject()
                    .put(
                        "games",
                        JSONObject().apply {
                            // Still waiting from an earlier restore: pass them on too
                            pending.forEach { (key, p) -> put(key, pendingJson(p.meta, p.hidden)) }
                            meta.forEach { (id, m) -> keyOf(id)?.let { put(it, pendingJson(m, id in hidden)) } }
                        },
                    )
                    .put(
                        "sessions",
                        JSONArray().apply {
                            _sessions.value.forEach { s ->
                                val key = keyOf(s.gameId) ?: return@forEach
                                put(JSONObject().put("key", key).put("at", s.endedAt).put("ms", s.durationMs))
                            }
                        },
                    )
                    .put("folders", JSONArray(_folders.value.map { it.name }))
            }
        }

    /** What a restore brought in, for telling the player. */
    data class RestoreSummary(val matched: Int, val waiting: Int, val folders: List<String>)

    /**
     * Merges a backup's library state (from [exportState]) into this one. The backup wins for games
     * it knows; nothing here is removed. Games not on this device yet keep their state waiting for
     * them. Restore the backup's game files first, so the ones it carries are matched at once.
     */
    suspend fun restoreState(json: JSONObject): RestoreSummary {
        val summary =
            withContext(Dispatchers.IO) {
                mutex.withLock {
                    val here = (localGames() + scanned.values.flatten()).associateBy(::portableKey)
                    var matched = 0
                    json.optJSONObject("games")?.let { games ->
                        games.keys().forEach { key ->
                            val restored = pendingFrom(games.getJSONObject(key))
                            val id = here[key]?.id
                            if (id != null) {
                                meta[id] = restored.meta
                                if (restored.hidden) hidden += id else hidden -= id
                                matched++
                            } else {
                                pending[key] = restored
                            }
                        }
                    }
                    json.optJSONArray("sessions")?.let { array ->
                        val incoming =
                            (0 until array.length()).mapNotNull { i ->
                                val s = array.optJSONObject(i) ?: return@mapNotNull null
                                val key = s.optString("key").ifEmpty { return@mapNotNull null }
                                PlaySession(here[key]?.id ?: (PENDING_PREFIX + key), s.getLong("at"), s.getLong("ms"))
                            }
                        // The same session twice (restoring one backup twice) counts once
                        _sessions.update { list ->
                            (list + incoming).distinctBy { it.gameId to it.endedAt }.sortedBy { it.endedAt }
                        }
                    }
                    save()
                    val folders =
                        json.optJSONArray("folders")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty()
                    RestoreSummary(matched, pending.size, folders.filter { name -> _folders.value.none { it.name == name } })
                }
            }
        publish()
        rescan()
        return summary
    }

    // endregion

    companion object {
        /** A session's game id while its game waits to be matched after a restore. */
        private const val PENDING_PREFIX = "pending:"

        private const val TAG = "KasettoLibrary"
        private const val MIN_SESSION_MS = 15_000L
        private const val SESSION_KEEP_MS = 366L * 24 * 60 * 60 * 1000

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
