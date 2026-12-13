package com.openmonetis.core.network

import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CompanionInboxPayload
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenMonetisCompanionApiTest {

    @Test
    fun `ingestCompanionItem sends device bearer token and timestampFormatVersion 2`() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/inbox", request.url.encodedPath)
            assertEquals("Bearer opm_secret_token", request.headers[HttpHeaders.Authorization])
            val bodyText = (request.body as TextContent).text
            assertTrue(bodyText.contains("\"timestampFormatVersion\":2"))
            respond(
                content = """{"id":"inb-123","clientId":"and_abc","message":"Notificação recebida"}""",
                status = HttpStatusCode.Created,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = OpenMonetisApiClient(
            OpenMonetisHttpClientFactory.create("OpenMonetisAndroid/test", engine = engine),
        )

        val result = client.ingestCompanionItem(
            baseUrl = "https://financas.exemplo.com",
            deviceToken = "opm_secret_token",
            payload = CompanionInboxPayload(
                sourceApp = "com.nu.production",
                sourceAppName = "Nubank",
                originalText = "Compra aprovada de R$ 45,90",
                notificationTimestamp = "2026-12-09T18:00:00Z",
                parsedName = "Padaria",
                parsedAmount = 45.90,
                clientId = "and_abc",
            ),
        )
        assertTrue(result is AppResult.Success)
        assertEquals("inb-123", (result as AppResult.Success).data)
    }

    @Test
    fun `verifyCompanionDeviceToken parses unwrapped verification response`() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/auth/device/verify", request.url.encodedPath)
            assertEquals("Bearer opm_secret_token", request.headers[HttpHeaders.Authorization])
            respond(
                content = """{"valid":true,"tokenId":"tok-1","tokenName":"Pixel 8","expiresAt":"2027-12-09T18:00:00.000Z"}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = OpenMonetisApiClient(
            OpenMonetisHttpClientFactory.create("OpenMonetisAndroid/test", engine = engine),
        )

        val result = client.verifyCompanionDeviceToken("https://financas.exemplo.com", "opm_secret_token")
        assertTrue(result is AppResult.Success)
        assertTrue((result as AppResult.Success).data.valid)
        assertEquals("Pixel 8", result.data.tokenName)
    }

    @Test
    fun `ingestCompanionBatch sends device bearer token and timestampFormatVersion 2 for every item`() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/inbox/batch", request.url.encodedPath)
            assertEquals("Bearer opm_secret_token", request.headers[HttpHeaders.Authorization])
            val bodyText = (request.body as TextContent).text
            assertTrue(bodyText.contains("\"timestampFormatVersion\":2"))
            respond(
                content = """{"total":1,"success":1,"failed":0,"results":[{"clientId":"and_batch_1","serverId":"inb-999","success":true}]}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = OpenMonetisApiClient(
            OpenMonetisHttpClientFactory.create("OpenMonetisAndroid/test", engine = engine),
        )

        val result = client.ingestCompanionBatch(
            baseUrl = "https://financas.exemplo.com",
            deviceToken = "opm_secret_token",
            items = listOf(
                CompanionInboxPayload(
                    sourceApp = "com.itau",
                    sourceAppName = "Itaú",
                    originalText = "Compra aprovada de R$ 19,90 em CAFETERIA",
                    notificationTimestamp = "2026-12-09T18:10:00Z",
                    parsedName = "Cafeteria",
                    parsedAmount = 19.90,
                    clientId = "and_batch_1",
                ),
            ),
        )
        assertTrue(result is AppResult.Success)
        val data = (result as AppResult.Success).data
        assertEquals(1, data.success)
        assertEquals("inb-999", data.results.first().serverId)
    }
}
