package com.yugentech.theme.builder

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.yugentech.theme.FunnelDisplay
import com.yugentech.theme.FunnelSans

private fun display(size: Int, line: Int) =
    TextStyle(
        fontFamily = FunnelDisplay,
        fontWeight = FontWeight.Medium,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = (-0.03).em,
    )

private fun text(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(
        fontFamily = FunnelSans,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = 0.sp,
    )

/** The type scale: display, headline and titleLarge in Funnel Display, the rest in Funnel Sans. */
fun getTypography(): Typography =
    Typography(
        displayLarge = display(66, 62),
        displayMedium = display(48, 46),
        displaySmall = display(38, 38),
        headlineLarge = display(32, 34),
        headlineMedium = display(27, 32),
        headlineSmall = display(24, 28),
        titleLarge = display(21, 26),
        titleMedium = text(17, 24, FontWeight.Medium),
        titleSmall = text(15, 20, FontWeight.Medium),
        bodyLarge = text(17, 24),
        bodyMedium = text(15, 21),
        bodySmall = text(14, 19),
        labelLarge = text(16, 20, FontWeight.Medium),
        labelMedium = text(14, 18, FontWeight.Medium),
        labelSmall = text(13, 16, FontWeight.Medium),
    )
