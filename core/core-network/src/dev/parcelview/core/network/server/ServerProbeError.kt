package dev.parcelview.core.network.server

import dev.parcelview.core.common.error.AppError

enum class ServerProbeError : AppError {
    /** No response at all: wrong host, server down, TLS failure, offline. */
    UNREACHABLE,

    /** Something answered, but it isn't a ParcelView backend (or not at this path). */
    NOT_PARCELVIEW,
}
