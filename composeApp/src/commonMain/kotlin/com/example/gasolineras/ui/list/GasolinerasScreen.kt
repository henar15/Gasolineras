package com.example.gasolineras.ui.list

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.platform.rememberUbicacionService
import com.example.gasolineras.ui.componentes.NivelPrecio
import com.example.gasolineras.ui.componentes.PildoraPrecio
import com.example.gasolineras.ui.format.formatearDistancia
import com.example.gasolineras.ui.theme.Iconos
import com.example.gasolineras.ui.theme.SuperficieGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun GasolinerasScreen(
    viewModel: GasolinerasViewModel,
    onGasolineraClick: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val busqueda by viewModel.busqueda.collectAsStateWithLifecycle()
    val ubicacionService = rememberUbicacionService()
    var mostrarFiltros by rememberSaveable { mutableStateOf(false) }
    val hazeState = rememberHazeState()
    val snackbar = remember { SnackbarHostState() }
    val density = LocalDensity.current
    // La lista va a pantalla completa por detras de la cromeria glass: se reserva su alto.
    var altoCabecera by remember { mutableStateOf(0.dp) }
    var altoToolbar by remember { mutableStateOf(0.dp) }

    fun pedirUbicacion() {
        viewModel.onUbicacionSolicitada()
        ubicacionService.solicitar(viewModel::onUbicacionResultado)
    }

    // Al abrir la app por primera vez pedimos la ubicacion (y el permiso si hace falta).
    LaunchedEffect(Unit) {
        if (state.ubicacion is EstadoUbicacion.Desconocida) pedirUbicacion()
    }

    // Con datos en pantalla (cache) un fallo de red es solo un aviso.
    val error = state.error
    val hayDatos = state.fecha.isNotEmpty()
    LaunchedEffect(error, hayDatos) {
        if (error != null && hayDatos) {
            snackbar.showSnackbar("No se pudieron actualizar los precios")
            viewModel.errorMostrado()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
        ) {
            val padding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = altoCabecera + 12.dp,
                bottom = altoToolbar + 24.dp
            )
            when {
                state.cargando -> CargaInicial(Modifier.padding(padding))

                error != null && !hayDatos -> Mensaje(
                    titulo = "No se pudo descargar el listado",
                    texto = "Comprueba la conexi\u00f3n. El servicio del Ministerio a veces tarda en responder." +
                        "\n\n($error)",
                    modifier = Modifier.padding(padding)
                ) {
                    Button(onClick = { viewModel.cargar(forzar = true) }) { Text("Reintentar") }
                }

                state.resultados.isEmpty() -> SinResultados(
                    state = state,
                    onVerTodas = { viewModel.onRadioChange(null) },
                    onLimpiar = viewModel::limpiarFiltros,
                    modifier = Modifier.padding(padding)
                )

                else -> ListaPaginada(
                    resultados = state.resultados,
                    claveReinicio = state.filtros to (state.ubicacion is EstadoUbicacion.Disponible),
                    precioBarato = state.precioBarato,
                    precioCaro = state.precioCaro,
                    onGasolineraClick = onGasolineraClick,
                    contentPadding = padding,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Cabecera(
            state = state,
            busqueda = busqueda,
            hazeState = hazeState,
            onBusquedaChange = viewModel::onBusquedaChange,
            onCombustibleChange = viewModel::onCombustibleChange,
            onActualizar = { viewModel.cargar(forzar = true) },
            onPedirUbicacion = ::pedirUbicacion,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { altoCabecera = with(density) { it.height.toDp() } }
        )

        BarraOrden(
            state = state,
            hazeState = hazeState,
            onOrdenChange = viewModel::onOrdenChange,
            onAbrirFiltros = { mostrarFiltros = true },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { altoToolbar = with(density) { it.height.toDp() } }
        )

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = altoToolbar)
        )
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

// ----------------------------------------------------------------- cabecera

@Composable
private fun Cabecera(
    state: GasolinerasUiState,
    busqueda: String,
    hazeState: HazeState,
    onBusquedaChange: (String) -> Unit,
    onCombustibleChange: (Combustible) -> Unit,
    onActualizar: () -> Unit,
    onPedirUbicacion: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        SuperficieGlass(hazeState, Modifier.fillMaxWidth()) {
            Column(Modifier.padding(vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextField(
                        value = busqueda,
                        onValueChange = onBusquedaChange,
                        placeholder = {
                            Text(
                                "Municipio, provincia, r\u00f3tulo o C.P.",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (busqueda.isNotEmpty()) {
                                IconButton(onClick = { onBusquedaChange("") }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Borrar b\u00fasqueda")
                                }
                            }
                        },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onActualizar, enabled = !state.actualizando && !state.cargando) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Actualizar precios")
                    }
                }

                FilaCombustibles(
                    seleccionado = state.filtros.combustible,
                    onChange = onCombustibleChange
                )

                LineaUbicacion(state = state, onPedir = onPedirUbicacion)

                AnimatedVisibility(visible = state.actualizando) {
                    LinearWavyProgressIndicator(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FilaCombustibles(seleccionado: Combustible, onChange: (Combustible) -> Unit) {
    var menuAbierto by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Combustible.entries.filter { it.principal }.forEach { combustible ->
            FilterChip(
                selected = combustible == seleccionado,
                onClick = { onChange(combustible) },
                label = { Text(combustible.etiqueta) },
                shape = CircleShape
            )
        }
        Box {
            FilterChip(
                selected = !seleccionado.principal,
                onClick = { menuAbierto = true },
                label = { Text(if (seleccionado.principal) "Otros" else seleccionado.etiqueta) },
                shape = CircleShape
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
private fun LineaUbicacion(state: GasolinerasUiState, onPedir: () -> Unit) {
    val estado = state.ubicacion
    val radio = state.filtros.radioKm
    val (texto, accion) = when (estado) {
        EstadoUbicacion.Desconocida, EstadoUbicacion.Solicitando -> "Buscando tu ubicaci\u00f3n\u2026" to null
        is EstadoUbicacion.Disponible -> when {
            state.filtros.busqueda.isNotBlank() -> "B\u00fasqueda en toda Espa\u00f1a" to null
            radio != null -> "Cerca de ti \u00b7 $radio km" to null
            else -> "Toda Espa\u00f1a, desde tu ubicaci\u00f3n" to null
        }
        EstadoUbicacion.Denegada -> "Sin permiso de ubicaci\u00f3n \u00b7 por precio" to "Activar"
        EstadoUbicacion.NoDisponible -> "GPS no disponible \u00b7 por precio" to "Reintentar"
    }
    Column(Modifier.padding(start = 16.dp, end = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Iconos.MyLocation,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text(texto, style = MaterialTheme.typography.labelLarge)
                if (hayResumen(state)) {
                    Text(
                        "${state.resultados.size} gasolineras \u00b7 datos del ${state.fecha}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (accion != null) {
                TextButton(onClick = onPedir) { Text(accion) }
            } else {
                IconButton(onClick = onPedir, enabled = estado is EstadoUbicacion.Disponible) {
                    Icon(Iconos.MyLocation, contentDescription = "Actualizar ubicaci\u00f3n")
                }
            }
        }
        if (state.filtros.orden == Orden.EQUILIBRADA && estado is EstadoUbicacion.Disponible) {
            Text(
                "Equilibrada: precio + desv\u00edo (dep\u00f3sito de 50 L, 6 L/100 km, ida y vuelta)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 22.dp, bottom = 4.dp)
            )
        }
        if (state.ubicacionFueraDeEspana) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
                Icon(
                    Icons.Filled.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Tu ubicaci\u00f3n parece estar fuera de Espa\u00f1a (\u00bfemulador?)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private fun hayResumen(state: GasolinerasUiState) =
    state.fecha.isNotEmpty() && !state.cargando && state.resultados.isNotEmpty()

// --------------------------------------------------------- barra de orden

@Composable
private fun BarraOrden(
    state: GasolinerasUiState,
    hazeState: HazeState,
    onOrdenChange: (Orden) -> Unit,
    onAbrirFiltros: () -> Unit,
    modifier: Modifier = Modifier
) {
    val conUbicacion = state.ubicacion is EstadoUbicacion.Disponible
    // Sin ubicacion solo tiene sentido ordenar por precio.
    val efectivo = if (conUbicacion) state.filtros.orden else Orden.PRECIO
    Box(
        modifier
            .navigationBarsPadding()
            .padding(bottom = 16.dp)
    ) {
        SuperficieGlass(hazeState, shape = CircleShape) {
            HorizontalFloatingToolbar(
                expanded = true,
                colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                    toolbarContainerColor = Color.Transparent
                ),
                expandedShadowElevation = 0.dp
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
                    Orden.entries.forEachIndexed { i, orden ->
                        ToggleButton(
                            checked = orden == efectivo,
                            onCheckedChange = { onOrdenChange(orden) },
                            enabled = conUbicacion || orden == Orden.PRECIO,
                            shapes = when (i) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                Orden.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            }
                        ) {
                            Text(orden.etiqueta, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                BadgedBox(
                    badge = {
                        if (state.filtrosActivos > 0) Badge { Text("${state.filtrosActivos}") }
                    }
                ) {
                    FilledTonalIconButton(onClick = onAbrirFiltros) {
                        Icon(Iconos.Tune, contentDescription = "Filtros")
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------- estados

@Composable
private fun CargaInicial(modifier: Modifier = Modifier) {
    Mensaje(
        titulo = "Descargando precios\u2026",
        texto = "La primera vez tarda unos segundos (el Ministerio env\u00eda ~12 MB). " +
            "Despu\u00e9s se guardan en el m\u00f3vil y la app abre al instante.",
        icono = null,
        modifier = modifier
    ) {}
}

@Composable
private fun Mensaje(
    titulo: String,
    texto: String,
    modifier: Modifier = Modifier,
    icono: ImageVector? = Iconos.Surtidor,
    acciones: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (icono != null) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(icono, contentDescription = null, modifier = Modifier.padding(20.dp).size(40.dp))
            }
        } else {
            LoadingIndicator(Modifier.size(72.dp))
        }
        Text(titulo, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            texto,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        acciones()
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
    Mensaje(
        titulo = "Sin resultados",
        texto = if (porRadio) {
            "No hay gasolineras con ese combustible a menos de $radio km."
        } else {
            "Ninguna gasolinera cumple estos filtros."
        },
        modifier = modifier
    ) {
        if (porRadio) Button(onClick = onVerTodas) { Text("Ver todas (sin l\u00edmite)") }
        if (state.filtrosActivos > 0 || state.filtros.busqueda.isNotBlank()) {
            OutlinedButton(onClick = onLimpiar) { Text("Limpiar filtros") }
        }
    }
}

// --------------------------------------------------------------- tarjeta

@Composable
internal fun GasolineraCard(
    item: ItemGasolinera,
    nivel: NivelPrecio,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = item.gasolinera
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = g.rotulo.ifBlank { "Gasolinera" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    g.direccion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${g.localidad} \u00b7 ${g.provincia}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.distanciaKm != null || g.abre24h) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                        item.distanciaKm?.let { Etiqueta(formatearDistancia(it), Icons.Filled.Place) }
                        if (g.abre24h) Etiqueta("24 h")
                    }
                }
            }
            PildoraPrecio(precio = item.precio, nivel = nivel)
        }
    }
}

@Composable
private fun Etiqueta(texto: String, icono: ImageVector? = null, tamanoIcono: Dp = 14.dp) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            if (icono != null) {
                Icon(icono, contentDescription = null, modifier = Modifier.size(tamanoIcono))
                Spacer(Modifier.width(4.dp))
            }
            Text(texto, style = MaterialTheme.typography.labelMedium)
        }
    }
}
