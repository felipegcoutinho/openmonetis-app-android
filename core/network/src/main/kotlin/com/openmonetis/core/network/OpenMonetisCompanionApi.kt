package com.openmonetis.core.network

import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CompanionBatchItemResult
import com.openmonetis.core.model.CompanionBatchResult
import com.openmonetis.core.model.CompanionInboxPayload
import com.openmonetis.core.model.CompanionTokenVerification
import com.openmonetis.core.model.CreatedDeviceToken
import com.openmonetis.core.model.DeviceTokenInfo
import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable

@Serializable
internal data class CreateDeviceTokenRequest(
    val name: String,
)

@Serializable
internal data class CreatedDeviceTokenDto(
    val id: String,
    val name: String,
    val tokenPrefix: String,
    val expiresAt: String,
    val expiresSoon: Boolean = false,
    val token: String,
) {
    fun toDomain() = CreatedDeviceToken(
        info = DeviceTokenInfo(
            id = id,
            name = name,
            tokenPrefix = tokenPrefix,
            expiresAt = expiresAt,
            expiresSoon = expiresSoon,
        ),
        rawToken = token,
    )
}

@Serializable
internal data class CompanionDeviceVerifyDto(
    val valid: Boolean = false,
    val tokenId: String? = null,
    val tokenName: String? = null,
    val expiresAt: String? = null,
) {
    fun toDomain() = CompanionTokenVerification(
        valid = valid,
        tokenId = tokenId,
        tokenName = tokenName,
        expiresAt = expiresAt,
    )
}

@Serializable
internal data class CompanionInboxBatchRequest(
    val items: List<CompanionInboxPayload>,
)

@Serializable
internal data class CompanionInboxAcceptedDto(
    val id: String,
    val clientId: String? = null,
    val message: String? = null,
)

@Serializable
internal data class CompanionBatchResultItemDto(
    val clientId: String? = null,
    val serverId: String? = null,
    val success: Boolean,
    val error: String? = null,
) {
    fun toDomain() = CompanionBatchItemResult(clientId, serverId, success, error)
}

@Serializable
internal data class CompanionInboxBatchResponseDto(
    val total: Int,
    val success: Int,
    val failed: Int,
    val results: List<CompanionBatchResultItemDto> = emptyList(),
) {
    fun toDomain() = CompanionBatchResult(
        total = total,
        success = success,
        failed = failed,
        results = results.map { it.toDomain() },
    )
}

suspend fun OpenMonetisApiClient.createDeviceToken(
    baseUrl: String,
    sessionToken: String,
    name: String,
): AppResult<CreatedDeviceToken> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/device-tokens") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(CreateDeviceTokenRequest(name = name.trim().take(80)))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<CreatedDeviceTokenDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.revokeDeviceToken(
    baseUrl: String,
    sessionToken: String,
    tokenId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/device-tokens/$tokenId") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.verifyCompanionDeviceToken(
    baseUrl: String,
    deviceToken: String,
): AppResult<CompanionTokenVerification> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/auth/device/verify") {
        withBearerToken(deviceToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val dto = OpenMonetisJson.decodeFromString<CompanionDeviceVerifyDto>(response.bodyAsText())
    AppResult.Success(dto.toDomain())
}

suspend fun OpenMonetisApiClient.ingestCompanionItem(
    baseUrl: String,
    deviceToken: String,
    payload: CompanionInboxPayload,
): AppResult<String> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/inbox") {
        withBearerToken(deviceToken)
        contentType(ContentType.Application.Json)
        setBody(payload)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val dto = OpenMonetisJson.decodeFromString<CompanionInboxAcceptedDto>(response.bodyAsText())
    AppResult.Success(dto.id)
}

suspend fun OpenMonetisApiClient.ingestCompanionBatch(
    baseUrl: String,
    deviceToken: String,
    items: List<CompanionInboxPayload>,
): AppResult<CompanionBatchResult> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/inbox/batch") {
        withBearerToken(deviceToken)
        contentType(ContentType.Application.Json)
        setBody(CompanionInboxBatchRequest(items = items))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val dto = OpenMonetisJson.decodeFromString<CompanionInboxBatchResponseDto>(response.bodyAsText())
    AppResult.Success(dto.toDomain())
}
