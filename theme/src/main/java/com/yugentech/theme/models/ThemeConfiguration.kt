package com.yugentech.theme.models

import com.yugentech.theme.Tint

// The look someone can choose: light, dark or the system's, true black for dark, and one colour
// for the whole app (null: the colour of the game that's up)
data class ThemeConfiguration(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isAmoledMode: Boolean = false,
    val tint: Tint? = null
)
