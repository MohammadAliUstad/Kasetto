package com.yugentech.kasetto.ui.library

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.ui.components.GameCard
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.StateLayout
import com.yugentech.kasetto.ui.components.SubScreenScaffold
import androidx.compose.foundation.layout.padding
import com.yugentech.kasetto.ui.components.GameArt
import kotlinx.coroutines.delay

/**
 * A grid of games (a whole shelf, search results), with Quill's grid entrance: the covers settle
 * in one after another in reading order, each fading in as it rises a few dp into its cell.
 */
@Composable
fun GameGrid(
    games: List<Game>,
    onGameClick: (Game) -> Unit,
    onGameLongClick: (Game) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    // A new list ripples in again; the same list just re-shown doesn't
    val startedAt = remember(games.firstOrNull()?.id) { SystemClock.uptimeMillis() }
    val rise = with(LocalDensity.current) { 16.dp.toPx() }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 104.dp),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        itemsIndexed(games, key = { _, game -> game.id }) { index, game ->
            val progress =
                remember(startedAt) {
                    val late = SystemClock.uptimeMillis() - startedAt > ENTRANCE_WINDOW_MS
                    Animatable(if (late) 1f else 0f)
                }
            LaunchedEffect(startedAt) {
                if (progress.value < 1f) {
                    delay(index.coerceAtMost(15) * 35L)
                    progress.animateTo(
                        1f,
                        spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                }
            }
            GameCard(
                game = game,
                onClick = { onGameClick(game) },
                onLongClick = { onGameLongClick(game) },
                width = null,
                twoLineTitle = true,
                modifier =
                    Modifier.animateItem().graphicsLayer {
                        alpha = progress.value
                        translationY = (1f - progress.value) * rise
                    },
            )
        }
    }
}

private const val ENTRANCE_WINDOW_MS = 700L

/** A whole shelf, opened from its "See all": a round back button and big title over the grid. */
@Composable
fun ShelfScreen(
    shelf: Shelf,
    onBack: () -> Unit,
    onPlay: (Game) -> Unit,
    onDetails: (Game) -> Unit,
) {
    val count = shelf.games.size
    SubScreenScaffold(
        title = shelf.title,
        subtitle = if (count == 1) "1 game" else "$count games",
        onBack = onBack,
    ) { padding ->
        if (shelf.games.isEmpty()) {
            StateLayout(
                art = GameArt.Package,
                title = "Nothing on this shelf",
                message = "Games you add, play or favourite will turn up here.",
                modifier = Modifier.padding(padding),
            )
            return@SubScreenScaffold
        }
        GameGrid(
            games = shelf.games,
            onGameClick = onPlay,
            onGameLongClick = onDetails,
            contentPadding =
                PaddingValues(
                    start = Gutter.Page,
                    end = Gutter.Page,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 24.dp,
                ),
        )
    }
}
