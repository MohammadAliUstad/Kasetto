package com.yugentech.kasetto.game

import androidx.compose.ui.graphics.Color
import com.yugentech.kasetto.GameSystem
import com.yugentech.kasetto.ui.components.accent
import com.yugentech.theme.AppColorSchemes

/** How one on-screen button is painted: at rest, held down, its rim, and its label. */
data class ButtonColors(val fill: Color, val pressed: Color, val rim: Color, val label: Color)

/**
 * The looks the on-screen controls come in. Each paints the D-pad, shoulders and small buttons
 * one way ([control]) and the face buttons, which can follow the console, another ([face]).
 * Kept by [name] in settings, so entries can be reordered but not renamed.
 */
enum class ControlsTheme(val label: String, val description: String) {
    Glass("Glass", "See-through, lighting up flame"),
    Console("Console", "Each console's own button colours"),
    Flame("Flame", "Kasetto's flame, bold and easy to find"),
    Arcade("Arcade", "Candy-coloured, like a cabinet's buttons"),
    Midnight("Midnight", "Dark, for bright games"),
    Outline("Outline", "Just rings, to see the most of the game");

    /** The D-pad, shoulders, Start and Select, pause, rewind and fast-forward. */
    fun control(): ButtonColors =
        when (this) {
            Glass -> ButtonColors(White.copy(alpha = 0.18f), FlamePressed, White.copy(alpha = 0.35f), White.copy(alpha = 0.85f))
            Console -> ButtonColors(Shell.copy(alpha = 0.72f), Shell.copy(alpha = 0.95f), White.copy(alpha = 0.14f), White.copy(alpha = 0.85f))
            Flame -> ButtonColors(Ink.copy(alpha = 0.55f), FlamePressed, AppColorSchemes.FlameBright.copy(alpha = 0.7f), Cream)
            Arcade -> ButtonColors(Shell.copy(alpha = 0.75f), Color(0xFF3D3D52), Color(0xFFFFD23F).copy(alpha = 0.6f), White)
            Midnight -> ButtonColors(Ink.copy(alpha = 0.62f), Ink.copy(alpha = 0.9f), White.copy(alpha = 0.12f), White.copy(alpha = 0.8f))
            Outline -> ButtonColors(Color.Transparent, White.copy(alpha = 0.22f), White.copy(alpha = 0.55f), White.copy(alpha = 0.75f))
        }

    /** A face button, by its [label] on [system] ("A", "✕") and its place among them. */
    fun face(system: GameSystem, label: String, index: Int): ButtonColors =
        when (this) {
            Console -> consoleFace(system, label)
            Flame ->
                ButtonColors(
                    AppColorSchemes.Flame.copy(alpha = 0.85f),
                    AppColorSchemes.FlameBright,
                    White.copy(alpha = 0.25f),
                    White,
                )
            Arcade -> {
                val candy = ArcadeCandy[index % ArcadeCandy.size]
                ButtonColors(candy.copy(alpha = 0.88f), candy, White.copy(alpha = 0.35f), Ink)
            }
            else -> control()
        }

    companion object {
        val Default = Glass

        fun fromName(name: String?): ControlsTheme = entries.firstOrNull { it.name == name } ?: Default
    }
}

private val White = Color.White
private val Ink = AppColorSchemes.Ink
private val Cream = AppColorSchemes.Cream
private val Shell = Color(0xFF26232B)
private val FlamePressed = AppColorSchemes.FlameBright.copy(alpha = 0.55f)

/** Red, yellow, green and blue, as on an arcade panel. */
private val ArcadeCandy =
    listOf(Color(0xFFFF4D5E), Color(0xFFFFD23F), Color(0xFF3DDC97), Color(0xFF4DA3FF))

/** A dark button with its symbol in colour, as on the PlayStation pad. */
private fun symbol(color: Color) =
    ButtonColors(Shell.copy(alpha = 0.78f), Shell, color.copy(alpha = 0.5f), color)

/** A button moulded in [color], with a white label. */
private fun moulded(color: Color, label: Color = White) =
    ButtonColors(color.copy(alpha = 0.85f), color, White.copy(alpha = 0.2f), label)

/** The buttons as the console's own pad has them. Anything unknown takes the console's colour. */
private fun consoleFace(system: GameSystem, label: String): ButtonColors =
    when (system.name) {
        // The Super Famicom and PAL pad's four colours
        "SNES" ->
            when (label) {
                "A" -> moulded(Color(0xFFD9262E))
                "B" -> moulded(Color(0xFFF2C12E), Ink)
                "X" -> moulded(Color(0xFF2E5FD9))
                else -> moulded(Color(0xFF239B4F))
            }
        "PS1" ->
            when (label) {
                "△" -> symbol(Color(0xFF3FD0A0))
                "○" -> symbol(Color(0xFFFF5A5A))
                "✕" -> symbol(Color(0xFF7FA8FF))
                else -> symbol(Color(0xFFF39BD8))
            }
        "NES" -> moulded(Color(0xFFC8102E))
        "GB", "GBC" -> moulded(Color(0xFF9C1F5A))
        "GBA" -> moulded(Color(0xFF8A86A6))
        "GENESIS", "MASTER_SYSTEM", "GAME_GEAR" -> moulded(Color(0xFF1C1B1F))
        else -> moulded(system.accent())
    }
