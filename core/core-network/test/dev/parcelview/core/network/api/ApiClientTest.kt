package dev.parcelview.core.network.api

import dev.parcelview.core.common.error.DataError
import dev.parcelview.core.common.result.Result
import dev.parcelview.core.network.client.ApiRouteTemplate
import dev.parcelview.core.network.client.HttpClientContributor
import dev.parcelview.core.network.client.HttpClientFactory
import dev.parcelview.core.network.server.ServerConfig
import dev.parcelview.core.testing.network.ServerConfigRepositoryFake
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpClientPlugin
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.content.TextContent
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable

@Serializable
private data class ThingDto(val id: String, val name: String? = null)

class ApiClientTest {

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
    private val servers = ServerConfigRepositoryFake()
    private val requests = mutableListOf<HttpRequestData>()
    private val templates = mutableListOf<String?>()

    private fun client(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData): ApiClient {
        val engine = MockEngine { request ->
            requests += request
            handler(request)
        }
        val recordTemplate = HttpClientContributor {
            install(createClientPlugin("RecordTemplate") {
                onRequest { request, _ -> templates += request.attributes.getOrNull(ApiRouteTemplate) }
            })
        }
        return ApiClient(HttpClientFactory.create(listOf(recordTemplate), engine), servers)
    }

    @Test
    fun resolvesRouteAgainstCurrentServerAndEncodesParams() = runTest {
        val api = client { respond("""{"id":"1"}""", headers = jsonHeaders) }
        api.get<ThingDto>(ApiRoute("/v1/tracking/{courier}/{trackingNumber}", "courier" to "ups", "trackingNumber" to "1Z 9/9"))
        assertEquals("https://parcelview.dev/api/v1/tracking/ups/1Z%209%2F9", requests.single().url.toString())
    }

    @Test
    fun followsServerSwitchWithoutNewClient() = runTest {
        val api = client { respond("""{"id":"1"}""", headers = jsonHeaders) }
        servers.select((ServerConfig.SelfHosted.parse("https://parcels.example.com") as Result.Success).data)
        api.get<ThingDto>(ApiRoute("/v1/me"))
        assertEquals("https://parcels.example.com/api/v1/me", requests.single().url.toString())
    }

    @Test
    fun recordsRouteTemplateNotRealPath() = runTest {
        val api = client { respond("""{"id":"1"}""", headers = jsonHeaders) }
        api.get<ThingDto>(ApiRoute("/v1/parcels/{id}", "id" to "secret-id"))
        assertEquals(listOf<String?>("/v1/parcels/{id}"), templates)
    }

    @Test
    fun addsQueryParameters() = runTest {
        val api = client { respond("""{"id":"1"}""", headers = jsonHeaders) }
        api.get<ThingDto>(ApiRoute("/v1/couriers/detect"), query = mapOf("trackingNumber" to "ABC"))
        assertEquals("ABC", requests.single().url.parameters["trackingNumber"])
    }

    @Test
    fun decodesSuccessBodyIgnoringUnknownFields() = runTest {
        val api = client { respond("""{"id":"1","name":"box","extra":true}""", headers = jsonHeaders) }
        assertEquals(Result.Success(ThingDto("1", "box")), api.get<ThingDto>(ApiRoute("/v1/things/1")))
    }

    @Test
    fun postsJsonBody() = runTest {
        val api = client { respond("""{"id":"1"}""", HttpStatusCode.Created, jsonHeaders) }
        api.post<ThingDto, ThingDto>(ApiRoute("/v1/things"), ThingDto("1"))
        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("""{"id":"1"}""", (request.body as TextContent).text)
    }

    @Test
    fun noContentDecodesAsUnit() = runTest {
        val api = client { respond("", HttpStatusCode.NoContent) }
        assertEquals(Result.Success(Unit), api.delete<Unit>(ApiRoute("/v1/things/1")))
    }

    @Test
    fun errorEnvelopeCodeIsKept() = runTest {
        val api = client {
            respond(
                """{"code":"INVALID_CREDENTIALS","message":"Wrong","timestamp":"2027-01-01T00:00:00Z"}""",
                HttpStatusCode.Unauthorized,
                jsonHeaders,
            )
        }
        assertEquals(
            Result.Failure(DataError.Network.Http(401, "INVALID_CREDENTIALS")),
            api.get<ThingDto>(ApiRoute("/v1/me"), authenticated = false),
        )
    }

    @Test
    fun nonParcelViewErrorHasNoCode() = runTest {
        val api = client { respond("<html>Bad gateway</html>", HttpStatusCode.BadGateway) }
        assertEquals(Result.Failure(DataError.Network.Http(502, null)), api.get<ThingDto>(ApiRoute("/v1/me")))
    }

    @Test
    fun malformedSuccessBodyIsSerializationError() = runTest {
        val api = client { respond("""{"unexpected":1}""", headers = jsonHeaders) }
        assertEquals(Result.Failure(DataError.Network.Serialization), api.get<ThingDto>(ApiRoute("/v1/me")))
    }

    @Test
    fun sendFailureIsUnreachable() = runTest {
        val api = client { throw IllegalStateException("no route to host") }
        assertEquals(Result.Failure(DataError.Network.Unreachable), api.get<ThingDto>(ApiRoute("/v1/me")))
    }
}
