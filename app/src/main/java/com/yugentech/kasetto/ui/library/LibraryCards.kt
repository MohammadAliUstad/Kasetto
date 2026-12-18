package com.yugentech.kasetto.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.ui.components.GameCover
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.KasettoShapes
import com.yugentech.kasetto.ui.components.KasettoType
import com.yugentech.kasetto.ui.components.accent
import com.yugentech.kasetto.ui.components.gameClickable
import com.yugentech.kasetto.ui.components.softFill
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit

/** "Today, 9:41 PM", "Yesterday", "3 days ago", or "Not played yet". */
fun lastPlayedText(timestamp: Long?, withTime: Boolean = false): String {
    if (timestamp == null || timestamp == 0L) return "Not played yet"
    val zone = ZoneId.systemDefault()
    val played = Instant.ofEpochMilli(timestamp).atZone(zone)
    val days = ChronoUnit.DAYS.between(played.toLocalDate(), LocalDate.now(zone))
    val time = played.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
    return when {
        days <= 0L -> if (withTime) "Today, $time" else "Today"
        days == 1L -> if (withTime) "Yesterday, $time" else "Yesterday"
        days < 7L -> "$days days ago"
        else -> played.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    }
}

/**
 * The games played before the last one, in a row of wide soft cards: art on the left, the name
 * and console, and when it was played. Tap plays, a long press opens the details.
 */
@Composable
fun RecentlyPlayedCarousel(
    games: List<Game>,
    onGameClick: (Game) -> Unit,
    onGameLongClick: (Game) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Gutter.Page),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(games, key = { it.id }) { game ->
            val shape = KasettoShapes.Card
            Row(
                modifier =
                    Modifier.width(270.dp)
                        .height(124.dp)
                        .gameClickable(
                            shape = shape,
                            onClick = { onGameClick(game) },
                            onLongClick = { onGameLongClick(game) },
                        )
                        .background(softFill())
                        .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GameCover(
                    game = game,
                    shape = KasettoShapes.Tile,
                    modifier = Modifier.width(88.dp).fillMaxHeight(),
                )
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = game.title,
                        style = KasettoType.cardTitle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(game.system.accent()))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${game.system.label} · ${lastPlayedText(game.lastPlayedAt)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
