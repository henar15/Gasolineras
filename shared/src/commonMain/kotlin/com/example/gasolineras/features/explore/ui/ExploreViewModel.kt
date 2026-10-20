package com.example.gasolineras.features.explore.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.BRAND_OTHERS
import com.example.gasolineras.core.domain.DEFAULT_RADIUS_KM
import com.example.gasolineras.core.domain.Filters
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.OpeningStatus
import com.example.gasolineras.core.domain.Place
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.RoutePlanner
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationRepository
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.openingStatus
import com.example.gasolineras.core.domain.provinceName
import com.example.gasolineras.core.domain.provincesInRadius
import com.example.gasolineras.core.domain.realCost
import com.example.gasolineras.core.domain.savingsVersus
import com.example.gasolineras.core.domain.typicalLiters
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.error.toAppError
import com.example.gasolineras.core.platform.LocationResult
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.distanceKm
import com.example.gasolineras.core.utils.isInSpain
import com.example.gasolineras.core.utils.localNow
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.core.utils.withoutAccents
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlin.time.Clock
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.domain.StationItem
import com.example.gasolineras.core.domain.ProvincialAverage

internal data class Data(
    /** true only if there is nothing to show yet. */
    val loading: Boolean = false,
    /** There is data on screen (from the cache) and a more recent version is being downloaded. */
    val updating: Boolean = false,
    val error: AppError? = null,
    val date: String = "",
    val stations: List<Station> = emptyList(),
    val brands: List<String> = emptyList(),
    /** Where [stations] come from: specific provinces or all Spain. */
    val loadArea: LoadArea? = null
)

/** Distances to each station (same index as [Data.stations]); NaN if there are no coordinates. */
internal class Distances(val position: LocationState.Available?, val km: DoubleArray)

/** If a new GPS reading is closer than this to the previous one, the list is not re-sorted. */
private const val MOVEMENT_THRESHOLD_KM = 0.3

/** Wait before asking Photon: public server, not one request per keystroke. */
private const val PLACES_WAIT_MS = 350L

/** What the order needs besides data and filters: liters of a typical refuel and the time (closed ones). */
private data class ComputationContext(val liters: Double, val now: LocalDateTime)

private data class SearchedPlaces(val places: List<Place> = emptyList(), val searching: Boolean = false)

