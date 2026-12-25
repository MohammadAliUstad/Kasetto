package com.yugentech.kasetto.game

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yugentech.kasetto.FaceLayout
import com.yugentech.kasetto.GameSystem
import com.yugentech.kasetto.SystemButton
import com.yugentech.kasetto.input.RetroButton
import com.yugentech.theme.LocalPalette
import com.yugentech.theme.Palette
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Everything a piece of the controls needs: who to press, for which console, and how it's painted. */
private class Pad(val emulator: Emulator, val system: GameSystem, val theme: ControlsTheme, palette: Palette, val stick: Boolean) {
    val control = theme.control(palette)
    val faces = system.faceButtons.mapIndexed { i, button -> theme.face(palette, system, button.label, i) }

    fun press(button: SystemButton, down: Boolean) = emulator.press(0, button.retro, down)

    /** L (and L2) or R (and R2), the outer one first on the left. */
    fun shoulders(left: Boolean): List<SystemButton> {
        val front = system.shoulderButtons.getOrNull(if (left) 0 else 1)
        val back =
            if (system.usesL2R2) system.controllerButtons.firstOrNull { it.retro == if (left) RetroButton.L2 else RetroButton.R2 }
            else null
        return (if (left) listOf(back, front) else listOf(front, back)).filterNotNull()
    }
}

/** The width a side's controls are laid out in, and the height both layouts need, at full size. */
private val SIDE = 158.dp
private val WIDE_HEIGHT = 372.dp
private val UPRIGHT_WIDTH = 384.dp

/**
 * Controls on screen, for playing without a controller. Always player 1. The face buttons,
 * shoulders and Select follow [system]. Upright, they have the case under the picture; on its
 * side, the case either side of it. Rewind and fast-forward work while held, like the triggers
 * on a controller.
 */
@Composable
fun TouchControls(
    emulator: Emulator,
    system: GameSystem,
    frame: PictureFrame,
    onMenu: () -> Unit,
    onFastForward: (Boolean) -> Unit,
    onRewind: (Boolean) -> Unit,
    theme: ControlsTheme,
    options: PlayOptions,
) {
    val palette = LocalPalette.current
    val pad =
        remember(emulator, system, theme, palette, options.touchStick) {
            Pad(emulator, system, theme, palette, options.touchStick && system.hasSticks)
        }
    val density = LocalDensity.current
    val strength = Modifier.alpha(options.strength / 100f)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        // At one size whatever the phone's text size, as the keys don't grow with it
        fun scaled(scale: Float) = Density(density.density * scale, 1f)

        if (frame.upright) {
            val top = with(density) { frame.surround.top.toDp() }
            val under = with(density) { frame.surround.bottom.toDp() }
            Row(Modifier.fillMaxWidth().offset(y = top - 52.dp).padding(horizontal = 10.dp)) {
                HoldKey(Icons.Rounded.FastRewind, "Rewind", onRewind)
                HoldKey(Icons.Rounded.FastForward, "Fast forward", onFastForward)
                Spacer(Modifier.weight(1f))
                PauseKey(onMenu)
            }
            val needed = if (system.shoulderButtons.isEmpty()) 316.dp else 366.dp
            // As big as asked for, but never so big that the two sides or the rows meet
            val scale = minOf(options.size.scale, screenWidth / UPRIGHT_WIDTH, (screenHeight - under) / needed)
            CompositionLocalProvider(LocalDensity provides scaled(scale)) {
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height((screenHeight - under) / scale).then(strength)) {
                    UprightControls(pad)
                }
            }
        } else {
            val margin = with(density) { frame.surround.left.toDp() }
            val fit = (margin - 12.dp) / SIDE
            // Shrinks to stay beside the picture, but not so small it's hard to hit: from there,
            // and when large is asked for, it reaches over the picture's edge
            val beside = if (options.size == ControlsSize.LARGE) options.size.scale else minOf(options.size.scale, fit.coerceAtLeast(0.8f))
            val scale = minOf(beside, screenHeight / WIDE_HEIGHT)
            Row(Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 8.dp)) {
                HoldKey(Icons.Rounded.FastRewind, "Rewind", onRewind)
                HoldKey(Icons.Rounded.FastForward, "Fast forward", onFastForward)
            }
            PauseKey(onMenu, Modifier.align(Alignment.TopEnd).padding(end = 12.dp, top = 8.dp))
            CompositionLocalProvider(LocalDensity provides scaled(scale)) {
                val column = maxOf(margin / scale, SIDE + 12.dp)
                Box(Modifier.align(Alignment.TopStart).width(column).fillMaxHeight().then(strength)) { WideSide(pad, left = true) }
                Box(Modifier.align(Alignment.TopEnd).width(column).fillMaxHeight().then(strength)) { WideSide(pad, left = false) }
            }
        }
    }
}

