package com.yugentech.kasetto.ui.main

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yugentech.kasetto.library.LibraryFolder
import com.yugentech.kasetto.ui.components.ButtonStyle
import com.yugentech.kasetto.ui.components.ControlSize
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.Hairline
import com.yugentech.kasetto.ui.components.IconKey
import com.yugentech.kasetto.ui.components.KasettoSheet
import com.yugentech.kasetto.ui.components.KasettoType
import com.yugentech.kasetto.ui.components.SheetHeader
import com.yugentech.kasetto.ui.components.SlabButton
import kotlinx.coroutines.launch

/** What + opens: add a whole folder or one game, and the folders already added. */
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun closeThen(action: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onDismiss()
            action()
        }
    }

    KasettoSheet(onDismiss = onDismiss, sheetState = sheetState) {
        SheetHeader(title = "Add games", subtitle = "Dumped from cartridges and discs you own")
        Column(Modifier.padding(start = Gutter.Sheet, end = Gutter.Sheet, bottom = Gutter.Sheet)) {
            SlabButton(
                text = "Choose a folder",
                icon = Icons.Rounded.Folder,
                onClick = { closeThen(onAddFolder) },
                size = ControlSize.Large,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Every game inside comes in, and new ones as you add them. PlayStation games come in this way.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp, bottom = 20.dp),
            )
            SlabButton(
                text = "Add one game",
                onClick = { closeThen(onAddFile) },
                style = ButtonStyle.Secondary,
                size = ControlSize.Large,
                modifier = Modifier.fillMaxWidth(),
            )

            if (folders.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 28.dp, bottom = 4.dp)) {
                    Text("Your folders", style = KasettoType.sectionTitle, modifier = Modifier.weight(1f))
                    SlabButton(
                        text = if (isScanning) "Looking…" else "Look again",
                        onClick = onRescan,
                        enabled = !isScanning,
                        style = ButtonStyle.Secondary,
                        size = ControlSize.Small,
                    )
                }
                folders.forEachIndexed { index, folder ->
                    if (index > 0) Hairline()
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text(
                            text = folder.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconKey(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Remove ${folder.name}",
                            onClick = { onRemoveFolder(folder) },
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.offset(x = 11.dp),
                        )
                    }
                }
            }
        }
    }
}
