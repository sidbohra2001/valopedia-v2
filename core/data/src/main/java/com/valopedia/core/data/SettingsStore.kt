package com.valopedia.core.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.valopedia.core.model.AppSettings
import com.valopedia.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.valopediaPrefs by preferencesDataStore(name = "valopedia_settings")

class SettingsStore(private val context: Context) {
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val dynamicColorKey = booleanPreferencesKey("dynamic_color")
    private val spoilerFreeKey = booleanPreferencesKey("spoiler_free")

    val settings: Flow<AppSettings> = context.valopediaPrefs.data.map { prefs ->
        val mode = prefs[themeModeKey]?.let { stored ->
            runCatching { ThemeMode.valueOf(stored) }.getOrNull()
        } ?: ThemeMode.LIGHT
        AppSettings(
            themeMode = mode,
            dynamicColor = prefs[dynamicColorKey] ?: false,
            spoilerFree = prefs[spoilerFreeKey] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.valopediaPrefs.edit { it[themeModeKey] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.valopediaPrefs.edit { it[dynamicColorKey] = enabled }
    }

    suspend fun setSpoilerFree(enabled: Boolean) {
        context.valopediaPrefs.edit { it[spoilerFreeKey] = enabled }
    }
}
