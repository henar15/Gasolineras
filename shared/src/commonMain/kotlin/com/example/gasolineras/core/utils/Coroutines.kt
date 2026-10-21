package com.example.gasolineras.core.utils

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

// Not `if (e is CancellationException) throw e`: Deferred.await() rethrows other jobs' cancellations
// (kotlinx.coroutines #1814 / #3658); ensureActive() only rethrows our own.
suspend fun Throwable.rethrowIfCurrentCoroutineCancelled() {
    if (this is CancellationException) currentCoroutineContext().ensureActive()
}

/** Use instead of the stdlib `runCatching` around suspend calls, which swallows cancellation. */
@Suppress("TooGenericExceptionCaught")
suspend inline fun <T> runSuspendCatching(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: Exception) {
        e.rethrowIfCurrentCoroutineCancelled()
        Result.failure(e)
    }
