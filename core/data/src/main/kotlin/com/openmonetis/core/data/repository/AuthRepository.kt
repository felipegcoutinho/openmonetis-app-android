package com.openmonetis.core.data.repository

import com.openmonetis.core.data.preferences.AppPreferencesStore
import com.openmonetis.core.data.security.AppLockController
import com.openmonetis.core.data.security.TokenStore
import com.openmonetis.core.database.OpenMonetisDatabase
import com.openmonetis.core.model.AppError
import com.openmonetis.core.model.AppLockSettings
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.AuthCapabilities
import com.openmonetis.core.model.AuthSession
import com.openmonetis.core.model.InstanceConfig
import com.openmonetis.core.model.PairingQrPayload
import com.openmonetis.core.model.ServerUrlNormalizer
import com.openmonetis.core.model.ThemeMode
import com.openmonetis.core.model.UrlNormalizationResult
import com.openmonetis.core.network.OpenMonetisApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class AppSessionSnapshot(
    val instanceConfig: InstanceConfig? = null,
    val session: AuthSession? = null,
    val hasSessionToken: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val lockSettings: AppLockSettings = AppLockSettings(),
) {
    val isAuthenticated: Boolean
        get() = instanceConfig != null && session != null && hasSessionToken
}

sealed interface SessionValidationOutcome {
    data class Valid(val session: AuthSession) : SessionValidationOutcome
    data object Expired : SessionValidationOutcome
    data class OfflineOrDegraded(val error: AppError) : SessionValidationOutcome
}

class AuthRepository(
    private val apiClient: OpenMonetisApiClient,
    private val tokenStore: TokenStore,
    private val preferencesStore: AppPreferencesStore,
    private val database: OpenMonetisDatabase,
    private val appLockController: AppLockController,
) {
    val sessionSnapshot: Flow<AppSessionSnapshot> = preferencesStore.state.map { stored ->
        val hasToken = !tokenStore.readSessionToken().isNullOrBlank()
        AppSessionSnapshot(
            instanceConfig = stored.instanceConfig,
            session = if (hasToken) stored.cachedSession else null,
            hasSessionToken = hasToken,
            themeMode = stored.themeMode,
            lockSettings = stored.lockSettings,
        )
    }

    suspend fun connectInstance(
        rawUrl: String,
        allowCleartext: Boolean,
    ): AppResult<InstanceConfig> {
        val normalized = when (val result = ServerUrlNormalizer.normalize(rawUrl, allowCleartext)) {
            is UrlNormalizationResult.Valid -> result.normalizedUrl
            is UrlNormalizationResult.Invalid -> {
                return AppResult.Failure(
                    AppError.ApiFailure(
                        statusCode = 0,
                        code = result.error.name,
                        serverMessage = null,
                    ),
                )
            }
        }

        val health = when (val healthResult = apiClient.checkHealth(normalized)) {
            is AppResult.Success -> healthResult.data
            is AppResult.Failure -> return healthResult
        }

        val authCapabilities = when (val authConfigResult = apiClient.fetchAuthConfig(normalized)) {
            is AppResult.Success -> authConfigResult.data
            is AppResult.Failure -> AuthCapabilities()
        }

        val config = InstanceConfig(
            baseUrl = normalized,
            serverVersion = health.version,
            authCapabilities = authCapabilities,
        )
        preferencesStore.saveInstanceConfig(config)
        return AppResult.Success(config)
    }

    suspend fun signInWithEmail(
        email: String,
        password: String,
    ): AppResult<AuthSession> {
        val instance = preferencesStore.state.first().instanceConfig
            ?: return AppResult.Failure(AppError.Unknown("Missing configured instance"))

        return when (val result = apiClient.signInWithEmail(instance.baseUrl, email, password)) {
            is AppResult.Success -> {
                tokenStore.writeSessionToken(result.data.sessionToken)
                preferencesStore.saveCachedSession(result.data.session)
                appLockController.markUnlocked()
                AppResult.Success(result.data.session)
            }

            is AppResult.Failure -> result
        }
    }

    suspend fun pairWithQrCode(
        payload: PairingQrPayload,
        deviceName: String,
    ): AppResult<AuthSession> {
        val health = when (val healthResult = apiClient.checkHealth(payload.serverUrl)) {
            is AppResult.Success -> healthResult.data
            is AppResult.Failure -> return healthResult
        }

        val authCapabilities = when (val authConfigResult = apiClient.fetchAuthConfig(payload.serverUrl)) {
            is AppResult.Success -> authConfigResult.data
            is AppResult.Failure -> AuthCapabilities()
        }

        return when (
            val exchangeResult = apiClient.exchangePairingCode(
                baseUrl = payload.serverUrl,
                code = payload.code,
                deviceName = deviceName,
            )
        ) {
            is AppResult.Success -> {
                val config = InstanceConfig(
                    baseUrl = payload.serverUrl,
                    serverVersion = health.version,
                    authCapabilities = authCapabilities,
                )
                tokenStore.writeSessionToken(exchangeResult.data.sessionToken)
                preferencesStore.saveInstanceConfig(config)
                preferencesStore.saveCachedSession(exchangeResult.data.session)
                appLockController.markUnlocked()
                AppResult.Success(exchangeResult.data.session)
            }

            is AppResult.Failure -> exchangeResult
        }
    }

    suspend fun validateSession(): SessionValidationOutcome {
        val stored = preferencesStore.state.first()
        val instance = stored.instanceConfig ?: return SessionValidationOutcome.Expired
        val token = tokenStore.readSessionToken() ?: return SessionValidationOutcome.Expired

        return when (val result = apiClient.getSession(instance.baseUrl, token)) {
            is AppResult.Success -> {
                val merged = result.data.copy(
                    authMethod = stored.cachedSession?.authMethod ?: result.data.authMethod,
                )
                preferencesStore.saveCachedSession(merged)
                SessionValidationOutcome.Valid(merged)
            }

            is AppResult.Failure -> when (result.error) {
                is AppError.Unauthorized -> {
                    // Preserve configured instance URL and Room outbox so the user only re-authenticates.
                    tokenStore.clearSessionToken()
                    preferencesStore.clearSessionPreservingInstance()
                    appLockController.reset()
                    SessionValidationOutcome.Expired
                }

                else -> SessionValidationOutcome.OfflineOrDegraded(result.error)
            }
        }
    }

    suspend fun signOut(keepInstanceUrl: Boolean = true) {
        val stored = preferencesStore.state.first()
        val baseUrl = stored.instanceConfig?.baseUrl
        val token = tokenStore.readSessionToken()

        if (!baseUrl.isNullOrBlank() && !token.isNullOrBlank()) {
            // Best-effort remote revocation; never block local wipe if offline.
            runCatching { apiClient.signOut(baseUrl, token) }
        }

        tokenStore.clearAll()
        withContext(Dispatchers.IO) {
            database.clearAllTables()
        }
        if (keepInstanceUrl) {
            preferencesStore.clearSessionPreservingInstance()
            preferencesStore.setAppLockSettings(AppLockSettings(enabled = false))
        } else {
            preferencesStore.clearInstanceAndSession()
        }
        appLockController.reset()
    }

    suspend fun clearInstanceConfig() {
        preferencesStore.clearInstanceAndSession()
        tokenStore.clearSessionToken()
        appLockController.reset()
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        preferencesStore.setThemeMode(themeMode)
    }

    suspend fun setAppLockSettings(settings: AppLockSettings) {
        preferencesStore.setAppLockSettings(settings)
        if (!settings.enabled) {
            appLockController.markUnlocked()
        }
    }
}
