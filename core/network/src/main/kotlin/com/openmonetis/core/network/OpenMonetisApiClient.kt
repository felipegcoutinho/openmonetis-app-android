package com.openmonetis.core.network

import com.openmonetis.core.model.AppError
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.AuthCapabilities
import com.openmonetis.core.model.AuthMethod
import com.openmonetis.core.model.AuthSession
import com.openmonetis.core.model.MIN_SUPPORTED_SERVER_VERSION
import com.openmonetis.core.model.ServerHealth
import io.ktor.client.HttpClient
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.util.network.UnresolvedAddressException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonObject
import java.io.IOException
import javax.net.ssl.SSLException

class OpenMonetisApiClient(
    internal val httpClient: HttpClient,
    private val idempotencyKeyGenerator: IdempotencyKeyGenerator = IdempotencyKeyGenerator.Default,
) {
    suspend fun checkHealth(
        baseUrl: String,
        minSupportedVersion: String = MIN_SUPPORTED_SERVER_VERSION,
    ): AppResult<ServerHealth> = executeSafely {
        val response = httpClient.get("${baseUrl.trimEnd('/')}/api/health")
        if (!response.status.isSuccess()) {
            return@executeSafely AppResult.Failure(mapHttpFailure(response))
        }
        val bodyText = response.bodyAsText()
        if (isCloudflareAccessChallenge(response, bodyText)) {
            return@executeSafely AppResult.Failure(AppError.CloudflareAccessBlocked)
        }
        val dto = try {
            OpenMonetisJson.decodeFromString<ServerHealthDto>(bodyText)
        } catch (_: SerializationException) {
            return@executeSafely AppResult.Failure(AppError.NotOpenMonetisInstance)
        }
        val health = dto.toDomain()
        if (!health.isHealthyOpenMonetis) {
            return@executeSafely AppResult.Failure(AppError.NotOpenMonetisInstance)
        }
        if (!health.isVersionSupported(minSupportedVersion)) {
            return@executeSafely AppResult.Failure(
                AppError.UnsupportedServerVersion(
                    detectedVersion = health.version,
                    minSupportedVersion = minSupportedVersion,
                ),
            )
        }
        AppResult.Success(health)
    }

    suspend fun fetchAuthConfig(baseUrl: String): AppResult<AuthCapabilities> = executeSafely {
        val response = httpClient.get("${baseUrl.trimEnd('/')}/api/v1/auth-config")
        if (!response.status.isSuccess()) {
            return@executeSafely AppResult.Failure(mapHttpFailure(response))
        }
        val bodyText = response.bodyAsText()
        if (isCloudflareAccessChallenge(response, bodyText)) {
            return@executeSafely AppResult.Failure(AppError.CloudflareAccessBlocked)
        }
        val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<AuthConfigDto>>(
            bodyText,
        )
        AppResult.Success(envelope.data.toDomain())
    }

    suspend fun signInWithEmail(
        baseUrl: String,
        email: String,
        password: String,
    ): AppResult<AuthenticatedPayload> = executeSafely {
        val response = httpClient.post("${baseUrl.trimEnd('/')}/api/auth/sign-in/email") {
            contentType(ContentType.Application.Json)
            setBody(EmailSignInRequest(email = email.trim(), password = password))
        }
        if (!response.status.isSuccess()) {
            return@executeSafely AppResult.Failure(mapHttpFailure(response))
        }

        // Better Auth bearer({ requireSignature: true }) emits the HMAC-signed token in set-auth-token.
        val bodyText = response.bodyAsText()
        if (isCloudflareAccessChallenge(response, bodyText)) {
            return@executeSafely AppResult.Failure(AppError.CloudflareAccessBlocked)
        }
        val signedBearer = response.headers[HEADER_SET_AUTH_TOKEN]?.trim()
        if (signedBearer.isNullOrEmpty() || !signedBearer.contains('.')) {
            return@executeSafely AppResult.Failure(
                AppError.ApiFailure(
                    statusCode = response.status.value,
                    code = "missing_signed_bearer_token",
                    serverMessage = "Server did not return a signed bearer token",
                ),
            )
        }

        val body = runCatching {
            OpenMonetisJson.decodeFromString<EmailSignInResponseDto>(bodyText)
        }.getOrNull()

        val user = body?.user?.toDomain() ?: run {
            when (val sessionResult = getSession(baseUrl, signedBearer)) {
                is AppResult.Success -> return@executeSafely AppResult.Success(
                    AuthenticatedPayload(
                        sessionToken = signedBearer,
                        session = sessionResult.data.copy(authMethod = AuthMethod.EMAIL_PASSWORD),
                    ),
                )
                is AppResult.Failure -> return@executeSafely sessionResult
            }
        }

        AppResult.Success(
            AuthenticatedPayload(
                sessionToken = signedBearer,
                session = AuthSession(
                    user = user,
                    expiresAt = null,
                    authMethod = AuthMethod.EMAIL_PASSWORD,
                ),
            ),
        )
    }

    suspend fun exchangePairingCode(
        baseUrl: String,
        code: String,
        deviceName: String? = null,
    ): AppResult<AuthenticatedPayload> = executeSafely {
        val response = httpClient.post("${baseUrl.trimEnd('/')}/api/auth/mobile/pair/exchange") {
            contentType(ContentType.Application.Json)
            setBody(
                ExchangePairingCodeRequest(
                    code = code.trim(),
                    deviceName = deviceName?.trim()?.takeIf { it.isNotEmpty() },
                ),
            )
        }
        if (!response.status.isSuccess()) {
            return@executeSafely AppResult.Failure(mapHttpFailure(response))
        }
        val bodyText = response.bodyAsText()
        if (isCloudflareAccessChallenge(response, bodyText)) {
            return@executeSafely AppResult.Failure(AppError.CloudflareAccessBlocked)
        }
        val envelope = OpenMonetisJson.decodeFromString<ApiSuccessEnvelope<ExchangePairingCodeResponseDto>>(
            bodyText,
        )
        val payload = envelope.data
        AppResult.Success(
            AuthenticatedPayload(
                sessionToken = payload.sessionToken,
                session = AuthSession(
                    user = payload.user.toDomain(),
                    expiresAt = payload.expiresAt,
                    authMethod = AuthMethod.QR_PAIRING,
                ),
            ),
        )
    }

    suspend fun getSession(
        baseUrl: String,
        sessionToken: String,
    ): AppResult<AuthSession> = executeSafely {
        val response = httpClient.get("${baseUrl.trimEnd('/')}/api/auth/get-session") {
            withBearerToken(sessionToken)
        }
        if (!response.status.isSuccess()) {
            return@executeSafely AppResult.Failure(mapHttpFailure(response))
        }
        val rawBody = response.bodyAsText().trim()
        if (isCloudflareAccessChallenge(response, rawBody)) {
            return@executeSafely AppResult.Failure(AppError.CloudflareAccessBlocked)
        }
        if (rawBody.isEmpty() || rawBody == "null") {
            return@executeSafely AppResult.Failure(
                AppError.Unauthorized(code = "session_expired", serverMessage = "Session expired"),
            )
        }
        val parsed = OpenMonetisJson.decodeFromString<BetterAuthGetSessionResponseDto>(rawBody)
        val userDto = parsed.user
            ?: return@executeSafely AppResult.Failure(
                AppError.Unauthorized(code = "session_expired", serverMessage = "Session expired"),
            )
        AppResult.Success(
            AuthSession(
                user = userDto.toDomain(),
                expiresAt = parsed.session?.expiresAt,
            ),
        )
    }

    suspend fun signOut(
        baseUrl: String,
        sessionToken: String,
    ): AppResult<Unit> = executeSafely {
        val response = httpClient.post("${baseUrl.trimEnd('/')}/api/auth/sign-out") {
            withBearerToken(sessionToken)
            contentType(ContentType.Application.Json)
            setBody(JsonObject(emptyMap()))
        }
        if (!response.status.isSuccess() && response.status != HttpStatusCode.Unauthorized) {
            return@executeSafely AppResult.Failure(mapHttpFailure(response))
        }
        AppResult.Success(Unit)
    }

    fun newIdempotencyKey(): String = idempotencyKeyGenerator.generate()

    companion object {
        fun create(
            userAgent: String,
            enableSafeLogging: Boolean = false,
            logSink: ((String) -> Unit)? = null,
            cloudflareAccessProvider: CloudflareAccessCredentialsProvider? = null,
            idempotencyKeyGenerator: IdempotencyKeyGenerator = IdempotencyKeyGenerator.Default,
        ): OpenMonetisApiClient = OpenMonetisApiClient(
            httpClient = OpenMonetisHttpClientFactory.create(
                userAgent = userAgent,
                enableSafeLogging = enableSafeLogging,
                logSink = logSink,
                cloudflareAccessProvider = cloudflareAccessProvider,
            ),
            idempotencyKeyGenerator = idempotencyKeyGenerator,
        )
    }

    internal suspend fun <T> executeSafely(
        block: suspend () -> AppResult<T>,
    ): AppResult<T> = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: SSLException) {
            AppResult.Failure(AppError.TlsError)
        } catch (_: HttpRequestTimeoutException) {
            AppResult.Failure(AppError.Timeout)
        } catch (_: ConnectTimeoutException) {
            AppResult.Failure(AppError.Timeout)
        } catch (_: SocketTimeoutException) {
            AppResult.Failure(AppError.Timeout)
        } catch (_: UnresolvedAddressException) {
            AppResult.Failure(AppError.NetworkUnavailable)
        } catch (_: IOException) {
            AppResult.Failure(AppError.NetworkUnavailable)
        } catch (error: SerializationException) {
            AppResult.Failure(AppError.Unknown(error.message))
        } catch (error: Exception) {
            AppResult.Failure(AppError.Unknown(error.message))
        }
    }

    internal suspend fun mapHttpFailure(response: HttpResponse): AppError {
        val status = response.status.value
        val bodyText = runCatching { response.bodyAsText() }.getOrDefault("")
        val parsedError = runCatching {
            OpenMonetisJson.decodeFromString<ApiErrorEnvelope>(bodyText)
        }.getOrNull()

        if (parsedError == null && isCloudflareAccessChallenge(response, bodyText)) {
            return AppError.CloudflareAccessBlocked
        }

        return when (status) {
            HttpStatusCode.Unauthorized.value -> AppError.Unauthorized(
                code = parsedError?.code,
                serverMessage = parsedError?.message,
            )

            HttpStatusCode.TooManyRequests.value -> AppError.RateLimited(
                retryAfterSeconds = response.headers[HttpHeaders.RetryAfter]?.toIntOrNull(),
            )

            else -> AppError.ApiFailure(
                statusCode = status,
                code = parsedError?.code,
                serverMessage = parsedError?.message,
            )
        }
    }

    internal fun isCloudflareAccessChallenge(
        response: HttpResponse,
        bodyText: String,
    ): Boolean {
        val finalHost = response.call.request.url.host.lowercase()
        if (finalHost == CLOUDFLARE_ACCESS_DOMAIN || finalHost.endsWith(".$CLOUDFLARE_ACCESS_DOMAIN")) {
            return true
        }
        val location = response.headers[HttpHeaders.Location].orEmpty()
        if (location.contains(CLOUDFLARE_ACCESS_DOMAIN, ignoreCase = true)) {
            return true
        }
        val contentType = response.headers[HttpHeaders.ContentType].orEmpty()
        if (contentType.contains("application/json", ignoreCase = true)) {
            return false
        }
        if (
            bodyText.contains(CLOUDFLARE_ACCESS_DOMAIN, ignoreCase = true) ||
            bodyText.contains("Cloudflare Access", ignoreCase = true) ||
            bodyText.contains("cdn-cgi/access", ignoreCase = true)
        ) {
            return true
        }
        val hasCloudflareEdgeHeader = response.headers["cf-ray"] != null ||
            response.headers["cf-mitigated"] != null
        val isAccessDenialStatus = response.status == HttpStatusCode.Forbidden ||
            response.status == HttpStatusCode.Unauthorized
        return hasCloudflareEdgeHeader && isAccessDenialStatus &&
            (
                bodyText.contains("cf-access", ignoreCase = true) ||
                    bodyText.contains("Access denied", ignoreCase = true) ||
                    bodyText.contains("Forbidden", ignoreCase = true) ||
                    bodyText.isBlank()
                )
    }
}

private const val CLOUDFLARE_ACCESS_DOMAIN = "cloudflareaccess.com"
