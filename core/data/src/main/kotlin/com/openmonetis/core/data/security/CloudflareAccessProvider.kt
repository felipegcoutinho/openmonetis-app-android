package com.openmonetis.core.data.security

import com.openmonetis.core.data.preferences.AppPreferencesStore
import com.openmonetis.core.model.CloudflareAccessCredentials
import com.openmonetis.core.network.CloudflareAccessCredentialsProvider
import kotlinx.coroutines.flow.first

/**
 * Resolves encrypted Cloudflare Access Service Token credentials strictly for the
 * configured OpenMonetis instance host, preventing leakage to third-party origins (e.g., S3/R2).
 */
class TokenStoreCloudflareAccessProvider(
    private val tokenStore: TokenStore,
    private val preferencesStore: AppPreferencesStore,
) : CloudflareAccessCredentialsProvider {

    override suspend fun credentialsForHost(host: String): CloudflareAccessCredentials? {
        val normalizedRequestHost = host.trim().lowercase()
        if (normalizedRequestHost.isEmpty()) return null

        val stored = tokenStore.readCloudflareAccessCredentials() ?: return null
        if (!stored.isComplete) return null

        val pinnedHost = stored.normalizedHost
            ?: preferencesStore.state.first().instanceConfig?.host?.takeIf { it.isNotBlank() }
            ?: return null

        val bound = if (stored.normalizedHost == pinnedHost) {
            stored
        } else {
            stored.copy(allowedHost = pinnedHost)
        }
        return bound.takeIf { it.matchesHost(normalizedRequestHost) }
    }
}
