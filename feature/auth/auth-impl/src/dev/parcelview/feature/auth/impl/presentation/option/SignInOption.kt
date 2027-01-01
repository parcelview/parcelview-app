package dev.parcelview.feature.auth.impl.presentation.option

import androidx.compose.runtime.Composable
import dev.parcelview.feature.auth.impl.domain.model.Credential

/**
 * An additional sign-in method shown under the password form, e.g. "Continue with Apple" or a
 * self-hoster's OIDC provider. Each one renders its own button, runs its own flow and hands the
 * resulting [Credential] to [Content]'s `onCredential`; the sign-in screen does the rest.
 *
 * Bind implementations in Koin (`single<SignInOption>(named("apple")) { ... }`); the sign-in
 * screen shows every one registered. None exist yet: password is the only method.
 */
fun interface SignInOption {
    @Composable
    fun Content(enabled: Boolean, onCredential: (Credential) -> Unit)
}
