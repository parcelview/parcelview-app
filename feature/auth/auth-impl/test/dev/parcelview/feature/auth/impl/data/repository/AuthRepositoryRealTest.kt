package dev.parcelview.feature.auth.impl.data.repository

import dev.parcelview.core.common.error.DataError
import dev.parcelview.core.common.result.Result
import dev.parcelview.core.testing.network.ServerConfigRepositoryFake
import dev.parcelview.core.testing.storage.SecureStoreFake
import dev.parcelview.feature.auth.impl.data.local.SessionLocalDataSourceReal
import dev.parcelview.feature.auth.impl.data.session.SessionStore
import dev.parcelview.feature.auth.impl.domain.error.AuthError
import dev.parcelview.feature.auth.impl.domain.model.Credential
import dev.parcelview.feature.auth.impl.fake.AuthRemoteDataSourceFake
import dev.parcelview.feature.auth.impl.fake.AuthRemoteDataSourceFake.Companion.USER
import dev.parcelview.feature.auth.session.SessionState
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AuthRepositoryRealTest {

    private val remote = AuthRemoteDataSourceFake()
    private lateinit var store: SessionStore

    private fun TestScope.repository(): AuthRepositoryReal {
        store = SessionStore(SessionLocalDataSourceReal(SecureStoreFake()), ServerConfigRepositoryFake(), backgroundScope)
        runCurrent()
        return AuthRepositoryReal(remote, store)
    }

    @Test
    fun passwordSignInLoadsUserThenSignsIn() = runTest {
        val result = repository().signIn(Credential.Password("  me@example.com ", "correct horse battery"))
        assertEquals(Result.Success(Unit), result)
        assertEquals(SessionState.SignedIn(USER), store.state.value)
        assertEquals(listOf("login me@example.com", "me"), remote.calls)
    }

    @Test
    fun invalidCredentialsMapByCode() = runTest {
        remote.loginResult = Result.Failure(DataError.Network.Http(401, "INVALID_CREDENTIALS"))
        val result = repository().signIn(Credential.Password("me@example.com", "wrong password!"))
        assertEquals(Result.Failure(AuthError.INVALID_CREDENTIALS), result)
        assertEquals(SessionState.SignedOut, store.state.value)
    }

    @Test
    fun failingToLoadUserDiscardsTheNewSession() = runTest {
        remote.userResult = Result.Failure(DataError.Network.Unreachable)
        val result = repository().signIn(Credential.Password("me@example.com", "correct horse battery"))
        assertEquals(Result.Failure(AuthError.UNREACHABLE), result)
        assertEquals(SessionState.SignedOut, store.state.value)
        assertNull(store.tokens())
    }

    @Test
    fun createAccountSignsIn() = runTest {
        assertEquals(Result.Success(Unit), repository().createAccount("new@example.com", "correct horse battery"))
        assertEquals(SessionState.SignedIn(USER), store.state.value)
        assertEquals(listOf("register new@example.com", "me"), remote.calls)
    }

    @Test
    fun takenEmailMapsByCode() = runTest {
        remote.registerResult = Result.Failure(DataError.Network.Http(409, "EMAIL_ALREADY_REGISTERED"))
        assertEquals(
            Result.Failure(AuthError.EMAIL_ALREADY_REGISTERED),
            repository().createAccount("taken@example.com", "correct horse battery"),
        )
    }

    @Test
    fun errorMappingFallsBackByStatus() {
        assertEquals(AuthError.SERVER_ERROR, DataError.Network.Http(503, null).toAuthError())
        assertEquals(AuthError.UNKNOWN, DataError.Network.Http(418, "SOMETHING_NEW").toAuthError())
        assertEquals(AuthError.TIMEOUT, DataError.Network.Timeout.toAuthError())
    }
}
