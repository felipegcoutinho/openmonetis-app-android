package com.openmonetis.android

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openmonetis.core.data.repository.AppSessionSnapshot
import com.openmonetis.core.data.repository.AuthRepository
import com.openmonetis.core.data.security.AppLockController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class AppRootUiState(
    val isReady: Boolean = false,
    val snapshot: AppSessionSnapshot = AppSessionSnapshot(),
    val isBiometricLocked: Boolean = false,
)

class AppRootViewModel(
    private val authRepository: AuthRepository,
    private val appLockController: AppLockController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppRootUiState())
    val uiState: StateFlow<AppRootUiState> = _uiState.asStateFlow()

    private var lockInitialized = false

    init {
        viewModelScope.launch {
            combine(
                authRepository.sessionSnapshot,
                appLockController.isLocked,
            ) { snapshot, isLocked ->
                if (!lockInitialized) {
                    lockInitialized = true
                    appLockController.onSessionInitialized(
                        lockSettings = snapshot.lockSettings,
                        hasActiveSession = snapshot.isAuthenticated,
                    )
                }
                AppRootUiState(
                    isReady = true,
                    snapshot = snapshot,
                    isBiometricLocked = snapshot.isAuthenticated && appLockController.isLocked.value,
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun onBiometricUnlocked() {
        appLockController.markUnlocked()
    }

    fun onSignOutFromLock() {
        viewModelScope.launch {
            authRepository.signOut(keepInstanceUrl = true)
        }
    }
}
