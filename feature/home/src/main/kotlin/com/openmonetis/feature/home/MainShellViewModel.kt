package com.openmonetis.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.preferences.ReminderPreferencesStore
import com.openmonetis.core.data.preferences.WidgetSnapshotStore
import com.openmonetis.core.data.repository.AppSessionSnapshot
import com.openmonetis.core.data.repository.AuthRepository
import com.openmonetis.core.data.repository.CompanionRepository
import com.openmonetis.core.data.repository.DashboardBundle
import com.openmonetis.core.data.repository.FinancialRepository
import com.openmonetis.core.data.repository.SessionValidationOutcome
import com.openmonetis.core.data.repository.TransactionComposerRepository
import com.openmonetis.core.data.repository.WalletBundle
import com.openmonetis.core.data.security.AppLockController
import com.openmonetis.core.model.AccountBalanceAdjustmentPreview
import com.openmonetis.core.model.AddAccountYieldPayload
import com.openmonetis.core.model.AdjustAccountBalancePayload
import com.openmonetis.core.model.AdjustInvoicePayload
import com.openmonetis.core.model.AppLockTimeout
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CreateInvoicePaymentPayload
import com.openmonetis.core.model.CreateTransactionRefundPayload
import com.openmonetis.core.model.DashboardInvoice
import com.openmonetis.core.model.DashboardWidgetPreferences
import com.openmonetis.core.model.DueDateReminderSettings
import com.openmonetis.core.model.InboxItem
import com.openmonetis.core.model.InboxMatchesResult
import com.openmonetis.core.model.InboxPage
import com.openmonetis.core.model.InboxRuleSuggestion
import com.openmonetis.core.model.InvoicePaymentAccountOption
import com.openmonetis.core.model.PendingOutboxSummary
import com.openmonetis.core.model.PersonItem
import com.openmonetis.core.model.SessionValidationStatus
import com.openmonetis.core.model.ThemeMode
import com.openmonetis.core.model.TransactionActionScope
import com.openmonetis.core.model.TransactionAttachmentItem
import com.openmonetis.core.model.TransactionItem
import com.openmonetis.core.model.UpdateInvoiceDatesPayload
import com.openmonetis.core.model.UpsertAccountPayload
import com.openmonetis.core.model.UpsertCardPayload
import com.openmonetis.core.model.YearMonthPeriod
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab {
    DASHBOARD,
    INBOX,
    TRANSACTIONS,
    WALLET,
    MENU,
    PEOPLE,
    CATEGORIES,
    TAGS,
    NOTES,
    ATTACHMENTS,
    BUDGETS,
    GOALS,
    DEBTS,
    INSTALLMENTS_REPORT,
    RECURRING_REPORT,
    COMMITMENTS_REPORT,
    CATEGORY_TRENDS_REPORT,
}

val MainTab.isOrganizationDestination: Boolean
    get() = this in setOf(
        MainTab.PEOPLE,
        MainTab.CATEGORIES,
        MainTab.TAGS,
        MainTab.NOTES,
        MainTab.ATTACHMENTS,
        MainTab.BUDGETS,
        MainTab.GOALS,
        MainTab.DEBTS,
        MainTab.INSTALLMENTS_REPORT,
        MainTab.RECURRING_REPORT,
        MainTab.COMMITMENTS_REPORT,
        MainTab.CATEGORY_TRENDS_REPORT,
    )

enum class TransactionSettlementFilter(val apiValue: String?, val label: String) {
    ALL(null, "Todos"),
    UNPAID("unpaid", "Pendentes"),
    PAID("paid", "Pagos"),
    INVOICE("invoice", "Fatura"),
}

enum class TransactionTypeFilter(val apiValue: String?, val label: String) {
    ALL(null, "Todos"),
    EXPENSE("expense", "Despesas"),
    INCOME("income", "Receitas"),
    TRANSFER("transfer", "Transferências"),
}

enum class TransactionConditionFilter(val apiValue: String?, val label: String) {
    ALL(null, "Todas"),
    SINGLE("single", "À vista"),
    INSTALLMENT("installment", "Parcelado"),
    RECURRING("recurring", "Recorrente"),
}

enum class TransactionPaymentMethodFilter(val apiValue: String?, val label: String) {
    ALL(null, "Todos"),
    PIX("pix", "Pix"),
    CREDIT_CARD("credit_card", "Crédito"),
    DEBIT_CARD("debit_card", "Débito"),
    BANK_TRANSFER("bank_transfer", "Transf."),
    BOLETO("boleto", "Boleto"),
    CASH("cash", "Dinheiro"),
    BENEFITS("benefits", "Benefício"),
}

enum class TransactionSortOption(val apiValue: String, val label: String) {
    RECENT("recent", "Mais recentes"),
    OLDEST("oldest", "Mais antigos"),
    DUE_DATE("dueDate", "Vencimento"),
    AMOUNT("amount", "Maior valor"),
}

data class TransactionAdvancedFilters(
    val type: TransactionTypeFilter = TransactionTypeFilter.ALL,
    val condition: TransactionConditionFilter = TransactionConditionFilter.ALL,
    val paymentMethod: TransactionPaymentMethodFilter = TransactionPaymentMethodFilter.ALL,
    val sort: TransactionSortOption = TransactionSortOption.RECENT,
    val isDivided: Boolean = false,
    val hasAttachments: Boolean = false,
) {
    val activeCount: Int
        get() = listOf(
            type != TransactionTypeFilter.ALL,
            condition != TransactionConditionFilter.ALL,
            paymentMethod != TransactionPaymentMethodFilter.ALL,
            sort != TransactionSortOption.RECENT,
            isDivided,
            hasAttachments,
        ).count { it }

    val isDefault: Boolean get() = activeCount == 0
}

enum class InboxStatusFilter(val apiValue: String, val label: String) {
    PENDING("pending", "Pendentes"),
    PROCESSED("processed", "Processados"),
    DISCARDED("discarded", "Descartados"),
}

enum class WalletSection {
    ACCOUNTS,
    CARDS,
}

data class DrilldownStatementState(
    val title: String,
    val subtitle: String,
    val cardId: String? = null,
    val accountId: String? = null,
    val period: String = "",
    val isLoading: Boolean = true,
    val items: List<TransactionItem> = emptyList(),
    val invoice: DashboardInvoice? = null,
    val paymentAccounts: List<InvoicePaymentAccountOption> = emptyList(),
    val isSubmittingPayment: Boolean = false,
    val errorMessage: String? = null,
)

data class TransactionDetailState(
    val item: TransactionItem,
    val attachments: List<TransactionAttachmentItem> = emptyList(),
    val isLoadingAttachments: Boolean = false,
    val isSubmittingAction: Boolean = false,
    val errorMessage: String? = null,
)

data class InboxDetailState(
    val item: InboxItem,
    val isLoadingMatches: Boolean = false,
    val matches: InboxMatchesResult? = null,
    val ruleSuggestion: InboxRuleSuggestion? = null,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
)

