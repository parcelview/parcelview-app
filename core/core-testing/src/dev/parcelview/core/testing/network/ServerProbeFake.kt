package dev.parcelview.core.testing.network

import dev.parcelview.core.common.result.EmptyResult
import dev.parcelview.core.common.result.Result
import dev.parcelview.core.network.server.ServerConfig
import dev.parcelview.core.network.server.ServerProbe
import dev.parcelview.core.network.server.ServerProbeError

/** [ServerProbe] returning [result]; [checked] lists every server it was asked about. */
class ServerProbeFake(var result: EmptyResult<ServerProbeError> = Result.Success(Unit)) : ServerProbe {
    val checked: MutableList<ServerConfig> = mutableListOf()

    override suspend fun check(server: ServerConfig): EmptyResult<ServerProbeError> {
        checked += server
        return result
    }
}
