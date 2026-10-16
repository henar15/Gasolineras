package com.example.gasolineras.ui.list

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp
import com.example.gasolineras.platform.ManejarAtras
import com.example.gasolineras.platform.MapaGasolineras
import com.example.gasolineras.platform.PuntoMapa
import com.example.gasolineras.ui.componentes.nivelPrecio
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Vehiculo
import com.example.gasolineras.platform.rememberUbicacionService
import com.example.gasolineras.ui.componentes.NivelPrecio
import com.example.gasolineras.ui.componentes.PildoraPrecio
import com.example.gasolineras.ui.format.formatearDistancia
import com.example.gasolineras.ui.theme.Iconos
import com.example.gasolineras.ui.theme.LocalNavAnimatedVisibilityScope
import com.example.gasolineras.ui.theme.LocalSharedTransitionScope
import com.example.gasolineras.ui.theme.SuperficieGlass
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.example.gasolineras.data.local.Ajustes
import com.example.gasolineras.data.local.ModoTema
import com.example.gasolineras.ui.ajustes.AjustesSheet
import com.example.gasolineras.ui.componentes.rememberHaptica
import com.example.gasolineras.ui.format.distanciaHablada
import com.example.gasolineras.ui.format.formatearDecimal
import com.example.gasolineras.ui.format.fechaCorta
import com.example.gasolineras.ui.format.formatoTitulo
import com.example.gasolineras.ui.format.precioHablado
import com.example.gasolineras.ui.theme.coloresProvincia
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.example.gasolineras.domain.util.EstadoApertura
import com.example.gasolineras.domain.util.estadoApertura
import com.example.gasolineras.domain.util.monogramaMarca
import com.example.gasolineras.ui.format.textoApertura
import com.example.gasolineras.ui.theme.LocalColoresPrecio
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