data class MainShellUiState(
    val selectedTab: MainTab = MainTab.DASHBOARD,
    val previousTab: MainTab = MainTab.MENU,
    val selectedPeriod: YearMonthPeriod = YearMonthPeriod.current(),
    val hideValues: Boolean = false,
    /** Bumped when a meaningful action completes, so the screen plays a confirm haptic once. */
    val successFeedbackTick: Int = 0,
    val mobileShortcut: String = "inbox",
    val isUpdatingShortcut: Boolean = false,
    val inboxPendingCount: Int = 0,
    val sessionSnapshot: AppSessionSnapshot = AppSessionSnapshot(),
    val sessionValidationStatus: SessionValidationStatus = SessionValidationStatus.IDLE,
    val isSigningOut: Boolean = false,

    // Dashboard
    val dashboard: DashboardBundle? = null,
    val isDashboardLoading: Boolean = true,
    val isSavingWidgetPrefs: Boolean = false,
    val isDashboardOffline: Boolean = false,
    val dashboardError: String? = null,

    // Inbox
    val inboxStatusFilter: InboxStatusFilter = InboxStatusFilter.PENDING,
    val inboxPage: InboxPage? = null,
    val isInboxLoading: Boolean = false,
    val isInboxOffline: Boolean = false,
    val inboxError: String? = null,
    val inboxDetail: InboxDetailState? = null,
    val inboxRuleSuggestions: Map<String, InboxRuleSuggestion> = emptyMap(),
    val inboxPeopleByRuleId: Map<String, PersonItem> = emptyMap(),
    val activePeople: List<PersonItem> = emptyList(),

    // Transactions
    val transactions: List<TransactionItem> = emptyList(),
    val transactionsTotal: Int = 0,
    val transactionsQuery: String = "",
    val transactionsFilter: TransactionSettlementFilter = TransactionSettlementFilter.ALL,
    val transactionsAdvancedFilters: TransactionAdvancedFilters = TransactionAdvancedFilters(),
    val isTransactionsLoading: Boolean = false,
    val isTransactionsOffline: Boolean = false,
    val transactionsError: String? = null,
    val settlingTransactionId: String? = null,
    val isBatchSubmitting: Boolean = false,
    val transactionDetail: TransactionDetailState? = null,

    // Reminders
    val reminderSettings: DueDateReminderSettings = DueDateReminderSettings(),

    // Wallet
    val walletSection: WalletSection = WalletSection.ACCOUNTS,
    val wallet: WalletBundle? = null,
    val isWalletLoading: Boolean = false,
    val isWalletOffline: Boolean = false,
    val walletError: String? = null,
    val isSubmittingWalletEntity: Boolean = false,
    val walletEditorError: String? = null,
    val activeCarouselCardId: String? = null,
    val activeCarouselCardItems: List<TransactionItem> = emptyList(),
    val isActiveCarouselCardLoading: Boolean = false,
    val activeWalletAccountId: String? = null,
    val activeWalletAccountItems: List<TransactionItem> = emptyList(),
    val isActiveWalletAccountLoading: Boolean = false,
    val pendingWalletFocusAccountId: String? = null,
    val pendingWalletFocusCardId: String? = null,
    val pendingFocusPersonId: String? = null,
    val pendingFocusCategoryId: String? = null,
    val pendingFocusCategoryType: String? = null,
    val drilldownStatement: DrilldownStatementState? = null,

    // Outbox offline queue
    val pendingOutbox: List<PendingOutboxSummary> = emptyList(),
    val isFlushingOutbox: Boolean = false,

    // Transient feedback toast/banner message
    val feedbackMessage: String? = null,
)

sealed interface MainShellEvent {
    data object SessionExpired : MainShellEvent
    data object SignedOut : MainShellEvent
}

