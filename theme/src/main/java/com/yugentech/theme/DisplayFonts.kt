package com.yugentech.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

/*
 * The display faces of the bold redesign, used for a few big moments only (the Home headline,
 * the game of the day, the welcome screen); everything else stays in the chosen app font.
 */

/** Chunky poster type, for a game's name set huge. One weight. */
val BowlbyOne: FontFamily = FontFamily(Font(R.font.bowlby_one))

/** A soft grotesque for big, light headlines. Variable: light to bold. */
@OptIn(ExperimentalTextApi::class)
val Bricolage: FontFamily =
    FontFamily(
        listOf(300 to FontWeight.Light, 400 to FontWeight.Normal, 600 to FontWeight.SemiBold, 800 to FontWeight.ExtraBold)
            .map { (axis, weight) ->
                Font(
                    resId = R.font.bricolage_grotesque,
                    weight = weight,
                    variationSettings = FontVariation.Settings(FontVariation.weight(axis)),
                )
            }
    )

/** Outfit at every weight, for the welcome screen's geometric look. */
@OptIn(ExperimentalTextApi::class)
val OutfitDisplay: FontFamily =
    FontFamily(
        listOf(400 to FontWeight.Normal, 500 to FontWeight.Medium, 700 to FontWeight.Bold).map { (axis, weight) ->
            Font(
                resId = R.font.outfit,
                weight = weight,
                variationSettings = FontVariation.Settings(FontVariation.weight(axis)),
            )
        }
    )
