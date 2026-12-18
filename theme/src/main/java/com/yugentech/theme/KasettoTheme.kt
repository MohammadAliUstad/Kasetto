package com.yugentech.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalHapticFeedback
import com.yugentech.theme.builder.getColorScheme
import com.yugentech.theme.builder.getFontFamily
import com.yugentech.theme.builder.getTypography
import com.yugentech.theme.builder.isDarkTheme
import com.yugentech.theme.models.ThemeConfiguration
import com.yugentech.theme.tokens.LocalDesignTokens
import com.yugentech.theme.tokens.TokensCompact

/**
 * Kasetto's theme, built as QuillTheme: the colour scheme for [themeConfiguration], its font
 * through Quill's type scale, the design tokens, gated haptics, expressive motion and a soft
 * press dim in place of Material's ripple.
 * [darkOverride] forces a mode (the game screen is always dark).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun KasettoTheme(
    themeConfiguration: ThemeConfiguration,
    hapticsEnabled: Boolean = true,
    darkOverride: Boolean? = null,
    content: @Composable () -> Unit
) {
    val colorScheme = getColorScheme(themeConfiguration, darkOverride)
    // AMOLED only applies in dark mode, so it's showing only when both hold (see SheetTheme)
    val isDark = darkOverride ?: isDarkTheme(themeConfiguration)
    val amoledActive = isDark && themeConfiguration.isAmoledMode

    val currentTypography = remember {
        getTypography(getFontFamily(AppFont.Google))
    }

    CompositionLocalProvider(
        LocalDesignTokens provides TokensCompact,
        LocalHapticFeedback provides rememberGatedHaptics(hapticsEnabled),
        LocalAmoledActive provides amoledActive
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = currentTypography,
            motionScheme = MotionScheme.expressive()
        ) {
            // No Material ripples anywhere: pressed things dim softly instead
            val pressTint = colorScheme.onSurface
            val indication = remember(pressTint) { SoftPressIndication(pressTint) }
            CompositionLocalProvider(
                LocalIndication provides indication,
                LocalRippleConfiguration provides null,
                content = content
            )
        }
    }
}
