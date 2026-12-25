package com.yugentech.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import com.yugentech.theme.builder.getPalette
import com.yugentech.theme.builder.getTypography
import com.yugentech.theme.models.ThemeConfiguration
import com.yugentech.theme.tokens.LocalDesignTokens
import com.yugentech.theme.tokens.TokensCompact

private const val RETUNE_MS = 380

/**
 * Kasetto's theme: the palette for [themeConfiguration] and [gameTint], the Funnel type scale,
 * gated haptics and a soft press dim in place of Material's ripple. A new colour slides in from
 * the old one, as the needle comes to rest on another game.
 * [darkOverride] forces a mode (the game screen is always dark).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun KasettoTheme(
    themeConfiguration: ThemeConfiguration,
    hapticsEnabled: Boolean = true,
    darkOverride: Boolean? = null,
    /** The colour of the game that's up, used unless the player has fixed one. */
    gameTint: Tint = Tint.Green,
    content: @Composable () -> Unit
) {
    val palette = getPalette(themeConfiguration, themeConfiguration.tint ?: gameTint, darkOverride).retuned()
    val colorScheme = remember(palette) { palette.toColorScheme() }
    val typography = remember { getTypography() }
    val pressTint = palette.ink
    val indication = remember(pressTint) { SoftPressIndication(pressTint) }

    CompositionLocalProvider(
        LocalDesignTokens provides TokensCompact,
        LocalHapticFeedback provides rememberGatedHaptics(hapticsEnabled),
        LocalPalette provides palette,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            motionScheme = MotionScheme.standard()
        ) {
            CompositionLocalProvider(
                LocalIndication provides indication,
                LocalRippleConfiguration provides null,
                content = content
            )
        }
    }
}

@Composable
private fun Palette.retuned(): Palette {
    @Composable
    fun slide(color: Color): Color {
        val shown by animateColorAsState(color, tween(RETUNE_MS), label = "retune")
        return shown
    }
    return Palette(slide(base), slide(raised), slide(sunk), slide(pale), slide(ink), slide(accent), isLight)
}
