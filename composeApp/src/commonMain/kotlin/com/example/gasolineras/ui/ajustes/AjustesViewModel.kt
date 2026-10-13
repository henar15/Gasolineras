package com.example.gasolineras.ui.ajustes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.data.local.Ajustes
import com.example.gasolineras.data.local.AjustesRepositorio
import com.example.gasolineras.data.local.ModoTema
import com.example.gasolineras.domain.model.Vehiculo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AjustesViewModel(private val repositorio: AjustesRepositorio) : ViewModel() {

    // Se lee en el arranque de forma sincrona: es un fichero de dos lineas y asi el primer
    // frame ya sale con el tema correcto (sin parpadeo claro -> oscuro).
    private val _ajustes = MutableStateFlow(repositorio.leer())
    val ajustes: StateFlow<Ajustes> = _ajustes.asStateFlow()

    fun onModoTemaChange(modo: ModoTema) = cambiar { it.copy(modoTema = modo) }

    fun onAltoContrasteChange(activo: Boolean) = cambiar { it.copy(altoContraste = activo) }

    fun onVehiculoChange(vehiculo: Vehiculo) = cambiar { it.copy(vehiculo = vehiculo) }

    private fun cambiar(cambio: (Ajustes) -> Ajustes) {
        _ajustes.update(cambio)
        val valor = _ajustes.value
        viewModelScope.launch(Dispatchers.Default) { repositorio.guardar(valor) }
    }
}
