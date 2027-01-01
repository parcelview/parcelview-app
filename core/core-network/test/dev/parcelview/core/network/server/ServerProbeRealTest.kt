package dev.parcelview.core.network.server

import dev.parcelview.core.common.result.Result
import dev.parcelview.core.network.client.HttpClientFactory
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ServerProbeRealTest {

    private val server = (ServerConfig.SelfHosted.parse("https://parcels.example.com") as Result.Success).data
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    private fun probe(engine: MockEngine) = ServerProbeReal(HttpClientFactory.create(emptyList(), engine))

    @Test
    fun parcelViewStatusSucceeds() = runTest {
        val engine = MockEngine { request ->
            assertEquals("https://parcels.example.com/api/v1/status", request.url.toString())
            respond("""{"status":"UP","components":{"db":"UP"},"info":{}}""", headers = jsonHeaders)
        }
        assertEquals(Result.Success(Unit), probe(engine).check(server))
    }

    @Test
    fun otherJsonIsNotParcelView() = runTest {
        val engine = MockEngine { respond("""{"hello":"world"}""", headers = jsonHeaders) }
        assertEquals(Result.Failure(ServerProbeError.NOT_PARCELVIEW), probe(engine).check(server))
    }

    @Test
    fun notFoundIsNotParcelView() = runTest {
        val engine = MockEngine { respondError(HttpStatusCode.NotFound) }
        assertEquals(Result.Failure(ServerProbeError.NOT_PARCELVIEW), probe(engine).check(server))
    }

    @Test
    fun connectionFailureIsUnreachable() = runTest {
        val engine = MockEngine { throw IllegalStateException("connection refused") }
        assertEquals(Result.Failure(ServerProbeError.UNREACHABLE), probe(engine).check(server))
    }
}
