package com.openmonetis.core.model

import kotlinx.serialization.Serializable

// Read-only analytical reports served by the OpenMonetis API. Every amount, status and projection
// here is computed by the server (`packages/domain`); the app only formats and filters what it gets.

// --- Installments (`GET /api/v1/reports/installments`) ---

@Serializable
data class InstallmentsReport(
    val referencePeriod: String,
    val upcomingMonths: List<InstallmentsUpcomingMonth> = emptyList(),
    val summary: InstallmentsSummary = InstallmentsSummary(),
    val groups: List<InstallmentGroup> = emptyList(),
)

@Serializable
data class InstallmentsUpcomingMonth(
    val period: String,
    val totalAmount: Double = 0.0,
    val activePurchaseCount: Int = 0,
)

@Serializable
data class InstallmentsSummary(
    val openSeriesCount: Int = 0,
    val totalPendingAmount: Double = 0.0,
    val dueInPeriodAmount: Double = 0.0,
    val overdueAmount: Double = 0.0,
    val lastInstallmentPeriod: String? = null,
    val trackedAmount: Double = 0.0,
    val paidInstallmentCount: Int = 0,
    val pendingInstallmentCount: Int = 0,
    val trackedInstallmentCount: Int = 0,
    val untrackedInstallmentCount: Int = 0,
    val missingInstallmentCount: Int = 0,
)

@Serializable
data class InstallmentGroup(
    val seriesId: String,
    val name: String,
    val note: String? = null,
    val paymentMethod: String = "",
    val originalAmount: Double = 0.0,
    val totalInstallments: Int = 0,
    val trackedFromInstallment: Int = 1,
    val trackedInstallmentCount: Int = 0,
    val untrackedInstallmentCount: Int = 0,
    val scheduledInstallmentCount: Int = 0,
    val missingInstallmentCount: Int = 0,
    val paidInstallmentCount: Int = 0,
    val pendingInstallmentCount: Int = 0,
    val overdueInstallmentCount: Int = 0,
    val trackedAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val pendingAmount: Double = 0.0,
    val progressPercentage: Double = 0.0,
    val nextDueDate: String? = null,
    val nextPeriod: String? = null,
    val endPeriod: String? = null,
    val originalEndPeriod: String? = null,
    /** "open" | "completed" | "incomplete" */
    val status: String = "open",
    val personId: String? = null,
    val personName: String = "",
    val personAvatarUrl: String? = null,
    val categoryId: String? = null,
    val categoryName: String? = null,
    val categoryIcon: String? = null,
    val cardId: String? = null,
    val cardName: String? = null,
    val cardLogo: String? = null,
    val accountId: String? = null,
    val accountName: String? = null,
    val accountLogo: String? = null,
    val installments: List<InstallmentEntry> = emptyList(),
) {
    val isCompleted: Boolean get() = status == "completed"
}

@Serializable
data class InstallmentEntry(
    val id: String,
    val installmentNumber: Int,
    val period: String,
    val originalPeriod: String? = null,
    val purchaseDate: String = "",
    val amount: Double = 0.0,
    val dueDate: String? = null,
    /** "paid" | "pending" */
    val status: String = "pending",
    val isDueInReferencePeriod: Boolean = false,
) {
    val isPaid: Boolean get() = status == "paid"
}

// --- Recurring transactions (`GET /api/v1/recurring-transactions/report?type=`) ---

@Serializable
data class RecurringTransactionsReport(
    val period: String,
    /** "expense" | "income" */
    val type: String = "expense",
    val summary: RecurringTransactionsSummary = RecurringTransactionsSummary(),
    val projections: List<RecurringProjection> = emptyList(),
    val items: List<RecurringTransactionReportItem> = emptyList(),
)

@Serializable
data class RecurringTransactionsSummary(
    val activeCount: Int = 0,
    val pausedCount: Int = 0,
    val endedCount: Int = 0,
    val projectedTotal: Double = 0.0,
    val projectionTotal: Double = 0.0,
    val monthlyAverage: Double = 0.0,
)

@Serializable
data class RecurringProjection(
    val period: String,
    val total: Double = 0.0,
)

@Serializable
data class RecurringSplitPerson(
    val id: String,
    val name: String,
    val avatarUrl: String? = null,
    val amount: Double = 0.0,
)

@Serializable
data class RecurringTransactionReportItem(
    val id: String,
    val seriesId: String = id,
    val name: String,
    val amount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paymentMethod: String = "",
    /** "weekly" | "biweekly" | "monthly" | "bimonthly" | "quarterly" | "semiannual" | "annual" */
    val frequency: String = "monthly",
    val recurrenceEndDate: String? = null,
    val purchaseDate: String = "",
    val personName: String = "",
    val personAvatarUrl: String? = null,
    val accountName: String? = null,
    val accountLogo: String? = null,
    val categoryName: String? = null,
    val categoryIcon: String? = null,
    val cardName: String? = null,
    val cardLogo: String? = null,
    val splitPeople: List<RecurringSplitPerson> = emptyList(),
    val isSettled: Boolean = false,
    val canEdit: Boolean = false,
    /** "expense" | "income" */
    val type: String = "expense",
    /** "active" | "paused" | "ended" */
    val status: String = "active",
    val actionDate: String? = null,
    val nextOccurrenceDate: String? = null,
)

