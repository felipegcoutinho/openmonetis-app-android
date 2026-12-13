package com.openmonetis.core.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.openmonetis.core.model.DeviceTokenInfo
import com.openmonetis.core.model.KnownBrazilianBankApps
import com.openmonetis.core.network.OpenMonetisJson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.companionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "openmonetis_companion_prefs",
)

data class CompanionSettingsState(
    val captureEnabled: Boolean = false,
    val localAlertEnabled: Boolean = true,
    val monitoredPackages: Set<String> = KnownBrazilianBankApps.defaultEnabledPackages,
    val deviceTokenInfo: DeviceTokenInfo? = null,
    val tokenInvalidated: Boolean = false,
)

class CompanionPreferencesStore(context: Context) {
    private val dataStore = context.applicationContext.companionDataStore

    val state: Flow<CompanionSettingsState> = dataStore.data.map { prefs ->
        val tokenInfo = prefs[KEY_DEVICE_TOKEN_INFO]?.let { raw ->
            runCatching { OpenMonetisJson.decodeFromString<DeviceTokenInfo>(raw) }.getOrNull()
        }
        CompanionSettingsState(
            captureEnabled = prefs[KEY_CAPTURE_ENABLED] ?: false,
            localAlertEnabled = prefs[KEY_LOCAL_ALERT_ENABLED] ?: true,
            monitoredPackages = prefs[KEY_MONITORED_PACKAGES]
                ?: KnownBrazilianBankApps.defaultEnabledPackages,
            deviceTokenInfo = tokenInfo,
            tokenInvalidated = prefs[KEY_TOKEN_INVALIDATED] ?: false,
        )
    }

    suspend fun setCaptureEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_CAPTURE_ENABLED] = enabled }
    }

    suspend fun setLocalAlertEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_LOCAL_ALERT_ENABLED] = enabled }
    }

    suspend fun setMonitoredPackages(packages: Set<String>) {
        dataStore.edit { it[KEY_MONITORED_PACKAGES] = packages }
    }

    suspend fun saveDeviceTokenInfo(info: DeviceTokenInfo) {
        dataStore.edit { prefs ->
            prefs[KEY_DEVICE_TOKEN_INFO] = OpenMonetisJson.encodeToString(info)
            prefs[KEY_TOKEN_INVALIDATED] = false
        }
    }

    suspend fun markTokenInvalidated(invalidated: Boolean) {
        dataStore.edit { it[KEY_TOKEN_INVALIDATED] = invalidated }
    }

    suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }

    private companion object {
        val KEY_CAPTURE_ENABLED = booleanPreferencesKey("companion_capture_enabled")
        val KEY_LOCAL_ALERT_ENABLED = booleanPreferencesKey("companion_local_alert_enabled")
        val KEY_MONITORED_PACKAGES = stringSetPreferencesKey("companion_monitored_packages")
        val KEY_DEVICE_TOKEN_INFO = stringPreferencesKey("companion_device_token_info")
        val KEY_TOKEN_INVALIDATED = booleanPreferencesKey("companion_token_invalidated")
    }
}
