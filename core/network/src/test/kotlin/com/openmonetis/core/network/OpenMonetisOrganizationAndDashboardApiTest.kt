package com.openmonetis.core.network

import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.DashboardWidgetPreferences
import com.openmonetis.core.model.UpdateTagPayload
import com.openmonetis.core.model.UpsertCategoryPayload
import com.openmonetis.core.model.UpsertPersonPayload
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

class OpenMonetisOrganizationAndDashboardApiTest {

    @Test
    fun `fetchDashboardSnapshot maps history, distribution, income categories, and people expenses`() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/v1/dashboard/snapshot", request.url.encodedPath)
            respond(
                content = """
                    {
                      "data": {
                        "metrics": {
                          "period": "2026-12",
                          "previousPeriod": "2026-11",
                          "income": {"current": 5000.0, "previous": 4800.0, "hasPreviousData": true},
                          "expenses": {"current": 3200.0, "previous": 3000.0, "hasPreviousData": true},
                          "balance": {"current": 1800.0, "previous": 1800.0, "hasPreviousData": true},
                          "projected": {"current": 2500.0, "previous": 2000.0, "hasPreviousData": true},
                          "history": [
                            {"period": "2026-11", "income": 4800.0, "expenses": 3000.0, "balance": 1800.0},
                            {"period": "2026-12", "income": 5000.0, "expenses": 3200.0, "balance": 1800.0}
                          ]
                        },
                        "accounts": {"period": "2026-12", "totalBalance": 7500.0, "items": []},
                        "paymentStatus": {
                          "period": "2026-12",
                          "income": {"total": 5000.0, "confirmed": 5000.0, "pending": 0.0},
                          "expenses": {"total": 3200.0, "confirmed": 2000.0, "pending": 1200.0}
                        },
                        "expenseDistribution": {
                          "period": "2026-12",
                          "totalAmount": 3200.0,
                          "transactionCount": 14,
                          "conditions": [{"key": "single", "amount": 2000.0, "count": 10, "percentage": 62.5}],
                          "paymentMethods": [{"key": "pix", "amount": 1600.0, "count": 8, "percentage": 50.0}]
                        },
                        "categoryBreakdown": {
                          "expenses": [{"categoryId": "c1", "categoryName": "Mercado", "amount": 1200.0, "count": 5, "percentage": 37.5}],
                          "income": [{"categoryId": "c2", "categoryName": "Salário", "amount": 5000.0, "count": 1, "percentage": 100.0}]
                        },
                        "peopleExpenses": {
                          "period": "2026-12",
                          "totalAmount": 3200.0,
                          "items": [{"personId": "p1", "personName": "Felipe", "amount": 2400.0, "count": 11, "percentage": 75.0}]
                        }
                      },
                      "error": null
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = OpenMonetisApiClient(OpenMonetisHttpClientFactory.create("test", engine = engine))
        val result = client.fetchDashboardSnapshot("https://financas.exemplo.com", "tok", "2026-12")
        assertTrue(result is AppResult.Success)
        val snap = (result as AppResult.Success).data
        assertEquals(2, snap.metrics.history.size)
        assertEquals("pix", snap.expenseDistribution.paymentMethods.first().key)
        assertEquals("Salário", snap.topIncomeCategories.first().categoryName)
        assertEquals("Felipe", snap.peopleExpenses.items.first().personName)
    }

    @Test
    fun `organization endpoints create person, category, update tag, and save widget preferences`() = runTest {
        val engine = MockEngine { request ->
            when {
                request.url.encodedPath == "/api/v1/people" && request.method == HttpMethod.Post -> {
                    val body = (request.body as TextContent).text
                    assertTrue(body.contains("\"name\":\"Maria\""))
                    respond(
                        content = """{"data":{"id":"p-2","name":"Maria","role":"external","status":"active"},"error":null}""",
                        status = HttpStatusCode.Created,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
                request.url.encodedPath == "/api/v1/categories" && request.method == HttpMethod.Post -> {
                    respond(
                        content = """{"data":{"id":"cat-1","name":"Cafés","type":"expense","isSystem":false},"error":null}""",
                        status = HttpStatusCode.Created,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
                request.url.encodedPath == "/api/v1/tags/tag-1" && request.method == HttpMethod.Patch -> {
                    respond(
                        content = """{"data":{"id":"tag-1","name":"Viagem","color":"blue","status":"active"},"error":null}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
                request.url.encodedPath == "/api/v1/dashboard/preferences" && request.method == HttpMethod.Put -> {
                    respond(
                        content = """{"data":{"order":["attention","accounts"],"hidden":["notes"]},"error":null}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
                else -> error("Unexpected request ${request.method} ${request.url.encodedPath}")
            }
        }
        val client = OpenMonetisApiClient(OpenMonetisHttpClientFactory.create("test", engine = engine))

        val person = client.createPerson("https://financas.exemplo.com", "tok", UpsertPersonPayload(name = "Maria"))
        assertTrue(person is AppResult.Success)
        assertEquals("Maria", (person as AppResult.Success).data.name)

        val category = client.createCategory("https://financas.exemplo.com", "tok", UpsertCategoryPayload(name = "Cafés", type = "expense"))
        assertTrue(category is AppResult.Success)
        assertEquals("Cafés", (category as AppResult.Success).data.name)

        val tag = client.updateTag("https://financas.exemplo.com", "tok", "tag-1", UpdateTagPayload(color = "blue"))
        assertTrue(tag is AppResult.Success)
        assertEquals("blue", (tag as AppResult.Success).data.color)

        val prefs = client.updateDashboardWidgetPreferences(
            "https://financas.exemplo.com",
            "tok",
            DashboardWidgetPreferences(order = listOf("attention", "accounts"), hidden = listOf("notes")),
        )
        assertTrue(prefs is AppResult.Success)
        assertEquals(listOf("notes"), (prefs as AppResult.Success).data.hidden)
    }
}
