package com.yugentech.kasetto.navigation.navgraph

import android.net.Uri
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
import com.yugentech.kasetto.ui.library.ShelfScreen
import com.yugentech.kasetto.ui.library.resolveShelf
import com.yugentech.kasetto.ui.main.GameDetailsHost
import com.yugentech.kasetto.ui.main.MainScreen
import com.yugentech.kasetto.ui.main.rememberGameDetailsState
import org.koin.compose.viewmodel.koinViewModel

/** The tabs, and the shelves opened from them, as Quill's mainGraph. */
fun NavGraphBuilder.mainGraph(navController: NavHostController, themeViewModel: ThemeViewModel) {
    composable(AppScreen.Main.route) {
        val libraryViewModel: LibraryViewModel = koinViewModel()
        val settingsViewModel: SettingsViewModel = koinViewModel()
        val hapticsEnabled by settingsViewModel.hapticsEnabled.collectAsStateWithLifecycle()
        val controlsTheme by settingsViewModel.controlsTheme.collectAsStateWithLifecycle()
        val themeConfiguration by themeViewModel.themeConfiguration.collectAsStateWithLifecycle()

        MainScreen(
            libraryViewModel = libraryViewModel,
            themeConfiguration = themeConfiguration,
            hapticsEnabled = hapticsEnabled,
            onHapticsChange = settingsViewModel::setHapticsEnabled,
            controlsTheme = controlsTheme,
            onControlsThemeChange = settingsViewModel::setControlsTheme,
            onOpenShelf = { id -> navController.navigate(AppScreen.Shelf.createRoute(id)) },
            onThemeChange = themeViewModel::updateTheme,
            onAbout = { navController.navigate(AppScreen.About.route) },
            onMoreApps = { navController.navigate(AppScreen.MoreApps.route) },
        )
    }

    composable(route = AppScreen.Shelf.ROUTE, arguments = AppScreen.Shelf.arguments) { entry ->
        val shelfId = Uri.decode(entry.arguments?.getString(AppScreen.Shelf.ARG).orEmpty())
        val libraryViewModel: LibraryViewModel = koinViewModel()
        val games by libraryViewModel.games.collectAsStateWithLifecycle()
        val stats by libraryViewModel.stats.collectAsStateWithLifecycle()
        val context = LocalContext.current
        val detailsState = rememberGameDetailsState()
        val allGames = games.orEmpty()
        // Built from the library as it is now, so a game removed here disappears from the shelf
        val shelf = resolveShelf(shelfId, allGames)

        if (shelf == null) {
            navController.popBackStack()
            return@composable
        }
        ShelfScreen(
            shelf = shelf,
            onBack = { navController.popBackStack() },
            onPlay = { libraryViewModel.play(context, it) },
            onDetails = detailsState::open,
        )
        GameDetailsHost(
            state = detailsState,
            allGames = allGames,
            onPlay = { libraryViewModel.play(context, it) },
            onSetFavorite = libraryViewModel::setFavorite,
            onRemove = libraryViewModel::remove,
            timeByGame = stats.timeByGame,
        )
    }
}
