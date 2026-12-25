package com.yugentech.theme

import androidx.annotation.FontRes
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

/*
 * The Funnel pair (SIL Open Font License): Display for game names, titles and headings, Sans for
 * everything smaller. Both are variable, light to extra bold.
 */

@OptIn(ExperimentalTextApi::class)
private fun variable(@FontRes res: Int): FontFamily =
    FontFamily(
        listOf(
                FontWeight.Light,
                FontWeight.Normal,
                FontWeight.Medium,
                FontWeight.SemiBold,
                FontWeight.Bold,
                FontWeight.ExtraBold,
            )
            .map { weight ->
                Font(
                    resId = res,
                    weight = weight,
                    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
                )
            }
    )

val FunnelDisplay: FontFamily = variable(R.font.funnel_display)

val FunnelSans: FontFamily = variable(R.font.funnel_sans)
