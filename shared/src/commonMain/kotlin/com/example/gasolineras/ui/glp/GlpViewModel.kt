package com.example.gasolineras.ui.glp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.data.repository.Alcance
import com.example.gasolineras.data.repository.GasolineraRepository
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import com.example.gasolineras.domain.util.OpcionRepostaje
import com.example.gasolineras.domain.util.PuntoGeo
import com.example.gasolineras.domain.util.distanciaKm
import com.example.gasolineras.domain.util.provinciasEnRadio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Radios de busqueda que se ofrecen: el GLP escasea, a veces hay que mirar mas lejos. */
val RADIOS_GLP_KM = listOf(10, 25, 50)

data class GlpUiState(
    val cargando: Boolean = false,
    val error: String? = null,
    val radioKm: Int = 25,
    /** Gasolineras con el combustible principal del coche en el radio, de la mas cercana a la mas lejana. */
    val principal: List<OpcionRepostaje> = emptyList(),
    val glp: List<OpcionRepostaje> = emptyList()
)

/**
 * Descarga solo las provincias del radio (independiente de los filtros de la lista: aunque la lista
 * este en otro combustible o con 5 km, aqui hace falta ver el combustible principal y GLP alrededor).
 */
class GlpViewModel(private val repository: GasolineraRepository) : ViewModel() {

    private val _state = MutableStateFlow(GlpUiState())
    val state: StateFlow<GlpUiState> = _state.asStateFlow()

    private var posicion: PuntoGeo? = null
    private var principalCoche: Combustible = Combustible.GASOLINA_95_E5
    private var gasolineras: List<Gasolinera> = emptyList()
    private var carga: Job? = null

    fun configurar(posicion: PuntoGeo?, principalCoche: Combustible) {
        val cambiaPosicion = posicion != this.posicion
        this.posicion = posicion
        this.principalCoche = principalCoche
        if (cambiaPosicion) cargar() else recalcular()
    }

    fun onRadio(km: Int) {
        _state.update { it.copy(radioKm = km) }
        cargar()
    }

    fun cargar() {
        val p = posicion ?: return
        carga?.cancel()
        carga = viewModelScope.launch {
            _state.update { it.copy(cargando = true, error = null) }
            runCatching {
                repository.cargar(Alcance.Provincias(provinciasEnRadio(p.lat, p.lon, _state.value.radioKm.toDouble())))
            }.onSuccess {
                gasolineras = it.gasolineras
                recalcular()
                _state.update { s -> s.copy(cargando = false) }
            }.onFailure { e ->
                _state.update { it.copy(cargando = false, error = e.message ?: "No se pudieron descargar los precios") }
            }
        }
    }

    private fun recalcular() {
        val p = posicion ?: return
        val radio = _state.value.radioKm.toDouble()
        val principalCoche = principalCoche
        viewModelScope.launch {
            val (gas, glp) = withContext(Dispatchers.Default) {
                opciones(p, radio, principalCoche) to opciones(p, radio, Combustible.GLP)
            }
            _state.update { it.copy(principal = gas, glp = glp) }
        }
    }

    private fun opciones(p: PuntoGeo, radio: Double, combustible: Combustible): List<OpcionRepostaje> =
        gasolineras.mapNotNull { g ->
            val precio = g.precios[combustible] ?: return@mapNotNull null
            val lat = g.latitud ?: return@mapNotNull null
            val lon = g.longitud ?: return@mapNotNull null
            val km = distanciaKm(p.lat, p.lon, lat, lon)
            if (km > radio) null else OpcionRepostaje(g, precio, km)
        }.sortedBy { it.distanciaKm }
}
