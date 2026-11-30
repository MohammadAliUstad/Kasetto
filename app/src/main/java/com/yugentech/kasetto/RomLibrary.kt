package com.yugentech.kasetto

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The games the user has added. For now each picked file is copied into the app's own storage,
 * because the emulator core loads games from a real file path. Phase 3 replaces this with
 * scanning a folder the user chooses.
 */
object RomLibrary {

    /** NES file types the fceumm core loads. */
    val SUPPORTED_EXTENSIONS = setOf("nes", "fds", "unf", "unif")

    fun romsDir(context: Context): File = File(context.filesDir, "roms").apply { mkdirs() }

    /** Where cores look for BIOS files (the Famicom Disk System needs `disksys.rom` here). */
    fun systemDir(context: Context): File = File(context.filesDir, "system").apply { mkdirs() }

    fun savesDir(context: Context): File = File(context.filesDir, "saves").apply { mkdirs() }

    fun list(context: Context): List<File> =
        romsDir(context)
            .listFiles()
            .orEmpty()
            .filter { it.extension.lowercase() in SUPPORTED_EXTENSIONS }
            .sortedBy { it.name.lowercase() }

    sealed interface ImportResult {
        data class Added(val file: File) : ImportResult

        data class Unsupported(val fileName: String) : ImportResult

        data class Failed(val error: Throwable) : ImportResult
    }

    suspend fun import(context: Context, uri: Uri): ImportResult =
        withContext(Dispatchers.IO) {
            runCatching {
                    val name = displayName(context, uri) ?: uri.lastPathSegment ?: "game.nes"
                    val extension = name.substringAfterLast('.', "").lowercase()
                    if (extension !in SUPPORTED_EXTENSIONS) {
                        return@runCatching ImportResult.Unsupported(name)
                    }

                    val target = File(romsDir(context), File(name).name)
                    context.contentResolver.openInputStream(uri).use { input ->
                        requireNotNull(input) { "Could not open $name" }
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                    ImportResult.Added(target)
                }
                .getOrElse { ImportResult.Failed(it) }
        }

    fun delete(file: File) {
        file.delete()
    }

    private fun displayName(context: Context, uri: Uri): String? =
        context.contentResolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
}
