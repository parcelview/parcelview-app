package dev.parcelview.core.network.server

import dev.parcelview.core.common.error.AppError

enum class ServerUrlError : AppError {
    BLANK,
    INVALID,

    /** Plain `http://` to a host outside the local network. */
    INSECURE,
}
