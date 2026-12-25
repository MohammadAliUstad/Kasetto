package com.yugentech.kasetto.ui.library

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.ui.components.GamePicture
import com.yugentech.kasetto.ui.components.KasettoShapes
import com.yugentech.kasetto.ui.components.drawNeedle
import com.yugentech.kasetto.ui.components.drawTick
import com.yugentech.kasetto.ui.components.sunk
import com.yugentech.theme.LocalPalette
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/** How far apart two games are on the scale, and the ticks between them. */
private val STEP = 84.dp
private const val TICKS_PER_STEP = 10
private val THUMB_WIDTH = 70.dp
private val THUMB_HEIGHT = 50.dp
private val RULE = 54.dp

/** From this many games on, the scale runs round: past the last game comes the first. */
private const val ROUND_FROM = 5

val TunerHeight = 160.dp

/**
 * Which game the needle is on. [position] is where the scale stands, in games; it can run past
 * the ends when the scale goes round, so read [index].
 */
@Stable
class TunerState(private val scope: CoroutineScope, private val idState: MutableState<String?>) {
    internal val position = Animatable(0f)
    internal var games by mutableStateOf<List<Game>>(emptyList())

    /** The game last tuned to, kept through the list changing order and the screen being rebuilt. */
    private var currentId by idState

    internal val goesRound: Boolean
        get() = games.size >= ROUND_FROM

    internal fun wrap(at: Int): Int = if (games.isEmpty()) 0 else at.mod(games.size)

    private val index: Int
        get() = if (goesRound) wrap(position.value.roundToInt()) else position.value.roundToInt().coerceIn(0, (games.size - 1).coerceAtLeast(0))

    /** The game the needle is on, or null with no games. */
    val current: Game?
        get() = games.getOrNull(index)

    /** Puts [next] on the scale, staying on the same game wherever it has moved to. */
    internal suspend fun update(next: List<Game>) {
        val at = next.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val moved = games.getOrNull(index)?.id != next.getOrNull(at)?.id || index != at || next.size != games.size
        games = next
        if (moved) position.snapTo(at.toFloat())
        currentId = next.getOrNull(at)?.id
    }

    internal fun remember(game: Game) {
        currentId = game.id
    }

    private fun within(to: Float): Float = if (goesRound) to else to.coerceIn(0f, (games.size - 1).coerceAtLeast(0).toFloat())

    internal fun dragBy(steps: Float) {
        scope.launch { position.snapTo(within(position.value - steps)) }
    }

    /** Lets the scale run on and come to rest on a game. [speed] is in games per second. */
    internal fun release(speed: Float) {
        settleOn((position.value - speed * 0.22f).roundToInt(), -speed)
    }

    /** Tunes [steps] games along from the one it's heading for. */
    fun step(steps: Int) = settleOn(position.targetValue.roundToInt() + steps)

    internal fun settleOn(at: Int, speed: Float = 0f) {
        scope.launch {
            position.animateTo(within(at.toFloat()), spring(Spring.DampingRatioNoBouncy, stiffness = 210f), speed)
        }
    }

    /** Tunes to [game] by the shorter way round. */
    fun tuneTo(game: Game) {
        val to = games.indexOfFirst { it.id == game.id }.takeIf { it >= 0 } ?: return
        val here = position.value.roundToInt()
        var by = to - (if (goesRound) wrap(here) else here)
        if (goesRound && abs(by) > games.size / 2) by -= games.size * if (by > 0) 1 else -1
        settleOn(here + by)
    }
}

