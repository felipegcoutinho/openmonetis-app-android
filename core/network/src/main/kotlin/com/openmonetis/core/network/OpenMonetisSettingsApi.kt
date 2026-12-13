package com.openmonetis.core.network

import com.openmonetis.core.model.AiDataHistoryDeleted
import com.openmonetis.core.model.AiDataSharingConfig
import com.openmonetis.core.model.AiProviderItem
import com.openmonetis.core.model.AiProviderModelOption
import com.openmonetis.core.model.AiProvidersSnapshot
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CreatedDeviceToken
import com.openmonetis.core.model.CreatedMobilePairingCode
import com.openmonetis.core.model.DeviceTokenSummary
import com.openmonetis.core.model.DueDateBusinessCalendar
import com.openmonetis.core.model.DueDateHolidayItem
import com.openmonetis.core.model.DueDateRuleCardOption
import com.openmonetis.core.model.DueDateRuleItem
import com.openmonetis.core.model.DueDateRuleOptions
import com.openmonetis.core.model.DueDateRulePayableOption
import com.openmonetis.core.model.DueDateRulesConfig
import com.openmonetis.core.model.DueDateRulesPreview
import com.openmonetis.core.model.DueDateRulesPreviewItem
import com.openmonetis.core.model.MobilePairedSessionItem
import com.openmonetis.core.model.PasskeySummary
import com.openmonetis.core.model.PersonItem
import com.openmonetis.core.model.SettingsSecurityInfo
import com.openmonetis.core.model.UpdateUserPreferencesPayload
import com.openmonetis.core.model.UserPreferences
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
private data class SettingsSecurityDto(
    val passwordChangeAvailable: Boolean = false,
)

@Serializable
private data class ConfirmationRequest(
    val confirmation: String,
)

@Serializable
private data class ChangePasswordRequest(
    val currentPassword: String,
    val newPassword: String,
    val revokeOtherSessions: Boolean = true,
)

@Serializable
private data class PasskeyDto(
    val id: String,
    val name: String? = null,
    val deviceType: String = "",
    val backedUp: Boolean = false,
    val createdAt: String? = null,
) {
    fun toDomain() = PasskeySummary(
        id = id,
        name = name,
        deviceType = deviceType,
        backedUp = backedUp,
        createdAt = createdAt,
    )
}

@Serializable
private data class RenamePasskeyRequest(
    val id: String,
    val name: String,
)

@Serializable
private data class DeletePasskeyRequest(
    val id: String,
)

@Serializable
private data class DueDateHolidaysResponseDto(
    val year: Int = 0,
    val items: List<DueDateHolidayItem> = emptyList(),
)

@Serializable
private data class SaveDueDateRulesRequest(
    val revision: Int,
    val calendar: DueDateBusinessCalendar,
    val rules: List<DueDateRuleItem>,
)

@Serializable
private data class CreateMobilePairingRequest(
    val deviceName: String,
)

@Serializable
private data class UpdateAiDataSharingRequest(
    val scopes: List<String>,
)

@Serializable
private data class AdminPersonDto(
    val id: String,
    val name: String,
    val email: String? = null,
    val avatarUrl: String? = null,
    val providerAvatarUrl: String? = null,
    val role: String = "admin",
    val status: String = "active",
    val note: String? = null,
) {
    fun toDomain() = PersonItem(
        id = id,
        name = name,
        email = email,
        avatarUrl = avatarUrl,
        providerAvatarUrl = providerAvatarUrl,
        role = role,
        status = status,
        note = note,
    )
}

// --- Preferences ---

