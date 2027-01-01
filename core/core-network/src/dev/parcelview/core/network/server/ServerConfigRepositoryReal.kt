package dev.parcelview.core.network.server

import dev.parcelview.core.common.result.getOrNull
import dev.parcelview.core.storage.preferences.PreferencesStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persists the selection in [PreferencesStore] (a server URL isn't secret). No stored value means
 * [ServerConfig.Cloud]; a stored URL that no longer parses falls back to Cloud too.
 */
internal class ServerConfigRepositoryReal(private val preferences: PreferencesStore) : ServerConfigRepository {

    private val _serverConfig = MutableStateFlow(load())
    override val serverConfig: StateFlow<ServerConfig> = _serverConfig.asStateFlow()

    override fun select(server: ServerConfig) {
        when (server) {
            ServerConfig.Cloud -> preferences.remove(KEY_SELF_HOSTED_URL)
            is ServerConfig.SelfHosted -> preferences.putString(KEY_SELF_HOSTED_URL, server.baseUrl)
        }
        _serverConfig.value = server
    }

    private fun load(): ServerConfig {
        val stored = preferences.getString(KEY_SELF_HOSTED_URL) ?: return ServerConfig.Cloud
        return ServerConfig.SelfHosted.parse(stored).getOrNull() ?: ServerConfig.Cloud
    }

    private companion object {
        const val KEY_SELF_HOSTED_URL = "server.self_hosted_url"
    }
}
