package com.yugentech.theme.builder

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.yugentech.theme.AppColorSchemes
import com.yugentech.theme.models.ThemeConfiguration
import com.yugentech.theme.models.ThemeMode

/** Whether [themeConfiguration] shows dark right now. */
@Composable
fun isDarkTheme(themeConfiguration: ThemeConfiguration): Boolean =
    when (themeConfiguration.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

/** Kasetto's palette in the right mode. [darkOverride] forces one (the game screen is dark). */
@Composable
fun getColorScheme(
    themeConfiguration: ThemeConfiguration,
    darkOverride: Boolean? = null
): ColorScheme {
    val isDarkMode = darkOverride ?: isDarkTheme(themeConfiguration)
    return when {
        !isDarkMode -> AppColorSchemes.KasettoLightColorScheme
        themeConfiguration.isAmoledMode -> AppColorSchemes.KasettoDarkColorScheme.toAmoled()
        else -> AppColorSchemes.KasettoDarkColorScheme
    }
}

/** True black behind everything, with the raised surfaces as near-blacks so they still read. */
fun ColorScheme.toAmoled(): ColorScheme =
    copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF0C0A08),
        surfaceContainer = Color(0xFF14110E),
        surfaceContainerHigh = Color(0xFF1C1814),
        surfaceContainerHighest = Color(0xFF25201B),
        scrim = Color.Black
    )
