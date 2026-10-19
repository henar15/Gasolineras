package com.example.gasolineras.features.explore.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.data.LoadArea
import com.example.gasolineras.core.data.StationRepository
import com.example.gasolineras.core.domain.BRAND_OTHERS
import com.example.gasolineras.core.domain.DEFAULT_RADIUS_KM
import com.example.gasolineras.core.domain.Filters
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.OpeningStatus
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.openingStatus
import com.example.gasolineras.core.domain.provinceName
import com.example.gasolineras.core.domain.provincesInRadius
import com.example.gasolineras.core.domain.realCost
import com.example.gasolineras.core.domain.savingsVersus
import com.example.gasolineras.core.domain.typicalLiters
import com.example.gasolineras.core.network.Place
import com.example.gasolineras.core.platform.LocationResult
import com.example.gasolineras.core.ui.components.localNow
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.distanceKm
import com.example.gasolineras.core.utils.isInSpain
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

internal data class Data(
    /** true solo si no hay nada que mostrar todavia. */
    val loading: Boolean = false,
    /** Hay datos en pantalla (de la cache) y se esta descargando una version mas reciente. */
    val updating: Boolean = false,
    val error: String? = null,
    val date: String = "",
    val stations: List<Station> = emptyList(),
    val brands: List<String> = emptyList(),
    /** De donde salen [gasolineras]: provincias concretas o toda Espana. */
    val loadArea: LoadArea? = null
)

/** Distancias a cada gasolinera (mismo indice que [Datos.gasolineras]); NaN si no hay coordenadas. */
internal class Distances(val position: LocationState.Available?, val km: DoubleArray)

/** Si una nueva lectura de GPS esta a menos de esto de la anterior, no se reordena la lista. */
private const val MOVEMENT_THRESHOLD_KM = 0.3

/** Espera antes de preguntar a Photon: servidor publico, sin una peticion por tecla. */
private const val PLACES_WAIT_MS = 350L

/** Lo que el orden necesita ademas de datos y filtros: litros de un repostaje tipico y la hora (cerradas). */
private data class ComputationContext(val liters: Double, val now: LocalDateTime)

private data class SearchedPlaces(val places: List<Place> = emptyList(), val searching: Boolean = false)

