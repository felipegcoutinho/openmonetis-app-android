package com.openmonetis.feature.companion

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.preferences.CompanionSettingsState
import com.openmonetis.core.data.repository.CompanionRepository
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.BankNotificationParser
import com.openmonetis.core.model.CompanionCaptureRecord
import com.openmonetis.core.model.CompanionInboxPayload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant

data class CompanionSettingsUiState(
    val settings: CompanionSettingsState = CompanionSettingsState(),
    val isListenerGranted: Boolean = false,
    val pendingCount: Int = 0,
    val sentCount: Int = 0,
    val recentCaptures: List<CompanionCaptureRecord> = emptyList(),
    val searchQuery: String = "",
    val isBusy: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
)

class CompanionSettingsViewModel(
    private val context: Context,
    private val companionRepository: CompanionRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CompanionSettingsUiState(
            isListenerGranted = CompanionAccessHelper.isNotificationListenerEnabled(context),
        ),
    )
    val uiState: StateFlow<CompanionSettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                companionRepository.settings,
                companionRepository.pendingCount,
                companionRepository.sentCount,
                companionRepository.recentCaptures,
            ) { settings, pending, sent, recent ->
                Triple(settings, pending to sent, recent)
            }.collect { (settings, counts, recent) ->
                _uiState.update {
                    it.copy(
                        settings = settings,
                        pendingCount = counts.first,
                        sentCount = counts.second,
                        recentCaptures = recent,
                    )
                }
            }
        }
    }

    fun refreshPermissionState() {
        _uiState.update {
            it.copy(isListenerGranted = CompanionAccessHelper.isNotificationListenerEnabled(context))
        }
    }

    fun onToggleCapture(enabled: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
            when (val result = companionRepository.setCaptureEnabled(enabled)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = if (enabled) {
                                "Credencial do Companion configurada."
                            } else {
                                "Captura automática pausada."
                            },
                        )
                    }
                    if (enabled) CompanionSyncWorker.enqueue(context)
                }

                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun onToggleLocalAlert(enabled: Boolean) {
        viewModelScope.launch {
            companionRepository.setLocalAlertEnabled(enabled)
        }
    }

    fun onToggleMonitoredApp(packageName: String, enabled: Boolean) {
        viewModelScope.launch {
            companionRepository.toggleMonitoredPackage(packageName, enabled)
        }
    }

    fun onSearchQueryChanged(value: String) {
        _uiState.update { it.copy(searchQuery = value) }
    }

    fun onVerifyCredential() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
            when (val result = companionRepository.verifyStoredDeviceToken()) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = if (result.data.valid) {
                                "Credencial Companion ativa."
                            } else {
                                "Credencial expirada. Gere uma nova."
                            },
                        )
                    }
                }

                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun onRegenerateCredential() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
            when (val result = companionRepository.ensureDeviceTokenProvisioned(forceRecreate = true)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = "Nova credencial provisionada automaticamente.",
                        )
                    }
                    CompanionSyncWorker.enqueue(context)
                }

                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun onSyncNow() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
            val outcome = companionRepository.syncPendingCaptures()
            _uiState.update {
                it.copy(
                    isBusy = false,
                    feedbackMessage = when {
                        outcome.tokenInvalidated -> null
                        outcome.sentCount > 0 -> "${outcome.sentCount} captura(s) enviada(s) ao Inbox."
                        outcome.failedCount > 0 -> "Falha ao enviar ${outcome.failedCount} captura(s)."
                        else -> "Fila em dia."
                    },
                    errorMessage = if (outcome.tokenInvalidated) {
                        "Credencial do Companion revogada ou expirada. Toque em renovar."
                    } else {
                        null
                    },
                )
            }
        }
    }

    /**
     * Enqueues a realistic test bank notification so the user can verify the full
     * Room -> CompanionSyncWorker -> POST /api/inbox -> Inbox tab flow in 1 tap.
     */
    fun onSendTestCapture() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
            when (val provisioned = companionRepository.ensureDeviceTokenProvisioned()) {
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = UserMessageMapper.mapAppError(provisioned.error),
                        )
                    }
                    return@launch
                }

                is AppResult.Success -> Unit
            }

            val nowMs = System.currentTimeMillis()
            val sampleText = "Compra de R$ 29,90 aprovada em Cafeteria Teste (Android Companion)"
            val parsed = BankNotificationParser.parse(
                packageName = "com.nu.production",
                title = "Compra aprovada",
                text = sampleText,
                timestampEpochMs = nowMs,
            )
            val payload = CompanionInboxPayload(
                sourceApp = "com.nu.production",
                sourceAppName = "Nubank",
                originalTitle = "Compra aprovada",
                originalText = sampleText,
                notificationTimestamp = Instant.ofEpochMilli(nowMs).toString(),
                timestampFormatVersion = 2,
                parsedName = parsed?.parsedName ?: "Cafeteria Teste",
                parsedAmount = parsed?.parsedAmount ?: 29.90,
                clientId = "and_test_$nowMs",
            )
            companionRepository.enqueueCapture(payload)
            val outcome = companionRepository.syncPendingCaptures()
            _uiState.update {
                it.copy(
                    isBusy = false,
                    feedbackMessage = if (outcome.sentCount > 0) {
                        "Captura de teste enviada! Veja na aba Inbox."
                    } else {
                        "Captura salva na fila para envio."
                    },
                )
            }
        }
    }
}
