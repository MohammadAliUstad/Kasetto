package com.yugentech.kasetto.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yugentech.kasetto.library.Bios
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.settings.BiosViewModel
import com.yugentech.kasetto.ui.components.ButtonStyle
import com.yugentech.kasetto.ui.components.ControlSize
import com.yugentech.kasetto.ui.components.GamePicture
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.Hairline
import com.yugentech.kasetto.ui.components.IconKey
import com.yugentech.kasetto.ui.components.KasettoShapes
import com.yugentech.kasetto.ui.components.KasettoSheet
import com.yugentech.kasetto.ui.components.SheetHeader
import com.yugentech.kasetto.ui.components.SlabButton
import org.koin.compose.viewmodel.koinViewModel

/** Each console that can use a BIOS, whether it has one, and a button to add one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BiosSheet(onDismiss: () -> Unit, viewModel: BiosViewModel = koinViewModel()) {
    val installed by viewModel.installed.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.clearMessage()
        viewModel.refresh()
    }
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.import(uri)
        }

    KasettoSheet(onDismiss = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        SheetHeader(
            title = "BIOS files",
            subtitle = "Dumped from your own console. Kasetto also picks them up from your game folders",
        )
        Column(
            Modifier.padding(start = Gutter.Sheet, end = Gutter.Sheet, bottom = Gutter.Sheet),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column {
                Bios.entries.forEachIndexed { index, bios ->
                    if (index > 0) Hairline()
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(bios.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                installed[bios]?.let { "Ready: $it" } ?: bios.hint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (bios in installed) {
                            IconKey(
                                icon = Icons.Rounded.Delete,
                                contentDescription = "Remove the ${bios.title} BIOS",
                                onClick = { viewModel.remove(bios) },
                            )
                        }
                    }
                }
            }
            message?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            SlabButton(
                text = "Add a BIOS file",
                icon = Icons.Rounded.Add,
                onClick = { picker.launch(arrayOf("*/*")) },
                size = ControlSize.Large,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** The folder games taken out of the library, each with a button to bring it back. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HiddenGamesSheet(games: List<Game>, onUnhide: (Game) -> Unit, onDismiss: () -> Unit) {
    // Bringing back the last one leaves nothing to show
    LaunchedEffect(games.isEmpty()) { if (games.isEmpty()) onDismiss() }
    KasettoSheet(onDismiss = onDismiss, sheetState = rememberModalBottomSheetState()) {
        SheetHeader(title = "Hidden games", subtitle = "Still in their folders, just not in your library")
        LazyColumn(Modifier.padding(start = Gutter.Sheet, end = Gutter.Sheet, bottom = Gutter.Sheet)) {
            items(games, key = { it.id }) { game ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp).animateItem(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(Modifier.width(64.dp).height(46.dp).clip(KasettoShapes.Small)) { GamePicture(game) }
                    Column(Modifier.weight(1f)) {
                        Text(game.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            game.system.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    SlabButton("Bring back", { onUnhide(game) }, style = ButtonStyle.Secondary, size = ControlSize.Small)
                }
            }
        }
    }
}
