package com.yugentech.kasetto.game

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.kasetto.FaceLayout
import com.yugentech.kasetto.GameSystem
import com.yugentech.kasetto.SystemButton
import com.yugentech.kasetto.input.RetroButton
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

/** The chosen theme's colours for everything but the face buttons, which ask the theme themselves. */
private val LocalControlColors = staticCompositionLocalOf { ControlsTheme.Default.control() }

/**
 * Controls on screen, for playing without a controller. Always player 1. The face buttons,
 * shoulders and Select follow [system]. Rewind sits beside L and fast-forward beside R; both
 * work while held, like the triggers on a controller.
 */
@Composable
fun TouchControls(
    emulator: Emulator,
    system: GameSystem,
    onMenu: () -> Unit,
    onFastForward: (Boolean) -> Unit = {},
    onRewind: (Boolean) -> Unit = {},
    theme: ControlsTheme = ControlsTheme.Default,
) {
    CompositionLocalProvider(LocalControlColors provides theme.control()) {
        Controls(emulator, system, onMenu, onFastForward, onRewind, theme)
    }
}

@Composable
private fun Controls(
    emulator: Emulator,
    system: GameSystem,
    onMenu: () -> Unit,
    onFastForward: (Boolean) -> Unit,
    onRewind: (Boolean) -> Unit,
    theme: ControlsTheme,
) {
    // Side padding kept tight: in landscape the controls live in the margins beside the picture,
    // which for an 8:7 SNES picture on a phone are under 200dp wide
    Box(
        modifier =
            Modifier.fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 24.dp)
    ) {
        // Consoles whose games read L2 and R2 (the PlayStation) get them as a second pill above
        // each shoulder, as they sit behind L1 and R1 on the pad. Narrower pills then, so both
        // rows still fit in the margin beside a 4:3 picture.
        val secondShoulders =
            if (system.usesL2R2) {
                listOf(RetroButton.L2, RetroButton.R2).map { retro ->
                    system.controllerButtons.firstOrNull { it.retro == retro }
                }
            } else {
                listOf(null, null)
            }
        val shoulderWidth = if (system.usesL2R2) 84.dp else 110.dp

        Row(
            modifier = Modifier.align(Alignment.TopStart),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            ShoulderStack(
                back = secondShoulders[0],
                front = system.shoulderButtons.getOrNull(0),
                width = shoulderWidth,
                emulator = emulator,
            )
            HoldIconButton(Icons.Rounded.FastRewind, "Rewind", onRewind)
        }
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            HoldIconButton(Icons.Rounded.FastForward, "Fast-forward", onFastForward)
            ShoulderStack(
                back = secondShoulders[1],
                front = system.shoulderButtons.getOrNull(1),
                width = shoulderWidth,
                emulator = emulator,
            )
            PauseButton(onMenu = onMenu)
        }

        DPad(
            modifier = Modifier.align(Alignment.BottomStart),
            onDirection = { x, y -> emulator.dpad(0, x.toFloat(), y.toFloat()) },
        )

        FaceButtons(
            system = system,
            emulator = emulator,
            theme = theme,
            modifier = Modifier.align(Alignment.BottomEnd),
        )

        // Select and Start sit in the side margins under the shoulders, not over the picture:
        // the first on the left, the last (or the only one) on the right
        val menuButtons = system.menuButtons.reversed()
        menuButtons.forEachIndexed { index, button ->
            val left = menuButtons.size > 1 && index == 0
            PillButton(
                label = button.label.uppercase(),
                modifier =
                    Modifier.align(if (left) Alignment.TopStart else Alignment.TopEnd)
                        // Below the shoulder pills, one row lower when there are two of them
                        .padding(top = if (system.usesL2R2) 100.dp else 58.dp),
            ) {
                emulator.press(0, button.retro, it)
            }
        }

    }
}

