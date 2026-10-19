package com.example.gasolineras.testing

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.LoadEvent
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationListing
import com.example.gasolineras.core.domain.StationRepository
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.features.favorites.domain.Favorite
import com.example.gasolineras.features.favorites.domain.FavoritesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update

/** In-memory [StationRepository]: returns [listing] or throws [failure], and remembers what was asked. */
class FakeStationRepository(
    var listing: StationListing = StationListing("", emptyList()),
    var failure: AppError? = null
) : StationRepository {
    val requestedAreas = mutableListOf<LoadArea>()

    override fun knownStation(id: String): Station? = listing.stations.firstOrNull { it.id == id }

    override suspend fun load(loadArea: LoadArea, forceNetwork: Boolean): StationListing {
        requestedAreas += loadArea
        return failure?.let { throw it } ?: listing
    }

    override fun stations(loadArea: LoadArea, forceNetwork: Boolean): Flow<LoadEvent> {
        requestedAreas += loadArea
        val result = failure?.let { Result.failure(it) } ?: Result.success(listing)
        return flowOf(LoadEvent(result, stillOnNetwork = false))
    }
}

/** In-memory [FavoritesRepository]. */
class FakeFavoritesRepository(initial: List<Favorite> = emptyList()) : FavoritesRepository {
    private val state = MutableStateFlow(initial)
    var reloads = 0
        private set

    override val items: StateFlow<List<Favorite>> = state.asStateFlow()

    override fun reload() {
        reloads++
    }

    override fun toggle(station: Station, fuel: FuelType) = state.update { list ->
        if (list.any { it.id == station.id }) {
            list.filterNot { it.id == station.id }
        } else {
            list + Favorite(station.id, station.brandLabel, station.locality, station.provinceId, fuel)
        }
    }

    override fun removeItem(id: String) = state.update { list -> list.filterNot { it.id == id } }

    override fun refresh(favorite: Favorite) = state.update { list ->
        list.map { if (it.id == favorite.id) favorite else it }
    }
}
