package com.yugentech.kasetto.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.RoundedRectangularShape
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.kyant.backdrop.shadow.Shadow as GlassShadow

/*
 * Mynt's liquid glass, for Kasetto's dock: on Android 13+ the page behind is lensed, blurred and
 * tinted through the glass; before that, a frosted haze blur; with neither, a flat frost.
 */

private val GlassInk = Color(0xFF141210)
private val GlassFrost = Color(0xFFFBF8F2)
private val ShadowInk = Color(0xFF1C1610)

val isDarkScheme: Boolean
    @Composable get() = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** The glass's own tint: frost in light, ink in dark. */
@Composable
fun glassFill(): Color = if (isDarkScheme) GlassInk else GlassFrost

/** What sits on the glass. */
@Composable
fun glassContent(): Color = if (isDarkScheme) Color.White else GlassInk

val liquidGlassSupported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

/** What the glass sees through: the page, captured for the lens and for the haze fallback. */
@Stable
class GlassSource(val backdrop: LayerBackdrop, val hazeState: HazeState)

@Composable
fun rememberGlassSource(): GlassSource {
    val backdrop = rememberLayerBackdrop()
    val hazeState = rememberHazeState()
    return remember(backdrop, hazeState) { GlassSource(backdrop, hazeState) }
}

/** Marks the page the glass floats over. [color] fills behind it, so the glass never sees through. */
fun Modifier.glassSource(source: GlassSource, color: Color): Modifier =
    hazeSource(source.hazeState).layerBackdrop(source.backdrop).background(color)

@Composable
private fun Modifier.liquidGlass(
    backdrop: LayerBackdrop,
    shape: RoundedRectangularShape,
    refractionHeight: Dp,
    refractionAmount: Dp,
): Modifier {
    val dark = isDarkScheme
    val tint = glassFill().copy(alpha = if (dark) 0.58f else 0.42f)
    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            blur(6.dp.toPx())
            lens(refractionHeight.toPx(), refractionAmount.toPx(), depthEffect = true)
        },
        highlight = { Highlight.Default },
        shadow = {
            if (dark) null
            else GlassShadow(radius = 26.dp, offset = DpOffset(0.dp, 8.dp), color = ShadowInk.copy(alpha = 0.14f))
        },
        onDrawSurface = { drawRect(tint) },
    )
}

@Composable
private fun glassHazeStyle(): HazeStyle {
    val dark = isDarkScheme
    return HazeStyle(
        backgroundColor = MaterialTheme.colorScheme.background,
        tints = listOf(HazeTint(glassFill().copy(alpha = if (dark) 0.62f else 0.48f))),
        blurRadius = 22.dp,
        noiseFactor = 0f,
        fallbackTint = HazeTint(glassFill()),
    )
}

/**
 * The dock's glass, in [liquidShape] where liquid glass runs and [shape] where it falls back to
 * a frosted blur (or a flat frost without a [source]).
 */
@Composable
fun Modifier.dockGlass(
    source: GlassSource?,
    liquidShape: RoundedRectangularShape,
    shape: Shape,
    refractionHeight: Dp = 18.dp,
    refractionAmount: Dp = 28.dp,
): Modifier {
    val dark = isDarkScheme
    return if (source != null && liquidGlassSupported) {
        liquidGlass(source.backdrop, liquidShape, refractionHeight, refractionAmount)
    } else {
        val rim = if (dark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f)
        dropShadow(
                shape,
                Shadow(
                    radius = 30.dp,
                    color = ShadowInk.copy(alpha = if (dark) 0f else 0.12f),
                    offset = DpOffset(0.dp, 10.dp),
                ),
            )
            .clip(shape)
            .then(
                if (source != null) Modifier.hazeEffect(state = source.hazeState, style = glassHazeStyle())
                else Modifier.background(glassFill())
            )
            .border(1.dp, rim, shape)
    }
}
