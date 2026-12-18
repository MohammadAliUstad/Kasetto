package com.yugentech.kasetto.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.yugentech.kasetto.game.ControlsTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** App settings that aren't part of the look: haptics, and how the on-screen controls look. */
class SettingsDataStore(private val dataStore: DataStore<Preferences>) {

    private companion object {
        val HAPTICS_KEY = booleanPreferencesKey("haptics_enabled")
        val CONTROLS_THEME_KEY = stringPreferencesKey("controls_theme")
    }

    val hapticsEnabled: Flow<Boolean> = dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { it[HAPTICS_KEY] ?: true }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[HAPTICS_KEY] = enabled }
    }

    val controlsTheme: Flow<ControlsTheme> = dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { ControlsTheme.fromName(it[CONTROLS_THEME_KEY]) }

    suspend fun setControlsTheme(theme: ControlsTheme) {
        dataStore.edit { it[CONTROLS_THEME_KEY] = theme.name }
    }
}
