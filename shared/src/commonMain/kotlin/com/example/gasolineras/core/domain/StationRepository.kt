package com.example.gasolineras.core.domain

import kotlinx.coroutines.flow.Flow

/** Which part of Spain to download. */
sealed interface LoadArea {
    /** The whole country (~12 MB): without location, "All" radius or text search. */
    data object All : LoadArea

    /** Only these provinces (INE codes), the ones that touch the user's radius. */
    data class Provinces(val ids: Set<String>) : LoadArea
}

/** [stillOnNetwork] = after this result another one downloaded from the network will arrive. */
data class LoadEvent(val result: Result<StationListing>, val stillOnNetwork: Boolean)

/** Source of the station listings. Throws [com.example.gasolineras.core.error.AppError]. */
interface StationRepository {
    /** Latest known version of a station that has gone through the repository, even if it is not in the list. */
    fun knownStation(id: String): Station?

    /**
     * For screens that only need the final result (route, calculator, alerts): the most recent that can be obtained.
     * If the network fails but there is cache, the cache is enough.
     */
    suspend fun load(loadArea: LoadArea, forceNetwork: Boolean = false): StationListing

    /** Stale-while-revalidate: emits the cache first and then the network result. */
    fun stations(loadArea: LoadArea, forceNetwork: Boolean = false): Flow<LoadEvent>
}
