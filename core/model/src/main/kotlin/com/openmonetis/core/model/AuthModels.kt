package com.openmonetis.core.model

import kotlinx.serialization.Serializable
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

@Serializable
data class UserProfile(
    val name: String,
    val email: String,
    val image: String? = null,
)

@Serializable
enum class AuthMethod {
    EMAIL_PASSWORD,
    QR_PAIRING,
}

@Serializable
data class AuthSession(
    val user: UserProfile,
    val expiresAt: String? = null,
    val authMethod: AuthMethod = AuthMethod.EMAIL_PASSWORD,
)

data class PairingQrPayload(
    val version: Int,
    val serverUrl: String,
    val serverHost: String,
    val code: String,
)

enum class PairingQrError {
    UNRECOGNIZED_QR,
    UNSUPPORTED_VERSION,
    MISSING_OR_INVALID_CODE,
    HTTPS_REQUIRED,
    INVALID_SERVER_URL,
}

sealed interface PairingQrParseResult {
    data class Valid(val payload: PairingQrPayload) : PairingQrParseResult
    data class Invalid(val error: PairingQrError) : PairingQrParseResult
}

object PairingQrParser {
    private const val EXPECTED_SCHEME = "openmonetis"
    private const val EXPECTED_HOST = "mobile"
    private const val EXPECTED_PATH = "/pair"
    private const val SUPPORTED_VERSION = 1
    private val CODE_REGEX = Regex("""^opmp_[A-Za-z0-9_-]{16,120}$""")

    fun parse(rawContent: String, allowCleartext: Boolean): PairingQrParseResult {
        val trimmed = rawContent.trim()
        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: return PairingQrParseResult.Invalid(PairingQrError.UNRECOGNIZED_QR)

        if (
            !uri.scheme.equals(EXPECTED_SCHEME, ignoreCase = true) ||
            !uri.host.equals(EXPECTED_HOST, ignoreCase = true) ||
            uri.path != EXPECTED_PATH
        ) {
            return PairingQrParseResult.Invalid(PairingQrError.UNRECOGNIZED_QR)
        }

        val queryParams = parseQueryParameters(uri.rawQuery.orEmpty())
        val version = queryParams["v"]?.toIntOrNull()
        if (version != SUPPORTED_VERSION) {
            return PairingQrParseResult.Invalid(PairingQrError.UNSUPPORTED_VERSION)
        }

        val rawCode = queryParams["code"]?.trim().orEmpty()
        if (!CODE_REGEX.matches(rawCode)) {
            return PairingQrParseResult.Invalid(PairingQrError.MISSING_OR_INVALID_CODE)
        }

        val rawServer = queryParams["server"]?.trim().orEmpty()
        if (rawServer.isEmpty()) {
            return PairingQrParseResult.Invalid(PairingQrError.INVALID_SERVER_URL)
        }

        return when (val normalized = ServerUrlNormalizer.normalize(rawServer, allowCleartext)) {
            is UrlNormalizationResult.Valid -> PairingQrParseResult.Valid(
                PairingQrPayload(
                    version = version,
                    serverUrl = normalized.normalizedUrl,
                    serverHost = normalized.host,
                    code = rawCode,
                ),
            )

            is UrlNormalizationResult.Invalid -> when (normalized.error) {
                UrlValidationError.HTTPS_REQUIRED ->
                    PairingQrParseResult.Invalid(PairingQrError.HTTPS_REQUIRED)

                UrlValidationError.EMPTY,
                UrlValidationError.INVALID_FORMAT,
                UrlValidationError.CLEARTEXT_HOST_NOT_ALLOWED,
                -> PairingQrParseResult.Invalid(PairingQrError.INVALID_SERVER_URL)
            }
        }
    }

    private fun parseQueryParameters(rawQuery: String): Map<String, String> {
        if (rawQuery.isBlank()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        for (pair in rawQuery.split('&')) {
            if (pair.isBlank()) continue
            val idx = pair.indexOf('=')
            val rawKey = if (idx >= 0) pair.substring(0, idx) else pair
            val rawValue = if (idx >= 0) pair.substring(idx + 1) else ""
            val key = decodeQueryComponent(rawKey)
            val value = decodeQueryComponent(rawValue)
            if (key.isNotEmpty()) {
                result[key] = value
            }
        }
        return result
    }

    private fun decodeQueryComponent(value: String): String =
        runCatching { URLDecoder.decode(value, StandardCharsets.UTF_8.name()) }.getOrDefault(value)
}
