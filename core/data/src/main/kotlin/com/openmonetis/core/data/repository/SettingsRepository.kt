package com.openmonetis.core.data.repository

import com.openmonetis.core.data.preferences.AppPreferencesStore
import com.openmonetis.core.data.security.TokenStore
import com.openmonetis.core.model.AiDataHistoryDeleted
import com.openmonetis.core.model.AiDataSharingConfig
import com.openmonetis.core.model.AiProviderItem
import com.openmonetis.core.model.AiProvidersSnapshot
import com.openmonetis.core.model.AppError
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CreatedDeviceToken
import com.openmonetis.core.model.CreatedMobilePairingCode
import com.openmonetis.core.model.DeviceTokenSummary
import com.openmonetis.core.model.DueDateHolidayItem
import com.openmonetis.core.model.DueDateRuleOptions
import com.openmonetis.core.model.DueDateRulesConfig
import com.openmonetis.core.model.DueDateRulesPreview
import com.openmonetis.core.model.MobilePairedSessionItem
import com.openmonetis.core.model.PasskeySummary
import com.openmonetis.core.model.PersonItem
import com.openmonetis.core.model.SettingsSecurityInfo
import com.openmonetis.core.model.UpdateUserPreferencesPayload
import com.openmonetis.core.model.UpsertPersonPayload
import com.openmonetis.core.model.UserPreferences
import com.openmonetis.core.network.OpenMonetisApiClient
import com.openmonetis.core.network.changePassword
import com.openmonetis.core.network.createDeviceToken
import com.openmonetis.core.network.createMobilePairingCode
import com.openmonetis.core.network.deleteAiDataHistory
import com.openmonetis.core.network.deletePasskey
import com.openmonetis.core.network.deleteSettingsAccount
import com.openmonetis.core.network.disconnectAiProvider
import com.openmonetis.core.network.fetchAdminPerson
import com.openmonetis.core.network.fetchAiDataSharing
import com.openmonetis.core.network.fetchAiProviders
import com.openmonetis.core.network.fetchDeviceTokens
import com.openmonetis.core.network.fetchDueDateRuleHolidays
import com.openmonetis.core.network.fetchDueDateRuleOptions
import com.openmonetis.core.network.fetchDueDateRules
import com.openmonetis.core.network.fetchMobilePairedSessions
import com.openmonetis.core.network.fetchPasskeys
import com.openmonetis.core.network.fetchPreferences
import com.openmonetis.core.network.fetchSettingsSecurity
import com.openmonetis.core.network.previewDueDateRules
import com.openmonetis.core.network.renamePasskey
import com.openmonetis.core.network.resetFinancialData
import com.openmonetis.core.network.resetPreferences
import com.openmonetis.core.network.revokeDeviceToken
import com.openmonetis.core.network.revokeMobilePairedSession
import com.openmonetis.core.network.rotateDeviceToken
import com.openmonetis.core.network.saveDueDateRules
import com.openmonetis.core.network.updateAiDataRetention
import com.openmonetis.core.network.updateAiDataSharing
import com.openmonetis.core.network.updateAiProviderModel
import com.openmonetis.core.network.updatePerson
import com.openmonetis.core.network.updatePreferences
import kotlinx.coroutines.flow.first

