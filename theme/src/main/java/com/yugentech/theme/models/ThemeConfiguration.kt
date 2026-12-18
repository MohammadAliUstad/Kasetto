package com.yugentech.theme.models

// The look someone can choose: light, dark or the system's, and true black for dark
data class ThemeConfiguration(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isAmoledMode: Boolean = false
)
