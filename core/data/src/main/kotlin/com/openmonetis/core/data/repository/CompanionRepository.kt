package com.openmonetis.core.data.repository

import android.os.Build
import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.preferences.AppPreferencesStore
import com.openmonetis.core.data.preferences.CompanionPreferencesStore
import com.openmonetis.core.data.preferences.CompanionSettingsState
import com.openmonetis.core.data.security.TokenStore
import com.openmonetis.core.database.CompanionCaptureEntity
import com.openmonetis.core.database.OpenMonetisDatabase
import com.openmonetis.core.model.AppError
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CompanionCaptureRecord
import com.openmonetis.core.model.CompanionCaptureStatus
import com.openmonetis.core.model.CompanionInboxPayload
import com.openmonetis.core.model.CompanionTokenVerification
import com.openmonetis.core.model.DeviceTokenInfo
import com.openmonetis.core.network.OpenMonetisApiClient
import com.openmonetis.core.network.createDeviceToken
import com.openmonetis.core.network.ingestCompanionBatch
import com.openmonetis.core.network.ingestCompanionItem
import com.openmonetis.core.network.revokeDeviceToken
import com.openmonetis.core.network.verifyCompanionDeviceToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class CompanionSyncOutcome(
    val sentCount: Int,
    val failedCount: Int,
    val shouldRetry: Boolean,
    val tokenInvalidated: Boolean = false,
)

