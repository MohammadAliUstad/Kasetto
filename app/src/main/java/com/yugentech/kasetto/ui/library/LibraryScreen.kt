package com.yugentech.kasetto.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.library.playTimeText
import com.yugentech.kasetto.ui.components.BuiltInScreen
import com.yugentech.kasetto.ui.components.GamePicture
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.Hairline
import com.yugentech.kasetto.ui.components.IconKey
import com.yugentech.kasetto.ui.components.KasettoSheet
import com.yugentech.kasetto.ui.components.KasettoType
import com.yugentech.kasetto.ui.components.PlayKey
import com.yugentech.kasetto.ui.components.SheetHeader
import com.yugentech.kasetto.ui.components.WordChoice
import com.yugentech.kasetto.ui.components.nameStyle
import com.yugentech.theme.LocalPalette
import kotlinx.coroutines.launch

/**
 * Every game by name. The parts of the library run along the top; under them one game is up, with
 * its key, and the rest are listed large, the line under each showing how much of your time it's
 * had. Tap a name for the game's page, hold it to play straight away.
 */
@Composable
fun LibraryScreen(
    games: List<Game>,
    timeByGame: Map<String, Long>,
    /** The game the tuner is on, which is the one that's up until another is dealt. */
    current: Game?,
    contentPadding: PaddingValues,
    onPlay: (Game) -> Unit,
    onOpen: (Game) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    var partName by rememberSaveable { mutableStateOf("All") }
    var consoleName by rememberSaveable { mutableStateOf<String?>(null) }
    var sort by rememberSaveable { mutableStateOf(LibrarySort.TIME) }
    var dealtId by rememberSaveable { mutableStateOf<String?>(null) }
    var showSort by remember { mutableStateOf(false) }

    val parts = remember(games) { libraryParts(games) }
    // A part can empty while it's open (its last favourite taken off)
    val part = parts.firstOrNull { it.label == partName } ?: parts.first()
    val isMaker = part.label in setOf("Nintendo", "Sega", "Sony")
    val consoles = remember(part) { if (isMaker) consolesIn(part.games) else emptyList() }
    val console = consoles.firstOrNull { it.name == consoleName }
    val sorted =
        remember(part, console, sort, timeByGame) {
            sort.apply(part.games.filter { console == null || it.system == console }, timeByGame)
        }
    val up = sorted.firstOrNull { it.id == dealtId } ?: sorted.firstOrNull { it.id == current?.id } ?: sorted.firstOrNull()
    val rest = sorted.filter { it.id != up?.id }
    val most = sorted.maxOfOrNull { timeByGame[it.id] ?: 0L }?.coerceAtLeast(1L) ?: 1L

    Column(modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        Row(Modifier.fillMaxWidth().padding(end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            LazyRow(
                Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = Gutter.Page),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                items(parts, key = { it.label }) { option ->
                    WordChoice(
                        label = option.label,
                        count = option.games.size,
                        selected = option.label == part.label,
                        onClick = {
                            partName = option.label
                            consoleName = null
                        },
                    )
                }
            }
            if (games.size > 1) IconKey(Icons.Rounded.SwapVert, "Sort: ${sort.label}", onClick = { showSort = true })
        }
        if (consoles.isNotEmpty()) {
            LazyRow(contentPadding = PaddingValues(horizontal = Gutter.Page), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                items(consoles, key = { it.name }) { option ->
                    WordChoice(
                        label = option.label,
                        count = part.games.count { it.system == option },
                        selected = option == console,
                        // Tapping the picked one goes back to all of the maker's
                        onClick = { consoleName = option.name.takeIf { it != console?.name } },
                    )
                }
            }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 24.dp),
        ) {
            if (up != null) {
                item(key = "up") {
                    GameUp(
                        game = up,
                        time = timeByGame[up.id] ?: 0L,
                        onPlay = { onPlay(up) },
                        onOpen = { onOpen(up) },
                        onDeal = if (rest.isEmpty()) null else ({ dealtId = rest.random().id }),
                    )
                }
            }
            items(rest, key = { it.id }) { game ->
                GameRow(
                    game = game,
                    time = timeByGame[game.id] ?: 0L,
                    share = (timeByGame[game.id] ?: 0L).toFloat() / most,
                    onClick = { onOpen(game) },
                    onLongClick = { onPlay(game) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }

    if (showSort) SortSheet(sort, onPick = { sort = it }, onDismiss = { showSort = false })
}

/** The game that's up: its screen, its name and its key on a raised band, and a way to be dealt another. */
@Composable
private fun GameUp(game: Game, time: Long, onPlay: () -> Unit, onOpen: () -> Unit, onDeal: (() -> Unit)?) {
    val palette = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp).background(palette.raised).height(226.dp).padding(horizontal = Gutter.Page, vertical = 22.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        BuiltInScreen(
            Modifier.weight(1.2f, fill = false)
                .width(224.dp)
                .fillMaxHeight()
                .clickable(interactionSource = null, indication = null, onClickLabel = "Open ${game.title}", onClick = onOpen),
            corner = 16.dp,
            surround = 8.dp,
        ) {
            GamePicture(game)
        }
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
            val room = maxWidth
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(
                        game.title,
                        style = nameStyle(game.title, room, max = 38f, min = 18f),
                        color = palette.ink,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(game.system.label, style = MaterialTheme.typography.bodyMedium, color = palette.pale, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (time > 0) playTimeText(time) else lastPlayedText(game.lastPlayedAt), style = MaterialTheme.typography.bodyMedium, color = palette.pale)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PlayKey(onClick = onPlay, contentDescription = "Play ${game.title}", size = 68.dp)
                    if (onDeal != null) IconKey(Icons.Rounded.Shuffle, "Pick a game for me", onDeal, tint = palette.pale)
                }
            }
        }
    }
}

