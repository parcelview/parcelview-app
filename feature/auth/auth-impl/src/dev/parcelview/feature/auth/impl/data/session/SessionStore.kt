package dev.parcelview.feature.auth.impl.data.session

import dev.parcelview.core.network.auth.AuthTokens
import dev.parcelview.core.network.server.ServerConfigRepository
import dev.parcelview.feature.auth.impl.data.local.SessionLocalDataSource
import dev.parcelview.feature.auth.impl.data.local.StoredSession
import dev.parcelview.feature.auth.session.SessionState
import dev.parcelview.feature.auth.session.User
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Single owner of the session: its tokens (in memory and in [SessionLocalDataSource]) and the
 * [SessionState] derived from them. No network access, so the HTTP client can depend on it
 * (through `AuthTokenProvider`) without a dependency cycle.
 *
 * - At start it restores the stored session, keeping it only if it belongs to the selected server.
 * - If the selected server changes to one the session doesn't belong to, the session ends: tokens
 *   are never sent to a server that didn't issue them.
 * - While signing in, tokens exist before the user is known ([begin], then [complete]); that
 *   pending session isn't persisted and the state stays SignedOut.
 */
class SessionStore(
    private val local: SessionLocalDataSource,
    private val serverConfig: ServerConfigRepository,
    scope: CoroutineScope,
) {
    private data class Active(val apiBaseUrl: String, val tokens: AuthTokens, val user: User?)

    private val mutex = Mutex()
    private var active: Active? = null

    private val _state = MutableStateFlow<SessionState>(SessionState.Restoring)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    init {
        scope.launch {
            restore()
            serverConfig.serverConfig.collect { server ->
                mutex.withLock {
                    if (active != null && active?.apiBaseUrl != server.apiBaseUrl) clearLocked()
                }
            }
        }
    }

    suspend fun awaitRestored() {
        state.first { it != SessionState.Restoring }
    }

    /** The session's tokens, or `null` when signed out. Waits for the restore at startup. */
    suspend fun tokens(): AuthTokens? {
        awaitRestored()
        return mutex.withLock { active?.tokens }
    }

    /** Holds [tokens] from a fresh sign-in until [complete] supplies the user. */
    suspend fun begin(tokens: AuthTokens) = mutex.withLock {
        active = Active(serverConfig.serverConfig.value.apiBaseUrl, tokens, user = null)
    }

    /** Finishes a sign-in started with [begin]: persists the session and signs the user in. */
    suspend fun complete(user: User) = mutex.withLock {
        val current = active ?: return@withLock
        setLocked(current.copy(user = user))
    }

    /**
     * Replaces [expected] with [new] after a refresh. Returns false, changing nothing, if the
     * session changed meanwhile (ended, or already replaced).
     */
    suspend fun replaceTokens(expected: AuthTokens, new: AuthTokens): Boolean = mutex.withLock {
        val current = active
        if (current == null || current.tokens != expected) return@withLock false
        setLocked(current.copy(tokens = new))
        true
    }

    suspend fun updateUser(user: User) = mutex.withLock {
        val current = active ?: return@withLock
        if (current.user != null) setLocked(current.copy(user = user))
    }

    /** Ends the session on this device. Returns the tokens it held, e.g. to revoke them remotely. */
    suspend fun end(): AuthTokens? = mutex.withLock { clearLocked() }

    private suspend fun restore() = mutex.withLock {
        val stored = local.load()
        when {
            stored == null -> _state.value = SessionState.SignedOut
            stored.apiBaseUrl != serverConfig.serverConfig.value.apiBaseUrl -> clearLocked()
            else -> {
                active = Active(stored.apiBaseUrl, stored.tokens, stored.user)
                _state.value = SessionState.SignedIn(stored.user)
            }
        }
    }

    private suspend fun setLocked(session: Active) {
        active = session
        val user = session.user ?: return
        local.save(StoredSession(session.apiBaseUrl, session.tokens, user))
        _state.value = SessionState.SignedIn(user)
    }

    private suspend fun clearLocked(): AuthTokens? {
        val tokens = active?.tokens
        active = null
        local.clear()
        _state.value = SessionState.SignedOut
        return tokens
    }
}
