package com.openmonetis.core.network

import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CategoryItem
import com.openmonetis.core.model.CreateTransactionPayload
import com.openmonetis.core.model.EstablishmentLogoResult
import com.openmonetis.core.model.InstallmentOption
import com.openmonetis.core.model.PersonItem
import com.openmonetis.core.model.PreparedAttachment
import com.openmonetis.core.model.TagItem
import com.openmonetis.core.model.TransactionItem
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.content.ByteArrayContent
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable

@Serializable
internal data class CategoryDto(
    val id: String,
    val name: String,
    val type: String,
    val icon: String? = null,
    val isSystem: Boolean = false,
    val parentId: String? = null,
    val parentName: String? = null,
) {
    fun toDomain() = CategoryItem(id, name, type, icon, isSystem, parentId, parentName)
}

@Serializable
internal data class PersonDto(
    val id: String,
    val name: String,
    val email: String? = null,
    val avatarUrl: String? = null,
    val providerAvatarUrl: String? = null,
    val role: String = "external",
    val status: String = "active",
    val note: String? = null,
) {
    fun toDomain() = PersonItem(id, name, email, avatarUrl, providerAvatarUrl, role, status, note)
}

@Serializable
internal data class TagDto(
    val id: String,
    val name: String,
    val color: String = "neutral",
    val status: String = "active",
) {
    fun toDomain() = TagItem(id, name, color, status)
}

@Serializable
internal data class CreateTagRequest(
    val name: String,
    val color: String = "neutral",
)

@Serializable
internal data class RecentEstablishmentsDto(
    val items: List<String> = emptyList(),
)

@Serializable
internal data class EstablishmentLogoLookupDto(
    val nameKey: String,
    val domain: String? = null,
    val logoUrl: String? = null,
    val enabled: Boolean = false,
)

@Serializable
internal data class EstablishmentLogoSearchItemDto(
    val name: String,
    val domain: String,
    val logoUrl: String,
) {
    fun toDomain() = EstablishmentLogoResult(name, domain, logoUrl)
}

@Serializable
internal data class SetEstablishmentLogoRequest(
    val name: String,
    val domain: String,
)

@Serializable
internal data class InstallmentOptionDto(
    val count: Int,
    val minimumAmount: Double,
    val maximumAmount: Double,
) {
    fun toDomain() = InstallmentOption(count, minimumAmount, maximumAmount)
}

@Serializable
internal data class InstallmentOptionsResponseDto(
    val options: List<InstallmentOptionDto> = emptyList(),
)

@Serializable
internal data class CardInvoicePeriodDto(
    val period: String,
)

@Serializable
internal data class PrepareAttachmentRequest(
    val transactionId: String,
    val fileName: String,
    val fileSize: Long,
    val mimeType: String,
)

@Serializable
internal data class PreparedAttachmentDto(
    val uploadId: String,
    val uploadUrl: String,
) {
    fun toDomain() = PreparedAttachment(uploadId, uploadUrl)
}

@Serializable
internal data class ConfirmAttachmentRequest(
    val uploadId: String,
    val transactionId: String,
)

suspend fun OpenMonetisApiClient.fetchCategories(
    baseUrl: String,
    sessionToken: String,
): AppResult<List<CategoryItem>> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/categories") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<List<CategoryDto>>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.map { it.toDomain() })
}

suspend fun OpenMonetisApiClient.fetchPeople(
    baseUrl: String,
    sessionToken: String,
): AppResult<List<PersonItem>> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/people") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<List<PersonDto>>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.map { it.toDomain() })
}

suspend fun OpenMonetisApiClient.fetchTags(
    baseUrl: String,
    sessionToken: String,
): AppResult<List<TagItem>> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/tags") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<List<TagDto>>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.map { it.toDomain() })
}

suspend fun OpenMonetisApiClient.createTag(
    baseUrl: String,
    sessionToken: String,
    name: String,
    color: String = "neutral",
): AppResult<TagItem> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/tags") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(CreateTagRequest(name = name.trim(), color = color))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<TagDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.fetchRecentEstablishments(
    baseUrl: String,
    sessionToken: String,
): AppResult<List<String>> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/transactions/establishments/recent") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<RecentEstablishmentsDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.items)
}

