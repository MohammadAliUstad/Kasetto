package com.yugentech.kasetto.library.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yugentech.kasetto.library.Cheat
import com.yugentech.kasetto.library.CheatStore
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.library.GameLibrary
import com.yugentech.kasetto.library.LibraryFolder
import com.yugentech.kasetto.library.PlayStats
import com.yugentech.kasetto.library.SavePoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The library for the screens, as Quill's LibraryViewModel: the games, folders and scanning state
 * from [GameLibrary], and the actions on them. Every screen that shows games gets one.
 */
class LibraryViewModel(private val library: GameLibrary, private val cheatStore: CheatStore) : ViewModel() {

    // The list starts empty while it loads from disk; give it a moment before calling it empty,
    // so a full library doesn't flash the empty state on launch
    private val settled = MutableStateFlow(false)

    /** Every game, or null while the library is still loading. */
    val games: StateFlow<List<Game>?> =
        combine(library.games, settled) { games, isSettled ->
                if (games.isEmpty() && !isSettled) null else games
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** This week's play, streaks and how much of the library has been tried, for Home. */
    val stats: StateFlow<PlayStats> =
        combine(library.sessions, library.games) { sessions, games -> PlayStats.of(sessions, games) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, PlayStats.of(emptyList(), emptyList()))

    val folders: StateFlow<List<LibraryFolder>> = library.folders
    val isScanning: StateFlow<Boolean> = library.isScanning

    private val _isImporting = MutableStateFlow(false)
    /** True while a single picked file is being copied in. */
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _importResults = MutableSharedFlow<GameLibrary.ImportResult>()
    /** What came of each file picked to add, for the screen to act on or explain. */
    val importResults: SharedFlow<GameLibrary.ImportResult> = _importResults.asSharedFlow()

    /** Adds a game opened from another app, once there's a screen to say what came of it. */
    suspend fun importIncoming() {
        library.incoming.collect { if (it != null) library.takeIncoming()?.let(::import) }
    }

    init {
        viewModelScope.launch {
            delay(SETTLE_MS)
            settled.value = true
        }
    }

    fun import(uri: Uri) {
        viewModelScope.launch {
            _isImporting.value = true
            val result = library.import(uri)
            _isImporting.value = false
            _importResults.emit(result)
        }
    }

    /** Starts [game] where it was left, or from the save state in [slot]. */
    fun play(context: Context, game: Game, slot: Int? = null) = library.play(context, game, slot)

    suspend fun savePoints(game: Game): List<SavePoint> = library.savePoints(game)

    fun setFavorite(game: Game, favorite: Boolean) = library.setFavorite(game, favorite)

    fun remove(game: Game) = library.remove(game)

    val hiddenGames: StateFlow<List<Game>> = library.hiddenGames

    fun unhide(game: Game) = library.unhide(game)

    fun rename(game: Game, title: String) = library.rename(game, title)

    suspend fun setCover(game: Game, image: Uri?): Boolean = library.setCover(game, image)

    suspend fun deleteSaves(game: Game): Boolean = library.deleteSaves(game)

    suspend fun cheats(game: Game): List<Cheat> {
        val saveName = library.saveNameOf(game)
        return withContext(Dispatchers.IO) { cheatStore.load(game.system, saveName) }
    }

    private val cheatWrites = Mutex()

    fun setCheats(game: Game, cheats: List<Cheat>) {
        viewModelScope.launch {
            val saveName = library.saveNameOf(game)
            // One at a time, in order, so quick taps can't leave an older list on disk
            cheatWrites.withLock {
                withContext(Dispatchers.IO) { cheatStore.save(game.system, saveName, cheats) }
            }
        }
    }

    fun addFolder(treeUri: Uri) = library.addFolder(treeUri)

    fun removeFolder(folder: LibraryFolder) = library.removeFolder(folder)

    fun rescan() = library.rescan()

    private companion object {
        const val SETTLE_MS = 400L
    }
}
