package com.yugentech.kasetto.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.yugentech.kasetto.GameSystem

/*
 * Kasetto's gaming identity, kept in one place: each console gets the colour of its hardware or
 * logo, and a line for its shelf. Matched by name so a console added to GameSystem later still
 * gets a sensible default before it's given its own.
 */

/** The console's signature colour: cartridge shells, badges and shelf markers use it. */
fun GameSystem?.accent(): Color =
    when (this?.name) {
        "NES" -> Color(0xFFD62828)
        "SNES" -> Color(0xFF6B5FC7)
        "GENESIS" -> Color(0xFF1F5FBF)
        "MASTER_SYSTEM" -> Color(0xFFC4302B)
        "GAME_GEAR" -> Color(0xFF3A3F4A)
        "GB" -> Color(0xFF6E8B12)
        "GBC" -> Color(0xFFE0A100)
        "GBA" -> Color(0xFF4B3CA7)
        "PS1" -> Color(0xFF00439C)
        else -> Color(0xFF5B3FD0)
    }

/** The line under a console's shelf heading. */
fun GameSystem.tagline(): String =
    when (name) {
        "NES" -> "8-bit classics"
        "SNES" -> "The 16-bit golden age"
        "GENESIS" -> "Blast processing"
        "MASTER_SYSTEM" -> "Sega's 8-bit era"
        "GAME_GEAR" -> "Colour on the go"
        "GB" -> "Four shades of green"
        "GBC" -> "Pocket-sized colour"
        "GBA" -> "32 bits in your pocket"
        "PS1" -> "The disc era begins"
        else -> "Your $label games"
    }

/**
 * A small badge naming a game's console, for covers in rows that mix consoles: a dot in the
 * console's colour and its short name, on a frosted chip over the art.
 */
@Composable
fun SystemBadge(system: GameSystem?, modifier: Modifier = Modifier) {
    if (system == null) return
    Tag(
        text = system.label,
        modifier = modifier,
        container = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.88f),
        size = TagSize.Small,
        dot = system.accent(),
    )
}
