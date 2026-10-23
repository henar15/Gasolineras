package com.example.gasolineras.testing

import com.example.gasolineras.core.domain.StorageReads
import com.example.gasolineras.core.error.AppError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * In-memory [StorageReads]. [retry] only counts the calls: the test decides whether the read comes back, with
 * [repairReads], or keeps failing, with [breakReads].
 */
class FakeStorageReads(initial: AppError.StorageReadFailure? = null) : StorageReads {

    private val mutableFailure = MutableStateFlow(initial)

    override val failure: StateFlow<AppError.StorageReadFailure?> = mutableFailure

    var retries = 0
        private set

    override fun retry() {
        retries++
    }

    fun breakReads() {
        mutableFailure.value = AppError.StorageReadFailure()
    }

    fun repairReads() {
        mutableFailure.value = null
    }
}
