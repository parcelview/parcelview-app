package dev.parcelview.feature.auth.session

/** Whether someone is signed in. Says nothing about how they signed in (password, Apple, ...). */
sealed interface SessionState {
    /** Reading the stored session at startup; lasts only as long as local storage takes. */
    data object Restoring : SessionState

    data object SignedOut : SessionState

    data class SignedIn(val user: User) : SessionState
}
