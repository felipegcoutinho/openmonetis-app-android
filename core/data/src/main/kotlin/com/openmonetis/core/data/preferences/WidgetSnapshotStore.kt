package com.openmonetis.core.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.openmonetis.core.model.WidgetSnapshot
import com.openmonetis.core.network.OpenMonetisJson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.widgetSnapshotDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "openmonetis_widget_snapshot",
)

class WidgetSnapshotStore(context: Context) {
    private val dataStore = context.applicationContext.widgetSnapshotDataStore

    val snapshot: Flow<WidgetSnapshot?> = dataStore.data.map { prefs ->
        prefs[KEY_SNAPSHOT_JSON]?.let { raw ->
            runCatching { OpenMonetisJson.decodeFromString<WidgetSnapshot>(raw) }.getOrNull()
        }
    }

    suspend fun readSnapshot(): WidgetSnapshot? = snapshot.first()

    suspend fun saveSnapshot(snapshot: WidgetSnapshot) {
        dataStore.edit { prefs ->
            prefs[KEY_SNAPSHOT_JSON] = OpenMonetisJson.encodeToString(snapshot)
        }
    }

    suspend fun updateHideValues(hideValues: Boolean) {
        val current = readSnapshot() ?: return
        saveSnapshot(current.copy(hideValues = hideValues))
    }

    suspend fun updateInboxCount(pendingCount: Int) {
        val current = readSnapshot() ?: return
        saveSnapshot(current.copy(inboxPendingCount = pendingCount))
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private companion object {
        val KEY_SNAPSHOT_JSON = stringPreferencesKey("widget_snapshot_json")
    }
}
