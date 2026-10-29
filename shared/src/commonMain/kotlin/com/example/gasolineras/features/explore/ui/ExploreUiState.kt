package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.core.domain.Filters
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.Place
import com.example.gasolineras.core.domain.ProvincialAverage
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.StationItem
import com.example.gasolineras.core.domain.Zone
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.features.explore.domain.AreaDescription
import com.example.gasolineras.features.explore.domain.PlacePrompt
import com.example.gasolineras.features.explore.domain.PriceGroup
import com.example.gasolineras.features.explore.domain.StationSelection
import com.example.gasolineras.features.explore.domain.Suggestions

data class ExploreUiState(
    val loading: Boolean = false,
    /** Showing cache data while the new data is downloaded. */
    val updating: Boolean = false,
    val error: AppError? = null,
    val date: String = "",
    val filters: Filters = Filters(),
    val location: LocationState = LocationState.Unknown,
    val locationOutsideSpain: Boolean = false,
    val availableBrands: List<String> = emptyList(),
    val activeFilters: Int = 0,
    val results: List<StationItem> = emptyList(),
    /** 25th and 75th percentiles of the price among the results, to mark what is cheap and what is expensive. */
    val cheapPrice: Double? = null,
    /** Where the data comes from: "Avila", "Madrid y 3 mas", "toda Espana". */
    val scope: AreaDescription? = null,
    val expensivePrice: Double? = null,
    /** Lowest price among the results (the one announced in the header; cheapPrice is a percentile). */
    val minPrice: Double? = null,
    /** The ties among [results] in the order shown; the list draws a header for each. */
    val priceGroups: List<PriceGroup> = emptyList(),
    /** Where each price stands among [results]. */
    val zone: Zone = Zone(emptyList()),
    val provincialAverages: Map<String, ProvincialAverage> = emptyMap(),
    /** Center chosen with "Search this area"; null = around the user. */
    val area: GeoCoordinate? = null,
    /** Text as typed in the search field (the filter applies it after a short wait). */
    val search: String = "",
    val suggestions: Suggestions = Suggestions(),
    /** Goes up on each profile applied: the screen closes the pending area (the selection is cleared by the ViewModel). */
    val resetCount: Int = 0,
    /** The station the user has chosen, the same in every layout. */
    val selection: StationSelection = StationSelection(),
    val profiles: Profiles? = null,
    /** The filters differ from what the active profile saves. */
    val profileModified: Boolean = false,
    /** There is a point to measure distances from: the user's location or a chosen place or area. */
    val hasSearchPosition: Boolean = false,
    /** The order really applied: [Filters.sortOrder], or price when there is no position. */
    val shownSortOrder: SortOrder = SortOrder.PRICE,
    val placePicker: PlacePickerUiState = PlacePickerUiState()
)

/** The place picker: what it offers, the text typed in it and the places found for that text. */
data class PlacePickerUiState(
    val prompt: PlacePrompt = PlacePrompt.NONE,
    val query: String = "",
    val places: List<Place> = emptyList(),
    val searching: Boolean = false
)
