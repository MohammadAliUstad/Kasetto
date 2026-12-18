package com.yugentech.kasetto.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yugentech.kasetto.R

/*
 * Kasetto's illustrations: soft 3D gaming objects from Microsoft's Fluent Emoji (MIT licence,
 * see res/raw/fluent_emoji_license.txt and the credit on About). They're the app's playful
 * accent, used in a few set places: empty and waiting states, the add options, and beside a
 * block's numbers. Never as decoration for its own sake, and never more than one or two in view.
 */

enum class GameArt(@DrawableRes val res: Int) {
    VideoGame(R.drawable.art_video_game),
    Joystick(R.drawable.art_joystick),
    Alien(R.drawable.art_alien),
    Trophy(R.drawable.art_trophy),
    Die(R.drawable.art_die),
    Disc(R.drawable.art_disc),
    Fire(R.drawable.art_fire),
    Search(R.drawable.art_search),
    Folder(R.drawable.art_folder),
    Ghost(R.drawable.art_ghost),
    Sparkles(R.drawable.art_sparkles),
    Package(R.drawable.art_package),
}

private const val FLOAT_MS = 2600

/**
 * One of the illustrations at [size]. With [float] it bobs and sways gently, as if it were
 * hovering; [phaseMs] offsets the bob so two side by side don't move in step.
 */
@Composable
fun ArtImage(
    art: GameArt,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    float: Boolean = false,
    phaseMs: Int = 0,
    contentDescription: String? = null,
) {
    val floatModifier =
        if (float) {
            val transition = rememberInfiniteTransition(label = "artFloat")
            val t by
                transition.animateFloat(
                    initialValue = -1f,
                    targetValue = 1f,
                    animationSpec =
                        infiniteRepeatable(
                            tween(FLOAT_MS, easing = EaseInOutSine),
                            RepeatMode.Reverse,
                            StartOffset(phaseMs),
                        ),
                    label = "artFloatT",
                )
            Modifier.graphicsLayer {
                translationY = t * size.toPx() * 0.04f
                rotationZ = t * 3f
            }
        } else {
            Modifier
        }
    Image(
        painter = painterResource(art.res),
        contentDescription = contentDescription,
        modifier = modifier.then(floatModifier).size(size),
    )
}
