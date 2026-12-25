package com.yugentech.kasetto.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.unit.dp
import com.yugentech.kasetto.GameSystem
import com.yugentech.theme.LocalPalette

/**
 * Where the picture goes on the game screen, in pixels. The same numbers place the emulator's
 * view and the hole the console face leaves for it.
 */
data class PictureFrame(val picture: Rect, val surround: Rect, val upright: Boolean) {
    companion object {
        /** Room along the top for pause, rewind and fast-forward when the phone's upright. */
        const val TOOLS_DP = 56f
        private const val SURROUND_UPRIGHT_DP = 9f
        private const val SURROUND_WIDE_DP = 8f

        /**
         * Upright, the picture is as wide as the phone, under the tools; on its side, as tall as
         * it, in the middle. [cutoutTop] is what the camera takes off the top.
         */
        fun of(aspect: Float, width: Float, height: Float, density: Float, cutoutTop: Float): PictureFrame {
            if (height > width) {
                val pad = SURROUND_UPRIGHT_DP * density
                val top = cutoutTop + TOOLS_DP * density
                // Never so tall that the controls lose their half
                val pictureHeight = minOf((width - pad * 2) / aspect, height * 0.46f - top).coerceAtLeast(1f)
                val pictureWidth = pictureHeight * aspect
                val left = (width - pictureWidth) / 2
                val picture = Rect(left, top + pad, left + pictureWidth, top + pad + pictureHeight)
                return PictureFrame(picture, Rect(0f, top, width, picture.bottom + pad), upright = true)
            }
            val pad = SURROUND_WIDE_DP * density
            val pictureHeight = minOf(height - pad * 2, (width - pad * 2) / aspect).coerceAtLeast(1f)
            val pictureWidth = pictureHeight * aspect
            val picture = Rect(Offset((width - pictureWidth) / 2, (height - pictureHeight) / 2), Size(pictureWidth, pictureHeight))
            return PictureFrame(picture, Rect(picture.left - pad, 0f, picture.right + pad, height), upright = false)
        }
    }
}

/** The picture's width against its height, as the console showed it. */
val GameSystem.pictureAspect: Float
    get() =
        when (this) {
            GameSystem.GBA -> 3f / 2f
            GameSystem.GB, GameSystem.GBC -> 10f / 9f
            else -> 4f / 3f
        }

/** The console the game plays in: the case in the game's colour, with the screen set into it. */
@Composable
fun ConsoleFace(frame: PictureFrame, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    Canvas(modifier.fillMaxSize()) {
        val corner = CornerRadius((if (frame.upright) 14.dp else 16.dp).toPx())
        val hole = RoundRect(frame.picture, corner)
        fun around(outer: Rect) =
            Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(outer)
                addRoundRect(hole)
            }
        drawPath(around(Rect(Offset.Zero, size)), palette.base)
        drawPath(around(frame.surround), palette.sunk)

        // The surround is sunk: shadow along its top (or sides), light on the lip beyond it
        val lip = palette.pale.copy(alpha = 0.25f)
        val line = 1.dp.toPx()
        val shade = 5.dp.toPx()
        val s = frame.surround
        if (frame.upright) {
            drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent), s.top, s.top + shade), s.topLeft, Size(s.width, shade))
            drawRect(lip, Offset(0f, s.bottom), Size(s.width, line))
        } else {
            drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent), s.left, s.left + shade), s.topLeft, Size(shade, s.height))
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)), s.right - shade, s.right), Offset(s.right - shade, 0f), Size(shade, s.height))
            drawRect(lip, Offset(s.left - line, 0f), Size(line, s.height))
            drawRect(lip, Offset(s.right, 0f), Size(line, s.height))
        }
    }
}
