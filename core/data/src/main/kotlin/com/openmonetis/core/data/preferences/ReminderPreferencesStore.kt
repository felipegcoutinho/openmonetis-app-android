package com.openmonetis.core.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.openmonetis.core.model.DueDateReminderSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.reminderPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "openmonetis_reminders",
)

class ReminderPreferencesStore(context: Context) {
    private val dataStore = context.applicationContext.reminderPrefsDataStore

    val settings: Flow<DueDateReminderSettings> = dataStore.data.map { prefs ->
        DueDateReminderSettings(
            enabled = prefs[KEY_ENABLED] ?: true,
            daysBefore = (prefs[KEY_DAYS_BEFORE] ?: 2).coerceIn(0, 7),
            lastNotifiedDateIso = prefs[KEY_LAST_NOTIFIED_DATE],
        )
    }

    suspend fun current(): DueDateReminderSettings = settings.first()

    suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_ENABLED] = enabled }
    }

    suspend fun setDaysBefore(daysBefore: Int) {
        dataStore.edit { it[KEY_DAYS_BEFORE] = daysBefore.coerceIn(0, 7) }
    }

    suspend fun markNotifiedOn(dateIso: String) {
        dataStore.edit { it[KEY_LAST_NOTIFIED_DATE] = dateIso }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private companion object {
        val KEY_ENABLED = booleanPreferencesKey("due_reminders_enabled")
        val KEY_DAYS_BEFORE = intPreferencesKey("due_reminders_days_before")
        val KEY_LAST_NOTIFIED_DATE = stringPreferencesKey("due_reminders_last_notified_date")
    }
}
