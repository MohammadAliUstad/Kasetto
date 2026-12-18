package com.yugentech.kasetto.ui.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.ui.components.GameCover
import com.yugentech.theme.AppColorSchemes
import com.yugentech.kasetto.ui.components.BlockColor
import com.yugentech.kasetto.ui.components.KasettoType
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.MaterialTheme
import com.yugentech.kasetto.ui.components.BlockPadding
import com.yugentech.kasetto.ui.components.ControlSize
import com.yugentech.kasetto.ui.components.GameArt
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.KasettoShapes
import com.yugentech.kasetto.ui.components.PillButton
import com.yugentech.kasetto.ui.components.PillStyle
import com.yugentech.kasetto.ui.components.RoundButton
import com.yugentech.kasetto.ui.components.Tag
import com.yugentech.kasetto.ui.components.TagSize

// The game of the day is a poster: the same deep green and lime in light and dark
private val Forest = BlockColor.Forest.fill
private val Lime = BlockColor.Forest.accent
private val Cream = BlockColor.Forest.ink
private val Ink = AppColorSchemes.Ink
/** The chips over the art: near-white, so they read on any cover. */
private val Frost = Color.White.copy(alpha = 0.88f)

private const val WEEK_MS = 7L * 24 * 60 * 60 * 1000

/**
 * One game from your shelf for today, as a poster: its art across the top, its name in huge
 * lime type breaking out of the art into a deep green panel, a line on why today, then Play and
 * Details. The shuffle button deals another of today's picks.
 */
@Composable
fun GameOfTheDay(
    game: Game,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
    onAnother: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val shape = KasettoShapes.Block
    AnimatedContent(
        targetState = game,
        transitionSpec = { fadeIn(tween(350, delayMillis = 90)) togetherWith fadeOut(tween(90)) },
        contentKey = { it.id },
        label = "gameOfTheDay",
        modifier = modifier.padding(horizontal = Gutter.Block).clip(shape).background(Forest),
    ) { pick ->
        Column {
            Box(Modifier.fillMaxWidth().height(320.dp)) {
                GameCover(game = pick, shape = RectangleShape, modifier = Modifier.fillMaxSize())
                // Melts the art into the green, so the name can sit across the seam
                Box(
                    Modifier.align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(140.dp)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Forest)))
                )
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Tag(
                        "Today's pick",
                        container = Frost,
                        contentColor = Ink,
                        size = TagSize.Large,
                    )
                    Spacer(Modifier.weight(1f))
                    if (onAnother != null) {
                        RoundButton(
                            icon = Icons.Rounded.Shuffle,
                            contentDescription = "Another pick",
                            onClick = onAnother,
                            size = ControlSize.Medium.height,
                            container = Frost,
                            tint = Ink,
                            art = GameArt.Die,
                        )
                    }
                }
            }

            Column(
                Modifier.pullUp(64.dp).padding(start = BlockPadding, end = BlockPadding, bottom = BlockPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = pick.title.uppercase(),
                    style =
                        KasettoType.poster.copy(
                            fontSize = nameSize(pick.title).sp,
                            lineHeight = (nameSize(pick.title) * 0.9f).sp,
                            letterSpacing = (-1).sp,
                            color = Lime,
                        ),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Row {
                    Text(
                        pick.system.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Cream,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        lastPlayedText(pick.lastPlayedAt),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Cream.copy(alpha = 0.8f),
                    )
                }
                Text(reasonFor(pick), style = MaterialTheme.typography.bodyLarge, color = Cream)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton(
                        text = "Play",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = onPlay,
                        size = ControlSize.Large,
                        container = Lime,
                        contentColor = Ink,
                        modifier = Modifier.weight(1f),
                    )
                    PillButton(
                        text = "Details",
                        icon = Icons.Rounded.Info,
                        onClick = onDetails,
                        style = PillStyle.Outline,
                        size = ControlSize.Large,
                        contentColor = Cream,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** Huge for short names, smaller as they grow, so most fit in two or three lines. */
private fun nameSize(title: String): Int =
    when {
        title.length <= 10 -> 60
        title.length <= 18 -> 48
        title.length <= 28 -> 38
        else -> 30
    }

private fun reasonFor(game: Game): String {
    val lastPlayed = game.lastPlayedAt
    return when {
        lastPlayed == null -> "Still in the wrapper. Twenty minutes tonight?"
        System.currentTimeMillis() - lastPlayed > WEEK_MS -> "It's been a while. Worth another go?"
        else -> "You were just playing this. Pick up where you left off."
    }
}

/** Moves the content up by [by] and takes that much off its height, so nothing is left below. */
private fun Modifier.pullUp(by: Dp): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val pull = by.roundToPx()
        layout(placeable.width, (placeable.height - pull).coerceAtLeast(0)) { placeable.place(0, -pull) }
    }
