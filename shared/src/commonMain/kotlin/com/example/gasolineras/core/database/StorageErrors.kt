package com.example.gasolineras.core.database

import co.touchlab.kermit.Logger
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
