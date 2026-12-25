package com.yugentech.kasetto.ui.main

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.library.GameSource
import com.yugentech.kasetto.library.SavePoint
import com.yugentech.kasetto.library.playTimeText
import com.yugentech.kasetto.library.viewmodel.LibraryViewModel
import com.yugentech.kasetto.ui.components.BuiltInScreen
import com.yugentech.kasetto.ui.components.DialogAction
import com.yugentech.kasetto.ui.components.Facts
import com.yugentech.kasetto.ui.components.GamePicture
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.IconKey
import com.yugentech.kasetto.ui.components.KasettoDialog
import com.yugentech.kasetto.ui.components.PlayKey
import com.yugentech.kasetto.ui.components.SettingsListItem
import com.yugentech.kasetto.ui.components.StatusBarIcons
import com.yugentech.kasetto.ui.components.drawNeedle
import com.yugentech.kasetto.ui.components.drawTick
import com.yugentech.kasetto.ui.components.nameStyle
import com.yugentech.kasetto.ui.components.sunk
import com.yugentech.kasetto.ui.library.lastPlayedText
import com.yugentech.theme.LocalPalette

private const val TOP_ASPECT = 390f / 322f
private val STAND_WIDTH = 118.dp
private val STAND_HEIGHT = 98.dp

/**
 * A game's own page: its picture across the top, the key on the edge of it, how you've played it,
 * and its save states standing on the scale in the order they were made. Tap one to start from it.
 */
@Composable
fun GamePage(game: Game, playedMs: Long, viewModel: LibraryViewModel, onPlay: (Int?) -> Unit, onBack: () -> Unit) {
    val palette = LocalPalette.current
    StatusBarIcons(dark = false)
    var editing by remember { mutableStateOf(false) }
    var showCheats by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    // Counted up when a sheet that can change the saves or cheats closes
    var version by remember { mutableIntStateOf(0) }
    val saves by produceState<List<SavePoint>?>(null, game.id, game.lastPlayedAt, version) { value = viewModel.savePoints(game) }
    val cheatsOn by produceState(0, game.id, game.lastPlayedAt, version) { value = viewModel.cheats(game).count { it.enabled } }
    val fromFolder = game.source is GameSource.Document
    val window = LocalWindowInfo.current.containerSize
    val wide = window.width > window.height

    BoxWithConstraints(Modifier.fillMaxSize().background(palette.base)) {
        val pageWidth = maxWidth
        val pictureHeight = minOf(pageWidth / TOP_ASPECT, maxHeight * if (wide) 0.55f else 0.42f)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box {
                Box(Modifier.fillMaxWidth().height(pictureHeight)) {
                    GamePicture(game)
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.6f), 0.36f to Color.Transparent)))
                }
                Column(Modifier.padding(top = pictureHeight + 24.dp).padding(horizontal = Gutter.Page)) {
                    // The first line keeps clear of the key, which comes half way down it
                    val room = pageWidth - Gutter.Page * 2 - 96.dp
                    Text(
                        game.title,
                        style = nameStyle(game.title, room, max = 50f, min = 26f),
                        color = palette.ink,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 96.dp),
                    )
                    Spacer(Modifier.height(22.dp))
                    Facts(
                        listOf(
                            playTimeText(playedMs) to "played",
                            lastPlayedText(game.lastPlayedAt) to "last time",
                            game.system.label to "console",
                        )
                    )
                }
                PlayKey(
                    onClick = { onPlay(null) },
                    contentDescription = "Play ${game.title}",
                    modifier = Modifier.align(Alignment.TopEnd).padding(end = Gutter.Page).offset(y = pictureHeight - 46.dp),
                )
            }
            Spacer(Modifier.height(22.dp))
            SaveRail(saves, onLoad = { onPlay(it.slot) })
            Column(Modifier.padding(horizontal = Gutter.Page, vertical = 8.dp).navigationBarsPadding()) {
                SettingsListItem(
                    title = "Cheats",
                    index = 0,
                    leadingIcon = Icons.Rounded.AutoFixHigh,
                    value = if (cheatsOn > 0) "$cheatsOn on" else "Off",
                    onClick = { showCheats = true },
                )
                SettingsListItem(title = "Name, picture and saves", index = 1, leadingIcon = Icons.Rounded.Edit, onClick = { editing = true })
                SettingsListItem(
                    title = if (fromFolder) "Hide from library" else "Remove from library",
                    index = 2,
                    leadingIcon = if (fromFolder) Icons.Rounded.VisibilityOff else Icons.Rounded.Delete,
                    onClick = { confirmRemove = true },
                )
                Text(
                    game.fileName,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.pale.copy(alpha = 0.75f),
                    modifier = Modifier.padding(top = 12.dp, bottom = 20.dp),
                )
            }
        }

        // Over the picture, so white whatever the look
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 9.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            IconKey(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack, tint = Color.White)
            IconKey(
                if (game.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                if (game.isFavorite) "Remove from favourites" else "Add to favourites",
                onClick = { viewModel.setFavorite(game, !game.isFavorite) },
                tint = Color.White,
            )
        }
    }

    if (editing) {
        EditGameSheet(game, viewModel) {
            editing = false
            version++
        }
    }
    if (showCheats) {
        CheatsSheet(game, viewModel) {
            showCheats = false
            version++
        }
    }
    if (confirmRemove) {
        KasettoDialog(
            title = if (fromFolder) "Hide ${game.title}?" else "Remove ${game.title}?",
            message =
                if (fromFolder) "It stays in its folder; Kasetto just stops showing it. Bring it back any time from Settings."
                else "This removes Kasetto's copy. The original file isn't touched.",
            destructive = true,
            primaryLabel = if (fromFolder) "Hide" else "Remove",
            onPrimary = {
                confirmRemove = false
                viewModel.remove(game)
            },
            onDismiss = { confirmRemove = false },
            secondaryActions = listOf(DialogAction("Cancel") { confirmRemove = false }),
        )
    }
}

