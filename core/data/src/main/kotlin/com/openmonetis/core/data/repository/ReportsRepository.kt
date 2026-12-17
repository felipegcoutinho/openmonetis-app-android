package com.openmonetis.core.data.repository

import com.openmonetis.core.data.preferences.AppPreferencesStore
import com.openmonetis.core.data.security.TokenStore
import com.openmonetis.core.database.CachedSnapshotEntity
import com.openmonetis.core.database.OpenMonetisDatabase
import com.openmonetis.core.model.AppError
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CategoryTrendsReport
import com.openmonetis.core.model.CommitmentsReport
import com.openmonetis.core.model.InstallmentsReport
import com.openmonetis.core.model.RecurringTransactionsReport
import com.openmonetis.core.network.OpenMonetisApiClient
import com.openmonetis.core.network.OpenMonetisJson
import com.openmonetis.core.network.fetchCategoryTrendsReport
import com.openmonetis.core.network.fetchCommitmentsReport
import com.openmonetis.core.network.fetchInstallmentsReport
import com.openmonetis.core.network.fetchRecurringTransactionsReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Read-only analytical reports (installments, recurring transactions and future commitments).
 * Each report is cached in Room so it opens instantly and stays readable offline; the API stays
 * the only source of every figure.
 */
class ReportsRepository(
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

    private suspend inline fun <reified T> refresh(
        key: String,
        crossinline fetch: suspend (baseUrl: String, token: String) -> AppResult<T>,
    ): CachedLoadResult<T> {
        val (baseUrl, token) = credentials()
            ?: return CachedLoadResult(null, fromCache = false, error = AppError.Unauthorized())
        return when (val result = fetch(baseUrl, token)) {
            is AppResult.Success -> {
                writeCache(key, result.data)
                CachedLoadResult(data = result.data, fromCache = false, error = null)
            }
            is AppResult.Failure -> {
                val cached = readCache<T>(key)
                CachedLoadResult(data = cached, fromCache = cached != null, error = result.error)
            }
        }
    }

    // --- Installments ---

    suspend fun readCachedInstallments(): InstallmentsReport? = readCache(INSTALLMENTS_KEY)

    suspend fun refreshInstallments(): CachedLoadResult<InstallmentsReport> =
        refresh(INSTALLMENTS_KEY) { baseUrl, token -> apiClient.fetchInstallmentsReport(baseUrl, token) }

    // --- Recurring transactions ---

    suspend fun readCachedRecurring(type: String): RecurringTransactionsReport? = readCache(recurringKey(type))

    suspend fun refreshRecurring(type: String): CachedLoadResult<RecurringTransactionsReport> =
        refresh(recurringKey(type)) { baseUrl, token ->
            apiClient.fetchRecurringTransactionsReport(baseUrl, token, type)
        }

    // --- Commitments ---

    suspend fun readCachedCommitments(startPeriod: String, endPeriod: String): CommitmentsReport? =
        readCache(commitmentsKey(startPeriod, endPeriod))

    suspend fun refreshCommitments(startPeriod: String, endPeriod: String): CachedLoadResult<CommitmentsReport> =
        refresh(commitmentsKey(startPeriod, endPeriod)) { baseUrl, token ->
            apiClient.fetchCommitmentsReport(baseUrl, token, startPeriod, endPeriod)
        }

    // --- Category trends ---

    suspend fun readCachedCategoryTrends(startPeriod: String, endPeriod: String): CategoryTrendsReport? =
        readCache(categoryTrendsKey(startPeriod, endPeriod))

    suspend fun refreshCategoryTrends(startPeriod: String, endPeriod: String): CachedLoadResult<CategoryTrendsReport> =
        refresh(categoryTrendsKey(startPeriod, endPeriod)) { baseUrl, token ->
            apiClient.fetchCategoryTrendsReport(baseUrl, token, startPeriod, endPeriod)
        }

    private companion object {
        const val INSTALLMENTS_KEY = "report:installments"
        fun recurringKey(type: String) = "report:recurring:$type"
        fun categoryTrendsKey(startPeriod: String, endPeriod: String) = "report:category-trends:$startPeriod:$endPeriod"
        fun commitmentsKey(startPeriod: String, endPeriod: String) = "report:commitments:$startPeriod:$endPeriod"
    }
}
