package com.openmonetis.core.network

import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CopyPreviousBudgetsResult
import com.openmonetis.core.model.CreateBudgetPayload
import com.openmonetis.core.model.CreateDebtPayload
import com.openmonetis.core.model.CreateGoalContributionPayload
import com.openmonetis.core.model.CreateGoalPayload
import com.openmonetis.core.model.DebtAgreementPayload
import com.openmonetis.core.model.DebtBalanceUpdatePayload
import com.openmonetis.core.model.DebtInstallmentPaymentPayload
import com.openmonetis.core.model.DebtItem
import com.openmonetis.core.model.DebtPaymentPayload
import com.openmonetis.core.model.DebtsSnapshot
import com.openmonetis.core.model.GoalContributionsSnapshot
import com.openmonetis.core.model.UpdateBudgetRulePayload
import com.openmonetis.core.model.UpdateDebtPayload
import com.openmonetis.core.model.UpdateGoalPayload
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

// --- Budgets ---

suspend fun OpenMonetisApiClient.createBudget(
    baseUrl: String,
    sessionToken: String,
    payload: CreateBudgetPayload,
): AppResult<Unit> = executeSafely {
    val body = buildJsonObject {
        put("categoryId", payload.categoryId)
        put("period", payload.period)
        put("amount", payload.amount)
        if (payload.repeatMonthly) put("repeatMonthly", true)
    }
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/budgets") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.updateBudgetAmount(
    baseUrl: String,
    sessionToken: String,
    budgetId: String,
    amount: Double,
): AppResult<Unit> = executeSafely {
    val body = buildJsonObject { put("amount", amount) }
    val response = httpClient.patch("${baseUrl.trimEnd('/')}/api/v1/budgets/$budgetId") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.deleteBudget(
    baseUrl: String,
    sessionToken: String,
    budgetId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/budgets/$budgetId") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.repeatBudget(
    baseUrl: String,
    sessionToken: String,
    budgetId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/budgets/$budgetId/repeat") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(JsonObject(emptyMap()))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.updateBudgetRule(
    baseUrl: String,
    sessionToken: String,
    ruleId: String,
    payload: UpdateBudgetRulePayload,
): AppResult<Unit> = executeSafely {
    val body = buildJsonObject {
        put("scope", payload.scope)
        put("period", payload.period)
        put("amount", payload.amount)
    }
    val response = httpClient.put("${baseUrl.trimEnd('/')}/api/v1/budgets/recurring-rules/$ruleId") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.stopBudgetRule(
    baseUrl: String,
    sessionToken: String,
    ruleId: String,
    period: String,
): AppResult<Unit> = executeSafely {
    val body = buildJsonObject { put("period", period) }
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/budgets/recurring-rules/$ruleId/stop") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.copyPreviousBudgets(
    baseUrl: String,
    sessionToken: String,
    period: String,
    sourceBudgetIds: List<String>,
    repeatMonthly: Boolean = false,
): AppResult<CopyPreviousBudgetsResult> = executeSafely {
    val body = buildJsonObject {
        put("period", period)
        put("sourceBudgetIds", JsonArray(sourceBudgetIds.map { JsonPrimitive(it) }))
        if (repeatMonthly) put("repeatMonthly", true)
    }
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/budgets/copy-previous") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<CopyPreviousBudgetsResult>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

// --- Goals ---

suspend fun OpenMonetisApiClient.createGoal(
    baseUrl: String,
    sessionToken: String,
    payload: CreateGoalPayload,
): AppResult<Unit> = executeSafely {
    val body = buildJsonObject {
        put("name", payload.name.trim())
        put("targetAmount", payload.targetAmount)
        val cleanDate = payload.targetDate?.trim()?.takeIf { it.length >= 10 }
        if (cleanDate != null) put("targetDate", cleanDate.take(10)) else put("targetDate", JsonNull)
        if (payload.trackingType == "account" && !payload.accountId.isNullOrBlank()) {
            put("trackingType", "account")
            put("accountId", payload.accountId)
        } else {
            put("trackingType", "manual")
            put("currentAmount", payload.currentAmount.coerceAtLeast(0.0))
        }
    }
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/goals") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.updateGoal(
    baseUrl: String,
    sessionToken: String,
    goalId: String,
    payload: UpdateGoalPayload,
): AppResult<Unit> = executeSafely {
    val body = buildJsonObject {
        payload.name?.trim()?.takeIf { it.isNotEmpty() }?.let { put("name", it) }
        payload.targetAmount?.let { put("targetAmount", it) }
        payload.currentAmount?.let { put("currentAmount", it) }
        if (payload.clearTargetDate) {
            put("targetDate", JsonNull)
        } else {
            payload.targetDate?.trim()?.takeIf { it.length >= 10 }?.let { put("targetDate", it.take(10)) }
        }
        payload.status?.let { put("status", it) }
    }
    val response = httpClient.patch("${baseUrl.trimEnd('/')}/api/v1/goals/$goalId") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.deleteGoal(
    baseUrl: String,
    sessionToken: String,
    goalId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/goals/$goalId") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.fetchGoalContributions(
    baseUrl: String,
    sessionToken: String,
    goalId: String,
): AppResult<GoalContributionsSnapshot> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/goals/$goalId/contributions") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<GoalContributionsSnapshot>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.createGoalContribution(
    baseUrl: String,
    sessionToken: String,
    goalId: String,
    payload: CreateGoalContributionPayload,
): AppResult<Unit> = executeSafely {
    val body = buildJsonObject {
        put("movement", payload.movement)
        put("amount", payload.amount)
        put("date", payload.date.take(10))
        val cleanNote = payload.note?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanNote != null) put("note", cleanNote) else put("note", JsonNull)
    }
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/goals/$goalId/contributions") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.deleteGoalContribution(
    baseUrl: String,
    sessionToken: String,
    goalId: String,
    contributionId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/goals/$goalId/contributions/$contributionId") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

// --- Debts ---

suspend fun OpenMonetisApiClient.fetchDebts(
    baseUrl: String,
    sessionToken: String,
): AppResult<DebtsSnapshot> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/debts") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DebtsSnapshot>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.fetchDebtById(
    baseUrl: String,
    sessionToken: String,
    debtId: String,
): AppResult<DebtItem> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/debts/$debtId") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DebtItem>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.createDebt(
    baseUrl: String,
    sessionToken: String,
    payload: CreateDebtPayload,
): AppResult<DebtItem> = executeSafely {
    val body = buildJsonObject {
        put("name", payload.name.trim())
        put("originalAmount", payload.originalAmount)
        put("originalDueDate", payload.originalDueDate.take(10))
        payload.currentBalance?.let { put("currentBalance", it) }
        put("recordedAsExpense", payload.recordedAsExpense)
        val cleanCat = payload.paymentCategoryId?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanCat != null) put("paymentCategoryId", cleanCat) else put("paymentCategoryId", JsonNull)
        val cleanNote = payload.note?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanNote != null) put("note", cleanNote) else put("note", JsonNull)
    }
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/debts") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DebtItem>>(response.bodyAsText())
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.updateDebt(
    baseUrl: String,
    sessionToken: String,
    debtId: String,
    payload: UpdateDebtPayload,
): AppResult<DebtItem> = executeSafely {
    val body = buildJsonObject {
        put("name", payload.name.trim())
        val cleanCat = payload.paymentCategoryId?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanCat != null) put("paymentCategoryId", cleanCat) else put("paymentCategoryId", JsonNull)
        val cleanNote = payload.note?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanNote != null) put("note", cleanNote) else put("note", JsonNull)
    }
    val response = httpClient.patch("${baseUrl.trimEnd('/')}/api/v1/debts/$debtId") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DebtItem>>(response.bodyAsText())
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.deleteDebt(
    baseUrl: String,
    sessionToken: String,
    debtId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/debts/$debtId") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.updateDebtBalance(
    baseUrl: String,
    sessionToken: String,
    debtId: String,
    payload: DebtBalanceUpdatePayload,
): AppResult<DebtItem> = executeSafely {
    val body = buildJsonObject {
        put("balance", payload.balance)
        put("date", payload.date.take(10))
    }
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/debts/$debtId/balance-updates") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DebtItem>>(response.bodyAsText())
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.createDebtPayment(
    baseUrl: String,
    sessionToken: String,
    debtId: String,
    payload: DebtPaymentPayload,
): AppResult<DebtItem> = executeSafely {
    val body = buildJsonObject {
        put("amount", payload.amount)
        put("date", payload.date.take(10))
        put("accountId", payload.accountId)
        put("paymentMethod", payload.paymentMethod)
        payload.categoryId?.trim()?.takeIf { it.isNotEmpty() }?.let { put("categoryId", it) }
    }
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/debts/$debtId/payments") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DebtItem>>(response.bodyAsText())
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.createDebtAgreement(
    baseUrl: String,
    sessionToken: String,
    debtId: String,
    payload: DebtAgreementPayload,
): AppResult<DebtItem> = executeSafely {
    val body = buildJsonObject {
        put("totalAmount", payload.totalAmount)
        put("installmentCount", payload.installmentCount)
        put("firstDueDate", payload.firstDueDate.take(10))
        payload.downPaymentAmount?.let { put("downPaymentAmount", it) }
        payload.downPaymentDueDate?.trim()?.takeIf { it.length >= 10 }?.let {
            put("downPaymentDueDate", it.take(10))
        }
    }
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/debts/$debtId/agreement") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DebtItem>>(response.bodyAsText())
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.payDebtInstallment(
    baseUrl: String,
    sessionToken: String,
    debtId: String,
    installmentNumber: Int,
    payload: DebtInstallmentPaymentPayload,
): AppResult<DebtItem> = executeSafely {
    val body = buildJsonObject {
        put("date", payload.date.take(10))
        put("accountId", payload.accountId)
        put("paymentMethod", payload.paymentMethod)
        payload.categoryId?.trim()?.takeIf { it.isNotEmpty() }?.let { put("categoryId", it) }
    }
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/debts/$debtId/agreement/installments/$installmentNumber/payment") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DebtItem>>(response.bodyAsText())
    AppResult.Success(envelope.data)
}

suspend fun OpenMonetisApiClient.undoDebtLastChange(
    baseUrl: String,
    sessionToken: String,
    debtId: String,
): AppResult<DebtItem> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/debts/$debtId/undo") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(JsonObject(emptyMap()))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DebtItem>>(response.bodyAsText())
    AppResult.Success(envelope.data)
}
