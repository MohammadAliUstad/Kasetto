package com.yugentech.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * One deep colour and the four that go with it. A screen is painted in one palette and nothing
 * else, plus [accent] for the play key and whatever is picked.
 */
data class Palette(
    /** The page. */
    val base: Color,
    /** Raised: keys, buttons, the band behind the game that's up. */
    val raised: Color,
    /** Sunk into the page: the tuner, wells, the screen's surround. */
    val sunk: Color,
    /** The pale version, for quiet text and the scale's ticks. */
    val pale: Color,
    val ink: Color,
    /** Vermilion, dark enough in light mode to read as text. */
    val accent: Color,
    val isLight: Boolean,
)

/** The play key and the needle, the same on every palette. */
val Vermilion = Color(0xFFFF6B47)
val VermilionTop = Color(0xFFFF8262)
val VermilionBottom = Color(0xFFF75B36)
val OnVermilion = Color(0xFF2B0C04)

private fun dark(base: Long, raised: Long, sunk: Long, pale: Long, ink: Long) =
    Palette(Color(base), Color(raised), Color(sunk), Color(pale), Color(ink), Vermilion, isLight = false)

private fun light(base: Long, raised: Long, sunk: Long, pale: Long, ink: Long) =
    Palette(Color(base), Color(raised), Color(sunk), Color(pale), Color(ink), Color(0xFFB83210), isLight = true)

/** Kasetto's colours. Each game has one of its own, or the player keeps the whole app in one. */
enum class Tint(val label: String, val dark: Palette, val light: Palette, val swatch: Color) {
    Green(
        "Green",
        dark(0xFF12302A, 0xFF1D443B, 0xFF0A1F1B, 0xFFA9CDBF, 0xFFF3EFE6),
        light(0xFFD9E7DF, 0xFFC6DACF, 0xFFC2D7CC, 0xFF33594E, 0xFF0C2720),
        Color(0xFF1D443B),
    ),
    Oxblood(
        "Oxblood",
        dark(0xFF3B121B, 0xFF562029, 0xFF250910, 0xFFEBB8B0, 0xFFF8EEE8),
        light(0xFFF1DEDA, 0xFFE6CBC6, 0xFFE2C5BF, 0xFF7A3A42, 0xFF2A0A10),
        Color(0xFF5C1E2A),
    ),
    Ink(
        "Ink",
        dark(0xFF171F47, 0xFF28326A, 0xFF0D1230, 0xFFB9C4F4, 0xFFF1F1F8),
        light(0xFFDEE2F3, 0xFFCBD1EB, 0xFFC6CDE8, 0xFF3C4880, 0xFF10163A),
        Color(0xFF2A3676),
    ),
    Ochre(
        "Ochre",
        dark(0xFF35220A, 0xFF513614, 0xFF201404, 0xFFEBC98F, 0xFFF9F1E2),
        light(0xFFF0E2C8, 0xFFE4D1AC, 0xFFDFCBA3, 0xFF6B4B17, 0xFF2B1A05),
        Color(0xFFB9812F),
    );

    companion object {
        /** The colour a game called [name] always gets. */
        fun forName(name: String): Tint {
            // FNV-1a: names that differ by a letter still land on different colours
            var hash = 0x811C9DC5.toInt()
            name.lowercase().forEach { hash = (hash xor it.code) * 0x01000193 }
            return entries[((hash ushr 13) xor hash).and(0x7FFFFFFF) % entries.size]
        }
    }
}

/** True black behind everything, keeping a trace of the colour in what's raised. */
fun Palette.toBlack(): Palette =
    copy(
        base = Color.Black,
        raised = lerp(Color.Black, raised, 0.6f),
        sunk = lerp(Color.Black, sunk, 0.6f),
    )

val LocalPalette = compositionLocalOf { Tint.Green.dark }

/** The palette in Material's terms, for what reads MaterialTheme (text fields, sheets, dialogs). */
fun Palette.toColorScheme(): ColorScheme {
    val scheme = if (isLight) lightColorScheme() else darkColorScheme()
    return scheme.copy(
        primary = accent,
        onPrimary = if (isLight) Color.White else OnVermilion,
        primaryContainer = raised,
        onPrimaryContainer = ink,
        inversePrimary = Vermilion,
        secondary = pale,
        onSecondary = sunk,
        secondaryContainer = raised,
        onSecondaryContainer = ink,
        tertiary = pale,
        onTertiary = sunk,
        tertiaryContainer = raised,
        onTertiaryContainer = ink,
        error = if (isLight) Color(0xFFA3161B) else Color(0xFFFFA79B),
        onError = if (isLight) Color.White else Color(0xFF4A0A06),
        background = base,
        onBackground = ink,
        surface = base,
        onSurface = ink,
        surfaceVariant = raised,
        onSurfaceVariant = pale,
        surfaceTint = Color.Transparent,
        inverseSurface = ink,
        inverseOnSurface = base,
        outline = pale.copy(alpha = 0.6f),
        outlineVariant = pale.copy(alpha = 0.2f),
        surfaceDim = sunk,
        surfaceBright = raised,
        surfaceContainerLowest = sunk,
        surfaceContainerLow = lerp(base, raised, 0.45f),
        surfaceContainer = raised,
        surfaceContainerHigh = lerp(raised, pale, 0.08f),
        surfaceContainerHighest = lerp(raised, pale, 0.16f),
    )
}
