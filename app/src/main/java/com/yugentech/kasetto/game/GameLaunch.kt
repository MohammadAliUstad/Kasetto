package com.yugentech.kasetto.game

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.swordfish.libretrodroid.VirtualFile
import com.yugentech.kasetto.GameSystem
import java.io.File

/**
 * What [com.yugentech.kasetto.GameActivity] needs to start a game: either one file on disk, or a
 * set of files the core opens by name (a disc image and its tracks, or every disc of a game),
 * read straight from wherever they are.
 */
class GameLaunch
private constructor(
    val system: GameSystem,
    /** Names the game's saves and states, e.g. "Final Fantasy VII (USA)". */
    val saveName: String,
    /** The game file, when it's a single file on disk. */
    val path: String?,
    /** Otherwise: the files by the name the core asks for, the game itself first. */
    val files: List<Pair<String, Uri>>,
    /** The library's id for the game, so time played is credited to it. Null from adb. */
    val gameId: String? = null,
    /** The save state to start from, or null to pick up where the player left off. */
    val slot: Int? = null,
) {

    /** This launch, credited to the library game [id], starting from [slot] if there is one. */
    fun forGame(id: String, slot: Int? = null): GameLaunch = GameLaunch(system, saveName, path, files, id, slot)

    /**
     * Opens [files] for the emulator. Each name is placed in one made-up folder, so a .cue or
     * .m3u that names other files next to it finds them there.
     */
    fun openVirtualFiles(context: Context): List<VirtualFile> =
        files.map { (name, uri) ->
            val descriptor =
                if (uri.scheme == "file") {
                    ParcelFileDescriptor.open(File(requireNotNull(uri.path)), ParcelFileDescriptor.MODE_READ_ONLY)
                } else {
                    requireNotNull(context.contentResolver.openFileDescriptor(uri, "r")) {
                        "Couldn't open $name"
                    }
                }
            VirtualFile("$VIRTUAL_FOLDER/$name", descriptor)
        }

    fun writeTo(intent: Intent): Intent =
        intent.apply {
            putExtra(EXTRA_SYSTEM, system.name)
            putExtra(EXTRA_SAVE_NAME, saveName)
            gameId?.let { putExtra(EXTRA_GAME_ID, it) }
            slot?.let { putExtra(EXTRA_SLOT, it) }
            path?.let { putExtra(EXTRA_PATH, it) }
            if (files.isNotEmpty()) {
                putStringArrayListExtra(EXTRA_FILE_NAMES, ArrayList(files.map { it.first }))
                putParcelableArrayListExtra(EXTRA_FILE_URIS, ArrayList(files.map { it.second }))
            }
            // The files may be in a folder the user gave access to
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

    companion object {
        private const val VIRTUAL_FOLDER = "/kasetto"
        private const val EXTRA_SYSTEM = "launch_system"
        private const val EXTRA_SAVE_NAME = "launch_save_name"
        private const val EXTRA_GAME_ID = "launch_game_id"
        private const val EXTRA_SLOT = "launch_slot"
        private const val EXTRA_PATH = "rom_path"
        private const val EXTRA_FILE_NAMES = "launch_file_names"
        private const val EXTRA_FILE_URIS = "launch_file_uris"

        /** A single game file on disk, e.g. "Super Metroid (Japan, USA).sfc". */
        fun forFile(file: File, system: GameSystem? = GameSystem.of(file)): GameLaunch? {
            if (system == null) return null
            return GameLaunch(system, file.nameWithoutExtension, file.absolutePath, emptyList())
        }

        /** A game made of several files, [files] starting with the one to load. */
        fun forFiles(system: GameSystem, saveName: String, files: List<Pair<String, Uri>>): GameLaunch =
            GameLaunch(system, saveName, null, files)

        fun from(intent: Intent): GameLaunch? {
            val slot = intent.getIntExtra(EXTRA_SLOT, 0).takeIf { it > 0 }
            val names = intent.getStringArrayListExtra(EXTRA_FILE_NAMES)
            @Suppress("DEPRECATION")
            val uris = intent.getParcelableArrayListExtra<Uri>(EXTRA_FILE_URIS)
            if (names != null && uris != null && names.size == uris.size && names.isNotEmpty()) {
                val system =
                    intent.getStringExtra(EXTRA_SYSTEM)?.let { name ->
                        GameSystem.entries.firstOrNull { it.name == name }
                    } ?: GameSystem.ofName(names.first()) ?: return null
                val saveName =
                    intent.getStringExtra(EXTRA_SAVE_NAME) ?: names.first().substringBeforeLast('.')
                val gameId = intent.getStringExtra(EXTRA_GAME_ID)
                return GameLaunch(system, saveName, null, names.zip(uris), gameId, slot)
            }
            // A single file; still how games load unless they're split across files
            val file = intent.getStringExtra(EXTRA_PATH)?.let(::File)?.takeIf { it.exists() }
            // The library says which console it's for; the extension alone can't always (.bin)
            val system =
                intent.getStringExtra(EXTRA_SYSTEM)?.let { name -> GameSystem.entries.firstOrNull { it.name == name } }
            val launch = file?.let { forFile(it, system ?: GameSystem.of(it)) } ?: return null
            return intent.getStringExtra(EXTRA_GAME_ID)?.let { launch.forGame(it, slot) } ?: launch
        }
    }
}
