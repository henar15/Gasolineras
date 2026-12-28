package com.example.gasolineras.features.route.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.ComputedRoute
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.LocationRepository
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.domain.Place
import com.example.gasolineras.core.domain.PriceBands
import com.example.gasolineras.core.domain.ProfilesRepository
import com.example.gasolineras.core.domain.RefuelsRepository
import com.example.gasolineras.core.domain.RoutePlanner
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationRepository
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.measuredLpgL100
import com.example.gasolineras.core.domain.priceBands
import com.example.gasolineras.core.domain.withMeasuredLpg
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.error.toAppError
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.rethrowIfCurrentCoroutineCancelled
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.features.route.domain.LegWithoutStation
import com.example.gasolineras.features.route.domain.RangeReport
import com.example.gasolineras.features.route.domain.RouteGeometry
import com.example.gasolineras.features.route.domain.RouteStation
import com.example.gasolineras.features.route.domain.RouteStretch
import com.example.gasolineras.features.route.domain.bestStop
import com.example.gasolineras.features.route.domain.legsWithoutStation
import com.example.gasolineras.features.route.domain.provincesOnRoute
import com.example.gasolineras.features.route.domain.rangeReport
import com.example.gasolineras.features.route.domain.routeStretches
import com.example.gasolineras.features.route.domain.stationsOnRoute
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Which of the two fields is being typed in. */
enum class Endpoint { ORIGIN, DESTINATION }

/** Maximum detours offered (straight-line km from the route). */
val DETOURS_KM = listOf(1.0, 2.0, 5.0, 10.0)

/** The provinces are downloaded with the maximum detour, so changing the detour does not go back to the network. */
private val DOWNLOAD_MARGIN_KM = DETOURS_KM.max()

/** With more provinces than these it is cheaper to download the full listing at once. */
private const val MAX_PROVINCES = 20

private const val SEARCH_WAIT_MS = 350L
private const val MIN_SEARCH_LENGTH = 3
private const val STOP_TIMEOUT_MS = 5_000L

/** What happens on the route screen. */
sealed interface RouteEvent {
    /** A field gained focus; null = none. */
    data class EditStarted(val endpoint: Endpoint?) : RouteEvent

    data class TextChanged(val endpoint: Endpoint, val text: String) : RouteEvent

    /** [place] null at the origin = back to "your location". */
    data class PlacePicked(val endpoint: Endpoint, val place: Place?) : RouteEvent

    data class FuelSelected(val fuel: FuelType) : RouteEvent

    data class DetourSelected(val km: Double) : RouteEvent

    data object RetryClicked : RouteEvent

    /** Search the suggestions again after a failed search. */
    data object SearchRetryClicked : RouteEvent
}

data class RouteUiState(
    /** The active car, for the range warnings. */
    val vehicle: Vehicle = Vehicle(),
    val userPosition: GeoCoordinate? = null,
    /** null = your location. */
    val origin: Place? = null,
    val destination: Place? = null,
    val originText: String = "",
    val destinationText: String = "",
    val editing: Endpoint? = Endpoint.DESTINATION,
    val suggestions: List<Place> = emptyList(),
    val searching: Boolean = false,
    val computing: Boolean = false,
    /** The destination search failed (network, CORS...); [error] is for the route calculation. */
    val searchError: AppError? = null,
    val error: AppError? = null,
    val route: ComputedRoute? = null,
    val fuel: FuelType = FuelType.GASOLINE_95_E5,
    val detourKm: Double = 2.0,
    val stations: List<RouteStation> = emptyList(),
    /** Cheap/expensive limits among the stations of the route. */
    val priceBands: PriceBands = PriceBands(cheap = null, expensive = null),
    val legs: List<LegWithoutStation> = emptyList(),
    /** Where refuelling comes out cheapest counting the detour ([bestStop]). */
    val bestStop: RouteStation? = null,
    /** What the legs without stations mean for the car's range. */
    val range: RangeReport? = null,
    /** The list of the route split into price stretches and gaps; empty until there is a route. */
    val stretches: List<RouteStretch> = emptyList()
) {
    /** Recomputes the derived fields off the UI thread (or in tests constructing states directly). */
    internal fun withDerived(): RouteUiState = copy(
        bestStop = bestStop(stations, vehicle, fuel),
        range = rangeReport(legs, fuel, vehicle),
        stretches = route?.let { routeStretches(stations, it.km, priceBands) }.orEmpty()
    )
}

