package com.example.gasolineras.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.data.repository.GasolineraRepository
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import com.example.gasolineras.domain.util.MARCA_OTRAS
import com.example.gasolineras.domain.util.distanciaKm
import com.example.gasolineras.domain.util.estaEnEspana
import com.example.gasolineras.platform.UbicacionResultado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class Datos(
    val cargando: Boolean = false,
    val error: String? = null,
    val fecha: String = "",
    val gasolineras: List<Gasolinera> = emptyList(),
    val marcas: List<String> = emptyList()
)

class GasolinerasViewModel(
    private val repository: GasolineraRepository
) : ViewModel() {

    private val datos = MutableStateFlow(Datos(cargando = true))
    private val filtros = MutableStateFlow(Filtros())
    private val ubicacion = MutableStateFlow<EstadoUbicacion>(EstadoUbicacion.Desconocida)
    private var trabajoCarga: Job? = null

    /**
     * El filtrado y la ordenacion de ~11.000 estaciones se hacen aqui, fuera del hilo principal,
     * y solo cuando cambian los datos, los filtros o la ubicacion (no en cada recomposicion).
     */
    val uiState: StateFlow<GasolinerasUiState> =
        combine(datos, filtros, ubicacion) { d, f, u -> construirUiState(d, f, u) }
            .flowOn(Dispatchers.Default)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = GasolinerasUiState(cargando = true)
            )

    init {
        cargar()
    }

    // ------------------------------------------------------------------ datos

    fun cargar() {
        if (trabajoCarga?.isActive == true) return
        datos.update { it.copy(cargando = true, error = null) }
        trabajoCarga = viewModelScope.launch {
            repository.obtenerGasolineras()
                .onSuccess { listado ->
                    datos.value = Datos(
                        cargando = false,
                        error = null,
                        fecha = listado.fecha,
                        gasolineras = listado.gasolineras,
                        marcas = calcularMarcas(listado.gasolineras)
                    )
                }
                .onFailure { e ->
                    datos.update {
                        it.copy(cargando = false, error = e.message ?: "No se pudo cargar el listado")
                    }
                }
        }
    }

    fun gasolineraPorId(id: String): Gasolinera? =
        datos.value.gasolineras.firstOrNull { it.id == id }

    /** Media del combustible entre las estaciones de la provincia (minimo 3 muestras). */
    fun mediaProvincia(provincia: String, combustible: Combustible): MediaProvincial? {
        var suma = 0.0
        var muestras = 0
        for (g in datos.value.gasolineras) {
            if (g.provincia != provincia) continue
            val precio = g.precios[combustible] ?: continue
            suma += precio
            muestras++
        }
        return if (muestras >= 3) MediaProvincial(suma / muestras, muestras) else null
    }

    // ---------------------------------------------------------------- filtros

    fun onBusquedaChange(texto: String) = filtros.update { it.copy(busqueda = texto) }

    fun onCombustibleChange(combustible: Combustible) =
        filtros.update { it.copy(combustible = combustible) }

    fun onOrdenChange(orden: Orden) = filtros.update { it.copy(orden = orden) }

    fun onRadioChange(radioKm: Int?) = filtros.update { it.copy(radioKm = radioKm) }

    fun onPrecioMaxChange(precioMax: Double?) = filtros.update { it.copy(precioMax = precioMax) }

    fun onSolo24hChange(solo24h: Boolean) = filtros.update { it.copy(solo24h = solo24h) }

    fun onMarcaToggle(marca: String) = filtros.update { f ->
        f.copy(marcas = if (marca in f.marcas) f.marcas - marca else f.marcas + marca)
    }

    /** Restablece los filtros, conservando combustible y orden. */
    fun limpiarFiltros() = filtros.update {
        Filtros(combustible = it.combustible, orden = it.orden)
    }

    // -------------------------------------------------------------- ubicacion

    fun onUbicacionSolicitada() {
        ubicacion.value = EstadoUbicacion.Solicitando
    }

    fun onUbicacionResultado(resultado: UbicacionResultado) {
        ubicacion.value = when (resultado) {
            is UbicacionResultado.Ok -> EstadoUbicacion.Disponible(resultado.latitud, resultado.longitud)
            UbicacionResultado.PermisoDenegado -> EstadoUbicacion.Denegada
            UbicacionResultado.NoDisponible -> EstadoUbicacion.NoDisponible
        }
    }
}

private fun calcularMarcas(gasolineras: List<Gasolinera>): List<String> {
    val conteo = gasolineras.groupingBy { it.marca }.eachCount()
    val conocidas = conteo.entries
        .filter { it.key != MARCA_OTRAS }
        .sortedByDescending { it.value }
        .map { it.key }
    return if (MARCA_OTRAS in conteo) conocidas + MARCA_OTRAS else conocidas
}

private fun construirUiState(
    d: Datos,
    f: Filtros,
    u: EstadoUbicacion
): GasolinerasUiState {
    val posicion = u as? EstadoUbicacion.Disponible
    val texto = f.busqueda.trim()
    // Si el usuario busca por texto, el radio no se aplica (puede estar buscando otra ciudad).
    val radio = if (posicion != null && texto.isEmpty()) f.radioKm?.toDouble() else null
    val precioMax = f.precioMax

    val resultados = ArrayList<ItemGasolinera>()
    for (g in d.gasolineras) {
        val precio = g.precios[f.combustible] ?: continue
        if (precioMax != null && precio > precioMax) continue
        if (f.solo24h && !g.abre24h) continue
        if (f.marcas.isNotEmpty() && g.marca !in f.marcas) continue
        if (texto.isNotEmpty() && !g.coincide(texto)) continue

        var distancia: Double? = null
        val lat = g.latitud
        val lon = g.longitud
        if (posicion != null && lat != null && lon != null) {
            distancia = distanciaKm(posicion.latitud, posicion.longitud, lat, lon)
        }
        if (radio != null && (distancia == null || distancia > radio)) continue

        resultados.add(ItemGasolinera(g, precio, distancia))
    }

    // Sin ubicacion no se puede ordenar por distancia: se cae a precio.
    val orden = if (posicion == null) Orden.PRECIO else f.orden
    when (orden) {
        Orden.PRECIO -> resultados.sortWith(
            compareBy<ItemGasolinera>({ it.precio }, { it.distanciaKm ?: Double.MAX_VALUE })
        )

        Orden.DISTANCIA -> resultados.sortWith(
            compareBy<ItemGasolinera>({ it.distanciaKm ?: Double.MAX_VALUE }, { it.precio })
        )

        Orden.EQUILIBRADA -> resultados.sortWith(
            compareBy<ItemGasolinera> {
                it.precio * (LITROS_DEPOSITO + LITROS_POR_KM_IDA_VUELTA * (it.distanciaKm ?: 0.0))
            }
        )
    }

    var activos = 0
    if (f.precioMax != null) activos++
    if (f.solo24h) activos++
    if (f.marcas.isNotEmpty()) activos++
    if (f.radioKm != RADIO_POR_DEFECTO_KM) activos++

    return GasolinerasUiState(
        cargando = d.cargando,
        error = d.error,
        fecha = d.fecha,
        filtros = f,
        ubicacion = u,
        ubicacionFueraDeEspana = posicion != null && !estaEnEspana(posicion.latitud, posicion.longitud),
        marcasDisponibles = d.marcas,
        filtrosActivos = activos,
        resultados = resultados
    )
}
