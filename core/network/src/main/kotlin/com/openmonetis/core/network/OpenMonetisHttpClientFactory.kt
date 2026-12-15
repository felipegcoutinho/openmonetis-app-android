package com.openmonetis.core.network

import com.openmonetis.core.model.CloudflareAccessCredentials
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import java.util.UUID

val OpenMonetisJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    isLenient = true
}

const val HEADER_SET_AUTH_TOKEN = "set-auth-token"
const val HEADER_IDEMPOTENCY_KEY = "Idempotency-Key"
const val HEADER_CF_ACCESS_CLIENT_ID = "CF-Access-Client-Id"
const val HEADER_CF_ACCESS_CLIENT_SECRET = "CF-Access-Client-Secret"

fun interface IdempotencyKeyGenerator {
    fun generate(): String

    companion object {
        val Default: IdempotencyKeyGenerator = IdempotencyKeyGenerator { UUID.randomUUID().toString() }
    }
}

/**
 * Resolves optional Cloudflare Access Service Token credentials for a given request host.
 * Implementations must only return credentials matching the configured OpenMonetis instance host.
 */
fun interface CloudflareAccessCredentialsProvider {
    suspend fun credentialsForHost(host: String): CloudflareAccessCredentials?
}

private class CloudflareAccessPluginConfig {
    var provider: CloudflareAccessCredentialsProvider? = null
}

private val CloudflareAccessPlugin = createClientPlugin(
    name = "CloudflareAccess",
    createConfiguration = ::CloudflareAccessPluginConfig,
) {
    val provider = pluginConfig.provider
    on(Send) { request ->
        val host = request.url.host
        val credentials = host.takeIf { it.isNotBlank() }?.let { provider?.credentialsForHost(it) }
        if (credentials != null && credentials.isComplete && credentials.matchesHost(host)) {
            request.headers[HEADER_CF_ACCESS_CLIENT_ID] = credentials.normalizedClientId
            request.headers[HEADER_CF_ACCESS_CLIENT_SECRET] = credentials.normalizedClientSecret
        } else {
            request.headers.remove(HEADER_CF_ACCESS_CLIENT_ID)
            request.headers.remove(HEADER_CF_ACCESS_CLIENT_SECRET)
        }
        proceed(request)
    }
}

fun HttpRequestBuilder.withIdempotencyKey(key: String) {
    header(HEADER_IDEMPOTENCY_KEY, key)
}

fun HttpRequestBuilder.withBearerToken(token: String) {
    header(HttpHeaders.Authorization, "Bearer $token")
}

object OpenMonetisHttpClientFactory {
    fun create(
        userAgent: String,
        enableSafeLogging: Boolean = false,
        logSink: ((String) -> Unit)? = null,
        cloudflareAccessProvider: CloudflareAccessCredentialsProvider? = null,
        engine: HttpClientEngine? = null,
    ): HttpClient {
        val clientConfig: io.ktor.client.HttpClientConfig<*>.() -> Unit = {
            expectSuccess = false

            install(ContentNegotiation) {
                json(OpenMonetisJson)
            }

            install(HttpTimeout) {
                connectTimeoutMillis = 10_000
                requestTimeoutMillis = 20_000
                socketTimeoutMillis = 20_000
            }

            install(DefaultRequest) {
                header(HttpHeaders.Accept, "application/json")
                header(HttpHeaders.UserAgent, userAgent)
            }

            if (cloudflareAccessProvider != null) {
                install(CloudflareAccessPlugin) {
                    provider = cloudflareAccessProvider
                }
            }

            if (enableSafeLogging && logSink != null) {
                install(Logging) {
                    // Never log request/response bodies or secret auth headers.
                    level = LogLevel.INFO
                    sanitizeHeader { header ->
                        header.equals(HttpHeaders.Authorization, ignoreCase = true) ||
                            header.equals(HttpHeaders.ProxyAuthorization, ignoreCase = true) ||
                            header.equals(HttpHeaders.Cookie, ignoreCase = true) ||
                            header.equals(HttpHeaders.SetCookie, ignoreCase = true) ||
                            header.equals(HEADER_SET_AUTH_TOKEN, ignoreCase = true) ||
                            header.equals(HEADER_CF_ACCESS_CLIENT_ID, ignoreCase = true) ||
                            header.equals(HEADER_CF_ACCESS_CLIENT_SECRET, ignoreCase = true) ||
                            header.equals("x-api-key", ignoreCase = true)
                    }
                    logger = object : Logger {
                        override fun log(message: String) {
                            logSink(message)
                        }
                    }
                }
            }
        }

        return if (engine != null) {
            HttpClient(engine, clientConfig)
        } else {
            HttpClient(CIO, clientConfig)
        }
    }

    /**
     * Lightweight Ktor client for Coil image loading (bank/establishment logos and avatars),
     * attaching Cloudflare Access Service Token headers strictly to the instance host.
     */
    fun createImageClient(
        userAgent: String,
        cloudflareAccessProvider: CloudflareAccessCredentialsProvider? = null,
        engine: HttpClientEngine? = null,
    ): HttpClient {
        val clientConfig: io.ktor.client.HttpClientConfig<*>.() -> Unit = {
            expectSuccess = false

            install(HttpTimeout) {
                connectTimeoutMillis = 10_000
                requestTimeoutMillis = 20_000
                socketTimeoutMillis = 20_000
            }

            install(DefaultRequest) {
                header(HttpHeaders.UserAgent, userAgent)
            }

            if (cloudflareAccessProvider != null) {
                install(CloudflareAccessPlugin) {
                    provider = cloudflareAccessProvider
                }
            }
        }

        return if (engine != null) {
            HttpClient(engine, clientConfig)
        } else {
            HttpClient(CIO, clientConfig)
        }
    }
}
