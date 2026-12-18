package com.yugentech.kasetto.theme.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yugentech.theme.ThemeRepository
import com.yugentech.theme.models.ThemeConfiguration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The theme for the whole app, as Quill's: the saved look, and the haptics switch. */
class ThemeViewModel(
    private val themeRepository: ThemeRepository,
    hapticsEnabledFlow: Flow<Boolean>
) : ViewModel() {

    // The Haptics switch in Settings; KasettoTheme gates all UI haptics on it
    val hapticsEnabled: StateFlow<Boolean> = hapticsEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = true)

    private val _themeConfiguration = MutableStateFlow(ThemeConfiguration())
    val themeConfiguration: StateFlow<ThemeConfiguration> = _themeConfiguration.asStateFlow()

    /** Whether the saved look has been read yet; the splash stays up until it has. */
    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    init {
        viewModelScope.launch {
            themeRepository.themeConfiguration.collect { config ->
                _themeConfiguration.value = config
                _isLoaded.value = true
            }
        }
    }

    fun updateTheme(config: ThemeConfiguration) {
        _themeConfiguration.value = config
        viewModelScope.launch { themeRepository.setThemeConfig(config) }
    }
}
