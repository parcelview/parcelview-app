package dev.parcelview.core.network.auth

import dev.parcelview.core.network.client.HttpClientContributor
import dev.parcelview.core.network.server.ServerConfigRepository
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.http.HttpHeaders

/**
 * Adds the session's bearer token to requests for the selected server and refreshes it on 401,
 * through Ktor's `Auth` plugin.
 *
 * - Tokens are only sent to URLs under the selected server's API base, so a token never leaks to
 *   another host (Ktor also ignores 401s from a host other than the one requested).
 * - `cacheTokens = false`: [AuthTokenProvider] is the single source of truth, so signing out needs
 *   no Ktor cache clearing.
 * - Ktor serializes refreshes; [AuthTokenProvider.refreshTokens] gets the rejected token so it can
 *   skip a refresh another request already did.
 * - Requests marked with `AuthCircuitBreaker` (unauthenticated calls) are skipped entirely.
 */
internal class BearerAuthContributor(
    private val tokenProvider: AuthTokenProvider,
    private val serverConfig: ServerConfigRepository,
) : HttpClientContributor {

    override fun HttpClientConfig<*>.contribute() {
        install(Auth) {
            bearer {
                cacheTokens = false
                loadTokens { tokenProvider.currentTokens()?.toBearerTokens() }
                refreshTokens {
                    val rejected = response.call.request.headers[HttpHeaders.Authorization]?.removePrefix(BEARER_PREFIX)
                    tokenProvider.refreshTokens(rejected)?.toBearerTokens()
                }
                sendWithoutRequest { request ->
                    request.url.buildString().startsWith(serverConfig.serverConfig.value.apiBaseUrl + "/")
                }
            }
        }
    }

    private fun AuthTokens.toBearerTokens() = BearerTokens(accessToken, refreshToken)

    private companion object {
        const val BEARER_PREFIX = "Bearer "
    }
}
