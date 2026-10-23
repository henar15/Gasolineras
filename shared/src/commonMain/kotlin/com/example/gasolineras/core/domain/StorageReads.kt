package com.example.gasolineras.core.domain

import com.example.gasolineras.core.error.AppError
import kotlinx.coroutines.flow.StateFlow

/**
 * Health of the reads of the user's saved data (cars, favorites, refuels). Whoever shows the warning observes
 * [failure]; the repositories keep it up to date and listen to [retry].
 */
interface StorageReads {
    /** Non-null while at least one read of the user's data is failing; null once every read works again. */
    val failure: StateFlow<AppError.StorageReadFailure?>

    /** Asks every failing read to try again. A read that still fails keeps [failure] active. */
    fun retry()
}
