package com.openmonetis.core.model

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

enum class TransactionActionScope(val apiValue: String, val labelPtBr: String) {
    SINGLE("single", "Somente este"),
    FUTURE("future", "Este e futuros"),
    SERIES("series", "Toda a série"),
}

@Serializable
data class UpdateTransactionPayload(
    val type: String? = null,
    val condition: String? = null,
    val paymentMethod: String? = null,
    val name: String? = null,
    val amount: Double? = null,
    val purchaseDate: String? = null,
    val invoicePeriod: String? = null,
    val personId: String? = null,
    val accountId: String? = null,
    val cardId: String? = null,
    val categoryId: String? = null,
    val sourceAccountId: String? = null,
    val destinationAccountId: String? = null,
    val dueDate: String? = null,
    val boletoPaymentDate: String? = null,
    val installmentCount: Int? = null,
    val recurrenceFrequency: String? = null,
    val recurrenceEndDate: String? = null,
    val isSettled: Boolean? = null,
    val note: String? = null,
    val tagIds: List<String>? = null,
    val splitShares: List<TransactionSplitInput>? = null,
)

@Serializable
data class CreateTransactionRefundPayload(
    val amount: Double,
    val receivedAt: String,
    val invoicePeriod: String? = null,
    val note: String? = null,
)

@Serializable
data class TransactionRefundResult(
    val id: String,
    val sourceTransactionId: String,
    val amount: Double,
    val remainingRefundableAmount: Double,
)

@Serializable
data class TransactionAttachmentItem(
    val id: String,
    val fileName: String,
    val fileSize: Long,
    val mimeType: String,
    val createdAt: String,
)

@Serializable
data class AttachmentDownloadUrl(
    val url: String,
    val expiresAt: String,
)

@Serializable
data class InvoicePersonBalance(
    val personId: String,
    val personName: String,
    val personAvatarUrl: String? = null,
    val personRole: String = "external",
    val amount: Double,
    val paidAmount: Double,
    val remainingAmount: Double,
)

@Serializable
data class InvoicePaymentSummary(
    val id: String,
    val amount: Double,
    val paidAt: String,
)

@Serializable
data class InvoicePaymentAccountOption(
    val id: String,
    val name: String,
    val logo: String? = null,
)

@Serializable
data class DashboardInvoice(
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
    val latestPayment: InvoicePaymentSummary? = null,
    val payments: List<InvoicePaymentSummary> = emptyList(),
    val people: List<InvoicePersonBalance> = emptyList(),
)

@Serializable
data class DashboardInvoicesSnapshot(
    val period: String,
    val totalRemaining: Double,
    val accounts: List<InvoicePaymentAccountOption> = emptyList(),
    val items: List<DashboardInvoice> = emptyList(),
)

@Serializable
data class InvoicePaymentAllocationInput(
    val personId: String,
    val amount: Double,
)

@Serializable
data class CreateInvoicePaymentPayload(
    val accountId: String? = null,
    val paidAt: String,
    val allocations: List<InvoicePaymentAllocationInput>,
)

@Serializable
data class InvoicePaymentResult(
    val id: String,
    val amount: Double,
    val accountAmount: Double,
    val remainingAmount: Double,
    val status: String,
)

@Serializable
data class ReopenInvoiceResult(
    val reversedPaymentCount: Int,
    val reversedAmount: Double,
)

@Serializable
data class NoteChecklistItem(
    val id: String,
    val text: String,
    val isCompleted: Boolean,
    val position: Int = 0,
)

@Serializable
data class NoteItem(
    val id: String,
    val title: String,
    val kind: String,
    val content: String? = null,
    val dueDate: String? = null,
    val isCompleted: Boolean = false,
    val isArchived: Boolean = false,
    val items: List<NoteChecklistItem> = emptyList(),
    val totalItemCount: Int = 0,
    val completedItemCount: Int = 0,
    val completionPercentage: Int = 0,
    val attachmentCount: Int = 0,
    val version: Int = 1,
    val createdAt: String = "",
    val updatedAt: String = "",
)

@Serializable
data class NotesPage(
    val items: List<NoteItem> = emptyList(),
    val total: Int = 0,
    val hasMore: Boolean = false,
)

@Serializable
data class CreateChecklistItemPayload(
    val text: String,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ReplaceChecklistItemPayload(
    val id: String? = null,
    val text: String,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    val isCompleted: Boolean = false,
)

sealed interface NoteDraftPayload {
    data class TextNote(
        val title: String,
        val content: String,
    ) : NoteDraftPayload

    data class ChecklistNote(
        val title: String,
        val items: List<ReplaceChecklistItemPayload>,
    ) : NoteDraftPayload

    data class TaskNote(
        val title: String,
        val content: String?,
        val dueDate: String,
        val isCompleted: Boolean = false,
    ) : NoteDraftPayload
}

@Serializable
data class DueDateReminderSettings(
    val enabled: Boolean = true,
    val daysBefore: Int = 2,
    val lastNotifiedDateIso: String? = null,
)

@Serializable
data class WidgetAttentionPreview(
    val id: String,
    val kind: String,
    val title: String,
    val amount: Double? = null,
    val dueDate: String? = null,
    val daysUntilDue: Int? = null,
    val severity: String = "info",
)

@Serializable
data class WidgetSnapshot(
    val period: String,
    val totalBalance: Double,
    val projectedBalance: Double,
    val inboxPendingCount: Int = 0,
    val hideValues: Boolean = false,
    val attentionItems: List<WidgetAttentionPreview> = emptyList(),
    val updatedAtEpochMs: Long = 0L,
)
