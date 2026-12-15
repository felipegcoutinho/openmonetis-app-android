package com.openmonetis.feature.auth.signin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.repository.AuthRepository
import com.openmonetis.core.model.AppLockSettings
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.InstanceConfig
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SignInUiState(
    val instanceConfig: InstanceConfig? = null,
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val sessionExpiredNotice: Boolean = false,
    val showBiometricOffer: Boolean = false,
)

sealed interface SignInEvent {
    data object Authenticated : SignInEvent
    data object InstanceCleared : SignInEvent
}

class SignInViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignInUiState())
    val uiState: StateFlow<SignInUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<SignInEvent>()
    val events: SharedFlow<SignInEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            authRepository.sessionSnapshot.collect { snapshot ->
                _uiState.update { it.copy(instanceConfig = snapshot.instanceConfig) }
            }
        }
    }

    fun setSessionExpiredNotice(expired: Boolean) {
        if (expired) {
            _uiState.update { it.copy(sessionExpiredNotice = true) }
        }
    }

    fun onEmailChanged(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null) }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun onSignInClicked(canOfferBiometricLock: Boolean) {
        val state = _uiState.value
        val email = state.email.trim()
        val password = state.password

        if (email.isEmpty() || !email.contains('@')) {
            _uiState.update { it.copy(errorMessage = "Informe um endereço de e-mail válido.") }
            return
        }
        if (password.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Informe sua senha para entrar.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = authRepository.signInWithEmail(email, password)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            password = "",
                            sessionExpiredNotice = false,
                            showBiometricOffer = canOfferBiometricLock,
                        )
                    }
                    if (!canOfferBiometricLock) {
                        _events.emit(SignInEvent.Authenticated)
                    }
                }

                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = UserMessageMapper.mapSignInError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun onBiometricLockConfirmed() {
        viewModelScope.launch {
            authRepository.setAppLockSettings(AppLockSettings(enabled = true))
            _uiState.update { it.copy(showBiometricOffer = false) }
            _events.emit(SignInEvent.Authenticated)
        }
    }

    fun onBiometricOfferDismissed() {
        viewModelScope.launch {
            _uiState.update { it.copy(showBiometricOffer = false) }
            _events.emit(SignInEvent.Authenticated)
        }
    }

    fun onChangeServerClicked() {
        viewModelScope.launch {
            authRepository.clearInstanceConfig()
            _events.emit(SignInEvent.InstanceCleared)
        }
    }
}
