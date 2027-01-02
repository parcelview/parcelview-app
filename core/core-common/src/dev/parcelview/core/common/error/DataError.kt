package dev.parcelview.core.common.error

/** Failures of data access, shared by every feature. Features map them to their own error types. */
sealed interface DataError : AppError {

    sealed interface Network : DataError {
        /**
         * The request never got a response: no connection, DNS failure, connection refused, TLS
         * failure. Not called "no internet": with self-hosted servers the server itself may be down.
         */
        data object Unreachable : Network

        data object Timeout : Network

        /** The server answered, but the body didn't match the expected shape. */
        data object Serialization : Network

        /**
         * The server answered with a non-2xx status.
         *
         * @property code the API error `code` (e.g. `INVALID_CREDENTIALS`), the stable contract
         *   with the backend; `null` when the body wasn't a ParcelView error. Features map on
         *   [code], never on the error message.
         */
        data class Http(val status: Int, val code: String?) : Network

        data object Unknown : Network
    }

    sealed interface Local : DataError {
        data object Unknown : Local
    }
}
