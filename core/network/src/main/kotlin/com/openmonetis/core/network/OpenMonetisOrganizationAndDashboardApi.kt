package com.openmonetis.core.network

import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.AttachmentCounts
import com.openmonetis.core.model.AttachmentGalleryItem
import com.openmonetis.core.model.AttachmentsGalleryPage
import com.openmonetis.core.model.BudgetItem
import com.openmonetis.core.model.BudgetOverview
import com.openmonetis.core.model.BudgetRecurrenceInfo
import com.openmonetis.core.model.BudgetRuleBucketSummary
import com.openmonetis.core.model.BudgetRuleReportSummary
import com.openmonetis.core.model.CategoryItem
import com.openmonetis.core.model.CategoryTrendsReport
import com.openmonetis.core.model.CreatePersonSettlementPayload
import com.openmonetis.core.model.DashboardBillItem
import com.openmonetis.core.model.DashboardBillsSnapshot
import com.openmonetis.core.model.DashboardCategoryBreakdown
import com.openmonetis.core.model.DashboardWidgetPreferences
import com.openmonetis.core.model.GoalItem
import com.openmonetis.core.model.PersonFinancialSummary
import com.openmonetis.core.model.PersonHistoryPoint
import com.openmonetis.core.model.PersonItem
import com.openmonetis.core.model.PersonPaymentMethodBreakdown
import com.openmonetis.core.model.PersonSettlementRecord
import com.openmonetis.core.model.PersonSettlementSnapshot
import com.openmonetis.core.model.PersonSettlementsSummary
import com.openmonetis.core.model.RecurringExpenseSummaryItem
import com.openmonetis.core.model.TagItem
import com.openmonetis.core.model.TagReportEntry
import com.openmonetis.core.model.TagsReport
import com.openmonetis.core.model.UpdateTagPayload
import com.openmonetis.core.model.UpsertCategoryPayload
import com.openmonetis.core.model.UpsertPersonPayload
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
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

// --- Dashboard Widgets & Preferences DTOs ---

@Serializable
private data class DashboardWidgetPreferencesDto(
    val order: List<String> = DashboardWidgetPreferences.DEFAULT_WIDGET_ORDER,
    val hidden: List<String> = emptyList(),
) {
    fun toDomain() = DashboardWidgetPreferences(order = order, hidden = hidden)
}

@Serializable
private data class DashboardBillItemDto(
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
) {
    fun toDomain() = DashboardBillItem(
        id = id,
        recordId = recordId,
        name = name,
        paymentMethod = paymentMethod,
        amount = amount,
        dueDate = dueDate,
        isSettled = isSettled,
        status = status,
        accountName = accountName,
        accountLogo = accountLogo,
        categoryName = categoryName,
        categoryIcon = categoryIcon,
    )
}

@Serializable
private data class DashboardBillsDto(
    val period: String,
    val totalOpen: Double = 0.0,
    val overdueCount: Int = 0,
    val items: List<DashboardBillItemDto> = emptyList(),
) {
    fun toDomain() = DashboardBillsSnapshot(
        period = period,
        totalOpen = totalOpen,
        overdueCount = overdueCount,
        items = items.map { it.toDomain() },
    )
}

@Serializable
private data class BudgetItemDto(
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
) {
    fun toDomain() = BudgetItem(
        id = id,
        budgetId = budgetId,
        recurrence = recurrence,
        categoryId = categoryId,
        categoryName = categoryName,
        categoryIcon = categoryIcon,
        period = period,
        amount = amount,
        actualSpentAmount = actualSpentAmount,
        projectedAmount = projectedAmount,
        committedAmount = committedAmount,
        remainingAmount = remainingAmount,
        exceededAmount = exceededAmount,
        usagePercentage = usagePercentage,
        status = status,
    )
}

@Serializable
private data class BudgetOverviewDto(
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
    val items: List<BudgetItemDto> = emptyList(),
) {
    fun toDomain() = BudgetOverview(
        period = period,
        allocatedAmount = allocatedAmount,
        actualSpentAmount = actualSpentAmount,
        projectedAmount = projectedAmount,
        committedAmount = committedAmount,
        availableAmount = availableAmount,
        exceededAmount = exceededAmount,
        usagePercentage = usagePercentage,
        unbudgetedCommittedAmount = unbudgetedCommittedAmount,
        warningCount = warningCount,
        items = items.map { it.toDomain() },
    )
}

