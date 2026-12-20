package com.example.gasolineras.features.explore.ui

import kotlinx.coroutines.flow.first
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.ExplorationRepository
import com.example.gasolineras.core.domain.ExplorationSnapshot
import com.example.gasolineras.core.domain.Filters
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.LocationRepository
import com.example.gasolineras.core.domain.LocationResult
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.domain.Place
import com.example.gasolineras.core.domain.ProfilesRepository
import com.example.gasolineras.core.domain.RefuelsRepository
import com.example.gasolineras.core.domain.RoutePlanner
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationRepository
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.domain.isModified
import com.example.gasolineras.core.domain.preferencesOf
import com.example.gasolineras.core.domain.shouldReturnToProfile
import com.example.gasolineras.core.domain.typicalLiters
import com.example.gasolineras.core.domain.withFuel
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.error.toAppError
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.localNow
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.features.explore.domain.Distances
import com.example.gasolineras.features.explore.domain.MIN_PLACE_CHARS
import com.example.gasolineras.features.explore.domain.MIN_SUGGESTION_CHARS
import com.example.gasolineras.features.explore.domain.PickerMemory
import com.example.gasolineras.features.explore.domain.PendingSave
import com.example.gasolineras.features.explore.domain.placePrompt
import com.example.gasolineras.features.explore.domain.ProfileChange
import com.example.gasolineras.features.explore.domain.StationSelection
import com.example.gasolineras.features.explore.domain.Suggestions
import com.example.gasolineras.features.explore.domain.computeBrands
import com.example.gasolineras.features.explore.domain.computeDistances
import com.example.gasolineras.features.explore.domain.computeLoadArea
import com.example.gasolineras.features.explore.domain.describeLoadArea
import com.example.gasolineras.features.explore.domain.effectiveCenter
import com.example.gasolineras.features.explore.domain.explore
import com.example.gasolineras.features.explore.domain.localSuggestions
import com.example.gasolineras.features.explore.domain.profileChange
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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

/** What happens on the Explore screen (and the app around it: profile, clock and lifecycle). */
sealed interface ExploreEvent {
    /** Changes what the list shows: text, fuel, order, radius, price, hours and brands. */
    sealed interface Filter : ExploreEvent

    /** Concerns the active car profile or the app lifecycle around it. */
    sealed interface Profile : ExploreEvent

    /** Starts following the profile and loading the area. Safe to send more than once. */
    data object ScreenOpened : ExploreEvent

    data class ReloadRequested(val force: Boolean = false) : ExploreEvent

    data object ErrorShown : ExploreEvent

    data class SearchChanged(val text: String) : Filter

    data class FuelSelected(val fuel: FuelType) : Filter

    data class SortOrderSelected(val sortOrder: SortOrder) : Filter

    data class RadiusSelected(val radiusKm: Int?) : Filter

    data class MaxPriceChanged(val maxPrice: Double?) : Filter

    data class Only24hChanged(val only24h: Boolean) : Filter

    data class BrandToggled(val brand: String) : Filter

    /** "Only Repsol": filters by that brand and leaves the search field free. */
    data class BrandSuggestionPicked(val brand: String) : Filter

    /** A Photon place: searched around it, as with "Search this area". */
    data class PlaceSuggestionPicked(val place: Place) : ExploreEvent

    data object FiltersCleared : Filter

    /** The place picker offered when there is no location (and the chip that reopens it). */
    sealed interface PlacePicker : ExploreEvent

    /** Text typed in the picker; it searches places only, it never filters the list. */
    data class PlaceQueryChanged(val text: String) : PlacePicker

    data object PlacePickerDismissed : PlacePicker

    data object NoLocationChipClicked : PlacePicker

    /** Searches around a point on the map instead of around the user. */
    data class AreaSearched(val point: GeoCoordinate) : ExploreEvent

    data object BackToMyLocation : ExploreEvent

    data object LocationRequested : ExploreEvent

    data class LocationResultReceived(val result: LocationResult) : ExploreEvent

    /** Local time, per minute: decides which stations are closed. */
    data class MinuteChanged(val now: LocalDateTime) : ExploreEvent

    /** Goes back to the active profile: its filters, no text or area. */
    data object ProfileRestored : Profile

    data class ProfileActivated(val id: String) : Profile

    /** The "Unsaved changes" bar saves the current search into profile [id] and activates it. */
    data class SavedToProfile(val id: String) : Profile

