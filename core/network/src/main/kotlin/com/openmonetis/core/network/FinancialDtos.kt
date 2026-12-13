package com.openmonetis.core.network

import com.openmonetis.core.model.AccountItem
import com.openmonetis.core.model.CardInvoiceSummary
import com.openmonetis.core.model.CardItem
import com.openmonetis.core.model.DashboardAccountSummary
import com.openmonetis.core.model.DashboardAccountsSnapshot
import com.openmonetis.core.model.DashboardAttentionItem
import com.openmonetis.core.model.DashboardCategoryExpense
import com.openmonetis.core.model.DashboardDistributionSlice
import com.openmonetis.core.model.DashboardExpenseDistribution
import com.openmonetis.core.model.DashboardHistoryPoint
import com.openmonetis.core.model.DashboardMetricPair
import com.openmonetis.core.model.DashboardMetrics
import com.openmonetis.core.model.DashboardPaymentStatus
import com.openmonetis.core.model.DashboardPaymentStatusBucket
import com.openmonetis.core.model.DashboardPeopleExpenses
import com.openmonetis.core.model.DashboardPersonExpenseItem
import com.openmonetis.core.model.DashboardSnapshot
import com.openmonetis.core.model.InboxCounts
import com.openmonetis.core.model.InboxItem
import com.openmonetis.core.model.InboxMatchCandidate
import com.openmonetis.core.model.InboxMatchesResult
import com.openmonetis.core.model.InboxPage
import com.openmonetis.core.model.TransactionItem
import com.openmonetis.core.model.TransactionSplitShare
import com.openmonetis.core.model.TransactionsPage
import com.openmonetis.core.model.UserPreferences
import kotlinx.serialization.Serializable

@Serializable
internal data class UserPreferencesDto(
    val theme: String = "system",
    val lightPalette: String = "openmonetis",
    val darkPalette: String = "openmonetis",
    val hideValuesOnStart: Boolean = false,
    val defaultPaymentMethod: String = "credit_card",
    val defaultAccountId: String? = null,
    val defaultCardId: String? = null,
    val notificationDueSoonDays: Int = 5,
    val transactionsPageSize: Int = 30,
    val mobileShortcut: String = "accounts",
    val startPage: String = "dashboard",
) {
    fun toDomain() = UserPreferences(
        theme = theme,
        lightPalette = lightPalette,
        darkPalette = darkPalette,
        hideValuesOnStart = hideValuesOnStart,
        defaultPaymentMethod = defaultPaymentMethod,
        defaultAccountId = defaultAccountId,
        defaultCardId = defaultCardId,
        notificationDueSoonDays = notificationDueSoonDays,
        transactionsPageSize = transactionsPageSize,
        mobileShortcut = mobileShortcut,
        startPage = startPage,
    )
}

@Serializable
internal data class MetricPairDto(
    val current: Double,
    val previous: Double,
    val hasPreviousData: Boolean,
) {
    fun toDomain() = DashboardMetricPair(current, previous, hasPreviousData)
}

@Serializable
internal data class DashboardHistoryEntryDto(
    val period: String,
    val income: Double,
    val expenses: Double,
    val balance: Double,
) {
    fun toDomain() = DashboardHistoryPoint(period, income, expenses, balance)
}

@Serializable
internal data class DashboardMetricsDto(
    val period: String,
    val previousPeriod: String,
    val income: MetricPairDto,
    val expenses: MetricPairDto,
    val balance: MetricPairDto,
    val projected: MetricPairDto,
    val history: List<DashboardHistoryEntryDto> = emptyList(),
) {
    fun toDomain() = DashboardMetrics(
        period = period,
        previousPeriod = previousPeriod,
        income = income.toDomain(),
        expenses = expenses.toDomain(),
        balance = balance.toDomain(),
        projected = projected.toDomain(),
        history = history.map { it.toDomain() },
    )
}

