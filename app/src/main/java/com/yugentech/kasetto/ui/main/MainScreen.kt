package com.yugentech.kasetto.ui.main

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yugentech.kasetto.GameSystem
import com.yugentech.kasetto.game.ControlsTheme
import com.yugentech.kasetto.game.PlayOptions
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.library.GameLibrary.ImportResult
import com.yugentech.kasetto.library.viewmodel.LibraryViewModel
import com.yugentech.kasetto.navigation.host.rememberNavTransitions
import com.yugentech.kasetto.ui.LocalTuning
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.IconKey
import com.yugentech.kasetto.ui.components.NoticeHost
import com.yugentech.kasetto.ui.components.rememberNoticeState
import com.yugentech.kasetto.ui.library.LibraryScreen
import com.yugentech.kasetto.ui.library.PlayScreen
import com.yugentech.kasetto.ui.library.SearchPage
import com.yugentech.kasetto.ui.library.TunerHeight
import com.yugentech.kasetto.ui.library.WeekSheet
import com.yugentech.kasetto.ui.library.WelcomeScreen
import com.yugentech.kasetto.ui.library.rememberTunerState
import com.yugentech.kasetto.ui.settings.SettingsScreen
import com.yugentech.theme.LocalPalette
import com.yugentech.theme.models.ThemeConfiguration

/** The app's three places, in the order they're named along the top. */
enum class KasettoTab {
    Play,
    Library,
    Settings,
}

/**
 * Kasetto's home: Play, Library and Settings, named along the top with search and + beside them.
 * With no games yet, the first launch page stands in for Play and Library.
 */
