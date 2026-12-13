package com.openmonetis.core.network

import com.openmonetis.core.model.AppError
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.AuthMethod
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class OpenMonetisApiClientTest {

    @Test
    fun `checkHealth validates OpenMonetis server and version`() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/health", request.url.encodedPath)
            respond(
                content = """{"status":"ok","name":"OpenMonetis","version":"0.23.0","timestamp":"2026-12-09T12:00:00.000Z"}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = OpenMonetisApiClient(
            OpenMonetisHttpClientFactory.create(userAgent = "OpenMonetisAndroid/test", engine = engine),
        )

        val result = client.checkHealth("https://financas.exemplo.com")
        assertTrue(result is AppResult.Success)
        assertEquals("0.23.0", (result as AppResult.Success).data.version)
    }

    @Test
    fun `checkHealth rejects older server versions`() = runTest {
        val engine = MockEngine {
            respond(
                content = """{"status":"ok","name":"OpenMonetis","version":"0.22.0","timestamp":"2026-12-09T12:00:00.000Z"}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = OpenMonetisApiClient(
            OpenMonetisHttpClientFactory.create(userAgent = "OpenMonetisAndroid/test", engine = engine),
        )

        val result = client.checkHealth("https://financas.exemplo.com")
        assertTrue(result is AppResult.Failure)
        assertTrue((result as AppResult.Failure).error is AppError.UnsupportedServerVersion)
    }

    @Test
    fun `signInWithEmail extracts signed bearer from set-auth-token header`() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/auth/sign-in/email", request.url.encodedPath)
            assertNull(request.headers[HttpHeaders.Origin])
            assertEquals("OpenMonetisAndroid/test", request.headers[HttpHeaders.UserAgent])
            respond(
                content = """{"token":"raw-unsigned-token","user":{"name":"Felipe","email":"felipe@example.com","image":null}}""",
                status = HttpStatusCode.OK,
                headers = headersOf(
                    HttpHeaders.ContentType to listOf(ContentType.Application.Json.toString()),
                    HEADER_SET_AUTH_TOKEN to listOf("raw-unsigned-token.signed-hmac-value"),
                ),
            )
        }
        val client = OpenMonetisApiClient(
            OpenMonetisHttpClientFactory.create(userAgent = "OpenMonetisAndroid/test", engine = engine),
        )

        val result = client.signInWithEmail("https://financas.exemplo.com", "felipe@example.com", "secret")
        assertTrue(result is AppResult.Success)
        val payload = (result as AppResult.Success).data
        assertEquals("raw-unsigned-token.signed-hmac-value", payload.sessionToken)
        assertEquals("Felipe", payload.session.user.name)
        assertEquals(AuthMethod.EMAIL_PASSWORD, payload.session.authMethod)
    }

    @Test
    fun `exchangePairingCode parses session token and user`() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/auth/mobile/pair/exchange", request.url.encodedPath)
            respond(
                content = """{"data":{"sessionToken":"tok.sig","expiresAt":"2027-01-08T12:00:00.000Z","user":{"name":"Felipe","email":"felipe@example.com","image":null}},"error":null}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = OpenMonetisApiClient(
            OpenMonetisHttpClientFactory.create(userAgent = "OpenMonetisAndroid/test", engine = engine),
        )

        val result = client.exchangePairingCode("https://financas.exemplo.com", "opmp_1234567890123456", "Pixel 8")
        assertTrue(result is AppResult.Success)
        val payload = (result as AppResult.Success).data
        assertEquals("tok.sig", payload.sessionToken)
        assertEquals(AuthMethod.QR_PAIRING, payload.session.authMethod)
    }

    @Test
    fun `getSession treats Better Auth null body as Unauthorized`() = runTest {
        val engine = MockEngine { request ->
            assertEquals("Bearer tok.sig", request.headers[HttpHeaders.Authorization])
            respond(
                content = "null",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = OpenMonetisApiClient(
            OpenMonetisHttpClientFactory.create(userAgent = "OpenMonetisAndroid/test", engine = engine),
        )

        val result = client.getSession("https://financas.exemplo.com", "tok.sig")
        assertTrue(result is AppResult.Failure)
        assertTrue((result as AppResult.Failure).error is AppError.Unauthorized)
    }

    @Test
    fun `maps IOException to NetworkUnavailable instead of Unauthorized`() = runTest {
        val engine = MockEngine {
            throw IOException("Network unreachable")
        }
        val client = OpenMonetisApiClient(
            OpenMonetisHttpClientFactory.create(userAgent = "OpenMonetisAndroid/test", engine = engine),
        )

        val result = client.getSession("https://financas.exemplo.com", "tok.sig")
        assertEquals(AppResult.Failure(AppError.NetworkUnavailable), result)
    }
}
