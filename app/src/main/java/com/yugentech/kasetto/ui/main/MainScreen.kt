package com.yugentech.kasetto.ui.main

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yugentech.kasetto.GameSystem
import com.yugentech.kasetto.game.ControlsTheme
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.library.GameLibrary.ImportResult
import com.yugentech.kasetto.library.viewmodel.LibraryViewModel
import com.yugentech.kasetto.navigation.host.rememberNavTransitions
import com.yugentech.kasetto.ui.components.NoticeHost
import com.yugentech.kasetto.ui.components.rememberNoticeState
import com.yugentech.kasetto.ui.components.glassSource
import com.yugentech.kasetto.ui.components.rememberGlassSource
import com.yugentech.kasetto.ui.components.rememberSmoothBottomScrimBrush
import com.yugentech.kasetto.ui.library.LibraryScreen
import com.yugentech.kasetto.ui.library.ShelfIds
import com.yugentech.kasetto.ui.settings.SettingsScreen
import com.yugentech.theme.models.ThemeConfiguration

/**
 * Kasetto's home, built like Quill's MainScreen: Home and Settings under a floating dock with the
 * + beside it, a soft fade along the bottom so pages dissolve behind the dock, and a game's
 * details a long press away anywhere.
 */
@Composable
fun MainScreen(
    libraryViewModel: LibraryViewModel,
    themeConfiguration: ThemeConfiguration,
    hapticsEnabled: Boolean,
    onHapticsChange: (Boolean) -> Unit,
    controlsTheme: ControlsTheme,
    onControlsThemeChange: (ControlsTheme) -> Unit,
    onOpenShelf: (String) -> Unit,
    onThemeChange: (ThemeConfiguration) -> Unit,
    onAbout: () -> Unit,
    onMoreApps: () -> Unit,
) {
    val context = LocalContext.current

    val games by libraryViewModel.games.collectAsStateWithLifecycle()
    val allGames = games.orEmpty()
    val folders by libraryViewModel.folders.collectAsStateWithLifecycle()
    val isScanning by libraryViewModel.isScanning.collectAsStateWithLifecycle()
    val isImporting by libraryViewModel.isImporting.collectAsStateWithLifecycle()
    val stats by libraryViewModel.stats.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(KasettoTab.Library) }
    val detailsState = rememberGameDetailsState()
    var showAddSheet by remember { mutableStateOf(false) }
    var showConsoles by remember { mutableStateOf(false) }

    val play: (Game) -> Unit = { game -> libraryViewModel.play(context, game) }
    val notices = rememberNoticeState()

    LaunchedEffect(libraryViewModel) {
        libraryViewModel.importResults.collect { result ->
            when (result) {
                is ImportResult.Added -> {
                    currentTab = KasettoTab.Library
                    play(result.game)
                }
                is ImportResult.Unsupported -> {
                    // A disc game is several files, so it can only come in with its folder
                    val isDiscIndex =
                        result.fileName.substringAfterLast('.', "").lowercase() in setOf("cue", "m3u")
                    val message =
                        if (isDiscIndex) {
                            "PlayStation games are made of several files. Add the folder " +
                                "${result.fileName} is in instead."
                        } else {
                            "${result.fileName} isn't a game Kasetto can play. It plays " +
                                GameSystem.entries.joinToString { it.label } +
                                "."
                        }
                    notices.show(message, long = true)
                }
                is ImportResult.Failed ->
                    notices.show("Couldn't add the game: ${result.error.message}", long = true)
            }
        }
    }
    val filePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) libraryViewModel.import(uri)
        }
    val folderPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) libraryViewModel.addFolder(uri)
        }

    BackHandler(enabled = currentTab != KasettoTab.Library) { currentTab = KasettoTab.Library }

    // The page the dock's liquid glass looks through
    val glass = rememberGlassSource()

    val transitions = rememberNavTransitions()
    val stateHolder = rememberSaveableStateHolder()
    val consoles =
        remember(allGames) {
            GameSystem.entries.mapNotNull { system ->
                allGames.count { it.system == system }.takeIf { it > 0 }?.let { system to it }
            }
        }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            BottomBar(
                currentTab = currentTab,
                onTabSelected = { currentTab = it },
                isBusy = isImporting || isScanning,
                onAddClick = { showAddSheet = true },
                glass = glass,
            )
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().glassSource(glass, MaterialTheme.colorScheme.background)) {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    transitions.tabSwitch(forward = targetState.ordinal > initialState.ordinal)
                },
                label = "tabs",
            ) { tab ->
                stateHolder.SaveableStateProvider(tab.name) {
                    when (tab) {
                        KasettoTab.Library ->
                            LibraryScreen(
                                games = games,
                                stats = stats,
                                contentPadding = innerPadding,
                                onPlay = play,
                                onDetails = detailsState::open,
                                onOpenShelf = onOpenShelf,
                                onAddGames = { showAddSheet = true },
                                onConsoles = { showConsoles = true },
                            )
                        KasettoTab.Settings ->
                            SettingsScreen(
                                games = allGames,
                                folders = folders,
                                isScanning = isScanning,
                                contentPadding = innerPadding,
                                onManageFolders = { showAddSheet = true },
                                onRescan = libraryViewModel::rescan,
                                onThemeChange = onThemeChange,
                                onAbout = onAbout,
                                onMoreApps = onMoreApps,
                                themeConfiguration = themeConfiguration,
                                hapticsEnabled = hapticsEnabled,
                                onHapticsChange = onHapticsChange,
                                controlsTheme = controlsTheme,
                                onControlsThemeChange = onControlsThemeChange,
                            )
                    }
                }
            }

            Box(
                Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(innerPadding.calculateBottomPadding() + 24.dp)
                    .background(
                        rememberSmoothBottomScrimBrush(MaterialTheme.colorScheme.background)
                    )
            )

            // Above the dock
            NoticeHost(
                state = notices,
                modifier =
                    Modifier.align(Alignment.BottomCenter)
                        .padding(bottom = innerPadding.calculateBottomPadding() + 12.dp),
            )
        }
    }

    GameDetailsHost(
        state = detailsState,
        allGames = allGames,
        onPlay = play,
        onSetFavorite = libraryViewModel::setFavorite,
        onRemove = libraryViewModel::remove,
        timeByGame = stats.timeByGame,
    )

    if (showAddSheet) {
        AddGamesSheet(
            folders = folders,
            isScanning = isScanning,
            onDismiss = { showAddSheet = false },
            // Some consoles' files have no registered type, so accept any file
            onAddFile = { filePicker.launch(arrayOf("*/*")) },
            onAddFolder = { folderPicker.launch(null) },
            onRemoveFolder = libraryViewModel::removeFolder,
            onRescan = libraryViewModel::rescan,
        )
    }

    if (showConsoles) {
        ConsolesSheet(
            consoles = consoles,
            onConsoleClick = { system ->
                showConsoles = false
                onOpenShelf(ShelfIds.system(system))
            },
            onDismiss = { showConsoles = false },
        )
    }
}