@Serializable
internal data class DashboardAccountDto(
    val id: String,
    val name: String,
    val type: String,
    val logo: String? = null,
    val balance: Double,
    val excludeFromBalance: Boolean = false,
) {
    fun toDomain() = DashboardAccountSummary(id, name, type, logo, balance, excludeFromBalance)
}

@Serializable
internal data class DashboardAccountsDto(
    val period: String,
    val totalBalance: Double,
    val items: List<DashboardAccountDto>,
) {
    fun toDomain() = DashboardAccountsSnapshot(
        period = period,
        totalBalance = totalBalance,
        items = items.map { it.toDomain() },
    )
}

@Serializable
internal data class PaymentStatusBucketDto(
    val total: Double,
    val confirmed: Double,
    val pending: Double,
) {
    fun toDomain() = DashboardPaymentStatusBucket(total, confirmed, pending)
}

@Serializable
internal data class DashboardPaymentStatusDto(
    val period: String,
    val income: PaymentStatusBucketDto,
    val expenses: PaymentStatusBucketDto,
) {
    fun toDomain() = DashboardPaymentStatus(
        period = period,
        income = income.toDomain(),
        expenses = expenses.toDomain(),
    )
}

@Serializable
internal data class DashboardCategoryItemDto(
    val categoryId: String,
    val categoryName: String,
    val categoryIcon: String? = null,
    val amount: Double,
    val count: Int,
    val percentage: Double,
) {
    fun toDomain() = DashboardCategoryExpense(
        categoryId = categoryId,
        categoryName = categoryName,
        categoryIcon = categoryIcon,
        amount = amount,
        count = count,
        percentage = percentage,
    )
}

@Serializable
internal data class DashboardCategoryBreakdownDto(
    val expenses: List<DashboardCategoryItemDto> = emptyList(),
    val income: List<DashboardCategoryItemDto> = emptyList(),
)

@Serializable
internal data class DashboardDistributionSliceDto(
    val key: String,
    val amount: Double,
    val count: Int = 0,
    val percentage: Double = 0.0,
) {
    fun toDomain() = DashboardDistributionSlice(key, amount, count, percentage)
}

@Serializable
internal data class DashboardExpenseDistributionDto(
    val period: String = "",
    val totalAmount: Double = 0.0,
    val transactionCount: Int = 0,
    val conditions: List<DashboardDistributionSliceDto> = emptyList(),
    val paymentMethods: List<DashboardDistributionSliceDto> = emptyList(),
) {
    fun toDomain(fallbackPeriod: String) = DashboardExpenseDistribution(
        period = period.ifBlank { fallbackPeriod },
        totalAmount = totalAmount,
        transactionCount = transactionCount,
        conditions = conditions.map { it.toDomain() },
        paymentMethods = paymentMethods.map { it.toDomain() },
    )
}

@Serializable
internal data class DashboardPersonExpenseItemDto(
    val personId: String,
    val personName: String,
    val personAvatarUrl: String? = null,
    val personRole: String = "external",
    val personStatus: String = "active",
    val amount: Double,
    val previousAmount: Double = 0.0,
    val count: Int = 0,
    val percentage: Double = 0.0,
) {
    fun toDomain() = DashboardPersonExpenseItem(
        personId = personId,
        personName = personName,
        personAvatarUrl = personAvatarUrl,
        personRole = personRole,
        personStatus = personStatus,
        amount = amount,
        previousAmount = previousAmount,
        count = count,
        percentage = percentage,
    )
}

@Serializable
internal data class DashboardPeopleExpensesDto(
    val period: String = "",
    val totalAmount: Double = 0.0,
    val items: List<DashboardPersonExpenseItemDto> = emptyList(),
) {
    fun toDomain(fallbackPeriod: String) = DashboardPeopleExpenses(
        period = period.ifBlank { fallbackPeriod },
        totalAmount = totalAmount,
        items = items.map { it.toDomain() },
    )
}

