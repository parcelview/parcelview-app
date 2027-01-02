package dev.parcelview.core.network.auth

import dev.parcelview.core.common.error.DataError
import dev.parcelview.core.common.result.Result
import dev.parcelview.core.network.api.ApiClient
import dev.parcelview.core.network.api.ApiRoute
import dev.parcelview.core.network.client.HttpClientFactory
import dev.parcelview.core.testing.network.ServerConfigRepositoryFake
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest

/** Minimal provider following the [AuthTokenProvider] contract, counting real refreshes. */
private class TestTokenProvider(var tokens: AuthTokens?, private val refreshSucceeds: Boolean = true) : AuthTokenProvider {
    var refreshCalls = 0
    private val mutex = Mutex()

    override suspend fun currentTokens(): AuthTokens? = tokens

    override suspend fun refreshTokens(rejectedAccessToken: String?): AuthTokens? = mutex.withLock {
        val current = tokens ?: return null
        if (current.accessToken != rejectedAccessToken) return current
        refreshCalls++
        delay(10)
        tokens = if (refreshSucceeds) AuthTokens("access-${refreshCalls + 1}", "refresh-${refreshCalls + 1}") else null
        tokens
    }
}

class BearerAuthTest {

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
    private val unauthorizedHeaders = headersOf(
        HttpHeaders.ContentType to listOf("application/json"),
        HttpHeaders.WWWAuthenticate to listOf("Bearer"),
    )
    private val servers = ServerConfigRepositoryFake()
    private val seenAuthHeaders = mutableListOf<String?>()

    /** Server accepting only [validToken]. */
    private fun api(provider: AuthTokenProvider, validToken: () -> String = { "access-2" }): Pair<ApiClient, io.ktor.client.HttpClient> {
        val engine = MockEngine { request ->
            val auth = request.headers[HttpHeaders.Authorization]
            seenAuthHeaders += auth
            if (auth == "Bearer ${validToken()}") {
                respond("""{"ok":true}""", headers = jsonHeaders)
            } else {
                respond("""{"code":"AUTH_REQUIRED","message":"","timestamp":""}""", HttpStatusCode.Unauthorized, unauthorizedHeaders)
            }
        }
        val http = HttpClientFactory.create(listOf(BearerAuthContributor(provider, servers)), engine)
        return ApiClient(http, servers) to http
    }

    @kotlinx.serialization.Serializable
    private data class Ok(val ok: Boolean)

    @Test
    fun attachesCurrentTokenToSelectedServer() = runTest {
        val (api) = api(TestTokenProvider(AuthTokens("access-2", "refresh-2")))
        assertEquals(Result.Success(Ok(true)), api.get<Ok>(ApiRoute("/v1/me")))
        assertEquals(listOf<String?>("Bearer access-2"), seenAuthHeaders)
    }

    @Test
    fun unauthenticatedCallsCarryNoTokenAndAreNotRefreshed() = runTest {
        val provider = TestTokenProvider(AuthTokens("access-1", "refresh-1"))
        val (api) = api(provider)
        val result = api.get<Ok>(ApiRoute("/v1/auth/login"), authenticated = false)
        assertEquals(Result.Failure(DataError.Network.Http(401, "AUTH_REQUIRED")), result)
        assertEquals(listOf<String?>(null), seenAuthHeaders)
        assertEquals(0, provider.refreshCalls)
    }

    @Test
    fun neverSendsTokenToAnotherHost() = runTest {
        val (_, http) = api(TestTokenProvider(AuthTokens("access-2", "refresh-2")))
        http.get("https://evil.example.com/api/v1/me")
        assertNull(seenAuthHeaders.first())
    }

    @Test
    fun refreshesOnceOnUnauthorizedAndRetries() = runTest {
        val provider = TestTokenProvider(AuthTokens("access-1", "refresh-1"))
        val (api) = api(provider)
        assertEquals(Result.Success(Ok(true)), api.get<Ok>(ApiRoute("/v1/me")))
        assertEquals(1, provider.refreshCalls)
        assertEquals(listOf<String?>("Bearer access-1", "Bearer access-2"), seenAuthHeaders)
    }

    @Test
    fun concurrentUnauthorizedRequestsShareOneRefresh() = runTest {
        val provider = TestTokenProvider(AuthTokens("access-1", "refresh-1"))
        val (api) = api(provider)
        val results = List(5) { async { api.get<Ok>(ApiRoute("/v1/parcels")) } }.awaitAll()
        assertTrue(results.all { it == Result.Success(Ok(true)) }, results.toString())
        assertEquals(1, provider.refreshCalls)
    }

    @Test
    fun failedRefreshReturnsUnauthorized() = runTest {
        val provider = TestTokenProvider(AuthTokens("access-1", "refresh-1"), refreshSucceeds = false)
        val (api) = api(provider)
        assertEquals(Result.Failure(DataError.Network.Http(401, "AUTH_REQUIRED")), api.get<Ok>(ApiRoute("/v1/me")))
    }

    @Test
    fun signedOutSendsNoToken() = runTest {
        val (api) = api(TestTokenProvider(tokens = null))
        api.get<Ok>(ApiRoute("/v1/me"))
        assertEquals(listOf<String?>(null), seenAuthHeaders)
    }
}