/** Espera tras la ultima tecla antes de filtrar 12.000 estaciones. */
private const val SEARCH_DEBOUNCE_MS = 250L

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class ExploreViewModel(
    private val repository: StationRepository,
    /** Photon (RutasApi.buscarLugares); inyectado para no atar el ViewModel a la red. */
    private val searchPlaces: suspend (String, GeoCoordinate?) -> List<Place> = { _, _ -> emptyList() },
    /** Donde se filtran y ordenan las ~12.000 estaciones; los tests inyectan su propio dispatcher. */
    private val calculation: CoroutineDispatcher = Dispatchers.Default,
    /** Hora con la que arranca el reloj de apertura; los tests la fijan para no depender de la hora del dia. */
    initialNow: LocalDateTime = localNow()
) : ViewModel() {

    private val data = MutableStateFlow(Data(loading = true))
    private val filters = MutableStateFlow(Filters())
    private val location = MutableStateFlow<LocationState>(LocationState.Unknown)
    private val area = MutableStateFlow<GeoCoordinate?>(null)

    /** Desde donde se filtra, se ordena y se descarga: la zona elegida o el usuario. */
    private val center = combine(location, area) { u, z -> effectiveCenter(u, z) }.distinctUntilChanged()

    /** Texto tal cual se escribe (el TextField no puede ir con retraso). */
    private val _search = MutableStateFlow("")
    val search: StateFlow<String> = _search.asStateFlow()

    /** Las distancias solo se recalculan cuando cambian los datos o la ubicacion, no con cada filtro. */
    private val distances =
        combine(data, center) { d, c -> computeDistances(d.stations, c) }
            .flowOn(calculation)

    /** Repostajes registrados: su media de litros es el repostaje tipico del orden Mejor. */
    private val refuels = MutableStateFlow<List<Refuel>>(emptyList())

    /** Hora local, al minuto: decide que estaciones estan cerradas. */
    private val minute = MutableStateFlow(initialNow)

    /** Se recalcula al cambiar los repostajes o el deposito del coche (cambio de vehiculo o de perfil). */
    private val liters = combine(refuels, filters.map { it.vehicle.tankLiters }.distinctUntilChanged()) { r, dep ->
        typicalLiters(r, dep)
    }.distinctUntilChanged()

    private val computationContext = combine(liters, minute) { l, m -> ComputationContext(l, m) }.distinctUntilChanged()

    private val debouncedSearch = _search
        .debounce { if (it.isEmpty()) 0L else SEARCH_DEBOUNCE_MS }
        .distinctUntilChanged()

    /**
     * El filtrado y la ordenacion de ~12.000 estaciones se hacen aqui, fuera del hilo principal,
     * y solo cuando cambian los datos, los filtros o la ubicacion (no en cada recomposicion).
     */
    val uiState: StateFlow<ExploreUiState> =
        combine(
            data, filters, debouncedSearch, center, combine(distances, computationContext) { dist, ctx -> dist to ctx }
        ) { d, f, b, c, (dist, ctx) ->
            buildUiState(d, f.copy(search = b), c, dist, ctx.liters, ctx.now)
        }
            // La UI pinta al usuario en su posicion real, no en el centro de la zona.
            .combine(combine(location, area) { u, z -> u to z }) { s, (u, z) -> s.copy(location = u, area = z) }
            .flowOn(calculation)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = ExploreUiState(loading = true)
            )

    /**
     * Lugares de Photon para el texto actual. Emite al momento (con [LugaresBuscados.buscando]) para
     * que el combine de [sugerencias] no retenga las secciones locales; cada tecla cancela la anterior.
     */
    private val places = _search.map { it.trim() }.distinctUntilChanged().transformLatest { q ->
        if (q.length < MIN_PLACE_CHARS) {
            emit(SearchedPlaces())
            return@transformLatest
        }
        emit(SearchedPlaces(searching = true))
        delay(PLACES_WAIT_MS)
        val activeCenter = effectiveCenter(location.value, area.value) as? LocationState.Available
        val found = try {
            searchPlaces(q, activeCenter?.let { GeoCoordinate(it.latitude, it.longitude) })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Sin red o Photon caido: la seccion se queda vacia, sin aviso (no lo pidio el usuario).
            emptyList()
        }
        emit(SearchedPlaces(found.take(5)))
    }

    /** Marcas y gasolineras salen al instante de lo cargado; los lugares se suman cuando llegan. */
    val suggestions: StateFlow<Suggestions> =
        combine(_search, uiState, places) { text, s, l ->
            val local = localSuggestions(text, s.results, s.availableBrands)
            if (text.trim().length < MIN_SUGGESTION_CHARS) local
            else local.copy(places = l.places, searchingPlaces = l.searching)
        }
            .flowOn(calculation)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Suggestions())

    /**
     * Que descargar: depende de la ubicacion, el radio y la busqueda. null = aun no se sabe
     * (esperando la ubicacion), para no bajar toda Espana y justo despues solo una provincia.
     */
    private val loadArea = combine(
        center,
        filters.map { it.radiusKm }.distinctUntilChanged(),
        debouncedSearch
    ) { c, radius, text -> computeLoadArea(c, radius, text) }
        .distinctUntilChanged()

    /** Cada incremento pide recargar el alcance actual; [forzarSiguiente] salta la cache. */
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

    // ------------------------------------------------------------------ datos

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
                    // Si ya hay datos (cache) se conservan y el error se muestra como aviso.
                    data.update {
                        it.copy(
                            loading = false,
                            updating = false,
                            error = e.message ?: "No se pudo cargar el listado"
                        )
                    }
                }
        }
    }

    fun errorShown() = data.update { it.copy(error = null) }

    /** De la lista actual o, si no esta (abierta desde una ruta o las favoritas), la ultima conocida. */
    fun stationById(id: String): Station? =
        data.value.stations.firstOrNull { it.id == id } ?: repository.knownStation(id)

    /** Media del combustible entre las estaciones de la provincia (minimo 3 muestras). */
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

    // ---------------------------------------------------------------- filtros

    fun onSearchChange(text: String) {
        _search.value = text
    }

    fun onFuelChange(fuel: FuelType) =
        filters.update { it.copy(fuel = fuel) }

    fun onSortOrderChange(sortOrder: SortOrder) = filters.update { it.copy(sortOrder = sortOrder) }

    fun onVehicleChange(vehicle: Vehicle) = filters.update { it.copy(vehicle = vehicle) }

    /** Los litros tipicos salen de aqui y del deposito del coche actual (se recalculan al cambiar cualquiera). */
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

    /** "Solo Repsol": filtra por esa marca y deja el buscador libre. */
    fun onBrandSuggestion(brand: String) {
        _search.value = ""
        filters.update { it.copy(brands = setOf(brand)) }
    }

    /** Un lugar de Photon: se busca alrededor de el, como con "Buscar en esta zona". */
    fun onPlaceSuggestion(place: Place) {
        _search.value = ""
        onSearchArea(place.point)
    }

    /** Ultimo perfil aplicado: vive en el ViewModel para que rotar no reaplique el perfil y borre lo explorado. */
    private var appliedProfile: VehicleProfile? = null

    private val _resets = MutableStateFlow(0)

    /**
     * Sube en cada [aplicarPerfil] (cambio de perfil, de sus preferencias o vuelta tras un rato fuera). La
     * pantalla lo observa para cerrar ficha, selección y zona pendiente, también tras la muerte del proceso.
     */
    val resets: StateFlow<Int> = _resets.asStateFlow()

    /** Vuelve al perfil: filtros por defecto con su combustible, orden, radio, marcas y coche; sin texto ni zona. */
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

    /** Lo que la barra "Cambios sin guardar" acaba de guardar; lo consume el siguiente [sincronizarPerfil]. */
    private var pendingSave: PendingSave? = null

    /**
     * Avisa de que se va a guardar [busqueda] en el perfil [id] (null = uno nuevo, cuyo id aún no se sabe)
     * y a activarlo. Llamarlo ANTES de escribir en el repositorio: así el cambio de perfil que llega
     * después solo actualiza el coche y no borra lo que el usuario está explorando.
     */
    fun markSaved(id: String?, search: SearchPreferences) {
        pendingSave = PendingSave(id, search)
    }

    /**
     * Sigue al perfil activo: si cambia de perfil o sus preferencias, se aplica entero (texto, zona y
     * ficha incluidos); si solo cambia el coche, o si viene de un guardado de la barra ([marcarGuardado]),
     * se actualiza el coche sin tocar lo que el usuario este explorando.
     */
    fun syncProfile(profile: VehicleProfile) {
        val brand = pendingSave
        // Se consume siempre: una marca que no casa (p. ej. un guardado que no cambió nada y no emitió)
        // no debe colarse en un cambio de perfil posterior.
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

    /** Restablece los filtros, conservando combustible y orden. */
    fun clearFilters() {
        _search.value = ""
        filters.update { Filters(fuel = it.fuel, sortOrder = it.sortOrder, vehicle = it.vehicle) }
    }

    // -------------------------------------------------------------- ubicacion

    /** Busca alrededor de un punto del mapa en vez de alrededor del usuario. */
    fun onSearchArea(point: GeoCoordinate) {
        area.value = point
    }

    fun onBackToMyLocation() {
        area.value = null
    }

    fun onLocationRequested() {
        // Si ya hay una posicion se mantiene mientras llega la nueva (sin saltos en la lista).
        if (location.value !is LocationState.Available) location.value = LocationState.Requesting
    }

    /** Puede llamarse dos veces por solicitud: ultima posicion conocida y luego la fresca. */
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
            // Una lectura fresca fallida no borra una posicion que ya tenemos.
            LocationResult.Unavailable -> actual ?: LocationState.Unavailable
        }
    }
}

