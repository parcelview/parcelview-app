package dev.parcelview.core.network.auth

/**
 * The seam between networking and the auth feature, which implements it. `core-network` attaches
 * [currentTokens] to requests for the selected server and calls [refreshTokens] when that server
 * answers 401. Whatever sign-in method produced the session (password, Apple, Google, OIDC), it
 * ends in ParcelView tokens, so this interface doesn't change when methods are added.
 */
interface AuthTokenProvider {
    /** Tokens for the selected server, or `null` when signed out. Called for every request. */
    suspend fun currentTokens(): AuthTokens?

    /**
     * The server rejected [rejectedAccessToken]. Return tokens to retry with, or `null` to give up
     * (the request then fails with 401).
     *
     * Implementations decide what a failure means: a rejected refresh token ends the session; a
     * network failure keeps it. Concurrent calls can happen; if [rejectedAccessToken] is no longer
     * current (another call already refreshed), return the current tokens without refreshing
     * again: refresh tokens rotate, and reusing one revokes the whole session.
     */
    suspend fun refreshTokens(rejectedAccessToken: String?): AuthTokens?
}
