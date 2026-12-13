package com.openmonetis.core.network

import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CreateBudgetPayload
import com.openmonetis.core.model.CreateDebtPayload
import com.openmonetis.core.model.CreateGoalContributionPayload
import com.openmonetis.core.model.CreateGoalPayload
import com.openmonetis.core.model.DebtAgreementPayload
import com.openmonetis.core.model.DebtPaymentPayload
import com.openmonetis.core.model.UpdateBudgetRulePayload
import com.openmonetis.core.model.UpsertAccountPayload
import com.openmonetis.core.model.UpsertCardPayload
import com.openmonetis.core.model.UpsertCategoryPayload
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenMonetisV1ReleaseApiTest {

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    @Test
    fun `batch settlement, batch inbox discard, and tag filter hit expected v1 contracts`() = runTest {
        val engine = MockEngine { request ->
            when {
                request.url.encodedPath == "/api/v1/transactions/settlement" && request.method == HttpMethod.Patch -> {
                    val body = (request.body as TextContent).text
                    assertTrue(body.contains("\"ids\":[\"tx-1\",\"tx-2\"]"))
                    assertTrue(body.contains("\"isSettled\":true"))
                    respond("""{"data":{"updated":2},"error":null}""", HttpStatusCode.OK, jsonHeaders)
                }

                request.url.encodedPath == "/api/v1/inbox/discard" && request.method == HttpMethod.Post -> {
                    val body = (request.body as TextContent).text
                    assertTrue(body.contains("\"ids\":[\"inb-1\",\"inb-2\"]"))
                    respond("""{"data":{"discarded":2},"error":null}""", HttpStatusCode.OK, jsonHeaders)
                }

                request.url.encodedPath == "/api/v1/transactions" && request.method == HttpMethod.Get -> {
                    assertEquals("tag-99", request.url.parameters["tagIds"])
                    assertEquals("2026-12", request.url.parameters["period"])
                    respond(
                        content = """{"data":{"items":[],"total":0,"page":1,"pageSize":50,"totalPages":1},"error":null}""",
                        status = HttpStatusCode.OK,
                        headers = jsonHeaders,
                    )
                }

                else -> error("Unexpected request ${request.method} ${request.url.encodedPath}")
            }
        }

        val client = OpenMonetisApiClient(OpenMonetisHttpClientFactory.create("test", engine = engine))
        val settle = client.settleTransactionsBatch(
            baseUrl = "https://financas.exemplo.com",
            sessionToken = "tok",
            recordIds = listOf("tx-1", "tx-2", "tx-1"),
            isSettled = true,
        )
        assertTrue(settle is AppResult.Success)

        val discard = client.discardInboxItemsBatch(
            baseUrl = "https://financas.exemplo.com",
            sessionToken = "tok",
            inboxIds = listOf("inb-1", "inb-2", "inb-2"),
        )
        assertTrue(discard is AppResult.Success)

        val byTag = client.fetchTransactions(
            baseUrl = "https://financas.exemplo.com",
            sessionToken = "tok",
            period = "2026-12",
            tagId = "tag-99",
        )
        assertTrue(byTag is AppResult.Success)
    }

    @Test
    fun `accounts, cards, and category internal endpoints serialize and parse correctly`() = runTest {
        val engine = MockEngine { request ->
            when {
                request.url.encodedPath == "/api/v1/accounts" && request.method == HttpMethod.Post -> {
                    val body = (request.body as TextContent).text
                    assertTrue(body.contains("\"name\":\"Nubank\""))
                    respond("""{"data":{"id":"acc-1"},"error":null}""", HttpStatusCode.Created, jsonHeaders)
                }

                request.url.encodedPath == "/api/v1/cards/card-1" && request.method == HttpMethod.Patch -> {
                    val body = (request.body as TextContent).text
                    assertTrue(body.contains("\"limit\":8000.0"))
                    respond("""{"data":{"id":"card-1"},"error":null}""", HttpStatusCode.OK, jsonHeaders)
                }

                request.url.encodedPath == "/api/v1/categories/cat-1" && request.method == HttpMethod.Put -> {
                    respond(
                        """{"data":{"id":"cat-1","name":"Mercado","type":"expense","isSystem":false},"error":null}""",
                        HttpStatusCode.OK,
                        jsonHeaders,
                    )
                }

                request.url.encodedPath == "/api/v1/dashboard/category-breakdown" && request.method == HttpMethod.Get -> {
                    assertEquals("2026-12", request.url.parameters["period"])
                    respond(
                        """{"data":{"expenses":[{"categoryId":"cat-1","categoryName":"Mercado","amount":950.0,"count":4,"percentage":40.0}],"income":[]},"error":null}""",
                        HttpStatusCode.OK,
                        jsonHeaders,
                    )
                }

                request.url.encodedPath == "/api/v1/reports/category-trends" && request.method == HttpMethod.Get -> {
                    assertEquals("cat-1", request.url.parameters["categoryIds"])
                    assertEquals("all", request.url.parameters["personScope"])
                    respond(
                        """
                        {
                          "data": {
                            "categories": [
                              {
                                "categoryId": "cat-1",
                                "name": "Mercado",
                                "type": "expense",
                                "totalAmount": 950.0,
                                "averageAmount": 875.0,
                                "values": [],
                                "subcategories": []
                              }
                            ]
                          },
                          "error": null
                        }
                        """.trimIndent(),
                        HttpStatusCode.OK,
                        jsonHeaders,
                    )
                }

                else -> error("Unexpected request ${request.method} ${request.url.encodedPath}")
            }
        }

        val client = OpenMonetisApiClient(OpenMonetisHttpClientFactory.create("test", engine = engine))

        assertTrue(
            client.createAccount(
                baseUrl = "https://financas.exemplo.com",
                sessionToken = "tok",
                payload = UpsertAccountPayload(name = "Nubank", type = "checking", logo = "/logos/nubank.png"),
            ) is AppResult.Success,
        )

        assertTrue(
            client.updateCard(
                baseUrl = "https://financas.exemplo.com",
                sessionToken = "tok",
                cardId = "card-1",
                payload = UpsertCardPayload(
                    accountId = "acc-1",
                    name = "Ultravioleta",
                    brand = "mastercard",
                    limit = 8000.0,
                    closingDay = 5,
                    dueDay = 12,
                    logo = "/logos/nubank-ultravioleta.png",
                ),
            ) is AppResult.Success,
        )

        val updatedCat = client.updateCategory(
            baseUrl = "https://financas.exemplo.com",
            sessionToken = "tok",
            categoryId = "cat-1",
            payload = UpsertCategoryPayload(name = "Mercado", type = "expense", icon = "shopping-cart"),
        )
        assertTrue(updatedCat is AppResult.Success)

        val breakdown = client.fetchDashboardCategoryBreakdown("https://financas.exemplo.com", "tok", "2026-12")
        assertTrue(breakdown is AppResult.Success)
        assertEquals(950.0, (breakdown as AppResult.Success).data.expenses.first().amount, 0.01)

        val trends = client.fetchCategoryTrends("https://financas.exemplo.com", "tok", "cat-1", "2026-12", personScope = "all")
        assertTrue(trends is AppResult.Success)
        assertEquals(950.0, (trends as AppResult.Success).data.categories.first().totalAmount, 0.01)
    }

    @Test
    fun `planning endpoints cover budgets, goals, and debts lifecycle`() = runTest {
        val sampleDebtJson = """
            {
              "id": "debt-1",
              "name": "Financiamento",
              "status": "negotiating",
              "originalAmount": 5000.0,
              "originalDueDate": "2026-01-10",
              "currentBalance": 4200.0,
              "totalPaid": 800.0,
              "recordedAsExpense": true,
              "canUndo": true
            }
        """.trimIndent()

        val engine = MockEngine { request ->
            when {
                request.url.encodedPath == "/api/v1/budgets" && request.method == HttpMethod.Post -> {
                    val body = (request.body as TextContent).text
                    assertTrue(body.contains("\"repeatMonthly\":true"))
                    respond("""{"data":{"id":"b-1"},"error":null}""", HttpStatusCode.Created, jsonHeaders)
                }

                request.url.encodedPath == "/api/v1/budgets/copy-previous" && request.method == HttpMethod.Post -> {
                    respond("""{"data":{"createdCount":2,"skippedCount":0},"error":null}""", HttpStatusCode.OK, jsonHeaders)
                }

                request.url.encodedPath == "/api/v1/budgets/recurring-rules/rule-1" && request.method == HttpMethod.Put -> {
                    respond("""{"data":{"ok":true},"error":null}""", HttpStatusCode.OK, jsonHeaders)
                }

                request.url.encodedPath == "/api/v1/goals" && request.method == HttpMethod.Post -> {
                    respond("""{"data":{"id":"g-1"},"error":null}""", HttpStatusCode.Created, jsonHeaders)
                }

                request.url.encodedPath == "/api/v1/goals/g-1/contributions" && request.method == HttpMethod.Post -> {
                    val body = (request.body as TextContent).text
                    assertTrue(body.contains("\"movement\":\"deposit\""))
                    respond("""{"data":{"id":"c-1"},"error":null}""", HttpStatusCode.Created, jsonHeaders)
                }

                request.url.encodedPath == "/api/v1/debts" && request.method == HttpMethod.Get -> {
                    respond(
                        """{"data":{"summary":{"totalOriginal":5000.0,"totalCurrentBalance":4200.0,"totalPaid":800.0,"activeCount":1,"settledCount":0},"items":[$sampleDebtJson]},"error":null}""",
                        HttpStatusCode.OK,
                        jsonHeaders,
                    )
                }

                request.url.encodedPath == "/api/v1/debts" && request.method == HttpMethod.Post -> {
                    respond("""{"data":$sampleDebtJson,"error":null}""", HttpStatusCode.Created, jsonHeaders)
                }

                request.url.encodedPath == "/api/v1/debts/debt-1/payments" && request.method == HttpMethod.Post -> {
                    respond("""{"data":$sampleDebtJson,"error":null}""", HttpStatusCode.Created, jsonHeaders)
                }

                request.url.encodedPath == "/api/v1/debts/debt-1/agreement" && request.method == HttpMethod.Post -> {
                    respond("""{"data":$sampleDebtJson,"error":null}""", HttpStatusCode.Created, jsonHeaders)
                }

                request.url.encodedPath == "/api/v1/debts/debt-1/undo" && request.method == HttpMethod.Post -> {
                    respond("""{"data":$sampleDebtJson,"error":null}""", HttpStatusCode.OK, jsonHeaders)
                }

                else -> error("Unexpected request ${request.method} ${request.url.encodedPath}")
            }
        }

        val client = OpenMonetisApiClient(OpenMonetisHttpClientFactory.create("test", engine = engine))
        val base = "https://financas.exemplo.com"

        assertTrue(
            client.createBudget(base, "tok", CreateBudgetPayload("cat-1", "2026-12", 1200.0, repeatMonthly = true))
                is AppResult.Success,
        )
        val copied = client.copyPreviousBudgets(base, "tok", "2026-12", listOf("b-prev-1", "b-prev-2"))
        assertTrue(copied is AppResult.Success)
        assertEquals(2, (copied as AppResult.Success).data.createdCount)

        assertTrue(
            client.updateBudgetRule(base, "tok", "rule-1", UpdateBudgetRulePayload("future", "2026-12", 1400.0))
                is AppResult.Success,
        )
        assertTrue(
            client.createGoal(base, "tok", CreateGoalPayload("Reserva", 20000.0, currentAmount = 5000.0))
                is AppResult.Success,
        )
        assertTrue(
            client.createGoalContribution(base, "tok", "g-1", CreateGoalContributionPayload("deposit", 500.0, "2026-12-10"))
                is AppResult.Success,
        )

        val debts = client.fetchDebts(base, "tok")
        assertTrue(debts is AppResult.Success)
        assertEquals(1, (debts as AppResult.Success).data.items.size)

        assertTrue(
            client.createDebt(base, "tok", CreateDebtPayload("Financiamento", 5000.0, "2026-01-10"))
                is AppResult.Success,
        )
        assertTrue(
            client.createDebtPayment(base, "tok", "debt-1", DebtPaymentPayload(400.0, "2026-12-10", "acc-1", "pix"))
                is AppResult.Success,
        )
        assertTrue(
            client.createDebtAgreement(base, "tok", "debt-1", DebtAgreementPayload(4000.0, 10, "2027-01-10"))
                is AppResult.Success,
        )
        assertTrue(client.undoDebtLastChange(base, "tok", "debt-1") is AppResult.Success)
    }
}