internal enum class ProfileChange { APPLY, VEHICLE_ONLY, NONE }

/** Guardado desde la barra: [id] null = perfil nuevo (el id lo genera el repositorio). */
internal data class PendingSave(val id: String?, val search: SearchPreferences)

/**
 * Que hacer al llegar [nuevo] habiendo aplicado [previo] (por igualdad: el repositorio puede reemitir copias).
 * Cambiar de perfil o de preferencias aplica siempre, aunque las preferencias coincidan con las de Explorar,
 * salvo que venga de un [guardado] de la barra: entonces solo se actualiza el coche, para no borrar texto,
 * zona, precio maximo ni 24 h. La marca casa si su búsqueda es la del perfil nuevo y su id es el suyo, o es
 * null (perfil nuevo) y el perfil es otro distinto del aplicado.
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
 * Con ubicacion y radio: solo las provincias que tocan el circulo. Busqueda por texto, radio
 * "Todas" o sin ubicacion: toda Espana. Mientras se espera la ubicacion: null (aun no se carga).
 */
internal fun computeLoadArea(u: LocationState, radiusKm: Int?, search: String): LoadArea? = when {
    search.isNotBlank() -> LoadArea.All
    u is LocationState.Unknown || u is LocationState.Requesting -> null
    u is LocationState.Available && radiusKm != null ->
        provincesInRadius(u.latitude, u.longitude, radiusKm.toDouble())
            .takeIf { it.isNotEmpty() } // fuera de Espana no toca ninguna: se cae a todas
            ?.let { LoadArea.Provinces(it) } ?: LoadArea.All
    else -> LoadArea.All
}

/** "Avila", "Madrid y 3 mas" o "toda Espana", para la cabecera. */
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
    // combine puede entregar distancias de una emision anterior: solo valen si cuadran.
    val km = dist.km.takeIf { dist.position == position && it.size == d.stations.size }
    val text = f.search.trim()
    val normalizedText = withoutAccents(text)
    // Si el usuario busca por texto, el radio no se aplica (puede estar buscando otra ciudad).
    val radius = if (position != null && text.isEmpty()) f.radiusKm?.toDouble() else null
    val maxPrice = f.maxPrice

    val consumption = f.vehicle.consumptionL100
    // Muchas estaciones comparten horario ("L-D: 24H", "L-D: 06:00-22:00"...): se parsea una vez por texto
    // distinto y solo para las que pasan los filtros, no 12.000 regex por recalculo.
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

    // Referencia: la abierta mas cercana con coste. Contra ella se mide el ahorro de las demas.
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

    // Sin ubicacion no se puede ordenar por distancia: se cae a precio.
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
    // Cerradas al final, conservando el orden de cada grupo (sortWith es estable).
    results.sortWith(compareBy { it.closed })

    var activeOnes = 0
    if (f.maxPrice != null) activeOnes++
    if (f.only24h) activeOnes++
    if (f.brands.isNotEmpty()) activeOnes++
    if (f.radiusKm != DEFAULT_RADIUS_KM) activeOnes++

    // Cuartiles de precio de los resultados: para marcar en la lista lo barato y lo caro.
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
