package com.openmonetis.core.network

import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.AttachmentDownloadUrl
import com.openmonetis.core.model.CreateChecklistItemPayload
import com.openmonetis.core.model.CreateInvoicePaymentPayload
import com.openmonetis.core.model.CreateTransactionRefundPayload
import com.openmonetis.core.model.DashboardInvoice
import com.openmonetis.core.model.DashboardInvoicesSnapshot
import com.openmonetis.core.model.InvoicePaymentAccountOption
import com.openmonetis.core.model.InvoicePaymentResult
import com.openmonetis.core.model.InvoicePaymentSummary
import com.openmonetis.core.model.InvoicePersonBalance
import com.openmonetis.core.model.NoteChecklistItem
import com.openmonetis.core.model.NoteDraftPayload
import com.openmonetis.core.model.NoteItem
import com.openmonetis.core.model.NotesPage
import com.openmonetis.core.model.ReopenInvoiceResult
import com.openmonetis.core.model.ReplaceChecklistItemPayload
import com.openmonetis.core.model.TransactionActionScope
import com.openmonetis.core.model.TransactionAttachmentItem
import com.openmonetis.core.model.TransactionItem
import com.openmonetis.core.model.TransactionRefundResult
import com.openmonetis.core.model.UpdateTransactionPayload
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
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
private data class TransactionScopeBody(
    val scope: String,
)

@Serializable
private data class CreateTextNoteRequest(
    val title: String,
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    val kind: String = "text",
    val content: String,
)

@Serializable
private data class CreateChecklistNoteRequest(
    val title: String,
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    val kind: String = "checklist",
    val items: List<CreateChecklistItemPayload>,
)

@Serializable
private data class CreateTaskNoteRequest(
    val title: String,
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    val kind: String = "task",
    val content: String? = null,
    val dueDate: String,
)

@Serializable
private data class ReplaceTextNoteRequest(
    val expectedVersion: Int,
    val title: String,
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    val kind: String = "text",
    val content: String,
)

@Serializable
private data class ReplaceChecklistNoteRequest(
    val expectedVersion: Int,
    val title: String,
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    val kind: String = "checklist",
    val items: List<ReplaceChecklistItemPayload>,
)

@Serializable
private data class ReplaceTaskNoteRequest(
    val expectedVersion: Int,
    val title: String,
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    val kind: String = "task",
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    val content: String? = null,
    val dueDate: String,
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    val isCompleted: Boolean = false,
)

@Serializable
private data class SetCompletedBody(
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    val isCompleted: Boolean,
)

@Serializable
private data class SetArchivedBody(
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    val isArchived: Boolean,
)

@Serializable
private data class AttachmentDto(
    val id: String,
    val fileName: String,
    val fileSize: Long,
    val mimeType: String,
    val createdAt: String,
) {
    fun toDomain() = TransactionAttachmentItem(id, fileName, fileSize, mimeType, createdAt)
}

@Serializable
private data class AttachmentUrlDto(
    val url: String,
    val expiresAt: String,
) {
    fun toDomain() = AttachmentDownloadUrl(url, expiresAt)
}

@Serializable
private data class TransactionRefundDto(
    val id: String,
    val sourceTransactionId: String,
    val amount: Double,
    val remainingRefundableAmount: Double,
) {
    fun toDomain() = TransactionRefundResult(id, sourceTransactionId, amount, remainingRefundableAmount)
}

@Serializable
private data class InvoicePersonBalanceDto(
    val personId: String,
    val personName: String,
    val personAvatarUrl: String? = null,
    val personRole: String = "external",
    val amount: Double,
    val paidAmount: Double,
    val remainingAmount: Double,
) {
    fun toDomain() = InvoicePersonBalance(
        personId = personId,
        personName = personName,
        personAvatarUrl = personAvatarUrl,
        personRole = personRole,
        amount = amount,
        paidAmount = paidAmount,
        remainingAmount = remainingAmount,
    )
}

