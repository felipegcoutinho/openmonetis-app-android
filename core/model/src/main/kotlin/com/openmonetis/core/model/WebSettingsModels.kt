package com.openmonetis.core.model

import kotlinx.serialization.Serializable

@Serializable
data class UpdateUserPreferencesPayload(
    val theme: String? = null,
    val lightPalette: String? = null,
    val darkPalette: String? = null,
    val hideValuesOnStart: Boolean? = null,
    val defaultPaymentMethod: String? = null,
    val includeDefaultAccountId: Boolean = false,
    val defaultAccountId: String? = null,
    val includeDefaultCardId: Boolean = false,
    val defaultCardId: String? = null,
    val notificationDueSoonDays: Int? = null,
    val transactionsPageSize: Int? = null,
    val mobileShortcut: String? = null,
    val startPage: String? = null,
)

@Serializable
data class SettingsSecurityInfo(
    val passwordChangeAvailable: Boolean,
)

@Serializable
data class PasskeySummary(
    val id: String,
    val name: String? = null,
    val deviceType: String = "",
    val backedUp: Boolean = false,
    val createdAt: String? = null,
)

@Serializable
data class DueDateBusinessCalendar(
    val workingWeekdays: List<Int> = listOf(1, 2, 3, 4, 5),
    val includeNationalHolidays: Boolean = true,
    val holidays: List<String> = emptyList(),
    val recurringHolidays: List<String> = emptyList(),
)

@Serializable
data class DueDateRuleItem(
    val id: String,
    val name: String,
    val target: String, // "payable" | "invoice"
    val scope: String, // "all" | "selected"
    val cardIds: List<String> = emptyList(),
    val transactionIds: List<String> = emptyList(),
    val seriesIds: List<String> = emptyList(),
    val adjustment: String, // "next" | "previous" | "none"
    val weekends: Boolean = true,
    val holidays: Boolean = true,
)

@Serializable
data class DueDateRulesConfig(
    val revision: Int = 0,
    val effectiveFrom: String = "",
    val calendar: DueDateBusinessCalendar = DueDateBusinessCalendar(),
    val rules: List<DueDateRuleItem> = emptyList(),
)

@Serializable
data class DueDateRuleCardOption(
    val id: String,
    val name: String,
)

@Serializable
data class DueDateRulePayableOption(
    val id: String,
    val name: String,
    val kind: String, // "transaction" | "series"
)

@Serializable
data class DueDateRuleOptions(
    val cards: List<DueDateRuleCardOption> = emptyList(),
    val payables: List<DueDateRulePayableOption> = emptyList(),
)

@Serializable
data class DueDateHolidayItem(
    val id: String,
    val date: String,
)

@Serializable
data class DueDateRulesPreviewItem(
    val id: String,
    val name: String,
    val target: String,
    val originalDueDate: String,
    val currentDueDate: String,
    val dueDate: String,
    val ruleName: String? = null,
)

@Serializable
data class DueDateRulesPreview(
    val items: List<DueDateRulesPreviewItem> = emptyList(),
    val from: String = "",
    val through: String = "",
)

@Serializable
data class MobilePairedSessionItem(
    val id: String,
    val deviceName: String,
    val userAgent: String? = null,
    val createdAt: String,
    val expiresAt: String,
)

@Serializable
data class CreatedMobilePairingCode(
    val id: String,
    val deviceName: String,
    val code: String,
    val expiresAt: String,
    val createdAt: String,
)

@Serializable
data class DeviceTokenSummary(
    val id: String,
    val name: String,
    val tokenPrefix: String,
    val lastUsedAt: String? = null,
    val expiresAt: String,
    val expiresSoon: Boolean = false,
    val recentCaptureCount: Int = 0,
    val createdAt: String,
)

@Serializable
data class AiProviderModelOption(
    val id: String,
    val name: String,
    val isDefault: Boolean = false,
)

@Serializable
data class AiProviderItem(
    val provider: String,
    val status: String, // "connected" | "disconnected" | "unavailable"
    val consentedAt: String? = null,
    val preferredModel: String? = null,
    val accountEmail: String? = null,
    val models: List<AiProviderModelOption> = emptyList(),
)

@Serializable
data class AiProvidersSnapshot(
    val enabled: Boolean = false,
    val items: List<AiProviderItem> = emptyList(),
)

@Serializable
data class AiDataSharingConfig(
    val scopes: List<String> = emptyList(),
    val isFull: Boolean = false,
    val retentionDays: Int? = null,
    val updatedAt: String? = null,
)

@Serializable
data class AiDataHistoryDeleted(
    val chats: Int = 0,
    val diagnoses: Int = 0,
)
