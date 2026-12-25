package com.yugentech.kasetto.library

import com.yugentech.kasetto.GameSystem
import java.io.InputStream

/**
 * Tells which console a file with an ambiguous extension is for. A .bin can be a Genesis
 * cartridge, a disc's track or a BIOS; a Genesis one says "SEGA" at a fixed place in its header.
 */
internal object RomSniffer {

    private const val HEADER_AT = 0x100
    private const val HEADER_SIZE = 16
    /** The biggest Genesis cartridges are 5 MB, homebrew up to 8; a disc's track is far more. */
    private const val MAX_CARTRIDGE_BYTES = 8L * 1024 * 1024

    fun isAmbiguous(fileName: String) = fileName.endsWith(".bin", ignoreCase = true)

    /** The console, or null when the file isn't a cartridge Kasetto knows. [size] is -1 if unknown. */
    fun system(fileName: String, size: Long, open: () -> InputStream?): GameSystem? {
        if (!isAmbiguous(fileName) || size > MAX_CARTRIDGE_BYTES) return null
        return runCatching { open()?.use { systemOf(it.readUpTo(HEADER_AT + HEADER_SIZE)) } }.getOrNull()
    }

    fun systemOf(start: ByteArray): GameSystem? {
        if (start.size < HEADER_AT + HEADER_SIZE) return null
        val header = String(start, HEADER_AT, HEADER_SIZE, Charsets.US_ASCII)
        // Some cartridges start the name a byte late
        return if (header.trimStart().startsWith("SEGA")) GameSystem.GENESIS else null
    }

    private fun InputStream.readUpTo(count: Int): ByteArray {
        val buffer = ByteArray(count)
        var filled = 0
        while (filled < count) {
            val read = read(buffer, filled, count - filled)
            if (read < 0) break
            filled += read
        }
        return buffer.copyOf(filled)
    }
}