@Serializable
internal data class DashboardSnapshotDto(
    val metrics: DashboardMetricsDto,
    val accounts: DashboardAccountsDto,
    val paymentStatus: DashboardPaymentStatusDto,
    val expenseDistribution: DashboardExpenseDistributionDto? = null,
    val categoryBreakdown: DashboardCategoryBreakdownDto = DashboardCategoryBreakdownDto(),
    val peopleExpenses: DashboardPeopleExpensesDto? = null,
) {
    fun toDomain() = DashboardSnapshot(
        metrics = metrics.toDomain(),
        accounts = accounts.toDomain(),
        paymentStatus = paymentStatus.toDomain(),
        expenseDistribution = expenseDistribution?.toDomain(metrics.period)
            ?: DashboardExpenseDistribution(period = metrics.period),
        topExpenseCategories = categoryBreakdown.expenses.take(6).map { it.toDomain() },
        topIncomeCategories = categoryBreakdown.income.take(6).map { it.toDomain() },
        peopleExpenses = peopleExpenses?.toDomain(metrics.period)
            ?: DashboardPeopleExpenses(period = metrics.period),
    )
}

@Serializable
internal data class DashboardAttentionItemDto(
    val id: String,
    val kind: String,
    val severity: String,
    val title: String? = null,
    val logo: String? = null,
    val amount: Double? = null,
    val dueDate: String? = null,
    val daysUntilDue: Int? = null,
    val count: Int? = null,
    val usagePercentage: Double? = null,
    val budgetStatus: String? = null,
    val referenceId: String? = null,
    val period: String? = null,
) {
    fun toDomain() = DashboardAttentionItem(
        id = id,
        kind = kind,
        severity = severity,
        title = title,
        logo = logo,
        amount = amount,
        dueDate = dueDate,
        daysUntilDue = daysUntilDue,
        count = count,
        usagePercentage = usagePercentage,
        budgetStatus = budgetStatus,
        referenceId = referenceId,
        period = period,
    )
}

@Serializable
internal data class DashboardAttentionResponseDto(
    val period: String,
    val items: List<DashboardAttentionItemDto>,
)

@Serializable
internal data class TransactionSplitShareDto(
    val personId: String,
    val personName: String,
    val personAvatarUrl: String? = null,
    val amount: Double,
) {
    fun toDomain() = TransactionSplitShare(
        personId = personId,
        personName = personName,
        personAvatarUrl = personAvatarUrl,
        amount = amount,
    )
}

