package com.yugentech.kasetto.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.kasetto.GameSystem
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.library.GameSource
import com.yugentech.kasetto.library.LibraryFolder
import com.yugentech.kasetto.library.playTimeText
import com.yugentech.kasetto.ui.components.BlockColor
import com.yugentech.kasetto.ui.components.COVER_ASPECT
import com.yugentech.kasetto.ui.components.ArtImage
import com.yugentech.kasetto.ui.components.GameArt
import com.yugentech.kasetto.ui.components.ControlSize
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.IconDisc
import com.yugentech.kasetto.ui.components.KasettoShapes
import com.yugentech.kasetto.ui.components.KasettoSheet
import com.yugentech.kasetto.ui.components.SheetHeader
import com.yugentech.kasetto.ui.components.pressClickable
import com.yugentech.kasetto.ui.components.GameCover
import com.yugentech.kasetto.ui.components.Hairline
import com.yugentech.kasetto.ui.components.KasettoType
import com.yugentech.kasetto.ui.components.PillButton
import com.yugentech.kasetto.ui.components.PillStyle
import com.yugentech.kasetto.ui.components.RoundButton
import com.yugentech.kasetto.ui.components.accent
import com.yugentech.kasetto.ui.components.softFill
import com.yugentech.kasetto.ui.library.lastPlayedText
import kotlinx.coroutines.launch

/**
 * A game's details, opened by a long press anywhere a game shows: its box art beside its name as
 * a poster, console and when it was last played, a flame Play pill with a round favourite, and a
 * quiet pill to take it off the shelf.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailsSheet(
    game: Game,
    playedMs: Long,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRemove: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun closeThen(action: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onDismiss()
            action()
        }
    }
    val colors = MaterialTheme.colorScheme

    KasettoSheet(onDismiss = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.padding(start = Gutter.Sheet, end = Gutter.Sheet, bottom = Gutter.Sheet),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                GameCover(
                    game = game,
                    modifier = Modifier.width(118.dp).aspectRatio(COVER_ASPECT),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(game.system.accent()))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = game.system.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = game.title.uppercase(),
                        style = KasettoType.poster.copy(fontSize = 28.sp, lineHeight = 28.sp),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = lastPlayedText(game.lastPlayedAt, withTime = true),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                    // Under a minute isn't worth saying
                    if (playedMs >= 60_000L) {
                        Text(
                            text = "${playTimeText(playedMs)} played in all",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(
                    text = "Play",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { closeThen(onPlay) },
                    modifier = Modifier.weight(1f),
                    size = ControlSize.Large,
                )
                RoundButton(
                    icon = if (game.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (game.isFavorite) "Remove from favourites" else "Add to favourites",
                    onClick = onToggleFavorite,
                    size = ControlSize.Large.height,
                    container = if (game.isFavorite) BlockColor.Blossom.fill else softFill(),
                    tint = if (game.isFavorite) BlockColor.Blossom.ink else colors.onSurface,
                )
            }

            Text(
                text = game.fileName,
                style = MaterialTheme.typography.labelMedium,
                color = colors.outline,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            PillButton(
                text = if (game.source is GameSource.Document) "Hide from library" else "Remove from library",
                icon = Icons.Rounded.DeleteOutline,
                onClick = { closeThen(onRemove) },
                style = PillStyle.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * What the dock's + opens: add a whole folder (the flame block, kept up to date) or one game
 * file, with the folders already added in an open list beneath.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddGamesSheet(
    folders: List<LibraryFolder>,
    isScanning: Boolean,
    onDismiss: () -> Unit,
    onAddFile: () -> Unit,
    onAddFolder: () -> Unit,
    onRemoveFolder: (LibraryFolder) -> Unit,
    onRescan: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    fun closeThen(action: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onDismiss()
            action()
        }
    }

    KasettoSheet(onDismiss = onDismiss, sheetState = sheetState) {
        SheetHeader(title = "Add games", subtitle = "Games dumped from cartridges and discs you own")
        Column(
            modifier = Modifier.padding(start = Gutter.SheetBlock, end = Gutter.SheetBlock, bottom = Gutter.Sheet),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AddOption(
                art = GameArt.Folder,
                title = "Add a folder",
                body = "Every game inside, kept up to date. PlayStation games come in this way",
                onClick = { closeThen(onAddFolder) },
                fill = BlockColor.Flame.fill,
                ink = BlockColor.Flame.ink,
            )
            AddOption(
                art = GameArt.VideoGame,
                title = "Add a single game",
                body = GameSystem.entries.flatMap { it.extensions }.take(8).joinToString(" ") { ".$it" } + " and more",
                onClick = { closeThen(onAddFile) },
                fill = softFill(),
                ink = MaterialTheme.colorScheme.onSurface,
            )

            if (folders.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 8.dp, top = 14.dp),
                ) {
                    Text("Your folders", style = KasettoType.sectionTitle, modifier = Modifier.weight(1f))
                    PillButton(
                        text = if (isScanning) "Scanning…" else "Rescan",
                        icon = Icons.Rounded.Refresh,
                        onClick = onRescan,
                        enabled = !isScanning,
                        style = PillStyle.Secondary,
                        size = ControlSize.Small,
                    )
                }
                Column(Modifier.padding(horizontal = 8.dp)) {
                    folders.forEachIndexed { index, folder ->
                        if (index > 0) Hairline()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        ) {
                            IconDisc(Icons.Rounded.Folder)
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            RoundButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "Remove ${folder.name}",
                                onClick = { onRemoveFolder(folder) },
                                size = ControlSize.Small.height,
                                container = Color.Transparent,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddOption(art: GameArt, title: String, body: String, onClick: () -> Unit, fill: Color, ink: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier.fillMaxWidth()
                .pressClickable(KasettoShapes.Card, onClick = onClick)
                .background(fill)
                .padding(18.dp),
    ) {
        Box(
            Modifier.size(56.dp).clip(CircleShape).background(ink.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            ArtImage(art, size = 40.dp)
        }
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = KasettoType.cardTitle, color = ink)
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = ink.copy(alpha = 0.8f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Every console with games on the shelf, two to a row: a soft tile with a dot in the console's
 * own colour, its name, and how many games it has.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsolesSheet(
    consoles: List<Pair<GameSystem, Int>>,
    onConsoleClick: (GameSystem) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()

    KasettoSheet(onDismiss = onDismiss, sheetState = sheetState) {
        SheetHeader(title = "Consoles", subtitle = "Browse your shelf one console at a time")
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(start = Gutter.SheetBlock, end = Gutter.SheetBlock, bottom = Gutter.Sheet),
        ) {
            items(consoles, key = { (system, _) -> system.name }) { (system, count) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier.fillMaxWidth()
                            .height(72.dp)
                            .pressClickable(KasettoShapes.Tile) {
                                scope.launch { sheetState.hide() }.invokeOnCompletion {
                                    onDismiss()
                                    onConsoleClick(system)
                                }
                            }
                            .background(softFill())
                            .padding(horizontal = 16.dp),
                ) {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(system.accent()))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = system.label,
                            style = KasettoType.cardTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (count == 1) "1 game" else "$count games",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
