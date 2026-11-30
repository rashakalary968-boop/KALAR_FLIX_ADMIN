package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AdminSession
import com.example.ui.theme.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kalar_flix_admin_prefs")

class SessionPreferences(private val context: Context) {

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_ID = stringPreferencesKey("user_id")
        val EMAIL = stringPreferencesKey("email")
        val USERNAME = stringPreferencesKey("username")
        val ROLE = stringPreferencesKey("role")
        val IS_ACTIVE = booleanPreferencesKey("is_active")
        val LANGUAGE = stringPreferencesKey("language_code")
        val LAST_ACTIVITY_MS = longPreferencesKey("last_activity_ms")
        val SESSION_TIMEOUT_MIN = longPreferencesKey("session_timeout_min")
    }

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        val code = prefs[Keys.LANGUAGE] ?: AppLanguage.KURDISH_SORANI.code
        AppLanguage.entries.firstOrNull { it.code == code } ?: AppLanguage.KURDISH_SORANI
    }

    val sessionTimeoutMinutesFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[Keys.SESSION_TIMEOUT_MIN] ?: 60L
    }

    suspend fun saveSession(session: AdminSession) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.REFRESH_TOKEN] = session.refreshToken
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.USERNAME] = session.username
            prefs[Keys.ROLE] = session.role
            prefs[Keys.IS_ACTIVE] = session.isActive
            prefs[Keys.LAST_ACTIVITY_MS] = System.currentTimeMillis()
        }
    }

    suspend fun loadSession(): AdminSession? {
        val prefs = context.dataStore.data.first()
        val token = prefs[Keys.ACCESS_TOKEN] ?: return null
        val refresh = prefs[Keys.REFRESH_TOKEN] ?: return null
        val userId = prefs[Keys.USER_ID] ?: return null
        val email = prefs[Keys.EMAIL] ?: ""
        val username = prefs[Keys.USERNAME] ?: email
        val role = prefs[Keys.ROLE] ?: "user"
        val isActive = prefs[Keys.IS_ACTIVE] ?: false
        return AdminSession(
            accessToken = token,
            refreshToken = refresh,
            userId = userId,
            email = email,
            username = username,
            role = role,
            isActive = isActive
        )
    }

    suspend fun updateLastActivity() {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_ACTIVITY_MS] = System.currentTimeMillis()
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun setSessionTimeoutMinutes(minutes: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SESSION_TIMEOUT_MIN] = minutes
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.EMAIL)
            prefs.remove(Keys.USERNAME)
            prefs.remove(Keys.ROLE)
            prefs.remove(Keys.IS_ACTIVE)
            prefs.remove(Keys.LAST_ACTIVITY_MS)
        }
    }
}
