package com.example.gasolineras.core.domain

import com.example.gasolineras.core.error.AppError
import kotlinx.coroutines.flow.StateFlow

/**
 * Health of the reads of the user's saved data (cars, favorites, refuels). Whoever shows the warning observes
 * [failure]; the repositories keep it up to date and listen to [retry].
 */
interface StorageReads {
    /**
     * Non-null while at least one read that is being collected is failing; null when none is (also when the failing
     * collections were cancelled, e.g. nobody is watching that data any more).
     */
    val failure: StateFlow<AppError.StorageReadFailure?>

    /** Asks every failing read to try again. A read that still fails keeps [failure] active. */
    fun retry()
}
