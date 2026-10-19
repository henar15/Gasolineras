package com.example.gasolineras.data.repository

import com.example.gasolineras.data.local.StationCache
import com.example.gasolineras.data.local.toCacheBytes
import com.example.gasolineras.data.local.toListing
import com.example.gasolineras.data.remote.StationDto
import com.example.gasolineras.data.remote.StationApi
import com.example.gasolineras.data.remote.FuelPricesResponse
import com.example.gasolineras.domain.model.FuelType
import com.example.gasolineras.domain.model.Station
import com.example.gasolineras.domain.model.StationListing
import com.example.gasolineras.domain.util.brandOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** Que parte de Espana descargar. */
sealed interface LoadArea {
    /** Todo el pais (~12 MB): sin ubicacion, radio "Todas" o busqueda por texto. */
    data object All : LoadArea

    /** Solo estas provincias (codigos INE), las que tocan el radio del usuario. */
    data class Provinces(val ids: Set<String>) : LoadArea
}

/** [siguePorRed] = despues de este resultado llegara otro descargado de la red. */
data class LoadEvent(val result: Result<StationListing>, val stillOnNetwork: Boolean)

class StationRepository(
    private val api: StationApi,
    private val cache: StationCache
) {

    /**
     * Ultima version de cada gasolinera que ha pasado por aqui, venga de la lista, de una ruta o de
     * las favoritas: asi la ficha puede abrir cualquiera aunque no este en la lista actual.
     */
    private val knownOnes = MutableStateFlow<Map<String, Station>>(emptyMap())

    fun knownStation(id: String): Station? = knownOnes.value[id]

    /**
     * Para pantallas que solo necesitan el resultado final (ruta, calculadora, alertas): lo mas
     * reciente que se consiga. Si la red falla pero hay cache, vale la cache.
     */
    suspend fun load(loadArea: LoadArea, forceNetwork: Boolean = false): StationListing {
        var last: StationListing? = null
        var error: Throwable? = null
        stations(loadArea, forceNetwork).collect { event ->
            event.result.onSuccess { last = it }.onFailure { error = it }
        }
        return last ?: throw (error ?: IllegalStateException("Sin datos"))
    }

    /**
     * Stale-while-revalidate por trozos: cada provincia (o "todas") tiene su propia cache.
     * Emite primero lo que haya en cache y, si falta algo o tiene mas de 30 min (o [forzarRed]),
     * descarga solo esos trozos, en paralelo, y emite de nuevo el conjunto.
     */
    fun stations(loadArea: LoadArea, forceNetwork: Boolean = false): Flow<LoadEvent> = flow {
        val chunks: List<Chunk> = when (loadArea) {
            LoadArea.All -> listOf(Chunk("todas") { api.fetchAllJson() })
            is LoadArea.Provinces -> loadArea.ids.sorted().map { id ->
                Chunk("prov-$id") { api.fetchProvinceJson(id) }
            }
        }

        val cached = withContext(Dispatchers.Default) {
            chunks.associateWith { t ->
                cache.read(t.key)?.let { e ->
                    runCatching { e.data.toListing() }.getOrNull()?.let { it to cache.expired(e) }
                }
            }
        }
        val pendingItems = chunks.filter { t -> forceNetwork || cached[t]?.second != false }
        val availableItems = cached.values.mapNotNull { it?.first }
        if (availableItems.isNotEmpty()) {
            emit(LoadEvent(Result.success(merge(availableItems)), stillOnNetwork = pendingItems.isNotEmpty()))
        }
        if (pendingItems.isEmpty()) return@flow

        val network = runCatching {
            val downloaded = coroutineScope {
                pendingItems.map { t ->
                    async {
                        val listing = parseValue(t.download())
                        // Solo se guarda lo que ha parseado bien: una respuesta rota no pisa la cache.
                        withContext(Dispatchers.Default) {
                            runCatching { cache.save(t.key, listing.toCacheBytes()) }
                        }
                        t to listing
                    }
                }.awaitAll().toMap()
            }
            merge(chunks.mapNotNull { t -> downloaded[t] ?: cached[t]?.first })
        }
        emit(LoadEvent(network, stillOnNetwork = false))
    }.onEach { event ->
        event.result.getOrNull()?.let { listing ->
            knownOnes.update { it + listing.stations.associateBy(Station::id) }
        }
    }

    private class Chunk(val key: String, val download: suspend () -> String)

    private fun merge(listings: List<StationListing>): StationListing =
        if (listings.size == 1) {
            listings.single()
        } else {
            StationListing(
                // Todas las provincias salen del mismo volcado del Ministerio: misma fecha.
                date = listings.first().date,
                stations = listings.flatMap { it.stations }.distinctBy { it.id }
            )
        }

    private suspend fun parseValue(raw: String): StationListing = withContext(Dispatchers.Default) {
        val response = json.decodeFromString<FuelPricesResponse>(raw)
        StationListing(
            date = response.date,
            stations = response.items
                .map { it.toDomain() }
                .distinctBy { it.id } // garantiza claves unicas en la lista
        )
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}

private fun StationDto.toDomain(): Station = Station(
    id = id,
    brandLabel = brandLabel.trim(),
    brand = brandOf(brandLabel),
    address = address.trim(),
    postalCode = postalCode,
    locality = locality.trim(),
    municipality = municipality.trim(),
    province = province.trim(),
    provinceId = provinceId,
    municipalityId = municipalityId,
    margin = margin.trim(),
    schedule = schedule.trim(),
    latitude = latitude.asDouble(),
    longitude = longitude.asDouble(),
    prices = prices()
)

private fun StationDto.prices(): Map<FuelType, Double> = buildMap {
    fun add(fuel: FuelType, value: String) {
        value.toPrice()?.let { put(fuel, it) }
    }
    add(FuelType.GASOLINE_95_E5, gasoline95E5)
    add(FuelType.GASOLINE_95_E10, gasoline95E10)
    add(FuelType.GASOLINE_95_E5_PREMIUM, gasoline95E5Premium)
    add(FuelType.GASOLINE_95_E25, gasoline95E25)
    add(FuelType.GASOLINE_95_E85, gasoline95E85)
    add(FuelType.GASOLINE_98_E5, gasoline98E5)
    add(FuelType.GASOLINE_98_E10, gasoline98E10)
    add(FuelType.RENEWABLE_GASOLINE, renewableGasoline)
    add(FuelType.DIESEL_A, dieselA)
    add(FuelType.DIESEL_PREMIUM, dieselPremium)
    add(FuelType.DIESEL_B, dieselB)
    add(FuelType.RENEWABLE_DIESEL, renewableDiesel)
    add(FuelType.BIODIESEL, biodiesel)
    add(FuelType.LPG, lpg)
    add(FuelType.CNG, cng)
    add(FuelType.LNG, lng)
    add(FuelType.BIOGAS_CNG, biogasCng)
    add(FuelType.BIOGAS_LNG, biogasLng)
    add(FuelType.BIOETHANOL, bioethanol)
    add(FuelType.HYDROGEN, hydrogen)
    add(FuelType.METHANOL, methanol)
    add(FuelType.AMMONIA, ammonia)
    add(FuelType.ADBLUE, adblue)
}

/** El servicio usa coma decimal ("1,659") y cadena vacia cuando no hay precio. */
private fun String.asDouble(): Double? = trim().replace(',', '.').toDoubleOrNull()

private fun String.toPrice(): Double? = asDouble()?.takeIf { it > 0.0 }
