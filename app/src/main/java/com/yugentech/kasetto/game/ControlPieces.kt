package com.yugentech.kasetto.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * What the on-screen controls look like, without what they do, so the game and the preview in
 * Settings draw the very same pieces.
 */

private fun ButtonColors.brush(isPressed: Boolean): Brush =
    if (isPressed) SolidColor(pressed) else Brush.verticalGradient(listOf(fill, fillLow))

/** A round face button, sitting in its well. */
@Composable
fun FaceKey(label: String, colors: ButtonColors, size: Dp, isPressed: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .drawBehind {
                // The well reaches past the key, into the space the layouts leave between them
                val ring = 6.dp.toPx() * (size / 62.dp)
                if (colors.well.alpha > 0f) {
                    drawCircle(colors.well, this.size.width / 2 + ring)
                    drawCircle(colors.rim.copy(alpha = 0.16f), this.size.width / 2 + ring, style = Stroke(1.dp.toPx()))
                }
            }
            .clip(CircleShape)
            .background(colors.brush(isPressed))
            .border(1.2.dp, colors.rim, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (label in SHAPES) {
            Canvas(Modifier.size(size * 0.36f)) { drawShape(label, colors.label) }
        } else {
            Text(label, color = colors.label, fontSize = (size.value * 0.36f).sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

private val SHAPES = setOf("△", "○", "✕", "□")

/** PlayStation's button shapes, drawn, as the typeface has them at four different sizes. */
private fun DrawScope.drawShape(shape: String, color: Color) {
    val line = size.width * 0.12f
    val stroke = Stroke(line, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val low = line / 2
    val high = size.width - low
    when (shape) {
        "○" -> drawCircle(color, size.width / 2 - low, style = stroke)
        "□" -> {
            val inset = size.width * 0.08f + low
            drawRect(color, Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2), style = stroke)
        }
        "△" ->
            drawPath(
                Path().apply {
                    moveTo(center.x, low)
                    lineTo(high, size.height * 0.86f)
                    lineTo(low, size.height * 0.86f)
                    close()
                },
                color,
                style = stroke,
            )
        else -> {
            val inset = size.width * 0.08f + low
            val end = size.width - inset
            drawLine(color, Offset(inset, inset), Offset(end, end), line, StrokeCap.Round)
            drawLine(color, Offset(end, inset), Offset(inset, end), line, StrokeCap.Round)
        }
    }
}

/** A flat key with a word on it: L, R, Start, Select. */
@Composable
fun SlabKey(label: String, colors: ButtonColors, width: Dp, height: Dp, isPressed: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier.size(width, height).clip(shape).background(colors.brush(isPressed)).border(1.dp, colors.rim, shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = colors.label, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** The D-pad: a cross in a round well, a tick on each arm, the arms being pressed lit. */
@Composable
fun DPadKey(colors: ButtonColors, x: Int, y: Int, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        // Drawn on a 172-wide square: a well of 86, the cross 144 across with arms 54 wide
        val unit = size.width / 172f
        if (colors.well.alpha > 0f) {
            drawCircle(colors.well)
            drawCircle(colors.rim.copy(alpha = 0.18f), size.width / 2 - 0.5.dp.toPx(), style = Stroke(1.dp.toPx()))
        }
        val start = 14f * unit
        val end = 158f * unit
        val low = 59f * unit
        val high = 113f * unit
        val radius = CornerRadius(7f * unit)
        val across = Path().apply { addRoundRect(RoundRect(Rect(start, low, end, high), radius)) }
        val down = Path().apply { addRoundRect(RoundRect(Rect(low, start, high, end), radius)) }
        val cross = Path().apply { op(across, down, PathOperation.Union) }
        drawPath(cross, Brush.verticalGradient(listOf(colors.fill, colors.fillLow), start, end))
        clipPath(cross) {
            if (x != 0) drawRect(colors.pressed, Offset(if (x > 0) high else start, low), Size(low - start, high - low))
            if (y != 0) drawRect(colors.pressed, Offset(low, if (y > 0) high else start), Size(high - low, low - start))
        }
        drawPath(cross, colors.rim, style = Stroke(1.2.dp.toPx()))
        drawArmTicks(colors.label, unit)
        drawCircle(colors.well.takeIf { it.alpha > 0f }?.copy(alpha = 0.55f) ?: colors.rim.copy(alpha = 0.2f), 13f * unit)
    }
}

private fun DrawScope.drawArmTicks(color: Color, unit: Float) {
    val width = 2.4f * unit
    val mark = color.copy(alpha = color.alpha * 0.75f)
    val middle = size.width / 2
    fun tick(from: Offset, to: Offset) = drawLine(mark, from, to, width, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    tick(Offset(middle, 26f * unit), Offset(middle, 39f * unit))
    tick(Offset(middle, 133f * unit), Offset(middle, 146f * unit))
    tick(Offset(26f * unit, middle), Offset(39f * unit, middle))
    tick(Offset(133f * unit, middle), Offset(146f * unit, middle))
}

/** An analog stick in the D-pad's well, its cap moved by [push] (each axis -1 to 1). */
@Composable
fun StickKey(colors: ButtonColors, push: Offset, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val rim = Stroke(1.2.dp.toPx())
        val radius = size.width / 2
        drawCircle(colors.well.takeIf { it.alpha > 0f } ?: colors.fill, radius)
        drawCircle(colors.rim, radius - rim.width / 2, style = rim)
        val cap = center + push * (size.width * STICK_REACH)
        val capRadius = radius * 0.46f
        if (push == Offset.Zero) drawCircle(Brush.verticalGradient(listOf(colors.fill, colors.fillLow), cap.y - capRadius, cap.y + capRadius), capRadius, cap)
        else drawCircle(colors.pressed, capRadius, cap)
        drawCircle(colors.rim, capRadius, cap, style = rim)
    }
}

/** How far the stick's cap travels, as a share of its size. */
internal const val STICK_REACH = 0.27f
