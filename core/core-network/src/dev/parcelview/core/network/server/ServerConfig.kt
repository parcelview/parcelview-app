package dev.parcelview.core.network.server

import dev.parcelview.core.common.result.Result
import io.ktor.http.URLProtocol
import io.ktor.http.Url

/**
 * The ParcelView backend the app talks to: the cloud service, or a server the user hosts
 * themselves. Selected at runtime (see [ServerConfigRepository]); nothing may hardcode a base URL.
 */
sealed interface ServerConfig {
    /** Base of every API route, without a trailing slash, e.g. `https://parcelview.dev/api`. */
    val apiBaseUrl: String

    /** Short label for the UI, e.g. `parcelview.dev`. */
    val displayName: String

    data object Cloud : ServerConfig {
        override val apiBaseUrl = "https://parcelview.dev/api"
        override val displayName = "parcelview.dev"
    }

    /**
     * A self-hosted server. Only created through [parse], so [baseUrl] is always normalized.
     *
     * @property baseUrl the server root the user entered, normalized: lowercase scheme and host,
     *   no trailing slash, no `/api` suffix (the backend always serves its API under `/api`).
     */
    @ConsistentCopyVisibility
    data class SelfHosted internal constructor(val baseUrl: String) : ServerConfig {
        override val apiBaseUrl: String get() = "$baseUrl$API_CONTEXT_PATH"
        override val displayName: String get() = baseUrl.substringAfter("://")

        /** Plain `http://`; only allowed for local-network hosts. The UI should warn about it. */
        val isCleartext: Boolean get() = baseUrl.startsWith("http://")

        companion object {
            /**
             * Normalizes what the user typed into a server root. Accepts a missing scheme
             * (defaults to `https://`), trailing slashes, a pasted `/api` suffix, a port and a
             * reverse-proxy subpath. Plain `http://` is only accepted for local-network hosts
             * (localhost, private IPv4 ranges, `.local`, single-label names), for development and
             * home servers. This doesn't check that a server answers: see [ServerProbe].
             */
            fun parse(input: String): Result<SelfHosted, ServerUrlError> {
                val trimmed = input.trim()
                if (trimmed.isEmpty()) return Result.Failure(ServerUrlError.BLANK)

                val withScheme = if ("://" in trimmed) trimmed else "https://$trimmed"
                val url = runCatching { Url(withScheme) }.getOrNull()
                    ?: return Result.Failure(ServerUrlError.INVALID)

                val scheme = withScheme.substringBefore("://").lowercase()
                val host = url.host.lowercase()
                val valid = scheme in setOf("http", "https") &&
                    withScheme.substringAfter("://").substringBefore('/').isNotEmpty() &&
                    HOST_PATTERN.matches(host) &&
                    url.user == null &&
                    url.encodedQuery.isEmpty() && '?' !in withScheme &&
                    url.encodedFragment.isEmpty() && '#' !in withScheme
                if (!valid) return Result.Failure(ServerUrlError.INVALID)

                if (scheme == "http" && !isLocalNetworkHost(host)) {
                    return Result.Failure(ServerUrlError.INSECURE)
                }

                val defaultPort = if (scheme == "https") URLProtocol.HTTPS.defaultPort else URLProtocol.HTTP.defaultPort
                val port = if (url.port == defaultPort) "" else ":${url.port}"
                val path = url.encodedPath.trimEnd('/').removeSuffix(API_CONTEXT_PATH).trimEnd('/')
                return Result.Success(SelfHosted("$scheme://$host$port$path"))
            }

            private fun isLocalNetworkHost(host: String): Boolean {
                if (host == "localhost" || host.endsWith(".local") || '.' !in host) return true
                val octets = host.split('.').map { it.toIntOrNull() ?: return false }
                if (octets.size != 4) return false
                val (a, b) = octets
                return a == 10 || a == 127 || (a == 192 && b == 168) || (a == 172 && b in 16..31)
            }

            private const val API_CONTEXT_PATH = "/api"
            private val HOST_PATTERN = Regex("^[a-z0-9]([a-z0-9-]*[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)*$")
        }
    }
}
