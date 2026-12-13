package com.openmonetis.core.data.security

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets

interface TokenStore {
    suspend fun readSessionToken(): String?
    suspend fun writeSessionToken(token: String)
    suspend fun clearSessionToken()
    suspend fun readCompanionDeviceToken(): String?
    suspend fun writeCompanionDeviceToken(token: String)
    suspend fun clearCompanionDeviceToken()
    suspend fun clearAll()
}

/**
 * Hardware-backed AEAD storage using Android Keystore + Google Tink.
 * Separates the interactive session bearer token from the background Companion device token.
 */
class TinkEncryptedTokenStore(
    context: Context,
) : TokenStore {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(CIPHERTEXT_PREFS_NAME, Context.MODE_PRIVATE)
    private val mutex = Mutex()

    @Volatile
    private var cachedAead: Aead? = null

    override suspend fun readSessionToken(): String? = readSecret(KEY_SESSION_TOKEN)

    override suspend fun writeSessionToken(token: String) = writeSecret(KEY_SESSION_TOKEN, token)

    override suspend fun clearSessionToken() = removeSecret(KEY_SESSION_TOKEN)

    override suspend fun readCompanionDeviceToken(): String? = readSecret(KEY_COMPANION_DEVICE_TOKEN)

    override suspend fun writeCompanionDeviceToken(token: String) =
        writeSecret(KEY_COMPANION_DEVICE_TOKEN, token)

    override suspend fun clearCompanionDeviceToken() = removeSecret(KEY_COMPANION_DEVICE_TOKEN)

    override suspend fun clearAll() {
        mutex.withLock {
            withContext(Dispatchers.IO) {
                prefs.edit().clear().apply()
            }
        }
    }

    private suspend fun readSecret(key: String): String? = mutex.withLock {
        withContext(Dispatchers.IO) {
            val encoded = prefs.getString(key, null) ?: return@withContext null
            try {
                val ciphertext = Base64.decode(encoded, Base64.NO_WRAP)
                val plaintext = getOrCreateAead().decrypt(
                    ciphertext,
                    key.toByteArray(StandardCharsets.UTF_8),
                )
                String(plaintext, StandardCharsets.UTF_8)
            } catch (_: Exception) {
                // Keystore entry invalidated or corrupted: clear the unreadable blob safely.
                prefs.edit().remove(key).apply()
                null
            }
        }
    }

    private suspend fun writeSecret(key: String, value: String) {
        mutex.withLock {
            withContext(Dispatchers.IO) {
                val ciphertext = getOrCreateAead().encrypt(
                    value.toByteArray(StandardCharsets.UTF_8),
                    key.toByteArray(StandardCharsets.UTF_8),
                )
                val encoded = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
                prefs.edit().putString(key, encoded).apply()
            }
        }
    }

    private suspend fun removeSecret(key: String) {
        mutex.withLock {
            withContext(Dispatchers.IO) {
                prefs.edit().remove(key).apply()
            }
        }
    }

    private fun getOrCreateAead(): Aead {
        cachedAead?.let { return it }
        AeadConfig.register()
        val keysetHandle = try {
            buildKeysetManager().keysetHandle
        } catch (_: Exception) {
            // Reset unreadable keyset (e.g., restored backup on another device) and regenerate cleanly.
            appContext.getSharedPreferences(KEYSET_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
            prefs.edit().clear().apply()
            buildKeysetManager().keysetHandle
        }
        return keysetHandle.getPrimitive(RegistryConfiguration.get(), Aead::class.java).also {
            cachedAead = it
        }
    }

    private fun buildKeysetManager(): AndroidKeysetManager =
        AndroidKeysetManager.Builder()
            .withSharedPref(appContext, KEYSET_NAME, KEYSET_PREFS_NAME)
            .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
            .withMasterKeyUri(MASTER_KEY_URI)
            .build()

    private companion object {
        const val KEYSET_NAME = "openmonetis_tink_keyset"
        const val KEYSET_PREFS_NAME = "openmonetis_tink_keyset_prefs"
        const val CIPHERTEXT_PREFS_NAME = "openmonetis_encrypted_tokens"
        const val MASTER_KEY_URI = "android-keystore://openmonetis_master_key"

        const val KEY_SESSION_TOKEN = "session_bearer_token"
        const val KEY_COMPANION_DEVICE_TOKEN = "companion_device_token"
    }
}
