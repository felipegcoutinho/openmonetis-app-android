package com.openmonetis.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

@Serializable
enum class AppLockTimeout(val seconds: Long) {
    IMMEDIATE(0L),
    ONE_MINUTE(60L),
    FIVE_MINUTES(300L),
}

@Serializable
data class AppLockSettings(
    val enabled: Boolean = false,
    val timeout: AppLockTimeout = AppLockTimeout.IMMEDIATE,
)

enum class SessionValidationStatus {
    IDLE,
    VALIDATING,
    VALID,
    OFFLINE_CACHED,
    EXPIRED,
}