/** Wait after the last keystroke before filtering 12,000 stations. */
private const val SEARCH_DEBOUNCE_MS = 250L

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class ExploreViewModel(
    private val repository: StationRepository,
    /** Place search (Photon); injected so as not to tie the ViewModel to the network. */
    private val planner: RoutePlanner,
    /** Source of the time the opening clock starts with; tests fix it so as not to depend on the time of day. */
    clock: Clock,
    /** Where the ~12,000 stations are filtered and sorted; tests inject their own dispatcher. */
    private val calculation: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val data = MutableStateFlow(Data(loading = true))
    private val filters = MutableStateFlow(Filters())
    private val location = MutableStateFlow<LocationState>(LocationState.Unknown)
    private val area = MutableStateFlow<GeoCoordinate?>(null)

    /** From where it is filtered, sorted and downloaded: the chosen area or the user. */
    private val center = combine(location, area) { u, z -> effectiveCenter(u, z) }.distinctUntilChanged()

    /** Text as typed (the TextField cannot be delayed). */
    private val _search = MutableStateFlow("")
    val search: StateFlow<String> = _search.asStateFlow()

    /** Distances are only recomputed when the data or the location change, not on every filter. */
    private val distances =
        combine(data, center) { d, c -> computeDistances(d.stations, c) }
            .flowOn(calculation)

    /** Recorded refuels: their average liters is the typical refuel of the Best order. */
    private val refuels = MutableStateFlow<List<Refuel>>(emptyList())

    /** Local time, per minute: decides which stations are closed. */
    private val minute = MutableStateFlow(clock.localNow())

    /** Recomputed when the refuels or the car tank change (vehicle or profile change). */
    private val liters = combine(refuels, filters.map { it.vehicle.tankLiters }.distinctUntilChanged()) { r, dep ->
        typicalLiters(r, dep)
    }.distinctUntilChanged()

    private val computationContext = combine(liters, minute) { l, m -> ComputationContext(l, m) }.distinctUntilChanged()

    private val debouncedSearch = _search
        .debounce { if (it.isEmpty()) 0L else SEARCH_DEBOUNCE_MS }
        .distinctUntilChanged()

    /**
     * Filtering and sorting of ~12,000 stations happen here, off the main thread, and only when the data, the filters
     * or the location change (not on every recomposition).
     */
    val uiState: StateFlow<ExploreUiState> =
        combine(
            data, filters, debouncedSearch, center, combine(distances, computationContext) { dist, ctx -> dist to ctx }
        ) { d, f, b, c, (dist, ctx) ->
            buildUiState(d, f.copy(search = b), c, dist, ctx.liters, ctx.now)
        }
            // The UI paints the user at their real position, not at the center of the area.
            .combine(combine(location, area) { u, z -> u to z }) { s, (u, z) -> s.copy(location = u, area = z) }
            .flowOn(calculation)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = ExploreUiState(loading = true)
            )

    /**
     * Photon places for the current text. Emits immediately (with [SearchedPlaces.searching]) so that the combine of
     * [suggestions] does not hold back the local sections; each keystroke cancels the previous one.
     */
    private val places = _search.map { it.trim() }.distinctUntilChanged().transformLatest { q ->
        if (q.length < MIN_PLACE_CHARS) {
            emit(SearchedPlaces())
            return@transformLatest
        }
        emit(SearchedPlaces(searching = true))
        delay(PLACES_WAIT_MS)
        val activeCenter = effectiveCenter(location.value, area.value) as? LocationState.Available
        // No network or Photon down: the section stays empty, without notice (the user did not ask for it).
        val found = runSuspendCatching {
            planner.searchPlaces(q, activeCenter?.let { GeoCoordinate(it.latitude, it.longitude) })
        }.getOrDefault(emptyList())
        emit(SearchedPlaces(found.take(5)))
    }

    /** Brands and stations come instantly from what is loaded; places are added when they arrive. */
    val suggestions: StateFlow<Suggestions> =
        combine(_search, uiState, places) { text, s, l ->
            val local = localSuggestions(text, s.results, s.availableBrands)
            if (text.trim().length < MIN_SUGGESTION_CHARS) local
            else local.copy(places = l.places, searchingPlaces = l.searching)
        }
            .flowOn(calculation)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Suggestions())

    /**
     * What to download: depends on the location, radius and search. null = not yet known (waiting for the location),
     * so as not to download all Spain and right after only one province.
     */
    private val loadArea = combine(
        center,
        filters.map { it.radiusKm }.distinctUntilChanged(),
        debouncedSearch
    ) { c, radius, text -> computeLoadArea(c, radius, text) }
        .distinctUntilChanged()

    /** Each increment asks to reload the current area; [forceNext] skips the cache. */
    private val reloads = MutableStateFlow(0)
    private var forceNext = false

    init {
        viewModelScope.launch {
            combine(loadArea.filterNotNull(), reloads) { a, _ -> a }.collectLatest { a ->
                val force = forceNext.also { forceNext = false }
                load(a, force)
            }
        }
    }

    // ------------------------------------------------------------------ data

    fun load(force: Boolean = false) {
        forceNext = force
        reloads.update { it + 1 }
    }

    private suspend fun load(loadArea: LoadArea, force: Boolean) {
        data.update {
            if (it.stations.isEmpty()) it.copy(loading = true, error = null)
            else it.copy(updating = true, error = null)
        }
        repository.stations(loadArea, forceNetwork = force).collect { event ->
            event.result
                .onSuccess { listing ->
                    data.value = Data(
                        loading = false,
                        updating = event.stillOnNetwork,
                        date = listing.date,
                        stations = listing.stations,
                        brands = computeBrands(listing.stations),
                        loadArea = loadArea
                    )
                }
                .onFailure { e ->
                    // If there is already data (cache) it is kept and the error is shown as a notice.
                    data.update {
                        it.copy(
                            loading = false,
                            updating = false,
                            error = e.toAppError()
                        )
                    }
                }
        }
    }

    fun errorShown() = data.update { it.copy(error = null) }

    /** From the current list or, if it is not there (opened from a route or the favorites), the last known one. */
    fun stationById(id: String): Station? =
        data.value.stations.firstOrNull { it.id == id } ?: repository.knownStation(id)

    /** Average of the fuel among the stations of the province (minimum 3 samples). */
    fun provinceAverage(province: String, fuel: FuelType): ProvincialAverage? {
        var sum = 0.0
        var samples = 0
        for (g in data.value.stations) {
            if (g.province != province) continue
            val price = g.prices[fuel] ?: continue
            sum += price
            samples++
        }
        return if (samples >= 3) ProvincialAverage(sum / samples, samples) else null
    }

    // ---------------------------------------------------------------- filters

    fun onSearchChange(text: String) {
        _search.value = text
    }

    fun onFuelChange(fuel: FuelType) =
        filters.update { it.copy(fuel = fuel) }

    fun onSortOrderChange(sortOrder: SortOrder) = filters.update { it.copy(sortOrder = sortOrder) }

    fun onVehicleChange(vehicle: Vehicle) = filters.update { it.copy(vehicle = vehicle) }

    /** The typical liters come from here and from the current car tank (recomputed when either changes). */
    fun onRefuels(items: List<Refuel>) {
        refuels.value = items
    }

    fun onMinute(now: LocalDateTime) {
        minute.value = now
    }

    fun onRadiusChange(radiusKm: Int?) = filters.update { it.copy(radiusKm = radiusKm) }

    fun onMaxPriceChange(maxPrice: Double?) = filters.update { it.copy(maxPrice = maxPrice) }

    fun onOnly24hChange(only24h: Boolean) = filters.update { it.copy(only24h = only24h) }

    fun onBrandToggle(brand: String) = filters.update { f ->
        f.copy(brands = if (brand in f.brands) f.brands - brand else f.brands + brand)
    }

    /** "Only Repsol": filters by that brand and leaves the search field free. */
    fun onBrandSuggestion(brand: String) {
        _search.value = ""
        filters.update { it.copy(brands = setOf(brand)) }
    }

    /** A Photon place: searched around it, as with "Search this area". */
    fun onPlaceSuggestion(place: Place) {
        _search.value = ""
        onSearchArea(place.point)
    }

    /**
     * Last applied profile: lives in the ViewModel so rotating does not re-apply the profile and wipe what was
     * explored.
     */
    private var appliedProfile: VehicleProfile? = null

    private val _resets = MutableStateFlow(0)

    /**
     * Goes up on each [applyProfile] (profile change, its preferences or return after a while away). The screen
     * observes it to close the detail, selection and pending area, also after process death.
     */
    val resets: StateFlow<Int> = _resets.asStateFlow()

    /** Goes back to the profile: default filters with its fuel, order, radius, brands and car; no text or area. */
    fun applyProfile(profile: VehicleProfile) {
        appliedProfile = profile
        pendingSave = null
        _resets.update { it + 1 }
        _search.value = ""
        area.value = null
        filters.value = Filters(
            fuel = profile.search.fuel,
            sortOrder = profile.search.sortOrder,
            radiusKm = profile.search.radiusKm,
            brands = profile.search.brands,
            vehicle = profile.vehicle
        )
    }

    /** What the "Unsaved changes" bar has just saved; consumed by the next [syncProfile]. */
    private var pendingSave: PendingSave? = null

    /**
     * Announces that [search] is going to be saved into profile [id] (null = a new one, whose id is not yet known)
     * and activated. Call it BEFORE writing to the repository: that way the profile change that arrives afterwards
     * only updates the car and does not wipe what the user is exploring.
     */
    fun markSaved(id: String?, search: SearchPreferences) {
        pendingSave = PendingSave(id, search)
    }

    /**
     * Follows the active profile: if the profile or its preferences change, it is applied fully (text, area and
     * detail included); if only the car changes, or it comes from a bar save ([markSaved]), the car is updated
     * without touching what the user is exploring.
     */
    fun syncProfile(profile: VehicleProfile) {
        val brand = pendingSave
        // Always consumed: a mark that does not match (e.g. a save that changed nothing and emitted nothing) must not
        // slip into a later profile change.
        pendingSave = null
        when (profileChange(appliedProfile, profile, brand)) {
            ProfileChange.APPLY -> applyProfile(profile)
            ProfileChange.VEHICLE_ONLY -> {
                appliedProfile = profile
                onVehicleChange(profile.vehicle)
            }
            ProfileChange.NONE -> appliedProfile = profile
        }
    }

    /** Resets the filters, keeping fuel and order. */
    fun clearFilters() {
        _search.value = ""
        filters.update { Filters(fuel = it.fuel, sortOrder = it.sortOrder, vehicle = it.vehicle) }
    }

    // -------------------------------------------------------------- location

    /** Searches around a point on the map instead of around the user. */
    fun onSearchArea(point: GeoCoordinate) {
        area.value = point
    }

    fun onBackToMyLocation() {
        area.value = null
    }

    fun onLocationRequested() {
        // If there is already a position it is kept while the new one arrives (no jumps in the list).
        if (location.value !is LocationState.Available) location.value = LocationState.Requesting
    }

    /** May be called twice per request: last known position and then the fresh one. */
    fun onLocationResult(result: LocationResult) {
        val actual = location.value as? LocationState.Available
        location.value = when (result) {
            is LocationResult.Ok -> {
                if (actual != null &&
                    distanceKm(actual.latitude, actual.longitude, result.latitude, result.longitude) <
                    MOVEMENT_THRESHOLD_KM
                ) {
                    return
                }
                LocationState.Available(result.latitude, result.longitude)
            }

            LocationResult.PermissionDenied -> LocationState.Denied
            // A failed fresh reading does not erase a position we already have.
            LocationResult.Unavailable -> actual ?: LocationState.Unavailable
        }
    }
}

