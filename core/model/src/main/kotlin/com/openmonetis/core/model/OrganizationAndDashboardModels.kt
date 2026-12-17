package com.openmonetis.core.model

import kotlinx.serialization.Serializable

// --- Dashboard Widgets Models ---

@Serializable
data class DashboardHistoryPoint(
    val period: String,
    val income: Double,
    val expenses: Double,
    val balance: Double,
)

@Serializable
data class DashboardDistributionSlice(
    val key: String,
    val amount: Double,
    val count: Int,
    val percentage: Double,
)

@Serializable
data class DashboardExpenseDistribution(
    val period: String,
    val totalAmount: Double = 0.0,
    val transactionCount: Int = 0,
    val conditions: List<DashboardDistributionSlice> = emptyList(),
    val paymentMethods: List<DashboardDistributionSlice> = emptyList(),
)

@Serializable
data class DashboardPersonExpenseItem(
    val personId: String,
    val personName: String,
    val personAvatarUrl: String? = null,
    val personRole: String = "external",
    val personStatus: String = "active",
    val amount: Double,
    val previousAmount: Double = 0.0,
    val count: Int = 0,
    val percentage: Double = 0.0,
)

@Serializable
data class DashboardPeopleExpenses(
    val period: String,
    val totalAmount: Double = 0.0,
    val items: List<DashboardPersonExpenseItem> = emptyList(),
)

@Serializable
data class DashboardWidgetPreferences(
    val order: List<String> = DEFAULT_WIDGET_ORDER,
    val hidden: List<String> = emptyList(),
) {
    companion object {
        val DEFAULT_WIDGET_ORDER: List<String> = listOf(
            "attention",
            "accounts",
            "invoices",
            "bills",
            "payment-status",
            "recurring-expenses",
            "inbox",
            "budgets",
            "goals",
            "budget-rule",
            "income-expense-balance",
            "expense-categories",
            "income-categories",
            "people",
            "payment-conditions",
            "payment-methods",
            "notes",
        )
    }
}

@Serializable
data class DashboardBillItem(
    val id: String,
    val recordId: String? = null,
    val name: String,
    val paymentMethod: String,
    val amount: Double,
    val dueDate: String,
    val isSettled: Boolean = false,
    val status: String,
    val accountName: String? = null,
    val accountLogo: String? = null,
    val categoryName: String? = null,
    val categoryIcon: String? = null,
)

@Serializable
data class DashboardBillsSnapshot(
    val period: String,
    val totalOpen: Double = 0.0,
    val overdueCount: Int = 0,
    val items: List<DashboardBillItem> = emptyList(),
)

@Serializable
data class BudgetRecurrenceInfo(
    val ruleId: String,
    val startPeriod: String,
    val endPeriod: String? = null,
)

@Serializable
data class BudgetItem(
    val id: String,
    val budgetId: String? = null,
    val recurrence: BudgetRecurrenceInfo? = null,
    val categoryId: String,
    val categoryName: String,
    val categoryIcon: String? = null,
    val period: String,
    val amount: Double,
    val actualSpentAmount: Double = 0.0,
    val projectedAmount: Double = 0.0,
    val committedAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val exceededAmount: Double = 0.0,
    val usagePercentage: Double = 0.0,
    val status: String = "ok",
)

@Serializable
data class BudgetOverview(
    val period: String,
    val allocatedAmount: Double = 0.0,
    val actualSpentAmount: Double = 0.0,
    val projectedAmount: Double = 0.0,
    val committedAmount: Double = 0.0,
    val availableAmount: Double = 0.0,
    val exceededAmount: Double = 0.0,
    val usagePercentage: Double = 0.0,
    val unbudgetedCommittedAmount: Double = 0.0,
    val warningCount: Int = 0,
    val items: List<BudgetItem> = emptyList(),
)

