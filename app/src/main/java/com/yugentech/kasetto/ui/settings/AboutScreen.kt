package com.yugentech.kasetto.ui.settings

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.MaterialTheme
import com.yugentech.kasetto.ui.components.BlockColor
import com.yugentech.kasetto.ui.components.ColorBlock
import com.yugentech.kasetto.ui.components.KasettoType
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.yugentech.kasetto.BuildConfig
import com.yugentech.kasetto.GameSystem
import com.yugentech.kasetto.ui.components.SectionHeader
import com.yugentech.kasetto.ui.components.SettingsListItem
import com.yugentech.kasetto.ui.components.SubScreenScaffold
import com.yugentech.kasetto.ui.components.SystemBadge
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.ArtImage
import com.yugentech.kasetto.ui.components.GameArt
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.ui.Alignment
import com.yugentech.kasetto.ui.components.KasettoShapes
import com.yugentech.theme.AppColorSchemes
import com.yugentech.theme.tokens.AppConstants
import kotlinx.coroutines.launch

private const val SUPPORT_EMAIL = AppConstants.SUPPORT_EMAIL
private const val THUMBNAILS_URL = AppConstants.THUMBNAILS_URL
private const val FLUENT_EMOJI_URL = "https://github.com/microsoft/fluentui-emoji"