class CompanionRepository(
    private val apiClient: OpenMonetisApiClient,
    private val tokenStore: TokenStore,
    private val appPreferencesStore: AppPreferencesStore,
    private val companionPreferencesStore: CompanionPreferencesStore,
    private val database: OpenMonetisDatabase,
) {
    private val captureDao get() = database.companionCaptureDao()

    val settings: Flow<CompanionSettingsState> = companionPreferencesStore.state
    val pendingCount: Flow<Int> = captureDao.observePendingCount()
    val sentCount: Flow<Int> = captureDao.observeSentCount()
    val recentCaptures: Flow<List<CompanionCaptureRecord>> = captureDao.observeRecent(25).map { rows ->
        rows.map { row ->
            CompanionCaptureRecord(
                clientId = row.clientId,
                sourceApp = row.sourceApp,
                sourceAppName = row.sourceAppName,
                originalTitle = row.originalTitle,
                originalText = row.originalText,
                notificationTimestamp = row.notificationTimestamp,
                parsedName = row.parsedName,
                parsedAmount = row.parsedAmount,
                status = runCatching { CompanionCaptureStatus.valueOf(row.status) }
                    .getOrDefault(CompanionCaptureStatus.PENDING),
                attemptCount = row.attemptCount,
                lastError = row.lastError,
                createdAtEpochMs = row.createdAtEpochMs,
            )
        }
    }

    suspend fun currentSettings(): CompanionSettingsState = companionPreferencesStore.state.first()

    /**
     * Automatically provisions a dedicated `opm_...` Companion device token using the user's
     * interactive session Bearer token — zero manual copy/paste required.
     */
    suspend fun ensureDeviceTokenProvisioned(forceRecreate: Boolean = false): AppResult<DeviceTokenInfo> {
        val current = companionPreferencesStore.state.first()
        val existingRawToken = tokenStore.readCompanionDeviceToken()
        if (!forceRecreate && !existingRawToken.isNullOrBlank() && current.deviceTokenInfo != null && !current.tokenInvalidated) {
            return AppResult.Success(current.deviceTokenInfo)
        }

        val baseUrl = appPreferencesStore.state.first().instanceConfig?.baseUrl
            ?: return AppResult.Failure(AppError.Unauthorized())
        val sessionToken = tokenStore.readSessionToken()
            ?: return AppResult.Failure(AppError.Unauthorized())

        val deviceLabel = buildDefaultCompanionTokenName()
        return when (val result = apiClient.createDeviceToken(baseUrl, sessionToken, deviceLabel)) {
            is AppResult.Success -> {
                tokenStore.writeCompanionDeviceToken(result.data.rawToken)
                companionPreferencesStore.saveDeviceTokenInfo(result.data.info)
                AppResult.Success(result.data.info)
            }

            is AppResult.Failure -> result
        }
    }

    suspend fun verifyStoredDeviceToken(): AppResult<CompanionTokenVerification> {
        val baseUrl = appPreferencesStore.state.first().instanceConfig?.baseUrl
            ?: return AppResult.Failure(AppError.Unauthorized())
        val deviceToken = tokenStore.readCompanionDeviceToken()
            ?: return AppResult.Failure(AppError.Unauthorized(code = "missing_device_token"))

        return when (val result = apiClient.verifyCompanionDeviceToken(baseUrl, deviceToken)) {
            is AppResult.Success -> {
                companionPreferencesStore.markTokenInvalidated(!result.data.valid)
                result
            }

            is AppResult.Failure -> {
                if (result.error is AppError.Unauthorized) {
                    companionPreferencesStore.markTokenInvalidated(true)
                }
                result
            }
        }
    }

    suspend fun setCaptureEnabled(enabled: Boolean): AppResult<Unit> {
        if (enabled) {
            when (val provisioned = ensureDeviceTokenProvisioned()) {
                is AppResult.Failure -> return provisioned
                is AppResult.Success -> Unit
            }
        }
        companionPreferencesStore.setCaptureEnabled(enabled)
        return AppResult.Success(Unit)
    }

    suspend fun setLocalAlertEnabled(enabled: Boolean) {
        companionPreferencesStore.setLocalAlertEnabled(enabled)
    }

    suspend fun toggleMonitoredPackage(packageName: String, enabled: Boolean) {
        val current = companionPreferencesStore.state.first().monitoredPackages
        val updated = if (enabled) current + packageName else current - packageName
        companionPreferencesStore.setMonitoredPackages(updated)
    }

    suspend fun enqueueCapture(payload: CompanionInboxPayload): Boolean {
        val insertedId = captureDao.insertIgnore(
            CompanionCaptureEntity(
                clientId = payload.clientId ?: "and_${System.currentTimeMillis()}",
                sourceApp = payload.sourceApp.take(255),
                sourceAppName = payload.sourceAppName?.take(255),
                originalTitle = payload.originalTitle?.take(500),
                originalText = payload.originalText.take(2000),
                notificationTimestamp = payload.notificationTimestamp,
                parsedName = payload.parsedName?.take(160),
                parsedAmount = payload.parsedAmount,
                status = CompanionCaptureStatus.PENDING.name,
                createdAtEpochMs = System.currentTimeMillis(),
            ),
        )
        return insertedId != -1L
    }

    /**
     * Flushes pending captures from Room to `/api/inbox` (single) or `/api/inbox/batch` (2..50)
     * using ONLY the restricted `opm_...` Companion device token.
     */
    suspend fun syncPendingCaptures(): CompanionSyncOutcome {
        val baseUrl = appPreferencesStore.state.first().instanceConfig?.baseUrl
            ?: return CompanionSyncOutcome(sentCount = 0, failedCount = 0, shouldRetry = false)
        val deviceToken = tokenStore.readCompanionDeviceToken()
            ?: return CompanionSyncOutcome(sentCount = 0, failedCount = 0, shouldRetry = false, tokenInvalidated = true)

        val pending = captureDao.listPending(limit = 50)
        if (pending.isEmpty()) {
            return CompanionSyncOutcome(sentCount = 0, failedCount = 0, shouldRetry = false)
        }

        val now = System.currentTimeMillis()
        if (pending.size == 1) {
            val row = pending.first()
            val payload = row.toPayload()
            return when (val result = apiClient.ingestCompanionItem(baseUrl, deviceToken, payload)) {
                is AppResult.Success -> {
                    captureDao.markSent(row.clientId, now)
                    CompanionSyncOutcome(sentCount = 1, failedCount = 0, shouldRetry = false)
                }

                is AppResult.Failure -> handleSingleFailure(row, result.error)
            }
        }

        val payloads = pending.map { it.toPayload() }
        return when (val result = apiClient.ingestCompanionBatch(baseUrl, deviceToken, payloads)) {
            is AppResult.Success -> {
                var sent = 0
                var failed = 0
                result.data.results.forEachIndexed { idx, itemResult ->
                    val clientId = itemResult.clientId ?: pending.getOrNull(idx)?.clientId ?: return@forEachIndexed
                    if (itemResult.success) {
                        captureDao.markSent(clientId, now)
                        sent += 1
                    } else {
                        captureDao.updateAttempt(
                            clientId = clientId,
                            status = CompanionCaptureStatus.FAILED.name,
                            error = itemResult.error ?: "Rejeitado pelo servidor",
                        )
                        failed += 1
                    }
                }
                CompanionSyncOutcome(sentCount = sent, failedCount = failed, shouldRetry = false)
            }

            is AppResult.Failure -> {
                val error = result.error
                if (error is AppError.Unauthorized) {
                    companionPreferencesStore.markTokenInvalidated(true)
                    return CompanionSyncOutcome(0, pending.size, shouldRetry = false, tokenInvalidated = true)
                }
                val transient = error is AppError.NetworkUnavailable || error is AppError.Timeout || error is AppError.RateLimited
                val message = UserMessageMapper.mapAppError(error)
                pending.forEach { row ->
                    captureDao.updateAttempt(
                        clientId = row.clientId,
                        status = if (transient) CompanionCaptureStatus.PENDING.name else CompanionCaptureStatus.FAILED.name,
                        error = message,
                    )
                }
                CompanionSyncOutcome(0, pending.size, shouldRetry = transient)
            }
        }
    }

    suspend fun revokeAndClearOnSignOut() {
        val baseUrl = appPreferencesStore.state.first().instanceConfig?.baseUrl
        val sessionToken = tokenStore.readSessionToken()
        val tokenId = companionPreferencesStore.state.first().deviceTokenInfo?.id
        if (!baseUrl.isNullOrBlank() && !sessionToken.isNullOrBlank() && !tokenId.isNullOrBlank()) {
            runCatching { apiClient.revokeDeviceToken(baseUrl, sessionToken, tokenId) }
        }
        tokenStore.clearCompanionDeviceToken()
        companionPreferencesStore.clearAll()
        captureDao.clearAll()
    }

    private suspend fun handleSingleFailure(
        row: CompanionCaptureEntity,
        error: AppError,
    ): CompanionSyncOutcome {
        if (error is AppError.Unauthorized) {
            companionPreferencesStore.markTokenInvalidated(true)
            return CompanionSyncOutcome(0, 1, shouldRetry = false, tokenInvalidated = true)
        }
        val transient = error is AppError.NetworkUnavailable || error is AppError.Timeout || error is AppError.RateLimited
        val status = if (transient && row.attemptCount < 8) {
            CompanionCaptureStatus.PENDING.name
        } else {
            CompanionCaptureStatus.FAILED.name
        }
        captureDao.updateAttempt(
            clientId = row.clientId,
            status = status,
            error = UserMessageMapper.mapAppError(error),
        )
        return CompanionSyncOutcome(0, 1, shouldRetry = transient && row.attemptCount < 8)
    }

    private fun CompanionCaptureEntity.toPayload() = CompanionInboxPayload(
        sourceApp = sourceApp,
        sourceAppName = sourceAppName,
        originalTitle = originalTitle,
        originalText = originalText,
        notificationTimestamp = notificationTimestamp,
        timestampFormatVersion = 2,
        parsedName = parsedName,
        parsedAmount = parsedAmount,
        clientId = clientId,
    )

    private fun buildDefaultCompanionTokenName(): String {
        val model = Build.MODEL.orEmpty().trim().ifEmpty { "Android" }
        return "$model (OpenMonetis Android)".take(60)
    }
}
