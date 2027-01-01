package dev.parcelview.core.network.client

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json

/** Builds the one shared client. Tests pass a mock [engine]; the app uses the platform default. */
object HttpClientFactory {

    fun create(contributors: List<HttpClientContributor>, engine: HttpClientEngine? = null): HttpClient {
        val config: HttpClientConfig<*>.() -> Unit = {
            expectSuccess = false
            install(ContentNegotiation) { json(NetworkJson) }
            install(HttpTimeout) { requestTimeoutMillis = REQUEST_TIMEOUT_MILLIS }
            contributors.forEach { contributor -> with(contributor) { contribute() } }
        }
        return if (engine != null) HttpClient(engine, config) else HttpClient(config)
    }

    private const val REQUEST_TIMEOUT_MILLIS = 30_000L
}