@Serializable
private data class GoalItemDto(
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
) {
    fun toDomain() = GoalItem(
        id = id,
        name = name,
        targetAmount = targetAmount,
        currentAmount = currentAmount,
        remainingAmount = remainingAmount,
        progressPercentage = progressPercentage,
        targetDate = targetDate,
        trackingType = trackingType,
        accountId = accountId,
        accountName = accountName,
        accountLogo = accountLogo,
        status = status,
        paceStatus = paceStatus,
        requiredMonthlyAmount = requiredMonthlyAmount,
    )
}

@Serializable
private data class BudgetRuleBucketDto(
    val bucket: String,
    val targetPercentage: Int,
    val targetAmount: Double,
    val actualAmount: Double,
    val actualPercentage: Double? = null,
    val differenceAmount: Double = 0.0,
    val status: String = "on_track",
    val transactionCount: Int = 0,
) {
    fun toDomain() = BudgetRuleBucketSummary(
        bucket = bucket,
        targetPercentage = targetPercentage,
        targetAmount = targetAmount,
        actualAmount = actualAmount,
        actualPercentage = actualPercentage,
        differenceAmount = differenceAmount,
        status = status,
        transactionCount = transactionCount,
    )
}

@Serializable
private data class BudgetRuleReportDto(
    val period: String,
    val incomeAmount: Double = 0.0,
    val classifiedAmount: Double = 0.0,
    val unclassifiedAmount: Double = 0.0,
    val unclassifiedCount: Int = 0,
    val buckets: List<BudgetRuleBucketDto> = emptyList(),
) {
    fun toDomain() = BudgetRuleReportSummary(
        period = period,
        incomeAmount = incomeAmount,
        classifiedAmount = classifiedAmount,
        unclassifiedAmount = unclassifiedAmount,
        unclassifiedCount = unclassifiedCount,
        buckets = buckets.map { it.toDomain() },
    )
}

@Serializable
private data class RecurringExpenseDto(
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
    fun toDomain() = RecurringExpenseSummaryItem(
        id = id,
        name = name,
        amount = amount,
        totalAmount = totalAmount,
        paymentMethod = paymentMethod,
        frequency = frequency,
        purchaseDate = purchaseDate,
        accountName = accountName,
        accountLogo = accountLogo,
        cardName = cardName,
        cardLogo = cardLogo,
        categoryName = categoryName,
        categoryIcon = categoryIcon,
        isSettled = isSettled,
        status = status,
    )
}

@Serializable
private data class RecurringExpensesResponseDto(
    val period: String = "",
    val items: List<RecurringExpenseDto> = emptyList(),
)

// --- Organization DTOs ---

@Serializable
private data class PersonPaymentMethodDto(
    val paymentMethod: String,
    val amount: Double,
    val percentage: Double,
) {
    fun toDomain() = PersonPaymentMethodBreakdown(paymentMethod, amount, percentage)
}

@Serializable
private data class PersonHistoryPointDto(
    val period: String,
    val expenses: Double,
    val percentage: Double,
) {
    fun toDomain() = PersonHistoryPoint(period, expenses, percentage)
}

@Serializable
private data class PersonFinancialSummaryDto(
    val period: String,
    val totalExpenses: Double = 0.0,
    val history: List<PersonHistoryPointDto> = emptyList(),
    val paymentMethods: List<PersonPaymentMethodDto> = emptyList(),
) {
    fun toDomain() = PersonFinancialSummary(
        period = period,
        totalExpenses = totalExpenses,
        history = history.map { it.toDomain() },
        paymentMethods = paymentMethods.map { it.toDomain() },
    )
}

@Serializable
private data class TagReportEntryDto(
    val tagId: String,
    val income: Double = 0.0,
    val expenses: Double = 0.0,
    val transfers: Double = 0.0,
    val balance: Double = 0.0,
    val transactionCount: Int = 0,
) {
    fun toDomain() = TagReportEntry(tagId, income, expenses, transfers, balance, transactionCount)
}

@Serializable
private data class TagsReportDto(
    val period: String,
    val items: List<TagReportEntryDto> = emptyList(),
) {
    fun toDomain() = TagsReport(period, items.map { it.toDomain() })
}