@Composable
private fun FaceButtons(system: GameSystem, emulator: Emulator, theme: ControlsTheme, modifier: Modifier = Modifier) {
    val buttons = system.faceButtons
    fun colors(index: Int) = theme.face(system, buttons[index].label, index)
    when (system.faceLayout) {
        // Second button higher, on a slight diagonal, as on the NES and Game Boy
        FaceLayout.TWO ->
            Box(modifier = modifier.size(width = 190.dp, height = 150.dp)) {
                RoundButton(
                    label = buttons[0].label,
                    colors = colors(0),
                    modifier = Modifier.align(Alignment.BottomStart),
                    onPress = { emulator.press(0, buttons[0].retro, it) },
                )
                RoundButton(
                    label = buttons[1].label,
                    colors = colors(1),
                    modifier = Modifier.align(Alignment.TopEnd),
                    onPress = { emulator.press(0, buttons[1].retro, it) },
                )
            }

        // A, B, C rising to the right, as on the Genesis pad
        FaceLayout.THREE ->
            Box(modifier = modifier.size(width = 260.dp, height = 160.dp)) {
                RoundButton(
                    label = buttons[0].label,
                    colors = colors(0),
                    modifier = Modifier.align(Alignment.BottomStart),
                    onPress = { emulator.press(0, buttons[0].retro, it) },
                )
                RoundButton(
                    label = buttons[1].label,
                    colors = colors(1),
                    modifier = Modifier.align(Alignment.Center),
                    onPress = { emulator.press(0, buttons[1].retro, it) },
                )
                RoundButton(
                    label = buttons[2].label,
                    colors = colors(2),
                    modifier = Modifier.align(Alignment.TopEnd),
                    onPress = { emulator.press(0, buttons[2].retro, it) },
                )
            }

        // Left, bottom, top, right, as on the SNES pad
        FaceLayout.DIAMOND ->
            // Sized to fit the margin beside an 8:7 picture, with smaller buttons to match
            Box(modifier = modifier.size(172.dp)) {
                val places =
                    listOf(
                        Alignment.CenterStart,
                        Alignment.BottomCenter,
                        Alignment.TopCenter,
                        Alignment.CenterEnd,
                    )
                buttons.zip(places).forEachIndexed { index, (button, place) ->
                    RoundButton(
                        label = button.label,
                        colors = colors(index),
                        modifier = Modifier.align(place),
                        size = 62.dp,
                        onPress = { emulator.press(0, button.retro, it) },
                    )
                }
            }
    }
}

/** A shoulder pill, with the button behind it ([back], L2 or R2) stacked above when there is one. */
@Composable
private fun ShoulderStack(
    back: SystemButton?,
    front: SystemButton?,
    width: Dp,
    emulator: Emulator,
) {
    if (back == null && front == null) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOfNotNull(back, front).forEach { button ->
            PillButton(
                label = button.label,
                width = width,
                onPress = { emulator.press(0, button.retro, it) },
            )
        }
    }
}

/** The pause button: the app's pause glyph on a frosted disc, opening the menu on touch. */
@Composable
private fun PauseButton(modifier: Modifier = Modifier, onMenu: () -> Unit) {
    val view = LocalView.current
    var pressed by remember { mutableStateOf(false) }
    val c = LocalControlColors.current
    Box(
        modifier =
            modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (pressed) c.pressed else c.fill)
                .border(1.5.dp, c.rim, CircleShape)
                .pressable(
                    onPress = { down ->
                        if (down) {
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            onMenu()
                        }
                    },
                    onChange = { pressed = it },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = c.label)
    }
}

/** A small round button that works while held: [onHold] gets true on touch, false on release. */
@Composable
private fun HoldIconButton(icon: ImageVector, label: String, onHold: (Boolean) -> Unit) {
    val view = LocalView.current
    var pressed by remember { mutableStateOf(false) }
    val c = LocalControlColors.current
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, spring(0.5f, 800f), label = "holdScale")
    Box(
        modifier =
            Modifier.size(44.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(if (pressed) c.pressed else c.fill)
                .border(1.5.dp, c.rim, CircleShape)
                .pressable(
                    onPress = {
                        if (it) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        onHold(it)
                    },
                    onChange = { pressed = it },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = c.label, modifier = Modifier.size(22.dp))
    }
}

