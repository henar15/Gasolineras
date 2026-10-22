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
 * Keeps a database read from taking the app down. If the read fails (corrupt file, full disk) the failure goes to the
 * log and the flow ends: whoever collects it keeps the last value it received. If nothing had arrived yet, [fallback]
 * (an empty list, the default car) is emitted first, so screens leave their loading state; that value is not stored
 * anywhere, so the next write still fails with [AppError.StorageFailure] and reaches the UI as usual.
 *
 * [fallback] is read at the moment of the failure; return the same instance every time when screens must agree on it.
 */
fun <T> Flow<T>.reading(what: String, fallback: () -> T): Flow<T> = flow {
    var received = false
    emitAll(
        onEach { received = true }.catch { e ->
            Logger.withTag("Database").e(e) { "Reading $what from the local database failed" }
            if (!received) emit(fallback())
        }
    )
}
