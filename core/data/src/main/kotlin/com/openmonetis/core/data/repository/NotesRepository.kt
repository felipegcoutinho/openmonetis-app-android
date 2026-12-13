package com.openmonetis.core.data.repository

import com.openmonetis.core.data.preferences.AppPreferencesStore
import com.openmonetis.core.data.security.TokenStore
import com.openmonetis.core.database.CachedSnapshotEntity
import com.openmonetis.core.database.OpenMonetisDatabase
import com.openmonetis.core.model.AppError
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.NoteDraftPayload
import com.openmonetis.core.model.NoteItem
import com.openmonetis.core.model.NotesPage
import com.openmonetis.core.network.OpenMonetisApiClient
import com.openmonetis.core.network.OpenMonetisJson
import com.openmonetis.core.network.createNote
import com.openmonetis.core.network.deleteNote
import com.openmonetis.core.network.fetchNotes
import com.openmonetis.core.network.replaceNote
import com.openmonetis.core.network.setNoteArchived
import com.openmonetis.core.network.setNoteChecklistItemCompletion
import com.openmonetis.core.network.setNoteTaskCompletion
import kotlinx.coroutines.flow.first

class NotesRepository(
    private val apiClient: OpenMonetisApiClient,
    private val tokenStore: TokenStore,
    private val preferencesStore: AppPreferencesStore,
    private val database: OpenMonetisDatabase,
) {
    private val cacheDao get() = database.cachedSnapshotDao()

    private suspend fun credentials(): Pair<String, String>? {
        val baseUrl = preferencesStore.state.first().instanceConfig?.baseUrl ?: return null
        val token = tokenStore.readSessionToken() ?: return null
        return baseUrl to token
    }

    suspend fun readCachedNotes(status: String): NotesPage? {
        val entity = cacheDao.findByKey("notes:$status") ?: return null
        return runCatching { OpenMonetisJson.decodeFromString<NotesPage>(entity.payloadJson) }.getOrNull()
    }

    suspend fun refreshNotes(
        status: String = "active",
        kind: String? = null,
        query: String? = null,
    ): CachedLoadResult<NotesPage> {
        val (baseUrl, token) = credentials()
            ?: return CachedLoadResult(null, fromCache = false, error = AppError.Unauthorized())

        val isDefault = kind.isNullOrBlank() && query.isNullOrBlank()
        return when (val result = apiClient.fetchNotes(baseUrl, token, status = status, kind = kind, query = query)) {
            is AppResult.Success -> {
                if (isDefault) {
                    val encoded = runCatching { OpenMonetisJson.encodeToString(result.data) }.getOrNull()
                    if (encoded != null) {
                        cacheDao.upsert(
                            CachedSnapshotEntity(
                                cacheKey = "notes:$status",
                                payloadJson = encoded,
                                updatedAtEpochMs = System.currentTimeMillis(),
                            ),
                        )
                    }
                }
                CachedLoadResult(data = result.data, fromCache = false, error = null)
            }

            is AppResult.Failure -> {
                val cached = if (isDefault) readCachedNotes(status) else null
                CachedLoadResult(data = cached, fromCache = cached != null, error = result.error)
            }
        }
    }

    suspend fun createNote(draft: NoteDraftPayload): AppResult<NoteItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.createNote(baseUrl, token, draft)
    }

    suspend fun replaceNote(
        noteId: String,
        expectedVersion: Int,
        draft: NoteDraftPayload,
    ): AppResult<NoteItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.replaceNote(baseUrl, token, noteId, expectedVersion, draft)
    }

    suspend fun toggleTaskCompletion(noteId: String, isCompleted: Boolean): AppResult<NoteItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.setNoteTaskCompletion(baseUrl, token, noteId, isCompleted)
    }

    suspend fun toggleChecklistItem(
        noteId: String,
        itemId: String,
        isCompleted: Boolean,
    ): AppResult<NoteItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.setNoteChecklistItemCompletion(baseUrl, token, noteId, itemId, isCompleted)
    }

    suspend fun setArchived(noteId: String, isArchived: Boolean): AppResult<NoteItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.setNoteArchived(baseUrl, token, noteId, isArchived)
    }

    suspend fun deleteNote(noteId: String, expectedVersion: Int): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.deleteNote(baseUrl, token, noteId, expectedVersion)
    }
}
