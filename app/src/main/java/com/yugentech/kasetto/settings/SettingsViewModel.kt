package com.yugentech.kasetto.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yugentech.kasetto.game.ControlsTheme
import com.yugentech.kasetto.game.PlayOptions
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val settings: SettingsDataStore) : ViewModel() {

    val hapticsEnabled: StateFlow<Boolean> = settings.hapticsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = true)

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setHapticsEnabled(enabled) }
    }

    val controlsTheme: StateFlow<ControlsTheme> = settings.controlsTheme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = ControlsTheme.Default)

    fun setControlsTheme(theme: ControlsTheme) {
        viewModelScope.launch { settings.setControlsTheme(theme) }
    }

    val playOptions: StateFlow<PlayOptions> = settings.playOptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = PlayOptions())

    fun updatePlayOptions(change: (PlayOptions) -> PlayOptions) {
        viewModelScope.launch { settings.updatePlayOptions(change) }
    }
}
