package com.openmonetis.core.network

import com.openmonetis.core.model.AppError
import com.openmonetis.core.model.AppResult
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenMonetisReportsApiTest {

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    @Test
    fun `fetchInstallmentsReport maps summary, outlook and purchase schedule`() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/v1/reports/installments", request.url.encodedPath)
            assertEquals("Bearer tok", request.headers[HttpHeaders.Authorization])
            respond(
                content = """
                    {
                      "data": {
                        "referencePeriod": "2026-12",
                        "upcomingMonths": [
                          {"period": "2026-12", "totalAmount": 450.5, "activePurchaseCount": 2},
                          {"period": "2027-01", "totalAmount": 300.0, "activePurchaseCount": 1}
                        ],
                        "summary": {
                          "openSeriesCount": 2,
                          "totalPendingAmount": 1800.0,
                          "dueInPeriodAmount": 450.5,
                          "overdueAmount": 0,
                          "lastInstallmentPeriod": "2027-06",
                          "trackedAmount": 3000.0,
                          "paidInstallmentCount": 4,
                          "pendingInstallmentCount": 6,
                          "trackedInstallmentCount": 10,
                          "untrackedInstallmentCount": 0,
                          "missingInstallmentCount": 1
                        },
                        "groups": [{
                          "seriesId": "4f8b5f80-1111-4c7a-9d36-111111111111",
                          "name": "Notebook",
                          "note": null,
                          "paymentMethod": "credit_card",
                          "originalAmount": 3000.0,
                          "totalInstallments": 10,
                          "trackedFromInstallment": 1,
                          "trackedInstallmentCount": 10,
                          "untrackedInstallmentCount": 0,
                          "scheduledInstallmentCount": 9,
                          "missingInstallmentCount": 1,
                          "paidInstallmentCount": 4,
                          "pendingInstallmentCount": 6,
                          "overdueInstallmentCount": 0,
                          "trackedAmount": 3000.0,
                          "paidAmount": 1200.0,
                          "pendingAmount": 1800.0,
                          "progressPercentage": 40,
                          "nextDueDate": "2026-12-10",
                          "nextPeriod": "2026-12",
                          "endPeriod": "2027-06",
                          "originalEndPeriod": null,
                          "status": "incomplete",
                          "personId": "4f8b5f80-2222-4c7a-9d36-111111111111",
                          "personName": "Você",
                          "personAvatarUrl": null,
                          "categoryId": null,
                          "categoryName": "Eletrônicos",
                          "categoryIcon": "laptop",
                          "cardId": "4f8b5f80-3333-4c7a-9d36-111111111111",
                          "cardName": "Nubank",
                          "cardLogo": "/logos/nubank.png",
                          "accountId": null,
                          "accountName": null,
                          "accountLogo": null,
                          "installments": [{
                            "id": "4f8b5f80-4444-4c7a-9d36-111111111111",
                            "installmentNumber": 5,
                            "period": "2026-12",
                            "originalPeriod": null,
                            "purchaseDate": "2026-08-02",
                            "amount": 300.0,
                            "dueDate": "2026-12-10",
                            "status": "pending",
                            "isDueInReferencePeriod": true
                          }]
                        }]
                      },
                      "error": null
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = jsonHeaders,
            )
        }
        val client = OpenMonetisApiClient(OpenMonetisHttpClientFactory.create("test", engine = engine))

        val result = client.fetchInstallmentsReport("https://financas.exemplo.com/", "tok")

        assertTrue(result is AppResult.Success)
        val report = (result as AppResult.Success).data
        assertEquals("2026-12", report.referencePeriod)
        assertEquals(2, report.upcomingMonths.size)
        assertEquals(1800.0, report.summary.totalPendingAmount, 0.001)
        assertEquals(1, report.summary.missingInstallmentCount)
        val group = report.groups.single()
        assertEquals("Nubank", group.cardName)
        assertEquals(40.0, group.progressPercentage, 0.001)
        assertFalse(group.isCompleted)
        val installment = group.installments.single()
        assertEquals(5, installment.installmentNumber)
        assertFalse(installment.isPaid)
    }

    @Test
    fun `fetchRecurringTransactionsReport sends the type and maps items`() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/v1/recurring-transactions/report", request.url.encodedPath)
            assertEquals("income", request.url.parameters["type"])
            respond(
                content = """
                    {
                      "data": {
                        "period": "2026-12",
                        "type": "income",
                        "summary": {
                          "activeCount": 1, "pausedCount": 0, "endedCount": 1,
                          "projectedTotal": 5000.0, "projectionTotal": 60000.0, "monthlyAverage": 5000.0
                        },
                        "projections": [{"period": "2026-12", "total": 5000.0}],
                        "items": [{
                          "id": "4f8b5f80-5555-4c7a-9d36-111111111111",
                          "seriesId": "4f8b5f80-6666-4c7a-9d36-111111111111",
                          "name": "Salário",
                          "amount": 5000.0,
                          "totalAmount": 5000.0,
                          "paymentMethod": "bank_transfer",
                          "frequency": "monthly",
                          "recurrenceEndDate": null,
                          "purchaseDate": "2026-01-05",
                          "personName": "Você",
                          "personAvatarUrl": null,
                          "accountName": "Conta corrente",
                          "accountLogo": null,
                          "categoryName": "Salário",
                          "categoryIcon": "briefcase",
                          "cardName": null,
                          "cardLogo": null,
                          "splitPeople": [],
                          "isSettled": false,
                          "canEdit": true,
                          "type": "income",
                          "status": "active",
                          "actionDate": "2026-12-05",
                          "nextOccurrenceDate": "2026-12-05"
                        }]
                      },
                      "error": null
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = jsonHeaders,
            )
        }
        val client = OpenMonetisApiClient(OpenMonetisHttpClientFactory.create("test", engine = engine))

        val result = client.fetchRecurringTransactionsReport("https://financas.exemplo.com", "tok", "income")

        assertTrue(result is AppResult.Success)
        val report = (result as AppResult.Success).data
        assertEquals("income", report.type)
        assertEquals(60000.0, report.summary.projectionTotal, 0.001)
        val item = report.items.single()
        assertEquals("4f8b5f80-6666-4c7a-9d36-111111111111", item.seriesId)
        assertEquals("Conta corrente", item.accountName)
        assertNull(item.recurrenceEndDate)
    }

    @Test
    fun `fetchCommitmentsReport sends the horizon and maps months, endings and relief`() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/v1/reports/commitments", request.url.encodedPath)
            assertEquals("2026-12", request.url.parameters["startPeriod"])
            assertEquals("2027-05", request.url.parameters["endPeriod"])
            respond(
                content = """
                    {
                      "data": {
                        "period": "2026-12",
                        "months": [{
                          "period": "2026-12",
                          "installmentsAmount": 450.5,
                          "recurringAmount": 1200.0,
                          "billsAmount": 300.0,
                          "creditsAmount": 0,
                          "committedAmount": 1950.5,
                          "incomeAmount": 0,
                          "freeAmount": -1950.5,
                          "commitmentPercentage": null,
                          "status": "critical"
                        }],
                        "endingSeries": [{
                          "seriesId": "4f8b5f80-7777-4c7a-9d36-111111111111",
                          "name": "Geladeira",
                          "endPeriod": "2027-02",
                          "monthlyAmount": 250.0,
                          "remainingAmount": 750.0
                        }],
                        "relief": {"period": "2027-03", "previousPeriod": "2027-02", "releasedAmount": 250.0, "percentage": 12.8}
                      },
                      "error": null
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = jsonHeaders,
            )
        }
        val client = OpenMonetisApiClient(OpenMonetisHttpClientFactory.create("test", engine = engine))

        val result = client.fetchCommitmentsReport("https://financas.exemplo.com", "tok", "2026-12", "2027-05")

        assertTrue(result is AppResult.Success)
        val report = (result as AppResult.Success).data
        val month = report.months.single()
        assertNull(month.commitmentPercentage)
        assertEquals("critical", month.status)
        assertEquals(-1950.5, month.freeAmount, 0.001)
        assertEquals("Geladeira", report.endingSeries.single().name)
        assertEquals(12.8, report.relief?.percentage ?: 0.0, 0.001)
    }

    @Test
    fun `fetchCommitmentsReport maps an authorization failure`() = runTest {
        val engine = MockEngine {
            respond(
                content = """{"data": null, "error": {"code": "unauthorized", "message": "Unauthorized"}}""",
                status = HttpStatusCode.Unauthorized,
                headers = jsonHeaders,
            )
        }
        val client = OpenMonetisApiClient(OpenMonetisHttpClientFactory.create("test", engine = engine))

        val result = client.fetchCommitmentsReport("https://financas.exemplo.com", "tok", "2026-12", "2027-05")

        assertTrue(result is AppResult.Failure)
        assertTrue((result as AppResult.Failure).error is AppError.Unauthorized)
    }

    @Test
    fun `fetchCategoryTrendsReport sends the range and maps categories, subcategories and changes`() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/v1/reports/category-trends", request.url.encodedPath)
            assertEquals("2026-06", request.url.parameters["startPeriod"])
            assertEquals("2026-12", request.url.parameters["endPeriod"])
            respond(
                content = """
                    {
                      "data": {
                        "periods": [
                          {"period": "2026-11", "incomeAmount": 5000, "expenseAmount": 3000, "netAmount": 2000, "actualAmount": 2800, "recurringAmount": 200},
                          {"period": "2026-12", "incomeAmount": 5332.14, "expenseAmount": 5712.87, "netAmount": -380.73, "actualAmount": 5000, "recurringAmount": 712.87}
                        ],
                        "categories": [{
                          "categoryId": "4f8b5f80-1111-4c7a-9d36-111111111111",
                          "parentId": null,
                          "parentName": null,
                          "isSystem": false,
                          "name": "Mercado",
                          "icon": "shopping-cart",
                          "type": "expense",
                          "totalAmount": 1500.0,
                          "averageAmount": 750.0,
                          "values": [
                            {"period": "2026-11", "actualAmount": 600, "recurringAmount": 0, "totalAmount": 600, "previousAmount": 0, "changeAmount": 600, "changePercentage": null, "changeKind": "started"},
                            {"period": "2026-12", "actualAmount": 860.81, "recurringAmount": 40, "totalAmount": 900.81, "previousAmount": 600, "changeAmount": 300.81, "changePercentage": 50.1, "changeKind": "increase"}
                          ],
                          "subcategories": [{
                            "categoryId": "4f8b5f80-2222-4c7a-9d36-111111111111",
                            "parentId": "4f8b5f80-1111-4c7a-9d36-111111111111",
                            "parentName": "Mercado",
                            "name": "Feira",
                            "icon": null,
                            "type": "expense",
                            "totalAmount": 300.0,
                            "averageAmount": 150.0,
                            "values": []
                          }],
                          "directCategory": {
                            "categoryId": "4f8b5f80-1111-4c7a-9d36-111111111111",
                            "name": "Mercado",
                            "icon": "shopping-cart",
                            "type": "expense",
                            "totalAmount": 1200.0,
                            "averageAmount": 600.0,
                            "values": []
                          }
                        }],
                        "availableCategories": [],
                        "summary": {
                          "periodCount": 2, "categoryCount": 1,
                          "incomeAmount": 10332.14, "expenseAmount": 8712.87, "netAmount": 1619.27,
                          "actualAmount": 7800, "recurringAmount": 912.87, "totalAmount": 8712.87,
                          "averageMonthlyIncomeAmount": 5166.07, "averageMonthlyExpenseAmount": 4356.43, "averageMonthlyNetAmount": 809.64
                        }
                      },
                      "error": null
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = jsonHeaders,
            )
        }
        val client = OpenMonetisApiClient(OpenMonetisHttpClientFactory.create("test", engine = engine))

        val result = client.fetchCategoryTrendsReport("https://financas.exemplo.com", "tok", "2026-06", "2026-12")

        assertTrue(result is AppResult.Success)
        val report = (result as AppResult.Success).data
        assertEquals(2, report.periods.size)
        assertEquals(-380.73, report.periods.last().netAmount, 0.001)
        val category = report.categories.single()
        assertEquals("Mercado", category.name)
        assertEquals(750.0, category.averageAmount, 0.001)
        assertNull(category.values.first().changePercentage)
        assertEquals("started", category.values.first().changeKind)
        assertEquals(50.1, category.values.last().changePercentage ?: 0.0, 0.001)
        val sub = category.subcategories.single()
        assertEquals("Feira", sub.name)
        assertEquals(150.0, sub.averageAmount, 0.001)
        assertEquals(1200.0, category.directCategory?.totalAmount ?: 0.0, 0.001)
        assertEquals(4356.43, report.summary.averageMonthlyExpenseAmount, 0.001)
    }
}
