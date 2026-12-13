package com.openmonetis.core.network

import com.openmonetis.core.model.AuthCapabilities
import com.openmonetis.core.model.AuthSession
import com.openmonetis.core.model.ServerHealth
import com.openmonetis.core.model.UserProfile
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
internal data class ApiSuccessEnvelope<T>(
    val data: T,
    val error: JsonElement? = null,
)

@Serializable
internal data class ApiErrorEnvelope(
    val error: JsonElement? = null,
    val message: String? = null,
    val code: String? = null,
)

@Serializable
internal data class ServerHealthDto(
    val status: String,
    val name: String,
    val version: String,
    val timestamp: String,
) {
    fun toDomain(): ServerHealth = ServerHealth(
        status = status,
        name = name,
        version = version,
        timestamp = timestamp,
    )
}

@Serializable
internal data class AuthConfigDto(
    val signupEnabled: Boolean = false,
    val googleEnabled: Boolean = false,
) {
    fun toDomain(): AuthCapabilities = AuthCapabilities(
        signupEnabled = signupEnabled,
        googleEnabled = googleEnabled,
    )
}

@Serializable
internal data class EmailSignInRequest(
    val email: String,
    val password: String,
)

@Serializable
internal data class BetterAuthUserDto(
    val id: String? = null,
    val name: String? = null,
    val email: String? = null,
    val image: String? = null,
) {
    fun toDomain(): UserProfile = UserProfile(
        name = name?.takeIf { it.isNotBlank() } ?: email?.substringBefore('@').orEmpty().ifBlank { "Usuário" },
        email = email.orEmpty(),
        image = image,
    )
}

@Serializable
internal data class BetterAuthSessionDto(
    val id: String? = null,
    val expiresAt: String? = null,
)

@Serializable
internal data class EmailSignInResponseDto(
    val token: String? = null,
    val user: BetterAuthUserDto? = null,
)

@Serializable
internal data class BetterAuthGetSessionResponseDto(
    val session: BetterAuthSessionDto? = null,
    val user: BetterAuthUserDto? = null,
)

@Serializable
internal data class ExchangePairingCodeRequest(
    val code: String,
    val deviceName: String? = null,
)

@Serializable
internal data class MobileSessionUserDto(
    val name: String,
    val email: String,
    val image: String? = null,
) {
    fun toDomain(): UserProfile = UserProfile(
        name = name,
        email = email,
        image = image,
    )
}

@Serializable
internal data class ExchangePairingCodeResponseDto(
    val sessionToken: String,
    val expiresAt: String,
    val user: MobileSessionUserDto,
)

data class AuthenticatedPayload(
    val sessionToken: String,
    val session: AuthSession,
)