class SettingsRepository(
    private val apiClient: OpenMonetisApiClient,
    private val preferencesStore: AppPreferencesStore,
    private val tokenStore: TokenStore,
) {
    private suspend fun resolveAuth(): Pair<String, String>? {
        val baseUrl = preferencesStore.state.first().instanceConfig?.baseUrl ?: return null
        val token = tokenStore.readSessionToken() ?: return null
        return baseUrl to token
    }

    private suspend inline fun <T> withAuth(block: (String, String) -> AppResult<T>): AppResult<T> {
        val (baseUrl, token) = resolveAuth() ?: return AppResult.Failure(AppError.Unauthorized())
        return block(baseUrl, token)
    }

    // --- Profile ---

    suspend fun fetchAdminProfile(): AppResult<PersonItem> = withAuth { baseUrl, token ->
        apiClient.fetchAdminPerson(baseUrl, token)
    }

    suspend fun updateProfile(personId: String, payload: UpsertPersonPayload): AppResult<PersonItem> =
        withAuth { baseUrl, token ->
            apiClient.updatePerson(baseUrl, token, personId, payload)
        }

    // --- Preferences ---

    suspend fun fetchPreferences(): AppResult<UserPreferences> = withAuth { baseUrl, token ->
        apiClient.fetchPreferences(baseUrl, token)
    }

    suspend fun updatePreferences(payload: UpdateUserPreferencesPayload): AppResult<UserPreferences> =
        withAuth { baseUrl, token ->
            apiClient.updatePreferences(baseUrl, token, payload)
        }

    suspend fun resetPreferences(): AppResult<UserPreferences> = withAuth { baseUrl, token ->
        apiClient.resetPreferences(baseUrl, token)
    }

    // --- Security ---

    suspend fun fetchSecurityInfo(): AppResult<SettingsSecurityInfo> = withAuth { baseUrl, token ->
        apiClient.fetchSettingsSecurity(baseUrl, token)
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): AppResult<Unit> =
        withAuth { baseUrl, token ->
            apiClient.changePassword(baseUrl, token, currentPassword, newPassword)
        }

    suspend fun fetchPasskeys(): AppResult<List<PasskeySummary>> = withAuth { baseUrl, token ->
        apiClient.fetchPasskeys(baseUrl, token)
    }

    suspend fun renamePasskey(id: String, name: String): AppResult<Unit> = withAuth { baseUrl, token ->
        apiClient.renamePasskey(baseUrl, token, id, name)
    }

    suspend fun deletePasskey(id: String): AppResult<Unit> = withAuth { baseUrl, token ->
        apiClient.deletePasskey(baseUrl, token, id)
    }

    // --- Account Data ---

    suspend fun resetFinancialData(confirmation: String): AppResult<Unit> = withAuth { baseUrl, token ->
        apiClient.resetFinancialData(baseUrl, token, confirmation)
    }

    suspend fun deleteAccount(confirmation: String): AppResult<Unit> = withAuth { baseUrl, token ->
        apiClient.deleteSettingsAccount(baseUrl, token, confirmation)
    }

    // --- Due Date Rules ---

    suspend fun fetchDueDateRules(): AppResult<DueDateRulesConfig> = withAuth { baseUrl, token ->
        apiClient.fetchDueDateRules(baseUrl, token)
    }

    suspend fun fetchDueDateRuleOptions(): AppResult<DueDateRuleOptions> = withAuth { baseUrl, token ->
        apiClient.fetchDueDateRuleOptions(baseUrl, token)
    }

    suspend fun fetchDueDateRuleHolidays(year: Int): AppResult<List<DueDateHolidayItem>> =
        withAuth { baseUrl, token ->
            apiClient.fetchDueDateRuleHolidays(baseUrl, token, year)
        }

    suspend fun previewDueDateRules(config: DueDateRulesConfig): AppResult<DueDateRulesPreview> =
        withAuth { baseUrl, token ->
            apiClient.previewDueDateRules(baseUrl, token, config)
        }

    suspend fun saveDueDateRules(config: DueDateRulesConfig): AppResult<DueDateRulesConfig> =
        withAuth { baseUrl, token ->
            apiClient.saveDueDateRules(baseUrl, token, config)
        }

    // --- Integrations ---

    suspend fun fetchMobilePairedSessions(): AppResult<List<MobilePairedSessionItem>> =
        withAuth { baseUrl, token ->
            apiClient.fetchMobilePairedSessions(baseUrl, token)
        }

    suspend fun createMobilePairingCode(deviceName: String): AppResult<CreatedMobilePairingCode> =
        withAuth { baseUrl, token ->
            apiClient.createMobilePairingCode(baseUrl, token, deviceName)
        }

    suspend fun revokeMobilePairedSession(sessionId: String): AppResult<Unit> =
        withAuth { baseUrl, token ->
            apiClient.revokeMobilePairedSession(baseUrl, token, sessionId)
        }

    suspend fun fetchDeviceTokens(): AppResult<List<DeviceTokenSummary>> = withAuth { baseUrl, token ->
        apiClient.fetchDeviceTokens(baseUrl, token)
    }

    suspend fun createDeviceToken(name: String): AppResult<CreatedDeviceToken> = withAuth { baseUrl, token ->
        apiClient.createDeviceToken(baseUrl, token, name)
    }

    suspend fun rotateDeviceToken(tokenId: String): AppResult<CreatedDeviceToken> = withAuth { baseUrl, token ->
        apiClient.rotateDeviceToken(baseUrl, token, tokenId)
    }

    suspend fun revokeDeviceToken(tokenId: String): AppResult<Unit> = withAuth { baseUrl, token ->
        apiClient.revokeDeviceToken(baseUrl, token, tokenId)
    }

    suspend fun fetchAiProviders(): AppResult<AiProvidersSnapshot> = withAuth { baseUrl, token ->
        apiClient.fetchAiProviders(baseUrl, token)
    }

    suspend fun updateAiProviderModel(provider: String, preferredModel: String?): AppResult<AiProviderItem> =
        withAuth { baseUrl, token ->
            apiClient.updateAiProviderModel(baseUrl, token, provider, preferredModel)
        }

    suspend fun disconnectAiProvider(provider: String): AppResult<AiProviderItem> =
        withAuth { baseUrl, token ->
            apiClient.disconnectAiProvider(baseUrl, token, provider)
        }

    suspend fun fetchAiDataSharing(): AppResult<AiDataSharingConfig> = withAuth { baseUrl, token ->
        apiClient.fetchAiDataSharing(baseUrl, token)
    }

    suspend fun updateAiDataSharing(scopes: List<String>): AppResult<AiDataSharingConfig> =
        withAuth { baseUrl, token ->
            apiClient.updateAiDataSharing(baseUrl, token, scopes)
        }

    suspend fun updateAiDataRetention(retentionDays: Int?): AppResult<AiDataSharingConfig> =
        withAuth { baseUrl, token ->
            apiClient.updateAiDataRetention(baseUrl, token, retentionDays)
        }

    suspend fun deleteAiDataHistory(): AppResult<AiDataHistoryDeleted> = withAuth { baseUrl, token ->
        apiClient.deleteAiDataHistory(baseUrl, token)
    }
}