@Serializable
private data class AttachmentGalleryItemDto(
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
) {
    fun toDomain() = AttachmentGalleryItem(
        id = id,
        fileName = fileName,
        fileSize = fileSize,
        mimeType = mimeType,
        createdAt = createdAt,
        linkedTransactionCount = linkedTransactionCount,
        transactionId = transactionId,
        transactionName = transactionName,
        transactionAmount = transactionAmount,
        transactionType = transactionType,
        purchaseDate = purchaseDate,
        transactionPeriod = transactionPeriod,
        personId = personId,
        personName = personName,
        personAvatarUrl = personAvatarUrl,
        categoryName = categoryName,
        categoryIcon = categoryIcon,
    )
}

@Serializable
private data class AttachmentCountsDto(
    val all: Int = 0,
    val images: Int = 0,
    val pdfs: Int = 0,
) {
    fun toDomain() = AttachmentCounts(all, images, pdfs)
}

@Serializable
private data class AttachmentsGalleryPageDto(
    val items: List<AttachmentGalleryItemDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val pageSize: Int = 40,
    val counts: AttachmentCountsDto = AttachmentCountsDto(),
) {
    fun toDomain() = AttachmentsGalleryPage(
        items = items.map { it.toDomain() },
        total = total,
        page = page,
        pageSize = pageSize,
        counts = counts.toDomain(),
    )
}

// --- Dashboard Widgets API ---

suspend fun OpenMonetisApiClient.fetchDashboardWidgetPreferences(
    baseUrl: String,
    sessionToken: String,
): AppResult<DashboardWidgetPreferences> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/dashboard/preferences") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DashboardWidgetPreferencesDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.updateDashboardWidgetPreferences(
    baseUrl: String,
    sessionToken: String,
    preferences: DashboardWidgetPreferences,
): AppResult<DashboardWidgetPreferences> = executeSafely {
    val response = httpClient.put("${baseUrl.trimEnd('/')}/api/v1/dashboard/preferences") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(DashboardWidgetPreferencesDto(order = preferences.order, hidden = preferences.hidden))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DashboardWidgetPreferencesDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.resetDashboardWidgetPreferences(
    baseUrl: String,
    sessionToken: String,
): AppResult<DashboardWidgetPreferences> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/dashboard/preferences") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DashboardWidgetPreferencesDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.fetchBills(
    baseUrl: String,
    sessionToken: String,
    period: String,
): AppResult<DashboardBillsSnapshot> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/bills") {
        withBearerToken(sessionToken)
        parameter("period", period)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DashboardBillsDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.fetchBudgetsOverview(
    baseUrl: String,
    sessionToken: String,
    period: String,
): AppResult<BudgetOverview> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/budgets") {
        withBearerToken(sessionToken)
        parameter("period", period)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<BudgetOverviewDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.fetchGoals(
    baseUrl: String,
    sessionToken: String,
): AppResult<List<GoalItem>> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/goals") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<List<GoalItemDto>>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.map { it.toDomain() })
}

suspend fun OpenMonetisApiClient.fetchBudgetRuleReport(
    baseUrl: String,
    sessionToken: String,
    period: String,
): AppResult<BudgetRuleReportSummary> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/budget-rule") {
        withBearerToken(sessionToken)
        parameter("period", period)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<BudgetRuleReportDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.fetchRecurringExpenses(
    baseUrl: String,
    sessionToken: String,
    period: String,
): AppResult<List<RecurringExpenseSummaryItem>> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/recurring-expenses") {
        withBearerToken(sessionToken)
        parameter("period", period)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<RecurringExpensesResponseDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.items.map { it.toDomain() })
}

// --- Organization APIs: People, Categories, Tags, Attachments ---

