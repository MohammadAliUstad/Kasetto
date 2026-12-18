package com.yugentech.kasetto.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yugentech.kasetto.GameSystem
import com.yugentech.kasetto.game.ButtonColors
import com.yugentech.kasetto.game.ControlsTheme
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.KasettoShapes

/**
 * The on-screen controls' looks as a row of tiles, each a little dark game screen with a D-pad
 * and four face buttons painted in that theme (the SNES pad's, so Console shows its colours).
 * The picked one is ringed in flame.
 */
@Composable
fun ControlsThemePicker(
    selected: ControlsTheme,
    onSelect: (ControlsTheme) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Gutter.Page),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(ControlsTheme.entries, key = { it.name }) { theme ->
            val isSelected = theme == selected
            val ring by
                animateColorAsState(
                    if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                    label = "controlsRing",
                )
            Column(
                Modifier.width(132.dp)
                    .selectable(
                        selected = isSelected,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.RadioButton,
                    ) {
                        if (!isSelected) {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onSelect(theme)
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ControlsPreview(
                    theme,
                    Modifier.fillMaxWidth()
                        .height(84.dp)
                        .clip(KasettoShapes.Tile)
                        .border(if (isSelected) 2.5.dp else 1.dp, ring, KasettoShapes.Tile),
                )
                Text(
                    theme.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color =
                        if (isSelected) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** The game behind the preview: a dusk sky over green hills, so see-through themes read as such. */
private val PreviewSky = Brush.verticalGradient(listOf(Color(0xFF3B4A8C), Color(0xFF7C5BA6), Color(0xFFE38A6B)))
private val PreviewHills = Color(0xFF2E6B4A)

@Composable
private fun ControlsPreview(theme: ControlsTheme, modifier: Modifier) {
    val system = GameSystem.SNES
    val control = theme.control()
    val faces = system.faceButtons.mapIndexed { i, button -> theme.face(system, button.label, i) }
    Canvas(modifier) {
        drawRect(PreviewSky)
        drawCircle(PreviewHills, radius = size.width * 0.55f, center = Offset(size.width * 0.2f, size.height * 1.35f))
        drawCircle(PreviewHills.copy(alpha = 0.85f), radius = size.width * 0.5f, center = Offset(size.width * 0.85f, size.height * 1.4f))

        // The D-pad on the left
        val arm = size.height * 0.2f
        val padLeft = size.width * 0.1f
        val padTop = (size.height - arm * 3) / 2
        val corner = CornerRadius(arm * 0.25f)
        listOf(
                Offset(padLeft, padTop + arm) to Size(arm * 3, arm),
                Offset(padLeft + arm, padTop) to Size(arm, arm * 3),
            )
            .forEach { (at, extent) ->
                drawRoundRect(control.fill, at, extent, corner)
                drawRoundRect(control.rim, at, extent, corner, style = Stroke(1.dp.toPx()))
            }

        // The four face buttons on the right, in the SNES diamond: Y left, B bottom, X top, A right
        val r = size.height * 0.11f
        val cx = size.width * 0.74f
        val cy = size.height / 2
        val gap = r * 1.9f
        val places = listOf(Offset(cx - gap, cy), Offset(cx, cy + gap), Offset(cx, cy - gap), Offset(cx + gap, cy))
        faces.zip(places).forEach { (colors, at) -> drawFace(colors, at, r) }
    }
}

private fun DrawScope.drawFace(colors: ButtonColors, at: Offset, radius: Float) {
    drawCircle(colors.fill, radius, at)
    drawCircle(colors.rim, radius, at, style = Stroke(1.dp.toPx()))
    // A dot of the label's colour stands in for the letter
    drawCircle(colors.label, radius * 0.3f, at)
}