/** Calls [onPress] with true when touched and false when let go. */
private fun Modifier.pressable(onPress: (Boolean) -> Unit, onChange: (Boolean) -> Unit): Modifier =
    pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            onChange(true)
            onPress(true)
            // Held until every finger on this button lifts (or the gesture is cancelled)
            do {
                val event = awaitPointerEvent()
            } while (event.changes.any { it.pressed })
            onChange(false)
            onPress(false)
        }
    }

@Composable
private fun RoundButton(
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    colors: ButtonColors? = null,
    onPress: (Boolean) -> Unit,
) {
    val view = LocalView.current
    var pressed by remember { mutableStateOf(false) }
    val c = colors ?: LocalControlColors.current
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, spring(0.5f, 800f), label = "faceScale")
    Box(
        modifier =
            modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(if (pressed) c.pressed else c.fill)
                .border(2.dp, c.rim, CircleShape)
                .pressable(
                    onPress = {
                        if (it) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        onPress(it)
                    },
                    onChange = { pressed = it },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = c.label,
            fontSize = if (size < 70.dp) 22.sp else 26.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

@Composable
private fun PillButton(
    label: String,
    modifier: Modifier = Modifier,
    width: Dp = 84.dp,
    onPress: (Boolean) -> Unit,
) {
    val view = LocalView.current
    var pressed by remember { mutableStateOf(false) }
    val c = LocalControlColors.current
    val shape = RoundedCornerShape(50)
    Box(
        modifier =
            modifier
                .size(width = width, height = 34.dp)
                .clip(shape)
                .background(if (pressed) c.pressed else c.fill)
                .border(1.5.dp, c.rim, shape)
                .pressable(
                    onPress = {
                        if (it) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        onPress(it)
                    },
                    onChange = { pressed = it },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = c.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * An 8-way D-pad. Sliding the thumb around changes direction without lifting, as on a real pad.
 * Reports each axis as -1, 0 or 1.
 */
@Composable
private fun DPad(modifier: Modifier = Modifier, onDirection: (Int, Int) -> Unit) {
    val view = LocalView.current
    var direction by remember { mutableStateOf(0 to 0) }
    val size = 168.dp
    val c = LocalControlColors.current

    fun update(next: Pair<Int, Int>) {
        if (next == direction) return
        if (next != (0 to 0)) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        direction = next
        onDirection(next.first, next.second)
    }

    Box(
        modifier =
            modifier.size(size).pointerInput(Unit) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val deadZone = this.size.width * 0.12f

                fun directionAt(position: Offset): Pair<Int, Int> {
                    val dx = position.x - center.x
                    val dy = position.y - center.y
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
                    val pointer = down.id
                    update(directionAt(down.position))
                    while (true) {
                        val change =
                            awaitPointerEvent().changes.firstOrNull { it.id == pointer } ?: break
                        if (!change.pressed) break
                        update(directionAt(change.position))
                    }
                    update(0 to 0)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val arm = this.size.width / 3f
            val radius = CornerRadius(arm * 0.2f)
            val (x, y) = direction
            // Horizontal and vertical bars of the cross
            drawCross(c.fill, c.rim, arm, radius)
            // Light up the pressed arms
            if (x != 0) {
                drawRoundRect(
                    c.pressed,
                    Offset(if (x > 0) arm * 2 else 0f, arm),
                    Size(arm, arm),
                    radius,
                )
            }
            if (y != 0) {
                drawRoundRect(
                    c.pressed,
                    Offset(arm, if (y > 0) arm * 2 else 0f),
                    Size(arm, arm),
                    radius,
                )
            }
        }
    }
}

/** The D-pad's cross: one plus-shaped fill (so its overlap isn't painted twice), ringed in [rim]. */
private fun DrawScope.drawCross(fill: Color, rim: Color, arm: Float, radius: CornerRadius) {
    val cross =
        Path().apply {
            addRoundRect(RoundRect(Rect(Offset(0f, arm), Size(size.width, arm)), radius))
            op(
                this,
                Path().apply { addRoundRect(RoundRect(Rect(Offset(arm, 0f), Size(arm, size.height)), radius)) },
                PathOperation.Union,
            )
        }
    drawPath(cross, fill)
    if (rim.alpha > 0f) drawPath(cross, rim, style = Stroke(width = 1.5.dp.toPx()))
}
