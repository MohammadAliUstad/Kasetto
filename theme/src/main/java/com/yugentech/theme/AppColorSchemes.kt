package com.yugentech.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Kasetto's one palette, from the poster look: warm cream paper and ink, a flame orange to act
 * with, forest green and lime for play, and a soft pink. Dark is the same family on a warm
 * near-black; AMOLED takes that to true black (see getColorScheme).
 */
object AppColorSchemes {

    // The named colours, for the few places that paint with them directly
    val Flame = Color(0xFFF2591E)
    val FlameBright = Color(0xFFFF7A3D)
    val Forest = Color(0xFF0F4A33)
    val Lime = Color(0xFFC9F26B)
    val Blossom = Color(0xFFF2A8E6)
    val Cream = Color(0xFFF5F0E6)
    val Ink = Color(0xFF17130F)

    val KasettoLightColorScheme = lightColorScheme(
        primary = Flame,
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDCC8),
        onPrimaryContainer = Color(0xFF5A1A00),
        secondary = Forest,
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Lime,
        onSecondaryContainer = Color(0xFF16321F),
        tertiary = Color(0xFFA83C92),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFF8D2F2),
        onTertiaryContainer = Color(0xFF4A0F42),
        error = Color(0xFFC4302B),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD5),
        onErrorContainer = Color(0xFF5E0B07),
        background = Cream,
        onBackground = Ink,
        surface = Cream,
        onSurface = Ink,
        surfaceVariant = Color(0xFFE8E0D1),
        onSurfaceVariant = Color(0xFF5E554A),
        outline = Color(0xFF8D8376),
        outlineVariant = Color(0xFFD8CFBF),
        scrim = Color(0xFF000000),
        inverseSurface = Color(0xFF2A241E),
        inverseOnSurface = Color(0xFFF5F0E6),
        inversePrimary = FlameBright,
        surfaceDim = Color(0xFFDFD7C8),
        surfaceBright = Color(0xFFFBF8F2),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFAF6EE),
        surfaceContainer = Color(0xFFEFE8DC),
        surfaceContainerHigh = Color(0xFFE8E0D2),
        surfaceContainerHighest = Color(0xFFE1D8C8)
    )

    val KasettoDarkColorScheme = darkColorScheme(
        primary = FlameBright,
        onPrimary = Color(0xFF3A1000),
        primaryContainer = Color(0xFF6B2508),
        onPrimaryContainer = Color(0xFFFFDCC8),
        secondary = Lime,
        onSecondary = Color(0xFF18300A),
        secondaryContainer = Color(0xFF24452F),
        onSecondaryContainer = Color(0xFFD9F99A),
        tertiary = Blossom,
        onTertiary = Color(0xFF4A0F42),
        tertiaryContainer = Color(0xFF6B2A63),
        onTertiaryContainer = Color(0xFFFBD7F6),
        error = Color(0xFFFF8A7E),
        onError = Color(0xFF5E0B07),
        errorContainer = Color(0xFF8C1D16),
        onErrorContainer = Color(0xFFFFDAD5),
        background = Color(0xFF13100D),
        onBackground = Color(0xFFF2EBE0),
        surface = Color(0xFF13100D),
        onSurface = Color(0xFFF2EBE0),
        surfaceVariant = Color(0xFF3A332B),
        onSurfaceVariant = Color(0xFFC9BEB0),
        outline = Color(0xFF8F8578),
        outlineVariant = Color(0xFF3E3630),
        scrim = Color(0xFF000000),
        inverseSurface = Color(0xFFF2EBE0),
        inverseOnSurface = Color(0xFF2A241E),
        inversePrimary = Flame,
        surfaceDim = Color(0xFF13100D),
        surfaceBright = Color(0xFF3A332B),
        surfaceContainerLowest = Color(0xFF0D0B09),
        surfaceContainerLow = Color(0xFF1A1612),
        surfaceContainer = Color(0xFF201B16),
        surfaceContainerHigh = Color(0xFF2A241E),
        surfaceContainerHighest = Color(0xFF342D26)
    )
}
