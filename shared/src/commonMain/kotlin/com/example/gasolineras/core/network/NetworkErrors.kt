package com.example.gasolineras.core.network

import co.touchlab.kermit.Logger
import com.example.gasolineras.core.error.AppError
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ResponseException
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import com.example.gasolineras.core.utils.rethrowIfCurrentCoroutineCancelled
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException

private val log = Logger.withTag("Network")

/**
 * Translates what the HTTP client and the parsers throw into an [AppError]. Call it at the data boundary; never let a
 * Ktor or serialization exception reach a ViewModel. Cancellation is not translated (use `runSuspendCatching`).
 */
fun Throwable.toNetworkError(): AppError = when (this) {
    is AppError -> this
    is ResponseException -> AppError.ServerError(response.status.value)
    is HttpRequestTimeoutException, is ConnectTimeoutException, is SocketTimeoutException, is IOException -> {
        // The user only sees "no connection"; the real reason (ATS, TLS, DNS...) stays in the log and as the cause.
        log.w(this) { "Request failed: ${this::class.simpleName}: $message" }
        AppError.NetworkUnavailable(this)
    }
    is SerializationException ->
        AppError.InvalidResponse(message ?: "unreadable response")
    else -> AppError.Unknown(message?.takeIf { it.isNotBlank() })
}

/** Runs [block] and rethrows whatever it throws as an [AppError] (cancellation is passed through untouched). */
@Suppress("TooGenericExceptionCaught")
suspend inline fun <T> translateNetworkErrors(block: () -> T): T =
    try {
        block()
    } catch (e: Exception) {
        e.rethrowIfCurrentCoroutineCancelled()
        throw e.toNetworkError()
    }

/** Same translation applied to a [Result]: success is untouched, failure becomes an [AppError]. */
fun <T> Result<T>.mapNetworkError(): Result<T> =
    fold(onSuccess = { Result.success(it) }, onFailure = { Result.failure(it.toNetworkError()) })