@Serializable
data class GoalItem(
    val id: String,
    val name: String,
    val targetAmount: Double,
    val currentAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val progressPercentage: Double = 0.0,
    val targetDate: String? = null,
    val trackingType: String = "manual",
    val accountId: String? = null,
    val accountName: String? = null,
    val accountLogo: String? = null,
    val status: String = "active",
    val paceStatus: String? = null,
    val requiredMonthlyAmount: Double? = null,
)

@Serializable
data class BudgetRuleBucketSummary(
    val bucket: String,
    val targetPercentage: Int,
    val targetAmount: Double,
    val actualAmount: Double,
    val actualPercentage: Double? = null,
    val differenceAmount: Double = 0.0,
    val status: String = "on_track",
    val transactionCount: Int = 0,
)

@Serializable
data class BudgetRuleReportSummary(
    val period: String,
    val incomeAmount: Double = 0.0,
    val classifiedAmount: Double = 0.0,
    val unclassifiedAmount: Double = 0.0,
    val unclassifiedCount: Int = 0,
    val buckets: List<BudgetRuleBucketSummary> = emptyList(),
)

@Serializable
data class RecurringExpenseSummaryItem(
    val id: String,
    val name: String,
    val amount: Double,
    val totalAmount: Double,
    val paymentMethod: String,
    val frequency: String,
    val purchaseDate: String,
    val accountName: String? = null,
    val accountLogo: String? = null,
    val cardName: String? = null,
    val cardLogo: String? = null,
    val categoryName: String? = null,
    val categoryIcon: String? = null,
    val isSettled: Boolean = false,
    val status: String = "active",
) {
    val displayLogo: String?
        get() = cardLogo ?: accountLogo
}

// --- Organization Models (People, Categories, Tags, Attachments) ---

@Serializable
data class PersonPaymentMethodBreakdown(
    val paymentMethod: String,
    val amount: Double,
    val percentage: Double,
)

@Serializable
data class PersonHistoryPoint(
    val period: String,
    val expenses: Double,
    val percentage: Double,
)

@Serializable
data class PersonFinancialSummary(
    val period: String,
    val totalExpenses: Double = 0.0,
    val history: List<PersonHistoryPoint> = emptyList(),
    val paymentMethods: List<PersonPaymentMethodBreakdown> = emptyList(),
)

@Serializable
data class UpsertPersonPayload(
    val name: String,
    val email: String? = null,
    val avatarUrl: String? = null,
    val note: String? = null,
    val status: String = "active",
)

@Serializable
data class UpsertCategoryPayload(
    val name: String,
    val type: String,
    val icon: String? = null,
    val parentId: String? = null,
)

@Serializable
data class UpdateTagPayload(
    val name: String? = null,
    val color: String? = null,
    val status: String? = null,
)

@Serializable
data class TagReportEntry(
    val tagId: String,
    val income: Double = 0.0,
    val expenses: Double = 0.0,
    val transfers: Double = 0.0,
    val balance: Double = 0.0,
    val transactionCount: Int = 0,
)

@Serializable
data class TagsReport(
    val period: String,
    val items: List<TagReportEntry> = emptyList(),
)

@Serializable
data class AttachmentGalleryItem(
    val id: String,
    val fileName: String,
    val fileSize: Long,
    val mimeType: String,
    val createdAt: String,
    val linkedTransactionCount: Int = 1,
    val transactionId: String,
    val transactionName: String,
    val transactionAmount: Double,
    val transactionType: String,
    val purchaseDate: String,
    val transactionPeriod: String,
    val personId: String,
    val personName: String,
    val personAvatarUrl: String? = null,
    val categoryName: String? = null,
    val categoryIcon: String? = null,
)

@Serializable
data class AttachmentCounts(
    val all: Int = 0,
    val images: Int = 0,
    val pdfs: Int = 0,
)

@Serializable
data class AttachmentsGalleryPage(
    val items: List<AttachmentGalleryItem> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val pageSize: Int = 40,
    val counts: AttachmentCounts = AttachmentCounts(),
)

