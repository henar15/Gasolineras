package com.example.gasolineras.data.repository

import com.example.gasolineras.data.local.CacheEstaciones
import com.example.gasolineras.data.local.aBytesCache
import com.example.gasolineras.data.local.aListado
import com.example.gasolineras.data.remote.EstacionDto
import com.example.gasolineras.data.remote.GasolineraApi
import com.example.gasolineras.data.remote.PreciosCarburantesResponse
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import com.example.gasolineras.domain.model.ListadoGasolineras
import com.example.gasolineras.domain.util.marcaDe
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
sealed interface Alcance {
    /** Todo el pais (~12 MB): sin ubicacion, radio "Todas" o busqueda por texto. */
    data object Todas : Alcance

    /** Solo estas provincias (codigos INE), las que tocan el radio del usuario. */
    data class Provincias(val ids: Set<String>) : Alcance
}

/** [siguePorRed] = despues de este resultado llegara otro descargado de la red. */
data class EventoCarga(val resultado: Result<ListadoGasolineras>, val siguePorRed: Boolean)

class GasolineraRepository(
    private val api: GasolineraApi,
    private val cache: CacheEstaciones
) {

    /**
     * Ultima version de cada gasolinera que ha pasado por aqui, venga de la lista, de una ruta o de
     * las favoritas: asi la ficha puede abrir cualquiera aunque no este en la lista actual.
     */
    private val conocidas = MutableStateFlow<Map<String, Gasolinera>>(emptyMap())

    fun gasolineraConocida(id: String): Gasolinera? = conocidas.value[id]

    /**
     * Para pantallas que solo necesitan el resultado final (ruta, calculadora, alertas): lo mas
     * reciente que se consiga. Si la red falla pero hay cache, vale la cache.
     */
    suspend fun cargar(alcance: Alcance, forzarRed: Boolean = false): ListadoGasolineras {
        var ultimo: ListadoGasolineras? = null
        var error: Throwable? = null
        gasolineras(alcance, forzarRed).collect { evento ->
            evento.resultado.onSuccess { ultimo = it }.onFailure { error = it }
        }
        return ultimo ?: throw (error ?: IllegalStateException("Sin datos"))
    }

    /**
     * Stale-while-revalidate por trozos: cada provincia (o "todas") tiene su propia cache.
     * Emite primero lo que haya en cache y, si falta algo o tiene mas de 30 min (o [forzarRed]),
     * descarga solo esos trozos, en paralelo, y emite de nuevo el conjunto.
     */
    fun gasolineras(alcance: Alcance, forzarRed: Boolean = false): Flow<EventoCarga> = flow {
        val trozos: List<Trozo> = when (alcance) {
            Alcance.Todas -> listOf(Trozo("todas") { api.obtenerTodasJson() })
            is Alcance.Provincias -> alcance.ids.sorted().map { id ->
                Trozo("prov-$id") { api.obtenerProvinciaJson(id) }
            }
        }

        val enCache = withContext(Dispatchers.Default) {
            trozos.associateWith { t ->
                cache.leer(t.clave)?.let { e ->
                    runCatching { e.datos.aListado() }.getOrNull()?.let { it to cache.caducada(e) }
                }
            }
        }
        val pendientes = trozos.filter { t -> forzarRed || enCache[t]?.second != false }
        val disponibles = enCache.values.mapNotNull { it?.first }
        if (disponibles.isNotEmpty()) {
            emit(EventoCarga(Result.success(unir(disponibles)), siguePorRed = pendientes.isNotEmpty()))
        }
        if (pendientes.isEmpty()) return@flow

        val red = runCatching {
            val descargados = coroutineScope {
                pendientes.map { t ->
                    async {
                        val listado = parsear(t.descargar())
                        // Solo se guarda lo que ha parseado bien: una respuesta rota no pisa la cache.
                        withContext(Dispatchers.Default) {
                            runCatching { cache.guardar(t.clave, listado.aBytesCache()) }
                        }
                        t to listado
                    }
                }.awaitAll().toMap()
            }
            unir(trozos.mapNotNull { t -> descargados[t] ?: enCache[t]?.first })
        }
        emit(EventoCarga(red, siguePorRed = false))
    }.onEach { evento ->
        evento.resultado.getOrNull()?.let { listado ->
            conocidas.update { it + listado.gasolineras.associateBy(Gasolinera::id) }
        }
    }

    private class Trozo(val clave: String, val descargar: suspend () -> String)

    private fun unir(listados: List<ListadoGasolineras>): ListadoGasolineras =
        if (listados.size == 1) {
            listados.single()
        } else {
            ListadoGasolineras(
                // Todas las provincias salen del mismo volcado del Ministerio: misma fecha.
                fecha = listados.first().fecha,
                gasolineras = listados.flatMap { it.gasolineras }.distinctBy { it.id }
            )
        }

    private suspend fun parsear(crudo: String): ListadoGasolineras = withContext(Dispatchers.Default) {
        val respuesta = json.decodeFromString<PreciosCarburantesResponse>(crudo)
        ListadoGasolineras(
            fecha = respuesta.fecha,
            gasolineras = respuesta.lista
                .map { it.toDomain() }
                .distinctBy { it.id } // garantiza claves unicas en la lista
        )
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}

private fun EstacionDto.toDomain(): Gasolinera = Gasolinera(
    id = id,
    rotulo = rotulo.trim(),
    marca = marcaDe(rotulo),
    direccion = direccion.trim(),
    codigoPostal = codigoPostal,
    localidad = localidad.trim(),
    municipio = municipio.trim(),
    provincia = provincia.trim(),
    idProvincia = idProvincia,
    idMunicipio = idMunicipio,
    margen = margen.trim(),
    horario = horario.trim(),
    latitud = latitud.aDouble(),
    longitud = longitud.aDouble(),
    precios = precios()
)

private fun EstacionDto.precios(): Map<Combustible, Double> = buildMap {
    fun anadir(combustible: Combustible, valor: String) {
        valor.aPrecio()?.let { put(combustible, it) }
    }
    anadir(Combustible.GASOLINA_95_E5, gasolina95E5)
    anadir(Combustible.GASOLINA_95_E10, gasolina95E10)
    anadir(Combustible.GASOLINA_95_E5_PREMIUM, gasolina95E5Premium)
    anadir(Combustible.GASOLINA_95_E25, gasolina95E25)
    anadir(Combustible.GASOLINA_95_E85, gasolina95E85)
    anadir(Combustible.GASOLINA_98_E5, gasolina98E5)
    anadir(Combustible.GASOLINA_98_E10, gasolina98E10)
    anadir(Combustible.GASOLINA_RENOVABLE, gasolinaRenovable)
    anadir(Combustible.GASOLEO_A, gasoleoA)
    anadir(Combustible.GASOLEO_PREMIUM, gasoleoPremium)
    anadir(Combustible.GASOLEO_B, gasoleoB)
    anadir(Combustible.DIESEL_RENOVABLE, dieselRenovable)
    anadir(Combustible.BIODIESEL, biodiesel)
    anadir(Combustible.GLP, glp)
    anadir(Combustible.GAS_NATURAL_COMPRIMIDO, gnc)
    anadir(Combustible.GAS_NATURAL_LICUADO, gnl)
    anadir(Combustible.BIOGAS_COMPRIMIDO, biogasNc)
    anadir(Combustible.BIOGAS_LICUADO, biogasNl)
    anadir(Combustible.BIOETANOL, bioetanol)
    anadir(Combustible.HIDROGENO, hidrogeno)
    anadir(Combustible.METANOL, metanol)
    anadir(Combustible.AMONIACO, amoniaco)
    anadir(Combustible.ADBLUE, adblue)
}

/** El servicio usa coma decimal ("1,659") y cadena vacia cuando no hay precio. */
private fun String.aDouble(): Double? = trim().replace(',', '.').toDoubleOrNull()

private fun String.aPrecio(): Double? = aDouble()?.takeIf { it > 0.0 }
