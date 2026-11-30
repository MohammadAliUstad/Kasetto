package com.yugentech.kasetto.input

import android.view.KeyEvent

/**
 * The buttons of libretro's "RetroPad", the one virtual controller every core reads. [keyCode] is
 * what LibretroDroid expects in `sendKeyEvent`: it names RetroPad buttons with Android's key codes,
 * where A is the right face button and B the bottom one (Nintendo's layout).
 */
enum class RetroButton(val keyCode: Int, val label: String) {
    UP(KeyEvent.KEYCODE_DPAD_UP, "Up"),
    DOWN(KeyEvent.KEYCODE_DPAD_DOWN, "Down"),
    LEFT(KeyEvent.KEYCODE_DPAD_LEFT, "Left"),
    RIGHT(KeyEvent.KEYCODE_DPAD_RIGHT, "Right"),
    UP_LEFT(KeyEvent.KEYCODE_DPAD_UP_LEFT, "Up-left"),
    UP_RIGHT(KeyEvent.KEYCODE_DPAD_UP_RIGHT, "Up-right"),
    DOWN_LEFT(KeyEvent.KEYCODE_DPAD_DOWN_LEFT, "Down-left"),
    DOWN_RIGHT(KeyEvent.KEYCODE_DPAD_DOWN_RIGHT, "Down-right"),
    A(KeyEvent.KEYCODE_BUTTON_A, "A"),
    B(KeyEvent.KEYCODE_BUTTON_B, "B"),
    X(KeyEvent.KEYCODE_BUTTON_X, "X"),
    Y(KeyEvent.KEYCODE_BUTTON_Y, "Y"),
    L(KeyEvent.KEYCODE_BUTTON_L1, "L"),
    R(KeyEvent.KEYCODE_BUTTON_R1, "R"),
    L2(KeyEvent.KEYCODE_BUTTON_L2, "L2"),
    R2(KeyEvent.KEYCODE_BUTTON_R2, "R2"),
    L3(KeyEvent.KEYCODE_BUTTON_THUMBL, "L3"),
    R3(KeyEvent.KEYCODE_BUTTON_THUMBR, "R3"),
    START(KeyEvent.KEYCODE_BUTTON_START, "Start"),
    SELECT(KeyEvent.KEYCODE_BUTTON_SELECT, "Select");

    val isDirection: Boolean
        get() = keyCode in DIRECTION_KEYS

    companion object {
        private val DIRECTION_KEYS =
            setOf(
                KeyEvent.KEYCODE_DPAD_UP,
                KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_LEFT,
                KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_DPAD_UP_LEFT,
                KeyEvent.KEYCODE_DPAD_UP_RIGHT,
                KeyEvent.KEYCODE_DPAD_DOWN_LEFT,
                KeyEvent.KEYCODE_DPAD_DOWN_RIGHT,
            )
    }
}

/** A readable name for a physical controller key, e.g. "A", "L1", "Start". */
fun physicalKeyName(keyCode: Int): String =
    when (keyCode) {
        KeyEvent.KEYCODE_BUTTON_START -> "Start"
        KeyEvent.KEYCODE_BUTTON_SELECT -> "Select"
        KeyEvent.KEYCODE_BUTTON_MODE -> "Home"
        KeyEvent.KEYCODE_BUTTON_THUMBL -> "Left stick press"
        KeyEvent.KEYCODE_BUTTON_THUMBR -> "Right stick press"
        KeyEvent.KEYCODE_BACK -> "Back"
        else ->
            KeyEvent.keyCodeToString(keyCode)
                .removePrefix("KEYCODE_BUTTON_")
                .removePrefix("KEYCODE_")
                .replace('_', ' ')
    }
