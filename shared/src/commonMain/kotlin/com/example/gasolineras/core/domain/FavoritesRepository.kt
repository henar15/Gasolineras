package com.example.gasolineras.core.domain

import kotlinx.coroutines.flow.Flow

/** The stations the user follows. Writes throw [com.example.gasolineras.core.error.AppError.StorageFailure]. */
interface FavoritesRepository {
    /**
     * In the order they were added; emits again whenever the list changes (also from the background job). Reads never
     * throw: if the database cannot be read, the flow offers an empty list (or keeps the last value), reports it in
     * [StorageReads] and reads again when a retry is requested there.
     */
    val items: Flow<List<Favorite>>

    /** Adds the station as a favorite or removes it if it already is one (a single change). */
    suspend fun toggle(station: Station, fuel: FuelType)

    suspend fun removeItem(id: String)

    /** Stores the new state of a favorite (threshold, notified). Does nothing if it was removed meanwhile. */
    suspend fun refresh(favorite: Favorite)
}
