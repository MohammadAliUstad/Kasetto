package com.yugentech.kasetto.navigation.navgraph

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.yugentech.kasetto.library.viewmodel.LibraryViewModel
import com.yugentech.kasetto.navigation.screen.AppScreen
import com.yugentech.kasetto.settings.SettingsViewModel
import com.yugentech.kasetto.theme.viewmodel.ThemeViewModel
import com.yugentech.kasetto.ui.LocalTuning
import com.yugentech.kasetto.ui.main.GamePage
import com.yugentech.kasetto.ui.main.MainScreen
import org.koin.compose.viewmodel.koinViewModel

/** The three tabs, and the page of a game opened from them. */
fun NavGraphBuilder.mainGraph(navController: NavHostController, themeViewModel: ThemeViewModel) {
    composable(AppScreen.Main.route) {
        val libraryViewModel: LibraryViewModel = koinViewModel()
        val settingsViewModel: SettingsViewModel = koinViewModel()
        val hapticsEnabled by settingsViewModel.hapticsEnabled.collectAsStateWithLifecycle()
        val controlsTheme by settingsViewModel.controlsTheme.collectAsStateWithLifecycle()
        val playOptions by settingsViewModel.playOptions.collectAsStateWithLifecycle()
        val themeConfiguration by themeViewModel.themeConfiguration.collectAsStateWithLifecycle()

        MainScreen(
            libraryViewModel = libraryViewModel,
            themeConfiguration = themeConfiguration,
            hapticsEnabled = hapticsEnabled,
            onHapticsChange = settingsViewModel::setHapticsEnabled,
            controlsTheme = controlsTheme,
            onControlsThemeChange = settingsViewModel::setControlsTheme,
            playOptions = playOptions,
            onPlayOptionsChange = settingsViewModel::updatePlayOptions,
            onOpenGame = { game ->
                navController.navigate(AppScreen.Game.createRoute(game.id)) { launchSingleTop = true }
            },
            onThemeChange = themeViewModel::updateTheme,
            onAbout = { navController.navigate(AppScreen.About.route) },
            onMoreApps = { navController.navigate(AppScreen.MoreApps.route) },
        )
    }

    composable(route = AppScreen.Game.ROUTE, arguments = AppScreen.Game.arguments) { entry ->
        val gameId = entry.arguments?.getString(AppScreen.Game.ARG).orEmpty()
        val libraryViewModel: LibraryViewModel = koinViewModel()
        val games by libraryViewModel.games.collectAsStateWithLifecycle()
        val stats by libraryViewModel.stats.collectAsStateWithLifecycle()
        val context = LocalContext.current
        val tuning = LocalTuning.current
        val game = games?.firstOrNull { it.id == gameId }

        // Hidden or removed while it's open: there's nothing here any more
        val isGone = games != null && game == null
        LaunchedEffect(isGone) { if (isGone) navController.popBackStack(AppScreen.Main.route, inclusive = false) }
        LaunchedEffect(game?.id) {
            if (game != null) {
                tuning.gameId.value = game.id
                tuning.tint = game.tint
            }
        }
        if (game != null) {
            GamePage(
                game = game,
                playedMs = stats.timeByGame[game.id] ?: 0L,
                viewModel = libraryViewModel,
                onPlay = { slot -> libraryViewModel.play(context, game, slot) },
                onBack = { navController.popBackStack(AppScreen.Main.route, inclusive = false) },
            )
        }
    }
}
