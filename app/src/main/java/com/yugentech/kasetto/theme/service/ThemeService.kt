package com.yugentech.kasetto.theme.service

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.yugentech.theme.Tint
import com.yugentech.theme.models.ThemeConfiguration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import timber.log.Timber

/** Reads and writes the look picked in Settings: the theme mode, pure black and the colour. */
class ThemeService(
    private val dataStore: DataStore<Preferences>
) {
    companion object {
        private val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
        private val IS_AMOLED_MODE_KEY = booleanPreferencesKey("is_amoled_mode")
        private val TINT_KEY = stringPreferencesKey("tint")
    }

    val themeConfiguration: Flow<ThemeConfiguration> = dataStore.data
        .catch {
            Timber.e(it, "Error reading theme preferences")
            emit(emptyPreferences())
        }
        .map { prefs ->
            val defaults = ThemeConfiguration()
            ThemeConfiguration(
                themeMode = enumOr(prefs[THEME_MODE_KEY], defaults.themeMode),
                isAmoledMode = prefs[IS_AMOLED_MODE_KEY] ?: defaults.isAmoledMode,
                tint = Tint.entries.firstOrNull { it.name == prefs[TINT_KEY] }
            )
        }

    suspend fun updateThemeConfig(config: ThemeConfiguration) {
        dataStore.edit { prefs ->
            prefs[THEME_MODE_KEY] = config.themeMode.name
            prefs[IS_AMOLED_MODE_KEY] = config.isAmoledMode
            val tint = config.tint
            if (tint == null) prefs.remove(TINT_KEY) else prefs[TINT_KEY] = tint.name
        }
    }

    suspend fun resetToDefaults() {
        dataStore.edit { it.clear() }
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: fallback
}

