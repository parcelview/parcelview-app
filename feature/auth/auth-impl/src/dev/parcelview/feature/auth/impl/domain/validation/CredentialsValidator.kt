package dev.parcelview.feature.auth.impl.domain.validation

import dev.parcelview.feature.auth.impl.domain.error.EmailError
import dev.parcelview.feature.auth.impl.domain.error.PasswordError

/**
 * The backend's own rules, checked on the device for instant feedback. The server stays the
 * source of truth: it validates again.
 */
object CredentialsValidator {
    const val PASSWORD_MIN_LENGTH = 12
    const val PASSWORD_MAX_LENGTH = 128
    private const val EMAIL_MAX_LENGTH = 254
    private val EMAIL_PATTERN = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun validateEmail(email: String): EmailError? {
        val trimmed = email.trim()
        return when {
            trimmed.length > EMAIL_MAX_LENGTH -> EmailError.TOO_LONG
            !EMAIL_PATTERN.matches(trimmed) -> EmailError.INVALID
            else -> null
        }
    }

    fun validatePassword(password: String): PasswordError? = when {
        password.length < PASSWORD_MIN_LENGTH -> PasswordError.TOO_SHORT
        password.length > PASSWORD_MAX_LENGTH -> PasswordError.TOO_LONG
        else -> null
    }
}
