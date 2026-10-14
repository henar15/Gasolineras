package com.example.gasolineras.ui.favoritas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.data.local.FavoritasRepositorio
import com.example.gasolineras.data.repository.Alcance
import com.example.gasolineras.data.repository.GasolineraRepository
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Favorita
import com.example.gasolineras.domain.model.Gasolinera
import com.example.gasolineras.platform.ControlAlertas
import com.example.gasolineras.ui.componentes.NivelPrecio
import com.example.gasolineras.ui.componentes.PantallaHerramienta
import com.example.gasolineras.ui.componentes.PildoraPrecio
import com.example.gasolineras.ui.componentes.aDecimal
import com.example.gasolineras.ui.format.formatearDecimal
import com.example.gasolineras.ui.format.formatearPrecio
import com.example.gasolineras.ui.format.formatoTitulo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FavoritasUiState(
    val cargando: Boolean = false,
    val error: Boolean = false,
    /** Ficha actual de cada favorita (precios de hoy), por id. */
    val gasolineras: Map<String, Gasolinera> = emptyMap()
)

/** Descarga solo las provincias de las favoritas para mostrar su precio de hoy. */
class FavoritasViewModel(
    private val repository: GasolineraRepository,
    private val favoritas: FavoritasRepositorio
) : ViewModel() {
    private val _state = MutableStateFlow(FavoritasUiState())
    val state: StateFlow<FavoritasUiState> = _state.asStateFlow()

    fun cargar() {
        // El trabajo en segundo plano ha podido marcar avisos: se relee el fichero.
        favoritas.recargar()
        val provincias = favoritas.items.value.map { it.idProvincia }.toSet()
        if (provincias.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(cargando = true, error = false) }
            runCatching { repository.cargar(Alcance.Provincias(provincias)) }
                .onSuccess { listado ->
                    val ids = favoritas.items.value.map { it.id }.toSet()
                    _state.update {
                        it.copy(
                            cargando = false,
                            gasolineras = listado.gasolineras.filter { g -> g.id in ids }.associateBy(Gasolinera::id)
                        )
                    }
                }
                .onFailure { _state.update { it.copy(cargando = false, error = true) } }
        }
    }
}

@Composable
fun FavoritasScreen(
    viewModel: FavoritasViewModel,
    favoritas: FavoritasRepositorio,
    alertas: ControlAlertas,
    onGasolineraClick: (String) -> Unit,
    onBack: () -> Unit
) {
    val lista by favoritas.items.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var editando by remember { mutableStateOf<Favorita?>(null) }

    LaunchedEffect(Unit) { viewModel.cargar() }
    // La comprobacion en segundo plano solo existe mientras haya alguna favorita con umbral.
    LaunchedEffect(lista) { alertas.programar(lista.any { it.umbral != null }) }

    PantallaHerramienta(titulo = "Favoritas y alertas", onBack = onBack) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (state.cargando) LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (lista.isEmpty()) {
                    item {
                        Text(
                            "Aún no tienes favoritas. Toca el corazón en la ficha de una gasolinera para " +
                                "seguir su precio y, si quieres, recibir un aviso cuando baje del precio que elijas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (state.error) {
                    item {
                        Text(
                            "No se pudieron descargar los precios de hoy.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                items(lista, key = { it.id }) { f ->
                    FilaFavorita(
                        f = f,
                        gasolinera = state.gasolineras[f.id],
                        alertasDisponibles = alertas.disponible,
                        onClick = { onGasolineraClick(f.id) },
                        onAlerta = { editando = f },
                        onBorrar = { favoritas.quitar(f.id) }
                    )
                }
                if (lista.isNotEmpty() && !alertas.disponible) {
                    item {
                        Text(
                            "Los avisos de bajada de precio aún no están disponibles en este dispositivo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            SnackbarHost(snackbar)
        }
    }

    editando?.let { f ->
        DialogoAlerta(
            f = f,
            gasolinera = state.gasolineras[f.id],
            onGuardar = { nueva ->
                editando = null
                favoritas.actualizar(nueva.copy(avisada = false))
                if (nueva.umbral != null) {
                    alertas.pedirPermiso { ok ->
                        if (!ok) {
                            scope.launch {
                                snackbar.showSnackbar("Sin permiso de notificaciones no podré avisarte")
                            }
                        }
                    }
                }
            },
            onCerrar = { editando = null }
        )
    }
}

@Composable
private fun FilaFavorita(
    f: Favorita,
    gasolinera: Gasolinera?,
    alertasDisponibles: Boolean,
    onClick: () -> Unit,
    onAlerta: () -> Unit,
    onBorrar: () -> Unit
) {
    val precio = gasolinera?.precios?.get(f.combustible)
    val umbral = f.umbral
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(f.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "${f.localidad.formatoTitulo()} · ${f.combustible.etiqueta}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (alertasDisponibles) {
                    Text(
                        if (umbral == null) "Sin aviso" else "Aviso si baja de ${formatearPrecio(umbral)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (umbral == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (precio != null) {
                val nivel = when {
                    umbral == null -> NivelPrecio.NORMAL
                    precio <= umbral -> NivelPrecio.BARATO
                    else -> NivelPrecio.NORMAL
                }
                PildoraPrecio(precio = precio, nivel = nivel)
            }
            if (alertasDisponibles) {
                IconButton(onClick = onAlerta) {
                    Icon(Icons.Filled.Notifications, contentDescription = "Aviso de precio de ${f.nombre}")
                }
            }
            IconButton(onClick = onBorrar) {
                Icon(Icons.Filled.Delete, contentDescription = "Quitar ${f.nombre} de favoritas", Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun DialogoAlerta(
    f: Favorita,
    gasolinera: Gasolinera?,
    onGuardar: (Favorita) -> Unit,
    onCerrar: () -> Unit
) {
    var combustible by remember { mutableStateOf(f.combustible) }
    val actual = gasolinera?.precios?.get(combustible)
    // Por defecto, 2 centimos por debajo del precio de hoy.
    var texto by remember(combustible) {
        mutableStateOf(
            f.umbral?.takeIf { combustible == f.combustible }?.let { formatearDecimal(it, 3) }
                ?: actual?.let { formatearDecimal(it - 0.02, 3) }.orEmpty()
        )
    }
    val umbral = texto.aDecimal()?.takeIf { it > 0 }
    val opciones: List<Combustible> = gasolinera?.precios?.keys?.sortedBy { it.ordinal } ?: listOf(f.combustible)

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Aviso de bajada") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (opciones.size > 1) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        opciones.forEach { c ->
                            FilterChip(selected = combustible == c, onClick = { combustible = c }, label = { Text(c.etiqueta) })
                        }
                    }
                }
                actual?.let {
                    Text("Hoy: ${formatearPrecio(it)}", style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedTextField(
                    value = texto,
                    onValueChange = { texto = it },
                    label = { Text("Avísame si baja de (€/L)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Text(
                    "Se comprueba unas 4 veces al día y avisa una vez por cada bajada.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(enabled = umbral != null, onClick = { onGuardar(f.copy(combustible = combustible, umbral = umbral)) }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            Row {
                if (f.umbral != null) {
                    TextButton(onClick = { onGuardar(f.copy(umbral = null)) }) { Text("Quitar aviso") }
                }
                TextButton(onClick = onCerrar) { Text("Cancelar") }
            }
        }
    )
}