// --- Commitments (`GET /api/v1/reports/commitments?startPeriod=&endPeriod=`) ---

@Serializable
data class CommitmentsReport(
    val period: String,
    val months: List<CommitmentMonth> = emptyList(),
    val endingSeries: List<CommitmentEndingSeries> = emptyList(),
    val relief: CommitmentRelief? = null,
)

@Serializable
data class CommitmentMonth(
    val period: String,
    val installmentsAmount: Double = 0.0,
    val recurringAmount: Double = 0.0,
    val billsAmount: Double = 0.0,
    val creditsAmount: Double = 0.0,
    val committedAmount: Double = 0.0,
    val incomeAmount: Double = 0.0,
    val freeAmount: Double = 0.0,
    val commitmentPercentage: Double? = null,
    /** "healthy" | "attention" | "critical" */
    val status: String = "healthy",
)

@Serializable
data class CommitmentEndingSeries(
    val seriesId: String,
    val name: String,
    val endPeriod: String,
    val monthlyAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
)

@Serializable
data class CommitmentRelief(
    val period: String,
    val previousPeriod: String,
    val releasedAmount: Double = 0.0,
    val percentage: Double = 0.0,
)

// --- Category trends (`GET /api/v1/reports/category-trends?startPeriod=&endPeriod=`) ---
// The category lines (`CategoryTrendEntry`, `CategoryTrendSubcategory`, `CategoryTrendValue`) are shared
// with the category detail screen and live in OrganizationAndDashboardModels.kt.

@Serializable
data class CategoryTrendPeriod(
    val period: String,
    val incomeAmount: Double = 0.0,
    val expenseAmount: Double = 0.0,
    val netAmount: Double = 0.0,
    val actualAmount: Double = 0.0,
    val recurringAmount: Double = 0.0,
)

@Serializable
data class CategoryTrendsSummary(
    val periodCount: Int = 0,
    val categoryCount: Int = 0,
    val incomeAmount: Double = 0.0,
    val expenseAmount: Double = 0.0,
    val netAmount: Double = 0.0,
    val averageMonthlyIncomeAmount: Double = 0.0,
    val averageMonthlyExpenseAmount: Double = 0.0,
    val averageMonthlyNetAmount: Double = 0.0,
)

/** PT-BR labels for the report enums, kept with the models so every screen says the same thing. */
object ReportLabels {
    fun paymentMethod(method: String): String = when (method) {
        "credit_card" -> "Cartão de crédito"
        "debit_card" -> "Cartão de débito"
        "pix" -> "Pix"
        "cash" -> "Dinheiro"
        "boleto" -> "Boleto"
        "benefits" -> "Benefícios"
        "bank_transfer" -> "Transferência bancária"
        else -> "Outro meio"
    }

    fun frequency(frequency: String): String = when (frequency) {
        "weekly" -> "Semanal"
        "biweekly" -> "Quinzenal"
        "monthly" -> "Mensal"
        "bimonthly" -> "Bimestral"
        "quarterly" -> "Trimestral"
        "semiannual" -> "Semestral"
        "annual" -> "Anual"
        else -> "Recorrente"
    }

    /** Suffix placed after an occurrence amount, e.g. "R$ 50,00 /mês". */
    fun frequencySuffix(frequency: String): String = when (frequency) {
        "weekly" -> "/semana"
        "biweekly" -> "/quinzena"
        "monthly" -> "/mês"
        "bimonthly" -> "/bimestre"
        "quarterly" -> "/trimestre"
        "semiannual" -> "/semestre"
        "annual" -> "/ano"
        else -> ""
    }

    fun recurringStatus(status: String): String = when (status) {
        "active" -> "Ativa"
        "paused" -> "Pausada"
        "ended" -> "Encerrada"
        else -> status
    }

    fun commitmentStatus(status: String): String = when (status) {
        "healthy" -> "Saudável"
        "attention" -> "Atenção"
        "critical" -> "Crítico"
        else -> status
    }

    /** "45,5%" with up to one decimal, or "—" when the month has no expected income. */
    fun percentage(value: Double?): String {
        if (value == null) return "—"
        val rounded = kotlin.math.round(value * 10.0) / 10.0
        val text = if (rounded % 1.0 == 0.0) {
            rounded.toLong().toString()
        } else {
            rounded.toString().replace('.', ',')
        }
        return "$text%"
    }
}
