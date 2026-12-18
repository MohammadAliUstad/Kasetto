package com.yugentech.kasetto.ui.library

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.library.PlayStats
import com.yugentech.kasetto.library.playTimeText
import com.yugentech.kasetto.ui.components.BlockColor
import com.yugentech.kasetto.ui.components.BlockPadding
import com.yugentech.kasetto.ui.components.BlockStat
import com.yugentech.kasetto.ui.components.ControlSize
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.GameArt
import com.yugentech.kasetto.ui.components.KasettoShapes
import com.yugentech.kasetto.ui.components.KasettoType
import com.yugentech.kasetto.ui.components.PillButton
import java.time.DayOfWeek

// Home's week is the Ember block, the same in light and dark like a poster
private val Block = BlockColor.Ember
private val Blush = Block.ink
private val Flame = Block.accent

// The two glows drawn over the art, warming the block from the top left and deepening it below
private val GlowRed = Color(0xFFD0342C)
private val GlowWine = Color(0xFF7A1416)

private val WeekDays = DayOfWeek.entries

/**
 * The top of Home: how you've been playing this week, over a smoky red wash of the last game's
 * art. Big light headline with the time played, the week as circles (orange where you played),
 * how much of the library you've tried, your streaks, and one glowing button to play.
 */
@Composable
fun YourWeek(
    stats: PlayStats,
    /** What the button plays: the last game, or a pick when nothing has been played. */
    next: Game?,
    onPlay: (Game) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Gutter.Block)
            .clip(KasettoShapes.Block)
            .background(Block.fill)
    ) {
        // The wash: the art blurred to smoke (Android 12+), with two red streaks over it
        if (next?.cover != null) {
            AsyncImage(
                model = next.cover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.45f else 0.18f,
                modifier =
                    Modifier.matchParentSize().then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.blur(40.dp, BlurredEdgeTreatment.Rectangle)
                        } else {
                            Modifier
                        }
                    ),
            )
        }
        Box(
            Modifier.matchParentSize().drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(GlowRed.copy(alpha = 0.75f), Color.Transparent),
                        center = Offset(size.width * 0.35f, size.height * 0.22f),
                        radius = size.width * 0.9f,
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        listOf(GlowWine.copy(alpha = 0.9f), Color.Transparent),
                        center = Offset(size.width * 0.6f, size.height * 0.7f),
                        radius = size.width * 0.8f,
                    )
                )
            }
        )

        Column(
            Modifier.padding(BlockPadding),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Text(
                text =
                    if (stats.weekMs > 0) "You played\n${playTimeText(stats.weekMs)}\nthis week"
                    else "Nothing played\nyet this week",
                style = KasettoType.headline,
                color = Blush,
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Heading("This week")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    WeekDays.forEach { day ->
                        DayDot(
                            letter = day.name.first().toString(),
                            played = day in stats.playedDays,
                            isToday = day == stats.today,
                            isFuture = day > stats.today,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row {
                    Heading("Library played", Modifier.weight(1f))
                    Heading("${(stats.libraryPlayedShare * 100).toInt()}%")
                }
                val share by
                    animateFloatAsState(stats.libraryPlayedShare, tween(900), label = "played")
                Box(
                    Modifier.fillMaxWidth()
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f))
                ) {
                    Box(
                        Modifier.fillMaxHeight()
                            .fillMaxWidth(share.coerceIn(0f, 1f))
                            .clip(CircleShape)
                            .background(Flame)
                    )
                }
            }

            Row {
                BlockStat(
                    daysText(stats.currentStreak),
                    "Current streak",
                    Blush,
                    Modifier.weight(1f),
                    art = GameArt.Fire,
                    artDimmed = stats.currentStreak == 0,
                )
                BlockStat(
                    daysText(stats.bestStreak),
                    "Best streak",
                    Blush,
                    Modifier.weight(1f),
                    art = GameArt.Trophy,
                    artDimmed = stats.bestStreak == 0,
                )
            }

            if (next != null) {
                val playedToday = stats.today in stats.playedDays
                val label =
                    when {
                        next.lastPlayedAt == null -> "Try ${next.title}"
                        stats.currentStreak > 0 && !playedToday -> "Keep the streak: ${next.title}"
                        else -> "Continue ${next.title}"
                    }
                PillButton(
                    text = label,
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { onPlay(next) },
                    size = ControlSize.Large,
                    container = Flame,
                    contentColor = Color.White,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private fun daysText(days: Int) = if (days == 1) "1 day" else "$days days"

/** A label over part of the block, as every block labels its parts. */
@Composable
private fun Heading(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), style = KasettoType.eyebrow, color = Blush.copy(alpha = 0.8f), modifier = modifier)
}

/** A day of the week: orange where you played, ringed today, faint for days still to come. */
@Composable
private fun DayDot(letter: String, played: Boolean, isToday: Boolean, isFuture: Boolean) {
    val shape = CircleShape
    val base = Modifier.size(40.dp).clip(shape)
    val styled =
        when {
            played -> base.background(Flame)
            isToday -> base.border(2.dp, Flame, shape)
            isFuture -> base.border(1.dp, Color.White.copy(alpha = 0.3f), shape)
            else -> base.background(Color.White.copy(alpha = 0.18f))
        }
    Box(styled, contentAlignment = Alignment.Center) {
        Text(
            letter,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (played || isToday) FontWeight.Bold else FontWeight.Normal,
            color = if (isFuture) Blush.copy(alpha = 0.7f) else Blush,
        )
    }
}
