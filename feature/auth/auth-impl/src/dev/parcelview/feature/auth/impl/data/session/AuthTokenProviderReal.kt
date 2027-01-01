package dev.parcelview.feature.auth.impl.data.session

import dev.parcelview.core.common.error.DataError
import dev.parcelview.core.common.result.Result
import dev.parcelview.core.network.auth.AuthTokenProvider
import dev.parcelview.core.network.auth.AuthTokens
import dev.parcelview.feature.auth.impl.data.remote.AuthRemoteDataSource
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Gives `core-network` the session's tokens and refreshes them on 401.
 *
 * - One refresh at a time; a caller whose rejected token was already replaced gets the new tokens
 *   without another refresh. Refresh tokens rotate, and reusing one revokes the whole session.
 * - A refresh the server rejects (401) ends the session. A network failure keeps it: an offline
 *   user is never signed out.
 *
 * [remote] is lazy because the HTTP client depends on this provider and the remote data source
 * depends on the HTTP client.
 */
class AuthTokenProviderReal(
    private val store: SessionStore,
    private val remote: Lazy<AuthRemoteDataSource>,
) : AuthTokenProvider {

    private val refreshMutex = Mutex()

    override suspend fun currentTokens(): AuthTokens? = store.tokens()

    override suspend fun refreshTokens(rejectedAccessToken: String?): AuthTokens? = refreshMutex.withLock {
        val current = store.tokens() ?: return@withLock null
        if (current.accessToken != rejectedAccessToken) return@withLock current

        when (val result = remote.value.refresh(current.refreshToken)) {
            is Result.Success -> if (store.replaceTokens(current, result.data)) result.data else store.tokens()
            is Result.Failure -> {
                if (result.error.isRejectedRefreshToken()) store.end()
                null
            }
        }
    }

    private fun DataError.Network.isRejectedRefreshToken() =
        this is DataError.Network.Http && (status == 401 || code == INVALID_REFRESH_TOKEN)

    private companion object {
        const val INVALID_REFRESH_TOKEN = "INVALID_REFRESH_TOKEN"
    }
}
