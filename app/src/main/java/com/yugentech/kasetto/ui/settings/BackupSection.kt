package com.yugentech.kasetto.ui.settings

import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yugentech.kasetto.backup.Backup
import com.yugentech.kasetto.backup.BackupViewModel
import com.yugentech.kasetto.backup.BackupViewModel.State
import com.yugentech.kasetto.ui.components.BlockStat
import com.yugentech.kasetto.ui.components.ControlSize
import com.yugentech.kasetto.ui.components.GameArt
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.KasettoDialog
import com.yugentech.kasetto.ui.components.KasettoSheet
import com.yugentech.kasetto.ui.components.PillButton
import com.yugentech.kasetto.ui.components.SectionHeader
import com.yugentech.kasetto.ui.components.SettingsListItem
import com.yugentech.kasetto.ui.components.SettingsSwitchItem
import com.yugentech.kasetto.ui.components.SheetHeader
import com.yugentech.kasetto.ui.components.ArtImage
import org.koin.compose.viewmodel.koinViewModel

/**
 * Settings' "Backup" rows: export everything to one file, or restore one, to carry on from
 * another device. Exporting asks first whether to take the games copied into the app along.
 */
@Composable
fun BackupSection(modifier: Modifier = Modifier, viewModel: BackupViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pendingRestore by viewModel.pendingRestore.collectAsStateWithLifecycle()

    val createFile =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
            if (uri != null) viewModel.export(uri) else viewModel.dismiss()
        }
    val openFile =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.pickedRestore(uri)
        }

    val working = state is State.Working
    Column(modifier) {
        SectionHeader("Backup")
        SettingsListItem(
            title = "Export everything",
            subtitle =
                if (state == State.Working(restoring = false)) "Packing it all up…"
                else "Saves, save states, play history, favourites and settings, in one file",
            index = 0,
            leadingIcon = Icons.Rounded.SaveAlt,
            enabled = !working,
            onClick = viewModel::prepareExport,
        )
        SettingsListItem(
            title = "Restore from a backup",
            subtitle =
                if (state == State.Working(restoring = true)) "Unpacking…"
                else "Pick up where you left off, on this device",
            index = 1,
            leadingIcon = Icons.Rounded.Restore,
            enabled = !working,
            onClick = { openFile.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
        )
    }

    when (val s = state) {
        is State.Preparing ->
            ExportSheet(
                contents = s.contents,
                withGames = s.withGames,
                onWithGames = viewModel::setWithGames,
                onExport = { createFile.launch(Backup.suggestedName()) },
                onDismiss = viewModel::dismiss,
            )
        is State.Exported ->
            KasettoDialog(
                title = "All packed up",
                icon = Icons.Rounded.CheckCircle,
                message =
                    "Copy the file to your other device, then open Settings there and choose Restore." +
                        if (s.withGames) "" else " Games copied into the app weren't included, so add them there again.",
                primaryLabel = "Done",
                onPrimary = viewModel::dismiss,
                onDismiss = viewModel::dismiss,
            )
        is State.Restored ->
            KasettoDialog(
                title = "Welcome back",
                icon = Icons.Rounded.CheckCircle,
                message = restoredMessage(s.result),
                primaryLabel = "Let's play",
                onPrimary = viewModel::dismiss,
                onDismiss = viewModel::dismiss,
            )
        is State.Failed ->
            KasettoDialog(
                title = if (s.restoring) "Couldn't restore" else "Couldn't export",
                icon = Icons.Rounded.ErrorOutline,
                message = s.message,
                primaryLabel = "OK",
                onPrimary = viewModel::dismiss,
                onDismiss = viewModel::dismiss,
            )
        else -> Unit
    }

    if (pendingRestore != null) {
        KasettoDialog(
            title = "Restore this backup?",
            icon = Icons.Rounded.Restore,
            message =
                "Its saves, history and settings come in on top of what's here. A save for the same " +
                    "game is replaced by the backup's; nothing else is removed.",
            primaryLabel = "Restore",
            onPrimary = viewModel::confirmRestore,
            onDismiss = viewModel::dismiss,
        )
    }
}

private fun restoredMessage(result: Backup.RestoreResult): String =
    buildString {
        append("Your saves, history and settings are back.")
        if (result.gamesWaiting > 0) {
            val games = if (result.gamesWaiting == 1) "1 game" else "${result.gamesWaiting} games"
            append(" $games will pick up their history once you add ")
            append(
                when (result.foldersToAdd.size) {
                    0 -> "them again."
                    1 -> "your ${result.foldersToAdd.first()} folder."
                    else -> "your folders (${result.foldersToAdd.joinToString()})."
                }
            )
        }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportSheet(
    contents: Backup.Contents?,
    withGames: Boolean,
    onWithGames: (Boolean) -> Unit,
    onExport: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    KasettoSheet(onDismiss = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            ArtImage(
                GameArt.Package,
                size = 72.dp,
                float = true,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp),
            )
            SheetHeader(
                title = "Take it with you",
                subtitle = "One file with everything, to keep safe or open on another device.",
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Gutter.Sheet, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BlockStat(contents?.saves?.toString() ?: "–", "saves", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                BlockStat(contents?.states?.toString() ?: "–", "save states", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
            }
            if (contents != null && contents.gamesInApp > 0) {
                val size = Formatter.formatShortFileSize(context, contents.gamesInAppBytes)
                SettingsSwitchItem(
                    title = "Include games added to the app",
                    subtitle = "${contents.gamesInApp} ${if (contents.gamesInApp == 1) "game" else "games"}, $size",
                    checked = withGames,
                    index = 0,
                    onCheckedChange = onWithGames,
                    modifier = Modifier.padding(horizontal = Gutter.Sheet, vertical = 8.dp),
                )
            }
            Text(
                "Games in your folders stay where they are: add the folders on the new device and " +
                    "everything finds its game.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Gutter.Sheet, vertical = 8.dp),
            )
            PillButton(
                text = "Choose where to save",
                onClick = onExport,
                size = ControlSize.Large,
                icon = Icons.Rounded.SaveAlt,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Gutter.SheetBlock, vertical = 8.dp),
            )
        }
    }
}
