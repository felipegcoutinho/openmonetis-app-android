package com.openmonetis.core.model

import kotlinx.serialization.Serializable

@Serializable
data class CategoryItem(
    val id: String,
    val name: String,
    val type: String,
    val icon: String? = null,
    val isSystem: Boolean = false,
    val parentId: String? = null,
    val parentName: String? = null,
)

@Serializable
data class PersonItem(
    val id: String,
    val name: String,
    val email: String? = null,
    val avatarUrl: String? = null,
    val providerAvatarUrl: String? = null,
    val role: String = "external",
    val status: String = "active",
    val note: String? = null,
) {
    val effectiveAvatarUrl: String?
        get() = avatarUrl?.takeIf { it.isNotBlank() } ?: providerAvatarUrl?.takeIf { it.isNotBlank() }

    val isAdmin: Boolean
        get() = role == "admin"
}

@Serializable
data class TagItem(
    val id: String,
    val name: String,
    val color: String = "neutral",
    val status: String = "active",
)

@Serializable
data class EstablishmentLogoResult(
    val name: String,
    val domain: String,
    val logoUrl: String,
)

@Serializable
data class InstallmentOption(
    val count: Int,
    val minimumAmount: Double,
    val maximumAmount: Double,
)

@Serializable
data class TransactionSplitInput(
    val personId: String,
    val amount: Double,
)

@Serializable
data class CreateTransactionPayload(
    val type: String,
    val condition: String = "single",
    val paymentMethod: String,
    val name: String,
    val amount: Double,
    val purchaseDate: String,
    val personId: String,
    val accountId: String? = null,
    val cardId: String? = null,
    val categoryId: String? = null,
    val sourceAccountId: String? = null,
    val destinationAccountId: String? = null,
    val invoicePeriod: String? = null,
    val dueDate: String? = null,
    val installmentCount: Int? = null,
    val recurrenceFrequency: String? = null,
    val isSettled: Boolean? = null,
    val note: String? = null,
    val tagIds: List<String>? = null,
    val splitShares: List<TransactionSplitInput>? = null,
)

@Serializable
data class PreparedAttachment(
    val uploadId: String,
    val uploadUrl: String,
)

@Serializable
data class PendingLocalAttachment(
    val localPath: String,
    val fileName: String,
    val mimeType: String,
    val fileSize: Long,
)

@Serializable
data class FormCatalogs(
    val accounts: List<AccountItem> = emptyList(),
    val cards: List<CardItem> = emptyList(),
    val categories: List<CategoryItem> = emptyList(),
    val people: List<PersonItem> = emptyList(),
    val tags: List<TagItem> = emptyList(),
    val recentEstablishments: List<String> = emptyList(),
    val establishmentLogos: Map<String, String> = emptyMap(),
)

data class PendingOutboxSummary(
    val id: String,
    val name: String,
    val amount: Double,
    val type: String,
    val attachmentCount: Int,
    val attemptCount: Int,
    val lastError: String? = null,
)
