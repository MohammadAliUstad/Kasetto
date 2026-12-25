package com.yugentech.theme.builder

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import com.yugentech.theme.Palette
import com.yugentech.theme.Tint
import com.yugentech.theme.models.ThemeConfiguration
import com.yugentech.theme.models.ThemeMode
import com.yugentech.theme.toBlack

/** Whether [themeConfiguration] shows dark right now. */
@Composable
fun isDarkTheme(themeConfiguration: ThemeConfiguration): Boolean =
    when (themeConfiguration.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

/** [tint] in the right mode. [darkOverride] forces one (the game screen is dark). */
@Composable
fun getPalette(
    themeConfiguration: ThemeConfiguration,
    tint: Tint,
    darkOverride: Boolean? = null,
): Palette {
    val isDarkMode = darkOverride ?: isDarkTheme(themeConfiguration)
    return when {
        !isDarkMode -> tint.light
        themeConfiguration.isAmoledMode -> tint.dark.toBlack()
        else -> tint.dark
    }
}
