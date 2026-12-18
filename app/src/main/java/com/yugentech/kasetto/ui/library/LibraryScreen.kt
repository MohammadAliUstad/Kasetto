package com.yugentech.kasetto.ui.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideogameAsset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yugentech.kasetto.GameSystem
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.library.PlayStats
import com.yugentech.kasetto.ui.components.GameShelfRow
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.PageSkeleton
import com.yugentech.kasetto.ui.components.RoundButton
import com.yugentech.kasetto.ui.components.SectionGap
import com.yugentech.kasetto.ui.components.ShelfHeader
import com.yugentech.kasetto.ui.components.TabHeader
import com.yugentech.kasetto.ui.components.tagline
import com.yugentech.theme.tokens.dimensions.AppAnimations.Easings.EmphasizedDecelerate

private const val RISE_MS = 550
private const val FADE_OUT_MS = 120

/** What Home shows: a placeholder while it loads, the welcome screen, or your week and shelves. */
private enum class LibraryState {
    Loading,
    Empty,
    Shelves,
}

/**
 * Home, the one page for your games: "Your week" up top (time played, the week's days, streaks
 * and one button to play), what you've played lately, today's game of the day, then the shelves
 * that resurface games. Search and the consoles open from the header. An empty library gets the
 * welcome screen instead.
 */
@Composable
fun LibraryScreen(
    games: List<Game>?,
    stats: PlayStats,
    contentPadding: PaddingValues,
    onPlay: (Game) -> Unit,
    onDetails: (Game) -> Unit,
    onOpenShelf: (String) -> Unit,
    onAddGames: () -> Unit,
    onConsoles: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val riseDistancePx = with(LocalDensity.current) { 24.dp.roundToPx() }
    val state =
        when {
            games == null -> LibraryState.Loading
            games.isEmpty() -> LibraryState.Empty
            else -> LibraryState.Shelves
        }
    var searchOpen by rememberSaveable { mutableStateOf(false) }

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        // The content rises in as Quill's does, and cross-fades when the first game is added or
        // the last one removed
        AnimatedContent(
            targetState = state,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                if (initialState == LibraryState.Loading) {
                    fadeIn(tween(RISE_MS, easing = EmphasizedDecelerate)) togetherWith ExitTransition.None
                } else {
                    fadeIn(tween(RISE_MS - FADE_OUT_MS, delayMillis = FADE_OUT_MS, easing = EmphasizedDecelerate)) togetherWith
                        fadeOut(tween(FADE_OUT_MS))
                }
            },
            label = "libraryContent",
        ) { target ->
            val riseIn =
                Modifier.animateEnterExit(
                    enter = slideInVertically(tween(RISE_MS, easing = EmphasizedDecelerate)) { riseDistancePx },
                    exit = ExitTransition.None,
                )
            when (target) {
                LibraryState.Loading -> PageSkeleton("kasetto")
                LibraryState.Empty ->
                    WelcomeScreen(
                        onAddGames = onAddGames,
                        bottomPadding = contentPadding.calculateBottomPadding(),
                        modifier = riseIn,
                    )
                LibraryState.Shelves ->
                    Shelves(
                        games = games.orEmpty(),
                        stats = stats,
                        bottomPadding = contentPadding.calculateBottomPadding(),
                        riseIn = riseIn,
                        onPlay = onPlay,
                        onDetails = onDetails,
                        onOpenShelf = onOpenShelf,
                        onSearch = { searchOpen = true },
                        onConsoles = onConsoles,
                    )
            }
        }

        AnimatedVisibility(
            visible = searchOpen && !games.isNullOrEmpty(),
            enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 20 },
            exit = fadeOut(tween(160)),
        ) {
            SearchPage(
                games = games.orEmpty(),
                bottomPadding = contentPadding.calculateBottomPadding(),
                onClose = { searchOpen = false },
                onPlay = onPlay,
                onDetails = onDetails,
            )
        }
    }
    // Removing the last game while searching closes search, so it doesn't come back later
    LaunchedEffect(games.isNullOrEmpty()) { if (games.isNullOrEmpty()) searchOpen = false }
}

