package com.yugentech.kasetto.ui.main

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.library.GameSource
import com.yugentech.kasetto.ui.components.DialogAction
import com.yugentech.kasetto.ui.components.KasettoDialog

/** Which game's details are open, for [GameDetailsHost]. */
class GameDetailsState {
    var shown by mutableStateOf<Game?>(null)
    internal var confirmRemove by mutableStateOf<Game?>(null)

    fun open(game: Game) {
        shown = game
    }
}

@Composable fun rememberGameDetailsState(): GameDetailsState = remember { GameDetailsState() }

/**
 * A game's details sheet and the remove confirmation, for any screen that lists games. The
 * details keep up with [allGames], so a favourite toggled shows straight away.
 */
@Composable
fun GameDetailsHost(
    state: GameDetailsState,
    allGames: List<Game>,
    onPlay: (Game) -> Unit,
    onSetFavorite: (Game, Boolean) -> Unit,
    onRemove: (Game) -> Unit,
    /** All the time each game has been played, by id, for the sheet's "played for" line. */
    timeByGame: Map<String, Long> = emptyMap(),
) {
    val details = state.shown?.let { shown -> allGames.find { it.id == shown.id } ?: shown }
    details?.let { game ->
        GameDetailsSheet(
            game = game,
            playedMs = timeByGame[game.id] ?: 0L,
            onDismiss = { state.shown = null },
            onPlay = { onPlay(game) },
            onToggleFavorite = { onSetFavorite(game, !game.isFavorite) },
            onRemove = { state.confirmRemove = game },
        )
    }

    state.confirmRemove?.let { game ->
        val fromFolder = game.source is GameSource.Document
        KasettoDialog(
            title = if (fromFolder) "Hide ${game.title}?" else "Remove ${game.title}?",
            message =
                if (fromFolder) {
                    "It stays in its folder; Kasetto just stops showing it."
                } else {
                    "This removes Kasetto's copy. The original file isn't touched."
                },
            icon = Icons.Rounded.DeleteOutline,
            destructive = true,
            primaryLabel = if (fromFolder) "Hide" else "Remove",
            onPrimary = {
                onRemove(game)
                state.confirmRemove = null
            },
            onDismiss = { state.confirmRemove = null },
            secondaryActions = listOf(DialogAction("Cancel", { state.confirmRemove = null })),
        )
    }
}
