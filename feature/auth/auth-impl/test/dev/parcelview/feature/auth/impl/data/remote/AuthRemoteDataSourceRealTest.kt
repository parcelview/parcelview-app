package dev.parcelview.feature.auth.impl.data.remote

import dev.parcelview.core.common.result.Result
import dev.parcelview.core.network.auth.AuthTokens
import dev.parcelview.core.testing.network.testApiClient
import dev.parcelview.feature.auth.session.User
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.content.TextContent
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Checks requests and responses against the backend contract (recorded shapes). */
class AuthRemoteDataSourceRealTest {

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
    private val requests = mutableListOf<HttpRequestData>()
    private val tokenJson = """{"accessToken":"a","refreshToken":"r","expiresIn":900,"tokenType":"Bearer"}"""

    private fun remote(status: HttpStatusCode = HttpStatusCode.OK, body: String = tokenJson) =
        AuthRemoteDataSourceReal(testApiClient(MockEngine { request ->
            requests += request
            respond(body, status, jsonHeaders)
        }))

    private val HttpRequestData.bodyText get() = (body as TextContent).text

    @Test
    fun loginPostsCredentials() = runTest {
        val result = remote().login("me@example.com", "pw")
        assertEquals(Result.Success(AuthTokens("a", "r")), result)
        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("https://parcelview.dev/api/v1/auth/login", request.url.toString())
        assertEquals("""{"email":"me@example.com","password":"pw"}""", request.bodyText)
    }

    @Test
    fun registerPostsCredentials() = runTest {
        remote(HttpStatusCode.Created).register("me@example.com", "pw")
        assertEquals("/api/v1/auth/register", requests.single().url.encodedPath)
    }

    @Test
    fun refreshAndLogoutSendRefreshToken() = runTest {
        remote().refresh("r1")
        remote(HttpStatusCode.NoContent, body = "").logout("r2")
        assertEquals(listOf("/api/v1/auth/refresh", "/api/v1/auth/logout"), requests.map { it.url.encodedPath })
        assertEquals(listOf("""{"refreshToken":"r1"}""", """{"refreshToken":"r2"}"""), requests.map { it.bodyText })
    }

    @Test
    fun fetchCurrentUserMapsMe() = runTest {
        val result = remote(body = """{"id":"u1","email":"me@example.com"}""").fetchCurrentUser()
        assertEquals(Result.Success(User("u1", "me@example.com")), result)
        assertEquals("/api/v1/me", requests.single().url.encodedPath)
    }

    @Test
    fun deleteCurrentUserDeletesMe() = runTest {
        assertEquals(Result.Success(Unit), remote(HttpStatusCode.NoContent, body = "").deleteCurrentUser())
        assertEquals(HttpMethod.Delete, requests.single().method)
    }
}