/** A game in the list: its name large, how long you've played it, and the same drawn as a line. */
@Composable
fun GameRow(
    game: Game,
    time: Long,
    /** Its time against the most played, 0 to 1. */
    share: Float,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val haptic = LocalHapticFeedback.current
    Row(
        modifier
            .fillMaxWidth()
            .combinedClickable(
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                    onClick()
                },
                onLongClickLabel = "Play",
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            )
            .padding(horizontal = Gutter.Page)
            .height(67.dp)
            .drawBehind {
                val line = 1.dp.toPx()
                drawRect(palette.pale.copy(alpha = 0.2f), Offset(0f, size.height - line), Size(size.width, line))
                if (share > 0f) {
                    drawRect(palette.pale, Offset(0f, size.height - line * 2), Size(size.width * share.coerceIn(0.01f, 1f), line * 2))
                }
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            game.title,
            style = KasettoType.rowTitle,
            color = palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (game.isFavorite) {
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Rounded.Favorite, contentDescription = "Favourite", tint = palette.pale, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(14.dp))
        Spacer(Modifier.weight(0.001f))
        Text(
            if (time > 0) playTimeText(time) else game.system.label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.pale,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SortSheet(current: LibrarySort, onPick: (LibrarySort) -> Unit, onDismiss: () -> Unit) {
    val palette = LocalPalette.current
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    KasettoSheet(onDismiss = onDismiss, sheetState = sheetState) {
        SheetHeader("Sort by", null)
        Column(Modifier.padding(start = Gutter.Sheet, end = Gutter.Sheet, bottom = Gutter.Sheet)) {
            LibrarySort.entries.forEachIndexed { index, option ->
                if (index > 0) Hairline()
                Row(
                    Modifier.fillMaxWidth().height(58.dp).clickable {
                        onPick(option)
                        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        option.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (option == current) palette.accent else palette.ink,
                        modifier = Modifier.weight(1f),
                    )
                    if (option == current) Icon(Icons.Rounded.Check, contentDescription = "Picked", tint = palette.accent)
                }
            }
        }
    }
}