/** Under the picture: shoulders along the top, D-pad and keys, then Select and Start. */
@Composable
private fun BoxScope.UprightControls(pad: Pad) {
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp).padding(top = 18.dp, bottom = 34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (pad.system.shoulderButtons.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Shoulders(pad, left = true)
                Shoulders(pad, left = false)
            }
        }
        Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            LeftPad(pad, 172.dp)
            FaceKeys(pad, wide = false, modifier = Modifier.padding(end = 6.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            pad.system.menuButtons.reversed().forEach { MenuKey(pad, it) }
        }
    }
}

/** One side of the case with the phone on its side: shoulder, D-pad or keys, then Select or Start. */
@Composable
private fun BoxScope.WideSide(pad: Pad, left: Boolean) {
    Column(Modifier.fillMaxSize().padding(horizontal = 4.dp).padding(top = 60.dp, bottom = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Shoulders(pad, left)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            if (left) LeftPad(pad, 144.dp) else FaceKeys(pad, wide = true)
        }
        // Select on the left when the console has one, Start always on the right
        val menu = pad.system.menuButtons
        val button = if (left) menu.getOrNull(1) else menu.first()
        if (button != null) MenuKey(pad, button) else Spacer(Modifier.height(42.dp))
    }
}

@Composable
private fun Shoulders(pad: Pad, left: Boolean) {
    val buttons = pad.shoulders(left)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        buttons.forEach { button ->
            Pressable(button.label, onPress = { pad.press(button, it) }) { pressed ->
                SlabKey(button.label, pad.control, width = if (buttons.size > 1) 66.dp else 116.dp, height = 42.dp, isPressed = pressed)
            }
        }
    }
}

@Composable
private fun MenuKey(pad: Pad, button: SystemButton) {
    Pressable(button.label, onPress = { pad.press(button, it) }) { pressed ->
        SlabKey(button.label, pad.control, width = 96.dp, height = 42.dp, isPressed = pressed)
    }
}

@Composable
private fun LeftPad(pad: Pad, size: Dp) {
    if (pad.stick) Stick(pad.control, size) { x, y -> pad.emulator.leftStick(0, x, y) }
    else DPad(pad.control, size) { x, y -> pad.emulator.dpad(0, x.toFloat(), y.toFloat()) }
}

/** The face buttons where the console has them; [wide] is the narrower layout beside the picture. */
@Composable
private fun FaceKeys(pad: Pad, wide: Boolean, modifier: Modifier = Modifier) {
    val places: List<Pair<Dp, Dp>>
    val key: Dp
    val width: Dp
    val height: Dp
    when (pad.system.faceLayout) {
        // The second higher, as on the NES and Game Boy
        FaceLayout.TWO -> {
            key = 66.dp
            width = 146.dp
            height = 126.dp
            places = listOf(0.dp to 60.dp, 80.dp to 0.dp)
        }
        // A, B, C rising steeply to the right, so all three stay clear of the picture
        FaceLayout.THREE -> {
            key = if (wide) 52.dp else 62.dp
            width = if (wide) 146.dp else 162.dp
            height = if (wide) 170.dp else 186.dp
            val across = (width - key) / 2
            val up = (height - key) / 2
            places = listOf(0.dp to up * 2, across to up, across * 2 to 0.dp)
        }
        // Left, bottom, top, right, as on the SNES pad
        FaceLayout.DIAMOND -> {
            key = if (wide) 50.dp else 56.dp
            val side = if (wide) 152.dp else 170.dp
            width = side
            height = side
            val far = side - key
            places = listOf(0.dp to far / 2, far / 2 to far, far / 2 to 0.dp, far to far / 2)
        }
    }
    Box(modifier.size(width, height)) {
        pad.system.faceButtons.forEachIndexed { index, button ->
            val (x, y) = places[index]
            Pressable(button.label, onPress = { pad.press(button, it) }, modifier = Modifier.offset(x, y)) { pressed ->
                FaceKey(button.label, pad.faces[index], key, pressed)
            }
        }
    }
}

