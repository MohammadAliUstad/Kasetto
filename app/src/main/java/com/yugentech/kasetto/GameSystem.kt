package com.yugentech.kasetto

import com.yugentech.kasetto.input.RetroButton
import java.io.File

/** A console Kasetto plays, and everything that differs between them. */
enum class GameSystem(
    val label: String,
    val extensions: Set<String>,
    /** The libretro core, loaded by name from src/main/jniLibs. */
    val coreLibrary: String,
    /** The buttons the console has, which are the ones offered for remapping. */
    val buttons: List<RetroButton>,
    /** Whether the on-screen controls need shoulder buttons. */
    val hasShoulderButtons: Boolean,
) {
    NES(
        label = "NES",
        extensions = setOf("nes", "fds", "unf", "unif"),
        coreLibrary = "libfceumm_libretro_android.so",
        buttons = listOf(RetroButton.A, RetroButton.B, RetroButton.START, RetroButton.SELECT),
        hasShoulderButtons = false,
    ),
    GBA(
        label = "GBA",
        extensions = setOf("gba"),
        // mGBA has its own BIOS replacement, so no BIOS file is needed
        coreLibrary = "libmgba_libretro_android.so",
        buttons =
            listOf(
                RetroButton.A,
                RetroButton.B,
                RetroButton.L,
                RetroButton.R,
                RetroButton.START,
                RetroButton.SELECT,
            ),
        hasShoulderButtons = true,
    );

    companion object {
        val ALL_EXTENSIONS: Set<String> = entries.flatMap { it.extensions }.toSet()

        fun forExtension(extension: String): GameSystem? =
            entries.firstOrNull { extension.lowercase() in it.extensions }

        fun of(file: File): GameSystem? = forExtension(file.extension)
    }
}
