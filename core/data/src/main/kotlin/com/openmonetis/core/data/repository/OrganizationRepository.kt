package com.openmonetis.core.data.repository

import com.openmonetis.core.data.preferences.AppPreferencesStore
import com.openmonetis.core.data.security.TokenStore
import com.openmonetis.core.database.CachedSnapshotEntity
import com.openmonetis.core.database.OpenMonetisDatabase
import com.openmonetis.core.model.AppError
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.AttachmentDownloadUrl
import com.openmonetis.core.model.AttachmentsGalleryPage
import com.openmonetis.core.model.BudgetOverview
import com.openmonetis.core.model.CategoryItem
import com.openmonetis.core.model.CategoryTrendsReport
import com.openmonetis.core.model.CreatePersonSettlementPayload
import com.openmonetis.core.model.DashboardCategoryBreakdown
import com.openmonetis.core.model.PersonFinancialSummary
import com.openmonetis.core.model.PersonItem
import com.openmonetis.core.model.PersonSettlementRecord
import com.openmonetis.core.model.PersonSettlementSnapshot
import com.openmonetis.core.model.PersonSettlementsSummary
import com.openmonetis.core.model.TagItem
import com.openmonetis.core.model.TagsReport
import com.openmonetis.core.model.TransactionsPage
import com.openmonetis.core.model.UpdateTagPayload
import com.openmonetis.core.model.UpsertCategoryPayload
import com.openmonetis.core.model.UpsertPersonPayload
import com.openmonetis.core.network.OpenMonetisApiClient
import com.openmonetis.core.network.OpenMonetisJson
import com.openmonetis.core.network.createCategory
import com.openmonetis.core.network.createPerson
import com.openmonetis.core.network.createPersonSettlement
import com.openmonetis.core.network.createTag
import com.openmonetis.core.network.deleteAttachment
import com.openmonetis.core.network.deleteCategory
import com.openmonetis.core.network.deletePerson
import com.openmonetis.core.network.deletePersonSettlement
import com.openmonetis.core.network.deleteTag
import com.openmonetis.core.network.fetchAttachmentDownloadUrl
import com.openmonetis.core.network.fetchAttachmentsGallery
import com.openmonetis.core.network.fetchBudgetsOverview
import com.openmonetis.core.network.fetchCategories
import com.openmonetis.core.network.fetchCategoryTrends
import com.openmonetis.core.network.fetchDashboardCategoryBreakdown
import com.openmonetis.core.network.fetchPeople
import com.openmonetis.core.network.fetchPersonSettlementSnapshot
import com.openmonetis.core.network.fetchPersonSettlementsSummary
import com.openmonetis.core.network.fetchPersonSummary
import com.openmonetis.core.network.fetchTags
import com.openmonetis.core.network.fetchTagsReport
import com.openmonetis.core.network.fetchTransactions
import com.openmonetis.core.network.updateCategory
import com.openmonetis.core.network.updatePerson
import com.openmonetis.core.network.updateTag
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
data class TagsWithReportBundle(
    val period: String,
    val tags: List<TagItem>,
    val report: TagsReport,
)

