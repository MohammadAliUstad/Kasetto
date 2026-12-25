package com.yugentech.kasetto.ui.library

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.library.PlayStats
import com.yugentech.kasetto.library.playTimeText
import com.yugentech.kasetto.ui.components.BuiltInScreen
import com.yugentech.kasetto.ui.components.Facts
import com.yugentech.kasetto.ui.components.GamePicture
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.PlayKey
import com.yugentech.kasetto.ui.components.SCREEN_ASPECT
import com.yugentech.kasetto.ui.components.nameStyle
import com.yugentech.theme.LocalPalette
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** "Today", "Yesterday", "3 days ago", "4 Dec", or "Never". */
fun lastPlayedText(timestamp: Long?): String {
    if (timestamp == null || timestamp == 0L) return "Never"
    val zone = ZoneId.systemDefault()
    val played = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
    val today = LocalDate.now(zone)
    val days = ChronoUnit.DAYS.between(played, today)
    return when {
        days <= 0L -> "Today"
        days == 1L -> "Yesterday"
        days < 7L -> "$days days ago"
        played.year == today.year -> played.format(DateTimeFormatter.ofPattern("d MMM"))
        else -> played.format(DateTimeFormatter.ofPattern("MMM yyyy"))
    }
}

/**
 * Play, where the app opens: the game the needle is on, up on the built-in screen, with one key
 * to start it. Tuning along the scale at the bottom brings up another, and the page takes its
 * colour. The screen opens the game's page; the facts under it, your week.
 */
@Composable
fun PlayScreen(
    tuner: TunerState,
    stats: PlayStats,
    saveCount: suspend (Game) -> Int,
    contentPadding: PaddingValues,
    onPlay: (Game) -> Unit,
    onOpen: (Game) -> Unit,
    onWeek: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val game = tuner.current ?: return
    // Counted again when the game's been played since, as that's when its saves change
    val saves by produceState<Int?>(null, game.id, game.lastPlayedAt) {
        value = null
        value = saveCount(game)
    }
    val facts =
        listOf(
            playTimeText(stats.timeByGame[game.id] ?: 0L) to "played",
            lastPlayedText(game.lastPlayedAt) to "last time",
            (saves?.toString() ?: "") to if (saves == 1) "save" else "saves",
        )
    val bottom = contentPadding.calculateBottomPadding()

    Column(modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            if (maxWidth > maxHeight * 1.2f) {
                // On its side: the set on the left, everything about the game on the right
                Row(Modifier.fillMaxSize().padding(horizontal = Gutter.Screen, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                    Television(game, onOpen, Modifier.fillMaxHeight().aspectRatio(SCREEN_ASPECT, matchHeightConstraintsFirst = true))
                    BoxWithConstraints(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                        val room = maxWidth - KEY_ROOM
                        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            NameAndKey(game, room, 54f, onPlay)
                            Facts(facts, Modifier.clickable(interactionSource = null, indication = null, onClickLabel = "See your week", onClick = onWeek))
                        }
                    }
                }
            } else {
                // The set gives up height first, so the name and key fit on a short phone
                val room = maxWidth - Gutter.Page * 2 - KEY_ROOM
                val setWidth = minOf(maxWidth - Gutter.Screen * 2, (maxHeight - 214.dp).coerceAtLeast(120.dp) * SCREEN_ASPECT)
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Television(game, onOpen, Modifier.width(setWidth).aspectRatio(SCREEN_ASPECT))
                    Spacer(Modifier.weight(1f))
                    NameAndKey(game, room, 74f, onPlay, Modifier.padding(horizontal = Gutter.Page))
                    Spacer(Modifier.weight(1f))
                    Facts(
                        facts,
                        Modifier.clickable(interactionSource = null, indication = null, onClickLabel = "See your week", onClick = onWeek)
                            .padding(horizontal = Gutter.Page),
                    )
                    Spacer(Modifier.height(18.dp))
                }
            }
        }
        Tuner(tuner, onPlay = { onPlay(game) })
        // The tuner's well carries on under the gesture bar
        Box(Modifier.fillMaxWidth().height(bottom).background(LocalPalette.current.sunk))
    }
}


private val KEY_ROOM: Dp = 108.dp

@Composable
private fun Television(game: Game, onOpen: (Game) -> Unit, modifier: Modifier) {
    BuiltInScreen(modifier.clickable(interactionSource = null, indication = null, onClickLabel = "Open ${game.title}") { onOpen(game) }) {
        // One picture giving way to the next, like a channel changing
        Crossfade(game, animationSpec = tween(220), label = "set") { shown -> GamePicture(shown) }
    }
}

@Composable
private fun NameAndKey(game: Game, room: Dp, max: Float, onPlay: (Game) -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                game.title,
                style = nameStyle(game.title, room, max),
                color = palette.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(9.dp))
            Text(game.system.title, style = MaterialTheme.typography.bodyLarge, color = palette.pale, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        PlayKey(onClick = { onPlay(game) }, contentDescription = "Play ${game.title}")
    }
}
