package dev.parcelview.feature.auth.impl.data.session

import dev.parcelview.core.common.result.Result
import dev.parcelview.core.network.server.ServerConfig
import dev.parcelview.core.testing.network.ServerConfigRepositoryFake
import dev.parcelview.core.testing.storage.SecureStoreFake
import dev.parcelview.feature.auth.impl.data.local.SessionLocalDataSourceReal
import dev.parcelview.feature.auth.impl.data.local.StoredSession
import dev.parcelview.feature.auth.impl.fake.AuthRemoteDataSourceFake.Companion.TOKENS_1
import dev.parcelview.feature.auth.impl.fake.AuthRemoteDataSourceFake.Companion.TOKENS_2
import dev.parcelview.feature.auth.impl.fake.AuthRemoteDataSourceFake.Companion.USER
import dev.parcelview.feature.auth.session.SessionState
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SessionStoreTest {

    private val secureStore = SecureStoreFake()
    private val local = SessionLocalDataSourceReal(secureStore)
    private val servers = ServerConfigRepositoryFake()
    private val selfHosted = (ServerConfig.SelfHosted.parse("https://parcels.example.com") as Result.Success).data

    private fun TestScope.store(): SessionStore = SessionStore(local, servers, backgroundScope).also { runCurrent() }

    private suspend fun storeSession(apiBaseUrl: String = ServerConfig.Cloud.apiBaseUrl) =
        local.save(StoredSession(apiBaseUrl, TOKENS_1, USER))

    @Test
    fun noStoredSessionRestoresSignedOut() = runTest {
        assertEquals(SessionState.SignedOut, store().state.value)
    }

    @Test
    fun storedSessionForSelectedServerRestoresSignedIn() = runTest {
        storeSession()
        val store = store()
        assertEquals(SessionState.SignedIn(USER), store.state.value)
        assertEquals(TOKENS_1, store.tokens())
    }

    @Test
    fun storedSessionForAnotherServerIsDropped() = runTest {
        storeSession(apiBaseUrl = selfHosted.apiBaseUrl)
        val store = store()
        assertEquals(SessionState.SignedOut, store.state.value)
        assertNull(store.tokens())
        assertTrue(secureStore.values.isEmpty())
    }

    @Test
    fun switchingServerEndsTheSession() = runTest {
        storeSession()
        val store = store()
        servers.select(selfHosted)
        runCurrent()
        assertEquals(SessionState.SignedOut, store.state.value)
        assertNull(store.tokens())
    }

    @Test
    fun pendingSessionHasTokensButStaysSignedOutUntilComplete() = runTest {
        val store = store()
        store.begin(TOKENS_1)
        assertEquals(TOKENS_1, store.tokens())
        assertEquals(SessionState.SignedOut, store.state.value)
        assertTrue(secureStore.values.isEmpty())

        store.complete(USER)
        assertEquals(SessionState.SignedIn(USER), store.state.value)
        assertEquals(StoredSession(ServerConfig.Cloud.apiBaseUrl, TOKENS_1, USER), local.load())
    }

    @Test
    fun replaceTokensPersistsOnlyIfExpectedIsCurrent() = runTest {
        storeSession()
        val store = store()
        assertTrue(store.replaceTokens(TOKENS_1, TOKENS_2))
        assertEquals(TOKENS_2, local.load()?.tokens)
        assertFalse(store.replaceTokens(TOKENS_1, TOKENS_1))
        assertEquals(TOKENS_2, store.tokens())
    }

    @Test
    fun endClearsEverythingAndReturnsTokens() = runTest {
        storeSession()
        val store = store()
        assertEquals(TOKENS_1, store.end())
        assertEquals(SessionState.SignedOut, store.state.value)
        assertNull(local.load())
        assertNull(store.end())
    }

    @Test
    fun corruptStoredSessionIsDropped() = runTest {
        secureStore.values["auth.session"] = "{not json"
        assertEquals(SessionState.SignedOut, store().state.value)
        assertTrue(secureStore.values.isEmpty())
    }
}
