package com.yugentech.kasetto.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Kasetto's layout rules, in one place so every screen follows them. Things are built into the
 * page rather than floating on it: text and rows sit on the gutter, bands run edge to edge, and
 * corners are small, as on a moulded case.
 */

object Gutter {
    /** Where text and rows start on a page. */
    val Page = 20.dp

    /** Where the picture's surround starts on Play. */
    val Screen = 14.dp

    /** Where everything starts in a sheet or dialog. */
    val Sheet = 22.dp
}

/** The space between a page's sections. */
val SectionGap = 24.dp

object KasettoShapes {
    /** Dialogs and the tops of sheets. */
    val Sheet = RoundedCornerShape(18.dp)

    /** Raised cards. */
    val Card = RoundedCornerShape(12.dp)

    /** Buttons, fields and wells. */
    val Key = RoundedCornerShape(9.dp)

    /** Swatches and small labels. */
    val Small = RoundedCornerShape(6.dp)
}

/** Heights shared by buttons, icon keys and fields, so things in a row line up. */
enum class ControlSize(val height: Dp) {
    /** Actions inside a row. */
    Small(40.dp),

    /** The default. */
    Medium(48.dp),

    /** A sheet's or dialog's main action. */
    Large(56.dp),
}
