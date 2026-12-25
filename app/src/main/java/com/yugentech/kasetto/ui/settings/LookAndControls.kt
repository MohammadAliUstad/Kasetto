package com.yugentech.kasetto.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.yugentech.kasetto.GameSystem
import com.yugentech.kasetto.game.ControlsSize
import com.yugentech.kasetto.game.ControlsTheme
import com.yugentech.kasetto.game.DPadKey
import com.yugentech.kasetto.game.FaceKey
import com.yugentech.kasetto.game.MIN_STRENGTH
import com.yugentech.kasetto.game.PlayOptions
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.KasettoShapes
import com.yugentech.kasetto.ui.components.ScaleSetting
import com.yugentech.kasetto.ui.components.pickedRing
import com.yugentech.kasetto.ui.components.sunk
import com.yugentech.theme.LocalPalette
import com.yugentech.theme.Tint

private const val STRENGTH_STEP = 5

/** The on-screen controls exactly as they'll be in a game, changing as the settings under them do. */
@Composable
fun ControlsPreview(theme: ControlsTheme, options: PlayOptions, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    val density = LocalDensity.current
    val system = GameSystem.NES
    Box(modifier.fillMaxWidth().height(172.dp).sunk(RectangleShape).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        // The well's own colour is the band's, so the pieces stand straight on it
        CompositionLocalProvider(LocalDensity provides Density(density.density * options.size.scale, 1f)) {
            // Room for the wells' rings, which fading would cut off at the row's edge
            Row(Modifier.alpha(options.strength / 100f).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(62.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(126.dp)) { DPadKey(theme.control(palette), 0, 0) }
                Box(Modifier.size(128.dp, 104.dp)) {
                    system.faceButtons.forEachIndexed { i, button ->
                        FaceKey(
                            button.label,
                            theme.face(palette, system, button.label, i),
                            56.dp,
                            isPressed = false,
                            modifier = Modifier.offset(x = 72.dp * i, y = 48.dp * (1 - i)),
                        )
                    }
                }
            }
        }
    }
}

/** The controls' size and strength, on two scales. */
@Composable
fun ControlsScales(options: PlayOptions, onChange: ((PlayOptions) -> PlayOptions) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        ScaleSetting(
            label = "Button size",
            valueText = options.size.label,
            stop = options.size.ordinal,
            stops = ControlsSize.entries.size,
            onChange = { stop -> onChange { it.copy(size = ControlsSize.entries[stop]) } },
        )
        ScaleSetting(
            label = "Button strength",
            valueText = "${options.strength}%",
            stop = (options.strength - MIN_STRENGTH) / STRENGTH_STEP,
            stops = (100 - MIN_STRENGTH) / STRENGTH_STEP + 1,
            onChange = { stop -> onChange { it.copy(strength = MIN_STRENGTH + stop * STRENGTH_STEP) } },
            filled = true,
        )
    }
}

/** The styles the buttons come in, each as a D-pad and two keys on the case. */
@Composable
fun ControlsStylePicker(selected: ControlsTheme, onSelect: (ControlsTheme) -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    LazyRow(
        modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Gutter.Page),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(ControlsTheme.entries, key = { it.name }) { theme ->
            val isPicked = theme == selected
            Column(
                Modifier.width(112.dp).selectable(isPicked, interactionSource = null, indication = null, role = Role.RadioButton) {
                    if (!isPicked) {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSelect(theme)
                    }
                }
            ) {
                Box(
                    Modifier.fillMaxWidth()
                        .height(76.dp)
                        .pickedRing(isPicked, palette.accent, palette.pale.copy(alpha = 0.25f))
                        .clip(KasettoShapes.Small)
                        .background(palette.raised),
                    contentAlignment = Alignment.Center,
                ) {
                    CompositionLocalProvider(LocalDensity provides Density(density.density * 0.42f, 1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(112.dp)) { DPadKey(theme.control(palette), 0, 0) }
                            Box(Modifier.size(104.dp, 92.dp)) {
                                GameSystem.SNES.faceButtons.take(2).forEachIndexed { i, button ->
                                    FaceKey("", theme.face(palette, GameSystem.SNES, button.label, i), 46.dp, false, Modifier.offset(x = 56.dp * i, y = 44.dp * (1 - i)))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(theme.label, style = MaterialTheme.typography.bodyMedium, color = if (isPicked) palette.ink else palette.pale, maxLines = 1)
            }
        }
    }
}

/** The app's colour: the game's own, or one for everything. Null is by game. */
@Composable
fun TintPicker(selected: Tint?, onSelect: (Tint?) -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    val haptic = LocalHapticFeedback.current
    Column(modifier.fillMaxWidth()) {
        Text("Colour", style = MaterialTheme.typography.titleMedium, color = palette.ink)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (listOf<Tint?>(null) + Tint.entries).forEach { tint ->
                val isPicked = tint == selected
                Column(
                    Modifier.weight(1f).selectable(isPicked, interactionSource = null, indication = null, role = Role.RadioButton) {
                        if (!isPicked) {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onSelect(tint)
                        }
                    }
                ) {
                    Box(
                        Modifier.fillMaxWidth()
                            .height(62.dp)
                            .pickedRing(isPicked, palette.accent, palette.pale.copy(alpha = 0.25f))
                            .clip(KasettoShapes.Small)
                            .then(if (tint == null) Modifier.everyTint() else Modifier.background(tint.swatch))
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        tint?.label ?: "By game",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPicked) palette.ink else palette.pale,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Three of the colours in slanted bands, for "By game". */
private fun Modifier.everyTint(): Modifier = drawBehind {
    val bands = listOf(Tint.Green, Tint.Oxblood, Tint.Ink)
    val run = size.width + size.height
    bands.forEachIndexed { i, tint ->
        val from = run * i / bands.size
        val to = run * (i + 1) / bands.size
        // Each band is the slice between two 45° lines, drawn from its start on to the far corner
        val slice =
            Path().apply {
                moveTo(from, 0f)
                lineTo(to + 1f, 0f)
                lineTo(to + 1f - size.height, size.height)
                lineTo(from - size.height, size.height)
                close()
            }
        drawPath(slice, tint.swatch)
    }
}
