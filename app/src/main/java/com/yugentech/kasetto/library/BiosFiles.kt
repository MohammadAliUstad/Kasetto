package com.yugentech.kasetto.library

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.yugentech.kasetto.RomLibrary
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A console's BIOS, dumped from the player's own machine. */
enum class Bios(
    val title: String,
    val hint: String,
    private val pattern: Regex,
    private val sizes: Set<Long>,
) {
    PLAYSTATION(
        "PlayStation",
        "Optional. Some games need it to start or save. For example scph5501.bin",
        Regex("(scph\\w*|psxonpsp\\d*|ps1_rom)\\.bin", RegexOption.IGNORE_CASE),
        // ps1_rom.bin, from the PS3, is a 4 MB image that starts with the same 512 KB
        setOf(512L * 1024, 4L * 1024 * 1024),
    ),
    FAMICOM_DISK(
        "Famicom Disk System",
        "Needed for .fds games. Named disksys.rom",
        Regex("disksys\\.rom", RegexOption.IGNORE_CASE),
        setOf(8L * 1024),
    );

    fun matches(fileName: String) = pattern.matches(fileName)

    fun isRightSize(size: Long) = size in sizes

    companion object {
        fun ofName(fileName: String): Bios? = entries.firstOrNull { it.matches(fileName) }
    }
}

/** The BIOS files Kasetto has, in the folder the cores look in. */
class BiosFiles(private val context: Context) {

    /** The file each console's BIOS was found as; a console without one isn't in it. */
    fun installed(): Map<Bios, String> =
        RomLibrary.systemDir(context).listFiles().orEmpty()
            .filter { it.isFile && it.length() > 0 }
            .sortedBy { it.name }
            .mapNotNull { file -> Bios.ofName(file.name)?.let { it to file.name } }
            .toMap()

    fun has(bios: Bios) = bios in installed()

    /** Copies a picked BIOS in, and says which console it's for. */
    suspend fun import(uri: Uri): Result<Bios> =
        withContext(Dispatchers.IO) {
            runCatching {
                val name =
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { if (it.moveToFirst()) it.getString(0) else null }
                        ?: throw IOException("Couldn't read the file's name")
                val bios =
                    Bios.ofName(name)
                        ?: throw IOException("$name isn't a BIOS Kasetto knows. It should be named like scph5501.bin or disksys.rom")
                val target = File(RomLibrary.systemDir(context), name.lowercase())
                val temp = File(target.parentFile, target.name + ".tmp")
                try {
                    context.contentResolver.openInputStream(uri).use { input ->
                        input ?: throw IOException("Couldn't open $name")
                        temp.outputStream().use { input.copyTo(it) }
                    }
                    if (!bios.isRightSize(temp.length())) throw IOException("$name isn't the right size for a ${bios.title} BIOS")
                    if (!temp.renameTo(target)) throw IOException("Couldn't save $name")
                } finally {
                    temp.delete()
                }
                bios
            }
        }

    fun remove(bios: Bios) {
        RomLibrary.systemDir(context).listFiles().orEmpty().filter { bios.matches(it.name) }.forEach { it.delete() }
    }
}
