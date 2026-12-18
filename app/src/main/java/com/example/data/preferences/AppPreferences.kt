package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppLanguage { EN, AM }

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "covenant_prefs")

class AppPreferences(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
    }

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        when (prefs[Keys.LANGUAGE]) {
            AppLanguage.AM.name -> AppLanguage.AM
            else -> AppLanguage.EN
        }
    }

    val activeUserIdFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_USER_ID]
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun toggleLanguage() {
        context.dataStore.edit { prefs ->
            val current = if (prefs[Keys.LANGUAGE] == AppLanguage.AM.name) AppLanguage.AM else AppLanguage.EN
            prefs[Keys.LANGUAGE] = if (current == AppLanguage.EN) AppLanguage.AM.name else AppLanguage.EN.name
        }
    }

    suspend fun setActiveUserId(userId: String?) {
        context.dataStore.edit { prefs ->
            if (userId == null) prefs.remove(Keys.ACTIVE_USER_ID)
            else prefs[Keys.ACTIVE_USER_ID] = userId
        }
    }
}