@Serializable
internal data class TransactionDto(
    val id: String,
    val recordId: String? = null,
    val recurringRuleId: String? = null,
    val seriesId: String? = null,
    val isRecurring: Boolean = false,
    val type: String,
    val origin: String? = null,
    val condition: String,
    val paymentMethod: String? = null,
    val name: String,
    val amount: Double,
    val displayAmount: Double,
    val purchaseDate: String,
    val dueDate: String? = null,
    val settledDate: String? = null,
    val boletoPaymentDate: String? = null,
    val period: String,
    val personId: String? = null,
    val personName: String? = null,
    val personAvatarUrl: String? = null,
    val accountId: String? = null,
    val accountName: String? = null,
    val accountLogo: String? = null,
    val cardId: String? = null,
    val cardName: String? = null,
    val cardLogo: String? = null,
    val categoryId: String? = null,
    val categoryName: String? = null,
    val categoryIcon: String? = null,
    val tagIds: List<String> = emptyList(),
    val sourceAccountId: String? = null,
    val sourceAccountName: String? = null,
    val sourceAccountLogo: String? = null,
    val destinationAccountId: String? = null,
    val destinationAccountName: String? = null,
    val destinationAccountLogo: String? = null,
    val currentInstallment: Int? = null,
    val installmentCount: Int? = null,
    val recurrenceFrequency: String? = null,
    val recurrenceEndDate: String? = null,
    val isSettled: Boolean? = null,
    val splitShares: List<TransactionSplitShareDto> = emptyList(),
    val isDivided: Boolean = false,
    val refundSourceId: String? = null,
    val refundedAmount: Double = 0.0,
    val refundableAmount: Double = 0.0,
    val hasAttachments: Boolean = false,
    val note: String? = null,
) {
    fun toDomain() = TransactionItem(
        id = id,
        recordId = recordId,
        recurringRuleId = recurringRuleId,
        seriesId = seriesId,
        isRecurring = isRecurring,
        type = type,
        origin = origin,
        condition = condition,
        paymentMethod = paymentMethod,
        name = name,
        amount = amount,
        displayAmount = displayAmount,
        purchaseDate = purchaseDate,
        dueDate = dueDate,
        settledDate = settledDate,
        boletoPaymentDate = boletoPaymentDate,
        period = period,
        personId = personId,
        personName = personName,
        personAvatarUrl = personAvatarUrl,
        accountId = accountId,
        accountName = accountName,
        accountLogo = accountLogo,
        cardId = cardId,
        cardName = cardName,
        cardLogo = cardLogo,
        categoryId = categoryId,
        categoryName = categoryName,
        categoryIcon = categoryIcon,
        tagIds = tagIds,
        sourceAccountId = sourceAccountId,
        sourceAccountName = sourceAccountName,
        sourceAccountLogo = sourceAccountLogo,
        destinationAccountId = destinationAccountId,
        destinationAccountName = destinationAccountName,
        destinationAccountLogo = destinationAccountLogo,
        currentInstallment = currentInstallment,
        installmentCount = installmentCount,
        recurrenceFrequency = recurrenceFrequency,
        recurrenceEndDate = recurrenceEndDate,
        isSettled = isSettled,
        splitShares = splitShares.map { it.toDomain() },
        isDivided = isDivided,
        refundSourceId = refundSourceId,
        refundedAmount = refundedAmount,
        refundableAmount = refundableAmount,
        hasAttachments = hasAttachments,
        note = note,
    )
}

@Serializable
internal data class PaginatedTransactionsDto(
    val items: List<TransactionDto>,
    val total: Int,
    val page: Int,
    val pageSize: Int,
) {
    fun toDomain() = TransactionsPage(
        items = items.map { it.toDomain() },
        total = total,
        page = page,
        pageSize = pageSize,
    )
}

@Serializable
internal data class SettleTransactionsRequest(
    val ids: List<String>,
    val isSettled: Boolean,
)

@Serializable
internal data class SettleRecurringOccurrenceRequest(
    val recurringRuleId: String,
    val purchaseDate: String,
    val isSettled: Boolean,
)

@Serializable
internal data class AccountPeriodSummaryDto(
    val openingBalance: Double,
    val income: Double,
    val expenses: Double,
    val netAmount: Double,
    val balance: Double,
)

@Serializable
internal data class AccountDto(
    val id: String,
    val name: String,
    val type: String,
    val logo: String? = null,
    val note: String? = null,
    val excludeFromBalance: Boolean = false,
    val allowNegativeBalance: Boolean = false,
    val isArchived: Boolean = false,
    val summary: AccountPeriodSummaryDto,
) {
    fun toDomain() = AccountItem(
        id = id,
        name = name,
        type = type,
        logo = logo,
        note = note,
        excludeFromBalance = excludeFromBalance,
        allowNegativeBalance = allowNegativeBalance,
        isArchived = isArchived,
        openingBalance = summary.openingBalance,
        income = summary.income,
        expenses = summary.expenses,
        netAmount = summary.netAmount,
        balance = summary.balance,
    )
}