@Composable
private fun PauseKey(onMenu: () -> Unit, modifier: Modifier = Modifier) {
    ToolKey(Icons.Rounded.Pause, "Pause", modifier) { if (it) onMenu() }
}

/** A small tool that works while held: [onHold] gets true on touch, false on release. */
@Composable
private fun HoldKey(icon: ImageVector, label: String, onHold: (Boolean) -> Unit) = ToolKey(icon, label, onPress = onHold)

@Composable
private fun ToolKey(icon: ImageVector, label: String, modifier: Modifier = Modifier, onPress: (Boolean) -> Unit) {
    val palette = LocalPalette.current
    Pressable(label, onPress, modifier.size(48.dp)) { pressed ->
        Icon(icon, contentDescription = null, tint = if (pressed) palette.accent else palette.ink, modifier = Modifier.size(28.dp))
    }
}

/** Something held down with a finger: [onPress] gets true when it's touched and false when it's let go. */
@Composable
private fun Pressable(label: String, onPress: (Boolean) -> Unit, modifier: Modifier = Modifier, content: @Composable (Boolean) -> Unit) {
    val view = LocalView.current
    val press by rememberUpdatedState(onPress)
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.93f else 1f, spring(Spring.DampingRatioNoBouncy, 1200f), label = "keyScale")
    Box(
        modifier
            .semantics { contentDescription = label }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    press(true)
                    try {
                        // Held until every finger on this button lifts (or the gesture is cancelled)
                        do {
                            val event = awaitPointerEvent()
                        } while (event.changes.any { it.pressed })
                    } finally {
                        pressed = false
                        press(false)
                    }
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center,
    ) {
        content(pressed)
    }
}

/**
 * An 8-way D-pad. Sliding the thumb around changes direction without lifting, as on a real pad.
 * Reports each axis as -1, 0 or 1.
 */
@Composable
private fun DPad(colors: ButtonColors, size: Dp, onDirection: (Int, Int) -> Unit) {
    val view = LocalView.current
    val report by rememberUpdatedState(onDirection)
    var direction by remember { mutableStateOf(0 to 0) }

    fun update(next: Pair<Int, Int>) {
        if (next == direction) return
        if (next != (0 to 0)) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        direction = next
        report(next.first, next.second)
    }

    Box(
        Modifier.size(size)
            .semantics { contentDescription = "D-pad" }
            .pointerInput(Unit) {
                val deadZone = this.size.width * 0.1f

                fun directionAt(position: Offset): Pair<Int, Int> {
                    val dx = position.x - this.size.width / 2f
                    val dy = position.y - this.size.height / 2f
                    if (hypot(dx, dy) < deadZone) return 0 to 0
                    // Eight 45° sectors, so diagonals are as easy to hit as straight directions
                    val sector = ((atan2(dy, dx) / (Math.PI / 4)).roundToInt() + 8) % 8
                    return when (sector) {
                        0 -> 1 to 0
                        1 -> 1 to 1
                        2 -> 0 to 1
                        3 -> -1 to 1
                        4 -> -1 to 0
                        5 -> -1 to -1
                        6 -> 0 to -1
                        else -> 1 to -1
                    }
                }

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    try {
                        update(directionAt(down.position))
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            update(directionAt(change.position))
                        }
                    } finally {
                        update(0 to 0)
                    }
                }
            }
    ) {
        DPadKey(colors, direction.first, direction.second)
    }
}

/** An analog stick: the thumb's distance from the centre is how far it's pushed, each axis -1 to 1. */
@Composable
private fun Stick(colors: ButtonColors, size: Dp, onMove: (Float, Float) -> Unit) {
    val report by rememberUpdatedState(onMove)
    var push by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier.size(size)
            .semantics { contentDescription = "Analog stick" }
            .pointerInput(Unit) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val reach = this.size.width * STICK_REACH
                fun update(position: Offset?) {
                    val raw = if (position == null) Offset.Zero else (position - center) / reach
                    val length = raw.getDistance()
                    push = if (length > 1f) raw / length else raw
                    report(push.x, push.y)
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    try {
                        update(down.position)
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            update(change.position)
                        }
                    } finally {
                        update(null)
                    }
                }
            }
    ) {
        StickKey(colors, push)
    }
}
