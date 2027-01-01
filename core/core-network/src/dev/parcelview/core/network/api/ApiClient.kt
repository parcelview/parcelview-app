package dev.parcelview.core.network.api

import dev.parcelview.core.common.error.DataError
import dev.parcelview.core.common.result.Result
import dev.parcelview.core.network.auth.AuthTokenProvider
import dev.parcelview.core.network.client.ApiRouteTemplate
import dev.parcelview.core.network.server.ServerConfig
import dev.parcelview.core.network.server.ServerConfigRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.auth.AuthCircuitBreaker
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.parameter
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.util.reflect.TypeInfo
import io.ktor.util.reflect.typeInfo
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable

/**
 * Typed calls to the selected server's API. Every call:
 * - resolves [ApiRoute] against the current [ServerConfig] at send time,
 * - records the route template ([ApiRouteTemplate]),
 * - returns [Result] instead of throwing: [DataError.Network.Http] carries the API error `code`.
 *
 * Calls are authenticated by default (see [AuthTokenProvider]). Pass `authenticated = false` for
 * public endpoints such as sign-in and refresh: no token is attached and a 401 is returned as is,
 * never answered with a refresh.
 *
 * Use `Unit` as the response type for endpoints with no body (204).
 */
class ApiClient(
    @PublishedApi internal val httpClient: HttpClient,
    @PublishedApi internal val serverConfig: ServerConfigRepository,
) {

    suspend inline fun <reified T> get(
        route: ApiRoute,
        query: Map<String, String> = emptyMap(),
        authenticated: Boolean = true,
    ): Result<T, DataError.Network> = execute(HttpMethod.Get, route, authenticated, typeInfo<T>()) {
        query.forEach { [name, value] -> parameter(name, value) }
    }

    suspend inline fun <reified B, reified T> post(
        route: ApiRoute,
        body: B,
        authenticated: Boolean = true,
    ): Result<T, DataError.Network> = execute(HttpMethod.Post, route, authenticated, typeInfo<T>()) {
        jsonBody(body, typeInfo<B>())
    }

    suspend inline fun <reified B, reified T> patch(
        route: ApiRoute,
        body: B,
        authenticated: Boolean = true,
    ): Result<T, DataError.Network> = execute(HttpMethod.Patch, route, authenticated, typeInfo<T>()) {
        jsonBody(body, typeInfo<B>())
    }

    suspend inline fun <reified T> delete(
        route: ApiRoute,
        authenticated: Boolean = true,
    ): Result<T, DataError.Network> = execute(HttpMethod.Delete, route, authenticated, typeInfo<T>()) {}

    @PublishedApi
    internal fun HttpRequestBuilder.jsonBody(body: Any?, type: TypeInfo) {
        contentType(ContentType.Application.Json)
        setBody(body, type)
    }

    @PublishedApi
    internal suspend fun <T> execute(
        method: HttpMethod,
        route: ApiRoute,
        authenticated: Boolean,
        responseType: TypeInfo,
        configure: HttpRequestBuilder.() -> Unit,
    ): Result<T, DataError.Network> {
        val response = try {
            httpClient.request {
                this.method = method
                url(serverConfig.serverConfig.value.apiBaseUrl + route.path)
                attributes.put(ApiRouteTemplate, route.template)
                if (!authenticated) attributes.put(AuthCircuitBreaker, Unit)
                configure()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: HttpRequestTimeoutException) {
            return Result.Failure(DataError.Network.Timeout)
        } catch (_: Exception) {
            return Result.Failure(DataError.Network.Unreachable)
        }
        return if (response.status.isSuccess()) response.decode(responseType) else Result.Failure(response.toHttpError())
    }

    private suspend fun <T> HttpResponse.decode(type: TypeInfo): Result<T, DataError.Network> = try {
        @Suppress("UNCHECKED_CAST")
        val data = if (type.type == Unit::class) Unit as T else body<T>(type)
        Result.Success(data)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        Result.Failure(DataError.Network.Serialization)
    }

    private suspend fun HttpResponse.toHttpError(): DataError.Network.Http {
        val code = try {
            body<ApiErrorDto>().code
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        return DataError.Network.Http(status.value, code)
    }

    /** The backend's error envelope. Only `code` is used: `message` is not a stable contract. */
    @Serializable
    private data class ApiErrorDto(val code: String)
}
