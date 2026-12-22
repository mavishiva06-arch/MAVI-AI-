package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.maviDataStore by preferencesDataStore(name = "mavi_preferences")

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val CURRENT_USER_ID = stringPreferencesKey("current_user_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
    }

    val currentUserId: Flow<String?> = context.maviDataStore.data.map { prefs ->
        prefs[Keys.CURRENT_USER_ID]
    }

    val themeMode: Flow<ThemeMode> = context.maviDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE]
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.DARK
    }

    val preferredLanguage: Flow<AppLanguage> = context.maviDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.PREFERRED_LANGUAGE] ?: AppLanguage.AUTO.code)
    }

    suspend fun setCurrentUserId(userId: String?) {
        context.maviDataStore.edit { prefs ->
            if (userId == null) {
                prefs.remove(Keys.CURRENT_USER_ID)
            } else {
                prefs[Keys.CURRENT_USER_ID] = userId
            }
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.maviDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setPreferredLanguage(language: AppLanguage) {
        context.maviDataStore.edit { prefs ->
            prefs[Keys.PREFERRED_LANGUAGE] = language.code
        }
    }
}