suspend fun OpenMonetisApiClient.fetchPersonSummary(
    baseUrl: String,
    sessionToken: String,
    personId: String,
    period: String,
): AppResult<PersonFinancialSummary> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/people/$personId/summary") {
        withBearerToken(sessionToken)
        parameter("period", period)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<PersonFinancialSummaryDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.createPerson(
    baseUrl: String,
    sessionToken: String,
    payload: UpsertPersonPayload,
): AppResult<PersonItem> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/people") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(payload)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<PersonDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.updatePerson(
    baseUrl: String,
    sessionToken: String,
    personId: String,
    payload: UpsertPersonPayload,
): AppResult<PersonItem> = executeSafely {
    val response = httpClient.patch("${baseUrl.trimEnd('/')}/api/v1/people/$personId") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(payload)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<PersonDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.deletePerson(
    baseUrl: String,
    sessionToken: String,
    personId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/people/$personId") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

// --- Person Settlements APIs ---

suspend fun OpenMonetisApiClient.fetchPersonSettlementsSummary(
    baseUrl: String,
    sessionToken: String,
    period: String,
): AppResult<PersonSettlementsSummary> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/person-settlements") {
        withBearerToken(sessionToken)
        parameter("period", period)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<PersonSettlementsSummary>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.fetchPersonSettlementSnapshot(
    baseUrl: String,
    sessionToken: String,
    personId: String,
    period: String,
): AppResult<PersonSettlementSnapshot> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/person-settlements/people/$personId") {
        withBearerToken(sessionToken)
        parameter("period", period)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<PersonSettlementSnapshot>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.createPersonSettlement(
    baseUrl: String,
    sessionToken: String,
    payload: CreatePersonSettlementPayload,
): AppResult<PersonSettlementRecord> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/person-settlements") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(payload)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<PersonSettlementRecord>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.deletePersonSettlement(
    baseUrl: String,
    sessionToken: String,
    settlementId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/person-settlements/$settlementId") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.createCategory(
    baseUrl: String,
    sessionToken: String,
    payload: UpsertCategoryPayload,
): AppResult<CategoryItem> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/categories") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(payload)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<CategoryDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.updateCategory(
    baseUrl: String,
    sessionToken: String,
    categoryId: String,
    payload: UpsertCategoryPayload,
): AppResult<CategoryItem> = executeSafely {
    val body = buildJsonObject {
        put("name", payload.name.trim())
        put("type", payload.type)
        val cleanIcon = payload.icon?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanIcon != null) put("icon", cleanIcon) else put("icon", JsonNull)
        val cleanParent = payload.parentId?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanParent != null) put("parentId", cleanParent) else put("parentId", JsonNull)
    }
    val response = httpClient.put("${baseUrl.trimEnd('/')}/api/v1/categories/$categoryId") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<CategoryDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.fetchDashboardCategoryBreakdown(
    baseUrl: String,
    sessionToken: String,
    period: String,
): AppResult<DashboardCategoryBreakdown> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/dashboard/category-breakdown") {
        withBearerToken(sessionToken)
        parameter("period", period)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DashboardCategoryBreakdown>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.fetchCategoryTrends(
    baseUrl: String,
    sessionToken: String,
    categoryId: String,
    period: String,
    personScope: String = "admin",
): AppResult<CategoryTrendsReport> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/reports/category-trends") {
        withBearerToken(sessionToken)
        parameter("startPeriod", period)
        parameter("endPeriod", period)
        parameter("categoryIds", categoryId)
        parameter("personScope", personScope)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<CategoryTrendsReport>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.deleteCategory(
    baseUrl: String,
    sessionToken: String,
    categoryId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/categories/$categoryId") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.fetchTagsReport(
    baseUrl: String,
    sessionToken: String,
    period: String,
): AppResult<TagsReport> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/tags/report") {
        withBearerToken(sessionToken)
        parameter("period", period)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<TagsReportDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.updateTag(
    baseUrl: String,
    sessionToken: String,
    tagId: String,
    payload: UpdateTagPayload,
): AppResult<TagItem> = executeSafely {
    val response = httpClient.patch("${baseUrl.trimEnd('/')}/api/v1/tags/$tagId") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(payload)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<TagDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.deleteTag(
    baseUrl: String,
    sessionToken: String,
    tagId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/tags/$tagId") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.fetchAttachmentsGallery(
    baseUrl: String,
    sessionToken: String,
    period: String,
    kind: String? = null,
    query: String? = null,
    page: Int = 1,
    pageSize: Int = 40,
): AppResult<AttachmentsGalleryPage> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/attachments") {
        withBearerToken(sessionToken)
        parameter("period", period)
        if (!kind.isNullOrBlank()) parameter("kind", kind)
        if (!query.isNullOrBlank()) parameter("q", query.trim())
        parameter("page", page)
        parameter("pageSize", pageSize)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<AttachmentsGalleryPageDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.deleteAttachment(
    baseUrl: String,
    sessionToken: String,
    attachmentId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/attachments/$attachmentId") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}
