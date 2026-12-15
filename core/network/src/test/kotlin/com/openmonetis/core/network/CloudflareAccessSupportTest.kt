package com.openmonetis.core.network

import com.openmonetis.core.model.AppError
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CloudflareAccessCredentials
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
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

class CloudflareAccessSupportTest {

    private val testCredentials = CloudflareAccessCredentials(
        clientId = "abc1234567890.access",
        clientSecret = "super-secret-value-xyz",
        allowedHost = "app.openmonetis.com",
    )

    private val provider = CloudflareAccessCredentialsProvider { host ->
        testCredentials.takeIf { it.matchesHost(host) }
    }

    @Test
    fun `attaches CF-Access headers only for configured instance host`() = runTest {
        val seenHeaders = mutableMapOf<String, Pair<String?, String?>>()
        val engine = MockEngine { request ->
            seenHeaders[request.url.host] =
                request.headers[HEADER_CF_ACCESS_CLIENT_ID] to request.headers[HEADER_CF_ACCESS_CLIENT_SECRET]
            when (request.url.host) {
                "app.openmonetis.com" -> respond(
                    content = """{"status":"ok","name":"OpenMonetis","version":"0.23.0","timestamp":"2026-12-14T12:00:00.000Z"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )

                else -> respond(
                    content = "",
                    status = HttpStatusCode.OK,
                )
            }
        }

        val apiClient = OpenMonetisApiClient(
            OpenMonetisHttpClientFactory.create(
                userAgent = "OpenMonetisAndroid/test",
                cloudflareAccessProvider = provider,
                engine = engine,
            ),
        )

        val health = apiClient.checkHealth("https://app.openmonetis.com")
        assertTrue(health is AppResult.Success)
        assertEquals(
            "abc1234567890.access" to "super-secret-value-xyz",
            seenHeaders["app.openmonetis.com"],
        )

        val upload = apiClient.uploadAttachmentBytes(
            uploadUrl = "https://my-bucket.r2.cloudflarestorage.com/pending/123",
            bytes = byteArrayOf(1, 2, 3),
            mimeType = "image/jpeg",
        )
        assertTrue(upload is AppResult.Success)
        assertEquals(
            null to null,
            seenHeaders["my-bucket.r2.cloudflarestorage.com"],
        )
    }

    @Test
    fun `image client attaches CF-Access headers strictly to instance host`() = runTest {
        val seenHosts = mutableMapOf<String, Pair<String?, String?>>()
        val engine = MockEngine { request ->
            seenHosts[request.url.host] =
                request.headers[HEADER_CF_ACCESS_CLIENT_ID] to request.headers[HEADER_CF_ACCESS_CLIENT_SECRET]
            respond(content = "svg-data", status = HttpStatusCode.OK)
        }

        val imageClient = OpenMonetisHttpClientFactory.createImageClient(
            userAgent = "OpenMonetisAndroid/test",
            cloudflareAccessProvider = provider,
            engine = engine,
        )

        imageClient.get("https://app.openmonetis.com/logos/nubank.svg")
        imageClient.get("https://cdn.other-domain.com/logo.png")

        assertEquals(
            "abc1234567890.access" to "super-secret-value-xyz",
            seenHosts["app.openmonetis.com"],
        )
        assertEquals(null to null, seenHosts["cdn.other-domain.com"])
    }

    @Test
    fun `redirect to cloudflareaccess strips CF headers and returns CloudflareAccessBlocked`() = runTest {
        var redirectedHeaders: Pair<String?, String?> = null to null
        val engine = MockEngine { request ->
            if (request.url.host == "app.openmonetis.com") {
                respond(
                    content = "",
                    status = HttpStatusCode.Found,
                    headers = headersOf(
                        HttpHeaders.Location,
                        "https://myteam.cloudflareaccess.com/cdn-cgi/access/login/app.openmonetis.com",
                    ),
                )
            } else {
                redirectedHeaders =
                    request.headers[HEADER_CF_ACCESS_CLIENT_ID] to request.headers[HEADER_CF_ACCESS_CLIENT_SECRET]
                respond(
                    content = "<html><title>Sign in ・ Cloudflare Access</title></html>",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Text.Html.toString()),
                )
            }
        }

        val apiClient = OpenMonetisApiClient(
            OpenMonetisHttpClientFactory.create(
                userAgent = "OpenMonetisAndroid/test",
                cloudflareAccessProvider = provider,
                engine = engine,
            ),
        )

        val result = apiClient.checkHealth("https://app.openmonetis.com")
        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.CloudflareAccessBlocked, (result as AppResult.Failure).error)
        assertNull(redirectedHeaders.first)
        assertNull(redirectedHeaders.second)
    }

    @Test
    fun `403 HTML from Cloudflare Access maps to CloudflareAccessBlocked while API JSON 403 stays ApiFailure`() = runTest {
        val engine = MockEngine { request ->
            if (request.url.encodedPath == "/api/health") {
                respond(
                    content = "<html><body>Access denied - Cloudflare Access</body></html>",
                    status = HttpStatusCode.Forbidden,
                    headers = headersOf(
                        HttpHeaders.ContentType to listOf(ContentType.Text.Html.toString()),
                        "cf-ray" to listOf("8f1234567890abcd-GRU"),
                    ),
                )
            } else {
                respond(
                    content = """{"code":"forbidden_action","message":"Not allowed","error":"forbidden_action"}""",
                    status = HttpStatusCode.Forbidden,
                    headers = headersOf(
                        HttpHeaders.ContentType to listOf(ContentType.Application.Json.toString()),
                        "cf-ray" to listOf("8f1234567890abcd-GRU"),
                    ),
                )
            }
        }

        val apiClient = OpenMonetisApiClient(
            OpenMonetisHttpClientFactory.create(
                userAgent = "OpenMonetisAndroid/test",
                engine = engine,
            ),
        )

        val blocked = apiClient.checkHealth("https://app.openmonetis.com")
        assertTrue(blocked is AppResult.Failure)
        assertEquals(AppError.CloudflareAccessBlocked, (blocked as AppResult.Failure).error)

        val apiForbidden = apiClient.fetchAuthConfig("https://app.openmonetis.com")
        assertTrue(apiForbidden is AppResult.Failure)
        val err = (apiForbidden as AppResult.Failure).error
        assertTrue(err is AppError.ApiFailure)
        assertEquals(403, (err as AppError.ApiFailure).statusCode)
        assertEquals("forbidden_action", err.code)
    }

    @Test
    fun `credentials toString never exposes clientId or clientSecret`() {
        val text = testCredentials.toString()
        assertFalse(text.contains("abc1234567890"))
        assertFalse(text.contains("super-secret-value-xyz"))
    }
}
