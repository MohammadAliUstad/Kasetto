package com.yugentech.kasetto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.yugentech.theme.Tint

/**
 * What the app is tuned to: the game on the needle, and the colour every screen takes from it.
 * One for the whole app, so opening a game's page tunes to it too.
 */
@Stable
class Tuning(val gameId: MutableState<String?>, private val tintState: MutableState<Tint>) {
    var tint by tintState
}

@Composable
fun rememberTuning(): Tuning {
    val gameId = rememberSaveable { mutableStateOf<String?>(null) }
    val tint = rememberSaveable { mutableStateOf(Tint.Green) }
    return remember { Tuning(gameId, tint) }
}

val LocalTuning = staticCompositionLocalOf<Tuning> { error("No Tuning above") }
