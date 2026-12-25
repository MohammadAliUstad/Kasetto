package com.yugentech.kasetto.ui.components

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat

/** The status bar's icons for a page whose top isn't the theme's own colour, put back when it goes. */
@Composable
fun StatusBarIcons(dark: Boolean) {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window, dark) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        val before = bars.isAppearanceLightStatusBars
        bars.isAppearanceLightStatusBars = dark
        onDispose { bars.isAppearanceLightStatusBars = before }
    }
}
