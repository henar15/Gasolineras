package com.example.gasolineras.ui.list

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.scaleOut
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.State
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.unit.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.data.local.Ajustes
import com.example.gasolineras.domain.model.PerfilCoche
import com.example.gasolineras.domain.model.Perfiles
import com.example.gasolineras.domain.model.PreferenciasBusqueda
import com.example.gasolineras.domain.model.TipoVehiculo
import com.example.gasolineras.domain.model.estaModificado
import com.example.gasolineras.domain.model.preferenciasDe
import com.example.gasolineras.ui.perfil.BarraCambiosPerfil
import com.example.gasolineras.ui.perfil.ChipPerfil
import com.example.gasolineras.ui.perfil.SelectorPerfilSheet
import com.example.gasolineras.data.remote.Lugar
import com.example.gasolineras.data.local.FavoritasRepositorio
import com.example.gasolineras.data.local.ModoTema
import com.example.gasolineras.data.repository.HistoricoRepository
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.util.PuntoGeo
import com.example.gasolineras.domain.util.EstadoApertura
import com.example.gasolineras.domain.util.ahorroVisible
import com.example.gasolineras.domain.util.costeDeposito
import com.example.gasolineras.domain.util.estadoApertura
import com.example.gasolineras.platform.ManejarAtras
import com.example.gasolineras.platform.MapaGasolineras
import com.example.gasolineras.platform.PeticionCamara
import com.example.gasolineras.platform.PuntoMapa
import com.example.gasolineras.platform.rememberNavegador
import com.example.gasolineras.platform.rememberUbicacionService
import com.example.gasolineras.ui.ajustes.AjustesSheet
import com.example.gasolineras.ui.componentes.AnclajeSheet
import com.example.gasolineras.ui.componentes.BottomSheet3Anclajes
import com.example.gasolineras.ui.componentes.LogoMarca
import com.example.gasolineras.ui.componentes.AmbitoCompartido
import com.example.gasolineras.ui.componentes.LocalSheetAnimatedScope
import com.example.gasolineras.ui.componentes.ambitoNavegacion
import com.example.gasolineras.ui.componentes.elementoCompartido
import com.example.gasolineras.ui.componentes.limitesCompartidos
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
import com.example.gasolineras.ui.format.formatearEuros
import com.example.gasolineras.ui.format.formatearPrecio
import com.example.gasolineras.ui.format.formatoTitulo
import com.example.gasolineras.ui.format.precioHablado
import com.example.gasolineras.ui.format.resumenResultados
import com.example.gasolineras.ui.format.textoApertura
import com.example.gasolineras.ui.format.textoAperturaCorto
import com.example.gasolineras.ui.theme.Iconos
import com.example.gasolineras.ui.theme.LocalAltoContraste
import com.example.gasolineras.ui.theme.LocalColoresPrecio
import com.example.gasolineras.ui.componentes.ChipCombustible
import com.example.gasolineras.ui.theme.vidrioFlotante
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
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

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun GasolinerasScreen(
    viewModel: GasolinerasViewModel,
    ajustes: Ajustes,
    historico: HistoricoRepository? = null,
    favoritas: FavoritasRepositorio? = null,
    onModoTemaChange: (ModoTema) -> Unit,
    onAltoContrasteChange: (Boolean) -> Unit,
    /** Solo se usa en modo dos paneles (fichaEnSheet = false): abre la ficha en el panel derecho. */
    onGasolineraClick: (String) -> Unit,
    /** true (móvil): la ficha se abre dentro del sheet. false (dos paneles): se delega en [onGasolineraClick]. */
    fichaEnSheet: Boolean = true,
    onAbrirAjustes: (() -> Unit)? = null,
    onHerramienta: (Herramienta) -> Unit = {},
    onMiCoche: () -> Unit = { onHerramienta(Herramienta.REPOSTAJES) },
    onEnRuta: () -> Unit = { onHerramienta(Herramienta.RUTA) },
    onFavoritas: () -> Unit = { onHerramienta(Herramienta.FAVORITAS) },
    onPrivacidadAnuncios: (() -> Unit)? = null,
    perfiles: Perfiles? = null,
    onActivarPerfil: (String) -> Unit = {},
    /** Guarda la búsqueda en ese perfil y lo activa. */
    onGuardarEnPerfil: (id: String, busqueda: PreferenciasBusqueda) -> Unit = { _, _ -> },
    /** Crea un perfil con el coche del activo y esta búsqueda, y lo activa. */
    onGuardarComoNuevo: (nombre: String, tipo: TipoVehiculo, busqueda: PreferenciasBusqueda) -> Unit = { _, _, _ -> },
    /** null = perfil nuevo. */
    onEditarPerfil: (id: String?) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val reseteos by viewModel.reseteos.collectAsStateWithLifecycle()
    val busqueda by viewModel.busqueda.collectAsStateWithLifecycle()
    val sugerencias by viewModel.sugerencias.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    var buscadorConFoco by remember { mutableStateOf(false) }
    // Sustituye a los chips mientras se escribe; se cierra con el texto vacío o sin foco.
    val panelAbierto = buscadorConFoco && busqueda.trim().length >= MIN_CARACTERES_SUGERENCIA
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
    var mostrarSelectorPerfil by rememberSaveable { mutableStateOf(false) }
    val perfilModificado = perfiles != null && estaModificado(perfiles.activo, state.filtros)
    // Buscador y chips se miden por separado (no su contenedor): el panel de sugerencias ocupa el
    // sitio de los chips, pero ni su tamaño ni su animación deben mover el mapa ni los anclajes.
    var altoBuscador by remember { mutableStateOf(56.dp) }
    var altoChips by remember { mutableStateOf(76.dp) }
    val altoCabecera = altoBuscador + 8.dp + altoChips
    var altoTarjetaSeleccion by remember { mutableStateOf(0.dp) }
    // Alto medido de la cabecera del modo lista; nunca baja de ALTO_RESUMEN para no cambiar el peek
    // con fuente normal. Se queda con el último valor al ocultarse (al volver se vuelve a medir).
    var altoResumen by remember { mutableStateOf(ALTO_RESUMEN) }
    // Cada id nuevo mueve la cámara una vez (sin saveable: no se repite al recrear).
    var peticionCamara by remember { mutableStateOf<PeticionCamara?>(null) }
    fun pedirCamara(punto: PuntoGeo? = null, encuadrarPuntos: Boolean = false) {
        peticionCamara = PeticionCamara((peticionCamara?.id ?: 0) + 1, punto, encuadrarPuntos)
    }
    // El encuadre de todos los puntos sale una vez al llegar los primeros; los filtros no reencuadran.
    var encuadreInicialHecho by rememberSaveable { mutableStateOf(false) }
    // Centro de la cámara tras un gesto, si está lo bastante lejos del centro de búsqueda actual.
    var zonaPendiente by remember { mutableStateOf<PuntoGeo?>(null) }
    // Tras pulsar "Buscar en esta zona": la pill sigue visible (compacta, con indicador) hasta que
    // termina la carga que provoca. zonaPendiente ya es null en ese momento.
    var buscandoZona by remember { mutableStateOf(false) }
    // La carga en curso la ha pedido la pill: su háptica la da la pill, no los avisos generales.
    var cargaDeZona by remember { mutableStateOf(false) }
    // Alto del contenedor del buscador frente al de su fila: si es mayor, el panel está abierto o
    // cerrándose y la cabecera debe seguir por encima del sheet.
    var altoContenedorPx by remember { mutableIntStateOf(0) }
    var altoFilaBuscadorPx by remember { mutableIntStateOf(0) }
    val contenedorCrecido by remember { derivedStateOf { altoContenedorPx > altoFilaBuscadorPx + 1 } }

    // Cada perfil aplicado de verdad (cambio, nuevas preferencias o vuelta tras un rato fuera) cierra
    // ficha, selección, zona pendiente y teclado. Se compara con la última atendida (saveable, empieza en
    // el valor actual): volver a Explorar o rotar no lo repite. Tras la muerte del proceso el ViewModel es
    // otro y su contador no coincide con el guardado, así que la ficha restaurada también se cierra.
    var reseteoAtendido by rememberSaveable { mutableIntStateOf(reseteos) }
    LaunchedEffect(reseteos) {
        if (reseteos != reseteoAtendido) {
            reseteoAtendido = reseteos
            verDetalleCompleto = false
            seleccionMapa = null
            zonaPendiente = null
            buscandoZona = false
            focusManager.clearFocus()
        }
    }

    val motion = MaterialTheme.motionScheme
    // Arranque en HALF: la lista de las más baratas responde a "¿dónde echo?" sin tocar nada.
    val sheetState = rememberBottomSheet3AnclajesState(
        initialValue = AnclajeSheet.HALF,
        animationSpec = motion.defaultSpatialSpec()
    )
    val minutoActual = rememberMinutoActual()

    // El menú no mueve el sheet: el FAB se queda bajo el dedo y los ítems crecen hacia arriba
    // (por encima de la cabecera si hace falta, que queda bajo el scrim).
    fun abrirMenu() {
        menuFabExpandido = true
    }

    fun cerrarMenu() {
        menuFabExpandido = false
    }

    // Gestión escalonada de atrás estilo Google Maps
    ManejarAtras(activo = panelAbierto || menuFabExpandido || verDetalleCompleto || sheetState.currentValue != AnclajeSheet.PEEK || seleccionMapa != null) {
        when {
            panelAbierto -> focusManager.clearFocus()
            menuFabExpandido -> cerrarMenu()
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
        if (state.ubicacion is EstadoUbicacion.Disponible) pedirCamara() else pedirUbicacion()
    }

    /** Las tres sugerencias cierran el teclado y suenan igual; cada una hace lo suyo después. */
    fun elegirSugerencia(accion: () -> Unit) {
        haptica.seleccion()
        focusManager.clearFocus()
        accion()
    }

    fun elegirLugar(lugar: Lugar) = elegirSugerencia {
        // Como "Buscar en esta zona": la zona cambia y lo que hubiera seleccionado deja de valer.
        zonaPendiente = null
        seleccionMapa = null
        verDetalleCompleto = false
        viewModel.onSugerenciaLugar(lugar)
        pedirCamara(punto = lugar.punto)
    }

    /**
     * "Buscar" del teclado: el filtro de texto ya está aplicado; aquí además se encuadran los
     * resultados. Se espera a que el estado refleje este texto (debounce y recarga de toda España)
     * para no encuadrar ni avisar con los resultados de la búsqueda anterior.
     */
    fun buscarConTeclado() {
        focusManager.clearFocus()
        val texto = busqueda.trim()
        if (texto.isEmpty()) return
        coroutineScope.launch {
            val listo = withTimeoutOrNull(2_000) {
                viewModel.uiState.first { it.filtros.busqueda.trim() == texto && !it.cargando }
            } ?: viewModel.uiState.value
            if (listo.resultados.isNotEmpty()) {
                haptica.confirmar()
                pedirCamara(encuadrarPuntos = true)
            } else {
                haptica.error()
                snackbar.showSnackbar("Sin resultados para «$texto»")
            }
        }
    }

    LaunchedEffect(Unit) {
        if (state.ubicacion is EstadoUbicacion.Desconocida) pedirUbicacion()
    }

    val error = state.error
    val hayDatos = state.fecha.isNotEmpty()
    val ocupado = state.actualizando || state.cargando
    // Cada carga que empieza se marca como de la pill o no; la marca se toma al arrancar, así no
    // depende del orden en que se reanuden los efectos al terminar.
    LaunchedEffect(ocupado) {
        if (ocupado) cargaDeZona = buscandoZona
    }

    LaunchedEffect(error, hayDatos) {
        if (error != null && hayDatos) {
            if (!cargaDeZona) haptica.error()
            snackbar.showSnackbar("No se pudieron actualizar los precios")
            viewModel.errorMostrado()
        }
    }

    var estabaActualizando by remember { mutableStateOf(false) }
    LaunchedEffect(state.actualizando) {
        if (estabaActualizando && !state.actualizando && state.error == null && !cargaDeZona) haptica.confirmar()
        estabaActualizando = state.actualizando
    }

    val cargaZonaVisible = rememberCargaVisible(buscandoZona && ocupado)
    // Solo decide el estado (cuándo acaba la búsqueda de zona); la animación la llevan los specs.
    LaunchedEffect(buscandoZona) {
        if (!buscandoZona) return@LaunchedEffect
        val ocupadoAhora = snapshotFlow { state.actualizando || state.cargando }
        // Si la zona cae dentro de lo ya descargado no hay recarga: solo se refiltra.
        val empezo = withTimeoutOrNull(VENTANA_ARRANQUE_CARGA_MS) { ocupadoAhora.first { it } } != null
        if (empezo) ocupadoAhora.first { !it }
        // Se lee al terminar: el aviso de error lo limpia después de enseñar el snackbar.
        val fallo = empezo && state.error != null
        // El indicador, si llegó a verse, cumple su mínimo antes de que la pill se vaya.
        snapshotFlow { cargaZonaVisible.value }.first { !it }
        if (fallo || state.resultados.isEmpty()) haptica.error() else haptica.confirmar()
        buscandoZona = false
    }

    val cargandoUbicacion by rememberCargaVisible(state.ubicacion is EstadoUbicacion.Solicitando)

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
                nivel = nivelPrecio(item.precio, state.precioBarato, state.precioCaro),
                marca = g.marca,
                precio = item.precio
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
            peticionCamara = peticionCamara,
            modifier = Modifier.fillMaxSize()
        )

        // Velo bajo la barra de estado: sin él, hora e iconos se pierden sobre el mapa y las píldoras.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 12.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), Color.Transparent)
                    )
                )
        )

        // 2. Controles flotantes superiores: el buscador (que se convierte en el panel de sugerencias)
        // y, debajo, el selector de combustibles.
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                // Abierto o cerrándose, por encima del sheet; si no, el scrim del menú debe taparla.
                .zIndex(if (panelAbierto || contenedorCrecido) 1f else 0f)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Box {
                // Capa del estado cerrado: hueco del buscador y chips. Solo se miden la fila del
                // buscador y los chips, que no cambian al abrir el panel: el contenedor crece por
                // encima sin mover el mapa ni los anclajes del sheet.
                Column {
                    Spacer(Modifier.height(altoBuscador + 8.dp))
                    val alfaChips by animateFloatAsState(
                        if (panelAbierto) 0f else 1f,
                        motion.fastEffectsSpec()
                    )
                    Box(
                        Modifier
                            .onSizeChanged { if (!panelAbierto) altoChips = with(density) { it.height.toDp() } }
                            .graphicsLayer { alpha = alfaChips }
                            // Ocultos bajo el panel: ni toques ni TalkBack.
                            .then(if (panelAbierto) Modifier.clearAndSetSemantics {}.bloquearToques() else Modifier)
                    ) {
                        FilaCombustibles(
                            seleccionado = state.filtros.combustible,
                            onChange = {
                                haptica.seleccion()
                                viewModel.onCombustibleChange(it)
                            }
                        )
                    }
                }

                // Abrir el panel no lleva háptica: lo provoca el teclado.
                BuscadorConPanel(
                    panelAbierto = panelAbierto,
                    busqueda = busqueda,
                    onBusquedaChange = viewModel::onBusquedaChange,
                    onBuscar = ::buscarConTeclado,
                    onFoco = { buscadorConFoco = it },
                    filtrosActivos = state.filtrosActivos,
                    onFiltros = { mostrarFiltros = true },
                    onAltoFila = { px ->
                        altoFilaBuscadorPx = px
                        if (!panelAbierto) altoBuscador = with(density) { px.toDp() }
                    },
                    onAltoContenedor = { altoContenedorPx = it },
                    perfil = perfiles?.activo,
                    perfilModificado = perfilModificado,
                    onPerfil = { mostrarSelectorPerfil = true },
                    sugerencias = sugerencias,
                    onMarca = { m -> elegirSugerencia { viewModel.onSugerenciaMarca(m) } },
                    onGasolinera = { id -> elegirSugerencia { abrirFicha(id) } },
                    onLugar = ::elegirLugar
                )
            }

            // Con el panel abierto caería bajo él, encima del sheet. Durante "Buscar en esta zona" la
            // carga ya se ve en la pill.
            AnimatedVisibility(visible = state.actualizando && !panelAbierto && !buscandoZona) {
                LinearWavyProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
        }

        // 3. "Buscar en esta zona": fuera de la cabecera medida para no alterar altoCabecera.
        // Bajo el indicador de progreso cuando está visible; el hueco se anima para no dar saltos.
        val margenPill by animateDpAsState(
            if (state.actualizando && !buscandoZona && !panelAbierto) 8.dp else 0.dp,
            motion.fastSpatialSpec()
        )
        // 3a. Barra "Cambios sin guardar": mismo patrón que la pill (overlay, no toca altoCabecera).
        // Si coinciden, la barra va arriba y la pill baja su alto más 8 dp.
        val barraVisible = perfiles != null && perfilModificado && !panelAbierto
        var altoBarra by remember { mutableStateOf(48.dp) }
        val huecoBarra by animateDpAsState(
            if (barraVisible) altoBarra + 8.dp else 0.dp,
            motion.fastSpatialSpec()
        )
        if (perfiles != null) {
            BarraCambiosPerfil(
                visible = barraVisible,
                activo = perfiles.activo,
                otros = perfiles.lista.filter { it.id != perfiles.activoId },
                // El perfil activo no cambia: basta con volver a aplicarlo (sin escribir en disco).
                onRestaurar = { viewModel.aplicarPerfil(perfiles.activo) },
                // marcarGuardado va antes de escribir: el cambio de perfil que provoca el guardado
                // solo actualiza el coche y no borra el texto ni la zona que se están explorando.
                onActualizar = { id ->
                    val busqueda = preferenciasDe(state.filtros)
                    viewModel.marcarGuardado(id, busqueda)
                    onGuardarEnPerfil(id, busqueda)
                },
                onGuardarComoNuevo = { nombre, tipo ->
                    val busqueda = preferenciasDe(state.filtros)
                    viewModel.marcarGuardado(null, busqueda)
                    onGuardarComoNuevo(nombre, tipo, busqueda)
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = bordeCabecera + 8.dp)
                    .offset { IntOffset(0, margenPill.roundToPx()) }
                    // Oculta solo mide el aviso de accesibilidad (1 dp): no cuenta como alto de la barra.
                    .onSizeChanged { if (barraVisible && it.height > 0) altoBarra = with(density) { it.height.toDp() } }
            )
        }
        AnimatedVisibility(
            visible = (zonaPendiente != null || buscandoZona) && !panelAbierto,
            enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(initialScale = 0.92f, animationSpec = motion.fastSpatialSpec()),
            exit = fadeOut(motion.fastEffectsSpec()),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = bordeCabecera + 8.dp)
                // Se lee en layout: el hueco animado no recompone la pantalla.
                .offset { IntOffset(0, (margenPill + huecoBarra).roundToPx()) }
        ) {
            PildoraBuscarZona(
                // Sin zona pendiente la pill solo puede estar saliendo: se va compacta, sin volver
                // a desplegar el texto mientras se desvanece.
                compacta = buscandoZona || zonaPendiente == null,
                cargando = cargaZonaVisible.value,
                onClick = {
                    val zona = zonaPendiente
                    if (!buscandoZona && zona != null) {
                        haptica.seleccion()
                        buscandoZona = true
                        cargaDeZona = true
                        viewModel.onBuscarEnZona(zona)
                        zonaPendiente = null
                        seleccionMapa = null
                        verDetalleCompleto = false
                    }
                }
            )
        }

        // 4. BottomSheet de 3 Anclajes (Peek / 50% / 100%)
        BottomSheet3Anclajes(
            estado = sheetState,
            altoTotal = altoTotal,
            altoPeek = altoPeek,
            altoTopBar = bordeCabecera + 8.dp,
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            // El destino es una foto del estado: la lista que sale conserva la selección que tenía.
            // Si leyera seleccionMapa en vivo, al abrir la ficha desde una fila pasaría a "tarjeta
            // seleccionada" mientras se va y el morph saldría de ahí, no de la fila tocada.
            val vistaSheet: VistaSheet = seleccionMapa.let { id ->
                if (verDetalleCompleto && id != null) VistaSheet.Ficha(id) else VistaSheet.Lista(id)
            }
            // Layout propio: el overlay del morph queda dentro del sheet (bajo buscador, FAB y scrim).
            SharedTransitionLayout(Modifier.fillMaxSize()) {
                val transicion = this
                AnimatedContent(
                    targetState = vistaSheet,
                    // Elegir otro pin o "Ver" dentro de la ficha no transforma el contenedor.
                    contentKey = { it is VistaSheet.Ficha },
                    transitionSpec = {
                        fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                    }
                ) { vista ->
                    val ambito = remember(transicion, this) { AmbitoCompartido(transicion, this) }
                    CompositionLocalProvider(LocalSheetAnimatedScope provides ambito) {
                        val gSeleccionada = (vista as? VistaSheet.Ficha)?.let { f ->
                            state.resultados.firstOrNull { it.gasolinera.id == f.id }?.gasolinera
                                ?: viewModel.gasolineraPorId(f.id)
                        }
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
                            // También si la ficha no se puede pintar (p. ej. tras la muerte del proceso,
                            // antes de que lleguen los datos): mejor la lista que un sheet en blanco.
                            ContenidoSheetGasolineras(
                                state = state,
                                // La de su propio destino, aunque sea null: con "?: seleccionMapa" la lista que sale
                                // volvería a leer la selección en vivo.
                                seleccionadoId = if (vista is VistaSheet.Lista) vista.seleccion else seleccionMapa,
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
                    }
                }
            }
        }

        // 5. Scrim y controles flotantes: por ENCIMA del sheet y siguiendo su borde superior.
        ScrimMenu(visible = menuFabExpandido, onCerrar = { cerrarMenu() })

        // Techo del menú: la barra de estado (no la cabecera, que con el menú abierto queda bajo el scrim).
        val techoMenuPx = with(density) { (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp).toPx() }
        val insetNavPx = with(density) { insetNav.roundToPx() }
        // Último alto medido del bloque de controles (no vuelve a 0 al ocultarse); solo se lee en layout, desde el snackbar.
        var altoControlesPx by remember { mutableIntStateOf(0) }
        // Cada acción cierra el menú antes de navegar.
        fun accion(f: () -> Unit): () -> Unit = {
            cerrarMenu()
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
                // entre la barra de estado y el borde del sheet. En HALF caben los 5 ítems; en
                // pantallas muy bajas el menú hace scroll en vez de mover el sheet.
                .layout { medible, c ->
                    val y = sheetState.offset
                    val disp = if (y.isNaN()) c.maxHeight else (y - techoMenuPx).roundToInt().coerceIn(0, c.maxHeight)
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
                        shape = MaterialTheme.shapes.medium,
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
                        // Mismo margen que el menú aplica al FAB, para que queden alineados.
                        modifier = Modifier.padding(end = 16.dp).vidrioFlotante(MaterialTheme.shapes.medium)
                    ) {
                        // Mismo botón: el icono se transforma en el indicador mientras se pide la
                        // ubicación y vuelve por el camino inverso.
                        val expressive = remember { MotionScheme.expressive() }
                        AnimatedContent(
                            targetState = cargandoUbicacion,
                            transitionSpec = { cruceIconoCarga(expressive) },
                            contentAlignment = Alignment.Center
                        ) { cargando ->
                            if (cargando) {
                                LoadingIndicator(
                                    Modifier
                                        .size(24.dp)
                                        .semantics { contentDescription = "Buscando tu ubicación" }
                                )
                            } else {
                                Icon(Iconos.MyLocation, contentDescription = "Centrar en mi ubicación")
                            }
                        }
                    }
                }
                MenuFabExpressive(
                    expandido = menuFabExpandido,
                    onExpandidoChange = { abrir -> if (abrir) abrirMenu() else cerrarMenu() },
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
            onCerrar = { mostrarAjustes = false },
            onPrivacidadAnuncios = onPrivacidadAnuncios
        )
    }

    if (mostrarSelectorPerfil && perfiles != null) {
        SelectorPerfilSheet(
            perfiles = perfiles,
            onElegir = onActivarPerfil,
            onEditar = { onEditarPerfil(it) },
            onAnadir = { onEditarPerfil(null) },
            onCerrar = { mostrarSelectorPerfil = false }
        )
    }
}