class OrganizationRepository(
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

    // --- People ---

    suspend fun readCachedPeople(): List<PersonItem>? = readCache("org:people")

    suspend fun refreshPeople(): CachedLoadResult<List<PersonItem>> {
        val (baseUrl, token) = credentials()
            ?: return CachedLoadResult(null, fromCache = false, error = AppError.Unauthorized())
        return when (val result = apiClient.fetchPeople(baseUrl, token)) {
            is AppResult.Success -> {
                writeCache("org:people", result.data)
                CachedLoadResult(data = result.data, fromCache = false, error = null)
            }
            is AppResult.Failure -> {
                val cached = readCachedPeople()
                CachedLoadResult(data = cached, fromCache = cached != null, error = result.error)
            }
        }
    }

    suspend fun fetchPersonSummary(personId: String, period: String): AppResult<PersonFinancialSummary> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.fetchPersonSummary(baseUrl, token, personId, period)
    }

    suspend fun createPerson(payload: UpsertPersonPayload): AppResult<PersonItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.createPerson(baseUrl, token, payload)
    }

    suspend fun updatePerson(personId: String, payload: UpsertPersonPayload): AppResult<PersonItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.updatePerson(baseUrl, token, personId, payload)
    }

    suspend fun deletePerson(personId: String): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.deletePerson(baseUrl, token, personId)
    }

    suspend fun fetchPersonSettlementsSummary(period: String): AppResult<PersonSettlementsSummary> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.fetchPersonSettlementsSummary(baseUrl, token, period)
    }

    suspend fun fetchPersonSettlementSnapshot(
        personId: String,
        period: String,
    ): AppResult<PersonSettlementSnapshot> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.fetchPersonSettlementSnapshot(baseUrl, token, personId, period)
    }

    suspend fun createPersonSettlement(
        payload: CreatePersonSettlementPayload,
    ): AppResult<PersonSettlementRecord> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.createPersonSettlement(baseUrl, token, payload)
    }

    suspend fun deletePersonSettlement(settlementId: String): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.deletePersonSettlement(baseUrl, token, settlementId)
    }

    suspend fun fetchPersonTransactions(
        personId: String,
        period: String,
    ): AppResult<TransactionsPage> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.fetchTransactions(
            baseUrl = baseUrl,
            sessionToken = token,
            period = period,
            personId = personId,
            pageSize = 50,
        )
    }

    // --- Categories ---

    suspend fun readCachedCategories(): List<CategoryItem>? = readCache("org:categories")

    suspend fun refreshCategories(): CachedLoadResult<List<CategoryItem>> {
        val (baseUrl, token) = credentials()
            ?: return CachedLoadResult(null, fromCache = false, error = AppError.Unauthorized())
        return when (val result = apiClient.fetchCategories(baseUrl, token)) {
            is AppResult.Success -> {
                writeCache("org:categories", result.data)
                CachedLoadResult(data = result.data, fromCache = false, error = null)
            }
            is AppResult.Failure -> {
                val cached = readCachedCategories()
                CachedLoadResult(data = cached, fromCache = cached != null, error = result.error)
            }
        }
    }

    suspend fun createCategory(payload: UpsertCategoryPayload): AppResult<CategoryItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.createCategory(baseUrl, token, payload)
    }

    suspend fun updateCategory(categoryId: String, payload: UpsertCategoryPayload): AppResult<CategoryItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.updateCategory(baseUrl, token, categoryId, payload)
    }

    suspend fun deleteCategory(categoryId: String): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.deleteCategory(baseUrl, token, categoryId)
    }

    suspend fun fetchCategoryMonthBreakdown(period: String): AppResult<DashboardCategoryBreakdown> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.fetchDashboardCategoryBreakdown(baseUrl, token, period)
    }

    suspend fun fetchCategoryBudgets(period: String): AppResult<BudgetOverview> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.fetchBudgetsOverview(baseUrl, token, period)
    }

    suspend fun fetchCategoryTrends(
        categoryId: String,
        period: String,
        personScope: String = "admin",
    ): AppResult<CategoryTrendsReport> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.fetchCategoryTrends(baseUrl, token, categoryId, period, personScope)
    }

    suspend fun fetchCategoryTransactions(
        categoryId: String,
        period: String,
        personId: String? = null,
    ): AppResult<TransactionsPage> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.fetchTransactions(
            baseUrl = baseUrl,
            sessionToken = token,
            period = period,
            categoryId = categoryId,
            personId = personId,
            pageSize = 50,
        )
    }

    // --- Tags ---

    suspend fun readCachedTagsBundle(period: String): TagsWithReportBundle? = readCache("org:tags:$period")

    suspend fun refreshTagsWithReport(period: String): CachedLoadResult<TagsWithReportBundle> {
        val (baseUrl, token) = credentials()
            ?: return CachedLoadResult(null, fromCache = false, error = AppError.Unauthorized())
        val (tagsResult, reportResult) = coroutineScope {
            val tagsDef = async { apiClient.fetchTags(baseUrl, token) }
            val reportDef = async { apiClient.fetchTagsReport(baseUrl, token, period) }
            tagsDef.await() to reportDef.await()
        }
        return when (tagsResult) {
            is AppResult.Success -> {
                val report = (reportResult as? AppResult.Success)?.data ?: TagsReport(period = period)
                val bundle = TagsWithReportBundle(period = period, tags = tagsResult.data, report = report)
                writeCache("org:tags:$period", bundle)
                CachedLoadResult(data = bundle, fromCache = false, error = null)
            }
            is AppResult.Failure -> {
                val cached = readCachedTagsBundle(period)
                CachedLoadResult(data = cached, fromCache = cached != null, error = tagsResult.error)
            }
        }
    }

    suspend fun createTag(name: String, color: String): AppResult<TagItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.createTag(baseUrl, token, name, color)
    }

    suspend fun updateTag(tagId: String, payload: UpdateTagPayload): AppResult<TagItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.updateTag(baseUrl, token, tagId, payload)
    }

    suspend fun deleteTag(tagId: String): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.deleteTag(baseUrl, token, tagId)
    }

    suspend fun fetchTagTransactions(tagId: String, period: String): AppResult<TransactionsPage> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.fetchTransactions(
            baseUrl = baseUrl,
            sessionToken = token,
            period = period,
            tagId = tagId,
            pageSize = 50,
        )
    }

    // --- Attachments ---

    suspend fun readCachedAttachments(period: String): AttachmentsGalleryPage? = readCache("org:attachments:$period")

    suspend fun refreshAttachments(
        period: String,
        kind: String? = null,
        query: String? = null,
    ): CachedLoadResult<AttachmentsGalleryPage> {
        val (baseUrl, token) = credentials()
            ?: return CachedLoadResult(null, fromCache = false, error = AppError.Unauthorized())
        val isDefault = kind.isNullOrBlank() && query.isNullOrBlank()
        return when (val result = apiClient.fetchAttachmentsGallery(baseUrl, token, period, kind, query)) {
            is AppResult.Success -> {
                if (isDefault) writeCache("org:attachments:$period", result.data)
                CachedLoadResult(data = result.data, fromCache = false, error = null)
            }
            is AppResult.Failure -> {
                val cached = if (isDefault) readCachedAttachments(period) else null
                CachedLoadResult(data = cached, fromCache = cached != null, error = result.error)
            }
        }
    }

    suspend fun fetchAttachmentDownloadUrl(attachmentId: String): AppResult<AttachmentDownloadUrl> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.fetchAttachmentDownloadUrl(baseUrl, token, attachmentId)
    }

    suspend fun deleteAttachment(attachmentId: String): AppResult<Unit> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        return apiClient.deleteAttachment(baseUrl, token, attachmentId)
    }
}
