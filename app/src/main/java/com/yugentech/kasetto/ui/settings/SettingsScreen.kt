package com.yugentech.kasetto.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.kasetto.BuildConfig
import com.yugentech.kasetto.game.ControlsTheme
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.library.LibraryFolder
import com.yugentech.kasetto.ui.components.BlockColor
import com.yugentech.kasetto.ui.components.BlockStat
import com.yugentech.kasetto.ui.components.ArtImage
import com.yugentech.kasetto.ui.components.GameArt
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.KasettoShapes
import com.yugentech.kasetto.ui.components.TabHeader
import com.yugentech.kasetto.ui.components.COVER_ASPECT
import com.yugentech.kasetto.ui.components.ColorBlock
import com.yugentech.kasetto.ui.components.GameCover
import com.yugentech.kasetto.ui.components.KasettoType
import com.yugentech.kasetto.ui.components.SectionHeader
import com.yugentech.kasetto.ui.components.SettingsListItem
import com.yugentech.kasetto.ui.components.SettingsSwitchItem
import com.yugentech.kasetto.ui.components.ThemePicker
import com.yugentech.theme.models.ThemeConfiguration

/**
 * The Settings tab in the poster language: a big title, your shelf as a forest-green block with
 * its count set huge in lime, then open lists for the look (four theme tiles and haptics), the
 * library and Kasetto itself.
 */
@Composable
fun SettingsScreen(
    games: List<Game>,
    folders: List<LibraryFolder>,
    isScanning: Boolean,
    contentPadding: PaddingValues,
    onManageFolders: () -> Unit,
    onRescan: () -> Unit,
    onThemeChange: (ThemeConfiguration) -> Unit,
    onAbout: () -> Unit,
    onMoreApps: () -> Unit,
    themeConfiguration: ThemeConfiguration,
    hapticsEnabled: Boolean,
    onHapticsChange: (Boolean) -> Unit,
    controlsTheme: ControlsTheme,
    onControlsThemeChange: (ControlsTheme) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showMoreFromUs by rememberSaveable { mutableStateOf(false) }
    val row = Modifier.padding(horizontal = Gutter.Page)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 24.dp),
    ) {
        item { TabHeader("Settings") }
        item { CollectionBlock(games, Modifier.padding(horizontal = Gutter.Block)) }

        item { SectionHeader("Look", row) }
        item {
            ThemePicker(
                configuration = themeConfiguration,
                onChange = onThemeChange,
                modifier = row.padding(top = 8.dp, bottom = 12.dp),
            )
        }
        item {
            SettingsSwitchItem(
                title = "Haptics",
                subtitle = "A little buzz when you tap, press and pick",
                checked = hapticsEnabled,
                index = 1,
                onCheckedChange = onHapticsChange,
                modifier = row,
            )
        }

        item { SectionHeader("On-screen controls", row) }
        item {
            Text(
                controlsTheme.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = row.padding(bottom = 12.dp),
            )
        }
        item { ControlsThemePicker(controlsTheme, onControlsThemeChange, Modifier.padding(bottom = 8.dp)) }

        item { SectionHeader("Library", row) }
        item {
            SettingsListItem(
                title = "Game folders",
                subtitle =
                    when (folders.size) {
                        0 -> "Point Kasetto at a folder and it keeps up with it"
                        1 -> "Watching ${folders.first().name}"
                        else -> "Watching ${folders.size} folders"
                    },
                index = 0,
                onClick = onManageFolders,
                modifier = row,
            )
        }
        item {
            SettingsListItem(
                title = "Rescan library",
                subtitle =
                    when {
                        isScanning -> "Looking for games…"
                        folders.isEmpty() -> "Add a folder first"
                        else -> "Pick up games added to your folders"
                    },
                index = 1,
                enabled = folders.isNotEmpty() && !isScanning,
                onClick = onRescan,
                modifier = row,
            )
        }

        item { BackupSection(row) }

        item { SectionHeader("Kasetto", row) }
        item {
            SettingsListItem(
                title = "About Kasetto",
                subtitle = "Version ${BuildConfig.VERSION_NAME}",
                index = 0,
                onClick = onAbout,
                modifier = row,
            )
        }
        item {
            SettingsListItem(
                title = "More from us",
                subtitle = "Quill, Sessions and more, by the same hands",
                index = 1,
                onClick = { showMoreFromUs = true },
                modifier = row,
            )
        }
    }

    if (showMoreFromUs) {
        MoreFromUsSheet(onDismiss = { showMoreFromUs = false }, onSeeAll = onMoreApps)
    }
}

/**
 * Your shelf as a block: the count huge in lime over deep green, how many consoles under it, a
 * fan of the box art you played last, and played / unplayed / favourites along the bottom.
 */
@Composable
private fun CollectionBlock(games: List<Game>, modifier: Modifier = Modifier) {
    val block = BlockColor.Forest
    val consoles = remember(games) { games.map { it.system }.distinct().size }
    val played = remember(games) { games.count { it.lastPlayedAt != null } }
    val favourites = remember(games) { games.count { it.isFavorite } }
    val fan = remember(games) { games.sortedByDescending { it.lastPlayedAt ?: it.addedAt }.take(3).reversed() }

    ColorBlock(block, modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("YOUR SHELF", style = KasettoType.eyebrow, color = block.ink.copy(alpha = 0.8f))
                Text(games.size.toString(), style = KasettoType.poster.copy(fontSize = 64.sp, lineHeight = 64.sp), color = block.accent)
                Text(
                    when (consoles) {
                        0 -> "Add your first with the +"
                        1 -> if (games.size == 1) "game, on one console" else "games, on one console"
                        else -> "games across $consoles consoles"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = block.ink,
                )
            }
            if (fan.isNotEmpty()) CoverFan(fan) else ArtImage(GameArt.VideoGame, size = 96.dp, float = true)
        }
        if (games.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                BlockStat(played.toString(), "Played", block.ink)
                BlockStat((games.size - played).toString(), "Unplayed", block.ink)
                BlockStat(favourites.toString(), "Favourites", block.ink)
            }
        }
    }
}

/** Up to three covers fanned out like cartridges in a hand, the latest on top. */
@Composable
private fun CoverFan(games: List<Game>) {
    val angles = listOf(-12f, 0f, 12f).takeLast(games.size)
    Box(Modifier.width(120.dp).height(100.dp), contentAlignment = Alignment.Center) {
        games.forEachIndexed { i, game ->
            val angle = angles[i]
            GameCover(
                game = game,
                shape = KasettoShapes.CoverSmall,
                modifier =
                    Modifier.width(60.dp)
                        .aspectRatio(COVER_ASPECT)
                        .offset(x = (angle * 2.2f).dp, y = (kotlin.math.abs(angle) * 0.4f).dp)
                        .graphicsLayer {
                            rotationZ = angle
                            shadowElevation = 6.dp.toPx()
                            shape = KasettoShapes.CoverSmall
                            clip = true
                        },
            )
        }
    }
}
