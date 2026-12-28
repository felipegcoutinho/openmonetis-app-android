package com.openmonetis.core.data.repository

import android.content.Context
import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.media.AttachmentMediaPreparer
import com.openmonetis.core.data.preferences.AppPreferencesStore
import com.openmonetis.core.data.security.TokenStore
import com.openmonetis.core.data.work.OutboxSyncWorker
import com.openmonetis.core.database.CachedSnapshotEntity
import com.openmonetis.core.database.OpenMonetisDatabase
import com.openmonetis.core.database.PendingOutboxEntity
import com.openmonetis.core.model.AppError
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CreateTransactionPayload
import com.openmonetis.core.model.EstablishmentLogoResult
import com.openmonetis.core.model.FormCatalogs
import com.openmonetis.core.model.InstallmentOption
import com.openmonetis.core.model.PendingLocalAttachment
import com.openmonetis.core.model.PendingOutboxSummary
import com.openmonetis.core.model.TagItem
import com.openmonetis.core.model.TransactionItem
import com.openmonetis.core.network.OpenMonetisApiClient
import com.openmonetis.core.network.OpenMonetisJson
import com.openmonetis.core.network.confirmAttachment
import com.openmonetis.core.network.confirmInboxItem
import com.openmonetis.core.network.createTag
import com.openmonetis.core.network.createTransaction
import com.openmonetis.core.network.fetchAccounts
import com.openmonetis.core.network.fetchCardInvoicePeriod
import com.openmonetis.core.network.fetchCards
import com.openmonetis.core.network.fetchCategories
import com.openmonetis.core.network.fetchEstablishmentLogo
import com.openmonetis.core.network.fetchInstallmentPreview
import com.openmonetis.core.network.fetchPeople
import com.openmonetis.core.network.fetchRecentEstablishments
import com.openmonetis.core.network.fetchTags
import com.openmonetis.core.network.prepareAttachment
import com.openmonetis.core.network.searchEstablishmentLogos
import com.openmonetis.core.network.setEstablishmentLogo
import com.openmonetis.core.network.uploadAttachmentBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

sealed interface SubmitTransactionOutcome {
    data class CreatedOnline(
        val transaction: TransactionItem,
        val failedAttachmentCount: Int = 0,
    ) : SubmitTransactionOutcome

    data class QueuedOffline(val outboxId: String) : SubmitTransactionOutcome
    data class Failed(val error: AppError) : SubmitTransactionOutcome
}

data class OutboxFlushOutcome(
    val syncedCount: Int,
    val remainingCount: Int,
    val shouldRetry: Boolean,
)