@Serializable
private data class InvoicePaymentSummaryDto(
    val id: String,
    val amount: Double,
    val paidAt: String,
) {
    fun toDomain() = InvoicePaymentSummary(id, amount, paidAt)
}

@Serializable
private data class InvoicePaymentAccountOptionDto(
    val id: String,
    val name: String,
    val logo: String? = null,
) {
    fun toDomain() = InvoicePaymentAccountOption(id, name, logo)
}

@Serializable
private data class DashboardInvoiceDto(
    val cardId: String,
    val accountId: String,
    val cardName: String,
    val logo: String? = null,
    val period: String,
    val amount: Double,
    val paidAmount: Double,
    val remainingAmount: Double,
    val status: String,
    val closingDate: String,
    val dueDate: String,
    val paymentCount: Int = 0,
    val latestPayment: InvoicePaymentSummaryDto? = null,
    val payments: List<InvoicePaymentSummaryDto> = emptyList(),
    val people: List<InvoicePersonBalanceDto> = emptyList(),
) {
    fun toDomain() = DashboardInvoice(
        cardId = cardId,
        accountId = accountId,
        cardName = cardName,
        logo = logo,
        period = period,
        amount = amount,
        paidAmount = paidAmount,
        remainingAmount = remainingAmount,
        status = status,
        closingDate = closingDate,
        dueDate = dueDate,
        paymentCount = paymentCount,
        latestPayment = latestPayment?.toDomain(),
        payments = payments.map { it.toDomain() },
        people = people.map { it.toDomain() },
    )
}

@Serializable
private data class DashboardInvoicesDto(
    val period: String,
    val totalRemaining: Double,
    val accounts: List<InvoicePaymentAccountOptionDto> = emptyList(),
    val items: List<DashboardInvoiceDto> = emptyList(),
) {
    fun toDomain() = DashboardInvoicesSnapshot(
        period = period,
        totalRemaining = totalRemaining,
        accounts = accounts.map { it.toDomain() },
        items = items.map { it.toDomain() },
    )
}

@Serializable
private data class InvoicePaymentOutputDto(
    val id: String,
    val amount: Double,
    val accountAmount: Double,
    val remainingAmount: Double,
    val status: String,
) {
    fun toDomain() = InvoicePaymentResult(id, amount, accountAmount, remainingAmount, status)
}

@Serializable
private data class ReopenInvoiceOutputDto(
    val reversedPaymentCount: Int,
    val reversedAmount: Double,
) {
    fun toDomain() = ReopenInvoiceResult(reversedPaymentCount, reversedAmount)
}

@Serializable
private data class NoteChecklistItemDto(
    val id: String,
    val text: String,
    val isCompleted: Boolean,
    val position: Int = 0,
) {
    fun toDomain() = NoteChecklistItem(id, text, isCompleted, position)
}

