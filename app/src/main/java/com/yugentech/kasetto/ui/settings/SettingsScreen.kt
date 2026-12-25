package com.yugentech.kasetto.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yugentech.kasetto.BuildConfig
import com.yugentech.kasetto.game.ControlsTheme
import com.yugentech.kasetto.game.PlayOptions
import com.yugentech.kasetto.game.ScreenMode
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.library.LibraryFolder
import com.yugentech.kasetto.settings.BiosViewModel
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.Hairline
import com.yugentech.kasetto.ui.components.SectionGap
import com.yugentech.kasetto.ui.components.SectionHeader
import com.yugentech.kasetto.ui.components.Segments
import com.yugentech.kasetto.ui.components.SettingsListItem
import com.yugentech.kasetto.ui.components.SettingsSwitchItem
import com.yugentech.theme.LocalPalette
import com.yugentech.theme.models.ThemeConfiguration
import com.yugentech.theme.models.ThemeMode
import org.koin.compose.viewmodel.koinViewModel

/** Light or dark: the four ways the theme's two settings are used. */
private enum class Shade(val label: String, val mode: ThemeMode, val black: Boolean) {
    PHONE("Phone", ThemeMode.SYSTEM, false),
    LIGHT("Light", ThemeMode.LIGHT, false),
    DARK("Dark", ThemeMode.DARK, false),
    BLACK("Black", ThemeMode.DARK, true);

    companion object {
        fun of(configuration: ThemeConfiguration): Shade =
            when (configuration.themeMode) {
                ThemeMode.SYSTEM -> PHONE
                ThemeMode.LIGHT -> LIGHT
                ThemeMode.DARK -> if (configuration.isAmoledMode) BLACK else DARK
            }
    }
}

/**
 * Settings: the controls as they'll be in a game with the two scales that shape them, the
 * colours, how games play, the library, backups and Kasetto itself.
 */
@Composable
fun SettingsScreen(
    folders: List<LibraryFolder>,
    isScanning: Boolean,
    contentPadding: PaddingValues,
    onManageFolders: () -> Unit,
    onRescan: () -> Unit,
    onThemeChange: (ThemeConfiguration) -> Unit,
    onAbout: () -> Unit,
    onMoreApps: () -> Unit,
    onWeek: () -> Unit,
    themeConfiguration: ThemeConfiguration,
    hapticsEnabled: Boolean,
    onHapticsChange: (Boolean) -> Unit,
    controlsTheme: ControlsTheme,
    onControlsThemeChange: (ControlsTheme) -> Unit,
    playOptions: PlayOptions,
    onPlayOptionsChange: ((PlayOptions) -> PlayOptions) -> Unit,
    hiddenGames: List<Game>,
    onUnhide: (Game) -> Unit,
    modifier: Modifier = Modifier,
    biosViewModel: BiosViewModel = koinViewModel(),
) {
    var showMoreFromUs by rememberSaveable { mutableStateOf(false) }
    var showBios by rememberSaveable { mutableStateOf(false) }
    var showHidden by rememberSaveable { mutableStateOf(false) }
    val bios by biosViewModel.installed.collectAsStateWithLifecycle()
    val row = Modifier.padding(horizontal = Gutter.Page)
    LaunchedEffect(Unit) { biosViewModel.refresh() }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding() + 32.dp),
    ) {
        item { ControlsPreview(controlsTheme, playOptions) }
        item { ControlsScales(playOptions, onPlayOptionsChange, row.padding(top = 20.dp)) }
        item {
            Column(Modifier.padding(top = SectionGap)) {
                Text("Button style", style = MaterialTheme.typography.titleMedium, color = LocalPalette.current.ink, modifier = row.padding(bottom = 12.dp))
                ControlsStylePicker(controlsTheme, onControlsThemeChange)
            }
        }
        item {
            TintPicker(
                selected = themeConfiguration.tint,
                onSelect = { onThemeChange(themeConfiguration.copy(tint = it)) },
                modifier = row.padding(top = SectionGap),
            )
        }
        item {
            Choice("Light or dark", Shade.entries, Shade.of(themeConfiguration), Shade::label, row) {
                onThemeChange(themeConfiguration.copy(themeMode = it.mode, isAmoledMode = it.black))
            }
        }
        item {
            Choice("Hold the phone", ScreenMode.entries, playOptions.screen, ScreenMode::label, row) { screen ->
                onPlayOptionsChange { it.copy(screen = screen) }
            }
        }
        item {
            Column(row.padding(top = SectionGap)) {
                Hairline()
                SettingsSwitchItem(
                    title = "Rumble",
                    subtitle = "On your controller, or the phone when you play by touch",
                    checked = playOptions.rumble,
                    index = 0,
                    onCheckedChange = { on -> onPlayOptionsChange { it.copy(rumble = on) } },
                )
                SettingsSwitchItem(
                    title = "Analog stick",
                    subtitle = "In place of the D-pad on PlayStation",
                    checked = playOptions.touchStick,
                    index = 1,
                    onCheckedChange = { on -> onPlayOptionsChange { it.copy(touchStick = on) } },
                )
                SettingsSwitchItem(
                    title = "Clicks",
                    subtitle = "Feel the scale and keys move in the app",
                    checked = hapticsEnabled,
                    index = 2,
                    onCheckedChange = onHapticsChange,
                )
            }
        }

        item { SectionHeader("Library", row) }
        item {
            Column(row) {
                SettingsListItem(title = "Game folders", value = if (folders.isEmpty()) "None" else "${folders.size}", index = 0, onClick = onManageFolders)
                if (folders.isNotEmpty()) {
                    SettingsListItem(
                        title = "Look for new games",
                        value = if (isScanning) "Looking…" else null,
                        index = 1,
                        enabled = !isScanning,
                        onClick = onRescan,
                    )
                }
                SettingsListItem(title = "BIOS files", value = if (bios.isEmpty()) "None" else "${bios.size} ready", index = 2, onClick = { showBios = true })
                if (hiddenGames.isNotEmpty()) {
                    SettingsListItem(title = "Hidden games", value = "${hiddenGames.size}", index = 3, onClick = { showHidden = true })
                }
                SettingsListItem(title = "Your week", index = 4, onClick = onWeek)
            }
        }

        item { BackupSection(row) }

        item { SectionHeader("Kasetto", row) }
        item {
            Column(row) {
                SettingsListItem(title = "About", value = BuildConfig.VERSION_NAME, index = 0, onClick = onAbout)
                SettingsListItem(title = "More from us", index = 1, onClick = { showMoreFromUs = true })
            }
        }
    }

    if (showBios) BiosSheet(onDismiss = { showBios = false }, viewModel = biosViewModel)
    if (showHidden) HiddenGamesSheet(hiddenGames, onUnhide, onDismiss = { showHidden = false })
    if (showMoreFromUs) {
        MoreFromUsSheet(onDismiss = { showMoreFromUs = false }, onSeeAll = onMoreApps)
    }
}

@Composable
private fun <T> Choice(title: String, choices: List<T>, selected: T, label: (T) -> String, modifier: Modifier, onSelect: (T) -> Unit) {
    Column(modifier.padding(top = SectionGap)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = LocalPalette.current.ink)
        Spacer(Modifier.height(12.dp))
        Segments(choices, selected, label, onSelect)
    }
}
