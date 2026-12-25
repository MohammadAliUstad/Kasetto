package com.yugentech.kasetto.ui.library

import com.yugentech.kasetto.GameSystem
import com.yugentech.kasetto.library.Game

/** The ways the library can be put in order. */
enum class LibrarySort(val label: String) {
    TIME("Most played"),
    PLAYED("Last played"),
    TITLE("A to Z"),
    ADDED("Newest first");

    /** Games that tie keep to alphabetical order. */
    fun apply(games: List<Game>, timeByGame: Map<String, Long>): List<Game> {
        val byTitle = games.sortedBy { it.title.lowercase() }
        return when (this) {
            TITLE -> byTitle
            PLAYED -> byTitle.sortedByDescending { it.lastPlayedAt ?: 0L }
            TIME -> byTitle.sortedByDescending { timeByGame[it.id] ?: 0L }
            ADDED -> byTitle.sortedByDescending { it.addedAt }
        }
    }
}

/** Who made the console, which is how the library is divided. */
val GameSystem.maker: String
    get() =
        when (this) {
            GameSystem.NES, GameSystem.SNES, GameSystem.GB, GameSystem.GBC, GameSystem.GBA -> "Nintendo"
            GameSystem.GENESIS, GameSystem.MASTER_SYSTEM, GameSystem.GAME_GEAR -> "Sega"
            GameSystem.PS1 -> "Sony"
        }

/** A part of the library to look at: a name, and the games in it. */
class LibraryPart(val label: String, val games: List<Game>)

/** Everything, then the parts that have something in them, in the order they're offered. */
fun libraryParts(games: List<Game>, now: Long = System.currentTimeMillis()): List<LibraryPart> {
    val makers = listOf("Nintendo", "Sega", "Sony").map { maker -> LibraryPart(maker, games.filter { it.system.maker == maker }) }
    val parts =
        buildList {
            add(LibraryPart("Favourites", games.filter { it.isFavorite }))
            // One maker is the same as everything
            if (makers.count { it.games.isNotEmpty() } > 1) addAll(makers)
            // Until something's been played, every game is unplayed
            if (games.any { it.lastPlayedAt != null }) add(LibraryPart("Not started", games.filter { it.lastPlayedAt == null }))
            add(LibraryPart("Not lately", games.filter { (it.lastPlayedAt ?: Long.MAX_VALUE) < now - WEEK_MS }))
        }
    return listOf(LibraryPart("All", games)) + parts.filter { it.games.isNotEmpty() }
}

/** The consoles in [games], when there's more than one to tell apart. */
fun consolesIn(games: List<Game>): List<GameSystem> =
    games.map { it.system }.distinct().sortedBy { it.ordinal }.takeIf { it.size > 1 }.orEmpty()

private const val WEEK_MS = 7L * 24 * 60 * 60 * 1000
