package com.yugentech.kasetto.game

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yugentech.kasetto.ui.components.BlockColor
import com.yugentech.kasetto.ui.components.GameArt
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.KasettoShapes
import com.yugentech.kasetto.ui.components.Tag
import com.yugentech.kasetto.ui.components.TagSize
import com.yugentech.kasetto.ui.components.softFill
import com.yugentech.kasetto.ui.components.KasettoType
import com.yugentech.kasetto.ui.components.PillButton
import com.yugentech.kasetto.ui.components.PillStyle
import com.yugentech.kasetto.ui.components.StateLayout
import com.yugentech.kasetto.ui.components.pressScale

/**
 * The pause menu, in the app's design language: a big rounded paper block on the dimmed game,
 * the page's title in the display face, an open list of rows each with an icon, and the current
 * row filled ink like a picked pill. Built for
 * a pad first: the selection is what the d-pad moves, and the footer shows which face buttons do
 * what. Everything it shows comes from [GameMenu].
 */
@Composable
fun GameMenuOverlay(menu: GameMenu) {
    AnimatedVisibility(
        visible = menu.isOpen,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(150)),
    ) {
        BoxWithConstraints(
            modifier =
                Modifier.fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    // Swallow taps on the dimmed game so they don't reach anything underneath
                    .clickable(interactionSource = null, indication = null) {},
            contentAlignment = Alignment.Center,
        ) {
            val maxCardHeight = maxHeight - 32.dp
            Box(
                Modifier.widthIn(max = 460.dp)
                    .fillMaxWidth(0.9f)
                    .heightIn(max = maxCardHeight)
                    .clip(KasettoShapes.Block)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                AnimatedContent(
                    targetState = menu.capture,
                    transitionSpec = {
                        (fadeIn(tween(200, delayMillis = 60)) + scaleIn(initialScale = 0.94f))
                            .togetherWith(fadeOut(tween(60)))
                    },
                    contentKey = { it != null },
                    label = "menuCapture",
                ) { capture ->
                    if (capture != null) {
                        CapturePrompt(capture, onCancel = { menu.cancelCapture() })
                    } else {
                        MenuPage(menu)
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuPage(menu: GameMenu) {
    val rows = menu.items()
    val listState = rememberLazyListState()
    LaunchedEffect(menu.selected, rows.size) {
        if (rows.isNotEmpty()) {
            listState.animateScrollToItem(menu.selected.coerceIn(0, rows.lastIndex))
        }
    }

    Column(modifier = Modifier.padding(top = Gutter.Sheet, bottom = 16.dp)) {
        Column(modifier = Modifier.padding(horizontal = Gutter.Sheet)) {
            // The eyebrow says where you are; on the main page the title already does
            if (!menu.title.equals("Paused", ignoreCase = true)) {
                Text(text = "PAUSED", style = KasettoType.eyebrow, color = MaterialTheme.colorScheme.primary)
            }
            AnimatedContent(
                targetState = menu.title,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(100)) },
                label = "menuTitle",
            ) { title ->
                Text(
                    text = title,
                    style = KasettoType.blockTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val notice = menu.notice
            AnimatedVisibility(visible = notice != null) {
                Tag(
                    text = notice.orEmpty(),
                    container = BlockColor.Blossom.fill,
                    contentColor = BlockColor.Blossom.ink,
                    size = TagSize.Large,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false).padding(top = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            itemsIndexed(rows) { index, item ->
                if (item.header) {
                    Text(
                        text = item.label.uppercase(),
                        style = KasettoType.eyebrow,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = Gutter.Sheet + 4.dp, top = 14.dp, bottom = 4.dp),
                    )
                    return@itemsIndexed
                }
                MenuRow(
                    item = item,
                    isSelected = index == menu.selected,
                    shape = RoundedCornerShape(50),
                    onClick = { menu.select(index) },
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = Gutter.Sheet, end = Gutter.Sheet, top = 12.dp),
        ) {
            ButtonHint(glyph = "A", label = "Select", color = Color(0xFF3FA34D))
            ButtonHint(glyph = "B", label = "Back", color = Color(0xFFD64541))
            Text(
                text = "D-pad to move",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MenuRow(
    item: MenuItem,
    isSelected: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val active = isSelected && item.enabled
    val container by
        animateColorAsState(
            if (active) colors.onSurface else Color.Transparent,
            label = "menuRowContainer",
        )
    val content =
        when {
            !item.enabled -> colors.onSurfaceVariant.copy(alpha = 0.5f)
            active -> colors.surface
            item.destructive -> colors.error
            else -> colors.onSurface
        }
    val interaction = remember { MutableInteractionSource() }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier.fillMaxWidth()
                .padding(horizontal = 14.dp)
                .pressScale(interaction)
                .clip(shape)
                .background(container)
                .clickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    enabled = item.enabled,
                    onClick = onClick,
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Icon(
            imageVector = item.icon ?: Icons.Rounded.SportsEsports,
            contentDescription = null,
            tint =
                when {
                    active && item.destructive -> colors.error
                    active -> colors.primary
                    item.destructive -> colors.error
                    item.enabled -> colors.onSurfaceVariant
                    else -> content
                },
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = item.label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        item.detail?.let { detail ->
            Tag(
                text = detail,
                container = if (active) colors.primary else softFill(),
                contentColor = if (active) colors.onPrimary else colors.onSurfaceVariant,
            )
        }
    }
}

/** A face button as the pad shows it: a coloured disc with its letter, then what it does. */
@Composable
private fun ButtonHint(glyph: String, label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(20.dp).clip(CircleShape).background(color),
        ) {
            Text(
                text = glyph,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CapturePrompt(capture: Capture, onCancel: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(bottom = 16.dp),
    ) {
        Box(Modifier.heightIn(max = 260.dp)) {
            StateLayout(
                art = GameArt.Joystick,
                title = "Press a button",
                message = "on ${capture.deviceName} for ${capture.buttonName}",
                bloom = true,
                iconSize = 36.dp,
            )
        }
        PillButton(text = "Cancel", onClick = onCancel, style = PillStyle.Secondary)
    }
}
