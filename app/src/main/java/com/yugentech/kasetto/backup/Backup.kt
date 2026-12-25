package com.yugentech.kasetto.backup

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.yugentech.kasetto.library.GameLibrary
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Everything Kasetto keeps, in one zip the player can carry to another device:
 * - `library.json`: favourites, play history and hidden games, by console and file name
 * - `files/`: saves, save states, BIOS files, cheats and covers, and (if asked) the games copied into the app
 * - `prefs/` and `datastore/`: per-game options, controller mappings, the look and settings
 *
 * The game files in the player's own folders aren't in it (they're theirs, and can be huge):
 * on the new device they add the folders again, and each game's history finds it.
 */
class Backup(
    private val context: Context,
    private val library: GameLibrary,
    private val dataStores: Map<String, DataStore<Preferences>>,
) {

    /** What a backup holds, for showing before it's made. */
    data class Contents(val saves: Int, val states: Int, val gamesInApp: Int, val gamesInAppBytes: Long)

    data class RestoreResult(
        val files: Int,
        val gamesMatched: Int,
        val gamesWaiting: Int,
        val foldersToAdd: List<String>,
    )

    class NotABackup : IOException("That file isn't a Kasetto backup")

    suspend fun contents(): Contents =
        withContext(Dispatchers.IO) {
            fun count(dir: String, suffix: (String) -> Boolean) =
                File(context.filesDir, dir).walkTopDown().count { it.isFile && suffix(it.name) }
            val roms = File(context.filesDir, "roms").listFiles().orEmpty().filter { it.isFile }
            Contents(
                saves = count("saves") { it.endsWith(".srm") },
                states = count("states") { it.contains(".state") && !it.endsWith(".webp") },
                gamesInApp = roms.size,
                gamesInAppBytes = roms.sumOf { it.length() },
            )
        }

    /** Writes a backup to [target], with the games copied into the app if [withGames]. */
    suspend fun export(target: Uri, withGames: Boolean) {
        val library = library.exportState()
        val dataStoreJson = dataStores.mapValues { (_, store) -> preferencesJson(store.data.first()) }
        withContext(Dispatchers.IO) {
            val out = context.contentResolver.openOutputStream(target, "wt") ?: throw IOException("Couldn't open the file to write")
            ZipOutputStream(out.buffered()).use { zip ->
                fun text(name: String, body: String) {
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(body.toByteArray())
                    zip.closeEntry()
                }
                text(
                    MANIFEST,
                    JSONObject()
                        .put("app", "kasetto")
                        .put("format", FORMAT)
                        .put("createdAt", System.currentTimeMillis())
                        .toString(2),
                )
                text("library.json", library.toString())
                SHARED_PREFS.forEach { name ->
                    text("prefs/$name.json", sharedPrefsJson(name).toString())
                }
                dataStoreJson.forEach { (name, json) -> text("datastore/$name.json", json.toString()) }

                val dirs = if (withGames) FILE_DIRS + "roms" else FILE_DIRS
                dirs.forEach { dir ->
                    val root = File(context.filesDir, dir)
                    root.walkTopDown()
                        .filter { it.isFile && !it.name.endsWith(".tmp") }
                        .forEach { file ->
                            zip.putNextEntry(
                                ZipEntry("files/$dir/" + file.relativeTo(root).invariantSeparatorsPath).apply {
                                    time = file.lastModified()
                                }
                            )
                            file.inputStream().use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                }
            }
        }
    }

    /**
     * Reads a backup from [source] into this device. Files of the same name are replaced; anything
     * else already here stays. Settings and the look take the backup's values.
     */
    suspend fun restore(source: Uri): RestoreResult {
        var library: JSONObject? = null
        val prefs = mutableMapOf<String, JSONObject>()
        val stores = mutableMapOf<String, JSONObject>()
        var files = 0
        withContext(Dispatchers.IO) {
            val base = context.filesDir.canonicalFile
            val input = context.contentResolver.openInputStream(source) ?: throw IOException("Couldn't open the file")
            var sawManifest = false
            ZipInputStream(input.buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.isDirectory) continue
                    val name = entry.name
                    when {
                        name == MANIFEST -> {
                            val manifest = JSONObject(zip.readBytes().decodeToString())
                            if (manifest.optString("app") != "kasetto") throw NotABackup()
                            if (manifest.optInt("format") > FORMAT) {
                                throw IOException("This backup is from a newer Kasetto: update the app first")
                            }
                            sawManifest = true
                        }
                        name == "library.json" -> library = JSONObject(zip.readBytes().decodeToString())
                        name.startsWith("prefs/") ->
                            name.removePrefix("prefs/").removeSuffix(".json").takeIf { it in SHARED_PREFS }?.let {
                                prefs[it] = JSONObject(zip.readBytes().decodeToString())
                            }
                        name.startsWith("datastore/") ->
                            name.removePrefix("datastore/").removeSuffix(".json").takeIf { it in dataStores }?.let {
                                stores[it] = JSONObject(zip.readBytes().decodeToString())
                            }
                        name.startsWith("files/") -> {
                            val relative = name.removePrefix("files/")
                            // Only into the folders a backup writes, and never out of them
                            if (relative.substringBefore('/') !in FILE_DIRS + "roms") continue
                            val target = File(base, relative).canonicalFile
                            if (!target.path.startsWith(base.path + File.separator)) continue
                            target.parentFile?.mkdirs()
                            val temp = File(target.parentFile, target.name + ".tmp")
                            temp.outputStream().use { zip.copyTo(it) }
                            if (!temp.renameTo(target)) {
                                target.delete()
                                temp.renameTo(target)
                            }
                            if (entry.time > 0) target.setLastModified(entry.time)
                            files++
                        }
                    }
                }
            }
            if (!sawManifest) throw NotABackup()
            prefs.forEach { (name, json) -> restoreSharedPrefs(name, json) }
        }
        stores.forEach { (name, json) -> dataStores.getValue(name).edit { restorePreferences(it, json) } }
        val summary = library?.let { this.library.restoreState(it) }
        return RestoreResult(
            files = files,
            gamesMatched = summary?.matched ?: 0,
            gamesWaiting = summary?.waiting ?: 0,
            foldersToAdd = summary?.folders.orEmpty(),
        )
    }

    // region Preferences as JSON, each value tagged with its type so it comes back the same

    private fun sharedPrefsJson(name: String): JSONObject =
        JSONObject().apply {
            context.getSharedPreferences(name, Context.MODE_PRIVATE).all.forEach { (key, value) ->
                tagged(value)?.let { put(key, it) }
            }
        }

    private fun restoreSharedPrefs(name: String, json: JSONObject) {
        val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
        json.keys().forEach { key ->
            val v = json.getJSONObject(key)
            when (v.getString("t")) {
                "b" -> editor.putBoolean(key, v.getBoolean("v"))
                "i" -> editor.putInt(key, v.getInt("v"))
                "l" -> editor.putLong(key, v.getLong("v"))
                "f" -> editor.putFloat(key, v.getDouble("v").toFloat())
                "s" -> editor.putString(key, v.getString("v"))
                "ss" -> editor.putStringSet(key, v.getJSONArray("v").strings())
            }
        }
        editor.commit()
    }

    private fun preferencesJson(prefs: Preferences): JSONObject =
        JSONObject().apply {
            prefs.asMap().forEach { (key, value) -> tagged(value)?.let { put(key.name, it) } }
        }

    private fun restorePreferences(prefs: MutablePreferences, json: JSONObject) {
        json.keys().forEach { key ->
            val v = json.getJSONObject(key)
            when (v.getString("t")) {
                "b" -> prefs[booleanPreferencesKey(key)] = v.getBoolean("v")
                "i" -> prefs[intPreferencesKey(key)] = v.getInt("v")
                "l" -> prefs[longPreferencesKey(key)] = v.getLong("v")
                "f" -> prefs[floatPreferencesKey(key)] = v.getDouble("v").toFloat()
                "d" -> prefs[doublePreferencesKey(key)] = v.getDouble("v")
                "s" -> prefs[stringPreferencesKey(key)] = v.getString("v")
                "ss" -> prefs[stringSetPreferencesKey(key)] = v.getJSONArray("v").strings()
            }
        }
    }

    private fun tagged(value: Any?): JSONObject? {
        val (type, v) =
            when (value) {
                is Boolean -> "b" to value
                is Int -> "i" to value
                is Long -> "l" to value
                is Float -> "f" to value.toDouble()
                is Double -> "d" to value
                is String -> "s" to value
                is Set<*> -> "ss" to JSONArray(value.filterIsInstance<String>())
                else -> return null
            }
        return JSONObject().put("t", type).put("v", v)
    }

    private fun JSONArray.strings(): Set<String> = (0 until length()).map { getString(it) }.toSet()

    // endregion

    companion object {
        private const val MANIFEST = "kasetto-backup.json"
        private const val FORMAT = 1

        /** Folders in app storage that are always backed up: saves, save states, BIOS files, cheats and picked covers. */
        private val FILE_DIRS = listOf("saves", "states", "system", "cheats", "covers")

        /** Per-game options (filters, rewind, run-ahead, touch mode) and controller mappings. */
        private val SHARED_PREFS = listOf("game", "controller_profiles")

        /** The file name a new backup is offered, e.g. kasetto-2026-12-07.zip. */
        fun suggestedName(now: Long = System.currentTimeMillis()): String =
            "kasetto-" + java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).format(now) + ".zip"
    }
}