suspend fun OpenMonetisApiClient.updatePreferences(
    baseUrl: String,
    sessionToken: String,
    payload: UpdateUserPreferencesPayload,
): AppResult<UserPreferences> = executeSafely {
    val body = buildJsonObject {
        payload.theme?.let { put("theme", it) }
        payload.lightPalette?.let { put("lightPalette", it) }
        payload.darkPalette?.let { put("darkPalette", it) }
        payload.hideValuesOnStart?.let { put("hideValuesOnStart", it) }
        payload.defaultPaymentMethod?.let { put("defaultPaymentMethod", it) }
        if (payload.includeDefaultAccountId) {
            put("defaultAccountId", payload.defaultAccountId?.let(::JsonPrimitive) ?: JsonNull)
        }
        if (payload.includeDefaultCardId) {
            put("defaultCardId", payload.defaultCardId?.let(::JsonPrimitive) ?: JsonNull)
        }
        payload.notificationDueSoonDays?.let { put("notificationDueSoonDays", it) }
        payload.transactionsPageSize?.let { put("transactionsPageSize", it) }
        payload.mobileShortcut?.let { put("mobileShortcut", it) }
        payload.startPage?.let { put("startPage", it) }
    }
    val response = httpClient.patch("${baseUrl.trimEnd('/')}/api/v1/preferences") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<UserPreferencesDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.resetPreferences(
    baseUrl: String,
    sessionToken: String,
): AppResult<UserPreferences> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/preferences") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<UserPreferencesDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

// --- Profile (Admin Person) ---

suspend fun OpenMonetisApiClient.fetchAdminPerson(
    baseUrl: String,
    sessionToken: String,
): AppResult<PersonItem> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/people/admin") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<AdminPersonDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

// --- Security & Account Data ---

suspend fun OpenMonetisApiClient.fetchSettingsSecurity(
    baseUrl: String,
    sessionToken: String,
): AppResult<SettingsSecurityInfo> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/settings/security") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<SettingsSecurityDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(SettingsSecurityInfo(passwordChangeAvailable = envelope.data.passwordChangeAvailable))
}

suspend fun OpenMonetisApiClient.changePassword(
    baseUrl: String,
    sessionToken: String,
    currentPassword: String,
    newPassword: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/auth/change-password") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(
            ChangePasswordRequest(
                currentPassword = currentPassword,
                newPassword = newPassword,
                revokeOtherSessions = true,
            ),
        )
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.fetchPasskeys(
    baseUrl: String,
    sessionToken: String,
): AppResult<List<PasskeySummary>> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/auth/passkey/list-user-passkeys") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val raw = response.bodyAsText().trim()
    if (raw.isEmpty() || raw == "null") return@executeSafely AppResult.Success(emptyList())
    val list = OpenMonetisJson.decodeFromString<List<PasskeyDto>>(raw)
    AppResult.Success(list.map { it.toDomain() })
}

suspend fun OpenMonetisApiClient.renamePasskey(
    baseUrl: String,
    sessionToken: String,
    id: String,
    name: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/auth/passkey/update-passkey") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(RenamePasskeyRequest(id = id, name = name.trim()))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.deletePasskey(
    baseUrl: String,
    sessionToken: String,
    id: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/auth/passkey/delete-passkey") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(DeletePasskeyRequest(id = id))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.resetFinancialData(
    baseUrl: String,
    sessionToken: String,
    confirmation: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/settings/reset") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(ConfirmationRequest(confirmation = confirmation))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.deleteSettingsAccount(
    baseUrl: String,
    sessionToken: String,
    confirmation: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/settings/account") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(ConfirmationRequest(confirmation = confirmation))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

// --- Due Date Rules ---

suspend fun OpenMonetisApiClient.fetchDueDateRules(
    baseUrl: String,
    sessionToken: String,
): AppResult<DueDateRulesConfig> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/due-date-rules") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DueDateRulesConfig>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.fetchDueDateRuleOptions(
    baseUrl: String,
    sessionToken: String,
): AppResult<DueDateRuleOptions> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/due-date-rules/options") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DueDateRuleOptions>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.fetchDueDateRuleHolidays(
    baseUrl: String,
    sessionToken: String,
    year: Int,
): AppResult<List<DueDateHolidayItem>> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/due-date-rules/holidays") {
        withBearerToken(sessionToken)
        parameter("year", year)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DueDateHolidaysResponseDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.items)
}

