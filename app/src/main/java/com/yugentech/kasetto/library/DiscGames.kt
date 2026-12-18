package com.yugentech.kasetto.library

/**
 * Working out which files make up a disc game (PlayStation): the tracks a .cue sheet points to,
 * the discs an .m3u playlist lists, and the discs of a game named "... (Disc 1)", "... (Disc 2)".
 */
internal object DiscGames {

    private val DISC_TAG = Regex("""\s*\(Dis[ck]\s*(\d+)(?:\s*of\s*\d+)?\)""", RegexOption.IGNORE_CASE)
    private val CUE_FILE = Regex("""^\s*FILE\s+(?:"([^"]+)"|(\S+))""", RegexOption.IGNORE_CASE)

    /** 2 for "Final Fantasy VII (USA) (Disc 2).chd", null when the name has no disc number. */
    fun discNumber(fileName: String): Int? =
        DISC_TAG.find(fileName.substringBeforeLast('.'))?.groupValues?.get(1)?.toIntOrNull()

    /**
     * The name every disc of a game shares: "Final Fantasy VII (USA) (Disc 2).chd" gives
     * "Final Fantasy VII (USA)", which is also what its .m3u playlist is usually called.
     */
    fun groupName(fileName: String): String =
        fileName.substringBeforeLast('.').replace(DISC_TAG, "").trim()

    fun isPlaylist(fileName: String) = fileName.endsWith(".m3u", ignoreCase = true)

    fun isCueSheet(fileName: String) = fileName.endsWith(".cue", ignoreCase = true)

    /** The track files a .cue sheet names, as written (relative to the sheet's folder). */
    fun cueTracks(cueText: String): List<String> =
        cueText.lineSequence()
            .mapNotNull { line -> CUE_FILE.find(line)?.let { it.groupValues[1].ifEmpty { it.groupValues[2] } } }
            .map { it.replace('\\', '/') }
            .distinct()
            .toList()

    /** The disc files an .m3u playlist lists, as written. */
    fun playlistEntries(m3uText: String): List<String> =
        m3uText.lineSequence()
            .map { it.trim().removePrefix("﻿") }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { it.replace('\\', '/') }
            .toList()

    /**
     * Collapses a game's separate discs into one library entry (disc 1), and hides discs that a
     * playlist in the same folder already covers. [folderOf] says which folder a game is in.
     */
    fun collapse(games: List<Game>, folderOf: (Game) -> String): List<Game> {
        val discGames = games.filter { it.system.usesDiscs }
        if (discGames.isEmpty()) return games

        val playlists =
            discGames
                .filter { isPlaylist(it.fileName) }
                .map { folderOf(it) to groupName(it.fileName) }
                .toSet()

        val hidden = mutableSetOf<String>()
        discGames
            .filterNot { isPlaylist(it.fileName) }
            .filter { discNumber(it.fileName) != null }
            .groupBy { folderOf(it) to groupName(it.fileName) }
            .forEach { (key, discs) ->
                if (key in playlists) {
                    // The playlist is the game; its discs aren't listed separately
                    discs.forEach { hidden += it.id }
                } else {
                    val first = discs.minBy { discNumber(it.fileName) ?: Int.MAX_VALUE }
                    discs.filter { it.id != first.id }.forEach { hidden += it.id }
                }
            }
        return games.filterNot { it.id in hidden }
    }
}