    /** The bar creates a profile with the active one's car and the current search, and activates it. */
    data class SavedAsNewProfile(val name: String, val type: VehicleType) : Profile

    /** The app went to the background. */
    data object AppStopped : Profile

    /** The app came back: after a while away Explore goes back to the active profile. */
    data object AppStarted : Profile

    /**
     * The station the user has chosen. The events say what happened, not where it is painted: the window size decides
     * that (detail in the sheet or in the right pane), so a rotation keeps the same selection.
     */
    sealed interface Selection : ExploreEvent

    /** A pin on the map: marks the station (its card goes in the sheet) and closes any open detail. */
    data class StationSelected(val id: String) : Selection

    /** A list row or a link from another detail: marks the station and opens its detail. */
    data class DetailOpened(val id: String) : Selection

    /** The detail closes; the station stays marked. */
    data object DetailClosed : Selection

    data object SelectionCleared : Selection
}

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

/** Wait before asking Photon: public server, not one request per keystroke. */
private const val PLACES_WAIT_MS = 350L

/** What the order needs besides data and filters: liters of a typical refuel and the time (closed ones). */
private data class ComputationContext(val liters: Double, val now: LocalDateTime)

private data class SearchedPlaces(val places: List<Place> = emptyList(), val searching: Boolean = false)

