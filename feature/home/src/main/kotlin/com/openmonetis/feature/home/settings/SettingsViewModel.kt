package com.openmonetis.feature.home.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.preferences.ReminderPreferencesStore
import com.openmonetis.core.data.preferences.WidgetSnapshotStore
import com.openmonetis.core.data.repository.AppSessionSnapshot
import com.openmonetis.core.data.repository.AuthRepository
import com.openmonetis.core.data.repository.CompanionRepository
import com.openmonetis.core.data.repository.FinancialRepository
import com.openmonetis.core.data.repository.SessionValidationOutcome
import com.openmonetis.core.data.repository.SettingsRepository
import com.openmonetis.core.data.security.AppLockController
import com.openmonetis.core.model.AccountItem
import com.openmonetis.core.model.AiDataSharingConfig
import com.openmonetis.core.model.AiProvidersSnapshot
import com.openmonetis.core.model.AppError
import com.openmonetis.core.model.AppLockTimeout
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CardItem
import com.openmonetis.core.model.CreatedDeviceToken
import com.openmonetis.core.model.CreatedMobilePairingCode
import com.openmonetis.core.model.DeviceTokenSummary
import com.openmonetis.core.model.DueDateHolidayItem
import com.openmonetis.core.model.DueDateRuleOptions
import com.openmonetis.core.model.DueDateRulesConfig
import com.openmonetis.core.model.DueDateRulesPreview
import com.openmonetis.core.model.DueDateReminderSettings
import com.openmonetis.core.model.MobilePairedSessionItem
import com.openmonetis.core.model.PasskeySummary
import com.openmonetis.core.model.PersonItem
import com.openmonetis.core.model.SessionValidationStatus
import com.openmonetis.core.model.SettingsSecurityInfo
import com.openmonetis.core.model.ThemeMode
import com.openmonetis.core.model.UpdateUserPreferencesPayload
import com.openmonetis.core.model.UpsertPersonPayload
import com.openmonetis.core.model.UserPreferences
import com.openmonetis.core.model.YearMonthPeriod
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Year

enum class SettingsSection(
    val title: String,
    val description: String,
) {
    PROFILE(
        title = "Perfil",
        description = "Nome, e-mail e formas de entrar",
    ),
    PREFERENCES(
        title = "Preferências",
        description = "Modo, padrões de lançamento e atalho",
    ),
    DUE_DATE_RULES(
        title = "Regras de vencimento",
        description = "Dias úteis, feriados e exceções",
    ),
    SECURITY(
        title = "Segurança",
        description = "Biometria, senha e chaves de acesso",
    ),
    INTEGRATIONS(
        title = "Integrações",
        description = "Companion e sessões pareadas",
    ),
    REMINDERS(
        title = "Lembretes locais",
        description = "Notificações de vencimentos neste aparelho",
    ),
    CHANGELOG(
        title = "Versão e novidades",
        description = "Histórico de atualizações do aplicativo",
    ),
    ACCOUNT_DATA(
        title = "Dados da conta",
        description = "Apagar dados financeiros ou excluir acesso",
    ),
}