/** Lo que enseña el sheet. La lista lleva la selección con la que se pintó. */
private sealed interface VistaSheet {
    data class Lista(val seleccion: String?) : VistaSheet
    data class Ficha(val id: String) : VistaSheet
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
                litrosDeposito = state.filtros.vehiculo.litrosDeposito,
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
                    litrosDeposito = state.filtros.vehiculo.litrosDeposito,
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

// --------------------------------------------------------------- sugerencias

/** Radio del contenedor del buscador cuando ya es el panel de sugerencias. */
private val RADIO_PANEL = 24.dp

/** Margen para que la carga empiece tras pulsar la pill; si no empieza, no había nada que bajar. */
private const val VENTANA_ARRANQUE_CARGA_MS = 300L
/** Una carga más corta no enseña indicador. */
private const val RETRASO_INDICADOR_MS = 300L
/** Un indicador que llega a verse se queda al menos esto, para que no parpadee. */
private const val MINIMO_INDICADOR_MS = 500L

/**
 * true solo si [ocupado] dura más de [RETRASO_INDICADOR_MS]; una vez visible se mantiene al menos
 * [MINIMO_INDICADOR_MS]. El efecto solo decide el estado (reloj de corrutinas); la animación del
 * indicador la llevan los specs del MotionScheme, así que sigue siendo interrumpible.
 */
@Composable
private fun rememberCargaVisible(ocupado: Boolean): State<Boolean> {
    val visible = remember { mutableStateOf(false) }
    var desde by remember { mutableStateOf<TimeMark?>(null) }
    LaunchedEffect(ocupado) {
        if (ocupado) {
            if (!visible.value) {
                delay(RETRASO_INDICADOR_MS)
                desde = TimeSource.Monotonic.markNow()
                visible.value = true
            }
        } else if (visible.value) {
            val visto = desde?.elapsedNow()?.inWholeMilliseconds ?: MINIMO_INDICADOR_MS
            if (visto < MINIMO_INDICADOR_MS) delay(MINIMO_INDICADOR_MS - visto)
            visible.value = false
        }
    }
    return visible
}

/** Icono ⇄ indicador de carga en el mismo hueco: crossfade con escala desde 0,9 (nunca desde 0). */
private fun <S> AnimatedContentTransitionScope<S>.cruceIconoCarga(expressive: MotionScheme): ContentTransform =
    (fadeIn(expressive.fastEffectsSpec()) + scaleIn(expressive.fastSpatialSpec(), initialScale = 0.9f)) togetherWith
        (fadeOut(expressive.fastEffectsSpec()) + scaleOut(expressive.fastSpatialSpec(), targetScale = 0.9f)) using
        SizeTransform(clip = false)

/** Se come los toques de lo que está oculto debajo (chips desvanecidos bajo el panel). */
private fun Modifier.bloquearToques(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }
}

