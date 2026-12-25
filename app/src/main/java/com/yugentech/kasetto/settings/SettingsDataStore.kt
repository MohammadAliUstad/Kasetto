package com.yugentech.kasetto.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.yugentech.kasetto.game.ControlsSize
import com.yugentech.kasetto.game.ControlsTheme
import com.yugentech.kasetto.game.MIN_STRENGTH
import com.yugentech.kasetto.game.PlayOptions
import com.yugentech.kasetto.game.ScreenMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** App settings that aren't part of the look: haptics, how the on-screen controls look, and playing. */
class SettingsDataStore(private val dataStore: DataStore<Preferences>) {

    private companion object {
        val HAPTICS_KEY = booleanPreferencesKey("haptics_enabled")
        val CONTROLS_THEME_KEY = stringPreferencesKey("controls_theme")
        val SIZE_KEY = stringPreferencesKey("controls_size")
        val STRENGTH_KEY = intPreferencesKey("controls_strength")
        val SCREEN_KEY = stringPreferencesKey("screen_mode")
        val RUMBLE_KEY = booleanPreferencesKey("rumble")
        val STICK_KEY = booleanPreferencesKey("touch_stick")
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

    val playOptions: Flow<PlayOptions> = dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { it.playOptions() }

    suspend fun updatePlayOptions(change: (PlayOptions) -> PlayOptions) {
        dataStore.edit {
            val options = change(it.playOptions())
            it[SIZE_KEY] = options.size.name
            it[STRENGTH_KEY] = options.strength
            it[SCREEN_KEY] = options.screen.name
            it[RUMBLE_KEY] = options.rumble
            it[STICK_KEY] = options.touchStick
        }
    }

    private fun Preferences.playOptions(): PlayOptions {
        val default = PlayOptions()
        return PlayOptions(
            size = ControlsSize.entries.firstOrNull { it.name == this[SIZE_KEY] } ?: default.size,
            strength = (this[STRENGTH_KEY] ?: default.strength).coerceIn(MIN_STRENGTH, 100),
            screen = ScreenMode.entries.firstOrNull { it.name == this[SCREEN_KEY] } ?: default.screen,
            rumble = this[RUMBLE_KEY] ?: default.rumble,
            touchStick = this[STICK_KEY] ?: default.touchStick,
        )
    }
}