@Serializable
data class PersonBalanceSnapshot(
    val assignedAmount: Double = 0.0,
    val refundedAmount: Double = 0.0,
    val settledAmount: Double = 0.0,
    val dueAmount: Double = 0.0,
    val coveredAmount: Double = 0.0,
    val balanceAmount: Double = 0.0,
    val receivableAmount: Double = 0.0,
    val creditAmount: Double = 0.0,
    val status: String = "settled", // "receivable" | "settled" | "credit"
)

@Serializable
data class PersonSettlementRecord(
    val id: String,
    val personId: String,
    val amount: Double,
    val receivedAt: String,
    val note: String? = null,
    val source: String = "manual", // "manual" | "invoicePayment"
    val createdAt: String = "",
)

@Serializable
data class PersonSettlementSnapshot(
    val personId: String,
    val period: String,
    val balance: PersonBalanceSnapshot = PersonBalanceSnapshot(),
    val settlements: List<PersonSettlementRecord> = emptyList(),
)

@Serializable
data class PersonSettlementSummaryEntry(
    val personId: String,
    val personName: String,
    val personAvatarUrl: String? = null,
    val personStatus: String = "active",
    val balance: PersonBalanceSnapshot = PersonBalanceSnapshot(),
)

@Serializable
data class PersonSettlementsSummary(
    val period: String,
    val totalReceivableAmount: Double = 0.0,
    val totalCreditAmount: Double = 0.0,
    val pendingCount: Int = 0,
    val items: List<PersonSettlementSummaryEntry> = emptyList(),
)

@Serializable
data class CreatePersonSettlementPayload(
    val personId: String,
    val amount: Double,
    val receivedAt: String,
    val note: String? = null,
)

@Serializable
data class DashboardCategoryBreakdown(
    val period: String = "",
    val expenses: List<DashboardCategoryExpense> = emptyList(),
    val income: List<DashboardCategoryExpense> = emptyList(),
)

@Serializable
data class CategoryTrendValue(
    val period: String,
    val actualAmount: Double = 0.0,
    val recurringAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val previousAmount: Double = 0.0,
    val changeAmount: Double = 0.0,
    val changePercentage: Double? = null,
    val changeKind: String = "unchanged",
)

@Serializable
data class CategoryTrendSubcategory(
    val categoryId: String,
    val name: String,
    val icon: String? = null,
    val type: String = "expense",
    val totalAmount: Double = 0.0,
    val averageAmount: Double = 0.0,
    val values: List<CategoryTrendValue> = emptyList(),
)

@Serializable
data class CategoryTrendEntry(
    val categoryId: String,
    val parentId: String? = null,
    val parentName: String? = null,
    val name: String,
    val icon: String? = null,
    val type: String = "expense",
    val totalAmount: Double = 0.0,
    val averageAmount: Double = 0.0,
    val values: List<CategoryTrendValue> = emptyList(),
    val subcategories: List<CategoryTrendSubcategory> = emptyList(),
    /** What was posted straight to this category, outside its subcategories. */
    val directCategory: CategoryTrendSubcategory? = null,
)

@Serializable
data class CategoryTrendsReport(
    val categories: List<CategoryTrendEntry> = emptyList(),
    val periods: List<CategoryTrendPeriod> = emptyList(),
    val summary: CategoryTrendsSummary = CategoryTrendsSummary(),
)

object OpenMonetisAvatarCatalog {
    val presetAvatarPaths: List<String> = listOf(
        "/avatars/4825015.png",
        "/avatars/4825021.png",
        "/avatars/4825027.png",
        "/avatars/4825031.png",
        "/avatars/4825035.png",
        "/avatars/4825038.png",
        "/avatars/4825044.png",
        "/avatars/4825047.png",
        "/avatars/4825051.png",
        "/avatars/4825057.png",
        "/avatars/4825062.png",
        "/avatars/4825066.png",
    )
}
