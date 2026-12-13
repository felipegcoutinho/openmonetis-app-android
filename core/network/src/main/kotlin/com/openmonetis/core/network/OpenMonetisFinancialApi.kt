package com.openmonetis.core.network

import com.openmonetis.core.model.AccountBalanceAdjustmentPreview
import com.openmonetis.core.model.AccountBalanceAdjustmentResult
import com.openmonetis.core.model.AccountItem
import com.openmonetis.core.model.AddAccountYieldPayload
import com.openmonetis.core.model.AdjustAccountBalancePayload
import com.openmonetis.core.model.AdjustInvoicePayload
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CardItem
import com.openmonetis.core.model.DashboardAttentionItem
import com.openmonetis.core.model.DashboardSnapshot
import com.openmonetis.core.model.InboxAppliedRule
import com.openmonetis.core.model.InboxMatchesResult
import com.openmonetis.core.model.InboxPage
import com.openmonetis.core.model.InboxRuleItem
import com.openmonetis.core.model.InboxRuleSuggestion
import com.openmonetis.core.model.InboxRuleTarget
import com.openmonetis.core.model.InvoiceAdjustmentResult
import com.openmonetis.core.model.TransactionsPage
import com.openmonetis.core.model.UpdateInvoiceDatesPayload
import com.openmonetis.core.model.UpsertAccountPayload
import com.openmonetis.core.model.UpsertCardPayload
import com.openmonetis.core.model.UserPreferences
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

suspend fun OpenMonetisApiClient.fetchPreferences(
    baseUrl: String,
    sessionToken: String,
): AppResult<UserPreferences> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/preferences") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<UserPreferencesDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

@kotlinx.serialization.Serializable
private data class UpdateMobileShortcutRequest(
    val mobileShortcut: String,
)

suspend fun OpenMonetisApiClient.updateMobileShortcutPreference(
    baseUrl: String,
    sessionToken: String,
    mobileShortcut: String,
): AppResult<UserPreferences> = executeSafely {
    val response = httpClient.patch("${baseUrl.trimEnd('/')}/api/v1/preferences") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(UpdateMobileShortcutRequest(mobileShortcut = mobileShortcut))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<UserPreferencesDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.fetchDashboardSnapshot(
    baseUrl: String,
    sessionToken: String,
    period: String,
): AppResult<DashboardSnapshot> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/dashboard/snapshot") {
        withBearerToken(sessionToken)
        parameter("period", period)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DashboardSnapshotDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.fetchDashboardAttention(
    baseUrl: String,
    sessionToken: String,
    period: String,
): AppResult<List<DashboardAttentionItem>> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/dashboard/attention") {
        withBearerToken(sessionToken)
        parameter("period", period)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<DashboardAttentionResponseDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.items.map { it.toDomain() })
}

suspend fun OpenMonetisApiClient.fetchTransactions(
    baseUrl: String,
    sessionToken: String,
    period: String,
    query: String? = null,
    type: String? = null,
    condition: String? = null,
    paymentMethod: String? = null,
    settlement: String? = null,
    sort: String? = null,
    personId: String? = null,
    categoryId: String? = null,
    tagId: String? = null,
    accountId: String? = null,
    cardId: String? = null,
    isDivided: Boolean = false,
    hasAttachments: Boolean = false,
    accountStatementView: Boolean = false,
    page: Int = 1,
    pageSize: Int = 50,
): AppResult<TransactionsPage> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/transactions") {
        withBearerToken(sessionToken)
        parameter("period", period)
        parameter("page", page)
        parameter("pageSize", pageSize)
        if (!query.isNullOrBlank()) parameter("q", query.trim())
        if (!type.isNullOrBlank()) parameter("type", type)
        if (!condition.isNullOrBlank()) parameter("condition", condition)
        if (!paymentMethod.isNullOrBlank()) parameter("paymentMethod", paymentMethod)
        if (!settlement.isNullOrBlank()) parameter("settlement", settlement)
        if (!sort.isNullOrBlank()) parameter("sort", sort)
        if (!personId.isNullOrBlank()) parameter("personIds", personId)
        if (!categoryId.isNullOrBlank()) parameter("categoryIds", categoryId)
        if (!tagId.isNullOrBlank()) parameter("tagIds", tagId)
        if (isDivided) parameter("isDivided", "true")
        if (hasAttachments) parameter("hasAttachments", "true")
        if (!accountId.isNullOrBlank()) {
            parameter("accountIds", accountId)
            if (accountStatementView) parameter("view", "accountStatement")
        }
        if (!cardId.isNullOrBlank()) parameter("cardIds", cardId)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<PaginatedTransactionsDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.settleTransaction(
    baseUrl: String,
    sessionToken: String,
    recordId: String,
    isSettled: Boolean,
): AppResult<Unit> = settleTransactionsBatch(
    baseUrl = baseUrl,
    sessionToken = sessionToken,
    recordIds = listOf(recordId),
    isSettled = isSettled,
)

