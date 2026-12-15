package com.openmonetis.core.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.openmonetis.core.model.AppLockSettings
import com.openmonetis.core.model.AppLockTimeout
import com.openmonetis.core.model.AuthSession
import com.openmonetis.core.model.InstanceConfig
import com.openmonetis.core.model.ThemeMode
import com.openmonetis.core.network.OpenMonetisJson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.openMonetisDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "openmonetis_preferences",
)

data class StoredAppState(
    val instanceConfig: InstanceConfig? = null,
    val cachedSession: AuthSession? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val amoledBlack: Boolean = false,
    val lockSettings: AppLockSettings = AppLockSettings(),
)

class AppPreferencesStore(context: Context) {
    private val dataStore = context.applicationContext.openMonetisDataStore

    val state: Flow<StoredAppState> = dataStore.data.map { prefs ->
        val instanceConfig = prefs[KEY_INSTANCE_CONFIG]?.let { raw ->
            runCatching { OpenMonetisJson.decodeFromString<InstanceConfig>(raw) }.getOrNull()
        }
        val cachedSession = prefs[KEY_CACHED_SESSION]?.let { raw ->
            runCatching { OpenMonetisJson.decodeFromString<AuthSession>(raw) }.getOrNull()
        }
        val themeMode = prefs[KEY_THEME_MODE]
            ?.let { raw -> runCatching { ThemeMode.valueOf(raw) }.getOrNull() }
            ?: ThemeMode.SYSTEM
        val lockEnabled = prefs[KEY_LOCK_ENABLED] ?: false
        val lockTimeout = prefs[KEY_LOCK_TIMEOUT]
            ?.let { raw -> runCatching { AppLockTimeout.valueOf(raw) }.getOrNull() }
            ?: AppLockTimeout.IMMEDIATE

        StoredAppState(
            instanceConfig = instanceConfig,
            cachedSession = cachedSession,
            themeMode = themeMode,
            amoledBlack = prefs[KEY_AMOLED_BLACK] ?: false,
            lockSettings = AppLockSettings(enabled = lockEnabled, timeout = lockTimeout),
        )
    }

    suspend fun saveInstanceConfig(config: InstanceConfig) {
        dataStore.edit { prefs ->
            prefs[KEY_INSTANCE_CONFIG] = OpenMonetisJson.encodeToString(config)
        }
    }

    suspend fun saveCachedSession(session: AuthSession) {
        dataStore.edit { prefs ->
            prefs[KEY_CACHED_SESSION] = OpenMonetisJson.encodeToString(session)
        }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = themeMode.name
        }
    }

    suspend fun setAmoledBlack(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_AMOLED_BLACK] = enabled
        }
    }

    suspend fun setAppLockSettings(settings: AppLockSettings) {
        dataStore.edit { prefs ->
            prefs[KEY_LOCK_ENABLED] = settings.enabled
            prefs[KEY_LOCK_TIMEOUT] = settings.timeout.name
        }
    }

    suspend fun clearSessionPreservingInstance() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_CACHED_SESSION)
        }
    }

    suspend fun clearInstanceAndSession() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_INSTANCE_CONFIG)
            prefs.remove(KEY_CACHED_SESSION)
            prefs[KEY_LOCK_ENABLED] = false
        }
    }

    private companion object {
        val KEY_INSTANCE_CONFIG = stringPreferencesKey("instance_config_json")
        val KEY_CACHED_SESSION = stringPreferencesKey("cached_session_json")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val KEY_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val KEY_LOCK_TIMEOUT = stringPreferencesKey("app_lock_timeout")
    }
}
