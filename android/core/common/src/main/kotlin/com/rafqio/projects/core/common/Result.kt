package com.rafqio.projects.core.common

/**
 * The outcome of anything that can fail in an expected way: a call, a read,
 * a rule. Expected failures are values, so the caller's `when` has to handle
 * them. Bugs stay exceptions.
 *
 * Not `kotlin.Result`: that one carries any `Throwable`, so an unexpected
 * crash would pass as an expected failure.
 */
sealed interface Result<out T, out E> {
    data class Success<out T>(
        val value: T,
    ) : Result<T, Nothing>

    data class Failure<out E>(
        val error: E,
    ) : Result<Nothing, E>
}

/** Transforms the value of a [Result.Success]; a failure passes through. */
inline fun <T, E, R> Result<T, E>.map(transform: (T) -> R): Result<R, E> =
    when (this) {
        is Result.Success -> Result.Success(transform(value))
        is Result.Failure -> this
    }

/** Runs [next] with the value of a [Result.Success]; a failure stops the chain. */
inline fun <T, E, R> Result<T, E>.andThen(next: (T) -> Result<R, E>): Result<R, E> =
    when (this) {
        is Result.Success -> next(value)
        is Result.Failure -> this
    }