/** The save states as little sets standing on the scale, the oldest on the left and the needle on the newest. */
@Composable
private fun SaveRail(saves: List<SavePoint>?, onLoad: (SavePoint) -> Unit) {
    val palette = LocalPalette.current
    BoxWithConstraints(Modifier.fillMaxWidth().sunk(RectangleShape)) {
        if (saves != null && saves.isEmpty()) {
            Text(
                "No save states yet. Make one from the pause menu and it stands here.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.pale,
                modifier = Modifier.padding(horizontal = Gutter.Page, vertical = 26.dp).widthIn(max = 420.dp),
            )
            return@BoxWithConstraints
        }
        val shown = saves.orEmpty().reversed()
        // Starts at the newest, at the right-hand end, once the saves are in and there's an end to go to
        val scroll = key(saves == null) { rememberScrollState(Int.MAX_VALUE) }
        val rail = maxOf(maxWidth, (STAND_WIDTH + 26.dp) * shown.size + Gutter.Page * 2)
        Box(Modifier.fillMaxWidth().horizontalScroll(scroll)) {
            Canvas(Modifier.width(rail).height(170.dp)) {
                val gap = 7.5.dp.toPx()
                val bottom = 152.dp.toPx()
                for (i in 0..(size.width / gap).toInt()) drawTick(palette, i * gap, i % 5 == 0, bottom = bottom, height = 34.dp.toPx())
            }
            Row(Modifier.width(rail).padding(horizontal = Gutter.Page, vertical = 18.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                shown.forEachIndexed { index, save ->
                    Column(
                        Modifier.width(STAND_WIDTH)
                            .clickable(interactionSource = null, indication = null, role = Role.Button, onClickLabel = "Start from here") { onLoad(save) }
                            .semantics(mergeDescendants = true) {},
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        BuiltInScreen(Modifier.fillMaxWidth().height(STAND_HEIGHT), corner = 12.dp, surround = 6.dp) {
                            if (save.picture != null) {
                                AsyncImage(save.picture, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                        }
                        Canvas(Modifier.width(STAND_WIDTH).height(36.dp)) {
                            if (index == shown.lastIndex) drawNeedle(size.width / 2)
                            else drawRect(palette.pale, androidx.compose.ui.geometry.Offset(size.width / 2 - 1.dp.toPx(), 0f), androidx.compose.ui.geometry.Size(2.dp.toPx(), size.height * 0.6f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(savedText(save.savedAt), style = MaterialTheme.typography.titleSmall, color = palette.ink, maxLines = 1)
                        Text("Slot ${save.slot}", style = MaterialTheme.typography.bodySmall, color = palette.pale)
                    }
                }
            }
        }
    }
}

/** "Just now", "12 min ago", "3 h ago", then the day. */
fun savedText(savedAt: Long, now: Long = System.currentTimeMillis()): String {
    val minutes = (now - savedAt) / 60_000
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "$minutes min ago"
        minutes < 12 * 60 -> "${minutes / 60} h ago"
        else -> lastPlayedText(savedAt)
    }
}