@Serializable
internal data class CardInvoiceSummaryDto(
    val period: String,
    val amount: Double,
    val paidAmount: Double,
    val remainingAmount: Double,
    val status: String,
    val closingDate: String,
    val dueDate: String,
    val totalLimit: Double,
    val usedLimit: Double,
    val availableLimit: Double,
    val usagePercentage: Double,
) {
    fun toDomain() = CardInvoiceSummary(
        period = period,
        amount = amount,
        paidAmount = paidAmount,
        remainingAmount = remainingAmount,
        status = status,
        closingDate = closingDate,
        dueDate = dueDate,
        totalLimit = totalLimit,
        usedLimit = usedLimit,
        availableLimit = availableLimit,
        usagePercentage = usagePercentage,
    )
}

@Serializable
internal data class CardDto(
    val id: String,
    val accountId: String,
    val name: String,
    val brand: String,
    val status: String,
    val limit: Double,
    val logo: String? = null,
    val note: String? = null,
    val closingDay: Int? = null,
    val dueDay: Int,
    val invoiceSummary: CardInvoiceSummaryDto,
) {
    fun toDomain() = CardItem(
        id = id,
        accountId = accountId,
        name = name,
        brand = brand,
        status = status,
        limit = limit,
        logo = logo,
        note = note,
        closingDay = closingDay,
        dueDay = dueDay,
        invoiceSummary = invoiceSummary.toDomain(),
    )
}

@Serializable
internal data class InboxItemDto(
    val id: String,
    val sourceAppName: String? = null,
    val originalText: String,
    val notificationTimestamp: String,
    val parsedName: String? = null,
    val parsedAmount: Double? = null,
    val status: String,
    val transactionId: String? = null,
    val resolution: String? = null,
) {
    fun toDomain() = InboxItem(
        id = id,
        sourceAppName = sourceAppName,
        originalText = originalText,
        notificationTimestamp = notificationTimestamp,
        parsedName = parsedName,
        parsedAmount = parsedAmount,
        status = status,
        transactionId = transactionId,
        resolution = resolution,
    )
}

@Serializable
internal data class InboxCountsDto(
    val pending: Int = 0,
    val processed: Int = 0,
    val discarded: Int = 0,
) {
    fun toDomain() = InboxCounts(pending, processed, discarded)
}

@Serializable
internal data class InboxPendingSummaryDto(
    val totalAmount: Double = 0.0,
    val pendingCount: Int = 0,
)

@Serializable
internal data class InboxPageDto(
    val items: List<InboxItemDto>,
    val counts: InboxCountsDto = InboxCountsDto(),
    val pendingSummary: InboxPendingSummaryDto = InboxPendingSummaryDto(),
    val total: Int = 0,
) {
    fun toDomain() = InboxPage(
        items = items.map { it.toDomain() },
        counts = counts.toDomain(),
        pendingTotalAmount = pendingSummary.totalAmount,
        total = total,
    )
}

@Serializable
internal data class InboxSnapshotDto(
    val pendingCount: Int = 0,
)

@Serializable
internal data class InboxMatchCandidateDto(
    val transactionId: String,
    val name: String,
    val type: String,
    val paymentMethod: String? = null,
    val amount: Double,
    val purchaseDate: String,
    val isSettled: Boolean,
    val accountName: String? = null,
    val cardName: String? = null,
    val dayDistance: Int,
) {
    fun toDomain() = InboxMatchCandidate(
        transactionId = transactionId,
        name = name,
        type = type,
        paymentMethod = paymentMethod,
        amount = amount,
        purchaseDate = purchaseDate,
        isSettled = isSettled,
        accountName = accountName,
        cardName = cardName,
        dayDistance = dayDistance,
    )
}

@Serializable
internal data class InboxMatchesDto(
    val status: String,
    val candidates: List<InboxMatchCandidateDto>,
) {
    fun toDomain() = InboxMatchesResult(
        status = status,
        candidates = candidates.map { it.toDomain() },
    )
}

@Serializable
internal data class ProcessInboxItemRequest(
    val transactionId: String,
)
