package com.example.gasolineras.core.domain

import kotlinx.coroutines.flow.Flow

/** The refuels the user has recorded. Writes throw [com.example.gasolineras.core.error.AppError.StorageFailure]. */
interface RefuelsRepository {
    /** Most recent first; emits again whenever the list changes. */
    val items: Flow<List<Refuel>>

    suspend fun add(refuel: Refuel)

    suspend fun delete(id: String)
}
