package com.example.gasolineras.features.explore.domain

import com.example.gasolineras.core.domain.BRAND_OTHERS
import com.example.gasolineras.core.domain.DEFAULT_RADIUS_KM
import com.example.gasolineras.core.domain.Filters
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.domain.OpeningStatus
import com.example.gasolineras.core.domain.ProvincialAverage
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationItem
import com.example.gasolineras.core.domain.Zone
import com.example.gasolineras.core.domain.isSoldByLiter
import com.example.gasolineras.core.domain.openingStatus
import com.example.gasolineras.core.domain.priceBands
import com.example.gasolineras.core.domain.realCost
import com.example.gasolineras.core.domain.savingsVersus
import com.example.gasolineras.core.utils.distanceKm
import com.example.gasolineras.core.utils.isInSpain
import com.example.gasolineras.core.utils.withoutAccents
import kotlinx.datetime.LocalDateTime

/** Distances to each station (same index as the stations list); NaN if there are no coordinates. */
class Distances(
    val position: LocationState.Available?,
    val km: DoubleArray,
    val stations: List<Station> = emptyList()
)

/** What filtering and sorting the stations produces. */
data class Exploration(
    val results: List<StationItem>,
    /** How many of the optional filters (maximum price, 24 h, brands, radius) are not at their default. */
    val activeFilters: Int,
    /** 25th and 75th percentiles of the price among the results, to mark what is cheap and what is expensive. */
    val cheapPrice: Double?,
    val expensivePrice: Double?,
    /** Lowest price among the results (the one announced in the header). */
    val minPrice: Double?,
    /** The ties in [results], as they are sorted ([SortOrder.BEST] has none). */
    val priceGroups: List<PriceGroup>,
    /** Where each price stands among [results]; the rule the list and the detail share. */
    val zone: Zone,
    val provincialAverages: Map<String, ProvincialAverage>,
    val locationOutsideSpain: Boolean,
    /** The order really applied (see [shownSortOrder]). */
    val sortOrder: SortOrder
)

/** Without a position there is no distance: whatever order was chosen, the list goes by price. */
fun shownSortOrder(chosen: SortOrder, hasPosition: Boolean): SortOrder = if (hasPosition) chosen else SortOrder.PRICE

/** Brands by number of stations, with "others" last. */
fun computeBrands(stations: List<Station>): List<String> {
    val count = stations.groupingBy { it.brand }.eachCount()
    val knownOnes = count.entries
        .filter { it.key != BRAND_OTHERS }
        .sortedByDescending { it.value }
        .map { it.key }
    return if (BRAND_OTHERS in count) knownOnes + BRAND_OTHERS else knownOnes
}

fun computeDistances(stations: List<Station>, location: LocationState): Distances {
    val position = location as? LocationState.Available ?: return Distances(null, DoubleArray(0), stations)
    val km = DoubleArray(stations.size) { i ->
        val lat = stations[i].latitude
        val lon = stations[i].longitude
        if (lat != null && lon != null) distanceKm(position.latitude, position.longitude, lat, lon) else Double.NaN
    }
    return Distances(position, km, stations)
}

/**
 * Filters and sorts [stations]: price, maximum price, 24 h, brands, text and radius; real cost and savings against the
 * nearest open one; closed ones last. [typicalLiters] is a typical refuel (for the real cost) and [now] decides which
 * stations are closed.
 */
fun explore(
    stations: List<Station>,
    filters: Filters,
    location: LocationState,
    distances: Distances = computeDistances(stations, location),
    typicalLiters: Double,
    now: LocalDateTime
): Exploration {
    val position = location as? LocationState.Available
    // combine may deliver distances from a previous emission: they are only valid if they match.
    val matchesStations = distances.stations.isEmpty() || distances.stations === stations
    val km = distances.km.takeIf { distances.position == position && matchesStations && it.size == stations.size }
    val results = matchingStations(stations, filters, position, km, typicalLiters, now)
    markSavings(results)
    val order = shownSortOrder(filters.sortOrder, position != null)
    sortResults(results, order, filters.fuel)
    val bands = priceBands(results.map { it.price })
    return Exploration(
        results = results,
        activeFilters = activeFilters(filters),
        cheapPrice = bands.cheap,
        expensivePrice = bands.expensive,
        minPrice = results.minOfOrNull { it.price },
        priceGroups = priceGroups(results, order),
        zone = Zone(results.map { it.price }),
        provincialAverages = provincialAverages(stations, filters),
        locationOutsideSpain = position != null && !isInSpain(position.latitude, position.longitude),
        sortOrder = order
    )
}

