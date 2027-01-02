package dev.parcelview.core.network.client

import io.ktor.client.HttpClientConfig

/**
 * Extends the single shared `HttpClient` without `core-network` knowing the contributor, e.g. a
 * telemetry module that records request timings. Register an implementation in Koin (any module);
 * the client applies every registered contributor when it's built.
 *
 * The client is built once, so a contributor that depends on a user choice (like telemetry
 * opt-in) must check it on each request, not when contributing.
 *
 * Whatever a contributor records or sends must stay anonymous: use [ApiRouteTemplate] instead of
 * the request URL (which contains tracking numbers and ids), never read bodies, and drop
 * [SensitiveHeaders].
 */
fun interface HttpClientContributor {
    fun HttpClientConfig<*>.contribute()
}
