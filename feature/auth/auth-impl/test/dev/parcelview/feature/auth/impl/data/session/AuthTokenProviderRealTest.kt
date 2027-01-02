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
import dev.parcelview.feature.auth.impl.fake.AuthRemoteDataSourceFake.Companion.TOKENS_2
import dev.parcelview.feature.auth.impl.fake.AuthRemoteDataSourceFake.Companion.USER
import dev.parcelview.feature.auth.session.SessionState
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AuthTokenProviderRealTest {

    private val local = SessionLocalDataSourceReal(SecureStoreFake())
    private val remote = AuthRemoteDataSourceFake()
    private lateinit var store: SessionStore

    private suspend fun TestScope.signedInProvider(): AuthTokenProviderReal {
        local.save(StoredSession(ServerConfig.Cloud.apiBaseUrl, TOKENS_1, USER))
        store = SessionStore(local, ServerConfigRepositoryFake(), backgroundScope)
        runCurrent()
        return AuthTokenProviderReal(store, lazyOf(remote))
    }

    @Test
    fun refreshRotatesAndPersistsTokens() = runTest {
        val provider = signedInProvider()
        assertEquals(TOKENS_2, provider.refreshTokens(TOKENS_1.accessToken))
        assertEquals(TOKENS_2, provider.currentTokens())
        assertEquals(TOKENS_2, local.load()?.tokens)
        assertEquals(listOf("refresh refresh-1"), remote.calls)
    }

    @Test
    fun staleRejectedTokenReturnsCurrentWithoutRefreshing() = runTest {
        val provider = signedInProvider()
        assertEquals(TOKENS_1, provider.refreshTokens("some-older-token"))
        assertEquals(emptyList(), remote.calls)
    }

    @Test
    fun concurrentRefreshesHitTheServerOnce() = runTest {
        val provider = signedInProvider()
        val results = List(5) { async { provider.refreshTokens(TOKENS_1.accessToken) } }.awaitAll()
        assertEquals(List(5) { TOKENS_2 }, results)
        assertEquals(listOf("refresh refresh-1"), remote.calls)
    }

    @Test
    fun rejectedRefreshTokenEndsTheSession() = runTest {
        val provider = signedInProvider()
        remote.refreshResult = Result.Failure(DataError.Network.Http(401, "INVALID_REFRESH_TOKEN"))
        assertNull(provider.refreshTokens(TOKENS_1.accessToken))
        assertEquals(SessionState.SignedOut, store.state.value)
        assertNull(local.load())
    }

    @Test
    fun networkFailureKeepsTheSession() = runTest {
        val provider = signedInProvider()
        remote.refreshResult = Result.Failure(DataError.Network.Unreachable)
        assertNull(provider.refreshTokens(TOKENS_1.accessToken))
        assertEquals(SessionState.SignedIn(USER), store.state.value)
        assertEquals(TOKENS_1, provider.currentTokens())
    }

    @Test
    fun signedOutHasNoTokensAndNeverRefreshes() = runTest {
        store = SessionStore(local, ServerConfigRepositoryFake(), backgroundScope)
        runCurrent()
        val provider = AuthTokenProviderReal(store, lazyOf(remote))
        assertNull(provider.currentTokens())
        assertNull(provider.refreshTokens("anything"))
        assertEquals(emptyList(), remote.calls)
    }
}
