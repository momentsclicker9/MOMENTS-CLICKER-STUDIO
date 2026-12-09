package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "studio_theme_prefs")

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark (AMOLED)");

    companion object {
        fun fromRaw(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

class ThemePreferences(private val context: Context) {
    private val themeKey = stringPreferencesKey("app_theme_mode")

    val themeMode: Flow<AppThemeMode> = context.applicationContext.themeDataStore.data.map { prefs ->
        AppThemeMode.fromRaw(prefs[themeKey])
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.applicationContext.themeDataStore.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }
}
