package com.example.gasolineras.features.lpg.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.StationRepository
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.provincesInRadius
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.error.toAppError
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.distanceKm
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.features.lpg.domain.RefuelOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Search radii offered: LPG is scarce, sometimes you have to look farther. */
val LPG_RADII_KM = listOf(10, 25, 50)

data class LpgUiState(
    val loading: Boolean = false,
    val error: AppError? = null,
    val radiusKm: Int = 25,
    /** Stations with the car's primary fuel within the radius, from the nearest to the farthest. */
    val primary: List<RefuelOption> = emptyList(),
    val lpg: List<RefuelOption> = emptyList()
)

/**
 * Downloads only the provinces of the radius (independent of the list filters: even if the list is on another fuel or
 * at 5 km, here the primary fuel and LPG around must be seen).
 */
class LpgViewModel(private val repository: StationRepository) : ViewModel() {

    private val _state = MutableStateFlow(LpgUiState())
    val state: StateFlow<LpgUiState> = _state.asStateFlow()

    private var position: GeoCoordinate? = null
    private var primaryCar: FuelType = FuelType.GASOLINE_95_E5
    private var stations: List<Station> = emptyList()
    private var loadJob: Job? = null

    fun configure(position: GeoCoordinate?, primaryCar: FuelType) {
        val positionChanged = position != this.position
        this.position = position
        this.primaryCar = primaryCar
        if (positionChanged) load() else recompute()
    }

    fun onRadius(km: Int) {
        _state.update { it.copy(radiusKm = km) }
        load()
    }

    fun load() {
        val p = position ?: return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runSuspendCatching {
                repository.load(LoadArea.Provinces(provincesInRadius(p.lat, p.lon, _state.value.radiusKm.toDouble())))
            }.onSuccess {
                stations = it.stations
                recompute()
                _state.update { s -> s.copy(loading = false) }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, error = e.toAppError()) }
            }
        }
    }

    private fun recompute() {
        val p = position ?: return
        val radius = _state.value.radiusKm.toDouble()
        val primaryCar = primaryCar
        viewModelScope.launch {
            val (gas, lpg) = withContext(Dispatchers.Default) {
                options(p, radius, primaryCar) to options(p, radius, FuelType.LPG)
            }
            _state.update { it.copy(primary = gas, lpg = lpg) }
        }
    }

    private fun options(p: GeoCoordinate, radius: Double, fuel: FuelType): List<RefuelOption> =
        stations.mapNotNull { g ->
            val price = g.prices[fuel] ?: return@mapNotNull null
            val lat = g.latitude ?: return@mapNotNull null
            val lon = g.longitude ?: return@mapNotNull null
            val km = distanceKm(p.lat, p.lon, lat, lon)
            if (km > radius) null else RefuelOption(g, price, km)
        }.sortedBy { it.distanceKm }
}
