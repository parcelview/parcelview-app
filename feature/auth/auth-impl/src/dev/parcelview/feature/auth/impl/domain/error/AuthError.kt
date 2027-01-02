package dev.parcelview.feature.auth.impl.domain.error

import dev.parcelview.core.common.error.AppError

/** Why signing in or creating an account failed, as shown to the user. */
enum class AuthError : AppError {
    INVALID_CREDENTIALS,
    EMAIL_ALREADY_REGISTERED,

    /** The server rejected the email or password format (client validation should prevent it). */
    INVALID_REGISTRATION,
    UNREACHABLE,
    TIMEOUT,
    SERVER_ERROR,
    UNKNOWN,
}
