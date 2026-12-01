package com.hsa.quizletoffline.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "quizlet_offline_session")

data class AuthUser(
    val username: String,
    val displayName: String
)

data class SessionState(
    val isLoggedIn: Boolean = false,
    val username: String = "",
    val displayName: String = "",
    val rememberMe: Boolean = false,
    val isDarkMode: Boolean = true,
    val useUkAccent: Boolean = false,
    val slowTtsRate: Boolean = false
)

class SessionManager(private val context: Context) {

    companion object {
        private val KEY_USERNAME = stringPreferencesKey("username")
        private val KEY_DISPLAY_NAME = stringPreferencesKey("display_name")
        private val KEY_REMEMBER_ME = booleanPreferencesKey("remember_me")
        private val KEY_DARK_MODE = booleanPreferencesKey("dark_mode")
        private val KEY_UK_ACCENT = booleanPreferencesKey("uk_accent")
        private val KEY_SLOW_TTS = booleanPreferencesKey("slow_tts")

        /**
         * Strictly whitelisted private 2-account credentials (case-sensitive).
         * No public registration is permitted.
         */
        private val ALLOWED_ACCOUNTS: Map<Pair<String, String>, String> = mapOf(
            ("PhamVinh2304" to "ducvinhduchanh") to "Phạm Vinh",
            ("PhamHanh2304" to "ducvinhduchanh") to "Phạm Hạnh"
        )

        fun authenticate(username: String, password: String): AuthUser? {
            val displayName = ALLOWED_ACCOUNTS[username to password] ?: return null
            return AuthUser(username = username, displayName = displayName)
        }
    }

    val sessionFlow: Flow<SessionState> = context.dataStore.data.map { prefs ->
        val remember = prefs[KEY_REMEMBER_ME] ?: false
        val savedUser = prefs[KEY_USERNAME].orEmpty()
        val savedDisplay = prefs[KEY_DISPLAY_NAME].orEmpty()
        SessionState(
            isLoggedIn = remember && savedUser.isNotBlank(),
            username = if (remember) savedUser else "",
            displayName = if (remember) savedDisplay else "",
            rememberMe = remember,
            isDarkMode = prefs[KEY_DARK_MODE] ?: true,
            useUkAccent = prefs[KEY_UK_ACCENT] ?: false,
            slowTtsRate = prefs[KEY_SLOW_TTS] ?: false
        )
    }

    suspend fun saveLogin(user: AuthUser, rememberMe: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_REMEMBER_ME] = rememberMe
            if (rememberMe) {
                prefs[KEY_USERNAME] = user.username
                prefs[KEY_DISPLAY_NAME] = user.displayName
            } else {
                prefs.remove(KEY_USERNAME)
                prefs.remove(KEY_DISPLAY_NAME)
            }
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs[KEY_REMEMBER_ME] = false
            prefs.remove(KEY_USERNAME)
            prefs.remove(KEY_DISPLAY_NAME)
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DARK_MODE] = enabled
        }
    }

    suspend fun setTtsSettings(useUkAccent: Boolean, slowRate: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_UK_ACCENT] = useUkAccent
            prefs[KEY_SLOW_TTS] = slowRate
        }
    }
}
