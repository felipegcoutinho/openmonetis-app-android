package com.openmonetis.core.model

import kotlinx.serialization.Serializable
import java.net.URI

const val MIN_SUPPORTED_SERVER_VERSION = "0.23.0"
const val EXPECTED_SERVER_NAME = "OpenMonetis"

@Serializable
data class ServerHealth(
    val status: String,
    val name: String,
    val version: String,
    val timestamp: String,
) {
    val isHealthyOpenMonetis: Boolean
        get() = status.equals("ok", ignoreCase = true) && name == EXPECTED_SERVER_NAME

    fun isVersionSupported(minVersion: String = MIN_SUPPORTED_SERVER_VERSION): Boolean {
        val current = SemanticVersion.parse(version) ?: return false
        val minimum = SemanticVersion.parse(minVersion) ?: return false
        return current >= minimum
    }
}

@Serializable
data class AuthCapabilities(
    val signupEnabled: Boolean = false,
    val googleEnabled: Boolean = false,
)

@Serializable
data class InstanceConfig(
    val baseUrl: String,
    val serverVersion: String? = null,
    val authCapabilities: AuthCapabilities = AuthCapabilities(),
) {
    val host: String
        get() = runCatching { URI(baseUrl).host.orEmpty().lowercase() }.getOrDefault("")

    val displayHost: String
        get() = runCatching {
            val uri = URI(baseUrl)
            val portSuffix = if (uri.port != -1) ":${uri.port}" else ""
            "${uri.host.orEmpty()}$portSuffix"
        }.getOrDefault(baseUrl)
}

/**
 * Optional Cloudflare Access Service Token credentials (CF-Access-Client-Id / CF-Access-Client-Secret)
 * attached strictly to requests targeting [allowedHost] so self-hosted instances behind Cloudflare Zero Trust
 * work without public Bypass rules.
 */
data class CloudflareAccessCredentials(
    val clientId: String,
    val clientSecret: String,
    val allowedHost: String? = null,
) {
    val normalizedClientId: String
        get() = clientId.trim()

    val normalizedClientSecret: String
        get() = clientSecret.trim()

    val normalizedHost: String?
        get() = allowedHost?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }

    val isComplete: Boolean
        get() = normalizedClientId.isNotEmpty() && normalizedClientSecret.isNotEmpty()

    fun matchesHost(requestHost: String): Boolean {
        val targetHost = normalizedHost ?: return false
        return requestHost.trim().equals(targetHost, ignoreCase = true)
    }

    override fun toString(): String =
        "CloudflareAccessCredentials(clientId=***, clientSecret=***, allowedHost=${normalizedHost ?: "none"})"
}

data class SemanticVersion(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val preRelease: String? = null,
) : Comparable<SemanticVersion> {
    override fun compareTo(other: SemanticVersion): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        if (patch != other.patch) return patch.compareTo(other.patch)
        return when {
            preRelease == null && other.preRelease == null -> 0
            preRelease == null -> 1
            other.preRelease == null -> -1
            else -> preRelease.compareTo(other.preRelease)
        }
    }

    companion object {
        private val SEMVER_REGEX = Regex("""^v?(\d+)\.(\d+)\.(\d+)(?:-([0-9A-Za-z.-]+))?(?:\+[0-9A-Za-z.-]+)?$""")

        fun parse(raw: String): SemanticVersion? {
            val match = SEMVER_REGEX.matchEntire(raw.trim()) ?: return null
            val major = match.groupValues[1].toIntOrNull() ?: return null
            val minor = match.groupValues[2].toIntOrNull() ?: return null
            val patch = match.groupValues[3].toIntOrNull() ?: return null
            val preRelease = match.groupValues[4].takeIf { it.isNotEmpty() }
            return SemanticVersion(major, minor, patch, preRelease)
        }
    }
}

enum class UrlValidationError {
    EMPTY,
    INVALID_FORMAT,
    HTTPS_REQUIRED,
    CLEARTEXT_HOST_NOT_ALLOWED,
}

sealed interface UrlNormalizationResult {
    data class Valid(
        val normalizedUrl: String,
        val host: String,
        val isHttps: Boolean,
    ) : UrlNormalizationResult

    data class Invalid(val error: UrlValidationError) : UrlNormalizationResult
}

object ServerUrlNormalizer {
    private val SCHEME_PREFIX = Regex("""^[a-zA-Z][a-zA-Z0-9+.-]*://""")

    fun normalize(rawInput: String, allowCleartext: Boolean): UrlNormalizationResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return UrlNormalizationResult.Invalid(UrlValidationError.EMPTY)
        }

        val withScheme = if (SCHEME_PREFIX.containsMatchIn(trimmed)) {
            trimmed
        } else {
            "https://$trimmed"
        }

        val uri = runCatching { URI(withScheme) }.getOrNull()
            ?: return UrlNormalizationResult.Invalid(UrlValidationError.INVALID_FORMAT)

        val scheme = uri.scheme?.lowercase()
            ?: return UrlNormalizationResult.Invalid(UrlValidationError.INVALID_FORMAT)

        if (scheme != "https" && scheme != "http") {
            return UrlNormalizationResult.Invalid(UrlValidationError.INVALID_FORMAT)
        }

        val host = uri.host?.lowercase()?.takeIf { it.isNotBlank() }
            ?: return UrlNormalizationResult.Invalid(UrlValidationError.INVALID_FORMAT)

        if (uri.userInfo != null) {
            return UrlNormalizationResult.Invalid(UrlValidationError.INVALID_FORMAT)
        }

        val isHttps = scheme == "https"
        if (!isHttps) {
            if (!allowCleartext) {
                return UrlNormalizationResult.Invalid(UrlValidationError.HTTPS_REQUIRED)
            }
            if (!isLocalOrLanHost(host)) {
                return UrlNormalizationResult.Invalid(UrlValidationError.CLEARTEXT_HOST_NOT_ALLOWED)
            }
        }

        val port = uri.port
        val defaultPort = (isHttps && port == 443) || (!isHttps && port == 80)
        val portSegment = if (port > 0 && !defaultPort) ":$port" else ""
        val cleanPath = uri.rawPath.orEmpty().trimEnd('/')
        val normalized = "$scheme://$host$portSegment$cleanPath"

        return UrlNormalizationResult.Valid(
            normalizedUrl = normalized,
            host = host,
            isHttps = isHttps,
        )
    }

    internal fun isLocalOrLanHost(host: String): Boolean {
        if (host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2" || host == "10.0.3.2") {
            return true
        }
        if (host.endsWith(".local") || host.endsWith(".localhost")) {
            return true
        }
        if (host.startsWith("192.168.") || host.startsWith("10.")) {
            return true
        }
        val parts = host.split('.')
        if (parts.size == 4 && parts[0] == "172") {
            val second = parts[1].toIntOrNull()
            if (second != null && second in 16..31) return true
        }
        return false
    }
}
