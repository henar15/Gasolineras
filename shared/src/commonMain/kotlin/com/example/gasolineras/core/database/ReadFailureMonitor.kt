package com.example.gasolineras.core.database

import com.example.gasolineras.core.domain.StorageReads
import com.example.gasolineras.core.error.AppError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

/**
 * Shared monitor of the reads of the user's data. Every collection that is failing right now registers one token (one
 * per collection, not per repository), so two screens reading the same data count separately and a collection that
 * is cancelled withdraws its own. [failure] is active while at least one token is registered.
 *
 * [retry] only bumps a counter that failing collections wait on (see `reading`); it is not an event stream.
 */
class ReadFailureMonitor : StorageReads {

    private val failing = MutableStateFlow<Set<Any>>(emptySet())
    private val retries = MutableStateFlow(0)
    private val mutableFailure = MutableStateFlow<AppError.StorageReadFailure?>(null)

    override val failure: StateFlow<AppError.StorageReadFailure?> = mutableFailure

    override fun retry() {
        retries.update { it + 1 }
    }

    internal fun retryCount(): Int = retries.value

    internal fun markFailing(token: Any) {
        failing.update { it + token }
        syncFailure()
    }

    internal fun clear(token: Any) {
        failing.update { it - token }
        syncFailure()
    }

    /** Suspends until [retry] has been called since the counter read [since]. */
    internal suspend fun awaitRetry(since: Int) {
        retries.first { it != since }
    }

    /**
     * Mirrors "is any token registered" into [failure]. Rechecks after writing so that two concurrent updates cannot
     * leave the mirror behind the set.
     */
    private fun syncFailure() {
        do {
            val anyFailing = failing.value.isNotEmpty()
            mutableFailure.value = if (anyFailing) AppError.StorageReadFailure() else null
        } while (failing.value.isNotEmpty() != anyFailing)
    }
}
