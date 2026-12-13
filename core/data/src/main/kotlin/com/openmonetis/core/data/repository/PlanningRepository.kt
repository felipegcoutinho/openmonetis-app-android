package com.openmonetis.core.data.repository

import com.openmonetis.core.data.preferences.AppPreferencesStore
import com.openmonetis.core.data.security.TokenStore
import com.openmonetis.core.database.CachedSnapshotEntity
import com.openmonetis.core.database.OpenMonetisDatabase
import com.openmonetis.core.model.AccountItem
import com.openmonetis.core.model.AppError
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.BudgetOverview
import com.openmonetis.core.model.CategoryItem
import com.openmonetis.core.model.CopyPreviousBudgetsResult
import com.openmonetis.core.model.CreateBudgetPayload
import com.openmonetis.core.model.CreateDebtPayload
import com.openmonetis.core.model.CreateGoalContributionPayload
import com.openmonetis.core.model.CreateGoalPayload
import com.openmonetis.core.model.DebtAgreementPayload
import com.openmonetis.core.model.DebtBalanceUpdatePayload
import com.openmonetis.core.model.DebtInstallmentPaymentPayload
import com.openmonetis.core.model.DebtItem
import com.openmonetis.core.model.DebtPaymentPayload
import com.openmonetis.core.model.DebtsSnapshot
import com.openmonetis.core.model.GoalContributionsSnapshot
import com.openmonetis.core.model.GoalItem
import com.openmonetis.core.model.UpdateBudgetRulePayload
import com.openmonetis.core.model.UpdateDebtPayload
import com.openmonetis.core.model.UpdateGoalPayload
import com.openmonetis.core.model.YearMonthPeriod
import com.openmonetis.core.network.OpenMonetisApiClient
import com.openmonetis.core.network.OpenMonetisJson
import com.openmonetis.core.network.copyPreviousBudgets
import com.openmonetis.core.network.createBudget
import com.openmonetis.core.network.createDebt
import com.openmonetis.core.network.createDebtAgreement
import com.openmonetis.core.network.createDebtPayment
import com.openmonetis.core.network.createGoal
import com.openmonetis.core.network.createGoalContribution
import com.openmonetis.core.network.deleteBudget
import com.openmonetis.core.network.deleteDebt
import com.openmonetis.core.network.deleteGoal
import com.openmonetis.core.network.deleteGoalContribution
import com.openmonetis.core.network.fetchAccounts
import com.openmonetis.core.network.fetchBudgetsOverview
import com.openmonetis.core.network.fetchCategories
import com.openmonetis.core.network.fetchDebtById
import com.openmonetis.core.network.fetchDebts
import com.openmonetis.core.network.fetchGoalContributions
import com.openmonetis.core.network.fetchGoals
import com.openmonetis.core.network.payDebtInstallment
import com.openmonetis.core.network.repeatBudget
import com.openmonetis.core.network.stopBudgetRule
import com.openmonetis.core.network.undoDebtLastChange
import com.openmonetis.core.network.updateBudgetAmount
import com.openmonetis.core.network.updateBudgetRule
import com.openmonetis.core.network.updateDebt
import com.openmonetis.core.network.updateDebtBalance
import com.openmonetis.core.network.updateGoal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class PlanningRepository(
    private val apiClient: OpenMonetisApiClient,
    private val tokenStore: TokenStore,
    private val preferencesStore: AppPreferencesStore,
    private val database: OpenMonetisDatabase,
) {
    private val cacheDao get() = database.cachedSnapshotDao()

    private suspend fun credentials(): Pair<String, String>? {
        val baseUrl = preferencesStore.state.first().instanceConfig?.baseUrl ?: return null
        val token = tokenStore.readSessionToken() ?: return null
        return baseUrl to token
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

    // --- Shared lookups (Accounts & Categories) ---

    suspend fun fetchActiveAccounts(period: String = YearMonthPeriod.current().apiValue): List<AccountItem> {
        val (baseUrl, token) = credentials() ?: return emptyList()
        return when (val result = apiClient.fetchAccounts(baseUrl, token, period)) {
            is AppResult.Success -> result.data.filterNot { it.isArchived }
            is AppResult.Failure -> readCache<WalletBundle>("wallet:$period")?.accounts.orEmpty()
        }
    }

    suspend fun fetchExpenseCategories(): List<CategoryItem> {
        val (baseUrl, token) = credentials() ?: return emptyList()
        return when (val result = apiClient.fetchCategories(baseUrl, token)) {
            is AppResult.Success -> result.data.filter { it.type == "expense" && !it.isSystem }
            is AppResult.Failure -> readCache<List<CategoryItem>>("org:categories")
                .orEmpty()
                .filter { it.type == "expense" && !it.isSystem }
        }
    }

    // --- Budgets ---

    suspend fun readCachedBudgets(period: String): BudgetOverview? = readCache("plan:budgets:$period")

    suspend fun refreshBudgets(period: String): CachedLoadResult<BudgetOverview> {
        val (baseUrl, token) = credentials()
            ?: return CachedLoadResult(null, fromCache = false, error = AppError.Unauthorized())
        return when (val result = apiClient.fetchBudgetsOverview(baseUrl, token, period)) {
            is AppResult.Success -> {
                writeCache("plan:budgets:$period", result.data)
                CachedLoadResult(data = result.data, fromCache = false, error = null)
            }
            is AppResult.Failure -> {
                val cached = readCachedBudgets(period)
                CachedLoadResult(data = cached, fromCache = cached != null, error = result.error)
            }
        }
    }

    suspend fun createBudget(payload: CreateBudgetPayload): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.createBudget(baseUrl, token, payload)
    }

    suspend fun updateBudgetAmount(budgetId: String, amount: Double): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.updateBudgetAmount(baseUrl, token, budgetId, amount)
    }

    suspend fun deleteBudget(budgetId: String): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.deleteBudget(baseUrl, token, budgetId)
    }

    suspend fun repeatBudget(budgetId: String): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.repeatBudget(baseUrl, token, budgetId)
    }

    suspend fun updateBudgetRule(ruleId: String, payload: UpdateBudgetRulePayload): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.updateBudgetRule(baseUrl, token, ruleId, payload)
    }

    suspend fun stopBudgetRule(ruleId: String, period: String): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.stopBudgetRule(baseUrl, token, ruleId, period)
    }

    suspend fun copyPreviousBudgets(
        period: String,
        sourceBudgetIds: List<String>,
        repeatMonthly: Boolean = false,
    ): AppResult<CopyPreviousBudgetsResult> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.copyPreviousBudgets(baseUrl, token, period, sourceBudgetIds, repeatMonthly)
    }

    // --- Goals ---

    suspend fun readCachedGoals(): List<GoalItem>? = readCache("plan:goals")

    suspend fun refreshGoals(): CachedLoadResult<List<GoalItem>> {
        val (baseUrl, token) = credentials()
            ?: return CachedLoadResult(null, fromCache = false, error = AppError.Unauthorized())
        return when (val result = apiClient.fetchGoals(baseUrl, token)) {
            is AppResult.Success -> {
                writeCache("plan:goals", result.data)
                CachedLoadResult(data = result.data, fromCache = false, error = null)
            }
            is AppResult.Failure -> {
                val cached = readCachedGoals()
                CachedLoadResult(data = cached, fromCache = cached != null, error = result.error)
            }
        }
    }

    suspend fun createGoal(payload: CreateGoalPayload): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.createGoal(baseUrl, token, payload)
    }

    suspend fun updateGoal(goalId: String, payload: UpdateGoalPayload): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.updateGoal(baseUrl, token, goalId, payload)
    }

    suspend fun deleteGoal(goalId: String): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.deleteGoal(baseUrl, token, goalId)
    }

    suspend fun fetchGoalContributions(goalId: String): AppResult<GoalContributionsSnapshot> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.fetchGoalContributions(baseUrl, token, goalId)
    }

    suspend fun createGoalContribution(
        goalId: String,
        payload: CreateGoalContributionPayload,
    ): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.createGoalContribution(baseUrl, token, goalId, payload)
    }

    suspend fun deleteGoalContribution(goalId: String, contributionId: String): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.deleteGoalContribution(baseUrl, token, goalId, contributionId)
    }

    // --- Debts ---

    suspend fun readCachedDebts(): DebtsSnapshot? = readCache("plan:debts")

    suspend fun refreshDebts(): CachedLoadResult<DebtsSnapshot> {
        val (baseUrl, token) = credentials()
            ?: return CachedLoadResult(null, fromCache = false, error = AppError.Unauthorized())
        return when (val result = apiClient.fetchDebts(baseUrl, token)) {
            is AppResult.Success -> {
                writeCache("plan:debts", result.data)
                CachedLoadResult(data = result.data, fromCache = false, error = null)
            }
            is AppResult.Failure -> {
                val cached = readCachedDebts()
                CachedLoadResult(data = cached, fromCache = cached != null, error = result.error)
            }
        }
    }

    suspend fun fetchDebtById(debtId: String): AppResult<DebtItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.fetchDebtById(baseUrl, token, debtId)
    }

    suspend fun createDebt(payload: CreateDebtPayload): AppResult<DebtItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.createDebt(baseUrl, token, payload)
    }

    suspend fun updateDebt(debtId: String, payload: UpdateDebtPayload): AppResult<DebtItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.updateDebt(baseUrl, token, debtId, payload)
    }

    suspend fun deleteDebt(debtId: String): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.deleteDebt(baseUrl, token, debtId)
    }

    suspend fun updateDebtBalance(debtId: String, payload: DebtBalanceUpdatePayload): AppResult<DebtItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.updateDebtBalance(baseUrl, token, debtId, payload)
    }

    suspend fun createDebtPayment(debtId: String, payload: DebtPaymentPayload): AppResult<DebtItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.createDebtPayment(baseUrl, token, debtId, payload)
    }

    suspend fun createDebtAgreement(debtId: String, payload: DebtAgreementPayload): AppResult<DebtItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.createDebtAgreement(baseUrl, token, debtId, payload)
    }

    suspend fun payDebtInstallment(
        debtId: String,
        installmentNumber: Int,
        payload: DebtInstallmentPaymentPayload,
    ): AppResult<DebtItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.payDebtInstallment(baseUrl, token, debtId, installmentNumber, payload)
    }

    suspend fun undoDebtLastChange(debtId: String): AppResult<DebtItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.undoDebtLastChange(baseUrl, token, debtId)
    }
}