data class SettingsUiState(
    val activeSection: SettingsSection? = null,
    val sessionSnapshot: AppSessionSnapshot = AppSessionSnapshot(),
    val sessionValidationStatus: SessionValidationStatus = SessionValidationStatus.IDLE,
    val hideValues: Boolean = false,
    val reminderSettings: DueDateReminderSettings = DueDateReminderSettings(),
    val isSigningOut: Boolean = false,
    val feedbackMessage: String? = null,

    // Profile
    val adminProfile: PersonItem? = null,
    val isLoadingProfile: Boolean = false,
    val profileError: String? = null,
    val isSavingProfile: Boolean = false,

    // Preferences
    val userPreferences: UserPreferences? = null,
    val accounts: List<AccountItem> = emptyList(),
    val cards: List<CardItem> = emptyList(),
    val isLoadingPreferences: Boolean = false,
    val preferencesError: String? = null,
    val isSavingPreferences: Boolean = false,

    // Due Date Rules
    val dueDateRulesSaved: DueDateRulesConfig? = null,
    val dueDateRulesDraft: DueDateRulesConfig? = null,
    val dueDateRuleOptions: DueDateRuleOptions = DueDateRuleOptions(),
    val dueDateHolidaysYear: Int = Year.now().value,
    val dueDateHolidays: List<DueDateHolidayItem> = emptyList(),
    val dueDatePreview: DueDateRulesPreview? = null,
    val dueDatePreviewMatchesDraft: Boolean = false,
    val isLoadingDueDateRules: Boolean = false,
    val dueDateRulesError: String? = null,
    val isPreviewingDueDateRules: Boolean = false,
    val isSavingDueDateRules: Boolean = false,

    // Security
    val securityInfo: SettingsSecurityInfo? = null,
    val passkeys: List<PasskeySummary> = emptyList(),
    val isLoadingSecurity: Boolean = false,
    val securityError: String? = null,
    val isChangingPassword: Boolean = false,
    val isMutatingPasskey: Boolean = false,

    // Integrations
    val pairedSessions: List<MobilePairedSessionItem> = emptyList(),
    val createdPairingCode: CreatedMobilePairingCode? = null,
    val deviceTokens: List<DeviceTokenSummary> = emptyList(),
    val createdDeviceToken: CreatedDeviceToken? = null,
    val aiProviders: AiProvidersSnapshot? = null,
    val aiDataSharing: AiDataSharingConfig? = null,
    val isLoadingIntegrations: Boolean = false,
    val integrationsError: String? = null,
    val isMutatingIntegration: Boolean = false,

    // Account Data
    val isMutatingAccountData: Boolean = false,
)

sealed interface SettingsEvent {
    data object SessionExpired : SettingsEvent
    data object SignedOut : SettingsEvent
}

