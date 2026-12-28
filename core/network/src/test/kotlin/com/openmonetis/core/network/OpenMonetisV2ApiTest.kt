package com.openmonetis.core.network

import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CreateInvoicePaymentPayload
import com.openmonetis.core.model.CreateTransactionRefundPayload
import com.openmonetis.core.model.InvoicePaymentAllocationInput
import com.openmonetis.core.model.NoteDraftPayload
import com.openmonetis.core.model.ReplaceChecklistItemPayload
import com.openmonetis.core.model.TransactionActionScope
import com.openmonetis.core.model.UpdateTransactionPayload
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

class OpenMonetisV2ApiTest {

    @Test
    fun `fetchCardInvoicePeriod asks the API for the invoice of a purchase date`() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/api/v1/cards/card-1/invoice-period", request.url.encodedPath)
            assertEquals("2026-12-28", request.url.parameters["purchaseDate"])
            respond(
                content = """{"data":{"period":"2027-01"},"error":null}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = OpenMonetisApiClient(OpenMonetisHttpClientFactory.create("test", engine = engine))
        val result = client.fetchCardInvoicePeriod(
            baseUrl = "https://financas.exemplo.com",
            sessionToken = "tok",
            cardId = "card-1",
            purchaseDate = "2026-12-28",
        )
        assertEquals("2027-01", (result as AppResult.Success).data)
    }

    @Test
    fun `updateTransaction sends PATCH with scope query param`() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Patch, request.method)
            assertEquals("/api/v1/transactions/tx-1", request.url.encodedPath)
            assertEquals("future", request.url.parameters["scope"])
            val bodyText = (request.body as TextContent).text
            assertTrue(bodyText.contains("\"name\":\"Aluguel atualizado\""))
            respond(
                content = """{"data":{"id":"tx-1","recordId":"tx-1","type":"expense","condition":"recurring","name":"Aluguel atualizado","amount":-1200.0,"displayAmount":1200.0,"purchaseDate":"2026-12-09","period":"2026-12","isRecurring":true,"isDivided":false,"hasAttachments":false},"error":null}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = OpenMonetisApiClient(OpenMonetisHttpClientFactory.create("test", engine = engine))
        val result = client.updateTransaction(
            baseUrl = "https://financas.exemplo.com",
            sessionToken = "tok",
            recordId = "tx-1",
            payload = UpdateTransactionPayload(name = "Aluguel atualizado"),
            scope = TransactionActionScope.FUTURE,
        )
        assertTrue(result is AppResult.Success)
        assertEquals("Aluguel atualizado", (result as AppResult.Success).data.name)
    }

    @Test
    fun `createTransactionRefund posts to refunds endpoint`() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/api/v1/transactions/tx-9/refunds", request.url.encodedPath)
            val bodyText = (request.body as TextContent).text
            assertTrue(bodyText.contains("\"amount\":50.0"))
            assertTrue(bodyText.contains("\"receivedAt\":\"2026-12-09\""))
            respond(
                content = """{"data":{"id":"ref-1","sourceTransactionId":"tx-9","amount":50.0,"remainingRefundableAmount":25.0},"error":null}""",
                status = HttpStatusCode.Created,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = OpenMonetisApiClient(OpenMonetisHttpClientFactory.create("test", engine = engine))
        val result = client.createTransactionRefund(
            baseUrl = "https://financas.exemplo.com",
            sessionToken = "tok",
            recordId = "tx-9",
            payload = CreateTransactionRefundPayload(amount = 50.0, receivedAt = "2026-12-09"),
        )
        assertTrue(result is AppResult.Success)
        assertEquals(25.0, (result as AppResult.Success).data.remainingRefundableAmount, 0.001)
    }

    @Test
    fun `createInvoicePayment posts allocations for card and period`() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/api/v1/invoices/card-1/2026-12/payments", request.url.encodedPath)
            val bodyText = (request.body as TextContent).text
            assertTrue(bodyText.contains("\"accountId\":\"acc-1\""))
            assertTrue(bodyText.contains("\"personId\":\"p-1\""))
            respond(
                content = """{"data":{"id":"pay-1","amount":450.0,"accountAmount":450.0,"remainingAmount":0.0,"status":"paid"},"error":null}""",
                status = HttpStatusCode.Created,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = OpenMonetisApiClient(OpenMonetisHttpClientFactory.create("test", engine = engine))
        val result = client.createInvoicePayment(
            baseUrl = "https://financas.exemplo.com",
            sessionToken = "tok",
            cardId = "card-1",
            period = "2026-12",
            payload = CreateInvoicePaymentPayload(
                accountId = "acc-1",
                paidAt = "2026-12-09",
                allocations = listOf(InvoicePaymentAllocationInput("p-1", 450.0)),
            ),
        )
        assertTrue(result is AppResult.Success)
        assertEquals("paid", (result as AppResult.Success).data.status)
    }

    @Test
    fun `createNote and replaceNote serialize discriminated kind and expectedVersion`() = runTest {
        val engine = MockEngine { request ->
            val bodyText = (request.body as TextContent).text
            when (request.method) {
                HttpMethod.Post -> {
                    assertTrue(bodyText.contains("\"kind\":\"checklist\""))
                    respond(
                        content = """{"data":{"id":"note-1","title":"Mercado","kind":"checklist","items":[{"id":"i-1","text":"Café","isCompleted":false,"position":0}],"totalItemCount":1,"completedItemCount":0,"completionPercentage":0,"attachmentCount":0,"version":1},"error":null}""",
                        status = HttpStatusCode.Created,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
                HttpMethod.Put -> {
                    assertTrue(bodyText.contains("\"expectedVersion\":1"))
                    assertTrue(bodyText.contains("\"isCompleted\":true"))
                    respond(
                        content = """{"data":{"id":"note-1","title":"Mercado","kind":"checklist","items":[{"id":"i-1","text":"Café","isCompleted":true,"position":0}],"totalItemCount":1,"completedItemCount":1,"completionPercentage":100,"attachmentCount":0,"version":2},"error":null}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
                else -> error("Unexpected method ${request.method}")
            }
        }
        val client = OpenMonetisApiClient(OpenMonetisHttpClientFactory.create("test", engine = engine))

        val created = client.createNote(
            baseUrl = "https://financas.exemplo.com",
            sessionToken = "tok",
            draft = NoteDraftPayload.ChecklistNote(
                title = "Mercado",
                items = listOf(ReplaceChecklistItemPayload(text = "Café")),
            ),
        )
        assertTrue(created is AppResult.Success)
        assertEquals(1, (created as AppResult.Success).data.version)

        val updated = client.replaceNote(
            baseUrl = "https://financas.exemplo.com",
            sessionToken = "tok",
            noteId = "note-1",
            expectedVersion = 1,
            draft = NoteDraftPayload.ChecklistNote(
                title = "Mercado",
                items = listOf(ReplaceChecklistItemPayload(id = "i-1", text = "Café", isCompleted = true)),
            ),
        )
        assertTrue(updated is AppResult.Success)
        assertEquals(2, (updated as AppResult.Success).data.version)
    }
}
