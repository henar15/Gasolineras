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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** [siguePorRed] = despues de este resultado llegara otro descargado de la red. */
data class EventoCarga(val resultado: Result<ListadoGasolineras>, val siguePorRed: Boolean)

class GasolineraRepository(
    private val api: GasolineraApi,
    private val cache: CacheEstaciones
) {

    /**
     * Stale-while-revalidate: emite primero la cache (si existe) y, si falta o tiene mas de
     * 30 min (o [forzarRed]), descarga de la red y emite de nuevo.
     */
    fun gasolineras(forzarRed: Boolean = false): Flow<EventoCarga> = flow {
        val entrada = withContext(Dispatchers.Default) { cache.leer() }
        val listadoCache = entrada?.let {
            withContext(Dispatchers.Default) { runCatching { it.datos.aListado() }.getOrNull() }
        }
        val irARed = forzarRed || listadoCache == null || cache.caducada(entrada)
        if (listadoCache != null) emit(EventoCarga(Result.success(listadoCache), siguePorRed = irARed))
        if (!irARed) return@flow

        val red = runCatching {
            val listado = parsear(api.obtenerEstacionesJson())
            // Solo se guarda lo que ha parseado bien: una respuesta rota no pisa la cache buena.
            withContext(Dispatchers.Default) { runCatching { cache.guardar(listado.aBytesCache()) } }
            listado
        }
        emit(EventoCarga(red, siguePorRed = false))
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
