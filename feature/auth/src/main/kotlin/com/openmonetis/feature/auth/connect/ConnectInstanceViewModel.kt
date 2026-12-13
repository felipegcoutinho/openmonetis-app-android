package com.openmonetis.feature.auth.connect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.repository.AuthRepository
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.InstanceConfig
import com.openmonetis.core.model.ServerUrlNormalizer
import com.openmonetis.core.model.UrlNormalizationResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ConnectInstanceUiState(
    val urlInput: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val allowCleartextDebug: Boolean = false,
)

sealed interface ConnectInstanceEvent {
    data class InstanceConnected(val config: InstanceConfig) : ConnectInstanceEvent
}

class ConnectInstanceViewModel(
    private val authRepository: AuthRepository,
    private val allowCleartextDebug: Boolean,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ConnectInstanceUiState(allowCleartextDebug = allowCleartextDebug),
    )
    val uiState: StateFlow<ConnectInstanceUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ConnectInstanceEvent>()
    val events: SharedFlow<ConnectInstanceEvent> = _events.asSharedFlow()

    fun preloadUrl(url: String) {
        if (_uiState.value.urlInput.isBlank() && url.isNotBlank()) {
            _uiState.update { it.copy(urlInput = url) }
        }
    }

    fun onUrlChanged(value: String) {
        _uiState.update { it.copy(urlInput = value, errorMessage = null) }
    }

    fun onConnectClicked() {
        val rawUrl = _uiState.value.urlInput
        when (val normalized = ServerUrlNormalizer.normalize(rawUrl, allowCleartextDebug)) {
            is UrlNormalizationResult.Invalid -> {
                _uiState.update {
                    it.copy(errorMessage = UserMessageMapper.mapUrlValidationError(normalized.error))
                }
                return
            }

            is UrlNormalizationResult.Valid -> {
                _uiState.update { it.copy(urlInput = normalized.normalizedUrl) }
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = authRepository.connectInstance(rawUrl, allowCleartextDebug)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    _events.emit(ConnectInstanceEvent.InstanceConnected(result.data))
                }

                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }
}
