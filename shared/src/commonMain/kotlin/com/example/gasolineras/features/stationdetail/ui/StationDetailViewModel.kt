package com.example.gasolineras.features.stationdetail.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.ExplorationRepository
import com.example.gasolineras.core.domain.ExplorationSnapshot
import com.example.gasolineras.core.domain.FavoritesRepository
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.domain.PriceLevel
import com.example.gasolineras.core.domain.ProvincialAverage
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationRepository
import com.example.gasolineras.core.domain.ZonePosition
import com.example.gasolineras.core.domain.differenceByWeekday
import com.example.gasolineras.core.domain.fillLitersFor
import com.example.gasolineras.core.domain.provinceAverage
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.error.toAppError
import com.example.gasolineras.core.utils.distanceKm
import com.example.gasolineras.core.utils.localNow
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.features.stationdetail.domain.HistoryRepository
import com.example.gasolineras.features.stationdetail.domain.LpgVersusBase
import com.example.gasolineras.features.stationdetail.domain.PricePoint
import com.example.gasolineras.features.stationdetail.domain.StationComparison
import com.example.gasolineras.features.stationdetail.domain.compareStation
import com.example.gasolineras.features.stationdetail.domain.lpgVersusBase
import com.example.gasolineras.features.stationdetail.domain.nearbyPosition
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek

/** What happens on the station detail. */
sealed interface StationDetailEvent {
    /** Chooses the starting fuel and starts loading the history. Safe to send more than once. */
    data object ScreenOpened : StationDetailEvent

    data class FuelSelected(val fuel: FuelType) : StationDetailEvent

    data object FavoriteToggled : StationDetailEvent

    data object TrendRetried : StationDetailEvent

    /** The "cheapest day" section scrolled into view: it is 28 small requests, so it is not asked for before. */
    data object BestDayShown : StationDetailEvent

    data object BestDayRetried : StationDetailEvent

    data object ErrorDismissed : StationDetailEvent
}

/** The price evolution of the last 30 days. */
sealed interface TrendState {
    data object Loading : TrendState
    data object Error : TrendState
    data class Data(val points: List<PricePoint>) : TrendState
}

/** Average difference of each weekday with its own week. */
sealed interface BestDayState {
    /** The section has not been seen yet: the skeleton is painted, but nothing is requested. */
    data object Initial : BestDayState
    data object Loading : BestDayState
    data object Error : BestDayState
    data class Data(val byDay: Map<DayOfWeek, Double>) : BestDayState
}

data class StationDetailUiState(
    /** null while the station is not known (e.g. an id that never went through the repository). */
    val station: Station? = null,
    /** The fuel highlighted on top. */
    val fuel: FuelType = FuelType.GASOLINE_95_E5,
    /** Province average of each fuel the station sells; null where there are too few stations. */
    val averages: Map<FuelType, ProvincialAverage?> = emptyMap(),
    val comparison: StationComparison = StationComparison(null, PriceLevel.NORMAL, null, 0, null),
    /** Where its price stands among the stations loaded nearby (the list's zone); null if it is not one of them. */
    val nearby: ZonePosition? = null,
    /** Liters of a fill-up of [fuel] for the active car (0 for a fuel sold by the kilo, or no car). */
    val fillLiters: Int = 0,
    /** For a bifuel, what LPG saves per litre against its gasoline at this station; null otherwise. */
    val lpgVersusBase: LpgVersusBase? = null,
    val position: LocationState.Available? = null,
    val distanceKm: Double? = null,
    val date: String = "",
    val isFavorite: Boolean = false,
    val trend: TrendState = TrendState.Loading,
    val bestDay: BestDayState = BestDayState.Initial,
    /** The last favorite change that could not be saved; shown once, then [StationDetailEvent.ErrorDismissed]. */
    val error: AppError? = null
)

private const val STOP_TIMEOUT_MS = 5_000L

