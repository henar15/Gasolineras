package com.example.gasolineras.ui.ruta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.data.remote.Lugar
import com.example.gasolineras.data.remote.RutaCalculada
import com.example.gasolineras.data.remote.RutasApi
import com.example.gasolineras.data.repository.Alcance
import com.example.gasolineras.data.repository.GasolineraRepository
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import com.example.gasolineras.domain.util.GasolineraEnRuta
import com.example.gasolineras.domain.util.PuntoGeo
import com.example.gasolineras.domain.util.RutaGeo
import com.example.gasolineras.domain.util.TramoSinEstacion
import com.example.gasolineras.domain.util.estacionesEnRuta
import com.example.gasolineras.domain.util.provinciasEnRuta
import com.example.gasolineras.domain.util.tramosSinEstacion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Cual de los dos campos se esta escribiendo. */
enum class Extremo { ORIGEN, DESTINO }

/** Desvios maximos que se ofrecen (km en linea recta desde la ruta). */
val DESVIOS_KM = listOf(1.0, 2.0, 5.0, 10.0)

/** Las provincias se descargan con el desvio maximo, asi cambiar el desvio no vuelve a la red. */
private val MARGEN_DESCARGA_KM = DESVIOS_KM.max()

/** Con mas provincias que estas sale mas a cuenta bajar el listado completo de una vez. */
private const val MAX_PROVINCIAS = 20

private const val ESPERA_BUSQUEDA_MS = 350L

data class RutaUiState(
    /** null = tu ubicacion. */
    val origen: Lugar? = null,
    val destino: Lugar? = null,
    val textoOrigen: String = "",
    val textoDestino: String = "",
    val editando: Extremo? = Extremo.DESTINO,
    val sugerencias: List<Lugar> = emptyList(),
    val buscando: Boolean = false,
    val calculando: Boolean = false,
    val error: String? = null,
    val ruta: RutaCalculada? = null,
    val combustible: Combustible = Combustible.GASOLINA_95_E5,
    val desvioKm: Double = 2.0,
    val estaciones: List<GasolineraEnRuta> = emptyList(),
    val tramos: List<TramoSinEstacion> = emptyList()
) {
    val masBarata: GasolineraEnRuta? get() = estaciones.minByOrNull { it.precio }
}

class RutaViewModel(
    private val repository: GasolineraRepository,
    private val api: RutasApi,
    combustibleInicial: Combustible
) : ViewModel() {

    private val _state = MutableStateFlow(RutaUiState(combustible = combustibleInicial))
    val state: StateFlow<RutaUiState> = _state.asStateFlow()

    /** Ultima posicion conocida del usuario (origen por defecto y sesgo de la busqueda). */
    private var usuario: PuntoGeo? = null
    private var geo: RutaGeo? = null
    private var gasolineras: List<Gasolinera> = emptyList()
    private var busqueda: Job? = null
    private var calculo: Job? = null

    fun onUbicacion(punto: PuntoGeo?) {
        usuario = punto
    }

    fun onEditar(extremo: Extremo?) = _state.update { it.copy(editando = extremo, sugerencias = emptyList()) }

    fun onTexto(extremo: Extremo, texto: String) {
        _state.update {
            when (extremo) {
                Extremo.ORIGEN -> it.copy(textoOrigen = texto, editando = extremo)
                Extremo.DESTINO -> it.copy(textoDestino = texto, editando = extremo)
            }
        }
        busqueda?.cancel()
        if (texto.trim().length < 3) {
            _state.update { it.copy(sugerencias = emptyList(), buscando = false) }
            return
        }
        busqueda = viewModelScope.launch {
            delay(ESPERA_BUSQUEDA_MS)
            _state.update { it.copy(buscando = true) }
            val lugares = runCatching { api.buscarLugares(texto.trim(), usuario) }.getOrDefault(emptyList())
            _state.update { it.copy(sugerencias = lugares, buscando = false) }
        }
    }

    /** [lugar] null en el origen = volver a "tu ubicacion". */
    fun onElegir(extremo: Extremo, lugar: Lugar?) {
        busqueda?.cancel()
        _state.update {
            when (extremo) {
                Extremo.ORIGEN -> it.copy(origen = lugar, textoOrigen = lugar?.nombre.orEmpty())
                Extremo.DESTINO -> it.copy(destino = lugar, textoDestino = lugar?.nombre.orEmpty())
            }.copy(editando = null, sugerencias = emptyList(), buscando = false)
        }
        calcular()
    }

    fun onCombustible(combustible: Combustible) {
        _state.update { it.copy(combustible = combustible) }
        recalcularEstaciones()
    }

    fun onDesvio(km: Double) {
        _state.update { it.copy(desvioKm = km) }
        recalcularEstaciones()
    }

    fun calcular() {
        val s = _state.value
        val destino = s.destino?.punto ?: return
        val origen = s.origen?.punto ?: usuario
        if (origen == null) {
            _state.update { it.copy(error = "Sin ubicación: elige un origen o activa el GPS.") }
            return
        }
        calculo?.cancel()
        calculo = viewModelScope.launch {
            _state.update { it.copy(calculando = true, error = null) }
            try {
                val ruta = api.ruta(origen, destino)
                val rutaGeo = withContext(Dispatchers.Default) { RutaGeo(ruta.puntos) }
                val ids = withContext(Dispatchers.Default) { provinciasEnRuta(rutaGeo, MARGEN_DESCARGA_KM) }
                val alcance = if (ids.size > MAX_PROVINCIAS) Alcance.Todas else Alcance.Provincias(ids)
                gasolineras = repository.cargar(alcance).gasolineras
                geo = rutaGeo
                _state.update { it.copy(ruta = ruta) }
                recalcularEstaciones()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _state.update {
                    it.copy(error = "No se pudo calcular la ruta. Comprueba la conexión.\n(${e.message})")
                }
            } finally {
                _state.update { it.copy(calculando = false) }
            }
        }
    }

    private fun recalcularEstaciones() {
        val rutaGeo = geo ?: return
        val s = _state.value
        viewModelScope.launch {
            val (estaciones, tramos) = withContext(Dispatchers.Default) {
                val enRuta = estacionesEnRuta(rutaGeo, gasolineras, s.combustible, s.desvioKm)
                enRuta to tramosSinEstacion(enRuta, rutaGeo.kmTotal)
            }
            // Si mientras tanto se ha cambiado de combustible o desvio, manda la peticion mas nueva.
            _state.update {
                if (it.combustible == s.combustible && it.desvioKm == s.desvioKm) {
                    it.copy(estaciones = estaciones, tramos = tramos)
                } else {
                    it
                }
            }
        }
    }

    fun errorMostrado() = _state.update { it.copy(error = null) }
}
