package com.yugentech.kasetto.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.network.HttpException
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.library.GameLibrary
import com.yugentech.kasetto.library.GameNames
import com.yugentech.theme.LocalPalette
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** The shape of the set the picture sits in: a little wider than tall, as the old sets were. */
const val SCREEN_ASPECT = 362f / 318f

/**
 * The set built into the case: a dark surround sunk into the page, and in it the picture under
 * faintly curved glass.
 */
@Composable
fun BuiltInScreen(modifier: Modifier = Modifier, corner: Dp = 24.dp, surround: Dp = 12.dp, content: @Composable BoxScope.() -> Unit) {
    val palette = LocalPalette.current
    val outer = RoundedCornerShape(corner)
    val inner = RoundedCornerShape((corner - surround * 0.6f).coerceAtLeast(3.dp))
    val lip = if (palette.isLight) Color.White.copy(alpha = 0.8f) else palette.pale.copy(alpha = 0.25f)
    Box(
        modifier
            .dropShadow(outer, Shadow(radius = 0.dp, color = lip, offset = DpOffset(0.dp, 1.dp)))
            .sunk(outer)
            .padding(surround)
            .clip(inner)
            .background(Color.Black)
            .innerShadow(inner, Shadow(radius = 22.dp, color = Color.Black.copy(alpha = 0.4f), offset = DpOffset.Zero))
            .drawWithContent {
                drawContent()
                drawGlass()
            },
        content = content,
    )
}

/** Light from above, fading out by the middle. */
private fun DrawScope.drawGlass() {
    drawRect(
        Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.11f), Color.Transparent),
            center = Offset(size.width / 2, 0f),
            radius = size.width * 0.75f,
        )
    )
}

/** Pictures the thumbnail collection has said it doesn't have, so they aren't asked for again. */
private val missing: MutableSet<String> = ConcurrentHashMap.newKeySet()

/**
 * What a game looks like, filling the space: the picture the player picked, its title screen, how
 * it looked when it was last paused, or its box art, whichever is there first. With none of them,
 * its name set on the case.
 */
@Composable
fun GamePicture(game: Game, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lastScreen by
        produceState<Result<File?>?>(null, game.id, game.fileName, game.lastPlayedAt) {
            value = runCatching { GameLibrary.get(context).lastScreen(game) }
        }
    val sources =
        remember(game.cover, game.hasCustomCover, game.fileName, lastScreen) {
            val name = game.archiveEntry?.let { File(it).name } ?: game.fileName
            buildList<Any> {
                if (game.hasCustomCover) game.cover?.let(::add)
                add(GameNames.titleScreenUrl(game.system, name))
                lastScreen?.getOrNull()?.let(::add)
                if (!game.hasCustomCover) game.cover?.let(::add)
            }
        }
    var tried by remember(sources) { mutableIntStateOf(0) }
    var isShown by remember(sources) { mutableStateOf(false) }
    val source = sources.drop(tried).firstOrNull { it !in missing }

    Box(modifier.fillMaxSize()) {
        // Underneath until a picture arrives, and for good if none does
        if (!isShown) NameCard(game.title)
        // Wait for the picture on disk to be looked for, so it isn't skipped over
        if (source != null && lastScreen != null) {
            val isPixels = source !is File && source != game.cover
            AsyncImage(
                model = source,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = if (isPixels) FilterQuality.None else FilterQuality.Medium,
                onSuccess = { isShown = true },
                onError = { failure ->
                    val gone = (failure.result.throwable as? HttpException)?.response?.code == 404
                    if (gone && source is String) missing += source
                    tried = sources.indexOf(source) + 1
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** A game with no picture: its name on the case's own colour, sized to the space. */
@Composable
private fun NameCard(name: String) {
    val palette = LocalPalette.current
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(palette.raised, palette.sunk))),
        contentAlignment = Alignment.CenterStart,
    ) {
        val pad = maxWidth * 0.08f
        val style = nameStyle(name, maxWidth - pad * 2, max = maxWidth.value * 0.2f, min = 7f)
        Column(Modifier.padding(horizontal = pad)) {
            Text(
                name,
                style = style,
                color = palette.pale,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** How wide a letter of Funnel Display is on average, against its size, at the tight spacing used. */
private const val LETTER = 0.54f

/** Funnel Display at the size [nameSize] gives, whatever the phone's own text size. */
@Composable
fun nameStyle(name: String, width: Dp, max: Float, min: Float = 24f): TextStyle =
    KasettoType.name.copy(fontSize = with(LocalDensity.current) { nameSize(name, width.value, max, min).dp.toSp() })

/**
 * The largest size in dp, up to [max], at which [name] fits [width] on one or two lines without
 * breaking a word.
 */
fun nameSize(name: String, width: Float, max: Float, min: Float): Float {
    val longestWord = name.split(' ').maxOfOrNull { it.length }?.coerceAtLeast(1) ?: 1
    val oneLine = width / (LETTER * name.length.coerceAtLeast(1))
    val byWord = width / (LETTER * longestWord)
    // Two lines never split evenly, so allow for some of the space going unused
    val twoLines = minOf(byWord, width * 1.7f / (LETTER * name.length.coerceAtLeast(1)), max * 0.66f)
    return maxOf(minOf(oneLine, max), twoLines).coerceIn(min, maxOf(min, max))
}
