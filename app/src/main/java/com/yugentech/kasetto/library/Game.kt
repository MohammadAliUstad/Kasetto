package com.yugentech.kasetto.library

import android.net.Uri
import com.yugentech.kasetto.GameSystem
import java.io.File

/** Where a game's file lives. */
sealed interface GameSource {
    /** A copy inside Kasetto's own storage (added one file at a time). */
    data class Local(val file: File) : GameSource

    /** A file in a folder the user gave Kasetto access to; never copied or deleted. */
    data class Document(val uri: Uri, val folderUri: Uri) : GameSource
}

/** One game in the library. */
data class Game(
    /** Stable across scans: the file path or document URI. */
    val id: String,
    /** Cleaned up for display, e.g. "The Legend of Zelda". */
    val title: String,
    /** The original file name, e.g. "Legend of Zelda, The (USA).nes". */
    val fileName: String,
    val system: GameSystem,
    val source: GameSource,
    /** Box-art URL (libretro thumbnails). May 404 for games it doesn't know; show a placeholder. */
    val cover: String?,
    val isFavorite: Boolean,
    /** Epoch ms of the last launch, null if never played. */
    val lastPlayedAt: Long?,
    /** Epoch ms when it first appeared in the library. */
    val addedAt: Long,
)

/** A folder the user added; every game inside it (and its subfolders) is in the library. */
data class LibraryFolder(val uri: Uri, val name: String)

internal object GameNames {

    private val TAGS = Regex("""\s*[(\[][^)\]]*[)\]]""")
    private val TRAILING_ARTICLE = Regex("""^(.*), (The|A|An)(\s*-.*)?$""")

    /**
     * "Legend of Zelda, The (USA) [!]" -> "The Legend of Zelda". Drops No-Intro's region, revision
     * and dump tags and moves a trailing article to the front.
     */
    fun title(fileName: String): String {
        val base = fileName.substringBeforeLast('.').replace(TAGS, "").trim()
        val match = TRAILING_ARTICLE.matchEntire(base) ?: return base.ifEmpty { fileName }
        val (rest, article, subtitle) = match.destructured
        return "$article $rest$subtitle".trim()
    }

    /**
     * Box art from libretro's thumbnail collection, mirrored on GitHub. Matches when the file has
     * its No-Intro name, which is how most dumps are named. The collection replaces characters
     * that aren't allowed in file names with an underscore.
     */
    fun coverUrl(system: GameSystem, fileName: String): String {
        val name = fileName.substringBeforeLast('.').replace(Regex("""[&*/:`<>?\\|"]"""), "_")
        val repo = system.thumbnailFolder.replace(' ', '_')
        return "https://raw.githubusercontent.com/libretro-thumbnails/$repo/master/Named_Boxarts/" +
            Uri.encode(name) + ".png"
    }
}