class StationDetailViewModel(
    private val stationId: String,
    /** The fuel the user was looking at when opening the detail (e.g. from a route); null for the explored one. */
    private val initialFuel: FuelType?,
    private val repository: StationRepository,
    private val exploration: ExplorationRepository,
    private val history: HistoryRepository,
    private val favorites: FavoritesRepository,
    private val clock: Clock,
    private val calculation: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private data class Local(
        val fuel: FuelType? = null,
        val trend: TrendState = TrendState.Loading,
        val bestDay: BestDayState = BestDayState.Initial,
        val bestDayShown: Boolean = false,
        val error: AppError? = null
    )

    private data class DerivedDetail(
        val station: Station? = null,
        val fuel: FuelType = FuelType.GASOLINE_95_E5,
        val averages: Map<FuelType, ProvincialAverage?> = emptyMap(),
        val comparison: StationComparison = StationComparison(null, PriceLevel.NORMAL, null, 0, null),
        val nearby: ZonePosition? = null,
        val fillLiters: Int = 0,
        val lpgVersusBase: LpgVersusBase? = null,
        val position: LocationState.Available? = null,
        val distanceKm: Double? = null,
        val date: String = ""
    )

    private val local = MutableStateFlow(Local())
    private val trendRetries = MutableStateFlow(0)
    private val bestDayRetries = MutableStateFlow(0)
    private var started = false

    private val derived = combine(
        local.map { it.fuel }.distinctUntilChanged(),
        exploration.snapshot
    ) { fuel, snapshot ->
        deriveDetail(repository.knownStation(stationId), fuel, snapshot)
    }.flowOn(calculation)

    val uiState: StateFlow<StationDetailUiState> =
        combine(derived, local, favorites.items) { detail, edited, saved ->
            detail.toUiState(edited, saved.any { it.id == stationId })
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialUiState()
        )

    fun onEvent(event: StationDetailEvent) {
        when (event) {
            StationDetailEvent.ScreenOpened -> start()
            is StationDetailEvent.FuelSelected -> local.update { it.copy(fuel = event.fuel) }
            StationDetailEvent.FavoriteToggled -> toggleFavorite()
            StationDetailEvent.TrendRetried -> trendRetries.update { it + 1 }
            StationDetailEvent.BestDayShown -> local.update { it.copy(bestDayShown = true) }
            StationDetailEvent.BestDayRetried -> bestDayRetries.update { it + 1 }
            StationDetailEvent.ErrorDismissed -> local.update { it.copy(error = null) }
        }
    }

    private fun start() {
        if (started) return
        val station = repository.knownStation(stationId) ?: return
        started = true
        val snapshot = exploration.snapshot.value
        local.update { it.copy(fuel = it.fuel ?: startingFuel(station, snapshot.fuel)) }
        val fuels = local.map { it.fuel }.filterNotNull().distinctUntilChanged()
        viewModelScope.launch {
            combine(fuels, trendRetries) { fuel, _ -> fuel }.collectLatest { loadTrend(station, it) }
        }
        viewModelScope.launch {
            combine(local.map { it.bestDayShown }.distinctUntilChanged(), fuels, bestDayRetries) { shown, fuel, _ ->
                fuel.takeIf { shown }
            }.filterNotNull().collectLatest { loadBestDay(station, it) }
        }
    }

    private suspend fun loadTrend(station: Station, fuel: FuelType) {
        local.update { it.copy(trend = TrendState.Loading) }
        val today = clock.localNow().date
        val result = runSuspendCatching { history.history(station, fuel, today) }.fold(
            onSuccess = { points ->
                val current = station.prices[fuel]?.let { PricePoint(today, it) }
                TrendState.Data(points + listOfNotNull(current))
            },
            onFailure = { TrendState.Error }
        )
        local.update { it.copy(trend = result) }
    }

    /** Compares each day with the average of its own week, so a general rise does not blur it. */
    private suspend fun loadBestDay(station: Station, fuel: FuelType) {
        local.update { it.copy(bestDay = BestDayState.Loading) }
        val today = clock.localNow().date
        val result = runSuspendCatching { history.daily(station, fuel, today) }.fold(
            onSuccess = { points -> BestDayState.Data(differenceByWeekday(points.map { it.date to it.price })) },
            onFailure = { BestDayState.Error }
        )
        local.update { it.copy(bestDay = result) }
    }

    private fun toggleFavorite() {
        val station = repository.knownStation(stationId) ?: return
        val fuel = local.value.fuel ?: exploration.snapshot.value.fuel
        viewModelScope.launch {
            runSuspendCatching { favorites.toggle(station, fuel) }
                .onFailure { e -> local.update { it.copy(error = e.toAppError()) } }
        }
    }

    private fun initialUiState(): StationDetailUiState {
        val station = repository.knownStation(stationId)
        val snapshot = exploration.snapshot.value
        if (station == null) return StationDetailUiState(date = snapshot.date)
        val fuel = local.value.fuel ?: startingFuel(station, snapshot.fuel)
        val position = snapshot.location as? LocationState.Available
        return StationDetailUiState(
            station = station,
            fuel = fuel,
            fillLiters = snapshot.vehicle.fillLitersFor(fuel),
            position = position,
            distanceKm = distanceFrom(position, station),
            date = snapshot.date
        )
    }

    private fun deriveDetail(
        station: Station?,
        selectedFuel: FuelType?,
        snapshot: ExplorationSnapshot
    ): DerivedDetail {
        if (station == null) return DerivedDetail(date = snapshot.date)
        val fuel = selectedFuel ?: startingFuel(station, snapshot.fuel)
        val averages = station.prices.keys.associateWith { averageOf(station, it, snapshot) }
        val position = snapshot.location as? LocationState.Available
        return DerivedDetail(
            station = station,
            fuel = fuel,
            averages = averages,
            comparison = compareStation(station, fuel, averages[fuel], snapshot.stations) { other ->
                distanceFrom(position, other)
            },
            nearby = nearbyPosition(station.id, fuel, station.prices[fuel], snapshot.results, snapshot.fuel),
            fillLiters = snapshot.vehicle.fillLitersFor(fuel),
            lpgVersusBase = lpgVersusBase(station.prices, snapshot.vehicle),
            position = position,
            distanceKm = distanceFrom(position, station),
            date = snapshot.date
        )
    }

    private fun DerivedDetail.toUiState(edited: Local, favorite: Boolean): StationDetailUiState =
        if (station == null) {
            StationDetailUiState(date = date)
        } else {
            StationDetailUiState(
                station = station,
                fuel = fuel,
                averages = averages,
                comparison = comparison,
                nearby = nearby,
                fillLiters = fillLiters,
                lpgVersusBase = lpgVersusBase,
                position = position,
                distanceKm = distanceKm,
                date = date,
                isFavorite = favorite,
                trend = edited.trend,
                bestDay = edited.bestDay,
                error = edited.error
            )
        }

    private fun distanceFrom(position: LocationState.Available?, station: Station): Double? {
        val lat = station.latitude
        val lon = station.longitude
        return if (position != null && lat != null && lon != null) {
            distanceKm(position.latitude, position.longitude, lat, lon)
        } else {
            null
        }
    }

    /** The fuel the detail was opened with or the user was exploring, if the station sells it; otherwise the first one it sells. */
    private fun startingFuel(station: Station, explored: FuelType): FuelType =
        initialFuel?.takeIf { it in station.prices }
            ?: explored.takeIf { it in station.prices }
            ?: station.prices.keys.minByOrNull { it.ordinal }
            ?: explored

    private fun averageOf(station: Station, fuel: FuelType, snapshot: ExplorationSnapshot): ProvincialAverage? =
        provinceAverage(snapshot.stations, station.province, fuel)
            ?: snapshot.provincialAverages[station.provinceId]
                ?.takeIf { fuel == snapshot.fuel && it.samples >= MIN_AVERAGE_SAMPLES }

    private companion object {
        const val MIN_AVERAGE_SAMPLES = 3
    }
}