/** Wait after the last keystroke before filtering 12,000 stations. */
private const val SEARCH_DEBOUNCE_MS = 250L
private const val STOP_TIMEOUT_MS = 5_000L
private const val MAX_PLACES = 5

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class ExploreViewModel(
    private val repository: StationRepository,
    /** Place search (Photon); injected so as not to tie the ViewModel to the network. */
    private val planner: RoutePlanner,
    private val profiles: ProfilesRepository,
    refuels: RefuelsRepository,
    private val locationRepository: LocationRepository,
    private val exploration: ExplorationRepository,
    /** Source of the time the opening clock starts with; tests fix it so as not to depend on the time of day. */
    private val clock: Clock,
    /** Where the ~12,000 stations are filtered and sorted; tests inject their own dispatcher. */
    private val calculation: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val data = MutableStateFlow(Data(loading = true))
    private val filters = MutableStateFlow(Filters())
    private val location: StateFlow<LocationState> = locationRepository.state
    private val area = MutableStateFlow<GeoCoordinate?>(null)

    /** From where it is filtered, sorted and downloaded: the chosen area or the user. */
    private val center = combine(location, area) { u, z -> effectiveCenter(u, z) }.distinctUntilChanged()

    /** Text as typed (the TextField cannot be delayed). */
    private val search = MutableStateFlow("")

    /** Distances are only recomputed when the data or the location change, not on every filter. */
    private val distances = combine(data, center) { d, c -> computeDistances(d.stations, c) }.flowOn(calculation)

    /** Local time, per minute: decides which stations are closed. */
    private val minute = MutableStateFlow(clock.localNow())

    /** Recomputed when the refuels, the fuel or the car change (vehicle or profile change). */
    private val liters =
        combine(refuels.items, filters.map { it.fuel to it.vehicle }.distinctUntilChanged()) { r, (fuel, vehicle) ->
            typicalLiters(r, fuel, vehicle)
        }.distinctUntilChanged()

    private val computationContext = combine(liters, minute) { l, m -> ComputationContext(l, m) }.distinctUntilChanged()

    private val debouncedSearch = search
        .debounce { if (it.isEmpty()) 0L else SEARCH_DEBOUNCE_MS }
        .distinctUntilChanged()

    /**
     * Filtering and sorting of ~12,000 stations happen here, off the main thread, and only when the data, the filters
     * or the location change (not on every recomposition).
     */
    private val results: StateFlow<ExploreUiState> =
        combine(
            data, filters, debouncedSearch, center, combine(distances, computationContext) { dist, ctx -> dist to ctx }
        ) { d, f, text, c, (dist, ctx) ->
            buildUiState(d, f.copy(search = text), c, dist, ctx.liters, ctx.now)
        }
            // The UI paints the user at their real position, not at the center of the area.
            .combine(combine(location, area) { u, z -> u to z }) { s, (u, z) -> s.copy(location = u, area = z) }
            .flowOn(calculation)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ExploreUiState(loading = true))

    /**
     * Photon places for the current text. Emits immediately (with [SearchedPlaces.searching]) so that the combine of
     * [suggestions] does not hold back the local sections; each keystroke cancels the previous one.
     */
    private val places = photonPlaces(search)

    /** Text typed in the place picker: a different flow from [search], which would also filter the list. */
    private val placeQuery = MutableStateFlow("")

    /** What the session remembers about the place picker (memory only, nothing is persisted). */
    private val pickerMemory = MutableStateFlow(PickerMemory())

    private val placePicker = combine(
        location, area, pickerMemory, placeQuery, photonPlaces(placeQuery)
    ) { l, a, memory, query, found ->
        PlacePickerUiState(placePrompt(l, a, memory), query, found.places, found.searching)
    }

    /** Brands and stations come instantly from what is loaded; places are added when they arrive. */
    private val suggestions: StateFlow<Suggestions> =
        combine(search, results, places) { text, s, l ->
            val local = localSuggestions(text, s.results, s.availableBrands)
            if (text.trim().length < MIN_SUGGESTION_CHARS) {
                local
            } else {
                local.copy(places = l.places, searchingPlaces = l.searching)
            }
        }
            .flowOn(calculation)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), Suggestions())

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

    private data class ReloadRequest(val seq: Int = 0, val force: Boolean = false)

    /** Each increment asks to reload the current area; [ReloadRequest.force] skips the cache once. */
    private val reloads = MutableStateFlow(ReloadRequest())
    private var started = false

    /** Goes up on each profile applied; the screen observes it to close the pending area. */
    private val resetCount = MutableStateFlow(0)

    /** The chosen station: one for every layout, it survives rotation and a change of window size. */
    private val selection = MutableStateFlow(StationSelection())

    /** Last applied profile: lives here so rotating does not re-apply the profile and wipe what was explored. */
    private var appliedProfile: VehicleProfile? = null

    /** What the "Unsaved changes" bar has just saved; consumed by the next profile sync. */
    private var pendingSave: PendingSave? = null

    /** When the app went to the background; null while it is in the foreground. */
    private var exitMs: Long? = null

    val uiState: StateFlow<ExploreUiState> = combine(
        results, suggestions, search, combine(resetCount, selection, placePicker, ::Triple), profiles.profiles
    ) { s, sg, text, (resets, chosen, picker), all ->
        s.copy(
            search = text,
            suggestions = sg,
            resetCount = resets,
            selection = chosen,
            placePicker = picker,
            profiles = all,
            profileModified = isModified(all.active, s.filters)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ExploreUiState(loading = true))

    fun onEvent(event: ExploreEvent) {
        when (event) {
            ExploreEvent.ScreenOpened -> start()
            is ExploreEvent.ReloadRequested -> reload(event.force)
            ExploreEvent.ErrorShown -> data.update { it.copy(error = null) }
            is ExploreEvent.LocationResultReceived -> locationRepository.onResult(event.result)
            ExploreEvent.LocationRequested -> locationRepository.onRequested()
            is ExploreEvent.MinuteChanged -> minute.value = event.now
            is ExploreEvent.PlaceSuggestionPicked -> pickPlace(event.place)
            is ExploreEvent.AreaSearched -> area.value = event.point
            ExploreEvent.BackToMyLocation -> area.value = null
            is ExploreEvent.Filter -> onFilter(event)
            is ExploreEvent.PlacePicker -> onPlacePicker(event)
            is ExploreEvent.Profile -> onProfile(event)
            is ExploreEvent.Selection -> onSelection(event)
        }
    }

    private fun onSelection(event: ExploreEvent.Selection) {
        selection.update { current ->
            when (event) {
                is ExploreEvent.StationSelected -> current.selected(event.id)
                is ExploreEvent.DetailOpened -> current.detailOpened(event.id)
                ExploreEvent.DetailClosed -> current.detailClosed()
                ExploreEvent.SelectionCleared -> current.cleared()
            }
        }
    }

    private fun onPlacePicker(event: ExploreEvent.PlacePicker) {
        when (event) {
            is ExploreEvent.PlaceQueryChanged -> placeQuery.value = event.text
            ExploreEvent.PlacePickerDismissed -> closePicker()
            ExploreEvent.NoLocationChipClicked -> pickerMemory.update { it.copy(reopened = true) }
        }
    }

    private fun onFilter(event: ExploreEvent.Filter) {
        when (event) {
            is ExploreEvent.SearchChanged -> search.value = event.text
            is ExploreEvent.FuelSelected -> filters.update { it.withFuel(event.fuel) }
            is ExploreEvent.SortOrderSelected -> filters.update { it.copy(sortOrder = event.sortOrder) }
            is ExploreEvent.RadiusSelected -> filters.update { it.copy(radiusKm = event.radiusKm) }
            is ExploreEvent.MaxPriceChanged -> filters.update { it.copy(maxPrice = event.maxPrice) }
            is ExploreEvent.Only24hChanged -> filters.update { it.copy(only24h = event.only24h) }
            is ExploreEvent.BrandToggled -> toggleBrand(event.brand)
            is ExploreEvent.BrandSuggestionPicked -> pickBrand(event.brand)
            ExploreEvent.FiltersCleared -> clearFilters()
        }
    }

    private fun onProfile(event: ExploreEvent.Profile) {
        when (event) {
            ExploreEvent.ProfileRestored -> restoreProfile()
            is ExploreEvent.ProfileActivated -> writeProfiles { profiles.activate(event.id) }
            is ExploreEvent.SavedToProfile -> saveToProfile(event.id)
            is ExploreEvent.SavedAsNewProfile -> saveAsNew(event.name, event.type)
            ExploreEvent.AppStopped -> exitMs = clock.now().toEpochMilliseconds()
            ExploreEvent.AppStarted -> returnFromBackground()
        }
    }

    // ------------------------------------------------------------------ data

    /**
     * Photon places for the text in [query]. Emits immediately (with [SearchedPlaces.searching]) so that the combines
     * do not hold back the rest; each keystroke cancels the previous search.
     */
    private fun photonPlaces(query: Flow<String>): Flow<SearchedPlaces> =
        query.map { it.trim() }.distinctUntilChanged().transformLatest { q ->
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
            emit(SearchedPlaces(found.take(MAX_PLACES)))
        }

    /** Follows the profile and loads the area. The work lives as long as the ViewModel; it starts only once. */
    private fun start() {
        if (started) return
        started = true
        // Only the active profile matters: creating one before activating it must not look like a change of profile.
        viewModelScope.launch {
            profiles.profiles.map { it.active }.distinctUntilChanged().collect { syncProfile(it) }
        }
        // The detail reads the loaded stations, the fuel, the tank and the location of what the user is exploring.
        viewModelScope.launch { results.collect { exploration.publish(snapshotOf(it)) } }
        viewModelScope.launch {
            var handledSeq = 0
            combine(loadArea.filterNotNull(), reloads) { a, req -> a to req }.collectLatest { (a, req) ->
                val force = req.force && req.seq != handledSeq
                handledSeq = req.seq
                load(a, force)
            }
        }
    }

    private fun snapshotOf(s: ExploreUiState) = ExplorationSnapshot(
        fuel = s.filters.fuel,
        vehicle = s.filters.vehicle,
        location = s.location,
        date = s.date,
        results = s.results,
        provincialAverages = s.provincialAverages,
        stations = data.value.stations
    )

    private fun reload(force: Boolean) {
        reloads.update { ReloadRequest(it.seq + 1, force) }
    }

    private suspend fun load(loadArea: LoadArea, force: Boolean) {
        data.update {
            if (it.stations.isEmpty()) it.copy(loading = true, error = null) else it.copy(updating = true, error = null)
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
                // If there is already data (cache) it is kept and the error is shown as a notice.
                .onFailure { e -> data.update { it.copy(loading = false, updating = false, error = e.toAppError()) } }
        }
    }

    // ---------------------------------------------------------------- filters

    private fun toggleBrand(brand: String) = filters.update { f ->
        f.copy(brands = if (brand in f.brands) f.brands - brand else f.brands + brand)
    }

    private fun pickBrand(brand: String) {
        search.value = ""
        filters.update { it.copy(brands = setOf(brand)) }
    }

    private fun searchAround(point: GeoCoordinate) {
        search.value = ""
        area.value = point
    }

    /** A Photon place, from the main search field or from the picker: the list is measured from it. */
    private fun pickPlace(place: Place) {
        searchAround(place.point)
        closePicker()
    }

    /** The picker is closed for the rest of the session (a chip offers it again) and its text is forgotten. */
    private fun closePicker() {
        pickerMemory.value = PickerMemory(offered = true)
        placeQuery.value = ""
    }

    /** Resets the filters, keeping fuel and order. */
    private fun clearFilters() {
        search.value = ""
        filters.update { Filters(fuel = it.fuel, sortOrder = it.sortOrder, vehicle = it.vehicle) }
    }

    // ---------------------------------------------------------------- profile

    /**
     * Goes back to the profile: default filters with its fuel, order, radius, brands and car; no text, and no area
     * unless the user has no location of their own (then the picked place is the position and stays).
     */
    private fun applyProfile(profile: VehicleProfile) {
        appliedProfile = profile
        pendingSave = null
        resetCount.update { it + 1 }
        selection.value = StationSelection()
        search.value = ""
        // Without the user's own location the picked place is the position, not a filter of the profile: it stays.
        if (location.value is LocationState.Available) area.value = null
        filters.value = Filters(
            fuel = profile.search.fuel,
            sortOrder = profile.search.sortOrder,
            radiusKm = profile.search.radiusKm,
            brands = profile.search.brands,
            vehicle = profile.vehicle
        )
    }

    /**
     * Follows the active profile: if the profile or its preferences change, it is applied fully (text, area and
     * detail included); if only the car changes, or it comes from a bar save, the car is updated without touching what
     * the user is exploring.
     */
    private fun syncProfile(profile: VehicleProfile) {
        val saved = pendingSave
        // Always consumed: a mark that does not match (e.g. a save that changed nothing and emitted nothing) must not
        // slip into a later profile change.
        pendingSave = null
        when (profileChange(appliedProfile, profile, saved)) {
            ProfileChange.APPLY -> applyProfile(profile)
            ProfileChange.VEHICLE_ONLY -> {
                appliedProfile = profile
                filters.update { it.copy(vehicle = profile.vehicle) }
            }
            ProfileChange.NONE -> appliedProfile = profile
        }
    }

    /**
     * Announces that [search] is going to be saved into profile [id] (null = a new one) BEFORE writing to the
     * repository: that way the profile change that arrives afterwards only updates the car and does not wipe what the
     * user is exploring.
     */
    private fun markSaved(id: String?, search: SearchPreferences) {
        pendingSave = PendingSave(id, search)
    }

    private fun saveToProfile(id: String) {
        val saved = preferencesOf(filters.value)
        writeProfiles {
            val profile = profiles.profiles.first().items.firstOrNull { it.id == id } ?: return@writeProfiles
            markSaved(id, saved)
            profiles.refreshAndActivate(profile.copy(search = saved))
        }
    }

    private fun saveAsNew(name: String, type: VehicleType) {
        val saved = preferencesOf(filters.value)
        writeProfiles {
            markSaved(null, saved)
            profiles.createAndActivate(name, type, profiles.profiles.first().active.vehicle, saved)
        }
    }

    private fun restoreProfile() {
        viewModelScope.launch { applyProfile(profiles.profiles.first().active) }
    }

    private fun returnFromBackground() {
        val away = shouldReturnToProfile(exitMs, clock.now().toEpochMilliseconds())
        exitMs = null
        if (away) restoreProfile()
    }

    /**
     * Runs a change to the profiles. If it fails, nothing was saved: the "saved" announcement is dropped (the next
     * change of profile is a real one) and the error reaches the state like any other.
     */
    private fun writeProfiles(change: suspend () -> Unit) {
        viewModelScope.launch {
            runSuspendCatching { change() }.onFailure { e ->
                pendingSave = null
                data.update { it.copy(error = e.toAppError()) }
            }
        }
    }
}

internal fun buildUiState(
    d: Data,
    f: Filters,
    u: LocationState,
    dist: Distances = computeDistances(d.stations, u),
    typicalLiters: Double,
    now: LocalDateTime
): ExploreUiState {
    val exploration = explore(d.stations, f, u, dist, typicalLiters, now)
    return ExploreUiState(
        loading = d.loading,
        updating = d.updating,
        error = d.error,
        date = d.date,
        filters = f,
        location = u,
        locationOutsideSpain = exploration.locationOutsideSpain,
        availableBrands = d.brands,
        activeFilters = exploration.activeFilters,
        results = exploration.results,
        scope = describeLoadArea(d.loadArea),
        cheapPrice = exploration.cheapPrice,
        expensivePrice = exploration.expensivePrice,
        minPrice = exploration.minPrice,
        priceGroups = exploration.priceGroups,
        zone = exploration.zone,
        provincialAverages = exploration.provincialAverages,
        hasSearchPosition = u is LocationState.Available,
        shownSortOrder = exploration.sortOrder
    )
}