suspend fun OpenMonetisApiClient.settleTransactionsBatch(
    baseUrl: String,
    sessionToken: String,
    recordIds: List<String>,
    isSettled: Boolean,
): AppResult<Unit> = executeSafely {
    if (recordIds.isEmpty()) return@executeSafely AppResult.Success(Unit)
    val response = httpClient.patch("${baseUrl.trimEnd('/')}/api/v1/transactions/settlement") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(SettleTransactionsRequest(ids = recordIds.distinct(), isSettled = isSettled))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.settleRecurringOccurrence(
    baseUrl: String,
    sessionToken: String,
    recurringRuleId: String,
    purchaseDate: String,
    isSettled: Boolean,
): AppResult<Unit> = executeSafely {
    val response =
        httpClient.patch("${baseUrl.trimEnd('/')}/api/v1/transactions/recurring-occurrences/settlement") {
            withBearerToken(sessionToken)
            contentType(ContentType.Application.Json)
            setBody(
                SettleRecurringOccurrenceRequest(
                    recurringRuleId = recurringRuleId,
                    purchaseDate = purchaseDate,
                    isSettled = isSettled,
                ),
            )
        }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.fetchAccounts(
    baseUrl: String,
    sessionToken: String,
    period: String,
): AppResult<List<AccountItem>> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/accounts") {
        withBearerToken(sessionToken)
        parameter("period", period)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<List<AccountDto>>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.map { it.toDomain() })
}

suspend fun OpenMonetisApiClient.createAccount(
    baseUrl: String,
    sessionToken: String,
    payload: UpsertAccountPayload,
): AppResult<Unit> = executeSafely {
    val body = buildJsonObject {
        put("name", payload.name.trim())
        put("type", payload.type)
        put("excludeFromBalance", payload.excludeFromBalance)
        put("allowNegativeBalance", payload.allowNegativeBalance)
        val cleanLogo = payload.logo?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanLogo != null) put("logo", cleanLogo) else put("logo", JsonNull)
        val cleanNote = payload.note?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanNote != null) put("note", cleanNote) else put("note", JsonNull)
    }
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/accounts") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.updateAccount(
    baseUrl: String,
    sessionToken: String,
    accountId: String,
    payload: UpsertAccountPayload,
): AppResult<Unit> = executeSafely {
    val body = buildJsonObject {
        put("name", payload.name.trim())
        put("type", payload.type)
        put("excludeFromBalance", payload.excludeFromBalance)
        put("allowNegativeBalance", payload.allowNegativeBalance)
        payload.isArchived?.let { put("isArchived", it) }
        val cleanLogo = payload.logo?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanLogo != null) put("logo", cleanLogo) else put("logo", JsonNull)
        val cleanNote = payload.note?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanNote != null) put("note", cleanNote) else put("note", JsonNull)
    }
    val response = httpClient.patch("${baseUrl.trimEnd('/')}/api/v1/accounts/$accountId") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.deleteAccount(
    baseUrl: String,
    sessionToken: String,
    accountId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/accounts/$accountId") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.fetchCards(
    baseUrl: String,
    sessionToken: String,
    period: String,
): AppResult<List<CardItem>> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/cards") {
        withBearerToken(sessionToken)
        parameter("period", period)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<List<CardDto>>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.map { it.toDomain() })
}

