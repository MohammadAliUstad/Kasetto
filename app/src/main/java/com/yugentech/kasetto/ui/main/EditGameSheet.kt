package com.yugentech.kasetto.ui.main

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.yugentech.kasetto.library.Cheat
import com.yugentech.kasetto.library.CheatStore
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.library.viewmodel.LibraryViewModel
import com.yugentech.kasetto.ui.components.BuiltInScreen
import com.yugentech.kasetto.ui.components.ButtonStyle
import com.yugentech.kasetto.ui.components.ControlSize
import com.yugentech.kasetto.ui.components.DialogAction
import com.yugentech.kasetto.ui.components.GamePicture
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.Hairline
import com.yugentech.kasetto.ui.components.IconKey
import com.yugentech.kasetto.ui.components.KasettoDialog
import com.yugentech.kasetto.ui.components.KasettoField
import com.yugentech.kasetto.ui.components.KasettoSheet
import com.yugentech.kasetto.ui.components.KasettoToggle
import com.yugentech.kasetto.ui.components.SCREEN_ASPECT
import com.yugentech.kasetto.ui.components.SheetHeader
import com.yugentech.kasetto.ui.components.SlabButton
import kotlinx.coroutines.launch

/** A game's name and picture, to change, and its saves, to clear for a fresh start. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditGameSheet(game: Game, viewModel: LibraryViewModel, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var title by rememberSaveable(game.id) { mutableStateOf(game.title) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val pickCover =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                scope.launch { message = if (viewModel.setCover(game, uri)) null else "That picture couldn't be used" }
            }
        }

    KasettoSheet(onDismiss = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.imePadding().verticalScroll(rememberScrollState())) {
            SheetHeader(title = "Edit game", subtitle = game.fileName)
            Column(
                Modifier.padding(start = Gutter.Sheet, end = Gutter.Sheet, bottom = Gutter.Sheet),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    BuiltInScreen(Modifier.width(132.dp).aspectRatio(SCREEN_ASPECT), corner = 14.dp, surround = 7.dp) { GamePicture(game) }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SlabButton(
                            text = "Choose picture",
                            icon = Icons.Rounded.Image,
                            onClick = {
                                pickCover.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            style = ButtonStyle.Secondary,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (game.hasCustomCover) {
                            SlabButton(
                                text = "Use the game's own",
                                icon = Icons.Rounded.RestartAlt,
                                onClick = { scope.launch { viewModel.setCover(game, null) } },
                                style = ButtonStyle.Secondary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                KasettoField(
                    label = "Name",
                    value = title,
                    onValueChange = { title = it },
                    placeholder = "Leave empty for the file's name",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
                message?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SlabButton(
                    text = "Save",
                    onClick = {
                        if (title.trim() != game.title) viewModel.rename(game, title)
                        onDismiss()
                    },
                    size = ControlSize.Large,
                    modifier = Modifier.fillMaxWidth(),
                )
                SlabButton(
                    text = "Delete saves",
                    icon = Icons.Rounded.Delete,
                    onClick = { confirmDelete = true },
                    style = ButtonStyle.Quiet,
                    contentColor = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (confirmDelete) {
        KasettoDialog(
            title = "Delete saves for ${game.title}?",
            message = "Its in-game save and every save state are deleted for good. The game itself stays.",
            destructive = true,
            primaryLabel = "Delete saves",
            onPrimary = {
                confirmDelete = false
                scope.launch {
                    message = if (viewModel.deleteSaves(game)) "Saves deleted" else "There were no saves to delete"
                }
            },
            onDismiss = { confirmDelete = false },
            secondaryActions = listOf(DialogAction("Cancel", { confirmDelete = false })),
        )
    }
}

/** A game's cheats: switch them on and off, take them away, or add one by its code. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheatsSheet(game: Game, viewModel: LibraryViewModel, onDismiss: () -> Unit) {
    var cheats by remember { mutableStateOf<List<Cheat>>(emptyList()) }
    var name by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var codeIsWrong by remember { mutableStateOf(false) }
    LaunchedEffect(game.id) { cheats = viewModel.cheats(game) }

    fun update(changed: List<Cheat>) {
        cheats = changed
        viewModel.setCheats(game, changed)
    }

    KasettoSheet(onDismiss = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.imePadding().verticalScroll(rememberScrollState())) {
            SheetHeader(title = "Cheats", subtitle = "They start with the game. Switch them in the pause menu too")
            Column(
                Modifier.padding(start = Gutter.Sheet, end = Gutter.Sheet, bottom = Gutter.Sheet),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (cheats.isNotEmpty()) {
                    Column {
                        cheats.forEachIndexed { index, cheat ->
                            if (index > 0) Hairline()
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(cheat.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        cheat.code,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconKey(
                                    icon = Icons.Rounded.Delete,
                                    contentDescription = "Delete ${cheat.name}",
                                    onClick = { update(cheats.filterIndexed { i, _ -> i != index }) },
                                )
                                KasettoToggle(
                                    checked = cheat.enabled,
                                    onCheckedChange = { on ->
                                        update(cheats.mapIndexed { i, c -> if (i == index) c.copy(enabled = on) else c })
                                    },
                                )
                            }
                        }
                    }
                }
                KasettoField("Name", name, { name = it }, placeholder = "Infinite lives")
                KasettoField(
                    label = "Code",
                    value = code,
                    onValueChange = {
                        code = it
                        codeIsWrong = false
                    },
                    placeholder = "SXIOPO",
                    singleLine = false,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
                )
                Text(
                    if (codeIsWrong) "That doesn't look like a code. Codes are letters and numbers, one per line."
                    else "Game Genie, GameShark or Action Replay codes for the ${game.system.label}, one per line.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (codeIsWrong) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SlabButton(
                    text = "Add cheat",
                    enabled = code.isNotBlank(),
                    onClick = {
                        val clean = CheatStore.normalize(code)
                        if (clean == null) {
                            codeIsWrong = true
                        } else {
                            update(cheats + Cheat(name.trim().ifEmpty { "Cheat ${cheats.size + 1}" }, clean))
                            name = ""
                            code = ""
                        }
                    },
                    size = ControlSize.Large,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
