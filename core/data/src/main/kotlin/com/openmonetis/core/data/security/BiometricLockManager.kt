package com.openmonetis.core.data.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.openmonetis.core.model.AppLockSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class BiometricCapability {
    AVAILABLE,
    NOT_ENROLLED,
    UNAVAILABLE,
}

object BiometricLockHelper {
    private const val ALLOWED_AUTHENTICATORS =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

    fun checkCapability(context: Context): BiometricCapability {
        val manager = BiometricManager.from(context)
        return when (manager.canAuthenticate(ALLOWED_AUTHENTICATORS)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricCapability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricCapability.NOT_ENROLLED
            else -> BiometricCapability.UNAVAILABLE
        }
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        onCancelled: () -> Unit = {},
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (
                        errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    ) {
                        onCancelled()
                    } else {
                        onError("Não foi possível validar sua identidade. Tente novamente.")
                    }
                }
            },
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
            .build()

        prompt.authenticate(promptInfo)
    }
}

class AppLockController(
    private val clockEpochMs: () -> Long = { System.currentTimeMillis() },
) {
    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private var lastBackgroundedAtMs: Long? = null
    private var hasUnlockedThisProcess: Boolean = false

    fun onSessionInitialized(lockSettings: AppLockSettings, hasActiveSession: Boolean) {
        if (!hasActiveSession || !lockSettings.enabled) {
            _isLocked.value = false
            return
        }
        if (!hasUnlockedThisProcess) {
            _isLocked.value = true
        }
    }

    fun onAppBackgrounded() {
        lastBackgroundedAtMs = clockEpochMs()
    }

    fun onAppForegrounded(lockSettings: AppLockSettings, hasActiveSession: Boolean) {
        if (!hasActiveSession || !lockSettings.enabled) {
            _isLocked.value = false
            lastBackgroundedAtMs = null
            return
        }
        val backgroundedAt = lastBackgroundedAtMs
        lastBackgroundedAtMs = null
        if (backgroundedAt == null) {
            if (!hasUnlockedThisProcess) _isLocked.value = true
            return
        }
        val elapsedSeconds = (clockEpochMs() - backgroundedAt) / 1000L
        if (elapsedSeconds >= lockSettings.timeout.seconds) {
            _isLocked.value = true
        }
    }

    fun markUnlocked() {
        hasUnlockedThisProcess = true
        _isLocked.value = false
    }

    fun lockNowIfEnabled(lockSettings: AppLockSettings, hasActiveSession: Boolean) {
        if (hasActiveSession && lockSettings.enabled) {
            _isLocked.value = true
        }
    }

    fun reset() {
        hasUnlockedThisProcess = false
        lastBackgroundedAtMs = null
        _isLocked.value = false
    }
}