@Composable
fun rememberTunerState(games: List<Game>, gameId: MutableState<String?>): TunerState {
    val scope = rememberCoroutineScope()
    val state = remember { TunerState(scope, gameId) }
    LaunchedEffect(games) { state.update(games) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(state) {
        // A click under the thumb for every game the needle passes
        var last: String? = null
        snapshotFlow { state.current }.filterNotNull().collect { game ->
            if (last != null && last != game.id) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            last = game.id
            state.remember(game)
        }
    }
    return state
}

/**
 * The scale along the bottom of Play, with your games standing on it. Drag it, or tap a game, to
 * bring that one to the needle; a controller tunes with left and right and plays with A.
 */
@Composable
fun Tuner(state: TunerState, onPlay: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    val stepPx = with(LocalDensity.current) { STEP.toPx() }
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(TunerHeight)
            .sunk(RectangleShape)
            .draggable(
                state = rememberDraggableState { state.dragBy(it / stepPx) },
                orientation = Orientation.Horizontal,
                onDragStopped = { velocity -> state.release(velocity / stepPx) },
            )
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> state.step(-1)
                    Key.DirectionRight -> state.step(1)
                    Key.DirectionCenter, Key.Enter -> onPlay()
                    else -> return@onKeyEvent false
                }
                true
            }
            .focusable(interactionSource = source)
            .semantics {
                contentDescription = "Tune to a game"
                stateDescription = state.current?.title.orEmpty()
                customActions =
                    listOf(
                        CustomAccessibilityAction("Next game") { state.step(1); true },
                        CustomAccessibilityAction("Previous game") { state.step(-1); true },
                    )
            }
    ) {
        val centre = with(LocalDensity.current) { maxWidth.toPx() / 2 }
        val reach = (maxWidth / 2 / STEP).toInt() + 2
        val ruleTop = 28.dp + THUMB_HEIGHT

        Canvas(Modifier.fillMaxSize()) {
            val gap = stepPx / TICKS_PER_STEP
            val bottom = (TunerHeight - 26.dp).toPx()
            // Ticks are numbered from the first game, so they move with the games as one piece
            val first = floor((state.position.value * stepPx - centre) / gap).toInt()
            val last = first + (size.width / gap).toInt() + 2
            for (tick in first..last) {
                val x = centre + tick * gap - state.position.value * stepPx
                drawTick(palette, x, isLong = tick.mod(TICKS_PER_STEP / 2) == 0, bottom = bottom, height = RULE.toPx())
            }
        }

        // The game on the needle is up on the screen, so its place on the scale stays open
        val middle = state.position.value.roundToInt()
        val shown = if (state.goesRound) minOf(reach, (state.games.size - 1) / 2) else reach
        for (at in middle - shown..middle + shown) {
            val game = state.games.getOrNull(if (state.goesRound) state.wrap(at) else at) ?: continue
            key(game.id) {
                Box(
                    Modifier.offset {
                            IntOffset((centre + (at - state.position.value) * stepPx - THUMB_WIDTH.toPx() / 2).roundToInt(), 0)
                        }
                        .size(THUMB_WIDTH, ruleTop + 34.dp)
                        .graphicsLayer {
                            val away = abs(at - state.position.value)
                            alpha = ((away - 0.35f) / 0.5f).coerceIn(0f, 1f) * (1.25f - away * 0.25f).coerceIn(0.5f, 1f)
                        }
                ) {
                    Box(
                        Modifier.offset(y = 24.dp)
                            .size(THUMB_WIDTH, THUMB_HEIGHT)
                            .clip(KasettoShapes.Small)
                            .clickable(interactionSource = null, indication = null) { state.settleOn(at) }
                            .clearAndSetSemantics {}
                    ) {
                        GamePicture(game)
                    }
                    Canvas(Modifier.fillMaxSize().alpha(0.75f)) {
                        val width = 1.5.dp.toPx()
                        val top = (24.dp + THUMB_HEIGHT).toPx()
                        drawRect(palette.pale, Offset(size.width / 2 - width / 2, top), Size(width, size.height - top))
                    }
                }
            }
        }

        Canvas(Modifier.fillMaxSize()) {
            drawNeedle(size.width / 2, top = 18.dp.toPx(), bottom = (TunerHeight - 26.dp).toPx())
            if (focused) drawNeedle(size.width / 2, top = 0f, bottom = size.height)
        }
    }
}
