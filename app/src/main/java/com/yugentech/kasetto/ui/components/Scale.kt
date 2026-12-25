package com.yugentech.kasetto.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.yugentech.theme.LocalPalette
import com.yugentech.theme.Palette
import com.yugentech.theme.Vermilion
import kotlin.math.roundToInt

/*
 * The tuning scale, Kasetto's one signature: ruled ticks with a vermilion needle, as on an old
 * radio. It tunes between games on Play and sets anything that has a range.
 */

private const val LONG_TICK = 0.62f
private const val SHORT_TICK = 0.34f

/** One tick standing on the bottom edge at [x]; [lit] ones are behind the needle on a filled scale. */
fun DrawScope.drawTick(palette: Palette, x: Float, isLong: Boolean, lit: Boolean = false, bottom: Float = size.height, height: Float = size.height) {
    val width = 1.5.dp.toPx()
    val length = height * if (isLong) LONG_TICK else SHORT_TICK
    drawRect(
        color = if (lit) palette.ink else palette.pale.copy(alpha = if (isLong) 0.75f else 0.42f),
        topLeft = Offset(x - width / 2, bottom - length),
        size = Size(width, length),
    )
}

/** The needle: a thin vermilion bar from [top] to [bottom]. */
fun DrawScope.drawNeedle(x: Float, top: Float = 0f, bottom: Float = size.height) {
    val width = 3.dp.toPx()
    drawRoundRect(Vermilion, Offset(x - width / 2, top), Size(width, bottom - top), CornerRadius(width / 2))
}

/**
 * A setting with a range: its name, its value in vermilion, and the scale to drag or tap. It
 * stops at [stops] places, 0 to `stops - 1`, and calls [onChange] as it passes each one. A
 * [filled] scale lights the ticks up to the needle, for amounts such as volume.
 */
@Composable
fun ScaleSetting(
    label: String,
    valueText: String,
    stop: Int,
    stops: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    /** Names for the stops, set under the scale. */
    marks: List<String> = emptyList(),
) {
    val palette = LocalPalette.current
    val haptic = LocalHapticFeedback.current
    val currentStop by rememberUpdatedState(stop)
    val change by rememberUpdatedState(onChange)
    val last = stops - 1
    val needle = remember { Animatable(stop / last.toFloat()) }
    var held by remember { mutableStateOf(false) }
    // Under the finger while it's held; let go, the needle settles on its stop from there
    var under by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(stop, held) {
        if (held) return@LaunchedEffect
        under?.let { needle.snapTo(it) }
        under = null
        needle.animateTo(stop / last.toFloat(), tween(180))
    }

    fun moveTo(fraction: Float, drag: Boolean = true) {
        val at = fraction.coerceIn(0f, 1f)
        if (drag) under = at
        val next = (at * last).roundToInt()
        if (next != currentStop) {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            change(next)
        }
    }

    Column(
        modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = label
                stateDescription = valueText
                progressBarRangeInfo = ProgressBarRangeInfo(stop.toFloat(), 0f..last.toFloat(), (stops - 2).coerceAtLeast(0))
                setProgress { to ->
                    val next = to.roundToInt().coerceIn(0, last)
                    (next != currentStop).also { if (it) change(next) }
                }
            }
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = palette.ink)
            Text(valueText, style = MaterialTheme.typography.titleMedium, color = palette.accent)
        }
        Canvas(
            Modifier.fillMaxWidth()
                .height(50.dp)
                .pointerInput(stops) {
                    val inset = EDGE.toPx()
                    fun at(x: Float) = (x - inset) / (size.width - 2 * inset)
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        // Sideways only, so a page can still be scrolled from on top of a scale
                        val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                        if (slop == null) {
                            val up = currentEvent.changes.firstOrNull { it.id == down.id }
                            if (up != null && !up.pressed && !up.isConsumed) {
                                moveTo(at(up.position.x), drag = false)
                            }
                            return@awaitEachGesture
                        }
                        held = true
                        moveTo(at(slop.position.x))
                        horizontalDrag(slop.id) {
                            moveTo(at(it.position.x))
                            it.consume()
                        }
                        held = false
                    }
                }
        ) {
            val inset = EDGE.toPx()
            val span = size.width - 2 * inset
            val fraction = under ?: needle.value
            // The ticks are a multiple of the stops, so every stop has a long tick of its own
            val perStop = (TICKS / last).coerceAtLeast(1)
            val count = perStop * last
            val every = if (last > 8) count / 8f else perStop.toFloat()
            val height = 38.dp.toPx()
            for (i in 0..count) {
                val x = inset + span * i / count
                val isLong = if (last > 8) i % every.roundToInt().coerceAtLeast(1) == 0 else i % perStop == 0
                drawTick(palette, x, isLong, lit = filled && i / count.toFloat() <= fraction, height = height)
            }
            drawNeedle(inset + span * fraction, top = size.height - height)
        }
        if (marks.isNotEmpty()) Marks(marks)
    }
}

/** The marks under a scale, each centred on its stop but kept inside the scale's ends. */
@Composable
private fun Marks(marks: List<String>) {
    val palette = LocalPalette.current
    Layout(
        content = { marks.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.pale) } },
        modifier = Modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val placed = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
        val gap = 6.dp.roundToPx()
        layout(constraints.maxWidth, gap + (placed.maxOfOrNull { it.height } ?: 0)) {
            placed.forEachIndexed { i, mark ->
                val centre = constraints.maxWidth * i / (placed.size - 1).coerceAtLeast(1)
                mark.placeRelative((centre - mark.width / 2).coerceIn(0, constraints.maxWidth - mark.width), gap)
            }
        }
    }
}

/** Seven days as bars standing on the scale, the tallest the most played; [today] has the needle. */
@Composable
fun WeekScale(minutes: List<Long>, today: Int, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    val most = minutes.maxOrNull()?.coerceAtLeast(1) ?: 1
    Box(modifier.fillMaxWidth().height(96.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val day = size.width / minutes.size
            val perDay = 6
            val rule = 30.dp.toPx()
            minutes.forEachIndexed { index, played ->
                val centre = day * (index + 0.5f)
                for (t in 0 until perDay) {
                    drawTick(palette, day * index + day * t / perDay + day / perDay / 2, isLong = false, height = rule)
                }
                if (played > 0) {
                    val height = rule * 0.6f + (size.height - rule * 0.6f) * played / most
                    val width = 8.dp.toPx()
                    drawRoundRect(
                        if (index == today) Vermilion else palette.ink,
                        Offset(centre - width / 2, size.height - height),
                        Size(width, height),
                        CornerRadius(2.dp.toPx()),
                    )
                } else if (index == today) {
                    drawNeedle(centre, top = size.height - rule)
                }
            }
        }
    }
}

private const val TICKS = 56
private val EDGE = 1.5.dp