@Composable
private fun Shelves(
    games: List<Game>,
    stats: PlayStats,
    bottomPadding: Dp,
    riseIn: Modifier,
    onPlay: (Game) -> Unit,
    onDetails: (Game) -> Unit,
    onOpenShelf: (String) -> Unit,
    onSearch: () -> Unit,
    onConsoles: () -> Unit,
) {
    val played =
        remember(games) {
            games.filter { it.lastPlayedAt != null }.sortedByDescending { it.lastPlayedAt }
        }
    // The big button plays the last game, or before anything's been played, today's first pick
    val next = played.firstOrNull() ?: remember(games) { todaysPicks(games).firstOrNull() }
    // Today's picks for the game of the day, leaving out the one the week's button already offers
    val picks = remember(games, next) { todaysPicks(games).filter { it.id != next?.id } }
    var pickIndex by rememberSaveable { mutableIntStateOf(0) }
    val pick = picks.getOrNull(pickIndex % picks.size.coerceAtLeast(1))
    LaunchedEffect(picks.size) { if (pickIndex >= picks.size) pickIndex = 0 }

    val recentlyAdded = remember(games) { recentlyAdded(games) }
    val favorites = remember(games) { games.filter { it.isFavorite } }
    val neverPlayed = remember(games) { neverPlayed(games) }
    val dusty = remember(games) { dusty(games) }
    val bySystem =
        remember(games) {
            GameSystem.entries.mapNotNull { system ->
                games.filter { it.system == system }.takeIf { it.isNotEmpty() }?.let { system to it }
            }
        }

    Column(
        modifier =
            Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = bottomPadding + SectionGap),
    ) {
        TabHeader("kasetto") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (bySystem.size > 1) {
                    RoundButton(Icons.Rounded.VideogameAsset, "Consoles", onClick = onConsoles)
                }
                RoundButton(Icons.Rounded.Search, "Search your games", onClick = onSearch)
            }
        }
        YourWeek(stats = stats, next = next, onPlay = onPlay)

        Column(riseIn.padding(top = SectionGap), verticalArrangement = Arrangement.spacedBy(SectionGap)) {
            val earlier = played.drop(1)
            if (earlier.isNotEmpty()) {
                Column(Modifier.padding(vertical = 8.dp)) {
                    ShelfHeader(
                        title = "Recently played",
                        subtitle = "Pick up where you left off",
                        modifier = Modifier.padding(horizontal = Gutter.Page),
                    )
                    Spacer(Modifier.height(14.dp))
                    RecentlyPlayedCarousel(
                        games = earlier,
                        onGameClick = onPlay,
                        onGameLongClick = onDetails,
                    )
                }
            }

            if (pick != null) {
                GameOfTheDay(
                    game = pick,
                    onPlay = { onPlay(pick) },
                    onDetails = { onDetails(pick) },
                    onAnother =
                        if (picks.size > 1) {
                            { pickIndex = (pickIndex + 1) % picks.size }
                        } else {
                            null
                        },
                )
            }

            GameShelfRow(
                title = "Recently added",
                subtitle = "${games.size} ${if (games.size == 1) "game" else "games"} on your shelf",
                games = recentlyAdded,
                onGameClick = onPlay,
                onGameLongClick = onDetails,
                onSeeAllClick = { onOpenShelf(ShelfIds.ALL) },
            )

            GameShelfRow(
                title = "Favourites",
                subtitle = "The ones you keep coming back to",
                games = favorites,
                onGameClick = onPlay,
                onGameLongClick = onDetails,
                onSeeAllClick = { onOpenShelf(ShelfIds.FAVOURITES) },
            )

            // Until something's been played every game is unplayed, and this would just repeat
            // Recently added
            if (played.isNotEmpty()) {
                GameShelfRow(
                    title = "Still in the wrapper",
                    subtitle = "Games you haven't started yet",
                    games = neverPlayed,
                    onGameClick = onPlay,
                    onGameLongClick = onDetails,
                    onSeeAllClick = { onOpenShelf(ShelfIds.UNPLAYED) },
                )
            }

            GameShelfRow(
                title = "Blow the dust off",
                subtitle = "Not played in over a week",
                games = dusty,
                onGameClick = onPlay,
                onGameLongClick = onDetails,
                onSeeAllClick = { onOpenShelf(ShelfIds.DUSTY) },
            )

            // A shelf per console, once there's more than one console to tell apart
            if (bySystem.size > 1) {
                bySystem.forEach { (system, systemGames) ->
                    GameShelfRow(
                        title = system.title,
                        subtitle = system.tagline(),
                        games = systemGames,
                        onGameClick = onPlay,
                        onGameLongClick = onDetails,
                        onSeeAllClick = { onOpenShelf(ShelfIds.system(system)) },
                        showSystem = false,
                    )
                }
            }
        }
    }
}
