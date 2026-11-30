package com.yugentech.kasetto.game

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.kasetto.FaceLayout
import com.yugentech.kasetto.GameSystem
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

private val Idle = Color.White.copy(alpha = 0.18f)
private val Pressed = Color.White.copy(alpha = 0.42f)
private val Outline = Color.White.copy(alpha = 0.35f)
private val Label = Color.White.copy(alpha = 0.85f)

/**
 * Controls on screen, for playing without a controller. Always player 1. The face buttons,
 * shoulders and Select follow [system].
 */
@Composable
fun TouchControls(emulator: Emulator, system: GameSystem, onMenu: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().navigationBarsPadding().padding(24.dp)) {
        system.shoulderButtons.getOrNull(0)?.let { button ->
            PillButton(
                label = button.label,
                modifier = Modifier.align(Alignment.TopStart),
                width = 110.dp,
                onPress = { emulator.press(0, button.retro, it) },
            )
        }
        system.shoulderButtons.getOrNull(1)?.let { button ->
            PillButton(
                label = button.label,
                // Left of the pause button
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 68.dp),
                width = 110.dp,
                onPress = { emulator.press(0, button.retro, it) },
            )
        }

        DPad(
            modifier = Modifier.align(Alignment.BottomStart),
            onDirection = { x, y -> emulator.dpad(0, x.toFloat(), y.toFloat()) },
        )

        FaceButtons(
            system = system,
            emulator = emulator,
            modifier = Modifier.align(Alignment.BottomEnd),
        )

        Row(
            modifier = Modifier.align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            system.menuButtons.reversed().forEach { button ->
                PillButton(button.label.uppercase()) { emulator.press(0, button.retro, it) }
            }
        }

        PillButton(
            label = "II",
            modifier = Modifier.align(Alignment.TopEnd),
            width = 52.dp,
            onPress = { down -> if (down) onMenu() },
        )
    }
}

@Composable
private fun FaceButtons(system: GameSystem, emulator: Emulator, modifier: Modifier = Modifier) {
    val buttons = system.faceButtons
    when (system.faceLayout) {
        // Second button higher, on a slight diagonal, as on the NES and Game Boy
        FaceLayout.TWO ->
            Box(modifier = modifier.size(width = 190.dp, height = 150.dp)) {
                RoundButton(
                    label = buttons[0].label,
                    modifier = Modifier.align(Alignment.BottomStart),
                    onPress = { emulator.press(0, buttons[0].retro, it) },
                )
                RoundButton(
                    label = buttons[1].label,
                    modifier = Modifier.align(Alignment.TopEnd),
                    onPress = { emulator.press(0, buttons[1].retro, it) },
                )
            }

        // A, B, C rising to the right, as on the Genesis pad
        FaceLayout.THREE ->
            Box(modifier = modifier.size(width = 260.dp, height = 160.dp)) {
                RoundButton(
                    label = buttons[0].label,
                    modifier = Modifier.align(Alignment.BottomStart),
                    onPress = { emulator.press(0, buttons[0].retro, it) },
                )
                RoundButton(
                    label = buttons[1].label,
                    modifier = Modifier.align(Alignment.Center),
                    onPress = { emulator.press(0, buttons[1].retro, it) },
                )
                RoundButton(
                    label = buttons[2].label,
                    modifier = Modifier.align(Alignment.TopEnd),
                    onPress = { emulator.press(0, buttons[2].retro, it) },
                )
            }

        // Left, bottom, top, right, as on the SNES pad
        FaceLayout.DIAMOND ->
            Box(modifier = modifier.size(220.dp)) {
                val places =
                    listOf(
                        Alignment.CenterStart,
                        Alignment.BottomCenter,
                        Alignment.TopCenter,
                        Alignment.CenterEnd,
                    )
                buttons.zip(places).forEach { (button, place) ->
                    RoundButton(
                        label = button.label,
                        modifier = Modifier.align(place),
                        onPress = { emulator.press(0, button.retro, it) },
                    )
                }
            }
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
private fun RoundButton(label: String, modifier: Modifier = Modifier, onPress: (Boolean) -> Unit) {
    val view = LocalView.current
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier =
            modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(if (pressed) Pressed else Idle)
                .border(2.dp, Outline, CircleShape)
                .pressable(
                    onPress = {
                        if (it) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        onPress(it)
                    },
                    onChange = { pressed = it },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Label, fontSize = 26.sp, fontWeight = FontWeight.Bold)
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
    val shape = RoundedCornerShape(50)
    Box(
        modifier =
            modifier
                .size(width = width, height = 34.dp)
                .clip(shape)
                .background(if (pressed) Pressed else Idle)
                .border(1.5.dp, Outline, shape)
                .pressable(
                    onPress = {
                        if (it) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        onPress(it)
                    },
                    onChange = { pressed = it },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
            drawRoundRect(Idle, Offset(0f, arm), Size(this.size.width, arm), radius)
            drawRoundRect(Idle, Offset(arm, 0f), Size(arm, this.size.height), radius)
            // Light up the pressed arms
            if (x != 0) {
                drawRoundRect(
                    Pressed,
                    Offset(if (x > 0) arm * 2 else 0f, arm),
                    Size(arm, arm),
                    radius,
                )
            }
            if (y != 0) {
                drawRoundRect(
                    Pressed,
                    Offset(arm, if (y > 0) arm * 2 else 0f),
                    Size(arm, arm),
                    radius,
                )
            }
        }
    }
}
