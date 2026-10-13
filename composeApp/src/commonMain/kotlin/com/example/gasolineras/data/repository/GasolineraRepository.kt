package com.example.gasolineras.data.repository

import com.example.gasolineras.data.remote.EstacionDto
import com.example.gasolineras.data.remote.GasolineraApi
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import com.example.gasolineras.domain.model.ListadoGasolineras
import com.example.gasolineras.domain.util.marcaDe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GasolineraRepository(private val api: GasolineraApi) {

    suspend fun obtenerGasolineras(): Result<ListadoGasolineras> = runCatching {
        val respuesta = api.obtenerEstaciones()
        // Mapear miles de estaciones: fuera del hilo principal.
        withContext(Dispatchers.Default) {
            ListadoGasolineras(
                fecha = respuesta.fecha,
                gasolineras = respuesta.lista
                    .map { it.toDomain() }
                    .distinctBy { it.id } // garantiza claves unicas en la lista
            )
        }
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
