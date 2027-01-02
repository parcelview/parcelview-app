package dev.parcelview.feature.auth.session

import kotlinx.coroutines.flow.StateFlow

/**
 * The current session. The app shell picks its root screen from [session]; features read the
 * user from it. Ending a session (sign-out, a rejected refresh token, account deletion) moves it
 * to [SessionState.SignedOut], and the app returns to sign-in on its own: nothing navigates.
 */
interface SessionRepository {
    val session: StateFlow<SessionState>

    /**
     * Ends the session on this device immediately, then revokes it on the server in the
     * background. Works offline: the local sign-out never waits for the network.
     */
    suspend fun signOut()
}
