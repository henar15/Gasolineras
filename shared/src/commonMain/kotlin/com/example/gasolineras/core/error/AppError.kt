package com.example.gasolineras.core.error

/**
 * Every failure the UI can show. Repositories throw it (translating low-level exceptions at the data boundary), the
 * ViewModel keeps it in its state and the UI turns it into text with `asString()`.
 *
 * Each error is a final class without intermediate hierarchies. Errors of the same kind are equal.
 */
sealed class AppError(message: String? = null, cause: Throwable? = null) : Exception(message, cause) {
    /**
     * No connection, DNS failure, TLS/ATS rejection or timeout. The low-level exception is kept as [cause] for the log
     * and for diagnosis; it is never shown to the user.
     */
    class NetworkUnavailable(cause: Throwable? = null) : AppError(cause = cause)

    /** The server answered with an error status. */
    data class ServerError(val statusCode: Int) : AppError("HTTP $statusCode")

    /** The response arrived but cannot be understood (malformed or unexpected body). */
    data class InvalidResponse(val detail: String) : AppError(detail)

    /** Nothing in the cache and the network did not produce a listing. */
    class NoDataAvailable : AppError()

    class LocationUnavailable : AppError()

    /** A route was requested without an origin and without a known location. */
    class OriginUnknown : AppError()

    /** The routing service found no road between the two points. */
    class RouteNotFound : AppError()

    /** The user's data could not be written to the local database (reads no longer throw: see [StorageReadFailure]). */
    class StorageFailure : AppError()

    /** The user's saved data could not be read from the local database (corrupt file, full disk). */
    class StorageReadFailure : AppError()

    /** Another browser tab of the app holds the database (web, opfs-sahpool admits one): this one can save nothing. */
    class StorageInOtherTab : AppError()

    data class Unknown(override val message: String? = null) : AppError(message)

    override fun equals(other: Any?): Boolean =
        this === other || (other != null && this::class == other::class)

    override fun hashCode(): Int = this::class.hashCode()
}

fun Throwable?.toAppError(): AppError =
    this as? AppError ?: AppError.Unknown(this?.message?.takeIf { it.isNotBlank() })
