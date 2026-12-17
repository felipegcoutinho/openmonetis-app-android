package com.openmonetis.core.network

import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CategoryTrendsReport
import com.openmonetis.core.model.CommitmentsReport
import com.openmonetis.core.model.InstallmentsReport
import com.openmonetis.core.model.RecurringTransactionsReport
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess

// Read-only analytical reports. The API computes every figure; nothing here derives amounts.

/** Open installment purchases plus the ones finishing in the current month (in Brazil) or later. */
suspend fun OpenMonetisApiClient.fetchInstallmentsReport(
    baseUrl: String,
    sessionToken: String,
): AppResult<InstallmentsReport> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/reports/installments") {
        withBearerToken(sessionToken)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<InstallmentsReport>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

/** Every recurring series of one [type] ("expense" or "income"), with a 12-month projection. */
suspend fun OpenMonetisApiClient.fetchRecurringTransactionsReport(
    baseUrl: String,
    sessionToken: String,
    type: String,
): AppResult<RecurringTransactionsReport> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/recurring-transactions/report") {
        withBearerToken(sessionToken)
        parameter("type", type)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<RecurringTransactionsReport>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

/** Share of the expected income already committed from [startPeriod] to [endPeriod] (at most 24 months). */
suspend fun OpenMonetisApiClient.fetchCommitmentsReport(
    baseUrl: String,
    sessionToken: String,
    startPeriod: String,
    endPeriod: String,
): AppResult<CommitmentsReport> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/reports/commitments") {
        withBearerToken(sessionToken)
        parameter("startPeriod", startPeriod)
        parameter("endPeriod", endPeriod)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<CommitmentsReport>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}

/** Monthly totals per category from [startPeriod] to [endPeriod] (at most 24 months), with the change over the previous month. */
suspend fun OpenMonetisApiClient.fetchCategoryTrendsReport(
    baseUrl: String,
    sessionToken: String,
    startPeriod: String,
    endPeriod: String,
): AppResult<CategoryTrendsReport> = executeSafely {
    val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/reports/category-trends") {
        withBearerToken(sessionToken)
        parameter("startPeriod", startPeriod)
        parameter("endPeriod", endPeriod)
    }
    if (!response.status.isSuccess()) return@executeSafely AppResult.Failure(mapHttpFailure(response))
    val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<CategoryTrendsReport>>(
        response.bodyAsText(),
    )
    AppResult.Success(envelope.data)
}
