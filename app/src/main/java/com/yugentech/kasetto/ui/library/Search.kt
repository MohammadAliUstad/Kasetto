package com.yugentech.kasetto.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.yugentech.kasetto.library.Game
import androidx.compose.ui.graphics.Color
import com.yugentech.kasetto.ui.components.ControlSize
import com.yugentech.kasetto.ui.components.GameArt
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.SectionGap
import com.yugentech.kasetto.ui.components.RoundButton
import com.yugentech.kasetto.ui.components.StateLayout
import com.yugentech.kasetto.ui.components.softFill

private enum class SearchView {
    Prompt,
    NoResults,
    Results,
}

/** Search over the whole page: back, a pill field that's focused straight away, then results. */
@Composable
internal fun SearchPage(
    games: List<Game>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onClose: () -> Unit,
    onPlay: (Game) -> Unit,
    onDetails: (Game) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val focus = remember { FocusRequester() }
    var query by rememberSaveable { mutableStateOf("") }
    fun close() {
        focusManager.clearFocus()
        query = ""
        onClose()
    }
    BackHandler { close() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().background(colors.background).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Gutter.Page, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, "Close search", onClick = ::close)
            Spacer(Modifier.width(10.dp))
            Row(
                Modifier.weight(1f).height(ControlSize.Medium.height).clip(CircleShape).background(softFill()).padding(start = 18.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text("Search your games", style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(colors.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                }
                if (query.isNotEmpty()) {
                    RoundButton(
                        Icons.Rounded.Close,
                        "Clear",
                        onClick = { query = "" },
                        size = ControlSize.Small.height - 4.dp,
                        container = Color.Transparent,
                    )
                }
            }
        }

        val results =
            remember(query, games) {
                val q = query.trim()
                if (q.isEmpty()) emptyList()
                else
                    games.filter {
                        it.title.contains(q, ignoreCase = true) ||
                            it.system.label.contains(q, ignoreCase = true) ||
                            it.system.title.contains(q, ignoreCase = true)
                    }
            }
        val view =
            when {
                query.isBlank() -> SearchView.Prompt
                results.isEmpty() -> SearchView.NoResults
                else -> SearchView.Results
            }
        AnimatedContent(
            targetState = view,
            transitionSpec = { fadeIn(tween(250, delayMillis = 100)) togetherWith fadeOut(tween(100)) },
            label = "searchView",
            modifier = Modifier.fillMaxSize(),
        ) { target ->
            when (target) {
                SearchView.Prompt ->
                    StateLayout(
                        art = GameArt.Search,
                        title = "Find a game",
                        message = "Search by title, or by console: try \"SNES\".",
                    )
                SearchView.NoResults ->
                    StateLayout(
                        art = GameArt.Ghost,
                        title = "No games found",
                        message = "Nothing on your shelf matches \"${query.trim()}\".",
                    )
                SearchView.Results ->
                    GameGrid(
                        games = results,
                        onGameClick = {
                            focusManager.clearFocus()
                            onPlay(it)
                        },
                        onGameLongClick = onDetails,
                        contentPadding = PaddingValues(start = Gutter.Page, end = Gutter.Page, top = 8.dp, bottom = bottomPadding + SectionGap),
                    )
            }
        }
    }
}
