package dev.parcelview.core.network.server

import kotlinx.coroutines.flow.StateFlow

/**
 * Which server the app talks to. Every request follows [serverConfig], so switching servers needs
 * no rebuilt client. Switching is only offered while signed out (tokens belong to the server that
 * issued them); this repository doesn't enforce that, the UI and the session do.
 */
interface ServerConfigRepository {
    val serverConfig: StateFlow<ServerConfig>

    /** Selects and persists [server]. Check a self-hosted server with [ServerProbe] first. */
    fun select(server: ServerConfig)
}