class RouteViewModel(
    private val repository: StationRepository,
    private val planner: RoutePlanner,
    profiles: ProfilesRepository,
    refuels: RefuelsRepository,
    private val location: LocationRepository,
    initialFuel: FuelType,
    private val calculation: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val state = MutableStateFlow(RouteUiState(fuel = initialFuel))

    val uiState: StateFlow<RouteUiState> = combine(
        state,
        profiles.profiles,
        refuels.items,
        location.state
    ) { current, all, recorded, where ->
        // A bifuel's range is computed with the LPG it really burns when its refuels measure it.
        val vehicle = all.active.vehicle.withMeasuredLpg(measuredLpgL100(recorded))
        current.copy(vehicle = vehicle, userPosition = where.toCoordinate()).withDerived()
    }
        .flowOn(calculation)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            state.value.copy(userPosition = location.state.value.toCoordinate()).withDerived()
        )

    private var geo: RouteGeometry? = null
    private var allStations: List<Station> = emptyList()
    private var search: Job? = null
    private var lastSearch: Pair<Endpoint, String>? = null
    private var calculationJob: Job? = null
    private var recomputeJob: Job? = null
    private var calculationSeq = 0L

    fun onEvent(event: RouteEvent) {
        when (event) {
            is RouteEvent.EditStarted -> state.update { it.copy(editing = event.endpoint, suggestions = emptyList()) }
            is RouteEvent.TextChanged -> typeText(event.endpoint, event.text)
            is RouteEvent.PlacePicked -> pick(event.endpoint, event.place)
            is RouteEvent.FuelSelected -> {
                state.update { it.copy(fuel = event.fuel) }
                recomputeStations()
            }
            is RouteEvent.DetourSelected -> {
                state.update { it.copy(detourKm = event.km) }
                recomputeStations()
            }
            RouteEvent.RetryClicked -> compute()
            RouteEvent.SearchRetryClicked -> lastSearch?.let { (endpoint, text) -> startSearch(endpoint, text) }
        }
    }

    private fun userPosition(): GeoCoordinate? = location.state.value.toCoordinate()

    private fun LocationState.toCoordinate(): GeoCoordinate? =
        (this as? LocationState.Available)?.let { GeoCoordinate(it.latitude, it.longitude) }

    private fun typeText(endpoint: Endpoint, text: String) {
        state.update {
            when (endpoint) {
                Endpoint.ORIGIN -> it.copy(originText = text, editing = endpoint, searchError = null)
                Endpoint.DESTINATION -> it.copy(destinationText = text, editing = endpoint, searchError = null)
            }
        }
        search?.cancel()
        if (text.trim().length < MIN_SEARCH_LENGTH) {
            lastSearch = null
            state.update { it.copy(suggestions = emptyList(), searching = false) }
            return
        }
        startSearch(endpoint, text.trim())
    }

    private fun startSearch(endpoint: Endpoint, text: String) {
        search?.cancel()
        lastSearch = endpoint to text
        search = viewModelScope.launch {
            delay(SEARCH_WAIT_MS)
            state.update { it.copy(searching = true, searchError = null) }
            runSuspendCatching { planner.searchPlaces(text, userPosition()) }
                .onSuccess { places -> state.update { it.copy(suggestions = places, searching = false) } }
                .onFailure { e ->
                    state.update { it.copy(suggestions = emptyList(), searching = false, searchError = e.toAppError()) }
                }
        }
    }

    private fun pick(endpoint: Endpoint, place: Place?) {
        search?.cancel()
        lastSearch = null
        state.update {
            when (endpoint) {
                Endpoint.ORIGIN -> it.copy(origin = place, originText = place?.name.orEmpty())
                Endpoint.DESTINATION -> it.copy(destination = place, destinationText = place?.name.orEmpty())
            }.copy(editing = null, suggestions = emptyList(), searching = false, searchError = null)
        }
        compute()
    }

    private fun compute() {
        val current = state.value
        val destination = current.destination?.point ?: return
        val origin = current.origin?.point ?: userPosition()
        if (origin == null) {
            state.update { it.copy(error = AppError.OriginUnknown()) }
            return
        }
        calculationJob?.cancel()
        recomputeJob?.cancel()
        val seq = ++calculationSeq
        calculationJob = viewModelScope.launch {
            state.update { it.copy(computing = true, error = null) }
            try {
                val route = planner.route(origin, destination)
                val routeGeometry = withContext(calculation) { RouteGeometry(route.points) }
                val ids = withContext(calculation) { provincesOnRoute(routeGeometry, DOWNLOAD_MARGIN_KM) }
                val loadArea = if (ids.size > MAX_PROVINCES) LoadArea.All else LoadArea.Provinces(ids)
                val loaded = repository.load(loadArea).stations
                allStations = loaded
                geo = routeGeometry
                val requested = state.value
                val (stations, legs, bands) = computeStationsOnRoute(
                    routeGeometry,
                    loaded,
                    requested.fuel,
                    requested.detourKm
                )
                state.update { it.copy(route = route, stations = stations, legs = legs, priceBands = bands) }
                val latest = state.value
                if (latest.fuel != requested.fuel || latest.detourKm != requested.detourKm) recomputeStations()
            } catch (e: Exception) {
                e.rethrowIfCurrentCoroutineCancelled()
                if (calculationSeq == seq) state.update { it.copy(error = e.toAppError()) }
            } finally {
                if (calculationSeq == seq) state.update { it.copy(computing = false) }
            }
        }
    }

    private fun recomputeStations() {
        val routeGeometry = geo ?: return
        val stationsSnapshot = allStations
        val requested = state.value
        recomputeJob?.cancel()
        recomputeJob = viewModelScope.launch {
            val (stations, legs, bands) = computeStationsOnRoute(
                routeGeometry,
                stationsSnapshot,
                requested.fuel,
                requested.detourKm
            )
            // If the route, fuel or detour was changed in the meantime, the newest request wins.
            state.update {
                if (it.route == requested.route && it.fuel == requested.fuel && it.detourKm == requested.detourKm) {
                    it.copy(stations = stations, legs = legs, priceBands = bands)
                } else {
                    it
                }
            }
        }
    }

    private suspend fun computeStationsOnRoute(
        routeGeometry: RouteGeometry,
        stationsSnapshot: List<Station>,
        fuel: FuelType,
        detourKm: Double
    ): Triple<List<RouteStation>, List<LegWithoutStation>, PriceBands> = withContext(calculation) {
        val onRoute = stationsOnRoute(routeGeometry, stationsSnapshot, fuel, detourKm)
        val legs = legsWithoutStation(onRoute, routeGeometry.totalKm)
        Triple(onRoute, legs, priceBands(onRoute.map { it.price }))
    }
}
