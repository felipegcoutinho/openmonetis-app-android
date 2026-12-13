package com.openmonetis.core.data.repository

import com.openmonetis.core.data.preferences.AppPreferencesStore
import com.openmonetis.core.data.preferences.WidgetSnapshotStore
import com.openmonetis.core.data.security.AppLockController
import com.openmonetis.core.data.security.TokenStore
import com.openmonetis.core.database.CachedSnapshotEntity
import com.openmonetis.core.database.OpenMonetisDatabase
import com.openmonetis.core.model.AccountBalanceAdjustmentPreview
import com.openmonetis.core.model.AccountBalanceAdjustmentResult
import com.openmonetis.core.model.AccountItem
import com.openmonetis.core.model.AddAccountYieldPayload
import com.openmonetis.core.model.AdjustAccountBalancePayload
import com.openmonetis.core.model.AdjustInvoicePayload
import com.openmonetis.core.model.AppError
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.AttachmentDownloadUrl
import com.openmonetis.core.model.BudgetOverview
import com.openmonetis.core.model.BudgetRuleReportSummary
import com.openmonetis.core.model.CardItem
import com.openmonetis.core.model.CreateInvoicePaymentPayload
import com.openmonetis.core.model.CreateTransactionRefundPayload
import com.openmonetis.core.model.DashboardAttentionItem
import com.openmonetis.core.model.DashboardBillsSnapshot
import com.openmonetis.core.model.DashboardInvoicesSnapshot
import com.openmonetis.core.model.DashboardSnapshot
import com.openmonetis.core.model.DashboardWidgetPreferences
import com.openmonetis.core.model.GoalItem
import com.openmonetis.core.model.InboxMatchesResult
import com.openmonetis.core.model.InboxPage
import com.openmonetis.core.model.InboxRuleItem
import com.openmonetis.core.model.InboxRuleSuggestion
import com.openmonetis.core.model.InvoiceAdjustmentResult
import com.openmonetis.core.model.InvoicePaymentResult
import com.openmonetis.core.model.NoteItem
import com.openmonetis.core.model.RecurringExpenseSummaryItem
import com.openmonetis.core.model.ReopenInvoiceResult
import com.openmonetis.core.model.TransactionActionScope
import com.openmonetis.core.model.TransactionAttachmentItem
import com.openmonetis.core.model.TransactionItem
import com.openmonetis.core.model.TransactionRefundResult
import com.openmonetis.core.model.TransactionsPage
import com.openmonetis.core.model.UpdateInvoiceDatesPayload
import com.openmonetis.core.model.UpdateTransactionPayload
import com.openmonetis.core.model.UpsertAccountPayload
import com.openmonetis.core.model.UpsertCardPayload
import com.openmonetis.core.model.UserPreferences
import com.openmonetis.core.model.WidgetAttentionPreview
import com.openmonetis.core.model.WidgetSnapshot
import com.openmonetis.core.model.YearMonthPeriod
import com.openmonetis.core.network.OpenMonetisApiClient
import com.openmonetis.core.network.OpenMonetisJson
import com.openmonetis.core.network.addAccountYield
import com.openmonetis.core.network.adjustAccountBalance
import com.openmonetis.core.network.adjustInvoice
import com.openmonetis.core.network.copyTransaction
import com.openmonetis.core.network.createAccount
import com.openmonetis.core.network.createCard
import com.openmonetis.core.network.createInvoicePayment
import com.openmonetis.core.network.createTransactionRefund
import com.openmonetis.core.network.deleteAccount
import com.openmonetis.core.network.deleteCard
import com.openmonetis.core.network.deleteTransaction
import com.openmonetis.core.network.detachTransactionAttachment
import com.openmonetis.core.network.discardInboxItem
import com.openmonetis.core.network.discardInboxItemsBatch
import com.openmonetis.core.network.fetchAccounts
import com.openmonetis.core.network.fetchAttachmentDownloadUrl
import com.openmonetis.core.network.fetchBills
import com.openmonetis.core.network.fetchBudgetRuleReport
import com.openmonetis.core.network.fetchBudgetsOverview
import com.openmonetis.core.network.fetchCards
import com.openmonetis.core.network.fetchDashboardAttention
import com.openmonetis.core.network.fetchDashboardSnapshot
import com.openmonetis.core.network.fetchDashboardWidgetPreferences
import com.openmonetis.core.network.fetchGoals
import com.openmonetis.core.network.fetchInboxMatches
import com.openmonetis.core.network.fetchInboxPage
import com.openmonetis.core.network.fetchInboxPendingCount
import com.openmonetis.core.network.fetchInboxRuleSuggestion
import com.openmonetis.core.network.fetchInboxRules
import com.openmonetis.core.network.fetchInvoices
import com.openmonetis.core.network.fetchNotes
import com.openmonetis.core.network.fetchPreferences
import com.openmonetis.core.network.fetchRecurringExpenses
import com.openmonetis.core.network.fetchTransactionAttachments
import com.openmonetis.core.network.fetchTransactionById
import com.openmonetis.core.network.fetchTransactions
import com.openmonetis.core.network.previewAccountBalanceAdjustment
import com.openmonetis.core.network.processInboxItem
import com.openmonetis.core.network.reopenInvoice
import com.openmonetis.core.network.resetDashboardWidgetPreferences
import com.openmonetis.core.network.restoreInboxItem
import com.openmonetis.core.network.settleRecurringOccurrence
import com.openmonetis.core.network.settleTransaction
import com.openmonetis.core.network.settleTransactionsBatch
import com.openmonetis.core.network.undoInvoicePayment
import com.openmonetis.core.network.updateAccount
import com.openmonetis.core.network.updateCard
import com.openmonetis.core.network.updateDashboardWidgetPreferences
import com.openmonetis.core.network.updateInvoiceDates
import com.openmonetis.core.network.updateMobileShortcutPreference
import com.openmonetis.core.network.updateTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable

@Serializable
data class DashboardBundle(
    val snapshot: DashboardSnapshot,
    val attention: List<DashboardAttentionItem>,
    val widgetPreferences: DashboardWidgetPreferences = DashboardWidgetPreferences(),
    val invoices: DashboardInvoicesSnapshot? = null,
    val bills: DashboardBillsSnapshot? = null,
    val budgets: BudgetOverview? = null,
    val goals: List<GoalItem> = emptyList(),
    val budgetRule: BudgetRuleReportSummary? = null,
    val recurringExpenses: List<RecurringExpenseSummaryItem> = emptyList(),
    val recentNotes: List<NoteItem> = emptyList(),
    val inboxPendingCount: Int = 0,
)

@Serializable
data class WalletBundle(
    val period: String,
    val accounts: List<AccountItem>,
    val cards: List<CardItem>,
)

data class CachedLoadResult<T>(
    val data: T?,
    val fromCache: Boolean,
    val error: AppError? = null,
)

class FinancialRepository(
    private val apiClient: OpenMonetisApiClient,
    private val tokenStore: TokenStore,
    private val preferencesStore: AppPreferencesStore,
    private val database: OpenMonetisDatabase,
    private val appLockController: AppLockController,
    private val widgetSnapshotStore: WidgetSnapshotStore? = null,
) {
    private val cacheDao get() = database.cachedSnapshotDao()

    private val _sessionExpiredEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionExpiredEvents: SharedFlow<Unit> = _sessionExpiredEvents.asSharedFlow()

    private suspend fun credentials(): Pair<String, String>? {
        val baseUrl = preferencesStore.state.first().instanceConfig?.baseUrl ?: return null
        val token = tokenStore.readSessionToken() ?: return null
        return baseUrl to token
    }

    private suspend fun handleUnauthorizedIfNeeded(error: AppError) {
        if (error is AppError.Unauthorized) {
            tokenStore.clearSessionToken()
            preferencesStore.clearSessionPreservingInstance()
            appLockController.reset()
            _sessionExpiredEvents.tryEmit(Unit)
        }
    }

    private suspend inline fun <reified T> readCache(key: String): T? = withContext(Dispatchers.Default) {
        val entity = cacheDao.findByKey(key) ?: return@withContext null
        runCatching { OpenMonetisJson.decodeFromString<T>(entity.payloadJson) }.getOrNull()
    }

    private suspend inline fun <reified T> writeCache(key: String, value: T) = withContext(Dispatchers.Default) {
        val encoded = runCatching { OpenMonetisJson.encodeToString(value) }.getOrNull() ?: return@withContext
        cacheDao.upsert(
            CachedSnapshotEntity(
                cacheKey = key,
                payloadJson = encoded,
                updatedAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun fetchUserPreferences(): AppResult<UserPreferences> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return when (val result = apiClient.fetchPreferences(baseUrl, token)) {
            is AppResult.Success -> {
                writeCache("preferences", result.data)
                result
            }
            is AppResult.Failure -> {
                handleUnauthorizedIfNeeded(result.error)
                readCache<UserPreferences>("preferences")?.let { AppResult.Success(it) } ?: result
            }
        }
    }

    suspend fun updateMobileShortcut(mobileShortcut: String): AppResult<UserPreferences> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return when (val result = apiClient.updateMobileShortcutPreference(baseUrl, token, mobileShortcut)) {
            is AppResult.Success -> {
                writeCache("preferences", result.data)
                result
            }
            is AppResult.Failure -> {
                handleUnauthorizedIfNeeded(result.error)
                result
            }
        }
    }

    suspend fun readCachedDashboard(period: String): DashboardBundle? =
        readCache("dashboard:$period")

    suspend fun refreshDashboard(period: String): CachedLoadResult<DashboardBundle> {
        val (baseUrl, token) = credentials()
            ?: return CachedLoadResult(null, fromCache = false, error = AppError.Unauthorized())

        val (
            snapshotResult,
            attentionResult,
            prefsResult,
            invoicesResult,
            billsResult,
            budgetsResult,
            goalsResult,
            budgetRuleResult,
            recurringResult,
            notesResult,
            inboxCountResult,
        ) = coroutineScope {
            val snapshotDef = async { apiClient.fetchDashboardSnapshot(baseUrl, token, period) }
            val attentionDef = async { apiClient.fetchDashboardAttention(baseUrl, token, period) }
            val prefsDef = async { apiClient.fetchDashboardWidgetPreferences(baseUrl, token) }
            val invoicesDef = async { apiClient.fetchInvoices(baseUrl, token, period) }
            val billsDef = async { apiClient.fetchBills(baseUrl, token, period) }
            val budgetsDef = async { apiClient.fetchBudgetsOverview(baseUrl, token, period) }
            val goalsDef = async { apiClient.fetchGoals(baseUrl, token) }
            val budgetRuleDef = async { apiClient.fetchBudgetRuleReport(baseUrl, token, period) }
            val recurringDef = async { apiClient.fetchRecurringExpenses(baseUrl, token, period) }
            val notesDef = async { apiClient.fetchNotes(baseUrl, token, status = "active", limit = 5) }
            val inboxDef = async { apiClient.fetchInboxPendingCount(baseUrl, token) }

            DashboardFetchTuple(
                snapshot = snapshotDef.await(),
                attention = attentionDef.await(),
                prefs = prefsDef.await(),
                invoices = invoicesDef.await(),
                bills = billsDef.await(),
                budgets = budgetsDef.await(),
                goals = goalsDef.await(),
                budgetRule = budgetRuleDef.await(),
                recurring = recurringDef.await(),
                notes = notesDef.await(),
                inboxCount = inboxDef.await(),
            )
        }

        return when (snapshotResult) {
            is AppResult.Success -> {
                val attention = (attentionResult as? AppResult.Success)?.data ?: emptyList()
                val prefs = (prefsResult as? AppResult.Success)?.data ?: DashboardWidgetPreferences()
                val bundle = DashboardBundle(
                    snapshot = snapshotResult.data,
                    attention = attention,
                    widgetPreferences = prefs,
                    invoices = (invoicesResult as? AppResult.Success)?.data,
                    bills = (billsResult as? AppResult.Success)?.data,
                    budgets = (budgetsResult as? AppResult.Success)?.data,
                    goals = (goalsResult as? AppResult.Success)?.data ?: emptyList(),
                    budgetRule = (budgetRuleResult as? AppResult.Success)?.data,
                    recurringExpenses = (recurringResult as? AppResult.Success)?.data ?: emptyList(),
                    recentNotes = (notesResult as? AppResult.Success)?.data?.items ?: emptyList(),
                    inboxPendingCount = (inboxCountResult as? AppResult.Success)?.data ?: 0,
                )
                writeCache("dashboard:$period", bundle)
                if (period == YearMonthPeriod.current().apiValue) {
                    updateWidgetSnapshotFromDashboard(bundle)
                }
                CachedLoadResult(data = bundle, fromCache = false, error = null)
            }

            is AppResult.Failure -> {
                handleUnauthorizedIfNeeded(snapshotResult.error)
                val cached = readCachedDashboard(period)
                CachedLoadResult(data = cached, fromCache = cached != null, error = snapshotResult.error)
            }
        }
    }

    suspend fun updateDashboardWidgetPreferences(
        preferences: DashboardWidgetPreferences,
    ): AppResult<DashboardWidgetPreferences> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.updateDashboardWidgetPreferences(baseUrl, token, preferences)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun resetDashboardWidgetPreferences(): AppResult<DashboardWidgetPreferences> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.resetDashboardWidgetPreferences(baseUrl, token)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun readCachedTransactions(period: String): TransactionsPage? =
        readCache("transactions:$period")

    suspend fun refreshTransactions(
        period: String,
        query: String? = null,
        type: String? = null,
        condition: String? = null,
        paymentMethod: String? = null,
        settlement: String? = null,
        sort: String? = null,
        personId: String? = null,
        categoryId: String? = null,
        accountId: String? = null,
        cardId: String? = null,
        isDivided: Boolean = false,
        hasAttachments: Boolean = false,
        accountStatementView: Boolean = false,
    ): CachedLoadResult<TransactionsPage> {
        val (baseUrl, token) = credentials()
            ?: return CachedLoadResult(null, fromCache = false, error = AppError.Unauthorized())

        val isDefaultList = query.isNullOrBlank() &&
            type == null &&
            condition == null &&
            paymentMethod == null &&
            settlement == null &&
            sort == null &&
            personId == null &&
            categoryId == null &&
            accountId == null &&
            cardId == null &&
            !isDivided &&
            !hasAttachments
        val result = apiClient.fetchTransactions(
            baseUrl = baseUrl,
            sessionToken = token,
            period = period,
            query = query,
            type = type,
            condition = condition,
            paymentMethod = paymentMethod,
            settlement = settlement,
            sort = sort,
            personId = personId,
            categoryId = categoryId,
            accountId = accountId,
            cardId = cardId,
            isDivided = isDivided,
            hasAttachments = hasAttachments,
            accountStatementView = accountStatementView,
        )

        return when (result) {
            is AppResult.Success -> {
                if (isDefaultList) writeCache("transactions:$period", result.data)
                CachedLoadResult(data = result.data, fromCache = false, error = null)
            }

            is AppResult.Failure -> {
                handleUnauthorizedIfNeeded(result.error)
                val cached = if (isDefaultList) readCachedTransactions(period) else null
                CachedLoadResult(data = cached, fromCache = cached != null, error = result.error)
            }
        }
    }

    suspend fun toggleTransactionSettlement(
        item: TransactionItem,
        targetSettled: Boolean,
    ): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = when {
            item.recordId != null -> apiClient.settleTransaction(
                baseUrl = baseUrl,
                sessionToken = token,
                recordId = item.recordId!!,
                isSettled = targetSettled,
            )

            item.recurringRuleId != null -> apiClient.settleRecurringOccurrence(
                baseUrl = baseUrl,
                sessionToken = token,
                recurringRuleId = item.recurringRuleId!!,
                purchaseDate = item.purchaseDate,
                isSettled = targetSettled,
            )

            else -> AppResult.Failure(AppError.Unknown("Transaction cannot be settled"))
        }
        if (result is AppResult.Failure) {
            handleUnauthorizedIfNeeded(result.error)
        }
        return result
    }

    suspend fun settleTransactionsBatch(
        items: List<TransactionItem>,
        targetSettled: Boolean,
    ): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val settleable = items.filter { it.canToggleSettlement }
        if (settleable.isEmpty()) return AppResult.Success(Unit)

        val recordIds = settleable.mapNotNull { it.recordId }.distinct()
        if (recordIds.isNotEmpty()) {
            val batchResult = apiClient.settleTransactionsBatch(
                baseUrl = baseUrl,
                sessionToken = token,
                recordIds = recordIds,
                isSettled = targetSettled,
            )
            if (batchResult is AppResult.Failure) {
                handleUnauthorizedIfNeeded(batchResult.error)
                return batchResult
            }
        }

        val recurringItems = settleable.filter { it.recordId == null && it.recurringRuleId != null }
        for (recurring in recurringItems) {
            val recurringResult = apiClient.settleRecurringOccurrence(
                baseUrl = baseUrl,
                sessionToken = token,
                recurringRuleId = recurring.recurringRuleId!!,
                purchaseDate = recurring.purchaseDate,
                isSettled = targetSettled,
            )
            if (recurringResult is AppResult.Failure) {
                handleUnauthorizedIfNeeded(recurringResult.error)
                return recurringResult
            }
        }

        return AppResult.Success(Unit)
    }

    suspend fun readCachedWallet(period: String): WalletBundle? =
        readCache("wallet:$period")

    suspend fun refreshWallet(period: String): CachedLoadResult<WalletBundle> {
        val (baseUrl, token) = credentials()
            ?: return CachedLoadResult(null, fromCache = false, error = AppError.Unauthorized())

        val (accountsResult, cardsResult) = coroutineScope {
            val accountsDeferred = async { apiClient.fetchAccounts(baseUrl, token, period) }
            val cardsDeferred = async { apiClient.fetchCards(baseUrl, token, period) }
            accountsDeferred.await() to cardsDeferred.await()
        }

        val firstError = (accountsResult as? AppResult.Failure)?.error
            ?: (cardsResult as? AppResult.Failure)?.error

        return if (accountsResult is AppResult.Success && cardsResult is AppResult.Success) {
            val bundle = WalletBundle(
                period = period,
                accounts = accountsResult.data.filterNot { it.isArchived },
                cards = cardsResult.data,
            )
            writeCache("wallet:$period", bundle)
            CachedLoadResult(data = bundle, fromCache = false, error = null)
        } else {
            if (firstError != null) handleUnauthorizedIfNeeded(firstError)
            val cached = readCachedWallet(period)
            CachedLoadResult(data = cached, fromCache = cached != null, error = firstError)
        }
    }

    suspend fun createAccount(payload: UpsertAccountPayload): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.createAccount(baseUrl, token, payload)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun updateAccount(accountId: String, payload: UpsertAccountPayload): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.updateAccount(baseUrl, token, accountId, payload)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun deleteAccount(accountId: String): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.deleteAccount(baseUrl, token, accountId)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun createCard(payload: UpsertCardPayload): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.createCard(baseUrl, token, payload)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun updateCard(cardId: String, payload: UpsertCardPayload): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.updateCard(baseUrl, token, cardId, payload)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun deleteCard(cardId: String): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.deleteCard(baseUrl, token, cardId)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun fetchInboxPendingCount(): Int? {
        val (baseUrl, token) = credentials() ?: return null
        return when (val result = apiClient.fetchInboxPendingCount(baseUrl, token)) {
            is AppResult.Success -> {
                widgetSnapshotStore?.updateInboxCount(result.data)
                result.data
            }
            is AppResult.Failure -> {
                handleUnauthorizedIfNeeded(result.error)
                readCache<InboxPage>("inbox:pending")?.counts?.pending
            }
        }
    }

    suspend fun readCachedInbox(status: String): InboxPage? =
        readCache("inbox:$status")

    suspend fun refreshInbox(status: String = "pending"): CachedLoadResult<InboxPage> {
        val (baseUrl, token) = credentials()
            ?: return CachedLoadResult(null, fromCache = false, error = AppError.Unauthorized())

        return when (val result = apiClient.fetchInboxPage(baseUrl, token, status = status)) {
            is AppResult.Success -> {
                writeCache("inbox:$status", result.data)
                CachedLoadResult(data = result.data, fromCache = false, error = null)
            }

            is AppResult.Failure -> {
                handleUnauthorizedIfNeeded(result.error)
                val cached = readCachedInbox(status)
                CachedLoadResult(data = cached, fromCache = cached != null, error = result.error)
            }
        }
    }

    suspend fun fetchInboxMatches(inboxId: String): AppResult<InboxMatchesResult> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.fetchInboxMatches(baseUrl, token, inboxId)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun reconcileInboxItem(inboxId: String, transactionId: String): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.processInboxItem(baseUrl, token, inboxId, transactionId)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun discardInboxItem(inboxId: String): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.discardInboxItem(baseUrl, token, inboxId)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun discardInboxItemsBatch(inboxIds: List<String>): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val uniqueIds = inboxIds.distinct()
        if (uniqueIds.isEmpty()) return AppResult.Success(Unit)
        val result = apiClient.discardInboxItemsBatch(baseUrl, token, uniqueIds)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun restoreInboxItem(inboxId: String): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.restoreInboxItem(baseUrl, token, inboxId)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    // --- Transaction detail, edit, delete, copy, refund, attachments ---

    suspend fun fetchTransactionDetail(recordId: String): AppResult<TransactionItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.fetchTransactionById(baseUrl, token, recordId)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun updateTransaction(
        recordId: String,
        payload: UpdateTransactionPayload,
        scope: TransactionActionScope = TransactionActionScope.SINGLE,
    ): AppResult<TransactionItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.updateTransaction(baseUrl, token, recordId, payload, scope)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun deleteTransaction(
        recordId: String,
        scope: TransactionActionScope = TransactionActionScope.SINGLE,
    ): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.deleteTransaction(baseUrl, token, recordId, scope)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun copyTransaction(recordId: String): AppResult<TransactionItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.copyTransaction(baseUrl, token, recordId)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun createTransactionRefund(
        recordId: String,
        payload: CreateTransactionRefundPayload,
    ): AppResult<TransactionRefundResult> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.createTransactionRefund(baseUrl, token, recordId, payload)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun fetchTransactionAttachments(transactionId: String): AppResult<List<TransactionAttachmentItem>> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.fetchTransactionAttachments(baseUrl, token, transactionId)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun fetchAttachmentDownloadUrl(
        attachmentId: String,
        disposition: String = "inline",
    ): AppResult<AttachmentDownloadUrl> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.fetchAttachmentDownloadUrl(baseUrl, token, attachmentId, disposition)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun detachTransactionAttachment(
        transactionId: String,
        attachmentId: String,
    ): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.detachTransactionAttachment(baseUrl, token, transactionId, attachmentId)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    // --- Invoices ---

    suspend fun fetchInvoices(period: String): AppResult<DashboardInvoicesSnapshot> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.fetchInvoices(baseUrl, token, period)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun createInvoicePayment(
        cardId: String,
        period: String,
        payload: CreateInvoicePaymentPayload,
    ): AppResult<InvoicePaymentResult> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.createInvoicePayment(baseUrl, token, cardId, period, payload)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun undoInvoicePayment(
        cardId: String,
        period: String,
        paymentId: String,
    ): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.undoInvoicePayment(baseUrl, token, cardId, period, paymentId)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun reopenInvoice(
        cardId: String,
        period: String,
    ): AppResult<ReopenInvoiceResult> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.reopenInvoice(baseUrl, token, cardId, period)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun adjustInvoice(
        cardId: String,
        period: String,
        payload: AdjustInvoicePayload,
    ): AppResult<InvoiceAdjustmentResult> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.adjustInvoice(baseUrl, token, cardId, period, payload)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun updateInvoiceDates(
        cardId: String,
        period: String,
        payload: UpdateInvoiceDatesPayload,
    ): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.updateInvoiceDates(baseUrl, token, cardId, period, payload)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    // --- Account Balance & Yield ---

    suspend fun addAccountYield(
        accountId: String,
        payload: AddAccountYieldPayload,
    ): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.addAccountYield(baseUrl, token, accountId, payload)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun previewAccountBalanceAdjustment(
        accountId: String,
        payload: AdjustAccountBalancePayload,
    ): AppResult<AccountBalanceAdjustmentPreview> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.previewAccountBalanceAdjustment(baseUrl, token, accountId, payload)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun adjustAccountBalance(
        accountId: String,
        payload: AdjustAccountBalancePayload,
    ): AppResult<AccountBalanceAdjustmentResult> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.adjustAccountBalance(baseUrl, token, accountId, payload)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    // --- Inbox Rules ---

    suspend fun fetchInboxRules(): AppResult<List<InboxRuleItem>> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.fetchInboxRules(baseUrl, token)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun fetchInboxRuleSuggestion(inboxItemId: String): AppResult<InboxRuleSuggestion> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.fetchInboxRuleSuggestion(baseUrl, token, inboxItemId)
        if (result is AppResult.Failure) handleUnauthorizedIfNeeded(result.error)
        return result
    }

    suspend fun syncWidgetHideValues(hideValues: Boolean) {
        widgetSnapshotStore?.updateHideValues(hideValues)
    }

    private suspend fun updateWidgetSnapshotFromDashboard(bundle: DashboardBundle) {
        val store = widgetSnapshotStore ?: return
        val previous = store.readSnapshot()
        val cachedPrefs = readCache<UserPreferences>("preferences")
        val hideValues = previous?.hideValues ?: cachedPrefs?.hideValuesOnStart ?: false
        val inboxCount = bundle.attention.firstOrNull { it.kind == "inbox" }?.count
            ?: previous?.inboxPendingCount
            ?: 0
        val previews = bundle.attention
            .filter { it.kind != "inbox" }
            .take(3)
            .map { item ->
                WidgetAttentionPreview(
                    id = item.id,
                    kind = item.kind,
                    title = item.title?.takeIf { it.isNotBlank() } ?: when (item.kind) {
                        "invoice" -> "Fatura"
                        "bill" -> "Conta a pagar"
                        else -> "Atenção"
                    },
                    amount = item.amount,
                    dueDate = item.dueDate,
                    daysUntilDue = item.daysUntilDue,
                    severity = item.severity,
                )
            }
        store.saveSnapshot(
            WidgetSnapshot(
                period = bundle.snapshot.metrics.period,
                totalBalance = bundle.snapshot.accounts.totalBalance,
                projectedBalance = bundle.snapshot.metrics.projected.current,
                inboxPendingCount = inboxCount,
                hideValues = hideValues,
                attentionItems = previews,
                updatedAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }
}

private data class DashboardFetchTuple(
    val snapshot: AppResult<DashboardSnapshot>,
    val attention: AppResult<List<DashboardAttentionItem>>,
    val prefs: AppResult<DashboardWidgetPreferences>,
    val invoices: AppResult<DashboardInvoicesSnapshot>,
    val bills: AppResult<DashboardBillsSnapshot>,
    val budgets: AppResult<BudgetOverview>,
    val goals: AppResult<List<GoalItem>>,
    val budgetRule: AppResult<BudgetRuleReportSummary>,
    val recurring: AppResult<List<RecurringExpenseSummaryItem>>,
    val notes: AppResult<com.openmonetis.core.model.NotesPage>,
    val inboxCount: AppResult<Int>,
)
