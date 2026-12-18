package com.yugentech.kasetto.backup

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Making and restoring backups from Settings, one at a time. */
class BackupViewModel(private val backup: Backup) : ViewModel() {

    sealed interface State {
        data object Idle : State

        /** Getting ready to export: what's in it, and whether to take the games along. */
        data class Preparing(val contents: Backup.Contents?, val withGames: Boolean) : State

        data class Working(val restoring: Boolean) : State

        data class Exported(val withGames: Boolean) : State

        data class Restored(val result: Backup.RestoreResult) : State

        data class Failed(val restoring: Boolean, val message: String) : State
    }

    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()

    /** The restore picked and waiting for the player to confirm it. */
    private val _pendingRestore = MutableStateFlow<Uri?>(null)
    val pendingRestore: StateFlow<Uri?> = _pendingRestore.asStateFlow()

    fun prepareExport() {
        _state.value = State.Preparing(null, withGames = true)
        viewModelScope.launch {
            val contents = runCatching { backup.contents() }.getOrNull()
            val current = _state.value
            if (current is State.Preparing) _state.value = current.copy(contents = contents)
        }
    }

    fun setWithGames(withGames: Boolean) {
        val current = _state.value
        if (current is State.Preparing) _state.value = current.copy(withGames = withGames)
    }

    fun export(target: Uri) {
        val withGames = (_state.value as? State.Preparing)?.withGames ?: true
        _state.value = State.Working(restoring = false)
        viewModelScope.launch {
            _state.value =
                runCatching { backup.export(target, withGames) }
                    .fold(
                        { State.Exported(withGames) },
                        {
                            Log.e(TAG, "Export failed", it)
                            State.Failed(false, it.message ?: "Something went wrong")
                        },
                    )
        }
    }

    fun pickedRestore(source: Uri) {
        _pendingRestore.value = source
    }

    fun confirmRestore() {
        val source = _pendingRestore.value ?: return
        _pendingRestore.value = null
        _state.value = State.Working(restoring = true)
        viewModelScope.launch {
            _state.value =
                runCatching { backup.restore(source) }
                    .fold(
                        { State.Restored(it) },
                        {
                            Log.e(TAG, "Restore failed", it)
                            State.Failed(true, it.message ?: "Something went wrong")
                        },
                    )
        }
    }

    fun dismiss() {
        _pendingRestore.value = null
        if (_state.value !is State.Working) _state.value = State.Idle
    }

    private companion object {
        const val TAG = "KasettoBackup"
    }
}
