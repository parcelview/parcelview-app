package dev.parcelview.feature.auth.impl.data.session

import dev.parcelview.core.common.error.DataError
import dev.parcelview.core.common.result.Result
import dev.parcelview.feature.auth.impl.data.remote.AuthRemoteDataSource
import dev.parcelview.feature.auth.session.SessionRepository
import dev.parcelview.feature.auth.session.SessionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * The public face of [SessionStore]. After restoring a session it refreshes the user from
 * `GET /v1/me` in the background; the app is already showing the signed-in screens from the
 * stored user, so this works offline. A 401 there (the account was deleted, or the refresh token
 * was rejected) ends the session.
 *
 * [scope] outlives any screen, so the server-side logout completes after the UI has moved on.
 */
class SessionRepositoryReal(
    private val store: SessionStore,
    private val remote: AuthRemoteDataSource,
    private val scope: CoroutineScope,
) : SessionRepository {

    override val session: StateFlow<SessionState> = store.state

    init {
        scope.launch {
            store.awaitRestored()
            if (store.state.value is SessionState.SignedIn) refreshUser()
        }
    }

    override suspend fun signOut() {
        val tokens = store.end() ?: return
        scope.launch { remote.logout(tokens.refreshToken) }
    }

    private suspend fun refreshUser() {
        when (val result = remote.fetchCurrentUser()) {
            is Result.Success -> store.updateUser(result.data)
            is Result.Failure -> if ((result.error as? DataError.Network.Http)?.status == 401) store.end()
        }
    }
}