suspend fun OpenMonetisApiClient.createCard(
    baseUrl: String,
    sessionToken: String,
    payload: UpsertCardPayload,
): AppResult<Unit> = executeSafely {
    val body = buildJsonObject {
        put("accountId", payload.accountId)
        put("name", payload.name.trim())
        put("brand", payload.brand)
        put("status", payload.status)
        put("closingRuleType", payload.closingRuleType)
        put("closingDay", payload.closingDay)
        put("dueDay", payload.dueDay)
        put("limit", payload.limit)
        val cleanLogo = payload.logo?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanLogo != null) put("logo", cleanLogo) else put("logo", JsonNull)
        val cleanNote = payload.note?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanNote != null) put("note", cleanNote) else put("note", JsonNull)
    }
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/cards") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.updateCard(
    baseUrl: String,
    sessionToken: String,
    cardId: String,
    payload: UpsertCardPayload,
): AppResult<Unit> = executeSafely {
    val body = buildJsonObject {
        put("accountId", payload.accountId)
        put("name", payload.name.trim())
        put("brand", payload.brand)
        put("status", payload.status)
        put("closingRuleType", payload.closingRuleType)
        put("closingDay", payload.closingDay)
        put("dueDay", payload.dueDay)
        put("limit", payload.limit)
        val cleanLogo = payload.logo?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanLogo != null) put("logo", cleanLogo) else put("logo", JsonNull)
        val cleanNote = payload.note?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanNote != null) put("note", cleanNote) else put("note", JsonNull)
    }
    val response = httpClient.patch("${baseUrl.trimEnd('/')}/api/v1/cards/$cardId") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.deleteCard(
    baseUrl: String,
    sessionToken: String,
    cardId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.delete("${baseUrl.trimEnd('/')}/api/v1/cards/$cardId") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.fetchInboxPendingCount(
    baseUrl: String,
    sessionToken: String,
): AppResult<Int> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/inbox/snapshot") {
        withBearerToken(sessionToken)
        parameter("limit", 1)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<InboxSnapshotDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.pendingCount)
}

suspend fun OpenMonetisApiClient.fetchInboxPage(
    baseUrl: String,
    sessionToken: String,
    status: String = "pending",
    page: Int = 1,
    pageSize: Int = 30,
): AppResult<InboxPage> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/inbox") {
        withBearerToken(sessionToken)
        parameter("status", status)
        parameter("page", page)
        parameter("pageSize", pageSize)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<InboxPageDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.fetchInboxMatches(
    baseUrl: String,
    sessionToken: String,
    inboxId: String,
): AppResult<InboxMatchesResult> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/inbox/$inboxId/matches") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<InboxMatchesDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.processInboxItem(
    baseUrl: String,
    sessionToken: String,
    inboxId: String,
    transactionId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/inbox/$inboxId/process") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(ProcessInboxItemRequest(transactionId = transactionId))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.discardInboxItem(
    baseUrl: String,
    sessionToken: String,
    inboxId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/inbox/$inboxId/discard") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(JsonObject(emptyMap()))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.discardInboxItemsBatch(
    baseUrl: String,
    sessionToken: String,
    inboxIds: List<String>,
): AppResult<Unit> = executeSafely {
    if (inboxIds.isEmpty()) return@executeSafely AppResult.Success(Unit)
    val body = buildJsonObject {
        put(
            "ids",
            kotlinx.serialization.json.JsonArray(
                inboxIds.distinct().map { kotlinx.serialization.json.JsonPrimitive(it) },
            ),
        )
    }
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/inbox/discard") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.restoreInboxItem(
    baseUrl: String,
    sessionToken: String,
    inboxId: String,
): AppResult<Unit> = executeSafely {
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/inbox/$inboxId/restore") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(JsonObject(emptyMap()))
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

@kotlinx.serialization.Serializable
private data class InboxRuleTargetDto(
    val id: String,
    val name: String,
) {
    fun toDomain() = InboxRuleTarget(id = id, name = name)
}

@kotlinx.serialization.Serializable
private data class InboxRuleDto(
    val id: String,
    val name: String,
    val isActive: Boolean = true,
    val category: InboxRuleTargetDto? = null,
    val person: InboxRuleTargetDto? = null,
) {
    fun toDomain() = InboxRuleItem(
        id = id,
        name = name,
        isActive = isActive,
        category = category?.toDomain(),
        person = person?.toDomain(),
    )
}

@kotlinx.serialization.Serializable
private data class InboxRulesListDto(
    val items: List<InboxRuleDto> = emptyList(),
)

@kotlinx.serialization.Serializable
private data class InboxAppliedRuleDto(
    val id: String,
    val name: String,
    val fields: List<String> = emptyList(),
) {
    fun toDomain() = InboxAppliedRule(id = id, name = name, fields = fields)
}

@kotlinx.serialization.Serializable
private data class InboxRuleSuggestionDto(
    val categoryId: String? = null,
    val personId: String? = null,
    val appliedRules: List<InboxAppliedRuleDto> = emptyList(),
) {
    fun toDomain() = InboxRuleSuggestion(
        categoryId = categoryId,
        personId = personId,
        appliedRules = appliedRules.map { it.toDomain() },
    )
}

suspend fun OpenMonetisApiClient.fetchInboxRules(
    baseUrl: String,
    sessionToken: String,
): AppResult<List<InboxRuleItem>> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/inbox-rules") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<InboxRulesListDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.items.map { it.toDomain() })
}

