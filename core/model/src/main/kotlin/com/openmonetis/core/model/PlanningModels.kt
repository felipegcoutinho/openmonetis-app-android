package com.openmonetis.core.model

import kotlinx.serialization.Serializable

// --- Budgets ---

@Serializable
data class CreateBudgetPayload(
    val categoryId: String,
    val period: String,
    val amount: Double,
    val repeatMonthly: Boolean = false,
)

@Serializable
data class UpdateBudgetRulePayload(
    val scope: String, // "single" | "future"
    val period: String,
    val amount: Double,
)

@Serializable
data class CopyPreviousBudgetsResult(
    val createdCount: Int = 0,
    val skippedCount: Int = 0,
)

// --- Goals ---

@Serializable
data class CreateGoalPayload(
    val name: String,
    val targetAmount: Double,
    val currentAmount: Double = 0.0,
    val targetDate: String? = null,
    val trackingType: String = "manual", // "manual" | "account"
    val accountId: String? = null,
)

@Serializable
data class UpdateGoalPayload(
    val name: String? = null,
    val targetAmount: Double? = null,
    val currentAmount: Double? = null,
    val targetDate: String? = null,
    val clearTargetDate: Boolean = false,
    val status: String? = null, // "active" | "completed" | "archived"
)

@Serializable
data class GoalContributionItem(
    val id: String,
    val kind: String, // "deposit" | "withdrawal" | "initial" | "adjustment"
    val amount: Double,
    val date: String,
    val note: String? = null,
    val createdAt: String = "",
)

@Serializable
data class GoalContributionHistoryEntry(
    val period: String,
    val deposits: Double = 0.0,
    val withdrawals: Double = 0.0,
    val balance: Double = 0.0,
)

@Serializable
data class GoalContributionsSnapshot(
    val items: List<GoalContributionItem> = emptyList(),
    val history: List<GoalContributionHistoryEntry> = emptyList(),
)

@Serializable
data class CreateGoalContributionPayload(
    val movement: String, // "deposit" | "withdrawal"
    val amount: Double,
    val date: String,
    val note: String? = null,
)

// --- Debts ---

@Serializable
data class DebtInstallmentItem(
    val number: Int,
    val isDownPayment: Boolean = false,
    val amount: Double,
    val dueDate: String,
    val isPaid: Boolean = false,
    val isOverdue: Boolean = false,
)

@Serializable
data class DebtAgreementInfo(
    val totalAmount: Double,
    val installmentCount: Int,
    val firstDueDate: String,
    val installments: List<DebtInstallmentItem> = emptyList(),
)

@Serializable
data class DebtEntryItem(
    val id: String,
    val kind: String, // "initial" | "balance_update" | "payment" | "agreement" | "installment_payment"
    val amount: Double,
    val date: String,
    val installmentNumber: Int? = null,
    val transactionId: String? = null,
    val accountName: String? = null,
)

@Serializable
data class DebtItem(
    val id: String,
    val name: String,
    val note: String? = null,
    val originalAmount: Double,
    val originalDueDate: String,
    val recordedAsExpense: Boolean = false,
    val paymentCategoryId: String? = null,
    val paymentCategoryName: String? = null,
    val status: String = "active", // "active" | "renegotiated" | "paid"
    val balance: Double = 0.0,
    val accruedAmount: Double = 0.0,
    val agreementAdjustment: Double = 0.0,
    val paidAmount: Double = 0.0,
    val daysOverdue: Int = 0,
    val agreement: DebtAgreementInfo? = null,
    val nextInstallment: DebtInstallmentItem? = null,
    val overdueInstallmentCount: Int = 0,
    val entries: List<DebtEntryItem> = emptyList(),
)

@Serializable
data class DebtsTotals(
    val balance: Double = 0.0,
    val originalAmount: Double = 0.0,
    val accruedAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val activeCount: Int = 0,
)

@Serializable
data class DebtsSnapshot(
    val items: List<DebtItem> = emptyList(),
    val totals: DebtsTotals = DebtsTotals(),
)

@Serializable
data class CreateDebtPayload(
    val name: String,
    val originalAmount: Double,
    val originalDueDate: String,
    val currentBalance: Double? = null,
    val recordedAsExpense: Boolean = false,
    val paymentCategoryId: String? = null,
    val note: String? = null,
)

@Serializable
data class UpdateDebtPayload(
    val name: String,
    val paymentCategoryId: String? = null,
    val note: String? = null,
)

@Serializable
data class DebtBalanceUpdatePayload(
    val balance: Double,
    val date: String,
)

@Serializable
data class DebtPaymentPayload(
    val amount: Double,
    val date: String,
    val accountId: String,
    val paymentMethod: String, // "pix" | "bank_transfer" | "boleto" | "debit_card" | "cash"
    val categoryId: String? = null,
)

@Serializable
data class DebtInstallmentPaymentPayload(
    val date: String,
    val accountId: String,
    val paymentMethod: String,
    val categoryId: String? = null,
)

@Serializable
data class DebtAgreementPayload(
    val totalAmount: Double,
    val installmentCount: Int,
    val firstDueDate: String,
    val downPaymentAmount: Double? = null,
    val downPaymentDueDate: String? = null,
)
