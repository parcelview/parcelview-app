package dev.parcelview.feature.auth.impl.presentation.server

import dev.parcelview.core.network.server.ServerProbeError
import dev.parcelview.core.network.server.ServerUrlError

/** Why a self-hosted server couldn't be selected: a bad URL, or no ParcelView server there. */
enum class ServerError {
    BLANK,
    INVALID,
    INSECURE,
    UNREACHABLE,
    NOT_PARCELVIEW,
}

internal fun ServerUrlError.toServerError() = when (this) {
    ServerUrlError.BLANK -> ServerError.BLANK
    ServerUrlError.INVALID -> ServerError.INVALID
    ServerUrlError.INSECURE -> ServerError.INSECURE
}

internal fun ServerProbeError.toServerError() = when (this) {
    ServerProbeError.UNREACHABLE -> ServerError.UNREACHABLE
    ServerProbeError.NOT_PARCELVIEW -> ServerError.NOT_PARCELVIEW
}