internal enum class ProfileChange { APPLY, VEHICLE_ONLY, NONE }

/** Saved from the bar: [id] null = new profile (the id is generated by the repository). */
internal data class PendingSave(val id: String?, val search: SearchPreferences)

/**
 * What to do when [fresh] arrives having applied [previous] (by equality: the repository may re-emit copies).
 * Changing profile or preferences always applies, even if the preferences coincide with those of Explore, unless it
 * comes from a bar [saved]: then only the car is updated, so as not to wipe text, area, maximum price or 24 h. The
 * mark matches if its search is the new profile's and its id is its own, or it is null (new profile) and the profile
 * is a different one from the applied one.
 */
internal fun profileChange(previous: VehicleProfile?, fresh: VehicleProfile, saved: PendingSave?): ProfileChange = when {
    previous == null -> ProfileChange.APPLY
    previous.id != fresh.id || previous.search != fresh.search -> {
        val home = saved != null && saved.search == fresh.search &&
            (saved.id == fresh.id || (saved.id == null && fresh.id != previous.id))
        if (home) ProfileChange.VEHICLE_ONLY else ProfileChange.APPLY
    }
    previous.vehicle != fresh.vehicle -> ProfileChange.VEHICLE_ONLY
    else -> ProfileChange.NONE
}

