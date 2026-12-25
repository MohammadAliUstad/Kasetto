package com.yugentech.kasetto.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.ui.components.Hairline
import com.yugentech.kasetto.ui.components.IconKey
import com.yugentech.kasetto.ui.components.KasettoType
import com.yugentech.kasetto.ui.components.StateLayout
import com.yugentech.theme.LocalPalette

/** Search over the whole page: what you type is set as large as the names it finds. */
@Composable
internal fun SearchPage(
    games: List<Game>,
    timeByGame: Map<String, Long>,
    bottomPadding: Dp,
    onClose: () -> Unit,
    onPlay: (Game) -> Unit,
    onOpen: (Game) -> Unit,
) {
    val palette = LocalPalette.current
    val focusManager = LocalFocusManager.current
    val focus = remember { FocusRequester() }
    var query by rememberSaveable { mutableStateOf("") }
    fun close() {
        focusManager.clearFocus()
        onClose()
    }
    BackHandler { close() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    Column(Modifier.fillMaxSize().background(palette.base).statusBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 9.dp, end = 9.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconKey(Icons.AutoMirrored.Rounded.ArrowBack, "Close search", onClick = ::close)
            Box(Modifier.weight(1f).padding(horizontal = 6.dp)) {
                if (query.isEmpty()) Text("Find a game", style = KasettoType.rowTitle, color = palette.pale.copy(alpha = 0.6f))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = KasettoType.rowTitle.copy(color = palette.ink),
                    cursorBrush = SolidColor(palette.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = "Find a game" },
                )
            }
            if (query.isNotEmpty()) IconKey(Icons.Rounded.Close, "Clear", onClick = { query = "" })
        }
        Hairline(Modifier.padding(top = 8.dp))

        val results =
            remember(query, games) {
                val q = query.trim()
                if (q.isEmpty()) emptyList()
                else
                    games
                        .filter {
                            it.title.contains(q, ignoreCase = true) ||
                                it.system.label.contains(q, ignoreCase = true) ||
                                it.system.title.contains(q, ignoreCase = true)
                        }
                        // Names that start with it before names that only have it somewhere
                        .sortedWith(compareBy({ !it.title.startsWith(q, ignoreCase = true) }, { it.title.lowercase() }))
            }
        when {
            query.isBlank() -> StateLayout("By name or console", "Try part of a title, or \"SNES\" for everything on it.")
            results.isEmpty() -> StateLayout("Nothing by that name", "None of your games match \"${query.trim()}\".")
            else -> {
                val most = results.maxOf { timeByGame[it.id] ?: 0L }.coerceAtLeast(1L)
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomPadding + 24.dp)) {
                    items(results, key = { it.id }) { game ->
                        val time = timeByGame[game.id] ?: 0L
                        GameRow(
                            game = game,
                            time = time,
                            share = time.toFloat() / most,
                            onClick = {
                                focusManager.clearFocus()
                                onOpen(game)
                            },
                            onLongClick = { onPlay(game) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}
