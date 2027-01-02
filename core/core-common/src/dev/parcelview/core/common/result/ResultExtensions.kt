package dev.parcelview.core.common.result

import dev.parcelview.core.common.error.AppError

inline fun <T, E : AppError, R> Result<T, E>.map(transform: (T) -> R): Result<R, E> = when (this) {
    is Result.Success -> Result.Success(transform(data))
    is Result.Failure -> this
}

inline fun <T, E : AppError, F : AppError> Result<T, E>.mapError(transform: (E) -> F): Result<T, F> =
    when (this) {
        is Result.Success -> this
        is Result.Failure -> Result.Failure(transform(error))
    }

/** Runs [transform] on success and returns its result: chains operations that can each fail. */
inline fun <T, E : AppError, R> Result<T, E>.flatMap(transform: (T) -> Result<R, E>): Result<R, E> =
    when (this) {
        is Result.Success -> transform(data)
        is Result.Failure -> this
    }

inline fun <T, E : AppError> Result<T, E>.onSuccess(action: (T) -> Unit): Result<T, E> {
    if (this is Result.Success) action(data)
    return this
}

inline fun <T, E : AppError> Result<T, E>.onFailure(action: (E) -> Unit): Result<T, E> {
    if (this is Result.Failure) action(error)
    return this
}

fun <T, E : AppError> Result<T, E>.asEmptyResult(): EmptyResult<E> = map { }

fun <T, E : AppError> Result<T, E>.getOrNull(): T? = (this as? Result.Success)?.data