class MainShellViewModel(
    private val authRepository: AuthRepository,
    private val financialRepository: FinancialRepository,
    private val composerRepository: TransactionComposerRepository,
    private val companionRepository: CompanionRepository,
    private val appLockController: AppLockController,
    private val reminderPreferencesStore: ReminderPreferencesStore,
    private val widgetSnapshotStore: WidgetSnapshotStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainShellUiState())
    val uiState: StateFlow<MainShellUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<MainShellEvent>(extraBufferCapacity = 2)
    val events: SharedFlow<MainShellEvent> = _events.asSharedFlow()

    private var searchDebounceJob: Job? = null
    private var carouselCardJob: Job? = null
    private var walletAccountJob: Job? = null
    private var lastInboxLoadedAtMs: Long = 0L
    private var lastTransactionsLoadedAtMs: Long = 0L
    private var lastWalletLoadedAtMs: Long = 0L
    private val tabRefreshTtlMs: Long = 30_000L

    init {
        viewModelScope.launch {
            authRepository.sessionSnapshot.collect { snapshot ->
                _uiState.update { it.copy(sessionSnapshot = snapshot) }
            }
        }
        viewModelScope.launch {
            financialRepository.sessionExpiredEvents.collect {
                _events.emit(MainShellEvent.SessionExpired)
            }
        }
        viewModelScope.launch {
            composerRepository.pendingOutbox.collect { items ->
                _uiState.update { it.copy(pendingOutbox = items) }
            }
        }
        viewModelScope.launch {
            reminderPreferencesStore.settings.collect { settings ->
                _uiState.update { it.copy(reminderSettings = settings) }
            }
        }

        bootstrap()
    }

    private fun bootstrap() {
        viewModelScope.launch {
            val prefsResult = financialRepository.fetchUserPreferences()
            if (prefsResult is AppResult.Success) {
                _uiState.update {
                    it.copy(
                        hideValues = prefsResult.data.hideValuesOnStart,
                        mobileShortcut = prefsResult.data.mobileShortcut,
                    )
                }
            }
        }
        loadDashboard()
        refreshInboxBadge()
        validateSessionNow(silent = true)
    }

    fun updateMobileShortcut(destination: String, labelPtBr: String) {
        if (_uiState.value.mobileShortcut == destination) return
        val previous = _uiState.value.mobileShortcut
        _uiState.update { it.copy(mobileShortcut = destination, isUpdatingShortcut = true) }
        viewModelScope.launch {
            when (val result = financialRepository.updateMobileShortcut(destination)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            mobileShortcut = result.data.mobileShortcut,
                            isUpdatingShortcut = false,
                            feedbackMessage = "Atalho alterado para $labelPtBr.",
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            mobileShortcut = previous,
                            isUpdatingShortcut = false,
                            feedbackMessage = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { current ->
            val nextPrevious = if (!current.selectedTab.isOrganizationDestination && tab.isOrganizationDestination) {
                current.selectedTab
            } else {
                current.previousTab
            }
            current.copy(
                selectedTab = tab,
                previousTab = nextPrevious,
                feedbackMessage = null,
            )
        }
        val now = System.currentTimeMillis()
        when (tab) {
            MainTab.DASHBOARD -> if (_uiState.value.dashboard == null) loadDashboard()
            MainTab.INBOX -> if (_uiState.value.inboxPage == null || now - lastInboxLoadedAtMs > tabRefreshTtlMs) {
                lastInboxLoadedAtMs = now
                loadInbox()
            }
            MainTab.TRANSACTIONS -> if (_uiState.value.transactions.isEmpty() || now - lastTransactionsLoadedAtMs > tabRefreshTtlMs) {
                lastTransactionsLoadedAtMs = now
                loadTransactions()
            }
            MainTab.WALLET -> if (_uiState.value.wallet == null || now - lastWalletLoadedAtMs > tabRefreshTtlMs) {
                lastWalletLoadedAtMs = now
                loadWallet()
            }
            MainTab.MENU,
            MainTab.PEOPLE,
            MainTab.CATEGORIES,
            MainTab.TAGS,
            MainTab.NOTES,
            MainTab.ATTACHMENTS,
            MainTab.BUDGETS,
            MainTab.GOALS,
            MainTab.DEBTS,
            MainTab.INSTALLMENTS_REPORT,
            MainTab.RECURRING_REPORT,
            MainTab.COMMITMENTS_REPORT,
            MainTab.CATEGORY_TRENDS_REPORT,
            -> Unit
        }
    }

    fun navigateBackFromTab() {
        val current = _uiState.value
        val target = when {
            current.selectedTab.isOrganizationDestination -> current.previousTab
            current.selectedTab != MainTab.DASHBOARD -> MainTab.DASHBOARD
            else -> return
        }
        selectTab(target)
    }

    fun openWalletSection(section: WalletSection) {
        _uiState.update {
            it.copy(
                selectedTab = MainTab.WALLET,
                walletSection = section,
                feedbackMessage = null,
            )
        }
        loadWallet()
    }

    fun openAccountDetail(accountId: String) {
        _uiState.update {
            it.copy(
                selectedTab = MainTab.WALLET,
                walletSection = WalletSection.ACCOUNTS,
                pendingWalletFocusAccountId = accountId,
                pendingWalletFocusCardId = null,
                feedbackMessage = null,
            )
        }
        loadWallet()
        selectWalletAccount(accountId)
    }

    fun openCardDetail(cardId: String, period: String? = null) {
        val targetPeriod = period?.let { YearMonthPeriod.parse(it) } ?: _uiState.value.selectedPeriod
        _uiState.update {
            it.copy(
                selectedTab = MainTab.WALLET,
                walletSection = WalletSection.CARDS,
                selectedPeriod = targetPeriod,
                pendingWalletFocusAccountId = null,
                pendingWalletFocusCardId = cardId,
                feedbackMessage = null,
            )
        }
        loadWallet(period = targetPeriod)
        selectCarouselCard(cardId)
    }

    fun openPersonDetail(personId: String) {
        val currentTab = _uiState.value.selectedTab
        _uiState.update {
            it.copy(
                previousTab = if (!currentTab.isOrganizationDestination) currentTab else it.previousTab,
                selectedTab = MainTab.PEOPLE,
                pendingFocusPersonId = personId,
                feedbackMessage = null,
            )
        }
    }

    fun openCategoryDetail(categoryId: String, type: String = "expense") {
        val currentTab = _uiState.value.selectedTab
        _uiState.update {
            it.copy(
                previousTab = if (!currentTab.isOrganizationDestination) currentTab else it.previousTab,
                selectedTab = MainTab.CATEGORIES,
                pendingFocusCategoryId = categoryId,
                pendingFocusCategoryType = type,
                feedbackMessage = null,
            )
        }
    }

    fun openTransactionsWithFilters(
        settlement: TransactionSettlementFilter = TransactionSettlementFilter.ALL,
        advancedFilters: TransactionAdvancedFilters = TransactionAdvancedFilters(),
        query: String = "",
    ) {
        _uiState.update {
            it.copy(
                selectedTab = MainTab.TRANSACTIONS,
                transactionsQuery = query,
                transactionsFilter = settlement,
                transactionsAdvancedFilters = advancedFilters,
                feedbackMessage = null,
            )
        }
        loadTransactions(
            filter = settlement,
            advancedFilters = advancedFilters,
        )
    }

    fun openDashboardBill(bill: com.openmonetis.core.model.DashboardBillItem) {
        val recordId = bill.recordId?.takeIf { it.isNotBlank() }
        if (recordId == null) {
            openTransactionsWithFilters(
                settlement = TransactionSettlementFilter.UNPAID,
                advancedFilters = TransactionAdvancedFilters(sort = TransactionSortOption.DUE_DATE),
                query = bill.name,
            )
            return
        }
        viewModelScope.launch {
            when (val res = financialRepository.fetchTransactionDetail(recordId)) {
                is AppResult.Success -> openTransactionDetail(res.data)
                is AppResult.Failure -> openTransactionsWithFilters(
                    settlement = TransactionSettlementFilter.UNPAID,
                    advancedFilters = TransactionAdvancedFilters(sort = TransactionSortOption.DUE_DATE),
                    query = bill.name,
                )
            }
        }
    }

    fun consumePendingWalletFocusAccountId() {
        _uiState.update { it.copy(pendingWalletFocusAccountId = null) }
    }

    fun consumePendingWalletFocusCardId() {
        _uiState.update { it.copy(pendingWalletFocusCardId = null) }
    }

    fun consumePendingFocusPersonId() {
        _uiState.update { it.copy(pendingFocusPersonId = null) }
    }

    fun consumePendingFocusCategory() {
        _uiState.update {
            it.copy(
                pendingFocusCategoryId = null,
                pendingFocusCategoryType = null,
            )
        }
    }

    fun openAttentionItem(item: com.openmonetis.core.model.DashboardAttentionItem) {
        when (item.kind) {
            "inbox" -> {
                _uiState.update {
                    it.copy(
                        selectedTab = MainTab.INBOX,
                        inboxStatusFilter = InboxStatusFilter.PENDING,
                        feedbackMessage = null,
                    )
                }
                loadInbox(statusFilter = InboxStatusFilter.PENDING)
            }

            "invoice" -> {
                val parsedPeriod = item.period
                    ?.trim()
                    ?.split("-")
                    ?.takeIf { it.size == 2 }
                    ?.let { parts ->
                        val y = parts[0].toIntOrNull()
                        val m = parts[1].toIntOrNull()
                        if (y != null && m != null && m in 1..12) YearMonthPeriod(y, m) else null
                    }
                val targetPeriod = parsedPeriod ?: _uiState.value.selectedPeriod
                val cardId = item.referenceId?.takeIf { it.isNotBlank() }
                _uiState.update {
                    it.copy(
                        selectedTab = MainTab.WALLET,
                        walletSection = WalletSection.CARDS,
                        selectedPeriod = targetPeriod,
                        pendingWalletFocusCardId = cardId,
                        feedbackMessage = null,
                    )
                }
                loadWallet(period = targetPeriod)
                if (cardId != null) {
                    selectCarouselCard(cardId)
                }
            }

            "bill" -> {
                val targetFilters = TransactionAdvancedFilters(
                    sort = TransactionSortOption.DUE_DATE,
                )
                _uiState.update {
                    it.copy(
                        selectedTab = MainTab.TRANSACTIONS,
                        transactionsQuery = "",
                        transactionsFilter = TransactionSettlementFilter.UNPAID,
                        transactionsAdvancedFilters = targetFilters,
                        feedbackMessage = null,
                    )
                }
                loadTransactions(
                    filter = TransactionSettlementFilter.UNPAID,
                    advancedFilters = targetFilters,
                )
            }

            "task" -> selectTab(MainTab.NOTES)
            "budget" -> selectTab(MainTab.BUDGETS)
            "debt" -> selectTab(MainTab.DEBTS)
            else -> selectTab(MainTab.INBOX)
        }
    }

    fun showComingSoon(label: String) {
        _uiState.update { it.copy(feedbackMessage = "$label estará disponível em breve no app Android.") }
    }

    fun saveDashboardWidgetPreferences(preferences: DashboardWidgetPreferences) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingWidgetPrefs = true) }
            when (val result = financialRepository.updateDashboardWidgetPreferences(preferences)) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isSavingWidgetPrefs = false,
                            dashboard = state.dashboard?.copy(widgetPreferences = result.data),
                            feedbackMessage = "Widgets atualizados.",
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSavingWidgetPrefs = false,
                            feedbackMessage = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun resetDashboardWidgetPreferences() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingWidgetPrefs = true) }
            when (val result = financialRepository.resetDashboardWidgetPreferences()) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isSavingWidgetPrefs = false,
                            dashboard = state.dashboard?.copy(widgetPreferences = result.data),
                            feedbackMessage = "Widgets restaurados ao padrão.",
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSavingWidgetPrefs = false,
                            feedbackMessage = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun previousMonth() {
        val nextPeriod = _uiState.value.selectedPeriod.previous()
        onPeriodChanged(nextPeriod)
    }

    fun nextMonth() {
        val nextPeriod = _uiState.value.selectedPeriod.next()
        onPeriodChanged(nextPeriod)
    }

    private fun onPeriodChanged(period: YearMonthPeriod) {
        _uiState.update { it.copy(selectedPeriod = period) }
        loadDashboard(period = period)
        if (_uiState.value.selectedTab == MainTab.TRANSACTIONS || _uiState.value.transactions.isNotEmpty()) {
            loadTransactions(period = period)
        }
        if (_uiState.value.selectedTab == MainTab.WALLET || _uiState.value.wallet != null) {
            loadWallet(period = period)
        }
    }

    fun toggleHideValues() {
        val next = !_uiState.value.hideValues
        _uiState.update { it.copy(hideValues = next) }
        viewModelScope.launch { financialRepository.syncWidgetHideValues(next) }
    }

    fun clearFeedbackMessage() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    suspend fun lookupEstablishmentLogo(name: String): String? =
        composerRepository.lookupEstablishmentLogo(name)

    fun onComposerSubmitted(message: String) {
        _uiState.update { it.copy(feedbackMessage = message) }
        loadDashboard()
        loadTransactions()
        loadInbox()
        if (_uiState.value.wallet != null) loadWallet()
    }

    fun flushOutboxNow() {
        if (_uiState.value.isFlushingOutbox) return
        viewModelScope.launch {
            _uiState.update { it.copy(isFlushingOutbox = true) }
            val outcome = composerRepository.flushOutbox()
            _uiState.update {
                it.copy(
                    isFlushingOutbox = false,
                    feedbackMessage = when {
                        outcome.syncedCount > 0 -> "${outcome.syncedCount} lançamento(s) sincronizado(s)."
                        outcome.remainingCount > 0 -> "Ainda sem conexão. Reenvio automático agendado."
                        else -> null
                    },
                )
            }
            if (outcome.syncedCount > 0) {
                loadDashboard()
                loadTransactions()
                if (_uiState.value.wallet != null) loadWallet()
            }
        }
    }

    // --- Dashboard ---

    fun loadDashboard(period: YearMonthPeriod = _uiState.value.selectedPeriod) {
        viewModelScope.launch {
            val cached = financialRepository.readCachedDashboard(period.apiValue)
            _uiState.update {
                it.copy(
                    dashboard = cached ?: it.dashboard,
                    isDashboardLoading = true,
                    dashboardError = null,
                )
            }

            val result = financialRepository.refreshDashboard(period.apiValue)
            val error = result.error
            _uiState.update {
                it.copy(
                    dashboard = result.data ?: it.dashboard,
                    isDashboardLoading = false,
                    isDashboardOffline = result.fromCache && error != null,
                    dashboardError = if (result.data == null && error != null) {
                        UserMessageMapper.mapAppError(error)
                    } else {
                        null
                    },
                )
            }
            refreshInboxBadge()
        }
    }

    // --- Inbox ---

    fun refreshInboxBadge() {
        viewModelScope.launch {
            val count = financialRepository.fetchInboxPendingCount()
            if (count != null) {
                _uiState.update { it.copy(inboxPendingCount = count) }
            }
        }
    }

    fun selectInboxStatusFilter(filter: InboxStatusFilter) {
        _uiState.update { it.copy(inboxStatusFilter = filter) }
        loadInbox(statusFilter = filter)
    }

    fun loadInbox(statusFilter: InboxStatusFilter = _uiState.value.inboxStatusFilter) {
        if (_uiState.value.wallet == null && !_uiState.value.isWalletLoading) {
            loadWallet()
        }
        viewModelScope.launch {
            val cached = financialRepository.readCachedInbox(statusFilter.apiValue)
            _uiState.update {
                it.copy(
                    inboxPage = cached ?: it.inboxPage,
                    isInboxLoading = true,
                    inboxError = null,
                )
            }

            val result = financialRepository.refreshInbox(statusFilter.apiValue)
            val error = result.error
            _uiState.update {
                it.copy(
                    inboxPage = result.data ?: it.inboxPage,
                    inboxPendingCount = result.data?.counts?.pending ?: it.inboxPendingCount,
                    isInboxLoading = false,
                    isInboxOffline = result.fromCache && error != null,
                    inboxError = if (result.data == null && error != null) {
                        UserMessageMapper.mapAppError(error)
                    } else {
                        null
                    },
                )
            }

            if (statusFilter == InboxStatusFilter.PENDING) {
                val pendingItems = (result.data ?: _uiState.value.inboxPage)?.items.orEmpty()
                loadInboxRulesAndSuggestions(pendingItems)
            }
        }
    }

    private fun loadInboxRulesAndSuggestions(pendingItems: List<InboxItem>) {
        viewModelScope.launch {
            val (rulesResult, catalogs) = coroutineScope {
                val rulesDef = async { financialRepository.fetchInboxRules() }
                val catalogsDef = async {
                    composerRepository.readCachedCatalogs()
                        ?: composerRepository.refreshCatalogs(_uiState.value.selectedPeriod.apiValue)
                }
                rulesDef.await() to catalogsDef.await()
            }

            val people = catalogs?.people.orEmpty()
            val peopleById = people.associateBy { it.id }
            val rules = (rulesResult as? AppResult.Success)?.data.orEmpty()
            val peopleByRuleId = rules.mapNotNull { rule ->
                val personId = rule.person?.id ?: return@mapNotNull null
                val person = peopleById[personId] ?: return@mapNotNull null
                rule.id to person
            }.toMap()

            _uiState.update { state ->
                state.copy(
                    inboxPeopleByRuleId = peopleByRuleId,
                    activePeople = people.filter { it.status == "active" }.ifEmpty { state.activePeople },
                )
            }

            if (pendingItems.isEmpty()) return@launch

            val suggestions = coroutineScope {
                pendingItems.take(30).map { item ->
                    async {
                        val res = financialRepository.fetchInboxRuleSuggestion(item.id)
                        (res as? AppResult.Success)?.data?.let { item.id to it }
                    }
                }.mapNotNull { it.await() }.toMap()
            }

            if (suggestions.isNotEmpty()) {
                _uiState.update { state ->
                    val detail = state.inboxDetail
                    val updatedDetail = if (detail != null && detail.ruleSuggestion == null) {
                        suggestions[detail.item.id]?.let { detail.copy(ruleSuggestion = it) } ?: detail
                    } else {
                        detail
                    }
                    state.copy(
                        inboxRuleSuggestions = state.inboxRuleSuggestions + suggestions,
                        inboxDetail = updatedDetail,
                    )
                }
            }
        }
    }

    fun openInboxDetail(item: InboxItem) {
        val cachedSuggestion = _uiState.value.inboxRuleSuggestions[item.id]
        _uiState.update {
            it.copy(
                inboxDetail = InboxDetailState(
                    item = item,
                    isLoadingMatches = item.status == "pending",
                    ruleSuggestion = cachedSuggestion,
                ),
            )
        }
        if (item.status == "pending") {
            viewModelScope.launch {
                val (matchesResult, suggestionResult) = coroutineScope {
                    val matchesDef = async { financialRepository.fetchInboxMatches(item.id) }
                    val suggestionDef = async {
                        if (cachedSuggestion != null) {
                            AppResult.Success(cachedSuggestion)
                        } else {
                            financialRepository.fetchInboxRuleSuggestion(item.id)
                        }
                    }
                    matchesDef.await() to suggestionDef.await()
                }
                val resolvedSuggestion = (suggestionResult as? AppResult.Success)?.data ?: cachedSuggestion
                when (matchesResult) {
                    is AppResult.Success -> {
                        _uiState.update { state ->
                            val current = state.inboxDetail ?: return@update state
                            if (current.item.id != item.id) return@update state
                            state.copy(
                                inboxRuleSuggestions = if (resolvedSuggestion != null) {
                                    state.inboxRuleSuggestions + (item.id to resolvedSuggestion)
                                } else {
                                    state.inboxRuleSuggestions
                                },
                                inboxDetail = current.copy(
                                    isLoadingMatches = false,
                                    matches = matchesResult.data,
                                    ruleSuggestion = resolvedSuggestion,
                                ),
                            )
                        }
                    }

                    is AppResult.Failure -> {
                        _uiState.update { state ->
                            val current = state.inboxDetail ?: return@update state
                            if (current.item.id != item.id) return@update state
                            state.copy(
                                inboxRuleSuggestions = if (resolvedSuggestion != null) {
                                    state.inboxRuleSuggestions + (item.id to resolvedSuggestion)
                                } else {
                                    state.inboxRuleSuggestions
                                },
                                inboxDetail = current.copy(
                                    isLoadingMatches = false,
                                    ruleSuggestion = resolvedSuggestion,
                                    errorMessage = UserMessageMapper.mapAppError(matchesResult.error),
                                ),
                            )
                        }
                    }
                }
            }
        }
    }

    fun dismissInboxDetail() {
        _uiState.update { it.copy(inboxDetail = null) }
    }

    fun reconcileInboxItem(inboxId: String, transactionId: String) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    inboxDetail = state.inboxDetail?.copy(isSubmitting = true, errorMessage = null),
                )
            }
            when (val result = financialRepository.reconcileInboxItem(inboxId, transactionId)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            inboxDetail = null,
                            feedbackMessage = "Item conciliado com o lançamento.",
                            successFeedbackTick = it.successFeedbackTick + 1,
                        )
                    }
                    loadInbox()
                    loadDashboard()
                }

                is AppResult.Failure -> {
                    _uiState.update { state ->
                        state.copy(
                            inboxDetail = state.inboxDetail?.copy(
                                isSubmitting = false,
                                errorMessage = UserMessageMapper.mapAppError(result.error),
                            ),
                        )
                    }
                }
            }
        }
    }

    fun discardInboxItem(inboxId: String) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    inboxDetail = state.inboxDetail?.copy(isSubmitting = true, errorMessage = null),
                )
            }
            when (val result = financialRepository.discardInboxItem(inboxId)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            inboxDetail = null,
                            feedbackMessage = "Notificação descartada.",
                            successFeedbackTick = it.successFeedbackTick + 1,
                        )
                    }
                    loadInbox()
                    loadDashboard()
                }

                is AppResult.Failure -> {
                    _uiState.update { state ->
                        state.copy(
                            inboxDetail = state.inboxDetail?.copy(
                                isSubmitting = false,
                                errorMessage = UserMessageMapper.mapAppError(result.error),
                            ),
                            feedbackMessage = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun discardInboxItemsBatch(inboxIds: List<String>) {
        val uniqueIds = inboxIds.distinct()
        if (uniqueIds.isEmpty() || _uiState.value.isBatchSubmitting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBatchSubmitting = true) }
            when (val result = financialRepository.discardInboxItemsBatch(uniqueIds)) {
                is AppResult.Success -> {
                    val count = uniqueIds.size
                    _uiState.update {
                        it.copy(
                            isBatchSubmitting = false,
                            feedbackMessage = if (count == 1) {
                                "Notificação descartada."
                            } else {
                                "$count notificações descartadas."
                            },
                        )
                    }
                    loadInbox()
                    loadDashboard()
                }

                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isBatchSubmitting = false,
                            feedbackMessage = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun restoreInboxItem(inboxId: String) {
        viewModelScope.launch {
            when (val result = financialRepository.restoreInboxItem(inboxId)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            inboxDetail = null,
                            feedbackMessage = "Item restaurado para pendentes.",
                            successFeedbackTick = it.successFeedbackTick + 1,
                        )
                    }
                    loadInbox()
                    refreshInboxBadge()
                }

                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(feedbackMessage = UserMessageMapper.mapAppError(result.error))
                    }
                }
            }
        }
    }

    // --- Transactions ---

    fun onTransactionsQueryChanged(query: String) {
        _uiState.update { it.copy(transactionsQuery = query) }
        searchDebounceJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            delay(280L)
            loadTransactions()
        }
    }

    fun selectTransactionFilter(filter: TransactionSettlementFilter) {
        _uiState.update { it.copy(transactionsFilter = filter) }
        loadTransactions(filter = filter)
    }

    fun updateTransactionAdvancedFilters(filters: TransactionAdvancedFilters) {
        _uiState.update { it.copy(transactionsAdvancedFilters = filters) }
        loadTransactions(advancedFilters = filters)
    }

    fun clearAllTransactionFilters() {
        _uiState.update {
            it.copy(
                transactionsQuery = "",
                transactionsFilter = TransactionSettlementFilter.ALL,
                transactionsAdvancedFilters = TransactionAdvancedFilters(),
            )
        }
        loadTransactions(
            filter = TransactionSettlementFilter.ALL,
            advancedFilters = TransactionAdvancedFilters(),
        )
    }

    fun loadTransactions(
        period: YearMonthPeriod = _uiState.value.selectedPeriod,
        filter: TransactionSettlementFilter = _uiState.value.transactionsFilter,
        advancedFilters: TransactionAdvancedFilters = _uiState.value.transactionsAdvancedFilters,
    ) {
        viewModelScope.launch {
            val query = _uiState.value.transactionsQuery.trim().takeIf { it.isNotEmpty() }
            if (query == null && filter == TransactionSettlementFilter.ALL && advancedFilters.isDefault) {
                val cached = financialRepository.readCachedTransactions(period.apiValue)
                if (cached != null) {
                    _uiState.update {
                        it.copy(
                            transactions = cached.items,
                            transactionsTotal = cached.total,
                        )
                    }
                }
            }

            _uiState.update { it.copy(isTransactionsLoading = true, transactionsError = null) }

            val result = financialRepository.refreshTransactions(
                period = period.apiValue,
                query = query,
                type = advancedFilters.type.apiValue,
                condition = advancedFilters.condition.apiValue,
                paymentMethod = advancedFilters.paymentMethod.apiValue,
                settlement = filter.apiValue,
                sort = advancedFilters.sort.apiValue.takeIf { advancedFilters.sort != TransactionSortOption.RECENT },
                isDivided = advancedFilters.isDivided,
                hasAttachments = advancedFilters.hasAttachments,
            )

            val error = result.error
            _uiState.update {
                it.copy(
                    transactions = result.data?.items ?: it.transactions,
                    transactionsTotal = result.data?.total ?: it.transactionsTotal,
                    isTransactionsLoading = false,
                    isTransactionsOffline = result.fromCache && error != null,
                    transactionsError = if (result.data == null && error != null) {
                        UserMessageMapper.mapAppError(error)
                    } else {
                        null
                    },
                )
            }
        }
    }

    fun openTransactionDetail(item: TransactionItem) {
        val recordId = item.recordId
        _uiState.update {
            it.copy(
                transactionDetail = TransactionDetailState(
                    item = item,
                    isLoadingAttachments = recordId != null && item.hasAttachments,
                ),
            )
        }
        if (recordId != null) {
            viewModelScope.launch {
                val (detailResult, attachmentsResult) = coroutineScope {
                    val detailDef = async { financialRepository.fetchTransactionDetail(recordId) }
                    val attachDef = async { financialRepository.fetchTransactionAttachments(recordId) }
                    detailDef.await() to attachDef.await()
                }
                _uiState.update { state ->
                    val current = state.transactionDetail ?: return@update state
                    if (current.item.id != item.id && current.item.recordId != recordId) return@update state
                    state.copy(
                        transactionDetail = current.copy(
                            item = (detailResult as? AppResult.Success)?.data ?: current.item,
                            attachments = (attachmentsResult as? AppResult.Success)?.data ?: current.attachments,
                            isLoadingAttachments = false,
                        ),
                    )
                }
            }
        }
    }

    fun dismissTransactionDetail() {
        _uiState.update { it.copy(transactionDetail = null) }
    }

    fun duplicateTransaction(item: TransactionItem) {
        val recordId = item.recordId ?: return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(transactionDetail = state.transactionDetail?.copy(isSubmittingAction = true, errorMessage = null))
            }
            when (val result = financialRepository.copyTransaction(recordId)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            transactionDetail = null,
                            feedbackMessage = "Lançamento duplicado.",
                        )
                    }
                    refreshAfterMutation()
                }
                is AppResult.Failure -> {
                    _uiState.update { state ->
                        state.copy(
                            transactionDetail = state.transactionDetail?.copy(
                                isSubmittingAction = false,
                                errorMessage = UserMessageMapper.mapAppError(result.error),
                            ),
                        )
                    }
                }
            }
        }
    }

    fun deleteTransaction(item: TransactionItem, scope: TransactionActionScope) {
        val recordId = item.recordId ?: return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(transactionDetail = state.transactionDetail?.copy(isSubmittingAction = true, errorMessage = null))
            }
            when (val result = financialRepository.deleteTransaction(recordId, scope)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            transactionDetail = null,
                            feedbackMessage = "Lançamento excluído.",
                        )
                    }
                    refreshAfterMutation()
                }
                is AppResult.Failure -> {
                    _uiState.update { state ->
                        state.copy(
                            transactionDetail = state.transactionDetail?.copy(
                                isSubmittingAction = false,
                                errorMessage = UserMessageMapper.mapAppError(result.error),
                            ),
                        )
                    }
                }
            }
        }
    }

    fun createTransactionRefund(
        amount: Double,
        receivedAt: String,
        invoicePeriod: String?,
        note: String?,
    ) {
        val current = _uiState.value.transactionDetail ?: return
        val recordId = current.item.recordId ?: return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(transactionDetail = state.transactionDetail?.copy(isSubmittingAction = true, errorMessage = null))
            }
            val payload = CreateTransactionRefundPayload(
                amount = amount,
                receivedAt = receivedAt,
                invoicePeriod = invoicePeriod,
                note = note,
            )
            when (val result = financialRepository.createTransactionRefund(recordId, payload)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            transactionDetail = null,
                            feedbackMessage = "Estorno registrado.",
                            successFeedbackTick = it.successFeedbackTick + 1,
                        )
                    }
                    refreshAfterMutation()
                }
                is AppResult.Failure -> {
                    _uiState.update { state ->
                        state.copy(
                            transactionDetail = state.transactionDetail?.copy(
                                isSubmittingAction = false,
                                errorMessage = UserMessageMapper.mapAppError(result.error),
                            ),
                        )
                    }
                }
            }
        }
    }

    fun openAttachment(
        attachment: TransactionAttachmentItem,
        onUrlReady: (String) -> Unit,
    ) {
        viewModelScope.launch {
            when (val result = financialRepository.fetchAttachmentDownloadUrl(attachment.id)) {
                is AppResult.Success -> onUrlReady(result.data.url)
                is AppResult.Failure -> {
                    _uiState.update { state ->
                        state.copy(
                            transactionDetail = state.transactionDetail?.copy(
                                errorMessage = UserMessageMapper.mapAppError(result.error),
                            ),
                        )
                    }
                }
            }
        }
    }

    fun detachAttachment(attachment: TransactionAttachmentItem) {
        val recordId = _uiState.value.transactionDetail?.item?.recordId ?: return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(transactionDetail = state.transactionDetail?.copy(isSubmittingAction = true, errorMessage = null))
            }
            when (val result = financialRepository.detachTransactionAttachment(recordId, attachment.id)) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        val detail = state.transactionDetail ?: return@update state
                        val remaining = detail.attachments.filterNot { it.id == attachment.id }
                        state.copy(
                            transactionDetail = detail.copy(
                                attachments = remaining,
                                item = detail.item.copy(hasAttachments = remaining.isNotEmpty()),
                                isSubmittingAction = false,
                            ),
                            feedbackMessage = "Anexo removido.",
                        )
                    }
                    loadTransactions()
                }
                is AppResult.Failure -> {
                    _uiState.update { state ->
                        state.copy(
                            transactionDetail = state.transactionDetail?.copy(
                                isSubmittingAction = false,
                                errorMessage = UserMessageMapper.mapAppError(result.error),
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun refreshAfterMutation() {
        loadDashboard()
        loadTransactions()
        if (_uiState.value.wallet != null) loadWallet()
        val drill = _uiState.value.drilldownStatement
        if (drill != null) {
            when {
                drill.cardId != null -> openCardInvoiceItems(drill.cardId, drill.title)
                drill.accountId != null -> openAccountStatement(drill.accountId, drill.title)
            }
        }
    }

    fun toggleSettlement(item: TransactionItem) {
        if (!item.canToggleSettlement || _uiState.value.settlingTransactionId != null) return
        val targetSettled = item.isSettled != true

        viewModelScope.launch {
            _uiState.update { it.copy(settlingTransactionId = item.id) }
            when (val result = financialRepository.toggleTransactionSettlement(item, targetSettled)) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        val updatedList = state.transactions.map { current ->
                            if (current.id == item.id) current.copy(isSettled = targetSettled) else current
                        }
                        val updatedWalletAccountItems = state.activeWalletAccountItems.map { current ->
                            if (current.id == item.id) current.copy(isSettled = targetSettled) else current
                        }
                        val updatedDrilldown = state.drilldownStatement?.let { sheet ->
                            sheet.copy(
                                items = sheet.items.map { current ->
                                    if (current.id == item.id) current.copy(isSettled = targetSettled) else current
                                },
                            )
                        }
                        val updatedDetail = state.transactionDetail?.let { detail ->
                            if (detail.item.id == item.id) {
                                detail.copy(item = detail.item.copy(isSettled = targetSettled))
                            } else {
                                detail
                            }
                        }
                        state.copy(
                            transactions = updatedList,
                            activeWalletAccountItems = updatedWalletAccountItems,
                            drilldownStatement = updatedDrilldown,
                            transactionDetail = updatedDetail,
                            settlingTransactionId = null,
                            feedbackMessage = if (targetSettled) "Baixa confirmada." else "Baixa desfeita.",
                        )
                    }
                    loadDashboard()
                    if (_uiState.value.wallet != null) loadWallet()
                }

                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            settlingTransactionId = null,
                            feedbackMessage = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun settleTransactionsBatch(items: List<TransactionItem>, targetSettled: Boolean) {
        val settleable = items.filter { it.canToggleSettlement }
        if (settleable.isEmpty() || _uiState.value.isBatchSubmitting) return
        val ids = settleable.map { it.id }.toSet()

        viewModelScope.launch {
            _uiState.update { it.copy(isBatchSubmitting = true) }
            when (val result = financialRepository.settleTransactionsBatch(settleable, targetSettled)) {
                is AppResult.Success -> {
                    val count = settleable.size
                    _uiState.update { state ->
                        val updatedList = state.transactions.map { current ->
                            if (current.id in ids) current.copy(isSettled = targetSettled) else current
                        }
                        state.copy(
                            transactions = updatedList,
                            isBatchSubmitting = false,
                            feedbackMessage = if (targetSettled) {
                                if (count == 1) "Baixa confirmada." else "$count lançamentos marcados como pagos."
                            } else {
                                if (count == 1) "Baixa desfeita." else "$count lançamentos marcados como pendentes."
                            },
                        )
                    }
                    loadDashboard()
                    if (_uiState.value.wallet != null) loadWallet()
                }

                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isBatchSubmitting = false,
                            feedbackMessage = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    // --- Wallet ---

    fun selectWalletSection(section: WalletSection) {
        _uiState.update { it.copy(walletSection = section) }
    }

    fun loadWallet(period: YearMonthPeriod = _uiState.value.selectedPeriod) {
        viewModelScope.launch {
            val cached = financialRepository.readCachedWallet(period.apiValue)
            _uiState.update {
                it.copy(
                    wallet = cached ?: it.wallet,
                    isWalletLoading = true,
                    walletError = null,
                )
            }

            val result = financialRepository.refreshWallet(period.apiValue)
            val error = result.error
            val updatedWallet = result.data ?: _uiState.value.wallet
            _uiState.update {
                it.copy(
                    wallet = updatedWallet,
                    isWalletLoading = false,
                    isWalletOffline = result.fromCache && error != null,
                    walletError = if (result.data == null && error != null) {
                        UserMessageMapper.mapAppError(error)
                    } else {
                        null
                    },
                )
            }
            val cards = updatedWallet?.cards.orEmpty()
            if (cards.isNotEmpty()) {
                val targetCardId = _uiState.value.activeCarouselCardId
                    ?.takeIf { id -> cards.any { it.id == id } }
                    ?: cards.first().id
                selectCarouselCard(targetCardId, forceReload = true)
            } else {
                _uiState.update {
                    it.copy(
                        activeCarouselCardId = null,
                        activeCarouselCardItems = emptyList(),
                        isActiveCarouselCardLoading = false,
                    )
                }
            }
            val accounts = updatedWallet?.accounts.orEmpty()
            val selectedAccountId = _uiState.value.activeWalletAccountId
                ?.takeIf { id -> accounts.any { it.id == id } }
            if (selectedAccountId != null) {
                selectWalletAccount(selectedAccountId, forceReload = true)
            } else if (accounts.isEmpty()) {
                _uiState.update {
                    it.copy(
                        activeWalletAccountId = null,
                        activeWalletAccountItems = emptyList(),
                        isActiveWalletAccountLoading = false,
                    )
                }
            }
        }
    }

    fun selectWalletAccount(accountId: String, forceReload: Boolean = false) {
        val current = _uiState.value
        if (!forceReload && current.activeWalletAccountId == accountId && current.activeWalletAccountItems.isNotEmpty()) {
            return
        }
        val period = current.selectedPeriod
        walletAccountJob?.cancel()
        _uiState.update {
            it.copy(
                activeWalletAccountId = accountId,
                isActiveWalletAccountLoading = true,
            )
        }
        walletAccountJob = viewModelScope.launch {
            val result = financialRepository.refreshTransactions(
                period = period.apiValue,
                accountId = accountId,
                accountStatementView = true,
            )
            _uiState.update { state ->
                if (state.activeWalletAccountId != accountId) return@update state
                state.copy(
                    activeWalletAccountItems = result.data?.items ?: emptyList(),
                    isActiveWalletAccountLoading = false,
                )
            }
        }
    }

    fun selectCarouselCard(cardId: String, forceReload: Boolean = false) {
        val current = _uiState.value
        if (!forceReload && current.activeCarouselCardId == cardId && current.activeCarouselCardItems.isNotEmpty()) {
            return
        }
        val period = current.selectedPeriod
        carouselCardJob?.cancel()
        _uiState.update {
            it.copy(
                activeCarouselCardId = cardId,
                isActiveCarouselCardLoading = true,
            )
        }
        carouselCardJob = viewModelScope.launch {
            val result = financialRepository.refreshTransactions(
                period = period.apiValue,
                cardId = cardId,
            )
            _uiState.update { state ->
                if (state.activeCarouselCardId != cardId) return@update state
                state.copy(
                    activeCarouselCardItems = result.data?.items ?: emptyList(),
                    isActiveCarouselCardLoading = false,
                )
            }
        }
    }

    fun openAccountStatement(accountId: String, accountName: String) {
        val period = _uiState.value.selectedPeriod
        _uiState.update {
            it.copy(
                drilldownStatement = DrilldownStatementState(
                    title = accountName,
                    subtitle = "Extrato · ${period.shortLabelPtBr()}",
                    accountId = accountId,
                    period = period.apiValue,
                    isLoading = true,
                ),
            )
        }
        viewModelScope.launch {
            val result = financialRepository.refreshTransactions(
                period = period.apiValue,
                accountId = accountId,
                accountStatementView = true,
            )
            _uiState.update { state ->
                val current = state.drilldownStatement ?: return@update state
                state.copy(
                    drilldownStatement = current.copy(
                        isLoading = false,
                        items = result.data?.items ?: emptyList(),
                        errorMessage = result.error?.let(UserMessageMapper::mapAppError),
                    ),
                )
            }
        }
    }

    fun openCardInvoiceItems(cardId: String, cardName: String) {
        val period = _uiState.value.selectedPeriod
        _uiState.update {
            it.copy(
                drilldownStatement = DrilldownStatementState(
                    title = cardName,
                    subtitle = "Fatura · ${period.shortLabelPtBr()}",
                    cardId = cardId,
                    period = period.apiValue,
                    isLoading = true,
                ),
            )
        }
        viewModelScope.launch {
            val (txResult, invoicesResult) = coroutineScope {
                val txDef = async {
                    financialRepository.refreshTransactions(
                        period = period.apiValue,
                        cardId = cardId,
                    )
                }
                val invDef = async { financialRepository.fetchInvoices(period.apiValue) }
                txDef.await() to invDef.await()
            }
            val snapshot = (invoicesResult as? AppResult.Success)?.data
            val invoice = snapshot?.items?.firstOrNull { it.cardId == cardId }
            _uiState.update { state ->
                val current = state.drilldownStatement ?: return@update state
                state.copy(
                    drilldownStatement = current.copy(
                        isLoading = false,
                        items = txResult.data?.items ?: emptyList(),
                        invoice = invoice,
                        paymentAccounts = snapshot?.accounts ?: emptyList(),
                        errorMessage = txResult.error?.let(UserMessageMapper::mapAppError),
                    ),
                )
            }
        }
    }

    fun payCurrentInvoice(payload: CreateInvoicePaymentPayload) {
        val drill = _uiState.value.drilldownStatement ?: return
        val cardId = drill.cardId ?: return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    drilldownStatement = state.drilldownStatement?.copy(
                        isSubmittingPayment = true,
                        errorMessage = null,
                    ),
                )
            }
            when (val result = financialRepository.createInvoicePayment(cardId, drill.period, payload)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            feedbackMessage = "Pagamento de fatura registrado.",
                            successFeedbackTick = it.successFeedbackTick + 1,
                        )
                    }
                    openCardInvoiceItems(cardId, drill.title)
                    loadWallet()
                    loadDashboard()
                    loadTransactions()
                }
                is AppResult.Failure -> {
                    _uiState.update { state ->
                        state.copy(
                            drilldownStatement = state.drilldownStatement?.copy(
                                isSubmittingPayment = false,
                                errorMessage = UserMessageMapper.mapAppError(result.error),
                            ),
                        )
                    }
                }
            }
        }
    }

    fun undoCurrentInvoicePayment(paymentId: String) {
        val drill = _uiState.value.drilldownStatement ?: return
        val cardId = drill.cardId ?: return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    drilldownStatement = state.drilldownStatement?.copy(
                        isSubmittingPayment = true,
                        errorMessage = null,
                    ),
                )
            }
            when (val result = financialRepository.undoInvoicePayment(cardId, drill.period, paymentId)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(feedbackMessage = "Pagamento desfeito.") }
                    openCardInvoiceItems(cardId, drill.title)
                    loadWallet()
                    loadDashboard()
                    loadTransactions()
                }
                is AppResult.Failure -> {
                    _uiState.update { state ->
                        state.copy(
                            drilldownStatement = state.drilldownStatement?.copy(
                                isSubmittingPayment = false,
                                errorMessage = UserMessageMapper.mapAppError(result.error),
                            ),
                        )
                    }
                }
            }
        }
    }

    fun reopenCurrentInvoice() {
        val drill = _uiState.value.drilldownStatement ?: return
        val cardId = drill.cardId ?: return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    drilldownStatement = state.drilldownStatement?.copy(
                        isSubmittingPayment = true,
                        errorMessage = null,
                    ),
                )
            }
            when (val result = financialRepository.reopenInvoice(cardId, drill.period)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(feedbackMessage = "Fatura reaberta.") }
                    openCardInvoiceItems(cardId, drill.title)
                    loadWallet()
                    loadDashboard()
                    loadTransactions()
                }
                is AppResult.Failure -> {
                    _uiState.update { state ->
                        state.copy(
                            drilldownStatement = state.drilldownStatement?.copy(
                                isSubmittingPayment = false,
                                errorMessage = UserMessageMapper.mapAppError(result.error),
                            ),
                        )
                    }
                }
            }
        }
    }

    fun setDueRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { reminderPreferencesStore.setEnabled(enabled) }
    }

    fun setDueRemindersDaysBefore(days: Int) {
        viewModelScope.launch { reminderPreferencesStore.setDaysBefore(days) }
    }

    fun clearWalletEditorError() {
        _uiState.update { it.copy(walletEditorError = null) }
    }

    fun ensureActivePeopleLoaded() {
        if (_uiState.value.activePeople.isNotEmpty()) return
        viewModelScope.launch {
            val catalogs = composerRepository.readCachedCatalogs()
                ?: composerRepository.refreshCatalogs(_uiState.value.selectedPeriod.apiValue)
            val people = catalogs?.people.orEmpty().filter { it.status == "active" }
            if (people.isNotEmpty()) {
                _uiState.update { it.copy(activePeople = people) }
            }
        }
    }

    suspend fun previewAccountBalanceAdjustment(
        accountId: String,
        payload: AdjustAccountBalancePayload,
    ): AccountBalanceAdjustmentPreview? {
        return (financialRepository.previewAccountBalanceAdjustment(accountId, payload) as? AppResult.Success)?.data
    }

    fun addAccountYield(
        accountId: String,
        payload: AddAccountYieldPayload,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingWalletEntity = true, walletEditorError = null) }
            when (val result = financialRepository.addAccountYield(accountId, payload)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingWalletEntity = false,
                            walletEditorError = null,
                            feedbackMessage = "Rendimento adicionado.",
                            successFeedbackTick = it.successFeedbackTick + 1,
                        )
                    }
                    onSuccess()
                    loadWallet()
                    loadDashboard()
                    loadTransactions()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingWalletEntity = false,
                            walletEditorError = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun adjustAccountBalance(
        accountId: String,
        payload: AdjustAccountBalancePayload,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingWalletEntity = true, walletEditorError = null) }
            when (val result = financialRepository.adjustAccountBalance(accountId, payload)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingWalletEntity = false,
                            walletEditorError = null,
                            feedbackMessage = if (result.data.adjustmentCreated) {
                                "Saldo ajustado."
                            } else {
                                "O saldo já estava com esse valor."
                            },
                        )
                    }
                    onSuccess()
                    loadWallet()
                    loadDashboard()
                    loadTransactions()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingWalletEntity = false,
                            walletEditorError = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun adjustCardInvoice(
        cardId: String,
        payload: AdjustInvoicePayload,
        onSuccess: () -> Unit,
    ) {
        val period = _uiState.value.selectedPeriod.apiValue
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingWalletEntity = true, walletEditorError = null) }
            when (val result = financialRepository.adjustInvoice(cardId, period, payload)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingWalletEntity = false,
                            walletEditorError = null,
                            feedbackMessage = if (result.data.id != null) {
                                "Fatura ajustada."
                            } else {
                                "A fatura já estava com esse valor."
                            },
                        )
                    }
                    onSuccess()
                    loadWallet()
                    loadDashboard()
                    loadTransactions()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingWalletEntity = false,
                            walletEditorError = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun updateCardInvoiceDates(
        cardId: String,
        payload: UpdateInvoiceDatesPayload,
        onSuccess: () -> Unit,
    ) {
        val period = _uiState.value.selectedPeriod.apiValue
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingWalletEntity = true, walletEditorError = null) }
            when (val result = financialRepository.updateInvoiceDates(cardId, period, payload)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingWalletEntity = false,
                            walletEditorError = null,
                            feedbackMessage = "Datas da fatura atualizadas.",
                        )
                    }
                    onSuccess()
                    loadWallet()
                    loadDashboard()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingWalletEntity = false,
                            walletEditorError = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun saveAccount(
        accountId: String?,
        payload: UpsertAccountPayload,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingWalletEntity = true, walletEditorError = null) }
            val result = if (accountId == null) {
                financialRepository.createAccount(payload)
            } else {
                financialRepository.updateAccount(accountId, payload)
            }
            when (result) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingWalletEntity = false,
                            walletEditorError = null,
                            feedbackMessage = if (accountId == null) "Conta criada." else "Conta atualizada.",
                        )
                    }
                    onSuccess()
                    loadWallet()
                    loadDashboard()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingWalletEntity = false,
                            walletEditorError = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun deleteAccount(
        accountId: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingWalletEntity = true, walletEditorError = null) }
            when (val result = financialRepository.deleteAccount(accountId)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingWalletEntity = false,
                            walletEditorError = null,
                            feedbackMessage = "Conta removida.",
                        )
                    }
                    onSuccess()
                    loadWallet()
                    loadDashboard()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingWalletEntity = false,
                            walletEditorError = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun saveCard(
        cardId: String?,
        payload: UpsertCardPayload,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingWalletEntity = true, walletEditorError = null) }
            val result = if (cardId == null) {
                financialRepository.createCard(payload)
            } else {
                financialRepository.updateCard(cardId, payload)
            }
            when (result) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingWalletEntity = false,
                            walletEditorError = null,
                            feedbackMessage = if (cardId == null) "Cartão criado." else "Cartão atualizado.",
                        )
                    }
                    onSuccess()
                    loadWallet()
                    loadDashboard()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingWalletEntity = false,
                            walletEditorError = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun deleteCard(
        cardId: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingWalletEntity = true, walletEditorError = null) }
            when (val result = financialRepository.deleteCard(cardId)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingWalletEntity = false,
                            walletEditorError = null,
                            feedbackMessage = "Cartão removido.",
                        )
                    }
                    onSuccess()
                    loadWallet()
                    loadDashboard()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingWalletEntity = false,
                            walletEditorError = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun dismissDrilldownStatement() {
        _uiState.update { it.copy(drilldownStatement = null) }
    }

    // --- Settings / Session ---

    fun validateSessionNow(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _uiState.update { it.copy(sessionValidationStatus = SessionValidationStatus.VALIDATING) }
            }
            when (val outcome = authRepository.validateSession()) {
                is SessionValidationOutcome.Valid -> {
                    _uiState.update {
                        it.copy(
                            sessionValidationStatus = SessionValidationStatus.VALID,
                            feedbackMessage = if (!silent) "Sessão validada." else it.feedbackMessage,
                        )
                    }
                }

                is SessionValidationOutcome.OfflineOrDegraded -> {
                    _uiState.update {
                        it.copy(sessionValidationStatus = SessionValidationStatus.OFFLINE_CACHED)
                    }
                }

                SessionValidationOutcome.Expired -> {
                    _uiState.update { it.copy(sessionValidationStatus = SessionValidationStatus.EXPIRED) }
                    _events.emit(MainShellEvent.SessionExpired)
                }
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { authRepository.setThemeMode(mode) }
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

    fun signOut() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSigningOut = true) }
            runCatching { companionRepository.revokeAndClearOnSignOut() }
            runCatching { widgetSnapshotStore.clear() }
            runCatching { reminderPreferencesStore.clear() }
            authRepository.signOut(keepInstanceUrl = true)
            _uiState.update { it.copy(isSigningOut = false) }
            _events.emit(MainShellEvent.SignedOut)
        }
    }
}
