package com.openmonetis.feature.auth.pairing

import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.repository.AuthRepository
import com.openmonetis.core.model.AppLockSettings
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.PairingQrParseResult
import com.openmonetis.core.model.PairingQrParser
import com.openmonetis.core.model.PairingQrPayload
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QrPairingUiState(
    val detectedPayload: PairingQrPayload? = null,
    val deviceName: String = defaultAndroidDeviceName(),
    val isExchanging: Boolean = false,
    val errorMessage: String? = null,
    val showBiometricOffer: Boolean = false,
)

sealed interface QrPairingEvent {
    data object PairedSuccessfully : QrPairingEvent
}

class QrPairingViewModel(
    private val authRepository: AuthRepository,
    private val allowCleartextDebug: Boolean,
) : ViewModel() {

    private val _uiState = MutableStateFlow(QrPairingUiState())
    val uiState: StateFlow<QrPairingUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<QrPairingEvent>()
    val events: SharedFlow<QrPairingEvent> = _events.asSharedFlow()

    fun onQrCodeScanned(rawValue: String) {
        if (_uiState.value.detectedPayload != null || _uiState.value.isExchanging) return

        when (val parsed = PairingQrParser.parse(rawValue, allowCleartext = allowCleartextDebug)) {
            is PairingQrParseResult.Valid -> {
                _uiState.update {
                    it.copy(
                        detectedPayload = parsed.payload,
                        errorMessage = null,
                    )
                }
            }

            is PairingQrParseResult.Invalid -> {
                _uiState.update {
                    it.copy(errorMessage = UserMessageMapper.mapPairingQrError(parsed.error))
                }
            }
        }
    }

    fun onDeviceNameChanged(value: String) {
        _uiState.update { it.copy(deviceName = value.take(64), errorMessage = null) }
    }

    fun onRescanClicked() {
        _uiState.update {
            it.copy(
                detectedPayload = null,
                errorMessage = null,
                isExchanging = false,
            )
        }
    }

    fun onConfirmPairing(canOfferBiometricLock: Boolean) {
        val payload = _uiState.value.detectedPayload ?: return
        val deviceName = _uiState.value.deviceName.trim().ifEmpty { defaultAndroidDeviceName() }

        viewModelScope.launch {
            _uiState.update { it.copy(isExchanging = true, errorMessage = null) }
            when (val result = authRepository.pairWithQrCode(payload, deviceName)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isExchanging = false,
                            showBiometricOffer = canOfferBiometricLock,
                        )
                    }
                    if (!canOfferBiometricLock) {
                        _events.emit(QrPairingEvent.PairedSuccessfully)
                    }
                }

                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isExchanging = false,
                            errorMessage = UserMessageMapper.mapAppError(result.error),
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
            _events.emit(QrPairingEvent.PairedSuccessfully)
        }
    }

    fun onBiometricOfferDismissed() {
        viewModelScope.launch {
            _uiState.update { it.copy(showBiometricOffer = false) }
            _events.emit(QrPairingEvent.PairedSuccessfully)
        }
    }
}

private fun defaultAndroidDeviceName(): String {
    val manufacturer = Build.MANUFACTURER.orEmpty().trim()
    val model = Build.MODEL.orEmpty().trim()
    val combined = when {
        model.isEmpty() -> "Android"
        manufacturer.isEmpty() -> model
        model.startsWith(manufacturer, ignoreCase = true) -> model
        else -> "${manufacturer.replaceFirstChar { it.uppercase() }} $model"
    }
    return combined.take(48)
}