/**
 * Un solo contenedor de vidrio: arriba el campo de búsqueda y, con el panel abierto, las
 * sugerencias debajo. Al abrirse pasa de píldora a tarjeta (radio interpolado en dp con spring
 * expressive), crece con animateContentSize y se vuelve opaco con effects; el contenido entra con
 * fade cuando el contenedor ya casi ha crecido y, al cerrar, sale el primero.
 *
 * El campo de texto ocupa siempre el mismo sitio en el árbol: cambiarlo de rama le quitaría el
 * foco y cerraría el panel.
 */
@Composable
private fun BuscadorConPanel(
    panelAbierto: Boolean,
    busqueda: String,
    onBusquedaChange: (String) -> Unit,
    onBuscar: () -> Unit,
    onFoco: (Boolean) -> Unit,
    filtrosActivos: Int,
    onFiltros: () -> Unit,
    onAltoFila: (Int) -> Unit,
    onAltoContenedor: (Int) -> Unit,
    perfil: PerfilCoche?,
    perfilModificado: Boolean,
    onPerfil: () -> Unit,
    sugerencias: Sugerencias,
    onMarca: (String) -> Unit,
    onGasolinera: (String) -> Unit,
    onLugar: (Lugar) -> Unit
) {
    val expressive = remember { MotionScheme.expressive() }
    val density = LocalDensity.current
    var altoFila by remember { mutableStateOf(56.dp) }

    val progreso by animateFloatAsState(
        if (panelAbierto) 1f else 0f,
        expressive.defaultSpatialSpec()
    )
    // Píldora (radio = alto / 2) → tarjeta. En dp y no en %, para que el rebote se vea.
    val forma = RoundedCornerShape(lerp(altoFila / 2, RADIO_PANEL, progreso).coerceAtLeast(0.dp))
    val opaco by animateFloatAsState(if (panelAbierto) 1f else 0f, expressive.defaultEffectsSpec())
    val casiCrecido by remember { derivedStateOf { progreso > 0.7f } }
    val alfaPanel by animateFloatAsState(
        if (panelAbierto && casiCrecido) 1f else 0f,
        if (panelAbierto) expressive.defaultEffectsSpec() else expressive.fastEffectsSpec()
    )
    // Sigue compuesto mientras se desvanece; al quitarse, el contenedor encoge (camino inverso).
    val panelCompuesto by remember(panelAbierto) { derivedStateOf { panelAbierto || alfaPanel > 0f } }

    // Vidrio sobre el mapa: el contenido hereda onSurface (Surface lo hacia antes).
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { onAltoContenedor(it.height) }
                // Antes que animateContentSize: el vidrio toma el tamaño animado y su sombra no se recorta.
                .vidrioFlotante(forma, progresoOpaco = opaco)
                .animateContentSize(expressive.defaultSpatialSpec())
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged {
                        altoFila = with(density) { it.height.toDp() }
                        onAltoFila(it.height)
                    }
                    .padding(horizontal = 12.dp, vertical = 2.dp)
            ) {
                // 32 dp dentro de una fila de 60: no cambia su alto.
                if (perfil != null) {
                    ChipPerfil(perfil = perfil, modificado = perfilModificado, onClick = onPerfil)
                    Spacer(Modifier.width(8.dp))
                }
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                TextField(
                    value = busqueda,
                    onValueChange = onBusquedaChange,
                    placeholder = {
                        Text(
                            // Con el chip de perfil al lado no cabe la frase entera.
                            if (perfil != null) "Buscar…" else "Buscar gasolinera o ciudad...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onBuscar() }),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { onFoco(it.isFocused) }
                )
                if (busqueda.isNotEmpty()) {
                    IconButton(onClick = { onBusquedaChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Borrar búsqueda")
                    }
                }
                BadgedBox(
                    badge = {
                        if (filtrosActivos > 0) Badge { Text("$filtrosActivos") }
                    }
                ) {
                    IconButton(onClick = onFiltros) {
                        Icon(Iconos.Tune, contentDescription = "Filtros")
                    }
                }
            }
            if (panelCompuesto) {
                PanelSugerencias(
                    sugerencias = sugerencias,
                    // Mientras se desvanece al cerrar ya no se puede elegir otra vez.
                    activo = panelAbierto,
                    onMarca = onMarca,
                    onGasolinera = onGasolinera,
                    onLugar = onLugar,
                    modifier = Modifier.graphicsLayer { alpha = alfaPanel }
                )
            }
        }
    }
}

