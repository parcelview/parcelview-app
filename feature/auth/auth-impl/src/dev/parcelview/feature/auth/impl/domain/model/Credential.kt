package dev.parcelview.feature.auth.impl.domain.model

/**
 * Proof of identity a sign-in method produces. Every method ends in one `AuthRepository.signIn`
 * call, so a new method (Apple, Google, a self-hoster's OIDC provider) is a new subtype plus its
 * backend exchange; the session and the rest of the app don't change.
 */
sealed interface Credential {
    data class Password(val email: String, val password: String) : Credential {
        override fun toString(): String = "Password(email=$email, password=***)"
    }
}
