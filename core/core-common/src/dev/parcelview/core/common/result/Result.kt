package dev.parcelview.core.common.result

import dev.parcelview.core.common.error.AppError

/**
 * Outcome of an operation that can fail in an expected way. Expected failures are returned as
 * [Failure], never thrown; exceptions are caught by the layer that owns them and converted.
 *
 * Distinct from [kotlin.Result], which carries an untyped [Throwable].
 */
sealed interface Result<out D, out E : AppError> {
    data class Success<out D>(val data: D) : Result<D, Nothing>
    data class Failure<out E : AppError>(val error: E) : Result<Nothing, E>
}

typealias EmptyResult<E> = Result<Unit, E>
