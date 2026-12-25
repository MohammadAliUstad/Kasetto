package com.yugentech.kasetto.library

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** One stretch of play: [durationMs] of a game actually running, ending around [endedAt]. */
data class PlaySession(val gameId: String, val endedAt: Long, val durationMs: Long)

/** How you've been playing, for the Home screen's week. */
data class PlayStats(
    /** Time played since Monday. */
    val weekMs: Long,
    /** Days of this week with any play. */
    val playedDays: Set<DayOfWeek>,
    val today: DayOfWeek,
    /** Days in a row with play, up to today (or yesterday, so it isn't lost before you play). */
    val currentStreak: Int,
    val bestStreak: Int,
    /** Games ever started, of all in the library. */
    val gamesPlayed: Int,
    val gamesTotal: Int,
    /** All the time each game has been played, by game id. */
    val timeByGame: Map<String, Long> = emptyMap(),
    /** Time played on each day of this week. */
    val timeByDay: Map<DayOfWeek, Long> = emptyMap(),
) {
    companion object {
        fun of(
            sessions: List<PlaySession>,
            games: List<Game>,
            today: LocalDate = LocalDate.now(),
            zone: ZoneId = ZoneId.systemDefault(),
        ): PlayStats {
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val byDay = sessions.groupBy { Instant.ofEpochMilli(it.endedAt).atZone(zone).toLocalDate() }
            val thisWeek = byDay.filterKeys { !it.isBefore(monday) && !it.isAfter(today) }
            val days = byDay.keys

            var best = 0
            var run = 0
            var previous: LocalDate? = null
            days.sorted().forEach { day ->
                run = if (previous?.plusDays(1) == day) run + 1 else 1
                best = maxOf(best, run)
                previous = day
            }

            var current = 0
            var day = if (today in days) today else today.minusDays(1)
            while (day in days) {
                current++
                day = day.minusDays(1)
            }

            return PlayStats(
                weekMs = thisWeek.values.flatten().sumOf { it.durationMs },
                playedDays = thisWeek.keys.map { it.dayOfWeek }.toSet(),
                today = today.dayOfWeek,
                currentStreak = current,
                bestStreak = best,
                gamesPlayed = games.count { it.lastPlayedAt != null },
                gamesTotal = games.size,
                timeByGame =
                    sessions.groupBy { it.gameId }.mapValues { (_, list) -> list.sumOf { it.durationMs } },
                timeByDay =
                    thisWeek.entries.associate { (date, list) -> date.dayOfWeek to list.sumOf { it.durationMs } },
            )
        }
    }
}

/** "6 h 40 m", "35 m", "0 m". */
fun playTimeText(ms: Long): String {
    val minutes = ms / 60_000
    val hours = minutes / 60
    return if (hours > 0) "$hours h ${minutes % 60} m" else "$minutes m"
}
