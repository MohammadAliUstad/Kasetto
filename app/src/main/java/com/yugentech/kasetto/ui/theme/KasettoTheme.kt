package com.yugentech.kasetto.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yugentech.kasetto.settings.SettingsDataStore
import com.yugentech.theme.ThemeRepository
import com.yugentech.theme.Tint
import com.yugentech.theme.models.ThemeConfiguration
import org.koin.compose.koinInject

/**
 * The saved look for screens outside the main navigation (the game screen), read straight from
 * the theme repository. The main app themes itself through ThemeViewModel in MainActivity.
 */
@Composable
fun KasettoTheme(darkTheme: Boolean? = null, gameTint: Tint = Tint.Green, content: @Composable () -> Unit) {
    val themeRepository = koinInject<ThemeRepository>()
    val settings = koinInject<SettingsDataStore>()
    val config by themeRepository.themeConfiguration
        .collectAsStateWithLifecycle(initialValue = ThemeConfiguration())
    val haptics by settings.hapticsEnabled.collectAsStateWithLifecycle(initialValue = true)
    com.yugentech.theme.KasettoTheme(
        themeConfiguration = config,
        hapticsEnabled = haptics,
        darkOverride = darkTheme,
        gameTint = gameTint,
        content = content
    )
}
