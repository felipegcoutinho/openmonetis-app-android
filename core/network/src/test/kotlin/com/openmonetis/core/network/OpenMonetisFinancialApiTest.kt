package com.openmonetis.core.network

import com.openmonetis.core.model.AppResult
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenMonetisFinancialApiTest {

    @Test
    fun `fetchDashboardSnapshot parses metrics, accounts, paymentStatus and categories`() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/v1/dashboard/snapshot", request.url.encodedPath)
            assertEquals("2026-12", request.url.parameters["period"])
            assertEquals("Bearer tok.sig", request.headers[HttpHeaders.Authorization])
            respond(
                content = """
                {
                  "data": {
                    "metrics": {
                      "period": "2026-12",
                      "previousPeriod": "2026-11",
                      "income": { "current": 8000.0, "previous": 7500.0, "hasPreviousData": true },
                      "expenses": { "current": 3200.5, "previous": 3000.0, "hasPreviousData": true },
                      "balance": { "current": 4799.5, "previous": 4500.0, "hasPreviousData": true },
                      "projected": { "current": 12450.25, "previous": 10000.0, "hasPreviousData": true }
                    },
                    "accounts": {
                      "period": "2026-12",
                      "totalBalance": 9500.75,
                      "items": [
                        { "id": "acc-1", "name": "Nubank", "type": "checking", "logo": null, "balance": 9500.75, "excludeFromBalance": false }
                      ]
                    },
                    "paymentStatus": {
                      "period": "2026-12",
                      "income": { "total": 8000.0, "confirmed": 8000.0, "pending": 0.0 },
                      "expenses": { "total": 3200.5, "confirmed": 2100.0, "pending": 1100.5 }
                    },
                    "categoryBreakdown": {
                      "expenses": [
                        { "categoryId": "cat-1", "categoryName": "Mercado", "categoryIcon": null, "amount": 1200.0, "count": 5, "percentage": 37.5 }
                      ]
                    }
                  },
                  "error": null
                }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = OpenMonetisApiClient(
            OpenMonetisHttpClientFactory.create("OpenMonetisAndroid/test", engine = engine),
        )

        val result = client.fetchDashboardSnapshot("https://financas.exemplo.com", "tok.sig", "2026-12")
        assertTrue(result is AppResult.Success)
        val snapshot = (result as AppResult.Success).data
        assertEquals(9500.75, snapshot.accounts.totalBalance, 0.001)
        assertEquals(12450.25, snapshot.metrics.projected.current, 0.001)
        assertEquals("Mercado", snapshot.topExpenseCategories.first().categoryName)
    }

    @Test
    fun `fetchInboxPage and fetchTransactions deserialize API contracts cleanly`() = runTest {
        val engine = MockEngine { request ->
            val body = when (request.url.encodedPath) {
                "/api/v1/inbox" -> """
                    {
                      "data": {
                        "items": [
                          {
                            "id": "inb-1",
                            "sourceAppName": "Nubank",
                            "originalText": "Compra de R$ 45,90 em Padaria",
                            "notificationTimestamp": "2026-12-09T15:00:00.000Z",
                            "parsedName": "Padaria",
                            "parsedAmount": 45.9,
                            "status": "pending",
                            "transactionId": null,
                            "resolution": null
                          }
                        ],
                        "counts": { "pending": 1, "processed": 4, "discarded": 2 },
                        "pendingSummary": { "totalAmount": 45.9, "pendingCount": 1 },
                        "total": 1
                      },
                      "error": null
                    }
                """.trimIndent()

                else -> """
                    {
                      "data": {
                        "items": [
                          {
                            "id": "tx-1",
                            "recordId": "tx-1",
                            "recurringRuleId": null,
                            "isRecurring": false,
                            "type": "expense",
                            "condition": "single",
                            "paymentMethod": "pix",
                            "name": "Supermercado",
                            "amount": -185.4,
                            "displayAmount": 185.4,
                            "purchaseDate": "2026-12-09",
                            "dueDate": null,
                            "period": "2026-12",
                            "personName": "Felipe",
                            "accountName": "Nubank",
                            "categoryName": "Mercado",
                            "isSettled": true,
                            "isDivided": false,
                            "hasAttachments": false
                          }
                        ],
                        "total": 1,
                        "page": 1,
                        "pageSize": 50
                      },
                      "error": null
                    }
                """.trimIndent()
            }
            respond(
                content = body,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = OpenMonetisApiClient(
            OpenMonetisHttpClientFactory.create("OpenMonetisAndroid/test", engine = engine),
        )

        val inboxResult = client.fetchInboxPage("https://financas.exemplo.com", "tok.sig")
        assertTrue(inboxResult is AppResult.Success)
        assertEquals(1, (inboxResult as AppResult.Success).data.counts.pending)

        val txResult = client.fetchTransactions("https://financas.exemplo.com", "tok.sig", "2026-12")
        assertTrue(txResult is AppResult.Success)
        assertEquals("Supermercado", (txResult as AppResult.Success).data.items.first().name)
    }

    @Test
    fun `createTransaction sends Idempotency-Key and parses created transaction`() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/v1/transactions", request.url.encodedPath)
            assertEquals("idem-key-1234", request.headers[HEADER_IDEMPOTENCY_KEY])
            assertEquals("Bearer tok.sig", request.headers[HttpHeaders.Authorization])
            respond(
                content = """
                {
                  "data": {
                    "id": "tx-created",
                    "recordId": "tx-created",
                    "type": "expense",
                    "condition": "single",
                    "paymentMethod": "pix",
                    "name": "Cafeteria",
                    "amount": -24.5,
                    "displayAmount": 24.5,
                    "purchaseDate": "2026-12-09",
                    "period": "2026-12",
                    "isSettled": true
                  },
                  "error": null
                }
                """.trimIndent(),
                status = HttpStatusCode.Created,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = OpenMonetisApiClient(
            OpenMonetisHttpClientFactory.create("OpenMonetisAndroid/test", engine = engine),
        )

        val result = client.createTransaction(
            baseUrl = "https://financas.exemplo.com",
            sessionToken = "tok.sig",
            payload = com.openmonetis.core.model.CreateTransactionPayload(
                type = "expense",
                paymentMethod = "pix",
                name = "Cafeteria",
                amount = 24.5,
                purchaseDate = "2026-12-09",
                personId = "person-1",
                accountId = "acc-1",
            ),
            idempotencyKey = "idem-key-1234",
        )
        assertTrue(result is AppResult.Success)
        assertEquals("Cafeteria", (result as AppResult.Success).data.name)
    }
}
