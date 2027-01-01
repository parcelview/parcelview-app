package dev.parcelview.feature.auth.impl.data.session

import dev.parcelview.core.common.error.DataError
import dev.parcelview.core.common.result.Result
import dev.parcelview.core.network.server.ServerConfig
import dev.parcelview.core.testing.network.ServerConfigRepositoryFake
import dev.parcelview.core.testing.storage.SecureStoreFake
import dev.parcelview.feature.auth.impl.data.local.SessionLocalDataSourceReal
import dev.parcelview.feature.auth.impl.data.local.StoredSession
import dev.parcelview.feature.auth.impl.fake.AuthRemoteDataSourceFake
import dev.parcelview.feature.auth.impl.fake.AuthRemoteDataSourceFake.Companion.TOKENS_1
import dev.parcelview.feature.auth.impl.fake.AuthRemoteDataSourceFake.Companion.USER
import dev.parcelview.feature.auth.session.SessionState
import dev.parcelview.feature.auth.session.User
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SessionRepositoryRealTest {

    private val local = SessionLocalDataSourceReal(SecureStoreFake())
    private val remote = AuthRemoteDataSourceFake()

    private suspend fun TestScope.repository(signedIn: Boolean = true): SessionRepositoryReal {
        if (signedIn) local.save(StoredSession(ServerConfig.Cloud.apiBaseUrl, TOKENS_1, USER))
        val store = SessionStore(local, ServerConfigRepositoryFake(), backgroundScope)
        return SessionRepositoryReal(store, remote, backgroundScope)
    }

    @Test
    fun restoredSessionRefreshesUserInBackground() = runTest {
        val updated = User("user-1", "new@example.com")
        remote.userResult = Result.Success(updated)
        val repository = repository()
        runCurrent()
        assertEquals(SessionState.SignedIn(updated), repository.session.value)
    }

    @Test
    fun offlineRestoreKeepsStoredUser() = runTest {
        remote.userResult = Result.Failure(DataError.Network.Unreachable)
        val repository = repository()
        runCurrent()
        assertEquals(SessionState.SignedIn(USER), repository.session.value)
    }

    @Test
    fun unauthorizedUserRefreshEndsSession() = runTest {
        remote.userResult = Result.Failure(DataError.Network.Http(401, "AUTH_REQUIRED"))
        val repository = repository()
        runCurrent()
        assertEquals(SessionState.SignedOut, repository.session.value)
    }

    @Test
    fun signOutClearsLocallyThenRevokesOnServer() = runTest {
        val repository = repository()
        runCurrent()
        repository.signOut()
        assertEquals(SessionState.SignedOut, repository.session.value)
        runCurrent()
        assertEquals(listOf("me", "logout refresh-1"), remote.calls)
    }

    @Test
    fun signedOutRestoreDoesNotCallServer() = runTest {
        repository(signedIn = false)
        runCurrent()
        assertEquals(emptyList(), remote.calls)
    }
}
