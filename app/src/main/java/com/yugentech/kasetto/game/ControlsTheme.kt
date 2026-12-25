package com.yugentech.kasetto.game

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.yugentech.kasetto.GameSystem
import com.yugentech.theme.Palette
import com.yugentech.theme.Vermilion
import com.yugentech.theme.VermilionBottom

/**
 * How one on-screen button is painted: at rest (from [fill] at the top to [fillLow] at the
 * bottom), held down, its rim, its label, and the [well] it's set in, if it has one.
 */
data class ButtonColors(
    val fill: Color,
    val pressed: Color,
    val rim: Color,
    val label: Color,
    val fillLow: Color = fill,
    val well: Color = Color.Transparent,
)

/**
 * The looks the on-screen controls come in. Each paints the D-pad, shoulders and small buttons
 * one way ([control]) and the face buttons, which can follow the console, another ([face]).
 * Kept by [name] in settings, so entries can be reordered but not renamed.
 */
enum class ControlsTheme(val label: String) {
    /** Keys set into the console face, in the game's own colour. */
    Moulded("Moulded"),
    Glass("Glass"),
    /** The console's own button colours. */
    Console("Original"),
    Vermilion("Vermilion"),
    /** Candy colours, like a cabinet's buttons. */
    Arcade("Arcade"),
    Midnight("Midnight"),
    /** Just rings, to see the most of the game. */
    Outline("Outline");

    /** The D-pad, shoulders, Start and Select. */
    fun control(palette: Palette): ButtonColors =
        when (this) {
            Moulded ->
                ButtonColors(
                    fill = palette.raised,
                    fillLow = palette.base,
                    pressed = VermilionBottom,
                    rim = palette.pale.copy(alpha = 0.45f),
                    label = palette.ink,
                    well = palette.sunk,
                )
            Glass -> ButtonColors(White.copy(alpha = 0.18f), Lit, White.copy(alpha = 0.35f), White.copy(alpha = 0.85f))
            Console -> ButtonColors(Shell, Color(0xFF3A3640), White.copy(alpha = 0.16f), White.copy(alpha = 0.88f))
            Vermilion -> ButtonColors(palette.sunk.copy(alpha = 0.7f), Lit, VermilionBottom.copy(alpha = 0.7f), palette.ink)
            Arcade -> ButtonColors(Shell, Color(0xFF3D3D52), Color(0xFFE9B93A).copy(alpha = 0.6f), White)
            Midnight -> ButtonColors(Black.copy(alpha = 0.62f), Black.copy(alpha = 0.9f), White.copy(alpha = 0.12f), White.copy(alpha = 0.8f))
            Outline -> ButtonColors(Color.Transparent, White.copy(alpha = 0.22f), White.copy(alpha = 0.55f), White.copy(alpha = 0.75f))
        }

    /** A face button, by its [label] on [system] ("A", "✕") and its place among them. */
    fun face(palette: Palette, system: GameSystem, label: String, index: Int): ButtonColors =
        when (this) {
            Moulded ->
                ButtonColors(
                    fill = palette.pale,
                    fillLow = palette.pale.copy(alpha = 0.82f).compositeOver(palette.sunk),
                    pressed = VermilionBottom,
                    rim = White.copy(alpha = 0.35f),
                    label = palette.sunk,
                    well = palette.sunk,
                )
            Console -> consoleFace(system, label)
            Vermilion -> ButtonColors(VermilionBottom, Color(0xFFFFA68E), White.copy(alpha = 0.25f), Color(0xFF2B0C04))
            Arcade -> {
                val candy = ArcadeCandy[index % ArcadeCandy.size]
                ButtonColors(candy, White.copy(alpha = 0.35f).compositeOver(candy), White.copy(alpha = 0.35f), Black)
            }
            else -> control(palette)
        }

    companion object {
        val Default = Moulded

        fun fromName(name: String?): ControlsTheme = entries.firstOrNull { it.name == name } ?: Default
    }
}

private val White = Color.White
private val Black = Color(0xFF0B0B0D)
private val Shell = Color(0xFF26232B)
private val Lit = Vermilion.copy(alpha = 0.6f)

/** Red, yellow, green and blue, as on an arcade panel. */
private val ArcadeCandy =
    listOf(Color(0xFFDF4A50), Color(0xFFE9B93A), Color(0xFF4DB07F), Color(0xFF4F8FD6))

/** A dark button with its symbol in colour, as on the PlayStation pad. */
private fun symbol(color: Color) = ButtonColors(Shell, Color(0xFF3A3640), color.copy(alpha = 0.5f), color)

/** A button moulded in [color], with a white label. */
private fun moulded(color: Color, label: Color = White) =
    ButtonColors(color, White.copy(alpha = 0.25f).compositeOver(color), White.copy(alpha = 0.2f), label)

/** The buttons as the console's own pad has them. */
private fun consoleFace(system: GameSystem, label: String): ButtonColors =
    when (system) {
        // The Super Famicom and PAL pad's four colours
        GameSystem.SNES ->
            when (label) {
                "A" -> moulded(Color(0xFFC8323A))
                "B" -> moulded(Color(0xFFE0B437), Black)
                "X" -> moulded(Color(0xFF3B62BF))
                else -> moulded(Color(0xFF2F8C52))
            }
        GameSystem.PS1 ->
            when (label) {
                "△" -> symbol(Color(0xFF3FD0A0))
                "○" -> symbol(Color(0xFFFF6A6A))
                "✕" -> symbol(Color(0xFF7FA8FF))
                else -> symbol(Color(0xFFF39BD8))
            }
        GameSystem.NES -> moulded(Color(0xFFB8202F))
        GameSystem.GB, GameSystem.GBC -> moulded(Color(0xFF8E2356))
        GameSystem.GBA -> moulded(Color(0xFF76728F))
        GameSystem.GENESIS, GameSystem.MASTER_SYSTEM, GameSystem.GAME_GEAR -> moulded(Color(0xFF1C1B1F))
    }
