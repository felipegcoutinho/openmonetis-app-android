package com.openmonetis.feature.auth.connect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.repository.AuthRepository
import com.openmonetis.core.model.AppError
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
    val cfAccessExpanded: Boolean = false,
    val cfClientIdInput: String = "",
    val cfClientSecretInput: String = "",
    val cfSecretVisible: Boolean = false,
    val cfAccessConfigured: Boolean = false,
)

sealed interface ConnectInstanceEvent {
    data class InstanceConnected(val config: InstanceConfig) : ConnectInstanceEvent
    data object ReadyForQrScanner : ConnectInstanceEvent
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

    init {
        viewModelScope.launch {
            val existing = authRepository.readCloudflareAccessCredentials()
            if (existing != null && existing.isComplete) {
                _uiState.update {
                    it.copy(
                        cfClientIdInput = existing.normalizedClientId,
                        cfClientSecretInput = existing.normalizedClientSecret,
                        cfAccessConfigured = true,
                    )
                }
            }
        }
    }

    fun preloadUrl(url: String) {
        if (_uiState.value.urlInput.isBlank() && url.isNotBlank()) {
            _uiState.update { it.copy(urlInput = url) }
        }
    }

    fun onUrlChanged(value: String) {
        _uiState.update { it.copy(urlInput = value, errorMessage = null) }
    }

    fun onToggleCloudflareAccessSection() {
        _uiState.update { it.copy(cfAccessExpanded = !it.cfAccessExpanded) }
    }

    fun onCloudflareClientIdChanged(value: String) {
        _uiState.update { it.copy(cfClientIdInput = value, errorMessage = null) }
    }

    fun onCloudflareClientSecretChanged(value: String) {
        _uiState.update { it.copy(cfClientSecretInput = value, errorMessage = null) }
    }

    fun onToggleCloudflareSecretVisibility() {
        _uiState.update { it.copy(cfSecretVisible = !it.cfSecretVisible) }
    }

    fun onClearCloudflareAccess() {
        viewModelScope.launch {
            authRepository.clearCloudflareAccessCredentials()
            _uiState.update {
                it.copy(
                    cfClientIdInput = "",
                    cfClientSecretInput = "",
                    cfAccessConfigured = false,
                    errorMessage = null,
                )
            }
        }
    }

    fun onOpenQrScannerClicked() {
        val state = _uiState.value
        val cfId = state.cfClientIdInput.trim()
        val cfSecret = state.cfClientSecretInput.trim()
        if ((cfId.isNotEmpty() && cfSecret.isEmpty()) || (cfId.isEmpty() && cfSecret.isNotEmpty())) {
            _uiState.update {
                it.copy(
                    cfAccessExpanded = true,
                    errorMessage = "Informe tanto o Client ID quanto o Client Secret do Cloudflare Access.",
                )
            }
            return
        }

        val optionalHost = (ServerUrlNormalizer.normalize(state.urlInput, allowCleartextDebug) as? UrlNormalizationResult.Valid)?.host

        viewModelScope.launch {
            if (cfId.isNotEmpty() && cfSecret.isNotEmpty()) {
                authRepository.saveCloudflareAccessCredentials(
                    clientId = cfId,
                    clientSecret = cfSecret,
                    hostOverride = optionalHost,
                )
                _uiState.update { it.copy(cfAccessConfigured = true) }
            } else if (state.cfAccessConfigured) {
                authRepository.clearCloudflareAccessCredentials()
                _uiState.update { it.copy(cfAccessConfigured = false) }
            }
            _events.emit(ConnectInstanceEvent.ReadyForQrScanner)
        }
    }

    fun onConnectClicked() {
        val state = _uiState.value
        val rawUrl = state.urlInput
        val normalizedValid = when (val normalized = ServerUrlNormalizer.normalize(rawUrl, allowCleartextDebug)) {
            is UrlNormalizationResult.Invalid -> {
                _uiState.update {
                    it.copy(errorMessage = UserMessageMapper.mapUrlValidationError(normalized.error))
                }
                return
            }

            is UrlNormalizationResult.Valid -> {
                _uiState.update { it.copy(urlInput = normalized.normalizedUrl) }
                normalized
            }
        }

        val cfId = state.cfClientIdInput.trim()
        val cfSecret = state.cfClientSecretInput.trim()
        if ((cfId.isNotEmpty() && cfSecret.isEmpty()) || (cfId.isEmpty() && cfSecret.isNotEmpty())) {
            _uiState.update {
                it.copy(
                    cfAccessExpanded = true,
                    errorMessage = "Informe tanto o Client ID quanto o Client Secret do Cloudflare Access.",
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            if (cfId.isNotEmpty() && cfSecret.isNotEmpty()) {
                authRepository.saveCloudflareAccessCredentials(
                    clientId = cfId,
                    clientSecret = cfSecret,
                    hostOverride = normalizedValid.host,
                )
                _uiState.update { it.copy(cfAccessConfigured = true) }
            } else if (state.cfAccessConfigured) {
                authRepository.clearCloudflareAccessCredentials()
                _uiState.update { it.copy(cfAccessConfigured = false) }
            }

            when (val result = authRepository.connectInstance(rawUrl, allowCleartextDebug)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    _events.emit(ConnectInstanceEvent.InstanceConnected(result.data))
                }

                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            cfAccessExpanded = it.cfAccessExpanded || result.error is AppError.CloudflareAccessBlocked,
                            errorMessage = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }
}
