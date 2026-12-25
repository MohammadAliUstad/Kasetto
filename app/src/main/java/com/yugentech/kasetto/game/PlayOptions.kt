package com.yugentech.kasetto.game

import android.content.pm.ActivityInfo

/** How big the on-screen controls are. */
enum class ControlsSize(val label: String, val scale: Float) {
    SMALL("Small", 0.85f),
    MEDIUM("Medium", 1f),
    LARGE("Large", 1.2f),
}

/** The faintest the on-screen controls go, in percent: any less and they can't be found again. */
const val MIN_STRENGTH = 30

/** Which way up games play. */
enum class ScreenMode(val label: String, val orientation: Int) {
    LANDSCAPE("Sideways", ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE),
    PORTRAIT("Upright", ActivityInfo.SCREEN_ORIENTATION_PORTRAIT),
    AUTO("Either", ActivityInfo.SCREEN_ORIENTATION_USER);

    fun next(): ScreenMode = entries[(ordinal + 1) % entries.size]
}

/** Everything about playing that applies to every game and is kept in settings. */
data class PlayOptions(
    val size: ControlsSize = ControlsSize.MEDIUM,
    /** How strongly the on-screen controls show over the game, in percent, on top of their style. */
    val strength: Int = 100,
    val screen: ScreenMode = ScreenMode.LANDSCAPE,
    val rumble: Boolean = true,
    /** On consoles with analog sticks, the left pad is a stick rather than a D-pad. */
    val touchStick: Boolean = false,
)