class SettingsViewModel(
    private val authRepository: AuthRepository,
    private val financialRepository: FinancialRepository,
    private val settingsRepository: SettingsRepository,
    private val companionRepository: CompanionRepository,
    private val appLockController: AppLockController,
    private val reminderPreferencesStore: ReminderPreferencesStore,
    private val widgetSnapshotStore: WidgetSnapshotStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<SettingsEvent>(extraBufferCapacity = 2)
    val events: SharedFlow<SettingsEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            authRepository.sessionSnapshot.collect { snapshot ->
                _uiState.update { it.copy(sessionSnapshot = snapshot) }
            }
        }
        viewModelScope.launch {
            reminderPreferencesStore.settings.collect { settings ->
                _uiState.update { it.copy(reminderSettings = settings) }
            }
        }
        viewModelScope.launch {
            val snapshot = widgetSnapshotStore.readSnapshot()
            if (snapshot != null) {
                _uiState.update { it.copy(hideValues = snapshot.hideValues) }
            }
        }
    }

    fun openSection(section: SettingsSection) {
        _uiState.update { it.copy(activeSection = section) }
        when (section) {
            SettingsSection.PROFILE -> if (_uiState.value.adminProfile == null) loadProfile()
            SettingsSection.PREFERENCES -> if (_uiState.value.userPreferences == null) loadPreferences()
            SettingsSection.DUE_DATE_RULES -> if (_uiState.value.dueDateRulesSaved == null) loadDueDateRules()
            SettingsSection.SECURITY -> if (_uiState.value.securityInfo == null) loadSecurity()
            SettingsSection.INTEGRATIONS -> if (_uiState.value.pairedSessions.isEmpty() && _uiState.value.deviceTokens.isEmpty()) loadIntegrations()
            SettingsSection.REMINDERS,
            SettingsSection.CHANGELOG,
            SettingsSection.ACCOUNT_DATA,
            -> Unit
        }
    }

    fun navigateBackToHub() {
        _uiState.update { it.copy(activeSection = null) }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    private fun handleFailure(error: AppError): String {
        if (error is AppError.Unauthorized) {
            viewModelScope.launch { _events.emit(SettingsEvent.SessionExpired) }
        }
        return UserMessageMapper.mapAppError(error)
    }

    // --- Profile ---

    fun loadProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingProfile = true, profileError = null) }
            coroutineScope {
                val profileDef = async { settingsRepository.fetchAdminProfile() }
                val securityDef = async { settingsRepository.fetchSecurityInfo() }
                val passkeysDef = async { settingsRepository.fetchPasskeys() }

                val profileRes = profileDef.await()
                val securityRes = securityDef.await()
                val passkeysRes = passkeysDef.await()

                _uiState.update { state ->
                    state.copy(
                        isLoadingProfile = false,
                        adminProfile = (profileRes as? AppResult.Success)?.data ?: state.adminProfile,
                        profileError = (profileRes as? AppResult.Failure)?.let { handleFailure(it.error) },
                        securityInfo = (securityRes as? AppResult.Success)?.data ?: state.securityInfo,
                        passkeys = (passkeysRes as? AppResult.Success)?.data ?: state.passkeys,
                    )
                }
            }
        }
    }

    fun saveProfile(name: String, email: String, onSuccess: () -> Unit) {
        val current = _uiState.value.adminProfile ?: return
        val trimmedName = name.trim()
        val trimmedEmail = email.trim()
        if (trimmedName.isEmpty()) {
            _uiState.update { it.copy(feedbackMessage = "Informe seu nome.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingProfile = true) }
            val result = settingsRepository.updateProfile(
                personId = current.id,
                payload = UpsertPersonPayload(
                    name = trimmedName,
                    email = trimmedEmail.takeIf { it.isNotEmpty() },
                    note = current.note,
                ),
            )
            when (result) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSavingProfile = false,
                            adminProfile = result.data,
                            feedbackMessage = "Perfil atualizado.",
                        )
                    }
                    runCatching { authRepository.validateSession() }
                    onSuccess()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSavingProfile = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    // --- Preferences ---

    fun loadPreferences() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPreferences = true, preferencesError = null) }
            val period = YearMonthPeriod.current().apiValue
            val cachedWallet = financialRepository.readCachedWallet(period)
            if (cachedWallet != null) {
                _uiState.update {
                    it.copy(
                        accounts = cachedWallet.accounts,
                        cards = cachedWallet.cards.filter { card -> card.status == "active" },
                    )
                }
            }
            coroutineScope {
                val prefsDef = async { settingsRepository.fetchPreferences() }
                val walletDef = async { financialRepository.refreshWallet(period) }

                val prefsRes = prefsDef.await()
                val walletRes = walletDef.await()

                val refreshedWallet = walletRes.data
                _uiState.update { state ->
                    val prefs = (prefsRes as? AppResult.Success)?.data
                    state.copy(
                        isLoadingPreferences = false,
                        userPreferences = prefs ?: state.userPreferences,
                        hideValues = prefs?.hideValuesOnStart ?: state.hideValues,
                        accounts = refreshedWallet?.accounts ?: state.accounts,
                        cards = refreshedWallet?.cards?.filter { it.status == "active" } ?: state.cards,
                        preferencesError = (prefsRes as? AppResult.Failure)?.let { handleFailure(it.error) },
                    )
                }
            }
        }
    }

    /** Local-only appearance preference; never synced with the API. */
    fun setAmoledBlack(enabled: Boolean) {
        viewModelScope.launch { authRepository.setAmoledBlack(enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            authRepository.setThemeMode(mode)
            val apiTheme = when (mode) {
                ThemeMode.SYSTEM -> "system"
                ThemeMode.LIGHT -> "light"
                ThemeMode.DARK -> "dark"
            }
            val result = settingsRepository.updatePreferences(UpdateUserPreferencesPayload(theme = apiTheme))
            if (result is AppResult.Success) {
                _uiState.update { it.copy(userPreferences = result.data) }
            }
        }
    }

    fun updatePalette(lightPalette: String? = null, darkPalette: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingPreferences = true) }
            val result = settingsRepository.updatePreferences(
                UpdateUserPreferencesPayload(
                    lightPalette = lightPalette,
                    darkPalette = darkPalette,
                ),
            )
            when (result) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSavingPreferences = false,
                            userPreferences = result.data,
                            feedbackMessage = "Paleta sincronizada.",
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSavingPreferences = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    fun savePreferences(payload: UpdateUserPreferencesPayload) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingPreferences = true) }
            val result = settingsRepository.updatePreferences(payload)
            when (result) {
                is AppResult.Success -> {
                    val prefs = result.data
                    _uiState.update {
                        it.copy(
                            isSavingPreferences = false,
                            userPreferences = prefs,
                            hideValues = prefs.hideValuesOnStart,
                            feedbackMessage = "Preferências salvas.",
                        )
                    }
                    financialRepository.syncWidgetHideValues(prefs.hideValuesOnStart)
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSavingPreferences = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    fun resetPreferencesToDefaults() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingPreferences = true) }
            when (val result = settingsRepository.resetPreferences()) {
                is AppResult.Success -> {
                    val prefs = result.data
                    authRepository.setThemeMode(
                        when (prefs.theme) {
                            "light" -> ThemeMode.LIGHT
                            "dark" -> ThemeMode.DARK
                            else -> ThemeMode.SYSTEM
                        },
                    )
                    financialRepository.syncWidgetHideValues(prefs.hideValuesOnStart)
                    _uiState.update {
                        it.copy(
                            isSavingPreferences = false,
                            userPreferences = prefs,
                            hideValues = prefs.hideValuesOnStart,
                            feedbackMessage = "Preferências restauradas para o padrão.",
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSavingPreferences = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    // --- Due Date Rules ---

    fun loadDueDateRules(year: Int = _uiState.value.dueDateHolidaysYear) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDueDateRules = true, dueDateRulesError = null) }
            coroutineScope {
                val rulesDef = async { settingsRepository.fetchDueDateRules() }
                val optionsDef = async { settingsRepository.fetchDueDateRuleOptions() }
                val holidaysDef = async { settingsRepository.fetchDueDateRuleHolidays(year) }

                val rulesRes = rulesDef.await()
                val optionsRes = optionsDef.await()
                val holidaysRes = holidaysDef.await()

                _uiState.update { state ->
                    val rules = (rulesRes as? AppResult.Success)?.data
                    state.copy(
                        isLoadingDueDateRules = false,
                        dueDateRulesSaved = rules ?: state.dueDateRulesSaved,
                        dueDateRulesDraft = rules ?: state.dueDateRulesDraft,
                        dueDateRuleOptions = (optionsRes as? AppResult.Success)?.data ?: state.dueDateRuleOptions,
                        dueDateHolidaysYear = year,
                        dueDateHolidays = (holidaysRes as? AppResult.Success)?.data ?: state.dueDateHolidays,
                        dueDatePreview = null,
                        dueDatePreviewMatchesDraft = false,
                        dueDateRulesError = (rulesRes as? AppResult.Failure)?.let { handleFailure(it.error) },
                    )
                }
            }
        }
    }

    fun updateDueDateRulesDraft(transform: (DueDateRulesConfig) -> DueDateRulesConfig) {
        _uiState.update { state ->
            val current = state.dueDateRulesDraft ?: return@update state
            state.copy(
                dueDateRulesDraft = transform(current),
                dueDatePreviewMatchesDraft = false,
            )
        }
    }

    fun discardDueDateRulesChanges() {
        _uiState.update { state ->
            state.copy(
                dueDateRulesDraft = state.dueDateRulesSaved,
                dueDatePreview = null,
                dueDatePreviewMatchesDraft = false,
            )
        }
    }

    fun previewDueDateRules() {
        val draft = _uiState.value.dueDateRulesDraft ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isPreviewingDueDateRules = true) }
            when (val result = settingsRepository.previewDueDateRules(draft)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isPreviewingDueDateRules = false,
                            dueDatePreview = result.data,
                            dueDatePreviewMatchesDraft = true,
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isPreviewingDueDateRules = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    fun saveDueDateRules() {
        val draft = _uiState.value.dueDateRulesDraft ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingDueDateRules = true) }
            when (val result = settingsRepository.saveDueDateRules(draft)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSavingDueDateRules = false,
                            dueDateRulesSaved = result.data,
                            dueDateRulesDraft = result.data,
                            dueDatePreview = null,
                            dueDatePreviewMatchesDraft = false,
                            feedbackMessage = "Regras de vencimento salvas.",
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSavingDueDateRules = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    // --- Security ---

    fun loadSecurity() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSecurity = true, securityError = null) }
            coroutineScope {
                val secDef = async { settingsRepository.fetchSecurityInfo() }
                val pkDef = async { settingsRepository.fetchPasskeys() }

                val secRes = secDef.await()
                val pkRes = pkDef.await()

                _uiState.update { state ->
                    state.copy(
                        isLoadingSecurity = false,
                        securityInfo = (secRes as? AppResult.Success)?.data ?: state.securityInfo,
                        passkeys = (pkRes as? AppResult.Success)?.data ?: state.passkeys,
                        securityError = (secRes as? AppResult.Failure)?.let { handleFailure(it.error) },
                    )
                }
            }
        }
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isChangingPassword = true) }
            when (val result = settingsRepository.changePassword(currentPassword, newPassword)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isChangingPassword = false,
                            feedbackMessage = "Senha alterada. As outras sessões foram encerradas.",
                        )
                    }
                    onSuccess()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isChangingPassword = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    fun renamePasskey(id: String, name: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingPasskey = true) }
            when (val result = settingsRepository.renamePasskey(id, name)) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isMutatingPasskey = false,
                            passkeys = state.passkeys.map { if (it.id == id) it.copy(name = name.trim()) else it },
                            feedbackMessage = "Chave de acesso renomeada.",
                        )
                    }
                    onSuccess()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isMutatingPasskey = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    fun deletePasskey(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingPasskey = true) }
            when (val result = settingsRepository.deletePasskey(id)) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isMutatingPasskey = false,
                            passkeys = state.passkeys.filterNot { it.id == id },
                            feedbackMessage = "Chave de acesso removida.",
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isMutatingPasskey = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    // --- Integrations ---

    fun loadIntegrations() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingIntegrations = true, integrationsError = null) }
            coroutineScope {
                val sessionsDef = async { settingsRepository.fetchMobilePairedSessions() }
                val tokensDef = async { settingsRepository.fetchDeviceTokens() }

                val sessionsRes = sessionsDef.await()
                val tokensRes = tokensDef.await()

                val firstError = listOf(sessionsRes, tokensRes)
                    .filterIsInstance<AppResult.Failure>()
                    .firstOrNull()
                    ?.let { handleFailure(it.error) }

                _uiState.update { state ->
                    state.copy(
                        isLoadingIntegrations = false,
                        pairedSessions = (sessionsRes as? AppResult.Success)?.data ?: state.pairedSessions,
                        deviceTokens = (tokensRes as? AppResult.Success)?.data ?: state.deviceTokens,
                        integrationsError = if (sessionsRes is AppResult.Failure && tokensRes is AppResult.Failure) firstError else null,
                    )
                }
            }
        }
    }

    fun createMobilePairingCode(deviceName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingIntegration = true) }
            when (val result = settingsRepository.createMobilePairingCode(deviceName)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isMutatingIntegration = false,
                            createdPairingCode = result.data,
                            feedbackMessage = "Código de pareamento gerado.",
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isMutatingIntegration = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    fun dismissCreatedPairingCode() {
        _uiState.update { it.copy(createdPairingCode = null) }
        loadIntegrations()
    }

    fun revokeMobilePairedSession(sessionId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingIntegration = true) }
            when (val result = settingsRepository.revokeMobilePairedSession(sessionId)) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isMutatingIntegration = false,
                            pairedSessions = state.pairedSessions.filterNot { it.id == sessionId },
                            feedbackMessage = "Sessão encerrada.",
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isMutatingIntegration = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    fun createDeviceToken(name: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingIntegration = true) }
            when (val result = settingsRepository.createDeviceToken(name)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isMutatingIntegration = false,
                            createdDeviceToken = result.data,
                            feedbackMessage = "Token de aparelho criado.",
                        )
                    }
                    loadIntegrations()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isMutatingIntegration = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    fun rotateDeviceToken(tokenId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingIntegration = true) }
            when (val result = settingsRepository.rotateDeviceToken(tokenId)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isMutatingIntegration = false,
                            createdDeviceToken = result.data,
                            feedbackMessage = "Token renovado.",
                        )
                    }
                    loadIntegrations()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isMutatingIntegration = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    fun revokeDeviceToken(tokenId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingIntegration = true) }
            when (val result = settingsRepository.revokeDeviceToken(tokenId)) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isMutatingIntegration = false,
                            deviceTokens = state.deviceTokens.filterNot { it.id == tokenId },
                            feedbackMessage = "Acesso do aparelho revogado.",
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isMutatingIntegration = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    fun dismissCreatedDeviceToken() {
        _uiState.update { it.copy(createdDeviceToken = null) }
    }

    fun updateAiProviderModel(provider: String, preferredModel: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingIntegration = true) }
            when (val result = settingsRepository.updateAiProviderModel(provider, preferredModel)) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        val updated = state.aiProviders?.let { snapshot ->
                            snapshot.copy(
                                items = snapshot.items.map {
                                    if (it.provider == provider) result.data else it
                                },
                            )
                        }
                        state.copy(
                            isMutatingIntegration = false,
                            aiProviders = updated,
                            feedbackMessage = "Modelo padrão atualizado.",
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isMutatingIntegration = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    fun disconnectAiProvider(provider: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingIntegration = true) }
            when (val result = settingsRepository.disconnectAiProvider(provider)) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        val updated = state.aiProviders?.let { snapshot ->
                            snapshot.copy(
                                items = snapshot.items.map {
                                    if (it.provider == provider) result.data else it
                                },
                            )
                        }
                        state.copy(
                            isMutatingIntegration = false,
                            aiProviders = updated,
                            feedbackMessage = "Provedor de IA desconectado.",
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isMutatingIntegration = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    fun updateAiDataSharing(scopes: List<String>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingIntegration = true) }
            when (val result = settingsRepository.updateAiDataSharing(scopes)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isMutatingIntegration = false,
                            aiDataSharing = result.data,
                            feedbackMessage = if (result.data.isFull) {
                                "Todos os dados liberados para o assistente."
                            } else {
                                "Permissões de dados salvas."
                            },
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isMutatingIntegration = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    fun updateAiDataRetention(retentionDays: Int?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingIntegration = true) }
            when (val result = settingsRepository.updateAiDataRetention(retentionDays)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isMutatingIntegration = false,
                            aiDataSharing = result.data,
                            feedbackMessage = "Retenção do histórico atualizada.",
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isMutatingIntegration = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    fun deleteAiDataHistory() {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingIntegration = true) }
            when (val result = settingsRepository.deleteAiDataHistory()) {
                is AppResult.Success -> {
                    val deleted = result.data
                    val total = deleted.chats + deleted.diagnoses
                    val msg = if (total == 0) {
                        "Não havia histórico de IA para apagar."
                    } else {
                        "Histórico de IA apagado ($total itens)."
                    }
                    _uiState.update {
                        it.copy(
                            isMutatingIntegration = false,
                            feedbackMessage = msg,
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isMutatingIntegration = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    // --- Account Data (Dangerous Actions) ---

    fun resetFinancialData(confirmation: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingAccountData = true) }
            when (val result = settingsRepository.resetFinancialData(confirmation)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isMutatingAccountData = false,
                            feedbackMessage = "Dados financeiros apagados.",
                        )
                    }
                    onSuccess()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isMutatingAccountData = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    fun deleteAccount(confirmation: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingAccountData = true) }
            when (val result = settingsRepository.deleteAccount(confirmation)) {
                is AppResult.Success -> {
                    runCatching { companionRepository.revokeAndClearOnSignOut() }
                    runCatching { widgetSnapshotStore.clear() }
                    runCatching { reminderPreferencesStore.clear() }
                    authRepository.signOut(keepInstanceUrl = true)
                    _uiState.update { it.copy(isMutatingAccountData = false) }
                    _events.emit(SettingsEvent.SignedOut)
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isMutatingAccountData = false,
                            feedbackMessage = handleFailure(result.error),
                        )
                    }
                }
            }
        }
    }

    // --- Local Device & Session Actions ---

    fun toggleHideValues() {
        val next = !_uiState.value.hideValues
        _uiState.update { it.copy(hideValues = next) }
        viewModelScope.launch {
            financialRepository.syncWidgetHideValues(next)
            val result = settingsRepository.updatePreferences(
                UpdateUserPreferencesPayload(hideValuesOnStart = next),
            )
            if (result is AppResult.Success) {
                _uiState.update { it.copy(userPreferences = result.data) }
            }
        }
    }

    fun validateSessionNow() {
        viewModelScope.launch {
            _uiState.update { it.copy(sessionValidationStatus = SessionValidationStatus.VALIDATING) }
            when (val outcome = authRepository.validateSession()) {
                is SessionValidationOutcome.Valid -> {
                    _uiState.update {
                        it.copy(
                            sessionValidationStatus = SessionValidationStatus.VALID,
                            feedbackMessage = "Sessão validada.",
                        )
                    }
                }
                is SessionValidationOutcome.OfflineOrDegraded -> {
                    val message = if (outcome.error is AppError.CloudflareAccessBlocked) {
                        UserMessageMapper.mapAppError(outcome.error)
                    } else {
                        "Sem conexão no momento."
                    }
                    _uiState.update {
                        it.copy(
                            sessionValidationStatus = SessionValidationStatus.OFFLINE_CACHED,
                            feedbackMessage = message,
                        )
                    }
                }
                SessionValidationOutcome.Expired -> {
                    _uiState.update { it.copy(sessionValidationStatus = SessionValidationStatus.EXPIRED) }
                    _events.emit(SettingsEvent.SessionExpired)
                }
            }
        }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val current = _uiState.value.sessionSnapshot.lockSettings
            authRepository.setAppLockSettings(current.copy(enabled = enabled))
        }
    }

    fun setBiometricTimeout(timeout: AppLockTimeout) {
        viewModelScope.launch {
            val current = _uiState.value.sessionSnapshot.lockSettings
            authRepository.setAppLockSettings(current.copy(timeout = timeout))
        }
    }

    fun triggerLockTestNow() {
        val snapshot = _uiState.value.sessionSnapshot
        appLockController.lockNowIfEnabled(snapshot.lockSettings, snapshot.isAuthenticated)
    }

    fun setDueRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { reminderPreferencesStore.setEnabled(enabled) }
    }

    fun setDueRemindersDaysBefore(days: Int) {
        viewModelScope.launch { reminderPreferencesStore.setDaysBefore(days) }
    }

    fun saveCloudflareAccessCredentials(clientId: String, clientSecret: String) {
        val trimmedId = clientId.trim()
        val trimmedSecret = clientSecret.trim()
        if (trimmedId.isEmpty() || trimmedSecret.isEmpty()) {
            _uiState.update {
                it.copy(feedbackMessage = "Informe tanto o Client ID quanto o Client Secret.")
            }
            return
        }
        viewModelScope.launch {
            authRepository.saveCloudflareAccessCredentials(trimmedId, trimmedSecret)
            _uiState.update {
                it.copy(feedbackMessage = "Service Token do Cloudflare Access salvo.")
            }
            validateSessionNow()
        }
    }

    fun clearCloudflareAccessCredentials() {
        viewModelScope.launch {
            authRepository.clearCloudflareAccessCredentials()
            _uiState.update {
                it.copy(feedbackMessage = "Service Token do Cloudflare Access removido.")
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSigningOut = true) }
            runCatching { companionRepository.revokeAndClearOnSignOut() }
            runCatching { widgetSnapshotStore.clear() }
            runCatching { reminderPreferencesStore.clear() }
            authRepository.signOut(keepInstanceUrl = true)
            _uiState.update { it.copy(isSigningOut = false) }
            _events.emit(SettingsEvent.SignedOut)
        }
    }
}
