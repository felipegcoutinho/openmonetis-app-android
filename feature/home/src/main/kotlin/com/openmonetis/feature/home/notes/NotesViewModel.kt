package com.openmonetis.feature.home.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.repository.NotesRepository
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.NoteDraftPayload
import com.openmonetis.core.model.NoteItem
import com.openmonetis.core.model.ReplaceChecklistItemPayload
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class NotesStatusFilter(val apiValue: String, val label: String) {
    ACTIVE("active", "Ativas"),
    ARCHIVED("archived", "Arquivadas"),
}

enum class NotesKindFilter(val apiValue: String?, val label: String) {
    ALL(null, "Todas"),
    TASK("task", "Tarefas"),
    CHECKLIST("checklist", "Checklists"),
    TEXT("text", "Texto"),
}

data class NotesUiState(
    val statusFilter: NotesStatusFilter = NotesStatusFilter.ACTIVE,
    val kindFilter: NotesKindFilter = NotesKindFilter.ALL,
    val searchQuery: String = "",
    val items: List<NoteItem> = emptyList(),
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null,
)

class NotesViewModel(
    private val notesRepository: NotesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotesUiState())
    val uiState: StateFlow<NotesUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        loadNotes()
    }

    fun selectStatus(status: NotesStatusFilter) {
        if (_uiState.value.statusFilter == status) return
        _uiState.update { it.copy(statusFilter = status) }
        loadNotes(status = status)
    }

    fun selectKind(kind: NotesKindFilter) {
        if (_uiState.value.kindFilter == kind) return
        _uiState.update { it.copy(kindFilter = kind) }
        loadNotes(kind = kind)
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(320)
            loadNotes()
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    fun loadNotes(
        status: NotesStatusFilter = _uiState.value.statusFilter,
        kind: NotesKindFilter = _uiState.value.kindFilter,
    ) {
        viewModelScope.launch {
            val query = _uiState.value.searchQuery.trim().takeIf { it.isNotEmpty() }
            if (kind == NotesKindFilter.ALL && query == null) {
                val cached = notesRepository.readCachedNotes(status.apiValue)
                if (cached != null) {
                    _uiState.update { it.copy(items = cached.items) }
                }
            }

            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = notesRepository.refreshNotes(
                status = status.apiValue,
                kind = kind.apiValue,
                query = query,
            )
            val error = result.error
            _uiState.update {
                it.copy(
                    items = result.data?.items ?: it.items,
                    isLoading = false,
                    isOffline = result.fromCache && error != null,
                    errorMessage = if (result.data == null && error != null) {
                        UserMessageMapper.mapAppError(error)
                    } else {
                        null
                    },
                )
            }
        }
    }

    fun toggleTaskCompletion(note: NoteItem) {
        if (note.kind != "task") return
        val nextCompleted = !note.isCompleted
        viewModelScope.launch {
            // Optimistic update
            _uiState.update { state ->
                state.copy(
                    items = state.items.map {
                        if (it.id == note.id) it.copy(isCompleted = nextCompleted) else it
                    },
                )
            }
            when (val result = notesRepository.toggleTaskCompletion(note.id, nextCompleted)) {
                is AppResult.Success -> replaceLocalItem(result.data)
                is AppResult.Failure -> {
                    _uiState.update { it.copy(feedbackMessage = UserMessageMapper.mapAppError(result.error)) }
                    loadNotes()
                }
            }
        }
    }

    fun toggleChecklistItem(note: NoteItem, itemId: String, currentCompleted: Boolean) {
        val nextCompleted = !currentCompleted
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    items = state.items.map { n ->
                        if (n.id == note.id) {
                            val updatedItems = n.items.map { item ->
                                if (item.id == itemId) item.copy(isCompleted = nextCompleted) else item
                            }
                            val done = updatedItems.count { it.isCompleted }
                            val total = updatedItems.size
                            n.copy(
                                items = updatedItems,
                                completedItemCount = done,
                                totalItemCount = total,
                                completionPercentage = if (total > 0) (done * 100) / total else 0,
                            )
                        } else {
                            n
                        }
                    },
                )
            }
            when (val result = notesRepository.toggleChecklistItem(note.id, itemId, nextCompleted)) {
                is AppResult.Success -> replaceLocalItem(result.data)
                is AppResult.Failure -> {
                    _uiState.update { it.copy(feedbackMessage = UserMessageMapper.mapAppError(result.error)) }
                    loadNotes()
                }
            }
        }
    }

    fun saveNote(
        editingNote: NoteItem?,
        draft: NoteDraftPayload,
        onSaved: () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val result = if (editingNote == null) {
                notesRepository.createNote(draft)
            } else {
                notesRepository.replaceNote(editingNote.id, editingNote.version, draft)
            }
            when (result) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = if (editingNote == null) "Nota criada." else "Nota atualizada.",
                        )
                    }
                    onSaved()
                    loadNotes()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun setArchived(note: NoteItem, archive: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = notesRepository.setArchived(note.id, archive)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = if (archive) "Nota arquivada." else "Nota restaurada.",
                        )
                    }
                    onDone()
                    loadNotes()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun deleteNote(note: NoteItem, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = notesRepository.deleteNote(note.id, note.version)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = "Nota excluída.",
                        )
                    }
                    onDone()
                    loadNotes()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    private fun replaceLocalItem(updated: NoteItem) {
        _uiState.update { state ->
            state.copy(
                items = state.items.map { if (it.id == updated.id) updated else it },
            )
        }
    }

    companion object {
        fun buildChecklistDraft(
            title: String,
            items: List<Pair<String?, Pair<String, Boolean>>>,
        ): NoteDraftPayload.ChecklistNote = NoteDraftPayload.ChecklistNote(
            title = title.trim(),
            items = items.mapNotNull { (id, textAndDone) ->
                val text = textAndDone.first.trim()
                if (text.isEmpty()) null else ReplaceChecklistItemPayload(
                    id = id,
                    text = text,
                    isCompleted = textAndDone.second,
                )
            },
        )
    }
}
