package com.yugentech.kasetto.ui.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.kasetto.ui.components.BlockColor
import com.yugentech.kasetto.ui.components.BlockPadding
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.KasettoShapes
import com.yugentech.kasetto.ui.components.RoundButton
import com.yugentech.theme.AppColorSchemes
import com.yugentech.kasetto.ui.components.KasettoType
import androidx.compose.material3.MaterialTheme

// The drawing's own accents; the paper and ink follow the theme
private val Pink = BlockColor.Blossom.fill
private val Ink = BlockColor.Blossom.ink
private val SoftPink = Color(0xFFF7A8CB)
private val Lavender = Color(0xFFB9C8FF)
private val Lime = AppColorSchemes.Lime
private val Mustard = Color(0xFFF2C94C)
private val HeartRed = Color(0xFFE5484D)

/**
 * What an empty library shows: a playful line drawing of a handheld up top, a pink block with
 * one bold line and a big round black arrow that opens "Add games".
 */
@Composable
fun WelcomeScreen(onAddGames: () -> Unit, bottomPadding: Dp, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    val paper = MaterialTheme.colorScheme.background
    Box(modifier.fillMaxSize().background(paper)) {
        Column(Modifier.fillMaxSize().padding(bottom = bottomPadding)) {
            Illustration(Modifier.fillMaxWidth().weight(1f).statusBarsPadding(), ink, paper)
            PinkBlock(onAddGames)
        }
    }
}

@Composable
private fun Illustration(modifier: Modifier, Ink: Color, paper: Color) {
    BoxWithConstraints(modifier) {
        val w = maxWidth
        val h = maxHeight
        // Scattered doodles
        Outlined(Modifier.offset(30.dp, h * 0.12f).size(56.dp), CircleShape, Ink)
        Outlined(
            Modifier.offset(w - 62.dp, h * 0.18f).size(16.dp).rotate(45f),
            RoundedCornerShape(2.dp),
            Ink,
        )
        Outlined(
            Modifier.offset(w * 0.1f, h * 0.74f).size(90.dp, 70.dp).rotate(8f),
            RoundedCornerShape(14.dp),
            Ink,
            SoftPink,
        )
        Outlined(
            Modifier.offset(w - 110.dp, h * 0.70f).size(70.dp, 90.dp).rotate(-10f),
            RoundedCornerShape(12.dp),
            Ink,
            Mustard,
        )

        // The handheld: a screen with a pixel heart, two buttons and a d-pad bar
        Box(
            Modifier.align(Alignment.Center)
                .offset(y = (-12).dp)
                .size(250.dp, 150.dp)
                .rotate(-6f)
                .clip(RoundedCornerShape(22.dp))
                .background(paper)
                .border(3.dp, Ink, RoundedCornerShape(22.dp))
        ) {
            Box(
                Modifier.offset(18.dp, 18.dp)
                    .size(120.dp, 90.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Lavender)
                    .border(3.dp, Ink, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                PixelHeart(Modifier.size(56.dp, 48.dp))
            }
            Outlined(
                Modifier.align(Alignment.TopEnd).offset((-26).dp, 30.dp).size(30.dp),
                CircleShape,
                Ink,
                SoftPink,
            )
            Outlined(
                Modifier.align(Alignment.TopEnd).offset((-62).dp, 62.dp).size(30.dp),
                CircleShape,
                Ink,
                Lime,
            )
            Box(
                Modifier.align(Alignment.BottomStart)
                    .offset(34.dp, (-12).dp)
                    .size(44.dp, 12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Ink)
            )
        }
    }
}

@Composable
private fun Outlined(modifier: Modifier, shape: Shape, ink: Color, fill: Color = Color.Transparent) {
    Box(modifier.clip(shape).background(fill).border(3.dp, ink, shape))
}

private val HeartRows =
    listOf(".XX.XX.", "XXXXXXX", "XXXXXXX", ".XXXXX.", "..XXX..", "...X...")

@Composable
private fun PixelHeart(modifier: Modifier) {
    Canvas(modifier) {
        val cell = minOf(size.width / 7f, size.height / 6f)
        HeartRows.forEachIndexed { y, row ->
            row.forEachIndexed { x, ch ->
                if (ch == 'X') {
                    drawRect(HeartRed, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
                }
            }
        }
    }
}

@Composable
private fun PinkBlock(onAddGames: () -> Unit) {
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .padding(Gutter.Block)
                .clip(KasettoShapes.Block)
                .background(Pink)
                .padding(horizontal = BlockPadding, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text =
                buildAnnotatedString {
                    append("Your thumbs called.\n")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append("They miss these games.")
                    }
                },
            style = KasettoType.headline.copy(fontSize = 36.sp, lineHeight = 38.sp, textAlign = TextAlign.Center, color = Ink),
        )
        Text(
            text = "Bring your own games. Kasetto plays them.",
            style = MaterialTheme.typography.bodyLarge,
            color = Ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        Box(
            Modifier.size(100.dp).clip(CircleShape).background(Ink.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            RoundButton(
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Add games",
                onClick = onAddGames,
                size = 84.dp,
                container = Ink,
                tint = Color.White,
            )
        }
    }
}
