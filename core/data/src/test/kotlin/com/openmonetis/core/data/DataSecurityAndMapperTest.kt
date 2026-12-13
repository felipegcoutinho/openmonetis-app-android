package com.openmonetis.core.data

import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.security.AppLockController
import com.openmonetis.core.model.AppError
import com.openmonetis.core.model.AppLockSettings
import com.openmonetis.core.model.AppLockTimeout
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DataSecurityAndMapperTest {

    @Test
    fun `appLockController locks on cold start and after timeout`() {
        var nowMs = 1_000_000L
        val controller = AppLockController(clockEpochMs = { nowMs })
        val settings = AppLockSettings(enabled = true, timeout = AppLockTimeout.ONE_MINUTE)

        controller.onSessionInitialized(settings, hasActiveSession = true)
        assertTrue(controller.isLocked.value)

        controller.markUnlocked()
        assertFalse(controller.isLocked.value)

        // Background for 30s -> below 60s timeout -> stays unlocked
        controller.onAppBackgrounded()
        nowMs += 30_000L
        controller.onAppForegrounded(settings, hasActiveSession = true)
        assertFalse(controller.isLocked.value)

        // Background for 65s -> exceeds 60s timeout -> locks again
        controller.onAppBackgrounded()
        nowMs += 65_000L
        controller.onAppForegrounded(settings, hasActiveSession = true)
        assertTrue(controller.isLocked.value)
    }

    @Test
    fun `userMessageMapper returns PT-BR messages without leaking raw english server messages`() {
        val rawEnglish = "Internal SQL stacktrace or English message"
        val mapped = UserMessageMapper.mapAppError(
            AppError.ApiFailure(statusCode = 500, code = "internal_error", serverMessage = rawEnglish),
        )
        assertFalse(mapped.contains(rawEnglish))
        assertTrue(mapped.contains("servidor", ignoreCase = true))

        val pairingExpired = UserMessageMapper.mapAppError(
            AppError.Unauthorized(code = "invalid_mobile_pairing_code", serverMessage = "Invalid code"),
        )
        assertTrue(pairingExpired.contains("QR Code", ignoreCase = true))
    }
}