suspend fun OpenMonetisApiClient.fetchEstablishmentLogo(
    baseUrl: String,
    sessionToken: String,
    name: String,
): AppResult<String?> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/establishments/logo") {
        withBearerToken(sessionToken)
        parameter("name", name.trim())
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<EstablishmentLogoLookupDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.logoUrl)
}

suspend fun OpenMonetisApiClient.searchEstablishmentLogos(
    baseUrl: String,
    sessionToken: String,
    query: String,
): AppResult<List<EstablishmentLogoResult>> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/establishments/logo/search") {
        withBearerToken(sessionToken)
        parameter("q", query.trim())
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<List<EstablishmentLogoSearchItemDto>>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.map { it.toDomain() })
}

suspend fun OpenMonetisApiClient.setEstablishmentLogo(
    baseUrl: String,
    sessionToken: String,
    name: String,
    domain: String,
): AppResult<String?> = executeSafely {
    val response = httpClient.put("${baseUrl.trimEnd('/')}/api/v1/establishments/logo") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(SetEstablishmentLogoRequest(name = name.trim(), domain = domain.trim()))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<EstablishmentLogoLookupDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.logoUrl)
}

suspend fun OpenMonetisApiClient.fetchInstallmentPreview(
    baseUrl: String,
    sessionToken: String,
    amount: Double,
): AppResult<List<InstallmentOption>> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/transactions/installments/preview") {
        withBearerToken(sessionToken)
        parameter("amount", "%.2f".format(java.util.Locale.US, amount))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<InstallmentOptionsResponseDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.options.map { it.toDomain() })
}

/** Invoice (`YYYY-MM`) the API assigns to a purchase, from its date and the card closing rule. */
suspend fun OpenMonetisApiClient.fetchCardInvoicePeriod(
    baseUrl: String,
    sessionToken: String,
    cardId: String,
    purchaseDate: String,
): AppResult<String> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/cards/$cardId/invoice-period") {
        withBearerToken(sessionToken)
        parameter("purchaseDate", purchaseDate)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<CardInvoicePeriodDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.period)
}

suspend fun OpenMonetisApiClient.createTransaction(
    baseUrl: String,
    sessionToken: String,
    payload: CreateTransactionPayload,
    idempotencyKey: String,
): AppResult<TransactionItem> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/transactions") {
        withBearerToken(sessionToken)
        withIdempotencyKey(idempotencyKey)
        contentType(ContentType.Application.Json)
        setBody(payload)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<TransactionDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.confirmInboxItem(
    baseUrl: String,
    sessionToken: String,
    inboxId: String,
    payload: CreateTransactionPayload,
    idempotencyKey: String,
): AppResult<TransactionItem> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/inbox/$inboxId/confirm") {
        withBearerToken(sessionToken)
        withIdempotencyKey(idempotencyKey)
        contentType(ContentType.Application.Json)
        setBody(payload)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<TransactionDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.prepareAttachment(
    baseUrl: String,
    sessionToken: String,
    transactionId: String,
    fileName: String,
    fileSize: Long,
    mimeType: String,
): AppResult<PreparedAttachment> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/attachments/prepare") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(
            PrepareAttachmentRequest(
                transactionId = transactionId,
                fileName = fileName,
                fileSize = fileSize,
                mimeType = mimeType,
            ),
        )
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<PreparedAttachmentDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.uploadAttachmentBytes(
    uploadUrl: String,
    bytes: ByteArray,
    mimeType: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.put(uploadUrl) {
        setBody(ByteArrayContent(bytes, ContentType.parse(mimeType)))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.confirmAttachment(
    baseUrl: String,
    sessionToken: String,
    uploadId: String,
    transactionId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/attachments/confirm") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(ConfirmAttachmentRequest(uploadId = uploadId, transactionId = transactionId))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}
