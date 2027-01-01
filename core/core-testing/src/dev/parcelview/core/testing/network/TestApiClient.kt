package dev.parcelview.core.testing.network

import dev.parcelview.core.network.api.ApiClient
import dev.parcelview.core.network.client.HttpClientContributor
import dev.parcelview.core.network.client.HttpClientFactory
import dev.parcelview.core.network.server.ServerConfigRepository
import io.ktor.client.engine.mock.MockEngine

/**
 * An [ApiClient] with the app's real client configuration (JSON, error handling) over a Ktor
 * [MockEngine], for testing remote data sources.
 */
fun testApiClient(
    engine: MockEngine,
    serverConfig: ServerConfigRepository = ServerConfigRepositoryFake(),
    contributors: List<HttpClientContributor> = emptyList(),
): ApiClient = ApiClient(HttpClientFactory.create(contributors, engine), serverConfig)