private fun computeBrands(stations: List<Station>): List<String> {
    val count = stations.groupingBy { it.brand }.eachCount()
    val knownOnes = count.entries
        .filter { it.key != BRAND_OTHERS }
        .sortedByDescending { it.value }
        .map { it.key }
    return if (BRAND_OTHERS in count) knownOnes + BRAND_OTHERS else knownOnes
}

/**
 * With location and radius: only the provinces that touch the circle. Text search, "All" radius or no location: all
 * Spain. While waiting for the location: null (not loaded yet).
 */
internal fun computeLoadArea(u: LocationState, radiusKm: Int?, search: String): LoadArea? = when {
    search.isNotBlank() -> LoadArea.All
    u is LocationState.Unknown || u is LocationState.Requesting -> null
    u is LocationState.Available && radiusKm != null ->
        provincesInRadius(u.latitude, u.longitude, radiusKm.toDouble())
            .takeIf { it.isNotEmpty() } // outside Spain it touches none: falls back to all
            ?.let { LoadArea.Provinces(it) } ?: LoadArea.All
    else -> LoadArea.All
}

/** "Avila", "Madrid y 3 mas" or "toda Espana", for the header. */
internal fun describeLoadArea(loadArea: LoadArea?): String? = when (loadArea) {
    null -> null
    LoadArea.All -> "toda Espa\u00f1a"
    is LoadArea.Provinces -> {
        val names = loadArea.ids.mapNotNull { provinceName(it) }.map { it.titleFormat() }.sorted()
        when (names.size) {
            0 -> null
            1 -> names[0]
            2 -> "${names[0]} y ${names[1]}"
            else -> "${names[0]} y ${names.size - 1} m\u00e1s"
        }
    }
}

internal fun computeDistances(stations: List<Station>, u: LocationState): Distances {
    val position = u as? LocationState.Available ?: return Distances(null, DoubleArray(0))
    val km = DoubleArray(stations.size) { i ->
        val lat = stations[i].latitude
        val lon = stations[i].longitude
        if (lat != null && lon != null) distanceKm(position.latitude, position.longitude, lat, lon)
        else Double.NaN
    }
    return Distances(position, km)
}