suspend fun OpenMonetisApiClient.previewDueDateRules(
    baseUrl: String,
    sessionToken: String,
    config: DueDateRulesConfig,
): AppResult<DueDateRulesPreview> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/due-date-rules/preview") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(
            SaveDueDateRulesRequest(
                revision = config.revision,
                calendar = config.calendar,
                rules = config.rules,
            ),
        )
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DueDateRulesPreview>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.saveDueDateRules(
    baseUrl: String,
    sessionToken: String,
    config: DueDateRulesConfig,
): AppResult<DueDateRulesConfig> = executeSafely {
    val response = httpClient.put("${baseUrl.trimEnd('/')}/api/v1/due-date-rules") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(
            SaveDueDateRulesRequest(
                revision = config.revision,
                calendar = config.calendar,
                rules = config.rules,
            ),
        )
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DueDateRulesConfig>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

// --- Integrations: Mobile Pairing, Device Tokens, AI Providers & AI Data Sharing ---

suspend fun OpenMonetisApiClient.fetchMobilePairedSessions(
    baseUrl: String,
    sessionToken: String,
): AppResult<List<MobilePairedSessionItem>> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/mobile-pairing/sessions") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<List<MobilePairedSessionItem>>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.createMobilePairingCode(
    baseUrl: String,
    sessionToken: String,
    deviceName: String,
): AppResult<CreatedMobilePairingCode> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/mobile-pairing") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(CreateMobilePairingRequest(deviceName = deviceName.trim().take(80)))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<CreatedMobilePairingCode>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.revokeMobilePairedSession(
    baseUrl: String,
    sessionToken: String,
    sessionId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/mobile-pairing/sessions/$sessionId") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.fetchDeviceTokens(
    baseUrl: String,
    sessionToken: String,
): AppResult<List<DeviceTokenSummary>> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/device-tokens") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<List<DeviceTokenSummary>>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.rotateDeviceToken(
    baseUrl: String,
    sessionToken: String,
    tokenId: String,
): AppResult<CreatedDeviceToken> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/device-tokens/$tokenId/rotate") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<CreatedDeviceTokenDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.fetchAiProviders(
    baseUrl: String,
    sessionToken: String,
): AppResult<AiProvidersSnapshot> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/ai-providers") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<AiProvidersSnapshot>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.updateAiProviderModel(
    baseUrl: String,
    sessionToken: String,
    provider: String,
    preferredModel: String?,
): AppResult<AiProviderItem> = executeSafely {
    val body = buildJsonObject {
        put("preferredModel", preferredModel?.let(::JsonPrimitive) ?: JsonNull)
    }
    val response = httpClient.patch("${baseUrl.trimEnd('/')}/api/v1/ai-providers/$provider") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<AiProviderItem>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.disconnectAiProvider(
    baseUrl: String,
    sessionToken: String,
    provider: String,
): AppResult<AiProviderItem> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/ai-providers/$provider") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<AiProviderItem>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.fetchAiDataSharing(
    baseUrl: String,
    sessionToken: String,
): AppResult<AiDataSharingConfig> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/ai-data-sharing") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<AiDataSharingConfig>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.updateAiDataSharing(
    baseUrl: String,
    sessionToken: String,
    scopes: List<String>,
): AppResult<AiDataSharingConfig> = executeSafely {
    val response = httpClient.put("${baseUrl.trimEnd('/')}/api/v1/ai-data-sharing") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(UpdateAiDataSharingRequest(scopes = scopes))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<AiDataSharingConfig>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.updateAiDataRetention(
    baseUrl: String,
    sessionToken: String,
    retentionDays: Int?,
): AppResult<AiDataSharingConfig> = executeSafely {
    val body = buildJsonObject {
        put("retentionDays", retentionDays?.let(::JsonPrimitive) ?: JsonNull)
    }
    val response = httpClient.put("${baseUrl.trimEnd('/')}/api/v1/ai-data-sharing/retention") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<AiDataSharingConfig>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.deleteAiDataHistory(
    baseUrl: String,
    sessionToken: String,
): AppResult<AiDataHistoryDeleted> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/ai-data-sharing/history") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<AiDataHistoryDeleted>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}
