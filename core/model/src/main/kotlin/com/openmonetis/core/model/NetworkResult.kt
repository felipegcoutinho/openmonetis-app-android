package com.openmonetis.core.model

sealed interface AppError {
    data object NetworkUnavailable : AppError
    data object TlsError : AppError
    data object Timeout : AppError
    data class Unauthorized(
        val code: String? = null,
        val serverMessage: String? = null,
    ) : AppError

    data class RateLimited(val retryAfterSeconds: Int? = null) : AppError
    data class UnsupportedServerVersion(
        val detectedVersion: String,
        val minSupportedVersion: String = MIN_SUPPORTED_SERVER_VERSION,
    ) : AppError

    data object NotOpenMonetisInstance : AppError
    data object CloudflareAccessBlocked : AppError
    data class ApiFailure(
        val statusCode: Int,
        val code: String? = null,
        val serverMessage: String? = null,
    ) : AppError

    data class Unknown(val causeMessage: String? = null) : AppError
}

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Failure -> this
}
