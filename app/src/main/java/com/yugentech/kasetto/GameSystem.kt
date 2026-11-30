package com.yugentech.kasetto

import com.yugentech.kasetto.input.RetroButton
import java.io.File

/** A console button, by its name on that console, and the RetroPad button the core reads it as. */
data class SystemButton(val label: String, val retro: RetroButton)

/** How the face buttons sit on the on-screen controls. */
enum class FaceLayout {
    /** Two buttons on a diagonal, the second one higher (NES, Game Boy, Master System). */
    TWO,
    /** Three buttons in a rising row (Genesis A, B, C). */
    THREE,
    /** Four buttons in a diamond (SNES). */
    DIAMOND,
}

/** A console Kasetto plays, and everything that differs between them. */
enum class GameSystem(
    /** Short name, shown on game cards. */
    val label: String,
    /** Name for section headings. */
    val title: String,
    val extensions: Set<String>,
    /** The libretro core, loaded by name from src/main/jniLibs. */
    val coreLibrary: String,
    /** Face buttons, left to right as the touch layout places them. */
    val faceButtons: List<SystemButton>,
    val faceLayout: FaceLayout,
    val shoulderButtons: List<SystemButton> = emptyList(),
    /** Buttons only a controller gets, not the touch layout (e.g. the Genesis 6-button pad's). */
    val controllerButtons: List<SystemButton> = emptyList(),
    val hasSelect: Boolean = true,
    /** The system's folder name on the libretro thumbnail server, for box art. */
    val thumbnailFolder: String,
) {
    NES(
        label = "NES",
        title = "Nintendo Entertainment System",
        extensions = setOf("nes", "fds", "unf", "unif"),
        coreLibrary = "libfceumm_libretro_android.so",
        faceButtons = listOf(SystemButton("B", RetroButton.B), SystemButton("A", RetroButton.A)),
        faceLayout = FaceLayout.TWO,
        thumbnailFolder = "Nintendo - Nintendo Entertainment System",
    ),
    SNES(
        label = "SNES",
        title = "Super Nintendo",
        extensions = setOf("sfc", "smc"),
        coreLibrary = "libsnes9x_libretro_android.so",
        // Diamond order: left (Y), bottom (B), top (X), right (A)
        faceButtons =
            listOf(
                SystemButton("Y", RetroButton.Y),
                SystemButton("B", RetroButton.B),
                SystemButton("X", RetroButton.X),
                SystemButton("A", RetroButton.A),
            ),
        faceLayout = FaceLayout.DIAMOND,
        shoulderButtons = listOf(SystemButton("L", RetroButton.L), SystemButton("R", RetroButton.R)),
        thumbnailFolder = "Nintendo - Super Nintendo Entertainment System",
    ),
    GENESIS(
        label = "Genesis",
        title = "Sega Genesis / Mega Drive",
        extensions = setOf("md", "gen", "smd"),
        coreLibrary = "libgenesis_plus_gx_libretro_android.so",
        // Genesis Plus GX reads the 3-button pad's A, B and C from RetroPad Y, B and A
        faceButtons =
            listOf(
                SystemButton("A", RetroButton.Y),
                SystemButton("B", RetroButton.B),
                SystemButton("C", RetroButton.A),
            ),
        faceLayout = FaceLayout.THREE,
        // The 6-button pad, which fighting games use. The core switches to it on its own for games
        // that support it, and reads X, Y, Z and Mode from RetroPad L, X, R and Select.
        controllerButtons =
            listOf(
                SystemButton("X", RetroButton.L),
                SystemButton("Y", RetroButton.X),
                SystemButton("Z", RetroButton.R),
                SystemButton("Mode", RetroButton.SELECT),
            ),
        hasSelect = false,
        thumbnailFolder = "Sega - Mega Drive - Genesis",
    ),
    MASTER_SYSTEM(
        label = "Master System",
        title = "Sega Master System",
        extensions = setOf("sms"),
        coreLibrary = "libgenesis_plus_gx_libretro_android.so",
        faceButtons = listOf(SystemButton("1", RetroButton.B), SystemButton("2", RetroButton.A)),
        faceLayout = FaceLayout.TWO,
        hasSelect = false,
        thumbnailFolder = "Sega - Master System - Mark III",
    ),
    GAME_GEAR(
        label = "Game Gear",
        title = "Sega Game Gear",
        extensions = setOf("gg"),
        coreLibrary = "libgenesis_plus_gx_libretro_android.so",
        faceButtons = listOf(SystemButton("1", RetroButton.B), SystemButton("2", RetroButton.A)),
        faceLayout = FaceLayout.TWO,
        hasSelect = false,
        thumbnailFolder = "Sega - Game Gear",
    ),
    GB(
        label = "Game Boy",
        title = "Game Boy",
        extensions = setOf("gb"),
        coreLibrary = "libgambatte_libretro_android.so",
        faceButtons = listOf(SystemButton("B", RetroButton.B), SystemButton("A", RetroButton.A)),
        faceLayout = FaceLayout.TWO,
        thumbnailFolder = "Nintendo - Game Boy",
    ),
    GBC(
        label = "Game Boy Color",
        title = "Game Boy Color",
        extensions = setOf("gbc"),
        coreLibrary = "libgambatte_libretro_android.so",
        faceButtons = listOf(SystemButton("B", RetroButton.B), SystemButton("A", RetroButton.A)),
        faceLayout = FaceLayout.TWO,
        thumbnailFolder = "Nintendo - Game Boy Color",
    ),
    GBA(
        label = "GBA",
        title = "Game Boy Advance",
        extensions = setOf("gba"),
        // mGBA has its own BIOS replacement, so no BIOS file is needed
        coreLibrary = "libmgba_libretro_android.so",
        faceButtons = listOf(SystemButton("B", RetroButton.B), SystemButton("A", RetroButton.A)),
        faceLayout = FaceLayout.TWO,
        shoulderButtons = listOf(SystemButton("L", RetroButton.L), SystemButton("R", RetroButton.R)),
        thumbnailFolder = "Nintendo - Game Boy Advance",
    );

    /** Start, and Select when the console has one. */
    val menuButtons: List<SystemButton>
        get() =
            buildList {
                add(SystemButton("Start", RetroButton.START))
                if (hasSelect) add(SystemButton("Select", RetroButton.SELECT))
            }

    /** Every button the console has, which are the ones offered for remapping. */
    val buttons: List<SystemButton>
        get() = faceButtons + controllerButtons + shoulderButtons + menuButtons

    companion object {
        val ALL_EXTENSIONS: Set<String> = entries.flatMap { it.extensions }.toSet()

        fun forExtension(extension: String): GameSystem? =
            entries.firstOrNull { extension.lowercase() in it.extensions }

        fun of(file: File): GameSystem? = forExtension(file.extension)

        fun ofName(fileName: String): GameSystem? =
            forExtension(fileName.substringAfterLast('.', ""))
    }
}