@Serializable
private data class NoteDto(
    val id: String,
    val title: String,
    val kind: String,
    val content: String? = null,
    val dueDate: String? = null,
    val isCompleted: Boolean = false,
    val isArchived: Boolean = false,
    val items: List<NoteChecklistItemDto> = emptyList(),
    val totalItemCount: Int = 0,
    val completedItemCount: Int = 0,
    val completionPercentage: Int = 0,
    val attachmentCount: Int = 0,
    val version: Int = 1,
    val createdAt: String = "",
    val updatedAt: String = "",
) {
    fun toDomain() = NoteItem(
        id = id,
        title = title,
        kind = kind,
        content = content,
        dueDate = dueDate,
        isCompleted = isCompleted,
        isArchived = isArchived,
        items = items.map { it.toDomain() },
        totalItemCount = totalItemCount,
        completedItemCount = completedItemCount,
        completionPercentage = completionPercentage,
        attachmentCount = attachmentCount,
        version = version,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

@Serializable
private data class NotesPageDto(
    val items: List<NoteDto> = emptyList(),
    val total: Int = 0,
    val hasMore: Boolean = false,
) {
    fun toDomain() = NotesPage(
        items = items.map { it.toDomain() },
        total = total,
        hasMore = hasMore,
    )
}

// --- Transactions detail, edit, delete, copy, refund ---

suspend fun OpenMonetisApiClient.fetchTransactionById(
    baseUrl: String,
    sessionToken: String,
    recordId: String,
): AppResult<TransactionItem> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/transactions/$recordId") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<TransactionDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.updateTransaction(
    baseUrl: String,
    sessionToken: String,
    recordId: String,
    payload: UpdateTransactionPayload,
    scope: TransactionActionScope = TransactionActionScope.SINGLE,
): AppResult<TransactionItem> = executeSafely {
    val response = httpClient.patch("${baseUrl.trimEnd('/')}/api/v1/transactions/$recordId") {
        withBearerToken(sessionToken)
        parameter("scope", scope.apiValue)
        contentType(ContentType.Application.Json)
        setBody(payload)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<TransactionDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.deleteTransaction(
    baseUrl: String,
    sessionToken: String,
    recordId: String,
    scope: TransactionActionScope = TransactionActionScope.SINGLE,
): AppResult<Unit> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/transactions/$recordId") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(TransactionScopeBody(scope = scope.apiValue))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.copyTransaction(
    baseUrl: String,
    sessionToken: String,
    recordId: String,
): AppResult<TransactionItem> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/transactions/$recordId/copy") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(JsonObject(emptyMap()))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<TransactionDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.createTransactionRefund(
    baseUrl: String,
    sessionToken: String,
    recordId: String,
    payload: CreateTransactionRefundPayload,
): AppResult<TransactionRefundResult> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/transactions/$recordId/refunds") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(payload)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<TransactionRefundDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

// --- Transaction Attachments ---

suspend fun OpenMonetisApiClient.fetchTransactionAttachments(
    baseUrl: String,
    sessionToken: String,
    transactionId: String,
): AppResult<List<TransactionAttachmentItem>> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/attachments/transaction/$transactionId") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<List<AttachmentDto>>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.map { it.toDomain() })
}