private class AboutOption(
    val title: String,
    val subtitle: String?,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

/**
 * Quill's About screen for Kasetto: the app's card with its animated mark, the consoles it plays,
 * ways to get in touch, and credit for the box art.
 */
@Composable
fun AboutScreen(onBack: () -> Unit, onMoreApps: () -> Unit) {
    val context = LocalContext.current
    fun open(uri: String, action: String = Intent.ACTION_VIEW) {
        runCatching { context.startActivity(Intent(action, uri.toUri())) }
    }
    val connect =
        listOf(
            AboutOption("Contact us", "Questions, ideas or a game that won't boot", Icons.Rounded.Email) {
                open(SUPPORT_EMAIL, Intent.ACTION_SENDTO)
            },
            AboutOption("More from us", "Discover other apps we've built", Icons.Rounded.Apps, onMoreApps),
        )
    val credits =
        listOf(
            AboutOption(
                "Box art",
                "Covers come from the libretro thumbnails project",
                Icons.Rounded.Image,
            ) {
                open(THUMBNAILS_URL)
            },
            AboutOption(
                "Illustrations",
                "3D art from Microsoft's Fluent Emoji, under the MIT licence",
                Icons.Rounded.Palette,
            ) {
                open(FLUENT_EMOJI_URL)
            },
        )

    SubScreenScaffold(
        title = "About",
        subtitle = "The story behind Kasetto",
        onBack = onBack,
    ) { padding ->
        val row = Modifier.padding(horizontal = Gutter.Page)
        val block = Modifier.padding(horizontal = Gutter.Block)
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item { AppInfoCard(block) }

            item { SectionHeader("Plays", row) }
            item { ConsolesCard(block) }

            item { SectionHeader("Connect", row) }
            itemsIndexed(connect) { index, option ->
                SettingsListItem(
                    title = option.title,
                    subtitle = option.subtitle,
                    leadingIcon = option.icon,
                    index = index,
                    onClick = option.onClick,
                    modifier = row,
                )
            }

            item { SectionHeader("Credits", row) }
            itemsIndexed(credits) { index, option ->
                SettingsListItem(
                    title = option.title,
                    subtitle = option.subtitle,
                    leadingIcon = option.icon,
                    index = index,
                    onClick = option.onClick,
                    modifier = row,
                )
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

/** Kasetto itself, as a blossom block: its mark, its name set as a poster, the version and a line. */
@Composable
private fun AppInfoCard(modifier: Modifier) {
    val block = BlockColor.Blossom
    ColorBlock(block, modifier.fillMaxWidth().padding(top = 8.dp)) {
        KasettoMark(Modifier.size(84.dp))
        Spacer(Modifier.height(20.dp))
        Text("KASETTO", style = KasettoType.poster, color = block.ink)
        Text(
            text = "Version ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelLarge,
            color = block.ink.copy(alpha = 0.7f),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text =
                "Your cartridge shelf, in your pocket. Kasetto plays the games you've dumped from " +
                    "your own cartridges, with their box art, save states and a library worth browsing.",
            style = MaterialTheme.typography.bodyLarge,
            color = block.ink,
        )
    }
}

/** Every console Kasetto plays, as the badges its covers wear, and a word on where games come from. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConsolesCard(modifier: Modifier) {
    ColorBlock(BlockColor.Lime, modifier.fillMaxWidth()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GameSystem.entries.forEach { system -> SystemBadge(system) }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text =
                    "Kasetto doesn't come with any games. Add backups of cartridges you own, and " +
                        "it finds their box art for you.",
                style = MaterialTheme.typography.bodyLarge,
                color = BlockColor.Lime.ink,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            ArtImage(GameArt.Joystick, size = 72.dp, float = true)
        }
    }
}

/**
 * Kasetto's mark: a cartridge seated in a console slot. A tap ejects it and it drops back in with
 * a bounce and a click, the way you'd reseat a cart that wasn't reading.
 */
@Composable
fun KasettoMark(modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val lift = remember { Animatable(0f) }
    val scheme = MaterialTheme.colorScheme
    val shell = scheme.primary
    val ridge = scheme.onPrimary.copy(alpha = 0.35f)
    val stripe = scheme.tertiary
    val slot = scheme.onPrimaryContainer

    Box(
        modifier
            .clip(KasettoShapes.Tile)
            .background(scheme.primaryContainer)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (lift.isRunning) return@clickable
                haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                scope.launch {
                    lift.animateTo(1f, tween(220))
                    var seated = false
                    lift.animateTo(
                        0f,
                        spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow),
                    ) {
                        // The click as it first seats
                        if (!seated && value <= 0f) {
                            seated = true
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        }
                    }
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val slotTop = size.height * 0.74f
            // The cartridge rises out of the slot, clipped by it so it looks seated
            clipRect(bottom = slotTop + size.height * 0.02f) {
                translate(top = -lift.value * size.height * 0.2f) {
                    drawCartridge(shell, ridge, stripe)
                }
            }
            // The slot itself
            val slotWidth = size.width * 0.68f
            drawRoundRect(
                color = slot.copy(alpha = 0.85f),
                topLeft = Offset((size.width - slotWidth) / 2, slotTop),
                size = Size(slotWidth, size.height * 0.07f),
                cornerRadius = CornerRadius(size.height * 0.035f),
            )
        }
    }
}

private fun DrawScope.drawCartridge(shell: Color, ridge: Color, stripe: Color) {
    val w = size.width * 0.5f
    val h = size.height * 0.62f
    val left = (size.width - w) / 2
    val top = size.height * 0.16f
    val r = w * 0.1f
    val notch = w * 0.2f

    // A cart's shell with its top-right corner cut, as handheld carts have
    val body =
        Path().apply {
            moveTo(left + r, top)
            lineTo(left + w - notch, top)
            lineTo(left + w, top + notch)
            lineTo(left + w, top + h)
            lineTo(left, top + h)
            lineTo(left, top + r)
            quadraticTo(left, top, left + r, top)
            close()
        }
    drawPath(body, shell)

    // Grip ridges
    repeat(3) { i ->
        drawRoundRect(
            color = ridge,
            topLeft = Offset(left + w * 0.18f, top + h * (0.09f + i * 0.07f)),
            size = Size(w * 0.46f, h * 0.03f),
            cornerRadius = CornerRadius(h * 0.015f),
        )
    }

    // The paper label, with a stripe in the accent colour and two lines of "text"
    val labelTop = top + h * 0.34f
    val labelSize = Size(w * 0.76f, h * 0.42f)
    val labelLeft = left + (w - labelSize.width) / 2
    drawRoundRect(
        color = AppColorSchemes.Cream,
        topLeft = Offset(labelLeft, labelTop),
        size = labelSize,
        cornerRadius = CornerRadius(w * 0.06f),
    )
    drawRect(
        color = stripe,
        topLeft = Offset(labelLeft, labelTop + labelSize.height * 0.16f),
        size = Size(labelSize.width, labelSize.height * 0.18f),
    )
    listOf(0.55f to 0.7f, 0.74f to 0.45f).forEach { (y, length) ->
        drawRoundRect(
            color = AppColorSchemes.Ink.copy(alpha = 0.35f),
            topLeft = Offset(labelLeft + labelSize.width * 0.12f, labelTop + labelSize.height * y),
            size = Size(labelSize.width * length, labelSize.height * 0.08f),
            cornerRadius = CornerRadius(labelSize.height * 0.04f),
        )
    }
}