class TransactionComposerRepository(
    context: Context,
    private val apiClient: OpenMonetisApiClient,
    private val tokenStore: TokenStore,
    private val preferencesStore: AppPreferencesStore,
    private val database: OpenMonetisDatabase,
    private val mediaPreparer: AttachmentMediaPreparer,
) {
    private val appContext = context.applicationContext
    private val cacheDao get() = database.cachedSnapshotDao()
    private val outboxDao get() = database.pendingOutboxDao()

    val pendingOutbox: Flow<List<PendingOutboxSummary>> = outboxDao.observeAll().map { entities ->
        entities.map { entity ->
            val attachments = runCatching {
                OpenMonetisJson.decodeFromString<List<PendingLocalAttachment>>(entity.attachmentsJson)
            }.getOrDefault(emptyList())
            PendingOutboxSummary(
                id = entity.id,
                name = entity.displayName,
                amount = entity.displayAmount,
                type = entity.displayType,
                attachmentCount = attachments.size,
                attemptCount = entity.attemptCount,
                lastError = entity.lastError,
            )
        }
    }

    private suspend fun credentials(): Pair<String, String>? {
        val baseUrl = preferencesStore.state.first().instanceConfig?.baseUrl ?: return null
        val token = tokenStore.readSessionToken() ?: return null
        return baseUrl to token
    }

    suspend fun readCachedCatalogs(): FormCatalogs? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
        val entity = cacheDao.findByKey(CACHE_KEY_CATALOGS) ?: return@withContext null
        runCatching { OpenMonetisJson.decodeFromString<FormCatalogs>(entity.payloadJson) }.getOrNull()
    }

    suspend fun refreshCatalogs(period: String): FormCatalogs? {
        val (baseUrl, token) = credentials() ?: return readCachedCatalogs()

        val cached = readCachedCatalogs()
        val fetched = coroutineScope {
            val accountsDeferred = async { apiClient.fetchAccounts(baseUrl, token, period) }
            val cardsDeferred = async { apiClient.fetchCards(baseUrl, token, period) }
            val categoriesDeferred = async { apiClient.fetchCategories(baseUrl, token) }
            val peopleDeferred = async { apiClient.fetchPeople(baseUrl, token) }
            val tagsDeferred = async { apiClient.fetchTags(baseUrl, token) }
            val recentDeferred = async { apiClient.fetchRecentEstablishments(baseUrl, token) }

            val accounts = (accountsDeferred.await() as? AppResult.Success)?.data?.filterNot { it.isArchived }
                ?: cached?.accounts
                ?: emptyList()
            val cards = (cardsDeferred.await() as? AppResult.Success)?.data
                ?: cached?.cards
                ?: emptyList()
            val categories = (categoriesDeferred.await() as? AppResult.Success)?.data
                ?: cached?.categories
                ?: emptyList()
            val people = (peopleDeferred.await() as? AppResult.Success)?.data?.filter { it.status == "active" }
                ?: cached?.people
                ?: emptyList()
            val tags = (tagsDeferred.await() as? AppResult.Success)?.data?.filter { it.status == "active" }
                ?: cached?.tags
                ?: emptyList()
            val recent = (recentDeferred.await() as? AppResult.Success)?.data
                ?: cached?.recentEstablishments
                ?: emptyList()

            FormCatalogs(
                accounts = accounts,
                cards = cards,
                categories = categories,
                people = people,
                tags = tags,
                recentEstablishments = recent,
                establishmentLogos = cached?.establishmentLogos ?: emptyMap(),
            )
        }

        if (fetched.accounts.isNotEmpty() || fetched.categories.isNotEmpty() || fetched.people.isNotEmpty()) {
            writeCatalogCache(fetched)
        }
        return fetched
    }

    suspend fun createTagInline(name: String): AppResult<TagItem> {
        val (baseUrl, token) = credentials() ?: return AppResult.Failure(AppError.Unauthorized())
        val result = apiClient.createTag(baseUrl, token, name)
        if (result is AppResult.Success) {
            val current = readCachedCatalogs()
            if (current != null) {
                writeCatalogCache(current.copy(tags = (current.tags + result.data).distinctBy { it.id }))
            }
        }
        return result
    }

    suspend fun lookupEstablishmentLogo(name: String): String? {
        val (baseUrl, token) = credentials() ?: return null
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        val cached = readCachedCatalogs()?.establishmentLogos?.get(trimmed.lowercase())
        if (cached != null) return cached
        val logoUrl = (apiClient.fetchEstablishmentLogo(baseUrl, token, trimmed) as? AppResult.Success)?.data
        if (!logoUrl.isNullOrBlank()) {
            val catalogs = readCachedCatalogs()
            if (catalogs != null) {
                writeCatalogCache(
                    catalogs.copy(
                        establishmentLogos = catalogs.establishmentLogos + (trimmed.lowercase() to logoUrl),
                    ),
                )
            }
        }
        return logoUrl
    }

    suspend fun searchEstablishmentLogos(query: String): List<EstablishmentLogoResult> {
        val (baseUrl, token) = credentials() ?: return emptyList()
        if (query.trim().length < 2) return emptyList()
        return (apiClient.searchEstablishmentLogos(baseUrl, token, query) as? AppResult.Success)?.data
            ?: emptyList()
    }

    suspend fun saveEstablishmentLogo(name: String, domain: String): String? {
        val (baseUrl, token) = credentials() ?: return null
        return (apiClient.setEstablishmentLogo(baseUrl, token, name, domain) as? AppResult.Success)?.data
    }

    suspend fun previewInstallments(amount: Double): List<InstallmentOption> {
        val (baseUrl, token) = credentials() ?: return emptyList()
        if (amount <= 0.0) return emptyList()
        return (apiClient.fetchInstallmentPreview(baseUrl, token, amount) as? AppResult.Success)?.data
            ?: emptyList()
    }

    /** Null when offline or on failure: the API still computes the invoice when the entry is saved. */
    suspend fun quoteInvoicePeriod(cardId: String, purchaseDate: String): String? {
        val (baseUrl, token) = credentials() ?: return null
        return (apiClient.fetchCardInvoicePeriod(baseUrl, token, cardId, purchaseDate) as? AppResult.Success)?.data
    }

    suspend fun submitTransaction(
        payload: CreateTransactionPayload,
        inboxItemId: String? = null,
        attachments: List<PendingLocalAttachment> = emptyList(),
    ): SubmitTransactionOutcome {
        val (baseUrl, token) = credentials()
            ?: return SubmitTransactionOutcome.Failed(AppError.Unauthorized())

        val idempotencyKey = apiClient.newIdempotencyKey()
        val response = if (inboxItemId != null) {
            apiClient.confirmInboxItem(baseUrl, token, inboxItemId, payload, idempotencyKey)
        } else {
            apiClient.createTransaction(baseUrl, token, payload, idempotencyKey)
        }

        return when (response) {
            is AppResult.Success -> {
                val created = response.data
                val targetTxId = created.recordId ?: created.id
                val failedCount = uploadAttachments(baseUrl, token, targetTxId, attachments)
                SubmitTransactionOutcome.CreatedOnline(
                    transaction = created,
                    failedAttachmentCount = failedCount,
                )
            }

            is AppResult.Failure -> {
                val isTransientNetworkError =
                    response.error is AppError.NetworkUnavailable || response.error is AppError.Timeout

                if (inboxItemId == null && isTransientNetworkError) {
                    val outboxId = UUID.randomUUID().toString()
                    outboxDao.upsert(
                        PendingOutboxEntity(
                            id = outboxId,
                            idempotencyKey = idempotencyKey,
                            operationType = OP_CREATE_TRANSACTION,
                            payloadJson = OpenMonetisJson.encodeToString(payload),
                            attachmentsJson = OpenMonetisJson.encodeToString(attachments),
                            displayName = payload.name,
                            displayAmount = payload.amount,
                            displayType = payload.type,
                            createdAtEpochMs = System.currentTimeMillis(),
                        ),
                    )
                    OutboxSyncWorker.enqueue(appContext)
                    SubmitTransactionOutcome.QueuedOffline(outboxId)
                } else {
                    SubmitTransactionOutcome.Failed(response.error)
                }
            }
        }
    }

    suspend fun flushOutbox(): OutboxFlushOutcome {
        val (baseUrl, token) = credentials()
            ?: return OutboxFlushOutcome(syncedCount = 0, remainingCount = 0, shouldRetry = false)

        val entries = outboxDao.listAll()
        if (entries.isEmpty()) {
            return OutboxFlushOutcome(syncedCount = 0, remainingCount = 0, shouldRetry = false)
        }

        var synced = 0
        var shouldRetry = false

        for (entry in entries) {
            val payload = runCatching {
                OpenMonetisJson.decodeFromString<CreateTransactionPayload>(entry.payloadJson)
            }.getOrNull()
            if (payload == null) {
                outboxDao.deleteById(entry.id)
                continue
            }

            val attachments = runCatching {
                OpenMonetisJson.decodeFromString<List<PendingLocalAttachment>>(entry.attachmentsJson)
            }.getOrDefault(emptyList())

            when (val result = apiClient.createTransaction(baseUrl, token, payload, entry.idempotencyKey)) {
                is AppResult.Success -> {
                    val txId = result.data.recordId ?: result.data.id
                    uploadAttachments(baseUrl, token, txId, attachments)
                    outboxDao.deleteById(entry.id)
                    synced += 1
                }

                is AppResult.Failure -> {
                    val transient = result.error is AppError.NetworkUnavailable || result.error is AppError.Timeout
                    outboxDao.recordFailure(entry.id, UserMessageMapper.mapAppError(result.error))
                    if (transient) {
                        shouldRetry = true
                    }
                }
            }
        }

        val remaining = outboxDao.listAll().size
        return OutboxFlushOutcome(syncedCount = synced, remainingCount = remaining, shouldRetry = shouldRetry)
    }

    suspend fun uploadAttachmentsForTransaction(
        transactionId: String,
        attachments: List<PendingLocalAttachment>,
    ): Int {
        if (attachments.isEmpty()) return 0
        val (baseUrl, token) = credentials() ?: return attachments.size
        return uploadAttachments(baseUrl, token, transactionId, attachments)
    }

    private suspend fun uploadAttachments(
        baseUrl: String,
        token: String,
        transactionId: String,
        attachments: List<PendingLocalAttachment>,
    ): Int {
        var failed = 0
        for (attachment in attachments) {
            val file = File(attachment.localPath)
            if (!file.exists()) {
                failed += 1
                continue
            }
            val prepared = apiClient.prepareAttachment(
                baseUrl = baseUrl,
                sessionToken = token,
                transactionId = transactionId,
                fileName = attachment.fileName,
                fileSize = file.length(),
                mimeType = attachment.mimeType,
            )
            if (prepared !is AppResult.Success) {
                failed += 1
                continue
            }
            val bytes = withContext(Dispatchers.IO) { runCatching { file.readBytes() }.getOrNull() }
            if (bytes == null) {
                failed += 1
                continue
            }
            val uploaded = apiClient.uploadAttachmentBytes(
                uploadUrl = prepared.data.uploadUrl,
                bytes = bytes,
                mimeType = attachment.mimeType,
            )
            if (uploaded !is AppResult.Success) {
                failed += 1
                continue
            }
            val confirmed = apiClient.confirmAttachment(
                baseUrl = baseUrl,
                sessionToken = token,
                uploadId = prepared.data.uploadId,
                transactionId = transactionId,
            )
            if (confirmed is AppResult.Success) {
                mediaPreparer.deleteFile(attachment.localPath)
            } else {
                failed += 1
            }
        }
        return failed
    }

    private suspend fun writeCatalogCache(catalogs: FormCatalogs) {
        val encoded = runCatching { OpenMonetisJson.encodeToString(catalogs) }.getOrNull() ?: return
        cacheDao.upsert(
            CachedSnapshotEntity(
                cacheKey = CACHE_KEY_CATALOGS,
                payloadJson = encoded,
                updatedAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    private companion object {
        const val CACHE_KEY_CATALOGS = "form_catalogs"
        const val OP_CREATE_TRANSACTION = "CREATE_TRANSACTION"
    }
}
