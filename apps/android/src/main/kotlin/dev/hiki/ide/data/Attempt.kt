package dev.hiki.ide.data

import kotlin.coroutines.cancellation.CancellationException

/** Like [runCatching], but lets coroutine cancellation propagate instead of reporting failure. */
internal suspend inline fun <T> attempt(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Exception) {
        Result.failure(error)
    }