/**
 * "Buscar en esta zona" como botón asíncrono: al pulsarse el texto se desvanece y la pill se
 * compacta a un círculo; si la carga se alarga, la lupa se transforma en un LoadingIndicator.
 */
@Composable
private fun PildoraBuscarZona(compacta: Boolean, cargando: Boolean, onClick: () -> Unit) {
    val expressive = remember { MotionScheme.expressive() }
    // 40 dp de alto: con 8 dp a cada lado del hueco de 24 dp queda un círculo exacto.
    val inicio by animateDpAsState(if (compacta) 8.dp else 12.dp, expressive.fastSpatialSpec())
    val fin by animateDpAsState(if (compacta) 8.dp else 16.dp, expressive.fastSpatialSpec())
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(40.dp)
                .vidrioFlotante(CircleShape, 3.dp)
                .clickable(enabled = !compacta, role = Role.Button, onClick = onClick)
                .semantics { if (compacta) contentDescription = "Buscando en esta zona" }
                .padding(start = inicio, end = fin)
        ) {
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = cargando,
                    transitionSpec = { cruceIconoCarga(expressive) },
                    contentAlignment = Alignment.Center
                ) { c ->
                    if (c) {
                        LoadingIndicator(Modifier.size(24.dp))
                    } else {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
            AnimatedVisibility(
                visible = !compacta,
                enter = fadeIn(expressive.defaultEffectsSpec()) +
                    expandHorizontally(expressive.fastSpatialSpec(), expandFrom = Alignment.Start),
                exit = fadeOut(expressive.fastEffectsSpec()) +
                    shrinkHorizontally(expressive.fastSpatialSpec(), shrinkTowards = Alignment.Start)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(6.dp))
                    Text("Buscar en esta zona", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }
    }
}

