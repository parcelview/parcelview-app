package dev.parcelview.core.network.server

import dev.parcelview.core.common.result.EmptyResult

/** Checks that a ParcelView backend answers at a server before the user selects it. */
interface ServerProbe {
    suspend fun check(server: ServerConfig): EmptyResult<ServerProbeError>
}
