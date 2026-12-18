package com.yugentech.kasetto.ui.library

import com.yugentech.kasetto.GameSystem
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.ui.components.tagline
import java.time.LocalDate
import kotlin.random.Random

/** A whole shelf opened from "See all": its heading and every game on it. */
data class Shelf(val title: String, val subtitle: String?, val games: List<Game>)

/**
 * The shelves that can be opened as a screen, by the id their route carries, as Quill opens a
 * Discover shelf by its name. [resolveShelf] builds one from the library as it is now, so an
 * open shelf keeps up when games are added or removed.
 */
object ShelfIds {
    const val ALL = "all"
    const val FAVOURITES = "favourites"
    const val UNPLAYED = "unplayed"
    const val DUSTY = "dusty"
    private const val SYSTEM_PREFIX = "system:"

    fun system(system: GameSystem): String = SYSTEM_PREFIX + system.name

    internal fun systemOf(id: String): GameSystem? =
        id.removePrefix(SYSTEM_PREFIX)
            .takeIf { id.startsWith(SYSTEM_PREFIX) }
            ?.let { name -> GameSystem.entries.firstOrNull { it.name == name } }
}

fun resolveShelf(id: String, games: List<Game>): Shelf? {
    ShelfIds.systemOf(id)?.let { system ->
        return Shelf(system.title, system.tagline(), games.filter { it.system == system })
    }
    return when (id) {
        ShelfIds.ALL -> Shelf("All games", null, recentlyAdded(games))
        ShelfIds.FAVOURITES -> Shelf("Favourites", null, games.filter { it.isFavorite })
        ShelfIds.UNPLAYED -> Shelf("Still in the wrapper", null, neverPlayed(games))
        ShelfIds.DUSTY -> Shelf("Blow the dust off", null, dusty(games))
        else -> null
    }
}

fun recentlyAdded(games: List<Game>): List<Game> = games.sortedByDescending { it.addedAt }

/** Today's picks: the same all day, different tomorrow. */
fun todaysPicks(games: List<Game>): List<Game> =
    games.shuffled(Random(LocalDate.now().toEpochDay())).take(10)

fun neverPlayed(games: List<Game>): List<Game> = games.filter { it.lastPlayedAt == null }

/** Played before, but not in over a week, longest-forgotten first. */
fun dusty(games: List<Game>): List<Game> {
    val weekAgo = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
    return games.filter { (it.lastPlayedAt ?: Long.MAX_VALUE) < weekAgo }.sortedBy { it.lastPlayedAt }
}
