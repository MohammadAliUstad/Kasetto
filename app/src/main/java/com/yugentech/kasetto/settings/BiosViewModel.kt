package com.yugentech.kasetto.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yugentech.kasetto.library.Bios
import com.yugentech.kasetto.library.BiosFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Which consoles have their BIOS, for Settings, and adding or removing one. */
class BiosViewModel(private val files: BiosFiles) : ViewModel() {

    private val _installed = MutableStateFlow<Map<Bios, String>>(emptyMap())
    val installed: StateFlow<Map<Bios, String>> = _installed.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    /** What came of the last file picked. */
    val message: StateFlow<String?> = _message.asStateFlow()

    fun refresh() {
        viewModelScope.launch { _installed.value = withContext(Dispatchers.IO) { files.installed() } }
    }

    fun import(uri: Uri) {
        viewModelScope.launch {
            _message.value = files.import(uri).fold({ "${it.title} BIOS added" }, { it.message ?: "Couldn't add that file" })
            refresh()
        }
    }

    fun remove(bios: Bios) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { files.remove(bios) }
            _message.value = null
            refresh()
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
