package com.example.data.firebase

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "pencraft_settings")

data class UserUiSettings(
    val language: AppLanguage = AppLanguage.AR,
    val darkTheme: Boolean = false,
    val useDyslexiaFont: Boolean = false,
    val highContrast: Boolean = false,
    val activeLocalAccountId: String = "local_user"
)

class SettingsPreferences(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("app_language")
    private val keyDarkTheme = booleanPreferencesKey("dark_theme")
    private val keyDyslexiaFont = booleanPreferencesKey("dyslexia_font")
    private val keyHighContrast = booleanPreferencesKey("high_contrast")
    private val keyActiveLocalAccountId = stringPreferencesKey("active_local_account_id")

    val settingsFlow: Flow<UserUiSettings> = context.settingsDataStore.data.map { prefs ->
        val lang = if (prefs[keyLanguage] == AppLanguage.EN.name) AppLanguage.EN else AppLanguage.AR
        UserUiSettings(
            language = lang,
            darkTheme = prefs[keyDarkTheme] ?: false,
            useDyslexiaFont = prefs[keyDyslexiaFont] ?: false,
            highContrast = prefs[keyHighContrast] ?: false,
            activeLocalAccountId = prefs[keyActiveLocalAccountId]?.ifBlank { "local_user" } ?: "local_user"
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { it[keyLanguage] = language.name }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.settingsDataStore.edit { it[keyDarkTheme] = enabled }
    }

    suspend fun setDyslexiaFont(enabled: Boolean) {
        context.settingsDataStore.edit { it[keyDyslexiaFont] = enabled }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        context.settingsDataStore.edit { it[keyHighContrast] = enabled }
    }

    suspend fun setActiveLocalAccountId(accountId: String) {
        context.settingsDataStore.edit {
            it[keyActiveLocalAccountId] = accountId.ifBlank { "local_user" }
        }
    }
}
