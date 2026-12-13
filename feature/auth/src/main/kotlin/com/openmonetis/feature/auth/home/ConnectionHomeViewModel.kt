package com.openmonetis.feature.auth.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.repository.AppSessionSnapshot
import com.openmonetis.core.data.repository.AuthRepository
import com.openmonetis.core.data.repository.SessionValidationOutcome
import com.openmonetis.core.data.security.AppLockController
import com.openmonetis.core.model.AppLockSettings
import com.openmonetis.core.model.AppLockTimeout
import com.openmonetis.core.model.SessionValidationStatus
import com.openmonetis.core.model.ThemeMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ConnectionHomeUiState(
    val snapshot: AppSessionSnapshot = AppSessionSnapshot(),
    val validationStatus: SessionValidationStatus = SessionValidationStatus.IDLE,
    val statusDetail: String? = null,
    val isSigningOut: Boolean = false,
)

sealed interface ConnectionHomeEvent {
    data object SessionExpired : ConnectionHomeEvent
    data object SignedOut : ConnectionHomeEvent
}

class ConnectionHomeViewModel(
    private val authRepository: AuthRepository,
    private val appLockController: AppLockController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConnectionHomeUiState())
    val uiState: StateFlow<ConnectionHomeUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ConnectionHomeEvent>()
    val events: SharedFlow<ConnectionHomeEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            authRepository.sessionSnapshot.collect { snapshot ->
                _uiState.update { it.copy(snapshot = snapshot) }
            }
        }
        validateSessionNow()
    }

    fun validateSessionNow() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    validationStatus = SessionValidationStatus.VALIDATING,
                    statusDetail = null,
                )
            }
            when (val outcome = authRepository.validateSession()) {
                is SessionValidationOutcome.Valid -> {
                    _uiState.update {
                        it.copy(
                            validationStatus = SessionValidationStatus.VALID,
                            statusDetail = "Sessão Bearer validada com a instância.",
                        )
                    }
                }

                is SessionValidationOutcome.OfflineOrDegraded -> {
                    _uiState.update {
                        it.copy(
                            validationStatus = SessionValidationStatus.OFFLINE_CACHED,
                            statusDetail = UserMessageMapper.mapAppError(outcome.error),
                        )
                    }
                }

                SessionValidationOutcome.Expired -> {
                    _uiState.update {
                        it.copy(validationStatus = SessionValidationStatus.EXPIRED)
                    }
                    _events.emit(ConnectionHomeEvent.SessionExpired)
                }
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            authRepository.setThemeMode(mode)
        }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val current = _uiState.value.snapshot.lockSettings
            authRepository.setAppLockSettings(current.copy(enabled = enabled))
        }
    }

    fun setBiometricTimeout(timeout: AppLockTimeout) {
        viewModelScope.launch {
            val current = _uiState.value.snapshot.lockSettings
            authRepository.setAppLockSettings(current.copy(timeout = timeout))
        }
    }

    fun triggerLockTestNow() {
        val snapshot = _uiState.value.snapshot
        appLockController.lockNowIfEnabled(snapshot.lockSettings, snapshot.isAuthenticated)
    }

    fun signOut(keepInstanceUrl: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSigningOut = true) }
            authRepository.signOut(keepInstanceUrl = keepInstanceUrl)
            _uiState.update { it.copy(isSigningOut = false) }
            _events.emit(ConnectionHomeEvent.SignedOut)
        }
    }
}