@Composable
fun MainScreen(
    libraryViewModel: LibraryViewModel,
    themeConfiguration: ThemeConfiguration,
    hapticsEnabled: Boolean,
    onHapticsChange: (Boolean) -> Unit,
    controlsTheme: ControlsTheme,
    onControlsThemeChange: (ControlsTheme) -> Unit,
    playOptions: PlayOptions,
    onPlayOptionsChange: ((PlayOptions) -> PlayOptions) -> Unit,
    onOpenGame: (Game) -> Unit,
    onThemeChange: (ThemeConfiguration) -> Unit,
    onAbout: () -> Unit,
    onMoreApps: () -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalPalette.current
    val tuning = LocalTuning.current

    val games by libraryViewModel.games.collectAsStateWithLifecycle()
    val allGames = games.orEmpty()
    val folders by libraryViewModel.folders.collectAsStateWithLifecycle()
    val isScanning by libraryViewModel.isScanning.collectAsStateWithLifecycle()
    val isImporting by libraryViewModel.isImporting.collectAsStateWithLifecycle()
    val hiddenGames by libraryViewModel.hiddenGames.collectAsStateWithLifecycle()
    val stats by libraryViewModel.stats.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(KasettoTab.Play) }
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showWeek by remember { mutableStateOf(false) }
    val notices = rememberNoticeState()

    // The games on the tuner, the last played first and the rest by when they came in
    val onTuner =
        remember(allGames) { allGames.sortedWith(compareByDescending<Game> { it.lastPlayedAt ?: 0L }.thenByDescending { it.addedAt }.thenBy { it.title }) }
    val tuner = rememberTunerState(onTuner, tuning.gameId)
    LaunchedEffect(tuner.current?.id) { tuner.current?.let { tuning.tint = it.tint } }

    val play: (Game) -> Unit = { game ->
        tuner.tuneTo(game)
        libraryViewModel.play(context, game)
    }

    LaunchedEffect(libraryViewModel) {
        libraryViewModel.importResults.collect { result ->
            when (result) {
                is ImportResult.Added -> {
                    currentTab = KasettoTab.Play
                    tuning.gameId.value = result.game.id
                    libraryViewModel.play(context, result.game)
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
    LaunchedEffect(libraryViewModel) { libraryViewModel.importIncoming() }
    val filePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) libraryViewModel.import(uri)
        }
    val folderPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) libraryViewModel.addFolder(uri)
        }
    // Some consoles' files have no registered type, so accept any file
    val addFile = { filePicker.launch(arrayOf("*/*")) }

    BackHandler(enabled = currentTab != KasettoTab.Play) { currentTab = KasettoTab.Play }

    val isBusy = isImporting || isScanning
    val isEmpty = games != null && allGames.isEmpty()
    val isWelcome = isEmpty && currentTab != KasettoTab.Settings
    val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // Beside a cutout or a side navigation bar the page's colour carries on, its contents don't
    val sides = WindowInsets.displayCutout.union(WindowInsets.navigationBars).only(WindowInsetsSides.Horizontal)
    Box(Modifier.fillMaxSize().background(palette.base)) {
        if (isWelcome) {
            WelcomeScreen(
                isBusy = isBusy,
                emptyFolders = folders.map { it.name },
                onChooseFolder = { folderPicker.launch(null) },
                onAddGame = addFile,
                onSettings = { currentTab = KasettoTab.Settings },
            )
        } else {
            Column(Modifier.fillMaxSize().windowInsetsPadding(sides)) {
                TopRow(
                    current = currentTab,
                    onPick = { currentTab = it },
                    isBusy = isBusy,
                    onSearch = if (isEmpty) null else ({ isSearching = true }),
                    onAdd = { showAddSheet = true },
                )
                val transitions = rememberNavTransitions()
                val stateHolder = rememberSaveableStateHolder()
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = { transitions.tabSwitch(forward = targetState.ordinal > initialState.ordinal) },
                    label = "tabs",
                    modifier = Modifier.weight(1f),
                ) { tab ->
                    stateHolder.SaveableStateProvider(tab.name) {
                        when (tab) {
                            KasettoTab.Play ->
                                PlayScreen(
                                    tuner = tuner,
                                    stats = stats,
                                    saveCount = { libraryViewModel.savePoints(it).size },
                                    contentPadding = PaddingValues(top = 14.dp, bottom = navigationBar),
                                    onPlay = play,
                                    onOpen = onOpenGame,
                                    onWeek = { showWeek = true },
                                )
                            KasettoTab.Library ->
                                if (allGames.isNotEmpty()) {
                                    LibraryScreen(
                                        games = allGames,
                                        timeByGame = stats.timeByGame,
                                        current = tuner.current,
                                        contentPadding = PaddingValues(bottom = navigationBar),
                                        onPlay = play,
                                        onOpen = onOpenGame,
                                    )
                                }
                            KasettoTab.Settings ->
                                SettingsScreen(
                                    folders = folders,
                                    isScanning = isScanning,
                                    contentPadding = PaddingValues(top = 14.dp, bottom = navigationBar),
                                    onManageFolders = { showAddSheet = true },
                                    onRescan = libraryViewModel::rescan,
                                    onThemeChange = onThemeChange,
                                    onAbout = onAbout,
                                    onMoreApps = onMoreApps,
                                    onWeek = { showWeek = true },
                                    themeConfiguration = themeConfiguration,
                                    hapticsEnabled = hapticsEnabled,
                                    onHapticsChange = onHapticsChange,
                                    controlsTheme = controlsTheme,
                                    onControlsThemeChange = onControlsThemeChange,
                                    playOptions = playOptions,
                                    onPlayOptionsChange = onPlayOptionsChange,
                                    hiddenGames = hiddenGames,
                                    onUnhide = libraryViewModel::unhide,
                                )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(isSearching && !isEmpty, enter = fadeIn(tween(160)), exit = fadeOut(tween(120))) {
            Box(Modifier.fillMaxSize().background(palette.base).windowInsetsPadding(sides)) {
                SearchPage(
                    games = allGames,
                    timeByGame = stats.timeByGame,
                    bottomPadding = navigationBar,
                    onClose = { isSearching = false },
                    onPlay = play,
                    onOpen = onOpenGame,
                )
            }
        }

        // Clear of the tuner, or of the welcome page's key
        val above =
            when {
                isWelcome -> 130.dp
                currentTab == KasettoTab.Play && !isSearching -> TunerHeight
                else -> 0.dp
            }
        NoticeHost(
            state = notices,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = navigationBar + above + 12.dp),
        )
    }

    if (showWeek) WeekSheet(stats, onDismiss = { showWeek = false })
    if (showAddSheet) {
        AddGamesSheet(
            folders = folders,
            isScanning = isScanning,
            onDismiss = { showAddSheet = false },
            onAddFile = addFile,
            onAddFolder = { folderPicker.launch(null) },
            onRemoveFolder = libraryViewModel::removeFolder,
            onRescan = libraryViewModel::rescan,
        )
    }
}

/** Where you are, as three words, and search and + at the end; + turns while games come in. */
@Composable
private fun TopRow(
    current: KasettoTab,
    onPick: (KasettoTab) -> Unit,
    isBusy: Boolean,
    onSearch: (() -> Unit)?,
    onAdd: () -> Unit,
) {
    val palette = LocalPalette.current
    val haptic = LocalHapticFeedback.current
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = Gutter.Page - 11.dp, end = 10.dp, top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KasettoTab.entries.forEach { tab ->
            val isCurrent = tab == current
            val color by animateColorAsState(if (isCurrent) palette.ink else palette.pale.copy(alpha = 0.7f), label = "tab")
            Box(
                Modifier.height(48.dp)
                    .selectable(selected = isCurrent, interactionSource = null, indication = null, role = Role.Tab) {
                        if (!isCurrent) {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onPick(tab)
                        }
                    }
                    .padding(horizontal = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(tab.name, fontSize = 18.sp, fontWeight = FontWeight.Medium, color = color, maxLines = 1)
            }
        }
        Spacer(Modifier.weight(1f))
        if (onSearch != null) IconKey(Icons.Rounded.Search, "Find a game", onSearch)
        if (isBusy) {
            Box(Modifier.size(48.dp).semantics { contentDescription = "Looking for games" }, contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(22.dp), color = palette.accent, trackColor = palette.pale.copy(alpha = 0.2f), strokeWidth = 2.5.dp)
            }
        } else {
            IconKey(Icons.Rounded.Add, "Add games", onAdd)
        }
    }
}
