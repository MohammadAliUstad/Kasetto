package com.yugentech.kasetto.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yugentech.kasetto.library.Game

/**
 * A shelf's name and the line under it, with "See all" at the end when the whole shelf can be
 * opened. As Quill's Discover shelves.
 */
@Composable
fun ShelfHeader(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    onSeeAllClick: (() -> Unit)? = null,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = KasettoType.sectionTitle, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (onSeeAllClick != null) {
            RoundButton(
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "See all $title",
                onClick = onSeeAllClick,
                size = ControlSize.Small.height,
            )
        }
    }
}

/**
 * One game on a shelf, as Quill's BookItem: the box art with its console on a badge (when the
 * shelf mixes consoles) and a heart if it's a favourite, the title under it.
 */
@Composable
fun GameCard(
    game: Game,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp? = 120.dp,
    showSystem: Boolean = true,
    twoLineTitle: Boolean = false,
) {
    val shape = KasettoShapes.Cover
    val sized = if (width != null) Modifier.width(width) else Modifier.fillMaxWidth()
    Column(modifier = modifier.then(sized)) {
        Box(
            modifier =
                Modifier.fillMaxWidth()
                    .aspectRatio(COVER_ASPECT)
                    .gameClickable(shape = shape, onClick = onClick, onLongClick = onLongClick)
        ) {
            GameCover(game = game, shape = shape, modifier = Modifier.fillMaxSize())
            if (showSystem) {
                SystemBadge(
                    system = game.system,
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                )
            }
            if (game.isFavorite) {
                IconDisc(
                    icon = Icons.Rounded.Favorite,
                    contentDescription = "Favourite",
                    size = 24.dp,
                    container = BlockColor.Blossom.fill,
                    tint = BlockColor.Blossom.ink,
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = game.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            minLines = if (twoLineTitle) 2 else 1,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val MAX_ROW_GAMES = 10

/** A shelf of games in a row, as Quill's BookShelfRow, with "See all" once it runs over. */
@Composable
fun GameShelfRow(
    title: String,
    subtitle: String?,
    games: List<Game>,
    onGameClick: (Game) -> Unit,
    onGameLongClick: (Game) -> Unit,
    onSeeAllClick: (() -> Unit)?,
    showSystem: Boolean = true,
) {
    if (games.isEmpty()) return
    val shown = remember(games) { games.take(MAX_ROW_GAMES) }
    val canSeeAll = onSeeAllClick != null && games.size > MAX_ROW_GAMES
    // Titles share a height across the row, so the covers above them line up
    val twoLines = remember(shown) { shown.any { it.title.length > 16 } }
    val listState = rememberLazyListState()
    LaunchedEffect(shown.firstOrNull()?.id) { listState.animateScrollToItem(0) }

    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        ShelfHeader(
            title = title,
            subtitle = subtitle,
            onSeeAllClick = if (canSeeAll) onSeeAllClick else null,
            modifier = Modifier.padding(horizontal = Gutter.Page),
        )
        Spacer(Modifier.height(14.dp))
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = Gutter.Page),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(shown, key = { it.id }) { game ->
                GameCard(
                    game = game,
                    onClick = { onGameClick(game) },
                    onLongClick = { onGameLongClick(game) },
                    showSystem = showSystem,
                    twoLineTitle = twoLines,
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}
