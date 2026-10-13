package com.example.gasolineras.ui.list

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera

const val RADIO_POR_DEFECTO_KM = 10

/** Supuestos del orden "Equilibrada": deposito de 50 L y 6 L/100 km, ida y vuelta (0,12 L por km). */
const val LITROS_DEPOSITO = 50.0
const val LITROS_POR_KM_IDA_VUELTA = 0.12

enum class Orden(val etiqueta: String) {
    PRECIO("Barata"),
    DISTANCIA("Cercana"),
    EQUILIBRADA("Equilibrada")
}

data class Filtros(
    val busqueda: String = "",
    val combustible: Combustible = Combustible.GASOLINA_95_E5,
    val orden: Orden = Orden.PRECIO,
    /** null = sin limite de distancia. Solo se aplica si hay ubicacion y no se esta buscando por texto. */
    val radioKm: Int? = RADIO_POR_DEFECTO_KM,
    /** null = sin limite de precio. */
    val precioMax: Double? = null,
    val solo24h: Boolean = false,
    /** Vacio = todas las marcas. */
    val marcas: Set<String> = emptySet()
)

sealed interface EstadoUbicacion {
    data object Desconocida : EstadoUbicacion
    data object Solicitando : EstadoUbicacion
    data class Disponible(val latitud: Double, val longitud: Double) : EstadoUbicacion
    data object Denegada : EstadoUbicacion
    data object NoDisponible : EstadoUbicacion
}

data class ItemGasolinera(
    val gasolinera: Gasolinera,
    /** Precio del combustible seleccionado en los filtros. */
    val precio: Double,
    /** null si no hay ubicacion o la estacion no tiene coordenadas. */
    val distanciaKm: Double?
)

data class MediaProvincial(val media: Double, val muestras: Int)

data class GasolinerasUiState(
    val cargando: Boolean = false,
    /** Mostrando datos de la cache mientras se descargan los nuevos. */
    val actualizando: Boolean = false,
    val error: String? = null,
    val fecha: String = "",
    val filtros: Filtros = Filtros(),
    val ubicacion: EstadoUbicacion = EstadoUbicacion.Desconocida,
    val ubicacionFueraDeEspana: Boolean = false,
    val marcasDisponibles: List<String> = emptyList(),
    val filtrosActivos: Int = 0,
    val resultados: List<ItemGasolinera> = emptyList(),
    /** Percentiles 25 y 75 del precio entre los resultados, para marcar lo barato y lo caro. */
    val precioBarato: Double? = null,
    /** De donde salen los datos: "Avila", "Madrid y 3 mas", "toda Espana". */
    val ambito: String? = null,
    val precioCaro: Double? = null
)