@Composable
fun GasolinerasScreen(
    viewModel: GasolinerasViewModel,
    ajustes: Ajustes,
    onModoTemaChange: (ModoTema) -> Unit,
    onAltoContrasteChange: (Boolean) -> Unit,
    onVehiculoChange: (Vehiculo) -> Unit,
    onGasolineraClick: (String) -> Unit,
    onAbrirAjustes: (() -> Unit)? = null,
    onHerramienta: (Herramienta) -> Unit = {},
    onPrivacidadAnuncios: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var modoMapa by rememberSaveable { mutableStateOf(false) }
    var seleccionMapa by rememberSaveable { mutableStateOf<String?>(null) }
    // Atras en el mapa: primero cierra la tarjeta del punto tocado y despues vuelve a la lista.
    ManejarAtras(activo = modoMapa) {
        if (seleccionMapa != null) seleccionMapa = null else modoMapa = false
    }
    val busqueda by viewModel.busqueda.collectAsStateWithLifecycle()
    val ubicacionService = rememberUbicacionService()
    val haptica = rememberHaptica()
    var mostrarFiltros by rememberSaveable { mutableStateOf(false) }
    var mostrarAjustes by rememberSaveable { mutableStateOf(false) }
    val hazeState = rememberHazeState()
    val snackbar = remember { SnackbarHostState() }
    val density = LocalDensity.current
    // La lista va a pantalla completa por detras de la cromeria glass: se reserva su alto.
    var altoCabecera by remember { mutableStateOf(0.dp) }
    var altoToolbar by remember { mutableStateOf(0.dp) }
    var scrollAcumulado by remember { mutableFloatStateOf(0f) }
    var visiblePildora by rememberSaveable { mutableStateOf(true) }
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                scrollAcumulado += available.y
                if (scrollAcumulado < -36f && visiblePildora) {
                    visiblePildora = false
                    scrollAcumulado = 0f
                } else if (scrollAcumulado > 36f && !visiblePildora) {
                    visiblePildora = true
                    scrollAcumulado = 0f
                }
                return Offset.Zero
            }
        }
    }
    val minutoActual = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()) }
    LaunchedEffect(state.filtros, state.cargando, state.resultados.isEmpty()) {
        visiblePildora = true
    }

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
            haptica.error()
            snackbar.showSnackbar("No se pudieron actualizar los precios")
            viewModel.errorMostrado()
        }
    }

    // Haptica de "hecho" solo cuando termina una actualizacion que pidio el usuario o el sistema
    // en segundo plano (actualizando true -> false sin error), no en cada recomposicion.
    var estabaActualizando by remember { mutableStateOf(false) }
    LaunchedEffect(state.actualizando) {
        if (estabaActualizando && !state.actualizando && state.error == null) haptica.confirmar()
        estabaActualizando = state.actualizando
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        // Deslizar hacia abajo para actualizar. El indicador sale por debajo de la cabecera glass.
        val estadoPull = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = state.actualizando,
            onRefresh = { viewModel.cargar(forzar = true) },
            state = estadoPull,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScrollConnection)
                .hazeSource(hazeState),
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = estadoPull,
                    isRefreshing = state.actualizando,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = altoCabecera)
                )
            }
        ) {
            val padding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = altoCabecera + 12.dp,
                bottom = altoToolbar + 24.dp
            )
            when {
                state.cargando -> CargaInicial(state.ubicacion, Modifier.padding(padding))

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

                // El mapa va por encima, fuera del PullToRefreshBox: aqui no se pinta nada.
                modoMapa -> Unit

                else -> ListaPaginada(
                    resultados = state.resultados,
                    claveReinicio = state.filtros to (state.ubicacion is EstadoUbicacion.Disponible),
                    precioBarato = state.precioBarato,
                    precioCaro = state.precioCaro,
                    mediasProvinciales = state.mediasProvinciales,
                    minutoActual = minutoActual,
                    onGasolineraClick = onGasolineraClick,
                    contentPadding = padding,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (modoMapa && !state.cargando && state.resultados.isNotEmpty()) {
            MapaResultados(
                state = state,
                seleccion = seleccionMapa,
                onSeleccion = { seleccionMapa = it },
                onGasolineraClick = onGasolineraClick,
                minutoActual = minutoActual,
                // Empieza bajo las esquinas redondeadas de la cabecera, que asi dejan ver el mapa.
                arriba = (altoCabecera - 32.dp).coerceAtLeast(0.dp),
                abajo = altoToolbar,
                modifier = Modifier.fillMaxSize()
            )
        }

        Cabecera(
            state = state,
            busqueda = busqueda,
            hazeState = hazeState,
            onBusquedaChange = viewModel::onBusquedaChange,
            onCombustibleChange = {
                haptica.seleccion()
                viewModel.onCombustibleChange(it)
            },
            onActualizar = { viewModel.cargar(forzar = true) },
            onPedirUbicacion = ::pedirUbicacion,
            onAbrirAjustes = {
                if (onAbrirAjustes != null) {
                    onAbrirAjustes()
                } else {
                    mostrarAjustes = true
                }
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { altoCabecera = with(density) { it.height.toDp() } }
        )

        BarraOrden(
            state = state,
            hazeState = hazeState,
            visible = modoMapa || visiblePildora,
            onAltoToolbarChanged = { altoToolbar = it },
            onOrdenChange = {
                haptica.seleccion()
                viewModel.onOrdenChange(it)
            },
            onAbrirFiltros = { mostrarFiltros = true },
            modoMapa = modoMapa,
            onModoMapaChange = {
                modoMapa = it
                seleccionMapa = null
            },
            modifier = Modifier.align(Alignment.BottomCenter)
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
            onRadioChange = {
                haptica.seleccion()
                viewModel.onRadioChange(it)
            },
            onPrecioMaxChange = {
                // El slider emite muchos eventos por paso: solo vibra al cambiar de valor.
                if (it != state.filtros.precioMax) haptica.paso()
                viewModel.onPrecioMaxChange(it)
            },
            onSolo24hChange = {
                haptica.alternar(it)
                viewModel.onSolo24hChange(it)
            },
            onMarcaToggle = { marca ->
                haptica.alternar(marca !in state.filtros.marcas)
                viewModel.onMarcaToggle(marca)
            },
            onLimpiar = viewModel::limpiarFiltros,
            onCerrar = { mostrarFiltros = false }
        )
    }

    if (mostrarAjustes) {
        AjustesSheet(
            ajustes = ajustes,
            onModoTemaChange = onModoTemaChange,
            onAltoContrasteChange = onAltoContrasteChange,
            onVehiculoChange = onVehiculoChange,
            onCerrar = { mostrarAjustes = false },
            onPrivacidadAnuncios = onPrivacidadAnuncios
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
    onAbrirAjustes: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Cabecera a sangre: el cristal empieza en el borde superior e incluye la barra de estado, asi la
    // lista que pasa por detras queda desenfocada tambien bajo los iconos del sistema. Solo se
    // redondean las esquinas de abajo.
    SuperficieGlass(
        hazeState,
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
    ) {
        Column(
            Modifier
                .statusBarsPadding()
                .padding(top = 4.dp, bottom = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextField(
                    value = busqueda,
                    onValueChange = onBusquedaChange,
                    placeholder = {
                        Text(
                            // Corto: con dos iconos a la derecha el texto largo se cortaba.
                            "Municipio, r\u00f3tulo o C.P.",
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
                IconButton(onClick = onAbrirAjustes) {
                    Icon(Icons.Filled.Settings, contentDescription = "Ajustes")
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

@Composable
internal fun FilaCombustibles(seleccionado: Combustible, onChange: (Combustible) -> Unit) {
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
                        listOfNotNull(
                            "${state.resultados.size} gasolineras",
                            state.ambito,
                            "precios de ${fechaCorta(state.fecha)}"
                        ).joinToString(" \u00b7 "),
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
                state.filtros.vehiculo.let { v ->
                    "Equilibrada: precio + desv\u00edo (dep\u00f3sito de ${v.litrosDeposito} L, " +
                        "${formatearDecimal(v.consumoL100, 1)} L/100 km, ida y vuelta)"
                },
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
    visible: Boolean,
    onAltoToolbarChanged: (Dp) -> Unit,
    onOrdenChange: (Orden) -> Unit,
    onAbrirFiltros: () -> Unit,
    modoMapa: Boolean,
    onModoMapaChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val conUbicacion = state.ubicacion is EstadoUbicacion.Disponible
    // Sin ubicacion solo tiene sentido ordenar por precio.
    val efectivo = if (conUbicacion) state.filtros.orden else Orden.PRECIO
    val motion = MaterialTheme.motionScheme
    val density = LocalDensity.current
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(animationSpec = motion.fastSpatialSpec()) { it } + fadeIn(animationSpec = motion.fastEffectsSpec()),
        exit = slideOutVertically(animationSpec = motion.fastSpatialSpec()) { it } + fadeOut(animationSpec = motion.fastEffectsSpec()),
        modifier = modifier
    ) {
        Box(
            Modifier
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
                .onSizeChanged { if (it.height > 0) onAltoToolbarChanged(with(density) { it.height.toDp() }) }
        ) {
            SuperficieGlass(hazeState, shape = CircleShape) {
                HorizontalFloatingToolbar(
                    expanded = true,
                    colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                        toolbarContainerColor = Color.Transparent
                    ),
                    expandedShadowElevation = 0.dp
                ) {
                    // En el mapa el orden no cambia nada: solo filtros y volver a la lista.
                    if (!modoMapa) Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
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
                    if (!modoMapa) Spacer(Modifier.width(8.dp))
                    BadgedBox(
                        badge = {
                            if (state.filtrosActivos > 0) Badge { Text("${state.filtrosActivos}") }
                        }
                    ) {
                        FilledTonalIconButton(onClick = onAbrirFiltros) {
                            Icon(Iconos.Tune, contentDescription = "Filtros")
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    FilledTonalButton(
                        onClick = { onModoMapaChange(!modoMapa) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            if (modoMapa) Icons.AutoMirrored.Filled.List else Iconos.Mapa,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (modoMapa) "Ver Lista" else "Ver Mapa",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------ herramientas

enum class Herramienta(val titulo: String) {
    RUTA("Gasolineras en mi ruta"),
    GLP("¿Me conviene el GLP?"),
    REPOSTAJES("Mis repostajes"),
    FAVORITAS("Favoritas y alertas")
}


// ------------------------------------------------------------------- mapa

/**
 * Los resultados de la lista (mismo combustible, radio y filtros) como puntos en el mapa: en un viaje
 * con GLP se ve de un vistazo cuantas hay y donde. Tocar un punto muestra su tarjeta.
 */
@Composable
private fun MapaResultados(
    state: GasolinerasUiState,
    seleccion: String?,
    onSeleccion: (String?) -> Unit,
    onGasolineraClick: (String) -> Unit,
    minutoActual: LocalDateTime,
    arriba: Dp,
    abajo: Dp,
    modifier: Modifier = Modifier
) {
    val puntos = remember(state.resultados, state.precioBarato, state.precioCaro) {
        state.resultados.mapNotNull { item ->
            val g = item.gasolinera
            val lat = g.latitud ?: return@mapNotNull null
            val lon = g.longitud ?: return@mapNotNull null
            PuntoMapa(
                id = g.id,
                lat = lat,
                lon = lon,
                etiqueta = formatearDecimal(item.precio, 3),
                nivel = nivelPrecio(item.precio, state.precioBarato, state.precioCaro)
            )
        }
    }
    val posicion = state.ubicacion as? EstadoUbicacion.Disponible
    val seleccionado = state.resultados.firstOrNull { it.gasolinera.id == seleccion }
    Box(modifier.padding(top = arriba)) {
        MapaGasolineras(
            puntos = puntos,
            usuario = posicion?.let { it.latitud to it.longitud },
            ruta = emptyList(),
            seleccionado = seleccion,
            onPuntoClick = { onSeleccion(it) },
            // Se reencuadra al cambiar el combustible o los filtros, no al tocar un punto.
            claveEncuadre = state.filtros to (posicion != null),
            contentPadding = PaddingValues(top = 32.dp),
            modifier = Modifier.fillMaxSize()
        )
        if (seleccionado != null) {
            GasolineraCard(
                item = seleccionado,
                nivel = nivelPrecio(seleccionado.precio, state.precioBarato, state.precioCaro),
                mediaProvincial = state.mediasProvinciales[seleccionado.gasolinera.idProvincia],
                minutoActual = minutoActual,
                onClick = { onGasolineraClick(seleccionado.gasolinera.id) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = abajo + 8.dp)
            )
        }
    }
}

// -------------------------------------------------------------- estados

@Composable
private fun CargaInicial(ubicacion: EstadoUbicacion, modifier: Modifier = Modifier) {
    val (titulo, texto) = when (ubicacion) {
        EstadoUbicacion.Desconocida, EstadoUbicacion.Solicitando ->
            "Buscando tu ubicaci\u00f3n\u2026" to "As\u00ed solo descargamos los precios de tu zona."
        is EstadoUbicacion.Disponible ->
            "Descargando precios de tu zona\u2026" to "Despu\u00e9s se guardan en el m\u00f3vil y la app abre al instante."
        else -> "Descargando precios de toda Espa\u00f1a\u2026" to
            "Sin ubicaci\u00f3n hay que bajar el listado completo (~12 MB); la primera vez tarda unos segundos."
    }
    Mensaje(titulo = titulo, texto = texto, icono = null, modifier = modifier) {}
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
    mediaProvincial: MediaProvincial? = null,
    minutoActual: LocalDateTime = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()) },
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = item.gasolinera
    val nombre = g.rotulo.ifBlank { "Gasolinera" }
    val direccion = remember(g.id) { g.direccion.formatoTitulo() }
    val localidad = remember(g.id) { g.localidad.formatoTitulo() }
    val provincia = remember(g.id) { g.provincia.formatoTitulo() }

    val estadoAperturaActual = remember(g.id, g.horario, minutoActual) {
        estadoApertura(g.horario, minutoActual)
    }
    val etiquetaApertura = estadoAperturaActual?.let { textoApertura(it) } ?: if (g.abre24h) "Abierta · 24 h" else null

    val ahorro = mediaProvincial?.media?.let { it - item.precio }
    val tieneAhorro = mediaProvincial != null && mediaProvincial.muestras >= 3 && ahorro != null && ahorro >= 0.01
    val textoAhorro = if (tieneAhorro) "${formatearDecimal(-ahorro, 2)} \u20ac/L vs media" else null

    // TalkBack lee la card como una sola frase util, en el orden en que se decide:
    // nombre, precio, si es barata, distancia, donde esta, apertura y ahorro.
    val descripcion = buildList {
        add(nombre)
        add(precioHablado(item.precio))
        nivel.hablado?.let(::add)
        item.distanciaKm?.let { add("a ${distanciaHablada(it)}") }
        add("$localidad, $provincia")
        etiquetaApertura?.let(::add)
        if (tieneAhorro) add("${formatearDecimal(ahorro, 2)} euros por litro más barata que la media provincial")
    }.joinToString(", ")

    val coloresPrecio = LocalColoresPrecio.current
    val dotColor = when (estadoAperturaActual) {
        EstadoApertura.Abierta24h -> coloresPrecio.barato
        is EstadoApertura.Abierta -> {
            val minActual = minutoActual.hour * 60 + minutoActual.minute
            val diff = estadoAperturaActual.cierraMin - minActual
            val minutosRestantes = if (diff <= 0) diff + 24 * 60 else diff
            if (minutosRestantes in 1..60) {
                coloresPrecio.aviso
            } else {
                coloresPrecio.barato
            }
        }
        is EstadoApertura.Cerrada -> coloresPrecio.caro
        null -> if (g.abre24h) coloresPrecio.barato else null
    }
    val sharedScope = LocalSharedTransitionScope.current
    val animScope = LocalNavAnimatedVisibilityScope.current
    val motion = MaterialTheme.motionScheme
    @OptIn(ExperimentalSharedTransitionApi::class)
    val sharedCardModifier = if (sharedScope != null && animScope != null) {
        with(sharedScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "card-${g.id}"),
                animatedVisibilityScope = animScope,
                boundsTransform = { _, _ -> motion.fastSpatialSpec() }
            )
        }
    } else {
        Modifier
    }

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().then(sharedCardModifier),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .clearAndSetSemantics { contentDescription = descripcion },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Avatar tonal de marca (34x34 dp, esquinas 10 dp)
            Surface(
                modifier = Modifier.size(34.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = monogramaMarca(g.rotulo),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = nombre,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (localidad.isNotBlank()) "$direccion \u00b7 $localidad" else direccion,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    val (fondo, texto) = coloresProvincia(g.idProvincia)
                    Etiqueta(provincia, fondo = fondo, contenido = texto)
                    item.distanciaKm?.let { Etiqueta(formatearDistancia(it), Icons.Filled.Place) }
                    if (dotColor != null && etiquetaApertura != null) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(dotColor, CircleShape)
                                )
                                Text(
                                    text = etiquetaApertura,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }
                        }
                    } else if (g.abre24h) {
                        Etiqueta("24 h")
                    }
                    if (textoAhorro != null) {
                        Surface(
                            shape = CircleShape,
                            color = coloresPrecio.baratoContainer,
                            contentColor = coloresPrecio.onBaratoContainer
                        ) {
                            Text(
                                text = textoAhorro,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
            PildoraPrecio(precio = item.precio, nivel = nivel)
        }
    }
}

@Composable
private fun Etiqueta(
    texto: String,
    icono: ImageVector? = null,
    fondo: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contenido: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(shape = CircleShape, color = fondo, contentColor = contenido) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            if (icono != null) {
                Icon(icono, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
            }
            Text(texto, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}