/** Contenido del panel del buscador: marcas, lugares (Photon) y gasolineras cargadas. */
@Composable
private fun PanelSugerencias(
    sugerencias: Sugerencias,
    activo: Boolean,
    onMarca: (String) -> Unit,
    onGasolinera: (String) -> Unit,
    onLugar: (Lugar) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 4.dp)
    ) {
        // Separa el campo de las sugerencias dentro del mismo contenedor.
        HorizontalDivider(Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)
        Spacer(Modifier.height(4.dp))
        val hayMarcas = sugerencias.marcas.isNotEmpty()
        val hayGasolineras = sugerencias.gasolineras.isNotEmpty()
        val hayLugares = sugerencias.lugares.isNotEmpty() || sugerencias.buscandoLugares
        if (hayMarcas) {
            sugerencias.marcas.forEach { marca ->
                FilaPanel(activo = activo, onClick = { onMarca(marca) }, inicio = {
                    Icon(Iconos.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }) {
                    Text("Solo ${marca.formatoTitulo()}", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        // Lugares antes que gasolineras: quien escribe una ciudad quiere ir allí, no a una calle con ese nombre.
        if (hayLugares) {
            if (hayMarcas) SeparadorPanel()
            if (sugerencias.buscandoLugares) {
                LinearWavyProgressIndicator(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            sugerencias.lugares.forEach { lugar ->
                FilaPanel(activo = activo, onClick = { onLugar(lugar) }, inicio = {
                    Icon(Icons.Filled.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }) {
                    Text(
                        lugar.nombre,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (lugar.detalle.isNotBlank()) {
                        Text(
                            lugar.detalle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        if (hayGasolineras) {
            if (hayMarcas || hayLugares) SeparadorPanel()
            sugerencias.gasolineras.forEach { item ->
                val g = item.gasolinera
                FilaPanel(
                    activo = activo,
                    onClick = { onGasolinera(g.id) },
                    inicio = { LogoMarca(g.rotulo, size = 28.dp) },
                    fin = {
                        Text(
                            formatearPrecio(item.precio),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                ) {
                    Text(
                        g.rotulo.formatoTitulo(),
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        g.localidad.formatoTitulo(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (sugerencias.vacia) {
            Text(
                "Sin sugerencias. Pulsa buscar para filtrar por este texto.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun SeparadorPanel() {
    HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), thickness = 0.5.dp)
}

@Composable
private fun FilaPanel(
    activo: Boolean,
    onClick: () -> Unit,
    inicio: @Composable () -> Unit,
    fin: (@Composable () -> Unit)? = null,
    contenido: @Composable () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = activo, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) { inicio() }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { contenido() }
        if (fin != null) {
            Spacer(Modifier.width(8.dp))
            fin()
        }
    }
}

// ----------------------------------------------------------------- combustibles

@Composable
internal fun FilaCombustibles(
    seleccionado: Combustible,
    onChange: (Combustible) -> Unit,
    sobreMapa: Boolean = true,
    margen: Dp = 0.dp
) {
    var menuAbierto by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = margen)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Combustible.entries.filter { it.principal }.forEach { combustible ->
            ChipCombustible(
                texto = combustible.etiqueta,
                seleccionado = combustible == seleccionado,
                sobreMapa = sobreMapa,
                // Repetir el ya elegido no cambia nada: ni recarga ni háptica.
                onClick = { if (combustible != seleccionado) onChange(combustible) }
            )
        }
        Box {
            // "Otros" abre un menú, no selecciona: se anuncia como desplegable (como SelectorOrden).
            ChipCombustible(
                texto = if (seleccionado.principal) "Otros" else seleccionado.etiqueta,
                seleccionado = !seleccionado.principal,
                rol = Role.DropdownList,
                sobreMapa = sobreMapa,
                onClick = { menuAbierto = true }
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
            // Con texto ya se busca en toda España: el botón no cambiaría nada.
            if (state.filtros.radioKm != null && state.filtros.busqueda.isBlank()) {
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
    litrosDeposito: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = item.gasolinera
    val nombre = g.rotulo.ifBlank { "Gasolinera" }
    val direccion = remember(g.id) { g.direccion.trim().trimEnd(',').trim().formatoTitulo() }
    val localidad = remember(g.id) { g.localidad.formatoTitulo() }

    val estadoAperturaActual = remember(g.id, g.horario, minutoActual) {
        estadoApertura(g.horario, minutoActual)
    }
    // Largo para TalkBack; en pantalla va el corto.
    val aperturaHablada = estadoAperturaActual?.let { textoApertura(it) } ?: if (g.abre24h) "Abierta · 24 h" else null
    val apertura = estadoAperturaActual?.let { textoAperturaCorto(it) } ?: if (g.abre24h) "24 h" else null

    val coste = costeDeposito(item.precio, litrosDeposito)
    val ahorro = mediaProvincial?.let { ahorroVisible(item.precio, it.media, it.muestras) }

    val descripcion = buildList {
        add(nombre)
        add(precioHablado(item.precio))
        nivel.hablado?.let(::add)
        item.distanciaKm?.let { add("a ${distanciaHablada(it)}") }
        if (localidad.isNotBlank()) add(localidad)
        aperturaHablada?.let(::add)
        ahorro?.let { add("${formatearDecimal(it, 2)} euros por litro más barata que la media provincial") }
        coste?.let { add("llenar el depósito, ${formatearDecimal(it, 0)} euros") }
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

    // Dentro del sheet, el ámbito de su AnimatedContent (tarjeta → cabecera de la ficha, con logo y
    // precio). Fuera, el de navegación: la tarjeta entera → DetalleScreen.
    val ambitoSheet = LocalSheetAnimatedScope.current
    val ambito = ambitoSheet ?: ambitoNavegacion()

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().limitesCompartidos("card-${g.id}", ambito, MaterialTheme.shapes.medium),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clearAndSetSemantics { contentDescription = descripcion },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LogoMarca(rotulo = g.rotulo, size = 36.dp, modifier = Modifier.elementoCompartido("logo-${g.id}", ambitoSheet))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (localidad.isNotBlank()) "$direccion · $localidad" else direccion,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Distancia y apertura en línea; el punto de color lleva el estado de apertura.
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.distanciaKm?.let {
                        Text(formatearDistancia(it), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (item.distanciaKm != null && apertura != null) {
                        Text("·", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (apertura != null) {
                        if (dotColor != null) Box(Modifier.size(6.dp).background(dotColor, CircleShape))
                        Text(apertura, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    // Va al final; si no cabe se recorta el ahorro (con elipsis), nunca la apertura.
                    if (ahorro != null) {
                        Text(
                            "−${formatearDecimal(ahorro, 2)} €",
                            style = MaterialTheme.typography.labelMedium,
                            color = coloresPrecio.barato,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PildoraPrecio(
                    precio = item.precio,
                    nivel = nivel,
                    enLinea = true,
                    modifier = Modifier.limitesCompartidos("precio-${g.id}", ambitoSheet, MaterialTheme.shapes.small)
                )
                if (coste != null) {
                    Text("Llenar ${formatearEuros(coste)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
