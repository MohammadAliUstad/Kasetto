package com.yugentech.kasetto

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.io.File
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Debug only: `adb shell am start -n <app>/com.yugentech.kasetto.MainActivity --es rom
        // <file name in roms/>` jumps straight into a game, so it can be tested without the picker.
        if (BuildConfig.DEBUG && savedInstanceState == null) {
            intent.getStringExtra("rom")?.let { name ->
                val rom = File(RomLibrary.romsDir(this), name)
                if (rom.exists()) startActivity(GameActivity.intent(this, rom))
            }
        }

        setContent {
            MaterialTheme(colorScheme = dynamicDarkColorScheme(this)) { LibraryScreen() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun LibraryScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var games by remember { mutableStateOf(RomLibrary.list(context)) }
    var gameToRemove by remember { mutableStateOf<File?>(null) }

    // Refresh whenever we come back, e.g. from a game
    LifecycleResumeEffect(Unit) {
        games = RomLibrary.list(context)
        onPauseOrDispose {}
    }

    // NES files have no registered MIME type, so accept any file and check the extension
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                when (val result = RomLibrary.import(context, uri)) {
                    is RomLibrary.ImportResult.Added -> {
                        games = RomLibrary.list(context)
                        context.startActivity(GameActivity.intent(context, result.file))
                    }
                    is RomLibrary.ImportResult.Unsupported ->
                        Toast.makeText(
                                context,
                                "${result.fileName} isn't a game Kasetto can play " +
                                    "(NES: .nes .fds .unf, GBA: .gba)",
                                Toast.LENGTH_LONG,
                            )
                            .show()
                    is RomLibrary.ImportResult.Failed ->
                        Toast.makeText(
                                context,
                                "Couldn't add the game: ${result.error.message}",
                                Toast.LENGTH_LONG,
                            )
                            .show()
                }
            }
        }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Kasetto") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { picker.launch(arrayOf("*/*")) }) {
                Text("Add game")
            }
        },
    ) { padding ->
        if (games.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text =
                        "No games yet.\nAdd an NES (.nes) or GBA (.gba) game " +
                            "dumped from your own cartridge.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding =
                    PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = padding.calculateTopPadding() + 8.dp,
                        bottom = padding.calculateBottomPadding() + 96.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(games, key = { it.name }) { game ->
                    Card(
                        modifier =
                            Modifier.fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        context.startActivity(GameActivity.intent(context, game))
                                    },
                                    onLongClick = { gameToRemove = game },
                                )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = game.nameWithoutExtension,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = GameSystem.of(game)?.label.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    gameToRemove?.let { game ->
        AlertDialog(
            onDismissRequest = { gameToRemove = null },
            title = { Text("Remove ${game.nameWithoutExtension}?") },
            text = { Text("This removes Kasetto's copy. The original file isn't touched.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        RomLibrary.delete(game)
                        games = RomLibrary.list(context)
                        gameToRemove = null
                    }
                ) {
                    Text("Remove")
                }
            },
            dismissButton = { TextButton(onClick = { gameToRemove = null }) { Text("Cancel") } },
        )
    }
}
