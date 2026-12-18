package com.yugentech.kasetto.ui.components

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import com.yugentech.kasetto.GameSystem
import com.yugentech.kasetto.library.Game
import com.yugentech.theme.AppColorSchemes

/** Every game card in the app has this shape: a little taller than wide, like a game box. */
const val COVER_ASPECT = 3f / 4f

/**
 * A game's box art, the way Quill shows a book cover: a breathing placeholder until it loads, then
 * the art fading in over it. Box art comes in every shape (NES boxes are tall, GBA boxes nearly
 * square), so the art is fitted whole and a blurred, darkened copy of it fills the rest of the
 * card. With no art to be had, the card becomes a cartridge with the game's name on its label.
 */
@Composable
fun GameCover(
    game: Game,
    modifier: Modifier = Modifier,
    shape: Shape = KasettoShapes.Cover,
    fadeMillis: Int = 500,
) {
    var state by
        remember(game.cover) {
            mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty)
        }
    val isLoaded = state is AsyncImagePainter.State.Success
    val hasFailed = game.cover == null || state is AsyncImagePainter.State.Error

    val imageAlpha by
        animateFloatAsState(
            targetValue = if (isLoaded) 1f else 0f,
            animationSpec = tween(fadeMillis),
            label = "coverAlpha",
        )

    Box(modifier = modifier.clip(shape)) {
        when {
            hasFailed -> CartridgeArt(title = game.title, system = game.system)
            !isLoaded -> Box(Modifier.fillMaxSize().loadingPulse())
        }

        if (game.cover != null) {
            // The fill behind fitted art. Blur needs Android 12; before that it's just darkened
            AsyncImage(
                model = game.cover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier.fillMaxSize()
                        .alpha(imageAlpha * 0.55f)
                        .then(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Modifier.blur(18.dp, BlurredEdgeTreatment.Rectangle)
                            } else {
                                Modifier
                            }
                        ),
            )
            AsyncImage(
                model = game.cover,
                contentDescription = game.title,
                contentScale = ContentScale.Fit,
                onState = { state = it },
                modifier = Modifier.fillMaxSize().alpha(imageAlpha),
            )
        }
    }
}

/**
 * Stand-in box art: a cartridge shell in the console's colour, grip ridges along the top, and a
 * paper label with the console and the game's name, so a game without art still looks like a
 * game rather than an empty box.
 */
@Composable
fun CartridgeArt(title: String, system: GameSystem?, modifier: Modifier = Modifier) {
    val accent = system.accent()
    val shell =
        Brush.verticalGradient(
            listOf(lerp(accent, Color.Black, 0.25f), lerp(accent, Color.Black, 0.6f))
        )

    BoxWithConstraints(modifier = modifier.fillMaxSize().background(shell)) {
        // Sizes follow the card, so the art reads on a small row card and a big hero card alike
        val unit = maxWidth / 12
        Column(
            modifier = Modifier.fillMaxSize().padding(unit),
            verticalArrangement = Arrangement.spacedBy(unit * 0.6f),
        ) {
            repeat(3) {
                Box(
                    Modifier.fillMaxWidth(0.5f)
                        .height(unit * 0.25f)
                        .align(Alignment.CenterHorizontally)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                )
            }
            Spacer(Modifier.height(unit * 0.4f))
            Surface(
                shape = RoundedCornerShape(unit * 0.6f),
                color = AppColorSchemes.Cream,
                contentColor = AppColorSchemes.Ink,
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) {
                Column(modifier = Modifier.padding(unit * 0.8f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(unit * 0.6f).clip(CircleShape).background(accent))
                        Spacer(Modifier.size(unit * 0.4f))
                        Text(
                            text = (system?.label ?: "Game").uppercase(),
                            color = accent,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = (unit.value * 0.85f).sp,
                            letterSpacing = 1.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(unit * 0.4f))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        fontSize = (unit.value * 1.25f).sp,
                        lineHeight = (unit.value * 1.5f).sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
