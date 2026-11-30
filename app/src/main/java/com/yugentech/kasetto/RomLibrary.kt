package com.yugentech.kasetto

import android.content.Context
import java.io.File

/**
 * Kasetto's folders in app storage. The game list itself is
 * [com.yugentech.kasetto.library.GameLibrary].
 */
object RomLibrary {

    /** Games added one at a time are copied here. */
    fun romsDir(context: Context): File = File(context.filesDir, "roms").apply { mkdirs() }

    /** Where cores look for BIOS files (the Famicom Disk System needs `disksys.rom` here). */
    fun systemDir(context: Context): File = File(context.filesDir, "system").apply { mkdirs() }

    /** Handed to the cores as their save folder. Kasetto keeps its own saves in GameSession. */
    fun savesDir(context: Context): File = File(context.filesDir, "saves").apply { mkdirs() }
}
