package com.example.gasolineras.features.lpg.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.LocationRepository
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationRepository
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.provincesInRadius
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.error.toAppError
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.core.domain.ProfilesRepository
import com.example.gasolineras.core.domain.RefuelsRepository
import com.example.gasolineras.features.lpg.domain.LpgAnalysis
import com.example.gasolineras.features.lpg.domain.LpgOptions
import com.example.gasolineras.features.lpg.domain.lpgAnalysis
import com.example.gasolineras.features.lpg.domain.lpgConsumptions
import com.example.gasolineras.features.lpg.domain.lpgOptions
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Search radii offered: LPG is scarce, sometimes you have to look farther. */
val LPG_RADII_KM = listOf(10, 25, 50)

private const val DEFAULT_RADIUS_KM = 25
private const val DEFAULT_TRIP_KM = 100

/** What happens on the LPG comparison screen. */
sealed interface LpgEvent {
    /** Starts following the user's position. Safe to send more than once. */
    data object ScreenOpened : LpgEvent

    data class RadiusSelected(val km: Int) : LpgEvent

    data object RetryClicked : LpgEvent

    data class TripKmChanged(val km: Int) : LpgEvent

    data class UseRealConsumptionChanged(val enabled: Boolean) : LpgEvent
}

data class LpgUiState(
    /** The active car. */
    val vehicle: Vehicle,
    val hasPosition: Boolean = false,
    val loading: Boolean = false,
    val error: AppError? = null,
    val radiusKm: Int = DEFAULT_RADIUS_KM,
    val tripKm: Int = DEFAULT_TRIP_KM,
    val useRealConsumption: Boolean = true,
    val options: LpgOptions = LpgOptions.EMPTY,
    /** null while there is nothing to compare: the car has no LPG or the position is unknown. */
    val analysis: LpgAnalysis? = null
)

/**
 * Downloads only the provinces of the radius (independent of the list filters: even if the list is on another fuel or
 * at 5 km, here the base fuel and LPG around must be seen).
 */
class LpgViewModel(
    private val repository: StationRepository,
    profiles: ProfilesRepository,
    refuels: RefuelsRepository,
    private val location: LocationRepository
) : ViewModel() {

    private data class Local(
        val position: GeoCoordinate? = null,
        val radiusKm: Int = DEFAULT_RADIUS_KM,
        val tripKm: Int = DEFAULT_TRIP_KM,
        val useReal: Boolean = true,
        val loading: Boolean = false,
        val error: AppError? = null,
        val stations: List<Station> = emptyList(),
        /** Changes with every download, so the options are only recomputed when their inputs change. */
        val stationsVersion: Int = 0
    )

    private data class OptionsKey(val version: Int, val position: GeoCoordinate?, val radiusKm: Int, val fuel: FuelType)

    private val local = MutableStateFlow(Local())
    private var loadJob: Job? = null
    private var started = false
    private var cachedKey: OptionsKey? = null
    private var cachedOptions = LpgOptions.EMPTY

    val uiState: StateFlow<LpgUiState> = combine(local, profiles.profiles, refuels.items) { edited, current, recorded ->
        state(edited, current.active.vehicle, recorded)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        state(local.value, profiles.profiles.value.active.vehicle, refuels.items.value)
    )

    fun onEvent(event: LpgEvent) {
        when (event) {
            LpgEvent.ScreenOpened -> start()
            is LpgEvent.RadiusSelected -> {
                local.update { it.copy(radiusKm = event.km) }
                load()
            }
            LpgEvent.RetryClicked -> load()
            is LpgEvent.TripKmChanged -> local.update { it.copy(tripKm = event.km) }
            is LpgEvent.UseRealConsumptionChanged -> local.update { it.copy(useReal = event.enabled) }
        }
    }

    private fun start() {
        if (started) return
        started = true
        viewModelScope.launch {
            location.state
                .map { (it as? LocationState.Available)?.let { p -> GeoCoordinate(p.latitude, p.longitude) } }
                .distinctUntilChanged()
                .collect { changePosition(it) }
        }
    }

    private fun changePosition(position: GeoCoordinate?) {
        if (position == local.value.position) return
        local.update { it.copy(position = position) }
        load()
    }

    private fun load() {
        val edited = local.value
        val position = edited.position ?: return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            local.update { it.copy(loading = true, error = null) }
            val area = LoadArea.Provinces(provincesInRadius(position.lat, position.lon, edited.radiusKm.toDouble()))
            runSuspendCatching { repository.load(area) }
                .onSuccess { listing ->
                    local.update {
                        it.copy(loading = false, stations = listing.stations, stationsVersion = it.stationsVersion + 1)
                    }
                }
                .onFailure { e -> local.update { it.copy(loading = false, error = e.toAppError()) } }
        }
    }

    private fun state(edited: Local, vehicle: Vehicle, recorded: List<Refuel>): LpgUiState {
        val position = edited.position
        val options = if (position == null) LpgOptions.EMPTY else optionsFor(edited, position, vehicle.baseFuel)
        val analysis = if (vehicle.bifuelLpg && position != null) {
            lpgAnalysis(vehicle, lpgConsumptions(vehicle, recorded, edited.useReal), options, edited.tripKm)
        } else {
            null
        }
        return LpgUiState(
            vehicle = vehicle,
            hasPosition = position != null,
            loading = edited.loading,
            error = edited.error,
            radiusKm = edited.radiusKm,
            tripKm = edited.tripKm,
            useRealConsumption = edited.useReal,
            options = options,
            analysis = analysis
        )
    }

    private fun optionsFor(edited: Local, position: GeoCoordinate, fuel: FuelType): LpgOptions {
        val key = OptionsKey(edited.stationsVersion, position, edited.radiusKm, fuel)
        if (key != cachedKey) {
            cachedOptions = lpgOptions(edited.stations, position, edited.radiusKm.toDouble(), fuel)
            cachedKey = key
        }
        return cachedOptions
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