internal fun buildUiState(
    d: Data,
    f: Filters,
    u: LocationState,
    dist: Distances = computeDistances(d.stations, u),
    typicalLiters: Double,
    now: LocalDateTime
): ExploreUiState {
    val position = u as? LocationState.Available
    // combine may deliver distances from a previous emission: they are only valid if they match.
    val km = dist.km.takeIf { dist.position == position && it.size == d.stations.size }
    val text = f.search.trim()
    val normalizedText = withoutAccents(text)
    // If the user searches by text, the radius is not applied (they may be looking for another city).
    val radius = if (position != null && text.isEmpty()) f.radiusKm?.toDouble() else null
    val maxPrice = f.maxPrice

    val consumption = f.vehicle.consumptionL100
    // Many stations share a schedule ("L-D: 24H", "L-D: 06:00-22:00"...): it is parsed once per distinct text and
    // only for those that pass the filters, not 12,000 regexes per recompute.
    val closedBySchedule = HashMap<String, Boolean>()

    val results = ArrayList<StationItem>()
    d.stations.forEachIndexed { i, g ->
        val price = g.prices[f.fuel] ?: return@forEachIndexed
        if (maxPrice != null && price > maxPrice) return@forEachIndexed
        if (f.only24h && !g.opens24h) return@forEachIndexed
        if (f.brands.isNotEmpty() && g.brand !in f.brands) return@forEachIndexed
        if (text.isNotEmpty() && !g.isMatch(text, normalizedText)) return@forEachIndexed

        val distance: Double? = when {
            position == null -> null
            km != null -> km[i].takeUnless { it.isNaN() }
            else -> {
                val lat = g.latitude
                val lon = g.longitude
                if (lat != null && lon != null) {
                    distanceKm(position.latitude, position.longitude, lat, lon)
                } else {
                    null
                }
            }
        }
        if (radius != null && (distance == null || distance > radius)) return@forEachIndexed

        val closed = closedBySchedule.getOrPut(g.schedule) {
            openingStatus(g.schedule, now) is OpeningStatus.Closed
        }
        val cost = distance?.let { realCost(price, it, typicalLiters, consumption) }
        results.add(StationItem(g, price, distance, closed = closed, realCost = cost))
    }

    // Reference: the nearest open one with a cost. The savings of the others are measured against it.
    val reference = results.filter { !it.closed && it.realCost != null }.minByOrNull { it.distanceKm!! }
    if (reference != null) {
        val referenceCost = reference.realCost!!
        for (i in results.indices) {
            val it = results[i]
            results[i] = when {
                it === reference -> it.copy(isReference = true)
                it.realCost != null -> it.copy(savings = savingsVersus(referenceCost, it.realCost))
                else -> it
            }
        }
    }

    // Without location it cannot be sorted by distance: falls back to price.
    val sortOrder = if (position == null) SortOrder.PRICE else f.sortOrder
    when (sortOrder) {
        SortOrder.PRICE -> results.sortWith(
            compareBy<StationItem>({ it.price }, { it.distanceKm ?: Double.MAX_VALUE })
        )

        SortOrder.DISTANCE -> results.sortWith(
            compareBy<StationItem>({ it.distanceKm ?: Double.MAX_VALUE }, { it.price })
        )

        SortOrder.BEST -> results.sortWith(
            compareBy<StationItem>({ it.realCost ?: Double.MAX_VALUE }, { it.distanceKm ?: Double.MAX_VALUE })
        )
    }
    // Closed ones last, keeping the order of each group (sortWith is stable).
    results.sortWith(compareBy { it.closed })

    var activeOnes = 0
    if (f.maxPrice != null) activeOnes++
    if (f.only24h) activeOnes++
    if (f.brands.isNotEmpty()) activeOnes++
    if (f.radiusKm != DEFAULT_RADIUS_KM) activeOnes++

    // Price quartiles of the results: to mark what is cheap and expensive in the list.
    val prices = results.map { it.price }.sorted()

    val accumulator = mutableMapOf<String, Pair<Double, Int>>()
    for (g in d.stations) {
        val provId = g.provinceId.takeIf { it.isNotBlank() } ?: continue
        val price = g.prices[f.fuel] ?: continue
        val actual = accumulator[provId]
        if (actual == null) {
            accumulator[provId] = Pair(price, 1)
        } else {
            accumulator[provId] = Pair(actual.first + price, actual.second + 1)
        }
    }
    val averages = accumulator.mapValues { (_, v) ->
        ProvincialAverage(average = v.first / v.second, samples = v.second)
    }

    return ExploreUiState(
        loading = d.loading,
        updating = d.updating,
        error = d.error,
        date = d.date,
        filters = f,
        location = u,
        locationOutsideSpain = position != null && !isInSpain(position.latitude, position.longitude),
        availableBrands = d.brands,
        activeFilters = activeOnes,
        results = results,
        scope = describeLoadArea(d.loadArea),
        cheapPrice = prices.getOrNull(prices.size / 4),
        expensivePrice = prices.getOrNull(prices.size * 3 / 4),
        minPrice = prices.firstOrNull(),
        provincialAverages = averages
    )
}