private fun matchingStations(
    stations: List<Station>,
    f: Filters,
    position: LocationState.Available?,
    km: DoubleArray?,
    typicalLiters: Double,
    now: LocalDateTime
): MutableList<StationItem> {
    val text = f.search.trim()
    val normalizedText = withoutAccents(text)
    // If the user searches by text, the radius is not applied (they may be looking for another city).
    val radius = if (position != null && text.isEmpty()) f.radiusKm?.toDouble() else null
    // Many stations share a schedule ("L-D: 24H", "L-D: 06:00-22:00"...): it is parsed once per distinct text and only
    // for those that pass the filters, not 12,000 regexes per recompute.
    val statusBySchedule = HashMap<String, OpeningStatus?>()
    val results = ArrayList<StationItem>()
    stations.forEachIndexed { i, station ->
        val price = station.prices[f.fuel]
        if (price == null || !station.passes(f, price, text, normalizedText)) return@forEachIndexed
        val distance = distanceTo(station, i, position, km)
        if (radius != null && (distance == null || distance > radius)) return@forEachIndexed
        val status = statusBySchedule.getOrPut(station.schedule) { openingStatus(station.schedule, now) }
        val closed = status is OpeningStatus.Closed
        // The real cost multiplies liters and L/100 km by the price: it only makes sense for fuels priced per liter.
        val cost = if (f.fuel.isSoldByLiter) {
            distance?.let { realCost(price, it, typicalLiters, f.vehicle.consumptionFor(f.fuel)) }
        } else {
            null
        }
        results.add(
            StationItem(
                station = station,
                price = price,
                distanceKm = distance,
                closed = closed,
                openingStatus = status,
                openingStatusParsed = true,
                realCost = cost
            )
        )
    }
    return results
}

/** Maximum price, 24 h, brands and text (the radius needs the distance and is checked apart). */
private fun Station.passes(f: Filters, price: Double, text: String, normalizedText: String): Boolean =
    (f.maxPrice == null || price <= f.maxPrice) &&
        (!f.only24h || opens24h) &&
        (f.brands.isEmpty() || brand in f.brands) &&
        (text.isEmpty() || isMatch(text, normalizedText))

private fun distanceTo(station: Station, index: Int, position: LocationState.Available?, km: DoubleArray?): Double? {
    val lat = station.latitude
    val lon = station.longitude
    return when {
        position == null -> null
        km != null -> km[index].takeUnless { it.isNaN() }
        lat != null && lon != null -> distanceKm(position.latitude, position.longitude, lat, lon)
        else -> null
    }
}

/** Reference: the nearest open one with a cost. The savings of the others are measured against it. */
private fun markSavings(results: MutableList<StationItem>) {
    val reference = results.filter { !it.closed && it.realCost != null }.minByOrNull { it.distanceKm!! } ?: return
    val referenceCost = reference.realCost!!
    for (i in results.indices) {
        val item = results[i]
        results[i] = when {
            item === reference -> item.copy(isReference = true)
            item.realCost != null -> item.copy(savings = savingsVersus(referenceCost, item.realCost))
            else -> item
        }
    }
}

/**
 * Without location it cannot be sorted by distance: the caller falls back to price. Closed ones always go last.
 * Fuels sold by the kilo have no real cost, so [SortOrder.BEST] sorts them like [SortOrder.PRICE] (price, then distance).
 */
private fun sortResults(results: MutableList<StationItem>, order: SortOrder, fuel: FuelType) {
    val effectiveOrder = if (order == SortOrder.BEST && !fuel.isSoldByLiter) SortOrder.PRICE else order
    when (effectiveOrder) {
        SortOrder.PRICE ->
            results.sortWith(compareBy<StationItem>({ it.price }, { it.distanceKm ?: Double.MAX_VALUE }))
        SortOrder.DISTANCE ->
            results.sortWith(compareBy<StationItem>({ it.distanceKm ?: Double.MAX_VALUE }, { it.price }))
        SortOrder.BEST -> results.sortWith(
            compareBy<StationItem>({ it.realCost ?: Double.MAX_VALUE }, { it.distanceKm ?: Double.MAX_VALUE })
        )
    }
    // sortWith is stable: each group keeps its order.
    results.sortWith(compareBy { it.closed })
}

private fun activeFilters(f: Filters): Int =
    listOf(f.maxPrice != null, f.only24h, f.brands.isNotEmpty(), f.radiusKm != DEFAULT_RADIUS_KM).count { it }

private fun provincialAverages(stations: List<Station>, f: Filters): Map<String, ProvincialAverage> =
    stations
        .mapNotNull { station ->
            val price = station.prices[f.fuel]
            if (price == null || station.provinceId.isBlank()) null else station.provinceId to price
        }
        .groupBy({ it.first }, { it.second })
        .mapValues { (_, prices) -> ProvincialAverage(average = prices.average(), samples = prices.size) }