suspend fun OpenMonetisApiClient.fetchInboxRuleSuggestion(
    baseUrl: String,
    sessionToken: String,
    inboxItemId: String,
): AppResult<InboxRuleSuggestion> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/inbox-rules/suggestions/$inboxItemId") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<InboxRuleSuggestionDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

@kotlinx.serialization.Serializable
private data class AccountBalanceAdjustmentPreviewDto(
    val currentBalance: Double,
    val desiredBalance: Double,
    val adjustmentAmount: Double,
    val date: String,
) {
    fun toDomain() = AccountBalanceAdjustmentPreview(
        currentBalance = currentBalance,
        desiredBalance = desiredBalance,
        adjustmentAmount = adjustmentAmount,
        date = date,
    )
}

@kotlinx.serialization.Serializable
private data class AccountBalanceAdjustmentOutputDto(
    val adjustmentCreated: Boolean,
)

@kotlinx.serialization.Serializable
private data class InvoiceAdjustmentOutputDto(
    val id: String? = null,
    val previousAmount: Double = 0.0,
    val currentAmount: Double = 0.0,
    val adjustmentAmount: Double = 0.0,
) {
    fun toDomain() = InvoiceAdjustmentResult(
        id = id,
        previousAmount = previousAmount,
        currentAmount = currentAmount,
        adjustmentAmount = adjustmentAmount,
    )
}

suspend fun OpenMonetisApiClient.addAccountYield(
    baseUrl: String,
    sessionToken: String,
    accountId: String,
    payload: AddAccountYieldPayload,
): AppResult<Unit> = executeSafely {
    val body = buildJsonObject {
        put("mode", payload.mode)
        if (payload.mode == "amount") {
            payload.amount?.let { put("amount", it) }
        } else {
            payload.balance?.let { put("balance", it) }
        }
        put("date", payload.date)
    }
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/accounts/$accountId/yields") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}

suspend fun OpenMonetisApiClient.previewAccountBalanceAdjustment(
    baseUrl: String,
    sessionToken: String,
    accountId: String,
    payload: AdjustAccountBalancePayload,
): AppResult<AccountBalanceAdjustmentPreview> = executeSafely {
    val body = buildJsonObject {
        put("balance", payload.balance)
        put("date", payload.date)
    }
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/accounts/$accountId/balance-adjustments/preview") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<AccountBalanceAdjustmentPreviewDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.adjustAccountBalance(
    baseUrl: String,
    sessionToken: String,
    accountId: String,
    payload: AdjustAccountBalancePayload,
): AppResult<AccountBalanceAdjustmentResult> = executeSafely {
    val body = buildJsonObject {
        put("balance", payload.balance)
        put("date", payload.date)
    }
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/accounts/$accountId/balance-adjustments") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<AccountBalanceAdjustmentOutputDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(AccountBalanceAdjustmentResult(adjustmentCreated = envelope.data.adjustmentCreated))
}

suspend fun OpenMonetisApiClient.adjustInvoice(
    baseUrl: String,
    sessionToken: String,
    cardId: String,
    period: String,
    payload: AdjustInvoicePayload,
): AppResult<InvoiceAdjustmentResult> = executeSafely {
    val body = buildJsonObject {
        put("amount", payload.amount)
        put("date", payload.date)
        put("personId", payload.personId)
    }
    val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/invoices/$cardId/$period/adjustments") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<InvoiceAdjustmentOutputDto>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data.toDomain())
}

suspend fun OpenMonetisApiClient.updateInvoiceDates(
    baseUrl: String,
    sessionToken: String,
    cardId: String,
    period: String,
    payload: UpdateInvoiceDatesPayload,
): AppResult<Unit> = executeSafely {
    val body = buildJsonObject {
        put("closingDate", payload.closingDate)
        put("dueDate", payload.dueDate)
    }
    val response = httpClient.patch("${baseUrl.trimEnd('/')}/api/v1/invoices/$cardId/$period/dates") {
        withBearerToken(sessionToken)
        contentType(ContentType.Application.Json)
        setBody(body)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    AppResult.Success(Unit)
}
