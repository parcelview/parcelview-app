package dev.parcelview.core.network.server

import dev.parcelview.core.common.result.EmptyResult
import dev.parcelview.core.common.result.Result
import dev.parcelview.core.network.client.ApiRouteTemplate
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.auth.AuthCircuitBreaker
import io.ktor.client.request.get
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable

/**
 * Calls the public `GET /v1/status` of the candidate server. Sent with [AuthCircuitBreaker], so
 * no bearer token ever goes to a server that isn't the selected one.
 */
internal class ServerProbeReal(private val httpClient: HttpClient) : ServerProbe {

    override suspend fun check(server: ServerConfig): EmptyResult<ServerProbeError> {
        val response = try {
            httpClient.get("${server.apiBaseUrl}$STATUS_PATH") {
                attributes.put(AuthCircuitBreaker, Unit)
                attributes.put(ApiRouteTemplate, STATUS_PATH)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return Result.Failure(ServerProbeError.UNREACHABLE)
        }
        if (!response.status.isSuccess()) return Result.Failure(ServerProbeError.NOT_PARCELVIEW)
        return try {
            response.body<StatusDto>()
            Result.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.Failure(ServerProbeError.NOT_PARCELVIEW)
        }
    }

    /** The parts of the backend's `StatusResponse` that identify it as ParcelView. */
    @Serializable
    private data class StatusDto(val status: String, val components: Map<String, String>)

    private companion object {
        const val STATUS_PATH = "/v1/status"
    }
}
