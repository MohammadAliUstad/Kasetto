package com.yugentech.kasetto.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Kasetto's layout rules, in one place so every screen follows them.
 *
 * Gutters: text, lists and shelves line up on the page gutter. Colour blocks and big cards sit
 * 8 dp further out, so they read as posters laid on the page rather than boxes around its text.
 * Sheets follow the same rule with a wider gutter.
 *
 * Shapes: one radius per kind of thing, largest for the biggest. A shape nested in another takes
 * the outer radius less the padding between them (a 28 card with 8 padding holds a 20 tile).
 */

object Gutter {
    /** Where text, list rows and the first cover of a shelf start. */
    val Page = 20.dp

    /** Where colour blocks and full-width cards start on a page. */
    val Block = 12.dp

    /** Where text starts in a sheet or dialog. */
    val Sheet = 24.dp

    /** Where cards start in a sheet. */
    val SheetBlock = 16.dp
}

/** The padding inside a colour block. */
val BlockPadding = 22.dp

/** The space between a page's title and what's under it, and between its sections. */
val SectionGap = 16.dp

object KasettoShapes {
    /** Colour blocks, dialogs, the tops of sheets and the pause menu. */
    val Block = RoundedCornerShape(36.dp)

    /** Soft cards a hundred or so dp tall: add options, recently played, feature cards. */
    val Card = RoundedCornerShape(28.dp)

    /** Compact tiles, and anything nested in a card: console tiles, theme swatches. */
    val Tile = RoundedCornerShape(20.dp)

    /** Box art on a shelf, in a grid or on a sheet. */
    val Cover = RoundedCornerShape(16.dp)

    /** Box art shown small, as in the fan on Settings. */
    val CoverSmall = RoundedCornerShape(10.dp)
}

/** Heights shared by pill buttons, round buttons and fields, so things in a row line up. */
enum class ControlSize(val height: Dp) {
    /** Inline actions: Get, Rescan, a row's remove button. */
    Small(40.dp),

    /** The default: header buttons, secondary actions, the search field. */
    Medium(48.dp),

    /** A screen's or block's main action: Play, a dialog's confirm. */
    Large(56.dp),
}
