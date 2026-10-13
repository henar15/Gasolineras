@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.gasolineras.ui.list

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.platform.rememberUbicacionService
import com.example.gasolineras.ui.format.formatearDistancia
import com.example.gasolineras.ui.format.formatearPrecio

@Composable
fun GasolinerasScreen(
    viewModel: GasolinerasViewModel,
    onGasolineraClick: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ubicacionService = rememberUbicacionService()
    var mostrarFiltros by rememberSaveable { mutableStateOf(false) }

    fun pedirUbicacion() {
        viewModel.onUbicacionSolicitada()
        ubicacionService.solicitar(viewModel::onUbicacionResultado)
    }

    // Al abrir la app por primera vez pedimos la ubicacion (y el permiso si hace falta).
    LaunchedEffect(Unit) {
        if (state.ubicacion is EstadoUbicacion.Desconocida) pedirUbicacion()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gasolineras") },
                actions = {
                    TextButton(onClick = { mostrarFiltros = true }) {
                        Text(if (state.filtrosActivos > 0) "Filtros (${state.filtrosActivos})" else "Filtros")
                    }
                    TextButton(onClick = { viewModel.cargar(forzar = true) }) { Text("Actualizar") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            OutlinedTextField(
                value = state.filtros.busqueda,
                onValueChange = viewModel::onBusquedaChange,
                label = { Text("Municipio, provincia, r\u00f3tulo o C.P.") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            FilaCombustibles(
                seleccionado = state.filtros.combustible,
                onChange = viewModel::onCombustibleChange
            )

            BannerUbicacion(
                estado = state.ubicacion,
                fueraDeEspana = state.ubicacionFueraDeEspana,
                radioKm = state.filtros.radioKm,
                onPedir = ::pedirUbicacion
            )

            FilaOrden(
                seleccionado = state.filtros.orden,
                ubicacionDisponible = state.ubicacion is EstadoUbicacion.Disponible,
                onChange = viewModel::onOrdenChange
            )

            if (state.fecha.isNotEmpty() && !state.cargando && state.resultados.isNotEmpty()) {
                Text(
                    text = "${state.resultados.size} gasolineras \u00b7 Datos del Ministerio ${state.fecha}",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            when {
                state.cargando -> Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                    CircularProgressIndicator()
                }

                state.error != null && state.fecha.isEmpty() -> Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(state.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                    Button(onClick = { viewModel.cargar(forzar = true) }, modifier = Modifier.padding(top = 12.dp)) {
                        Text("Reintentar")
                    }
                }

                state.resultados.isEmpty() -> SinResultados(
                    state = state,
                    onVerTodas = { viewModel.onRadioChange(null) },
                    onLimpiar = viewModel::limpiarFiltros,
                    modifier = Modifier.weight(1f)
                )

                else -> ListaPaginada(
                    resultados = state.resultados,
                    claveReinicio = state.filtros to (state.ubicacion is EstadoUbicacion.Disponible),
                    onGasolineraClick = onGasolineraClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (mostrarFiltros) {
        FiltrosSheet(
            filtros = state.filtros,
            marcasDisponibles = state.marcasDisponibles,
            ubicacionDisponible = state.ubicacion is EstadoUbicacion.Disponible,
            onRadioChange = viewModel::onRadioChange,
            onPrecioMaxChange = viewModel::onPrecioMaxChange,
            onSolo24hChange = viewModel::onSolo24hChange,
            onMarcaToggle = viewModel::onMarcaToggle,
            onLimpiar = viewModel::limpiarFiltros,
            onCerrar = { mostrarFiltros = false }
        )
    }
}

@Composable
private fun FilaCombustibles(seleccionado: Combustible, onChange: (Combustible) -> Unit) {
    var menuAbierto by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Combustible.entries.filter { it.principal }.forEach { combustible ->
            FilterChip(
                selected = combustible == seleccionado,
                onClick = { onChange(combustible) },
                label = { Text(combustible.etiqueta) }
            )
        }
        Box {
            FilterChip(
                selected = !seleccionado.principal,
                onClick = { menuAbierto = true },
                label = { Text(if (seleccionado.principal) "Otros" else seleccionado.etiqueta) }
            )
            DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                Combustible.entries.filter { !it.principal }.forEach { combustible ->
                    DropdownMenuItem(
                        text = { Text(combustible.etiqueta) },
                        onClick = {
                            onChange(combustible)
                            menuAbierto = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilaOrden(
    seleccionado: Orden,
    ubicacionDisponible: Boolean,
    onChange: (Orden) -> Unit
) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Ordenar:", style = MaterialTheme.typography.labelMedium)
            Orden.entries.forEach { orden ->
                FilterChip(
                    selected = orden == seleccionado || (!ubicacionDisponible && orden == Orden.PRECIO),
                    enabled = ubicacionDisponible || orden == Orden.PRECIO,
                    onClick = { onChange(orden) },
                    label = { Text(orden.etiqueta) }
                )
            }
        }
        if (seleccionado == Orden.EQUILIBRADA && ubicacionDisponible) {
            Text(
                text = "Precio y desv\u00edo juntos (dep\u00f3sito de 50 L, 6 L/100 km, ida y vuelta).",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BannerUbicacion(
    estado: EstadoUbicacion,
    fueraDeEspana: Boolean,
    radioKm: Int?,
    onPedir: () -> Unit
) {
    when (estado) {
        EstadoUbicacion.Desconocida, EstadoUbicacion.Solicitando -> Text(
            text = "Buscando tu ubicaci\u00f3n...",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )

        is EstadoUbicacion.Disponible -> Column(Modifier.padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (radioKm != null) "Cerca de ti (radio de $radioKm km)" else "Toda Espa\u00f1a, desde tu ubicaci\u00f3n",
                    style = MaterialTheme.typography.labelMedium
                )
                TextButton(onClick = onPedir) { Text("Actualizar ubicaci\u00f3n") }
            }
            if (fueraDeEspana) {
                Text(
                    text = "Tu ubicaci\u00f3n parece estar fuera de Espa\u00f1a. Si usas el emulador, " +
                        "ponla en Espa\u00f1a desde sus controles extendidos (Location).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        EstadoUbicacion.Denegada, EstadoUbicacion.NoDisponible -> Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (estado == EstadoUbicacion.Denegada) {
                        "Sin permiso de ubicaci\u00f3n. Mostrando toda Espa\u00f1a por precio."
                    } else {
                        "No se pudo obtener tu ubicaci\u00f3n. Comprueba que el GPS est\u00e1 activado."
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(onClick = onPedir) { Text("Usar mi ubicaci\u00f3n") }
            }
        }
    }
}

@Composable
private fun SinResultados(
    state: GasolinerasUiState,
    onVerTodas: () -> Unit,
    onLimpiar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val radio = state.filtros.radioKm
    val porRadio = state.ubicacion is EstadoUbicacion.Disponible &&
        radio != null && state.filtros.busqueda.isBlank()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (porRadio) {
                "No hay gasolineras con ese combustible a menos de $radio km."
            } else {
                "Sin resultados con estos filtros."
            }
        )
        if (porRadio) {
            Button(onClick = onVerTodas, modifier = Modifier.padding(top = 12.dp)) {
                Text("Ver todas (sin l\u00edmite)")
            }
        }
        if (state.filtrosActivos > 0 || state.filtros.busqueda.isNotBlank()) {
            OutlinedButton(onClick = onLimpiar, modifier = Modifier.padding(top = 8.dp)) {
                Text("Limpiar filtros")
            }
        }
    }
}

@Composable
internal fun GasolineraCard(item: ItemGasolinera, onClick: () -> Unit) {
    val g = item.gasolinera
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = g.rotulo.ifBlank { "Gasolinera" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(g.direccion, style = MaterialTheme.typography.bodyMedium)
                Text("${g.localidad} (${g.provincia})", style = MaterialTheme.typography.bodySmall)
                Text(
                    text = g.horario,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatearPrecio(item.precio),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                item.distanciaKm?.let {
                    Text(text = formatearDistancia(it), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