suspend fun OpenMonetisApiClient.fetchAttachmentDownloadUrl(
    baseUrl: String,
    sessionToken: String,
    attachmentId: String,
    disposition: String = "inline",
): AppResult<AttachmentDownloadUrl> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/attachments/$attachmentId/download-url") {
        withBearerToken(sessionToken)
        parameter("disposition", disposition)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<AttachmentUrlDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.detachTransactionAttachment(
    baseUrl: String,
    sessionToken: String,
    transactionId: String,
    attachmentId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.delete(
        "${baseUrl.trimEnd('/')}/api/v1/attachments/transaction/$transactionId/$attachmentId",
    ) {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

// --- Invoices (payment / undo / reopen) ---

suspend fun OpenMonetisApiClient.fetchInvoices(
    baseUrl: String,
    sessionToken: String,
    period: String,
): AppResult<DashboardInvoicesSnapshot> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/invoices") {
        withBearerToken(sessionToken)
        parameter("period", period)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DashboardInvoicesDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.createInvoicePayment(
    baseUrl: String,
    sessionToken: String,
    cardId: String,
    period: String,
    payload: CreateInvoicePaymentPayload,
): AppResult<InvoicePaymentResult> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/invoices/$cardId/$period/payments") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(payload)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<InvoicePaymentOutputDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.undoInvoicePayment(
    baseUrl: String,
    sessionToken: String,
    cardId: String,
    period: String,
    paymentId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.delete(
        "${baseUrl.trimEnd('/')}/api/v1/invoices/$cardId/$period/payments/$paymentId",
    ) {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.reopenInvoice(
    baseUrl: String,
    sessionToken: String,
    cardId: String,
    period: String,
): AppResult<ReopenInvoiceResult> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/invoices/$cardId/$period/reopen") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(JsonObject(emptyMap()))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<ReopenInvoiceOutputDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

// --- Notes & Tasks ---

suspend fun OpenMonetisApiClient.fetchNotes(
    baseUrl: String,
    sessionToken: String,
    status: String = "active",
    kind: String? = null,
    query: String? = null,
    limit: Int = 60,
    offset: Int = 0,
): AppResult<NotesPage> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/notes") {
        withBearerToken(sessionToken)
        parameter("status", status)
        if (!kind.isNullOrBlank()) parameter("kind", kind)
        if (!query.isNullOrBlank()) parameter("q", query.trim())
        parameter("limit", limit)
        parameter("offset", offset)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<NotesPageDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.createNote(
    baseUrl: String,
    sessionToken: String,
    draft: NoteDraftPayload,
): AppResult<NoteItem> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/notes") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        when (draft) {
            is NoteDraftPayload.TextNote -> setBody(
                CreateTextNoteRequest(title = draft.title.trim(), content = draft.content.trim()),
            )
            is NoteDraftPayload.ChecklistNote -> setBody(
                CreateChecklistNoteRequest(
                    title = draft.title.trim(),
                    items = draft.items.map { CreateChecklistItemPayload(text = it.text.trim()) },
                ),
            )
            is NoteDraftPayload.TaskNote -> setBody(
                CreateTaskNoteRequest(
                    title = draft.title.trim(),
                    content = draft.content?.trim()?.takeIf { it.isNotEmpty() },
                    dueDate = draft.dueDate,
                ),
            )
        }
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<NoteDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.replaceNote(
    baseUrl: String,
    sessionToken: String,
    noteId: String,
    expectedVersion: Int,
    draft: NoteDraftPayload,
): AppResult<NoteItem> = executeSafely {
    val response = httpClient.put("${baseUrl.trimEnd('/')}/api/v1/notes/$noteId") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        when (draft) {
            is NoteDraftPayload.TextNote -> setBody(
                ReplaceTextNoteRequest(
                    expectedVersion = expectedVersion,
                    title = draft.title.trim(),
                    content = draft.content.trim(),
                ),
            )
            is NoteDraftPayload.ChecklistNote -> setBody(
                ReplaceChecklistNoteRequest(
                    expectedVersion = expectedVersion,
                    title = draft.title.trim(),
                    items = draft.items.map {
                        ReplaceChecklistItemPayload(
                            id = it.id,
                            text = it.text.trim(),
                            isCompleted = it.isCompleted,
                        )
                    },
                ),
            )
            is NoteDraftPayload.TaskNote -> setBody(
                ReplaceTaskNoteRequest(
                    expectedVersion = expectedVersion,
                    title = draft.title.trim(),
                    content = draft.content?.trim()?.takeIf { it.isNotEmpty() },
                    dueDate = draft.dueDate,
                    isCompleted = draft.isCompleted,
                ),
            )
        }
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<NoteDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.setNoteTaskCompletion(
    baseUrl: String,
    sessionToken: String,
    noteId: String,
    isCompleted: Boolean,
): AppResult<NoteItem> = executeSafely {
    val response = httpClient.patch("${baseUrl.trimEnd('/')}/api/v1/notes/$noteId/completion") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(SetCompletedBody(isCompleted = isCompleted))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<NoteDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.setNoteChecklistItemCompletion(
    baseUrl: String,
    sessionToken: String,
    noteId: String,
    itemId: String,
    isCompleted: Boolean,
): AppResult<NoteItem> = executeSafely {
    val response = httpClient.patch("${baseUrl.trimEnd('/')}/api/v1/notes/$noteId/items/$itemId") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(SetCompletedBody(isCompleted = isCompleted))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<NoteDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.setNoteArchived(
    baseUrl: String,
    sessionToken: String,
    noteId: String,
    isArchived: Boolean,
): AppResult<NoteItem> = executeSafely {
    val response = httpClient.patch("${baseUrl.trimEnd('/')}/api/v1/notes/$noteId/archive") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(SetArchivedBody(isArchived = isArchived))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<NoteDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.deleteNote(
    baseUrl: String,
    sessionToken: String,
    noteId: String,
    expectedVersion: Int,
): AppResult<Unit> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/notes/$noteId") {
        withBearerToken(sessionToken)
        parameter("expectedVersion", expectedVersion)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}
