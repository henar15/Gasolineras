package com.example.gasolineras.ui.list

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.data.local.Ajustes
import com.example.gasolineras.data.local.FavoritasRepositorio
import com.example.gasolineras.data.local.ModoTema
import com.example.gasolineras.data.repository.HistoricoRepository
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Vehiculo
import com.example.gasolineras.domain.util.PuntoGeo
import com.example.gasolineras.domain.util.EstadoApertura
import com.example.gasolineras.domain.util.estadoApertura
import com.example.gasolineras.domain.util.monogramaMarca
import com.example.gasolineras.platform.ManejarAtras
import com.example.gasolineras.platform.MapaGasolineras
import com.example.gasolineras.platform.PuntoMapa
import com.example.gasolineras.platform.rememberNavegador
import com.example.gasolineras.platform.rememberUbicacionService
import com.example.gasolineras.ui.ajustes.AjustesSheet
import com.example.gasolineras.ui.componentes.AnclajeSheet
import com.example.gasolineras.ui.componentes.BottomSheet3Anclajes
import com.example.gasolineras.ui.componentes.MenuFabExpressive
import com.example.gasolineras.ui.componentes.NivelPrecio
import com.example.gasolineras.ui.componentes.PildoraPrecio
import com.example.gasolineras.ui.componentes.ScrimMenu
import com.example.gasolineras.ui.componentes.nivelPrecio
import com.example.gasolineras.ui.componentes.rememberBottomSheet3AnclajesState
import com.example.gasolineras.ui.componentes.rememberHaptica
import com.example.gasolineras.ui.componentes.rememberMinutoActual
import com.example.gasolineras.ui.detail.ContenidoDetalleGasolinera
import com.example.gasolineras.ui.format.AmbitoResumen
import com.example.gasolineras.ui.format.distanciaHablada
import com.example.gasolineras.ui.format.formatearDecimal
import com.example.gasolineras.ui.format.formatearDistancia
import com.example.gasolineras.ui.format.formatearPrecio
import com.example.gasolineras.ui.format.formatoTitulo
import com.example.gasolineras.ui.format.precioHablado
import com.example.gasolineras.ui.format.resumenResultados
import com.example.gasolineras.ui.format.textoApertura
import com.example.gasolineras.ui.theme.Iconos
import com.example.gasolineras.ui.theme.LocalColoresPrecio
import com.example.gasolineras.ui.theme.LocalNavAnimatedVisibilityScope
import com.example.gasolineras.ui.theme.LocalSharedTransitionScope
import com.example.gasolineras.ui.theme.coloresProvincia
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Clock

enum class Herramienta(val titulo: String) {
    RUTA("Gasolineras en mi ruta"),
    GLP("¿Me conviene el GLP?"),
    REPOSTAJES("Mis repostajes"),
    FAVORITAS("Favoritas y alertas")
}

/** Asa del sheet: 10 dp + 4 dp + 10 dp. */
private val ALTO_ASA = 24.dp
/** Alto mínimo de la fila de resumen ("23 gasolineras cerca · Desde …"); con fuente grande se mide y crece. */
private val ALTO_RESUMEN = 72.dp

