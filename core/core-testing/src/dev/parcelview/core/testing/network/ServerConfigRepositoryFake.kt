package dev.parcelview.core.testing.network

import dev.parcelview.core.network.server.ServerConfig
import dev.parcelview.core.network.server.ServerConfigRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** In-memory [ServerConfigRepository], starting at [initial]. */
class ServerConfigRepositoryFake(initial: ServerConfig = ServerConfig.Cloud) : ServerConfigRepository {
    private val _serverConfig = MutableStateFlow(initial)
    override val serverConfig: StateFlow<ServerConfig> = _serverConfig.asStateFlow()

    override fun select(server: ServerConfig) {
        _serverConfig.value = server
    }
}
