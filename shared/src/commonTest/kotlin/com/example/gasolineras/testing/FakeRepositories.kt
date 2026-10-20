package com.example.gasolineras.testing

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.LoadEvent
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationListing
import com.example.gasolineras.core.domain.StationRepository
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.domain.Favorite
import com.example.gasolineras.core.domain.FavoritesRepository
import com.example.gasolineras.core.domain.ProfilesRepository
import com.example.gasolineras.core.domain.RefuelsRepository
import com.example.gasolineras.features.stationdetail.domain.HistoryRepository
import com.example.gasolineras.features.stationdetail.domain.PricePoint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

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

/** In-memory [FavoritesRepository]; set [failure] to make every write throw it. */
class FakeFavoritesRepository(initial: List<Favorite> = emptyList()) : FavoritesRepository {
    private val state = MutableStateFlow(initial)
    var failure: AppError? = null

    /** The current list, for assertions. */
    val current: List<Favorite> get() = state.value

    override val items: Flow<List<Favorite>> = state.asStateFlow()

    override suspend fun toggle(station: Station, fuel: FuelType) {
        failure?.let { throw it }
        state.update { list ->
            if (list.any { it.id == station.id }) {
                list.filterNot { it.id == station.id }
            } else {
                list + Favorite(station.id, station.brandLabel, station.locality, station.provinceId, fuel)
            }
        }
    }

    override suspend fun removeItem(id: String) {
        failure?.let { throw it }
        state.update { list -> list.filterNot { it.id == id } }
    }

    override suspend fun refresh(favorite: Favorite) {
        failure?.let { throw it }
        state.update { list -> list.map { if (it.id == favorite.id) favorite else it } }
    }
}

/** In-memory [RefuelsRepository]; set [failure] to make every write throw it. */
class FakeRefuelsRepository(initial: List<Refuel> = emptyList()) : RefuelsRepository {
    private val state = MutableStateFlow(initial)
    var failure: AppError? = null

    /** The current list, for assertions. */
    val current: List<Refuel> get() = state.value

    override val items: Flow<List<Refuel>> = state.asStateFlow()

    override suspend fun add(refuel: Refuel) {
        failure?.let { throw it }
        state.update { (it + refuel).sortedByDescending { r -> r.dateMs } }
    }

    override suspend fun delete(id: String) {
        failure?.let { throw it }
        state.update { list -> list.filterNot { it.id == id } }
    }
}

/**
 * In-memory [ProfilesRepository] that follows the real one's rules (last profile cannot be deleted, one active car);
 * set [failure] to make every write throw it.
 */
class FakeProfilesRepository(initial: Profiles) : ProfilesRepository {
    private val state = MutableStateFlow(initial)
    private var nextId = 0
    var failure: AppError? = null

    /** The current profiles, for assertions. */
    val current: Profiles get() = state.value

    override val profiles: Flow<Profiles> = state.asStateFlow()

    override suspend fun activate(id: String) {
        failure?.let { throw it }
        state.update { if (it.items.any { p -> p.id == id }) it.copy(activeId = id) else it }
    }

    override suspend fun createAndActivate(
        name: String,
        type: VehicleType,
        vehicle: Vehicle,
        search: SearchPreferences
    ): String {
        failure?.let { throw it }
        val id = "new${nextId++}"
        state.update { it.copy(items = it.items + VehicleProfile(id, name, type, vehicle, search), activeId = id) }
        return id
    }

    /** Test helper: a car added to the list without becoming the active one. Returns its id. */
    fun addInactive(name: String, type: VehicleType, vehicle: Vehicle, search: SearchPreferences): String {
        val id = "new${nextId++}"
        state.update { it.copy(items = it.items + VehicleProfile(id, name, type, vehicle, search)) }
        return id
    }

    override suspend fun refresh(profile: VehicleProfile) {
        failure?.let { throw it }
        state.update { current ->
            current.copy(items = current.items.map { if (it.id == profile.id) profile else it })
        }
    }

    override suspend fun refreshAndActivate(profile: VehicleProfile) {
        failure?.let { throw it }
        state.update { current ->
            if (current.items.none { it.id == profile.id }) {
                current
            } else {
                current.copy(items = current.items.map { if (it.id == profile.id) profile else it }, activeId = profile.id)
            }
        }
    }

    override suspend fun delete(id: String): Boolean {
        failure?.let { throw it }
        val current = state.value
        if (current.items.size <= 1 || current.items.none { it.id == id }) return false
        val rest = current.items.filterNot { it.id == id }
        state.value = current.copy(items = rest, activeId = if (current.activeId == id) rest.first().id else current.activeId)
        return true
    }
}

/** In-memory [HistoryRepository]: the price of a day comes from [priceOn]; flip [failure] to make every call throw. */
class FakeHistoryRepository(
    var priceOn: (LocalDate) -> Double = { 1.5 },
    var failure: AppError? = null
) : HistoryRepository {
    var requests = 0
        private set

    override suspend fun history(station: Station, fuel: FuelType, today: LocalDate, days: Int, step: Int): List<PricePoint> {
        requests++
        failure?.let { throw it }
        return (days downTo 1 step step).map { back -> today.minus(DatePeriod(days = back)).let { PricePoint(it, priceOn(it)) } }
    }

    override suspend fun daily(station: Station, fuel: FuelType, today: LocalDate, days: Int): List<PricePoint> {
        requests++
        failure?.let { throw it }
        return (days downTo 1).map { back -> today.minus(DatePeriod(days = back)).let { PricePoint(it, priceOn(it)) } }
    }
}