@Composable
fun GasolinerasScreen(
    viewModel: GasolinerasViewModel,
    ajustes: Ajustes,
    historico: HistoricoRepository? = null,
    favoritas: FavoritasRepositorio? = null,
    onModoTemaChange: (ModoTema) -> Unit,
    onAltoContrasteChange: (Boolean) -> Unit,
    onVehiculoChange: (Vehiculo) -> Unit,
    /** Solo se usa en modo dos paneles (fichaEnSheet = false): abre la ficha en el panel derecho. */
    onGasolineraClick: (String) -> Unit,
    /** true (móvil): la ficha se abre dentro del sheet. false (dos paneles): se delega en [onGasolineraClick]. */
    fichaEnSheet: Boolean = true,
    onAbrirAjustes: (() -> Unit)? = null,
    onHerramienta: (Herramienta) -> Unit = {},
    onMiCoche: () -> Unit = { onHerramienta(Herramienta.REPOSTAJES) },
    onEnRuta: () -> Unit = { onHerramienta(Herramienta.RUTA) },
    onFavoritas: () -> Unit = { onHerramienta(Herramienta.FAVORITAS) },
    onPrivacidadAnuncios: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val busqueda by viewModel.busqueda.collectAsStateWithLifecycle()
    val ubicacionService = rememberUbicacionService()
    val haptica = rememberHaptica()
    val snackbar = remember { SnackbarHostState() }
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val navegador = rememberNavegador()

    var seleccionMapa by rememberSaveable { mutableStateOf<String?>(null) }
    var verDetalleCompleto by rememberSaveable { mutableStateOf(false) }
    // Sin saveable: al recrear (rotación) el menú empieza cerrado.
    var menuFabExpandido by remember { mutableStateOf(false) }
    var mostrarFiltros by rememberSaveable { mutableStateOf(false) }
    var mostrarAjustes by rememberSaveable { mutableStateOf(false) }
    var altoCabecera by remember { mutableStateOf(140.dp) }
    var altoTarjetaSeleccion by remember { mutableStateOf(0.dp) }
    // Alto medido de la cabecera del modo lista; nunca baja de ALTO_RESUMEN para no cambiar el peek
    // con fuente normal. Se queda con el último valor al ocultarse (al volver se vuelve a medir).
    var altoResumen by remember { mutableStateOf(ALTO_RESUMEN) }
    // Cada incremento pide al mapa centrarse en el usuario (sin saveable: no se repite al recrear).
    var peticionCentrar by remember { mutableIntStateOf(0) }
    // El encuadre de todos los puntos sale una vez al llegar los primeros; los filtros no reencuadran.
    var encuadreInicialHecho by rememberSaveable { mutableStateOf(false) }
    // Centro de la cámara tras un gesto, si está lo bastante lejos del centro de búsqueda actual.
    var zonaPendiente by remember { mutableStateOf<PuntoGeo?>(null) }

    val motion = MaterialTheme.motionScheme
    // Arranque en HALF: la lista de las más baratas responde a "¿dónde echo?" sin tocar nada.
    val sheetState = rememberBottomSheet3AnclajesState(
        initialValue = AnclajeSheet.HALF,
        animationSpec = motion.defaultSpatialSpec()
    )
    val minutoActual = rememberMinutoActual()

    // Anclaje del sheet antes de que el menú lo bajara a PEEK; se recupera si se cierra sin elegir nada.
    var anclajeAntesDelMenu by remember { mutableStateOf<AnclajeSheet?>(null) }

    fun abrirMenu() {
        menuFabExpandido = true
        // Con el sheet en HALF el menú no cabe hacia arriba: se baja el sheet antes.
        if (sheetState.currentValue != AnclajeSheet.PEEK) {
            anclajeAntesDelMenu = sheetState.currentValue
            coroutineScope.launch { sheetState.animateTo(AnclajeSheet.PEEK) }
        }
    }

    /** [restaurar] = false cuando se elige una acción: se navega fuera y el sheet se queda como está. */
    fun cerrarMenu(restaurar: Boolean) {
        menuFabExpandido = false
        val previo = anclajeAntesDelMenu
        anclajeAntesDelMenu = null
        if (restaurar && previo != null) coroutineScope.launch { sheetState.animateTo(previo) }
    }

    // Gestión escalonada de atrás estilo Google Maps
    ManejarAtras(activo = menuFabExpandido || verDetalleCompleto || sheetState.currentValue != AnclajeSheet.PEEK || seleccionMapa != null) {
        when {
            menuFabExpandido -> cerrarMenu(restaurar = true)
            verDetalleCompleto -> verDetalleCompleto = false
            sheetState.currentValue == AnclajeSheet.EXPANDED -> coroutineScope.launch { sheetState.animateTo(AnclajeSheet.HALF) }
            sheetState.currentValue == AnclajeSheet.HALF -> coroutineScope.launch { sheetState.animateTo(AnclajeSheet.PEEK) }
            seleccionMapa != null -> seleccionMapa = null
        }
    }

    fun pedirUbicacion() {
        viewModel.onUbicacionSolicitada()
        ubicacionService.solicitar(viewModel::onUbicacionResultado)
    }

    fun abrirFicha(id: String) {
        if (fichaEnSheet) {
            seleccionMapa = id
            verDetalleCompleto = true
            // En HALF se ven a la vez el mapa con la estación y la ficha (también si venía de EXPANDED).
            coroutineScope.launch {
                if (sheetState.currentValue != AnclajeSheet.HALF) sheetState.animateTo(AnclajeSheet.HALF)
            }
        } else {
            // Dos paneles: la ficha va al panel derecho. No se toca seleccionMapa, para que una fila
            // de la lista no la sustituya por la tarjeta (con un pin, la tarjeta ya está y se queda).
            onGasolineraClick(id)
        }
    }

    fun recentrar() {
        haptica.seleccion()
        zonaPendiente = null
        if (state.zona != null) viewModel.onVolverAMiUbicacion()
        if (state.ubicacion is EstadoUbicacion.Disponible) peticionCentrar++ else pedirUbicacion()
    }

    LaunchedEffect(Unit) {
        if (state.ubicacion is EstadoUbicacion.Desconocida) pedirUbicacion()
    }

    val error = state.error
    val hayDatos = state.fecha.isNotEmpty()
    LaunchedEffect(error, hayDatos) {
        if (error != null && hayDatos) {
            haptica.error()
            snackbar.showSnackbar("No se pudieron actualizar los precios")
            viewModel.errorMostrado()
        }
    }

    var estabaActualizando by remember { mutableStateOf(false) }
    LaunchedEffect(state.actualizando) {
        if (estabaActualizando && !state.actualizando && state.error == null) haptica.confirmar()
        estabaActualizando = state.actualizando
    }

    val posicion = state.ubicacion as? EstadoUbicacion.Disponible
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

    LaunchedEffect(puntos.isNotEmpty()) {
        if (puntos.isNotEmpty()) encuadreInicialHecho = true
    }

    val insetNav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // Borde inferior real de la cabecera flotante: barra de estado + padding superior + buscador y chips.
    val bordeCabecera = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp + altoCabecera
    val seleccionEnResultados = remember(state.resultados, seleccionMapa) {
        seleccionMapa != null && state.resultados.any { it.gasolinera.id == seleccionMapa }
    }
    // Selección fantasma: la estación ya no está en resultados (p. ej. otro combustible) y no hay ficha
    // abierta. Sin tarjeta ni pin, el atrás gastaría un paso sin efecto. Se espera a que no esté cargando
    // para no borrarla mientras llegan los datos tras recrear.
    LaunchedEffect(seleccionEnResultados, verDetalleCompleto, state.cargando) {
        if (seleccionMapa != null && !seleccionEnResultados && !verDetalleCompleto && !state.cargando) {
            seleccionMapa = null
        }
    }
    val mostrandoTarjeta = seleccionEnResultados && !verDetalleCompleto
    // Con una estación seleccionada el peek crece hasta su tarjeta (como Google Maps): nada recortado.
    val altoPeek = ALTO_ASA + insetNav +
        if (mostrandoTarjeta && altoTarjetaSeleccion > 0.dp) altoTarjetaSeleccion else altoResumen

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val altoTotal = maxHeight
        val altoTotalPx = with(density) { altoTotal.toPx() }
        // Hueco que tapa el sheet en el anclaje al que va (cambia por anclaje, no por frame).
        // EXPANDED cuenta como HALF: casi no deja mapa y llevaría centro y escala al extremo.
        val inferiorMapa by remember(altoTotalPx, altoPeek) {
            derivedStateOf {
                val a = sheetState.anchors
                val destino = if (sheetState.targetValue == AnclajeSheet.EXPANDED) AnclajeSheet.HALF else sheetState.targetValue
                if (a.size == 0) altoPeek
                else with(density) { (altoTotalPx - a.positionOf(destino)).toDp() }
            }
        }

        // 1. Lienzo Base: Mapa continuo a pantalla completa
        MapaGasolineras(
            puntos = puntos,
            usuario = posicion?.let { it.latitud to it.longitud },
            ruta = emptyList(),
            seleccionado = seleccionMapa,
            onPuntoClick = { id ->
                seleccionMapa = id
                verDetalleCompleto = false
                haptica.seleccion()
                coroutineScope.launch { sheetState.animateTo(AnclajeSheet.PEEK) }
            },
            // Solo al llegar los primeros datos (o la ubicación): filtros y búsqueda no reencuadran.
            claveEncuadre = Pair(posicion != null, encuadreInicialHecho),
            contentPadding = PaddingValues(top = bordeCabecera + 8.dp, bottom = inferiorMapa),
            onCamaraMovidaPorUsuario = { camara ->
                zonaPendiente = camara.takeIf { esZonaNueva(centroEfectivo(state.ubicacion, state.zona), it) }
            },
            peticionCentrarUsuario = peticionCentrar,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Controles Flotantes Superiores (Buscador cápsula y selector de combustibles)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Solo se miden buscador y chips: el indicador animado cambiaría el alto (y los anclajes) cada frame.
            Column(Modifier.onSizeChanged { altoCabecera = with(density) { it.height.toDp() } }) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        TextField(
                            value = busqueda,
                            onValueChange = viewModel::onBusquedaChange,
                            placeholder = {
                                Text(
                                    "Buscar gasolinera o ciudad...",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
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
                        if (busqueda.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onBusquedaChange("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Borrar búsqueda")
                            }
                        }
                        BadgedBox(
                            badge = {
                                if (state.filtrosActivos > 0) Badge { Text("${state.filtrosActivos}") }
                            }
                        ) {
                            IconButton(onClick = { mostrarFiltros = true }) {
                                Icon(Iconos.Tune, contentDescription = "Filtros")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                FilaCombustibles(
                    seleccionado = state.filtros.combustible,
                    onChange = {
                        haptica.seleccion()
                        viewModel.onCombustibleChange(it)
                    }
                )
            }

            AnimatedVisibility(visible = state.actualizando) {
                LinearWavyProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
        }

        // 3. "Buscar en esta zona": fuera de la cabecera medida para no alterar altoCabecera.
        AnimatedVisibility(
            visible = zonaPendiente != null,
            enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(initialScale = 0.92f, animationSpec = motion.fastSpatialSpec()),
            exit = fadeOut(motion.fastEffectsSpec()),
            modifier = Modifier
                .align(Alignment.TopCenter)
                // Bajo el indicador de progreso cuando está visible.
                .padding(top = bordeCabecera + if (state.actualizando) 16.dp else 8.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    haptica.seleccion()
                    zonaPendiente?.let(viewModel::onBuscarEnZona)
                    zonaPendiente = null
                    seleccionMapa = null
                    verDetalleCompleto = false
                },
                shape = CircleShape,
                elevation = ButtonDefaults.filledTonalButtonElevation(defaultElevation = 3.dp)
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Buscar en esta zona")
            }
        }

        // 4. BottomSheet de 3 Anclajes (Peek / 50% / 100%)
        BottomSheet3Anclajes(
            estado = sheetState,
            altoTotal = altoTotal,
            altoPeek = altoPeek,
            altoTopBar = bordeCabecera + 8.dp,
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val contenidoLista: @Composable () -> Unit = {
                ContenidoSheetGasolineras(
                    state = state,
                    seleccionadoId = seleccionMapa,
                    minutoActual = minutoActual,
                    onVerFicha = ::abrirFicha,
                    onComoLlegar = { lat, lon, nom ->
                        navegador(lat, lon, nom)
                    },
                    onDesmarcar = { seleccionMapa = null },
                    onOrdenChange = {
                        haptica.seleccion()
                        viewModel.onOrdenChange(it)
                    },
                    onGasolineraClick = ::abrirFicha,
                    onVerTodas = { viewModel.onRadioChange(null) },
                    onLimpiarFiltros = viewModel::limpiarFiltros,
                    onReintentar = { viewModel.cargar(forzar = true) },
                    onAltoTarjeta = { altoTarjetaSeleccion = it },
                    onAltoResumen = { altoResumen = maxOf(ALTO_RESUMEN, it) },
                    insetNav = insetNav
                )
            }
            AnimatedContent(
                targetState = (verDetalleCompleto && seleccionMapa != null),
                transitionSpec = {
                    fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                }
            ) { mostrandoDetalle ->
                val idSeleccion = seleccionMapa
                val gSeleccionada = if (mostrandoDetalle && idSeleccion != null) {
                    state.resultados.firstOrNull { it.gasolinera.id == idSeleccion }?.gasolinera
                        ?: viewModel.gasolineraPorId(idSeleccion)
                } else null
                if (gSeleccionada != null && historico != null && favoritas != null) {
                    ContenidoDetalleGasolinera(
                        gasolinera = gSeleccionada,
                        state = state,
                        historico = historico,
                        favoritas = favoritas,
                        onBack = { verDetalleCompleto = false },
                        onGasolineraClick = { id ->
                            seleccionMapa = id
                            verDetalleCompleto = true
                        },
                        mediaProvincia = viewModel::mediaProvincia,
                        mostrarAccionVolver = true,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    // También si la ficha no se puede pintar (p. ej. tras la muerte del proceso, antes
                    // de que lleguen los datos): mejor la lista que un sheet en blanco.
                    contenidoLista()
                }
            }
        }

        // 5. Scrim y controles flotantes: por ENCIMA del sheet y siguiendo su borde superior.
        ScrimMenu(visible = menuFabExpandido, onCerrar = { cerrarMenu(restaurar = true) })

        val bordeCabeceraPx = with(density) { bordeCabecera.toPx() }
        val insetNavPx = with(density) { insetNav.roundToPx() }
        // Último alto medido del bloque de controles (no vuelve a 0 al ocultarse); solo se lee en layout, desde el snackbar.
        var altoControlesPx by remember { mutableIntStateOf(0) }
        // Las acciones navegan fuera: se cierra el menú sin devolver el sheet a su anclaje.
        fun accion(f: () -> Unit): () -> Unit = {
            cerrarMenu(restaurar = false)
            f()
        }
        // Por encima de HALF los controles se esconden (como el botón de ubicación en Google Maps).
        val controlesVisibles by remember {
            derivedStateOf {
                val a = sheetState.anchors
                a.size > 0 && !sheetState.offset.isNaN() &&
                    sheetState.offset >= a.positionOf(AnclajeSheet.HALF) - 1f
            }
        }
        AnimatedVisibility(
            visible = controlesVisibles || menuFabExpandido,
            enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(initialScale = 0.92f, animationSpec = motion.fastSpatialSpec()),
            exit = fadeOut(motion.fastEffectsSpec()),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                // Se lee en fase de layout: seguir al sheet no recompone en cada frame.
                .offset {
                    val y = sheetState.offset
                    if (y.isNaN()) IntOffset.Zero else IntOffset(0, (y - altoTotalPx).roundToInt())
                }
                // El scroll interno del menú solo se activa si supera maxHeight: se limita al hueco
                // entre la cabecera y el borde del sheet para que no se salga por arriba.
                .layout { medible, c ->
                    val y = sheetState.offset
                    val disp = if (y.isNaN()) c.maxHeight else (y - bordeCabeceraPx).roundToInt().coerceIn(0, c.maxHeight)
                    val p = medible.measure(c.copy(minHeight = minOf(c.minHeight, disp), maxHeight = disp))
                    layout(p.width, p.height) { p.place(0, 0) }
                }
                // Sin padding propio: FloatingActionButtonMenu ya deja 16 dp a la derecha y bajo el FAB.
                .onSizeChanged { altoControlesPx = it.height }
        ) {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AnimatedVisibility(
                    visible = !menuFabExpandido,
                    enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(initialScale = 0.92f, animationSpec = motion.fastSpatialSpec()),
                    exit = fadeOut(motion.fastEffectsSpec())
                ) {
                    SmallFloatingActionButton(
                        onClick = ::recentrar,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        // Mismo margen que el menú aplica al FAB, para que queden alineados.
                        modifier = Modifier.padding(end = 16.dp)
                    ) {
                        Icon(Iconos.MyLocation, contentDescription = "Centrar en mi ubicación")
                    }
                }
                MenuFabExpressive(
                    expandido = menuFabExpandido,
                    onExpandidoChange = { abrir -> if (abrir) abrirMenu() else cerrarMenu(restaurar = true) },
                    onMiCoche = accion(onMiCoche),
                    onEnRuta = accion(onEnRuta),
                    onFavoritas = accion(onFavoritas),
                    onGlp = accion { onHerramienta(Herramienta.GLP) },
                    onAjustes = accion { if (onAbrirAjustes != null) onAbrirAjustes() else mostrarAjustes = true }
                )
            }
        }

        // Sigue el borde del sheet por encima de los controles; con ellos ocultos (sheet sobre HALF)
        // baja al pie de la pantalla, sobre la lista, en vez de pegarse a la cabecera. La visibilidad
        // se comprueba aquí porque, oculto, el AnimatedVisibility deja de medir y altoControlesPx se
        // queda con el último alto (no vuelve a 0). Se lee en layout: no recompone.
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset {
                    val y = sheetState.offset
                    val visibles = controlesVisibles || menuFabExpandido
                    if (y.isNaN() || !visibles || altoControlesPx == 0) IntOffset(0, -insetNavPx)
                    else IntOffset(0, (y - altoTotalPx).roundToInt() - altoControlesPx)
                }
                .padding(bottom = 8.dp)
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

@Composable
private fun ContenidoSheetGasolineras(
    state: GasolinerasUiState,
    seleccionadoId: String?,
    minutoActual: LocalDateTime,
    onVerFicha: (String) -> Unit,
    onComoLlegar: (Double, Double, String) -> Unit,
    onDesmarcar: () -> Unit,
    onOrdenChange: (Orden) -> Unit,
    onGasolineraClick: (String) -> Unit,
    onVerTodas: () -> Unit,
    onLimpiarFiltros: () -> Unit,
    onReintentar: () -> Unit,
    onAltoTarjeta: (Dp) -> Unit,
    onAltoResumen: (Dp) -> Unit,
    insetNav: Dp
) {
    val seleccionado = state.resultados.firstOrNull { it.gasolinera.id == seleccionadoId }
    val density = LocalDensity.current

    if (seleccionado != null) {
        // Al salir de composición (deselección o estación fuera de resultados) el peek vuelve al resumen.
        DisposableEffect(Unit) { onDispose { onAltoTarjeta(0.dp) } }
        // Modo Estación Seleccionada en el Sheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // Se mide para que el peek crezca hasta la tarjeta y sus botones.
                .onSizeChanged { onAltoTarjeta(with(density) { it.height.toDp() }) }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GasolineraCard(
                item = seleccionado,
                nivel = nivelPrecio(seleccionado.precio, state.precioBarato, state.precioCaro),
                mediaProvincial = state.mediasProvinciales[seleccionado.gasolinera.idProvincia],
                minutoActual = minutoActual,
                onClick = { onVerFicha(seleccionado.gasolinera.id) }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { onVerFicha(seleccionado.gasolinera.id) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Ver ficha")
                }

                val lat = seleccionado.gasolinera.latitud
                val lon = seleccionado.gasolinera.longitud
                if (lat != null && lon != null) {
                    FilledTonalButton(
                        onClick = { onComoLlegar(lat, lon, seleccionado.gasolinera.rotulo) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cómo llegar")
                    }
                }

                IconButton(onClick = onDesmarcar) {
                    Icon(Icons.Filled.Clear, contentDescription = "Cerrar selección")
                }
            }
        }
    } else {
        // Modo Lista / Resumen General
        Column(Modifier.fillMaxSize()) {
            // Cabecera compacta del Sheet: resumen de la zona y selector de orden.
            // Se mide solo esta fila (no la lista): con fuente grande el peek crece hasta que quepa.
            // Su alto no depende del sheet, así que no hay bucle medida → anclajes → medida.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { onAltoResumen(with(density) { it.height.toDp() }) }
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    val ambito = when {
                        // Con texto se busca en toda España y sin radio: no es "cerca" ni "en esta zona".
                        state.filtros.busqueda.isNotBlank() -> AmbitoResumen.ESPANA
                        state.zona != null -> AmbitoResumen.ZONA
                        state.ubicacion is EstadoUbicacion.Disponible -> AmbitoResumen.CERCA
                        else -> AmbitoResumen.ESPANA
                    }
                    Text(
                        resumenResultados(state.resultados.size, ambito),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    // El mínimo real, no precioBarato (percentil 25, solo para colorear).
                    state.precioMinimo?.let {
                        Text(
                            "Desde ${formatearPrecio(it)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                SelectorOrden(orden = state.filtros.orden, onOrdenChange = onOrdenChange)
            }

            when {
                state.cargando -> CargaInicial(state.ubicacion, Modifier.padding(16.dp))
                state.error != null && state.fecha.isEmpty() -> Mensaje(
                    titulo = "No se pudo descargar el listado",
                    texto = "Comprueba la conexión con el Ministerio.\n\n(${state.error})",
                    modifier = Modifier.padding(16.dp)
                ) {
                    Button(onClick = onReintentar) { Text("Reintentar") }
                }
                state.resultados.isEmpty() -> SinResultados(
                    state = state,
                    onVerTodas = onVerTodas,
                    onLimpiar = onLimpiarFiltros,
                    modifier = Modifier.padding(16.dp)
                )
                else -> ListaPaginada(
                    resultados = state.resultados,
                    claveReinicio = state.filtros to (state.ubicacion is EstadoUbicacion.Disponible),
                    precioBarato = state.precioBarato,
                    precioCaro = state.precioCaro,
                    mediasProvinciales = state.mediasProvinciales,
                    minutoActual = minutoActual,
                    onGasolineraClick = onGasolineraClick,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp + insetNav),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

// --------------------------------------------------------------- orden

/** Chip desplegable con el criterio de orden actual; sustituye a los tres chips sueltos. */
@Composable
private fun SelectorOrden(orden: Orden, onOrdenChange: (Orden) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        // AssistChip y no FilterChip(selected = false): TalkBack lo anunciaba como casilla sin marcar.
        AssistChip(
            onClick = { abierto = true },
            label = { Text(orden.etiqueta) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null, Modifier.size(18.dp)) },
            shape = CircleShape,
            modifier = Modifier.semantics {
                contentDescription = "Ordenar: ${orden.etiqueta}"
                role = Role.DropdownList
            }
        )
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            Orden.entries.forEach { o ->
                DropdownMenuItem(
                    text = { Text(o.etiqueta) },
                    leadingIcon = { if (o == orden) Icon(Icons.Filled.Check, contentDescription = null) },
                    onClick = {
                        abierto = false
                        if (o != orden) onOrdenChange(o)
                    }
                )
            }
        }
    }
}

// ----------------------------------------------------------------- combustibles

@Composable
internal fun FilaCombustibles(seleccionado: Combustible, onChange: (Combustible) -> Unit) {
    var menuAbierto by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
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

// -------------------------------------------------------------- estados

@Composable
private fun CargaInicial(ubicacion: EstadoUbicacion, modifier: Modifier = Modifier) {
    val (titulo, texto) = when (ubicacion) {
        EstadoUbicacion.Desconocida, EstadoUbicacion.Solicitando ->
            "Buscando tu ubicación…" to "Así solo descargamos los precios de tu zona."
        is EstadoUbicacion.Disponible ->
            "Descargando precios de tu zona…" to "Después se guardan en el móvil y la app abre al instante."
        else -> "Descargando precios de toda España…" to
            "Sin ubicación hay que bajar el listado completo (~12 MB); la primera vez tarda unos segundos."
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
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icono != null) {
                Icon(
                    icono,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            }
            Text(
                titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Text(
                texto,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            acciones()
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
    val hayFiltros = state.filtrosActivos > 0 || state.filtros.busqueda.isNotBlank()
    Mensaje(
        titulo = "No hay gasolineras con este criterio",
        texto = if (hayFiltros) "Prueba a ampliar el radio o quitar marcas o filtros." else "No se encontraron datos.",
        modifier = modifier
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.filtros.radioKm != null) {
                Button(onClick = onVerTodas) { Text("Ver toda España") }
            }
            if (hayFiltros) {
                Button(onClick = onLimpiar) { Text("Limpiar filtros") }
            }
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
    val textoAhorro = if (tieneAhorro) "${formatearDecimal(-ahorro, 2)} €/L vs media" else null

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
                    if (localidad.isNotBlank()) "$direccion · $localidad" else direccion,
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
