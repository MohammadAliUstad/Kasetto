package com.yugentech.kasetto.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import kotlin.math.PI
import kotlin.math.cos

/* The small building blocks Quill's screens share, carried over as they are. */

private const val SCRIM_STEPS = 16

/**
 * A top-bar scrim fading [color] from [topAlpha] to clear along a smoothstep curve, so it never
 * shows bands. [solidUntil] holds the top alpha for that fraction of the height first.
 */
fun smoothScrimBrush(color: Color, topAlpha: Float = 0.9f, solidUntil: Float = 0f): Brush =
    Brush.verticalGradient(
        colorStops =
            Array(SCRIM_STEPS + 1) { i ->
                val t = i / SCRIM_STEPS.toFloat()
                val f = ((t - solidUntil) / (1f - solidUntil)).coerceIn(0f, 1f)
                val eased = f * f * (3f - 2f * f)
                t to color.copy(alpha = topAlpha * (1f - eased))
            }
    )

@Composable
fun rememberSmoothScrimBrush(
    color: Color,
    topAlpha: Float = 0.9f,
    solidUntil: Float = 0f,
): Brush = remember(color, topAlpha, solidUntil) { smoothScrimBrush(color, topAlpha, solidUntil) }

/** [smoothScrimBrush] upside down, laid under the dock so pages dissolve away behind it. */
@Composable
fun rememberSmoothBottomScrimBrush(color: Color, bottomAlpha: Float = 0.95f): Brush =
    remember(color, bottomAlpha) {
        Brush.verticalGradient(
            colorStops =
                Array(SCRIM_STEPS + 1) { i ->
                    val t = i / SCRIM_STEPS.toFloat()
                    t to color.copy(alpha = bottomAlpha * t * t * (3f - 2f * t))
                }
        )
    }

private const val PULSE_MS = 1600L
private const val WAVE_DELAY_MS = 480L

/**
 * Quill's loading placeholder: a calm breath between two surface tones, lifting toward a hint of
 * primary, with placeholders further across the screen breathing later so a row pulses as a wave.
 */
fun Modifier.loadingPulse(): Modifier = composed {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val resting = scheme.surfaceContainerHigh
    val bright =
        lerp(scheme.surfaceContainerHighest, scheme.primary, if (isDark) 0.08f else 0.05f)
    val screenWidth = LocalWindowInfo.current.containerSize.width.toFloat().coerceAtLeast(1f)

    var originX by remember { mutableFloatStateOf(0f) }
    var frameTimeMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) withFrameMillis { frameTimeMs = it } }

    onGloballyPositioned { originX = it.positionInRoot().x }
        .drawBehind {
            val delay = (originX / screenWidth).coerceIn(0f, 1.5f) * WAVE_DELAY_MS
            val phase = ((frameTimeMs - delay) % PULSE_MS + PULSE_MS) % PULSE_MS / PULSE_MS
            val breath = (1f - cos(2f * PI.toFloat() * phase)) / 2f
            drawRect(lerp(resting, bright, breath))
        }
}

const val PRESSED_SCALE = 0.97f

/** Shrinks the element a touch while pressed and springs it back, so taps feel physical. */
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = PRESSED_SCALE,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            targetValue = if (pressed) pressedScale else 1f,
            animationSpec = spring(dampingRatio = 0.6f, stiffness = 600f),
            label = "pressScale",
        )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * How every tappable card and tile in the app responds: it shrinks a touch under the finger,
 * dims softly, and gives a light tap of haptics. [shape] clips the dim.
 */
fun Modifier.pressClickable(
    shape: Shape? = null,
    enabled: Boolean = true,
    pressedScale: Float = PRESSED_SCALE,
    onClick: () -> Unit,
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    pressScale(source, pressedScale)
        .then(if (shape != null) Modifier.clip(shape) else Modifier)
        .clickable(
            interactionSource = source,
            indication = LocalIndication.current,
            enabled = enabled,
            role = Role.Button,
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
            onClick()
        }
}

/**
 * A game's tap target: play on tap, details on a long press (with a firmer haptic), shrinking a
 * touch under the finger like every pressable thing in the app.
 */
fun Modifier.gameClickable(
    shape: Shape,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    pressScale(source)
        .clip(shape)
        .combinedClickable(
            interactionSource = source,
            indication = LocalIndication.current,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                onClick()
            },
            onLongClick =
                onLongClick?.let {
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        it()
                    }
                },
        )
}
