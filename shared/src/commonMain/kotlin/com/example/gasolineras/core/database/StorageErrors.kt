package com.example.gasolineras.core.database

import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.utils.rethrowIfCurrentCoroutineCancelled

/**
 * Runs a database write and turns whatever Room throws into [AppError.StorageFailure] (the detail goes to the log,
 * never to the user). Cancellation passes through untouched.
 */
@Suppress("TooGenericExceptionCaught")
suspend inline fun <T> writing(block: () -> T): T =
    try {
        block()
    } catch (e: Exception) {
        e.rethrowIfCurrentCoroutineCancelled()
        if (e is AppError) throw e
        Logger.withTag("Database").e(e) { "Write to the local database failed" }
        throw AppError.StorageFailure()
    }

/**
 * Keeps a database read from taking the app down and lets the user try again. If the read fails (corrupt file, full
 * disk) the failure goes to the log and to [monitor], which shows a warning with a retry button. If nothing had
 * arrived yet, [fallback] (an empty list, the default car) is emitted once, so screens leave their loading state; that
 * value is not stored anywhere, so the next write still fails with [AppError.StorageFailure] and reaches the UI as
 * usual. Whoever collects the flow keeps the last value it received while the read is down.
 *
 * After a failure the flow does not end: it waits for [ReadFailureMonitor.retry] and collects the source again, so a
 * repaired read delivers the real data to the same collector. A failed retry keeps the warning and does not repeat
 * the fallback. The collection withdraws its failure from the monitor as soon as a value arrives or it is cancelled.
 * A source that completes without failing completes the flow.
 *
 * [fallback] is read at the moment of the failure; return the same instance every time when screens must agree on it.
 */
fun <T> Flow<T>.reading(what: String, monitor: ReadFailureMonitor, fallback: () -> T): Flow<T> = flow {
    val token = Any()
    var received = false
    var fallbackOffered = false
    try {
        var retrying = true
        while (retrying) {
            val retriesAtStart = monitor.retryCount()
            var failed = false
            emitAll(
                onEach {
                    received = true
                    monitor.clear(token)
                }.catch { e ->
                    failed = true
                    Logger.withTag("Database").e(e) { "Reading $what from the local database failed" }
                    monitor.markFailing(token)
                    if (!received && !fallbackOffered) {
                        fallbackOffered = true
                        emit(fallback())
                    }
                }
            )
            if (failed) monitor.awaitRetry(retriesAtStart) else retrying = false
        }
    } finally {
        monitor.clear(token)
    }
}
