package com.example.gasolineras.features.explore.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateTo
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.OpeningStatus
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.domain.isModified
import com.example.gasolineras.core.domain.openingStatus
import com.example.gasolineras.core.domain.preferencesOf
import com.example.gasolineras.core.domain.tankCost
import com.example.gasolineras.core.network.Place
import com.example.gasolineras.core.platform.CameraRequest
import com.example.gasolineras.core.platform.HandleBack
import com.example.gasolineras.core.platform.MapPoint
import com.example.gasolineras.core.platform.StationsMap
import com.example.gasolineras.core.platform.rememberBrowser
import com.example.gasolineras.core.platform.rememberLocationService
import com.example.gasolineras.core.settings.AppSettings
import com.example.gasolineras.core.settings.ThemeMode
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.LocalHighContrast
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.theme.components.BottomSheet3Anclajes
import com.example.gasolineras.core.theme.components.ConnectedButtons
import com.example.gasolineras.core.theme.components.ExpressiveFabMenu
import com.example.gasolineras.core.theme.components.LocalSheetAnimatedScope
import com.example.gasolineras.core.theme.components.MenuScrim
import com.example.gasolineras.core.theme.components.SharedScope
import com.example.gasolineras.core.theme.components.SheetAnchor
import com.example.gasolineras.core.theme.components.navigationScope
import com.example.gasolineras.core.theme.components.rememberBottomSheet3AnchorsState
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.theme.components.sharedItem
import com.example.gasolineras.core.theme.components.sharedLimits
import com.example.gasolineras.core.theme.floatingGlass
import com.example.gasolineras.core.ui.components.BrandLogo
import com.example.gasolineras.core.ui.components.FuelChip
import com.example.gasolineras.core.ui.components.PriceLevel
import com.example.gasolineras.core.ui.components.PricePill
import com.example.gasolineras.core.ui.components.ProfileChangesBar
import com.example.gasolineras.core.ui.components.ProfileChip
import com.example.gasolineras.core.ui.components.ProfileSelectorSheet
import com.example.gasolineras.core.ui.components.priceLevel
import com.example.gasolineras.core.ui.components.rememberCurrentMinute
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.SummaryScope
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.formatDistance
import com.example.gasolineras.core.utils.formatEuros
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.core.utils.openingText
import com.example.gasolineras.core.utils.resultsSummary
import com.example.gasolineras.core.utils.shortOpeningText
import com.example.gasolineras.core.utils.spokenDistance
import com.example.gasolineras.core.utils.spokenPrice
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.features.favorites.data.FavoritesRepository
import com.example.gasolineras.features.settings.ui.SettingsSheet
import com.example.gasolineras.features.stationdetail.data.HistoryRepository
import com.example.gasolineras.features.stationdetail.ui.StationDetailContent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.TimeMark
import kotlin.time.TimeSource

enum class Tool(val title: String) {
    ROUTE("Gasolineras en mi ruta"),
    LPG("¿Me conviene el GLP?"),
    REFUELS("Mis repostajes"),
    FAVORITES("Favoritas y alertas")
}

/** Asa del sheet: 10 dp + 4 dp + 10 dp. */
private val HANDLE_HEIGHT = 24.dp
/** Alto mínimo de la cabecera de resumen (resumen + botones de orden); se mide y crece hasta que quepa. */
private val SUMMARY_HEIGHT = 72.dp

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ExploreScreen(
    viewModel: ExploreViewModel,
    settings: AppSettings,
    history: HistoryRepository? = null,
    favorites: FavoritesRepository? = null,
    onThemeModeChange: (ThemeMode) -> Unit,
    onHighContrastChange: (Boolean) -> Unit,
    /** Solo se usa en modo dos paneles (fichaEnSheet = false): abre la ficha en el panel derecho. */
    onStationClick: (String) -> Unit,
    /** true (móvil): la ficha se abre dentro del sheet. false (dos paneles): se delega en [onGasolineraClick]. */
    detailInSheet: Boolean = true,
    onOpenSettings: (() -> Unit)? = null,
    onTool: (Tool) -> Unit = {},
    onGarage: () -> Unit = { onTool(Tool.REFUELS) },
    onRouteMode: () -> Unit = { onTool(Tool.ROUTE) },
    onFavorites: () -> Unit = { onTool(Tool.FAVORITES) },
    onAdsPrivacy: (() -> Unit)? = null,
    profiles: Profiles? = null,
    onActivateProfile: (String) -> Unit = {},
    /** Guarda la búsqueda en ese perfil y lo activa. */
    onSaveToProfile: (id: String, search: SearchPreferences) -> Unit = { _, _ -> },
    /** Crea un perfil con el coche del activo y esta búsqueda, y lo activa. */
    onSaveAsNew: (name: String, type: VehicleType, search: SearchPreferences) -> Unit = { _, _, _ -> },
    /** null = perfil nuevo. */
    onEditProfile: (id: String?) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val resets by viewModel.resets.collectAsStateWithLifecycle()
    val search by viewModel.search.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    var focusedSearch by remember { mutableStateOf(false) }
    // Sustituye a los chips mientras se escribe; se cierra con el texto vacío o sin foco.
    val panelOpen = focusedSearch && search.trim().length >= MIN_SUGGESTION_CHARS
    val locationService = rememberLocationService()
    val haptics = rememberHaptics()
    val snackbar = remember { SnackbarHostState() }
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val browser = rememberBrowser()

    var mapSelection by rememberSaveable { mutableStateOf<String?>(null) }
    var viewFullDetail by rememberSaveable { mutableStateOf(false) }
    // Sin saveable: al recrear (rotación) el menú empieza cerrado.
    var fabMenuExpanded by remember { mutableStateOf(false) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showProfileSelector by rememberSaveable { mutableStateOf(false) }
    val modifiedProfile = profiles != null && isModified(profiles.active, state.filters)
    // Buscador y chips se miden por separado (no su contenedor): el panel de sugerencias ocupa el
    // sitio de los chips, pero ni su tamaño ni su animación deben mover el mapa ni los anclajes.
    var searchHeight by remember { mutableStateOf(56.dp) }
    var chipsHeight by remember { mutableStateOf(76.dp) }
    val headerHeight = searchHeight + 8.dp + chipsHeight
    var selectionCardHeight by remember { mutableStateOf(0.dp) }
    // Alto medido de la cabecera del modo lista; nunca baja de ALTO_RESUMEN para no cambiar el peek
    // con fuente normal. Se queda con el último valor al ocultarse (al volver se vuelve a medir).
    var summaryHeight by remember { mutableStateOf(SUMMARY_HEIGHT) }
    // Cada id nuevo mueve la cámara una vez (sin saveable: no se repite al recrear).
    var cameraRequest by remember { mutableStateOf<CameraRequest?>(null) }
    fun requestCamera(point: GeoCoordinate? = null, framePoints: Boolean = false) {
        cameraRequest = CameraRequest((cameraRequest?.id ?: 0) + 1, point, framePoints)
    }
    // El encuadre de todos los puntos sale una vez al llegar los primeros; los filtros no reencuadran.
    var initialFramingDone by rememberSaveable { mutableStateOf(false) }
    // Centro de la cámara tras un gesto, si está lo bastante lejos del centro de búsqueda actual.
    var pendingArea by remember { mutableStateOf<GeoCoordinate?>(null) }
    // Tras pulsar "Buscar en esta zona": la pill sigue visible (compacta, con indicador) hasta que
    // termina la carga que provoca. zonaPendiente ya es null en ese momento.
    var searchingArea by remember { mutableStateOf(false) }
    // La carga en curso la ha pedido la pill: su háptica la da la pill, no los avisos generales.
    var areaLoad by remember { mutableStateOf(false) }
    // Alto del contenedor del buscador frente al de su fila: si es mayor, el panel está abierto o
    // cerrándose y la cabecera debe seguir por encima del sheet.
    var containerHeightPx by remember { mutableIntStateOf(0) }
    var searchRowHeightPx by remember { mutableIntStateOf(0) }
    val grownContainer by remember { derivedStateOf { containerHeightPx > searchRowHeightPx + 1 } }

    // Cada perfil aplicado de verdad (cambio, nuevas preferencias o vuelta tras un rato fuera) cierra
    // ficha, selección, zona pendiente y teclado. Se compara con la última atendida (saveable, empieza en
    // el valor actual): volver a Explorar o rotar no lo repite. Tras la muerte del proceso el ViewModel es
    // otro y su contador no coincide con el guardado, así que la ficha restaurada también se cierra.
    var resetHandled by rememberSaveable { mutableIntStateOf(resets) }
    LaunchedEffect(resets) {
        if (resets != resetHandled) {
            resetHandled = resets
            viewFullDetail = false
            mapSelection = null
            pendingArea = null
            searchingArea = false
            focusManager.clearFocus()
        }
    }

    val motion = MaterialTheme.motionScheme
    // Arranque en HALF: la lista de las más baratas responde a "¿dónde echo?" sin tocar nada.
    val sheetState = rememberBottomSheet3AnchorsState(
        initialValue = SheetAnchor.HALF,
        animationSpec = motion.defaultSpatialSpec()
    )
    val currentMinute = rememberCurrentMinute()

    // El menú no mueve el sheet: el FAB se queda bajo el dedo y los ítems crecen hacia arriba
    // (por encima de la cabecera si hace falta, que queda bajo el scrim).
    fun openMenu() {
        fabMenuExpanded = true
    }

    fun closeMenu() {
        fabMenuExpanded = false
    }

    // Gestión escalonada de atrás estilo Google Maps
    HandleBack(active = panelOpen || fabMenuExpanded || viewFullDetail || sheetState.currentValue != SheetAnchor.PEEK || mapSelection != null) {
        when {
            panelOpen -> focusManager.clearFocus()
            fabMenuExpanded -> closeMenu()
            viewFullDetail -> viewFullDetail = false
            sheetState.currentValue == SheetAnchor.EXPANDED -> coroutineScope.launch { sheetState.animateTo(SheetAnchor.HALF) }
            sheetState.currentValue == SheetAnchor.HALF -> coroutineScope.launch { sheetState.animateTo(SheetAnchor.PEEK) }
            mapSelection != null -> mapSelection = null
        }
    }

    fun requestLocationAccess() {
        viewModel.onLocationRequested()
        locationService.request(viewModel::onLocationResult)
    }

    fun openDetail(id: String) {
        if (detailInSheet) {
            mapSelection = id
            viewFullDetail = true
            // En HALF se ven a la vez el mapa con la estación y la ficha (también si venía de EXPANDED).
            coroutineScope.launch {
                if (sheetState.currentValue != SheetAnchor.HALF) sheetState.animateTo(SheetAnchor.HALF)
            }
        } else {
            // Dos paneles: la ficha va al panel derecho. No se toca seleccionMapa, para que una fila
            // de la lista no la sustituya por la tarjeta (con un pin, la tarjeta ya está y se queda).
            onStationClick(id)
        }
    }

    fun recenter() {
        haptics.selection()
        pendingArea = null
        if (state.area != null) viewModel.onBackToMyLocation()
        if (state.location is LocationState.Available) requestCamera() else requestLocationAccess()
    }

    /** Las tres sugerencias cierran el teclado y suenan igual; cada una hace lo suyo después. */
    fun pickSuggestion(action: () -> Unit) {
        haptics.selection()
        focusManager.clearFocus()
        action()
    }

    fun pickPlace(place: Place) = pickSuggestion {
        // Como "Buscar en esta zona": la zona cambia y lo que hubiera seleccionado deja de valer.
        pendingArea = null
        mapSelection = null
        viewFullDetail = false
        viewModel.onPlaceSuggestion(place)
        requestCamera(point = place.point)
    }

    /**
     * "Buscar" del teclado: el filtro de texto ya está aplicado; aquí además se encuadran los
     * resultados. Se espera a que el estado refleje este texto (debounce y recarga de toda España)
     * para no encuadrar ni avisar con los resultados de la búsqueda anterior.
     */
    fun searchWithKeyboard() {
        focusManager.clearFocus()
        val text = search.trim()
        if (text.isEmpty()) return
        coroutineScope.launch {
            val ready = withTimeoutOrNull(2_000) {
                viewModel.uiState.first { it.filters.search.trim() == text && !it.loading }
            } ?: viewModel.uiState.value
            if (ready.results.isNotEmpty()) {
                haptics.confirm()
                requestCamera(framePoints = true)
            } else {
                haptics.error()
                snackbar.showSnackbar("Sin resultados para «$text»")
            }
        }
    }

    LaunchedEffect(Unit) {
        if (state.location is LocationState.Unknown) requestLocationAccess()
    }

    val error = state.error
    val hasData = state.date.isNotEmpty()
    val busy = state.updating || state.loading
    // Cada carga que empieza se marca como de la pill o no; la marca se toma al arrancar, así no
    // depende del orden en que se reanuden los efectos al terminar.
    LaunchedEffect(busy) {
        if (busy) areaLoad = searchingArea
    }

    LaunchedEffect(error, hasData) {
        if (error != null && hasData) {
            if (!areaLoad) haptics.error()
            snackbar.showSnackbar("No se pudieron actualizar los precios")
            viewModel.errorShown()
        }
    }

    var wasUpdating by remember { mutableStateOf(false) }
    LaunchedEffect(state.updating) {
        if (wasUpdating && !state.updating && state.error == null && !areaLoad) haptics.confirm()
        wasUpdating = state.updating
    }

    val areaLoadVisible = rememberLoadVisible(searchingArea && busy)
    // Solo decide el estado (cuándo acaba la búsqueda de zona); la animación la llevan los specs.
    LaunchedEffect(searchingArea) {
        if (!searchingArea) return@LaunchedEffect
        val busyNow = snapshotFlow { state.updating || state.loading }
        // Si la zona cae dentro de lo ya descargado no hay recarga: solo se refiltra.
        val started = withTimeoutOrNull(STARTUP_LOAD_WINDOW_MS) { busyNow.first { it } } != null
        if (started) busyNow.first { !it }
        // Se lee al terminar: el aviso de error lo limpia después de enseñar el snackbar.
        val failure = started && state.error != null
        // El indicador, si llegó a verse, cumple su mínimo antes de que la pill se vaya.
        snapshotFlow { areaLoadVisible.value }.first { !it }
        if (failure || state.results.isEmpty()) haptics.error() else haptics.confirm()
        searchingArea = false
    }

    val loadingLocation by rememberLoadVisible(state.location is LocationState.Requesting)

    val position = state.location as? LocationState.Available
    val points = remember(state.results, state.cheapPrice, state.expensivePrice) {
        state.results.mapNotNull { item ->
            val g = item.station
            val lat = g.latitude ?: return@mapNotNull null
            val lon = g.longitude ?: return@mapNotNull null
            MapPoint(
                id = g.id,
                lat = lat,
                lon = lon,
                label = formatDecimal(item.price, 3),
                level = priceLevel(item.price, state.cheapPrice, state.expensivePrice),
                brand = g.brand,
                price = item.price
            )
        }
    }

    LaunchedEffect(points.isNotEmpty()) {
        if (points.isNotEmpty()) initialFramingDone = true
    }

    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // Borde inferior real de la cabecera flotante: barra de estado + padding superior + buscador y chips.
    val headerBorder = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp + headerHeight
    val selectionInResults = remember(state.results, mapSelection) {
        mapSelection != null && state.results.any { it.station.id == mapSelection }
    }
    // Selección fantasma: la estación ya no está en resultados (p. ej. otro combustible) y no hay ficha
    // abierta. Sin tarjeta ni pin, el atrás gastaría un paso sin efecto. Se espera a que no esté cargando
    // para no borrarla mientras llegan los datos tras recrear.
    LaunchedEffect(selectionInResults, viewFullDetail, state.loading) {
        if (mapSelection != null && !selectionInResults && !viewFullDetail && !state.loading) {
            mapSelection = null
        }
    }
    val showingCard = selectionInResults && !viewFullDetail
    // Con una estación seleccionada el peek crece hasta su tarjeta (como Google Maps): nada recortado.
    val peekHeight = HANDLE_HEIGHT + navInset +
        if (showingCard && selectionCardHeight > 0.dp) selectionCardHeight else summaryHeight

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val totalHeight = maxHeight
        val totalHeightPx = with(density) { totalHeight.toPx() }
        // Hueco que tapa el sheet en el anclaje al que va (cambia por anclaje, no por frame).
        // EXPANDED cuenta como HALF: casi no deja mapa y llevaría centro y escala al extremo.
        val mapLower by remember(totalHeightPx, peekHeight) {
            derivedStateOf {
                val a = sheetState.anchors
                val destination = if (sheetState.targetValue == SheetAnchor.EXPANDED) SheetAnchor.HALF else sheetState.targetValue
                if (a.size == 0) peekHeight
                else with(density) { (totalHeightPx - a.positionOf(destination)).toDp() }
            }
        }

        // 1. Lienzo Base: Mapa continuo a pantalla completa
        StationsMap(
            points = points,
            user = position?.let { it.latitude to it.longitude },
            route = emptyList(),
            selectedItem = mapSelection,
            onPointClick = { id ->
                mapSelection = id
                viewFullDetail = false
                haptics.selection()
                coroutineScope.launch { sheetState.animateTo(SheetAnchor.PEEK) }
            },
            // Solo al llegar los primeros datos (o la ubicación): filtros y búsqueda no reencuadran.
            framingKey = Pair(position != null, initialFramingDone),
            contentPadding = PaddingValues(top = headerBorder + 8.dp, bottom = mapLower),
            onCameraMovedByUser = { camera ->
                pendingArea = camera.takeIf { isNewArea(effectiveCenter(state.location, state.area), it) }
            },
            cameraRequest = cameraRequest,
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
                .zIndex(if (panelOpen || grownContainer) 1f else 0f)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Box {
                // Capa del estado cerrado: hueco del buscador y chips. Solo se miden la fila del
                // buscador y los chips, que no cambian al abrir el panel: el contenedor crece por
                // encima sin mover el mapa ni los anclajes del sheet.
                Column {
                    Spacer(Modifier.height(searchHeight + 8.dp))
                    val chipsAlpha by animateFloatAsState(
                        if (panelOpen) 0f else 1f,
                        motion.fastEffectsSpec()
                    )
                    Box(
                        Modifier
                            .onSizeChanged { if (!panelOpen) chipsHeight = with(density) { it.height.toDp() } }
                            .graphicsLayer { alpha = chipsAlpha }
                            // Ocultos bajo el panel: ni toques ni TalkBack.
                            .then(if (panelOpen) Modifier.clearAndSetSemantics {}.blockTouches() else Modifier)
                    ) {
                        FuelRow(
                            selectedItem = state.filters.fuel,
                            onChange = {
                                haptics.selection()
                                viewModel.onFuelChange(it)
                            }
                        )
                    }
                }

                // Abrir el panel no lleva háptica: lo provoca el teclado.
                SearchWithPanel(
                    panelOpen = panelOpen,
                    search = search,
                    onSearchChange = viewModel::onSearchChange,
                    onSearch = ::searchWithKeyboard,
                    onFocus = { focusedSearch = it },
                    activeFilters = state.activeFilters,
                    onFilters = { showFilters = true },
                    onRowHeight = { px ->
                        searchRowHeightPx = px
                        if (!panelOpen) searchHeight = with(density) { px.toDp() }
                    },
                    onContainerHeight = { containerHeightPx = it },
                    profile = profiles?.active,
                    modifiedProfile = modifiedProfile,
                    onProfile = { showProfileSelector = true },
                    suggestions = suggestions,
                    onBrand = { m -> pickSuggestion { viewModel.onBrandSuggestion(m) } },
                    onStation = { id -> pickSuggestion { openDetail(id) } },
                    onPlace = ::pickPlace
                )
            }

            // Con el panel abierto caería bajo él, encima del sheet. Durante "Buscar en esta zona" la
            // carga ya se ve en la pill.
            AnimatedVisibility(visible = state.updating && !panelOpen && !searchingArea) {
                LinearWavyProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
        }

        // 3. "Buscar en esta zona": fuera de la cabecera medida para no alterar altoCabecera.
        // Bajo el indicador de progreso cuando está visible; el hueco se anima para no dar saltos.
        val pillMargin by animateDpAsState(
            if (state.updating && !searchingArea && !panelOpen) 8.dp else 0.dp,
            motion.fastSpatialSpec()
        )
        // 3a. Barra "Cambios sin guardar": mismo patrón que la pill (overlay, no toca altoCabecera).
        // Si coinciden, la barra va arriba y la pill baja su alto más 8 dp.
        val barVisible = profiles != null && modifiedProfile && !panelOpen
        var barHeight by remember { mutableStateOf(48.dp) }
        val barGap by animateDpAsState(
            if (barVisible) barHeight + 8.dp else 0.dp,
            motion.fastSpatialSpec()
        )
        if (profiles != null) {
            ProfileChangesBar(
                visible = barVisible,
                active = profiles.active,
                others = profiles.items.filter { it.id != profiles.activeId },
                // El perfil activo no cambia: basta con volver a aplicarlo (sin escribir en disco).
                onRestore = { viewModel.applyProfile(profiles.active) },
                // marcarGuardado va antes de escribir: el cambio de perfil que provoca el guardado
                // solo actualiza el coche y no borra el texto ni la zona que se están explorando.
                onRefresh = { id ->
                    val search = preferencesOf(state.filters)
                    viewModel.markSaved(id, search)
                    onSaveToProfile(id, search)
                },
                onSaveAsNew = { name, type ->
                    val search = preferencesOf(state.filters)
                    viewModel.markSaved(null, search)
                    onSaveAsNew(name, type, search)
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = headerBorder + 8.dp)
                    .offset { IntOffset(0, pillMargin.roundToPx()) }
                    // Oculta solo mide el aviso de accesibilidad (1 dp): no cuenta como alto de la barra.
                    .onSizeChanged { if (barVisible && it.height > 0) barHeight = with(density) { it.height.toDp() } }
            )
        }
        AnimatedVisibility(
            visible = (pendingArea != null || searchingArea) && !panelOpen,
            enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(initialScale = 0.92f, animationSpec = motion.fastSpatialSpec()),
            exit = fadeOut(motion.fastEffectsSpec()),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = headerBorder + 8.dp)
                // Se lee en layout: el hueco animado no recompone la pantalla.
                .offset { IntOffset(0, (pillMargin + barGap).roundToPx()) }
        ) {
            SearchAreaPill(
                // Sin zona pendiente la pill solo puede estar saliendo: se va compacta, sin volver
                // a desplegar el texto mientras se desvanece.
                compact = searchingArea || pendingArea == null,
                loading = areaLoadVisible.value,
                onClick = {
                    val area = pendingArea
                    if (!searchingArea && area != null) {
                        haptics.selection()
                        searchingArea = true
                        areaLoad = true
                        viewModel.onSearchArea(area)
                        pendingArea = null
                        mapSelection = null
                        viewFullDetail = false
                    }
                }
            )
        }

        // 4. BottomSheet de 3 Anclajes (Peek / 50% / 100%)
        BottomSheet3Anclajes(
            state = sheetState,
            totalHeight = totalHeight,
            peekHeight = peekHeight,
            topBarHeight = headerBorder + 8.dp,
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            // El destino es una foto del estado: la lista que sale conserva la selección que tenía.
            // Si leyera seleccionMapa en vivo, al abrir la ficha desde una fila pasaría a "tarjeta
            // seleccionada" mientras se va y el morph saldría de ahí, no de la fila tocada.
            val sheetView: SheetView = mapSelection.let { id ->
                if (viewFullDetail && id != null) SheetView.Detail(id) else SheetView.StationList(id)
            }
            // Layout propio: el overlay del morph queda dentro del sheet (bajo buscador, FAB y scrim).
            SharedTransitionLayout(Modifier.fillMaxSize()) {
                val transitionValue = this
                AnimatedContent(
                    targetState = sheetView,
                    // Elegir otro pin o "Ver" dentro de la ficha no transforma el contenedor.
                    contentKey = { it is SheetView.Detail },
                    transitionSpec = {
                        fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                    }
                ) { view ->
                    val scope = remember(transitionValue, this) { SharedScope(transitionValue, this) }
                    CompositionLocalProvider(LocalSheetAnimatedScope provides scope) {
                        val selectedStation = (view as? SheetView.Detail)?.let { f ->
                            state.results.firstOrNull { it.station.id == f.id }?.station
                                ?: viewModel.stationById(f.id)
                        }
                        if (selectedStation != null && history != null && favorites != null) {
                            StationDetailContent(
                                station = selectedStation,
                                state = state,
                                history = history,
                                favorites = favorites,
                                onBack = { viewFullDetail = false },
                                onStationClick = { id ->
                                    mapSelection = id
                                    viewFullDetail = true
                                },
                                provinceAverage = viewModel::provinceAverage,
                                showBackAction = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            // También si la ficha no se puede pintar (p. ej. tras la muerte del proceso,
                            // antes de que lleguen los datos): mejor la lista que un sheet en blanco.
                            StationsSheetContent(
                                state = state,
                                // La de su propio destino, aunque sea null: con "?: seleccionMapa" la lista que sale
                                // volvería a leer la selección en vivo.
                                selectedId = if (view is SheetView.StationList) view.selection else mapSelection,
                                currentMinute = currentMinute,
                                onViewDetail = ::openDetail,
                                onDirections = { lat, lon, name ->
                                    browser(lat, lon, name)
                                },
                                onUnmark = { mapSelection = null },
                                onSortOrderChange = {
                                    haptics.selection()
                                    viewModel.onSortOrderChange(it)
                                },
                                onStationClick = ::openDetail,
                                onViewAll = { viewModel.onRadiusChange(null) },
                                onClearFilters = viewModel::clearFilters,
                                onRetry = { viewModel.load(force = true) },
                                onCardHeight = { selectionCardHeight = it },
                                onSummaryHeight = { summaryHeight = maxOf(SUMMARY_HEIGHT, it) },
                                navInset = navInset
                            )
                        }
                    }
                }
            }
        }

        // 5. Scrim y controles flotantes: por ENCIMA del sheet y siguiendo su borde superior.
        MenuScrim(visible = fabMenuExpanded, onClose = { closeMenu() })

        // Techo del menú: la barra de estado (no la cabecera, que con el menú abierto queda bajo el scrim).
        val menuCeilingPx = with(density) { (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp).toPx() }
        val insetNavPx = with(density) { navInset.roundToPx() }
        // Último alto medido del bloque de controles (no vuelve a 0 al ocultarse); solo se lee en layout, desde el snackbar.
        var controlsHeightPx by remember { mutableIntStateOf(0) }
        // Cada acción cierra el menú antes de navegar.
        fun action(f: () -> Unit): () -> Unit = {
            closeMenu()
            f()
        }
        // Por encima de HALF los controles se esconden (como el botón de ubicación en Google Maps).
        val controlsVisible by remember {
            derivedStateOf {
                val a = sheetState.anchors
                a.size > 0 && !sheetState.offset.isNaN() &&
                    sheetState.offset >= a.positionOf(SheetAnchor.HALF) - 1f
            }
        }
        AnimatedVisibility(
            visible = controlsVisible || fabMenuExpanded,
            enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(initialScale = 0.92f, animationSpec = motion.fastSpatialSpec()),
            exit = fadeOut(motion.fastEffectsSpec()),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                // Se lee en fase de layout: seguir al sheet no recompone en cada frame.
                .offset {
                    val y = sheetState.offset
                    if (y.isNaN()) IntOffset.Zero else IntOffset(0, (y - totalHeightPx).roundToInt())
                }
                // El scroll interno del menú solo se activa si supera maxHeight: se limita al hueco
                // entre la barra de estado y el borde del sheet. En HALF caben los 5 ítems; en
                // pantallas muy bajas el menú hace scroll en vez de mover el sheet.
                .layout { measurable, c ->
                    val y = sheetState.offset
                    val disp = if (y.isNaN()) c.maxHeight else (y - menuCeilingPx).roundToInt().coerceIn(0, c.maxHeight)
                    val p = measurable.measure(c.copy(minHeight = minOf(c.minHeight, disp), maxHeight = disp))
                    layout(p.width, p.height) { p.place(0, 0) }
                }
                // Sin padding propio: FloatingActionButtonMenu ya deja 16 dp a la derecha y bajo el FAB.
                .onSizeChanged { controlsHeightPx = it.height }
        ) {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AnimatedVisibility(
                    visible = !fabMenuExpanded,
                    enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(initialScale = 0.92f, animationSpec = motion.fastSpatialSpec()),
                    exit = fadeOut(motion.fastEffectsSpec())
                ) {
                    SmallFloatingActionButton(
                        onClick = ::recenter,
                        shape = MaterialTheme.shapes.medium,
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
                        // Mismo margen que el menú aplica al FAB, para que queden alineados.
                        modifier = Modifier.padding(end = 16.dp).floatingGlass(MaterialTheme.shapes.medium)
                    ) {
                        // Mismo botón: el icono se transforma en el indicador mientras se pide la
                        // ubicación y vuelve por el camino inverso.
                        val expressive = remember { MotionScheme.expressive() }
                        AnimatedContent(
                            targetState = loadingLocation,
                            transitionSpec = { loadIconCrossfade(expressive) },
                            contentAlignment = Alignment.Center
                        ) { loading ->
                            if (loading) {
                                LoadingIndicator(
                                    Modifier
                                        .size(24.dp)
                                        .semantics { contentDescription = "Buscando tu ubicación" }
                                )
                            } else {
                                Icon(AppIcons.MyLocation, contentDescription = "Centrar en mi ubicación")
                            }
                        }
                    }
                }
                ExpressiveFabMenu(
                    expanded = fabMenuExpanded,
                    onExpandedChange = { open -> if (open) openMenu() else closeMenu() },
                    onGarage = action(onGarage),
                    onRouteMode = action(onRouteMode),
                    onFavorites = action(onFavorites),
                    onLpg = action { onTool(Tool.LPG) },
                    onSettings = action { if (onOpenSettings != null) onOpenSettings() else showSettings = true }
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
                    val visibleOnes = controlsVisible || fabMenuExpanded
                    if (y.isNaN() || !visibleOnes || controlsHeightPx == 0) IntOffset(0, -insetNavPx)
                    else IntOffset(0, (y - totalHeightPx).roundToInt() - controlsHeightPx)
                }
                .padding(bottom = 8.dp)
        )
    }

    if (showFilters) {
        FiltersSheet(
            filters = state.filters,
            availableBrands = state.availableBrands,
            locationAvailable = state.location is LocationState.Available,
            onRadiusChange = {
                haptics.selection()
                viewModel.onRadiusChange(it)
            },
            onMaxPriceChange = {
                if (it != state.filters.maxPrice) haptics.step()
                viewModel.onMaxPriceChange(it)
            },
            onOnly24hChange = {
                haptics.toggle(it)
                viewModel.onOnly24hChange(it)
            },
            onBrandToggle = { brand ->
                haptics.toggle(brand !in state.filters.brands)
                viewModel.onBrandToggle(brand)
            },
            onClear = viewModel::clearFilters,
            onClose = { showFilters = false }
        )
    }

    if (showSettings) {
        SettingsSheet(
            settings = settings,
            onThemeModeChange = onThemeModeChange,
            onHighContrastChange = onHighContrastChange,
            onClose = { showSettings = false },
            onAdsPrivacy = onAdsPrivacy
        )
    }

    if (showProfileSelector && profiles != null) {
        ProfileSelectorSheet(
            profiles = profiles,
            onPick = onActivateProfile,
            onEdit = { onEditProfile(it) },
            onAdd = { onEditProfile(null) },
            onClose = { showProfileSelector = false }
        )
    }
}

/** Lo que enseña el sheet. La lista lleva la selección con la que se pintó. */
private sealed interface SheetView {
    data class StationList(val selection: String?) : SheetView
    data class Detail(val id: String) : SheetView
}

@Composable
private fun StationsSheetContent(
    state: ExploreUiState,
    selectedId: String?,
    currentMinute: LocalDateTime,
    onViewDetail: (String) -> Unit,
    onDirections: (Double, Double, String) -> Unit,
    onUnmark: () -> Unit,
    onSortOrderChange: (SortOrder) -> Unit,
    onStationClick: (String) -> Unit,
    onViewAll: () -> Unit,
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
    onCardHeight: (Dp) -> Unit,
    onSummaryHeight: (Dp) -> Unit,
    navInset: Dp
) {
    val selectedItem = state.results.firstOrNull { it.station.id == selectedId }
    val density = LocalDensity.current

    if (selectedItem != null) {
        // Al salir de composición (deselección o estación fuera de resultados) el peek vuelve al resumen.
        DisposableEffect(Unit) { onDispose { onCardHeight(0.dp) } }
        // Modo Estación Seleccionada en el Sheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // Se mide para que el peek crezca hasta la tarjeta y sus botones.
                .onSizeChanged { onCardHeight(with(density) { it.height.toDp() }) }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StationCard(
                item = selectedItem,
                level = priceLevel(selectedItem.price, state.cheapPrice, state.expensivePrice),
                currentMinute = currentMinute,
                tankLiters = state.filters.vehicle.tankLiters,
                onClick = { onViewDetail(selectedItem.station.id) }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { onViewDetail(selectedItem.station.id) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Ver ficha")
                }

                val lat = selectedItem.station.latitude
                val lon = selectedItem.station.longitude
                if (lat != null && lon != null) {
                    FilledTonalButton(
                        onClick = { onDirections(lat, lon, selectedItem.station.brandLabel) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cómo llegar")
                    }
                }

                IconButton(onClick = onUnmark) {
                    Icon(Icons.Filled.Clear, contentDescription = "Cerrar selección")
                }
            }
        }
    } else {
        // Modo Lista / Resumen General
        Column(Modifier.fillMaxSize()) {
            // Cabecera del Sheet en dos líneas: resumen de la zona y orden (botones conectados).
            // Se mide solo esta cabecera (no la lista): con fuente grande el peek crece hasta que quepa.
            // Su alto no depende del sheet, así que no hay bucle medida → anclajes → medida.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { onSummaryHeight(with(density) { it.height.toDp() }) }
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val scope = when {
                    // Con texto se busca en toda España y sin radio: no es "cerca" ni "en esta zona".
                    state.filters.search.isNotBlank() -> SummaryScope.SPAIN
                    state.area != null -> SummaryScope.AREA
                    state.location is LocationState.Available -> SummaryScope.NEAR
                    else -> SummaryScope.SPAIN
                }
                // El mínimo real, no precioBarato (percentil 25, solo para colorear).
                val from = state.minPrice?.let { " · desde ${formatPrice(it)}" }.orEmpty()
                Text(
                    // Durante la primera carga no hay "0 gasolineras": aún no se sabe cuántas hay.
                    if (state.loading) "Buscando gasolineras…" else resultsSummary(state.results.size, scope) + from,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Sin ubicación solo tiene sentido ordenar por precio: Mejor y Cerca necesitan distancia.
                val withLocation = state.location is LocationState.Available
                ConnectedButtons(
                    options = SortOrder.entries,
                    selected = state.filters.sortOrder,
                    label = { it.label },
                    onSelection = { if (it != state.filters.sortOrder) onSortOrderChange(it) },
                    enabled = { withLocation || it == SortOrder.PRICE },
                    disabledDescription = if (withLocation) null else "Activa la ubicación"
                )
            }

            when {
                state.loading -> InitialLoad(state.location, Modifier.padding(16.dp))
                state.error != null && state.date.isEmpty() -> Message(
                    title = "No se pudo descargar el listado",
                    text = "Comprueba la conexión con el Ministerio.\n\n(${state.error})",
                    modifier = Modifier.padding(16.dp)
                ) {
                    Button(onClick = onRetry) { Text("Reintentar") }
                }
                state.results.isEmpty() -> NoResults(
                    state = state,
                    onViewAll = onViewAll,
                    onClear = onClearFilters,
                    modifier = Modifier.padding(16.dp)
                )
                else -> PagedList(
                    results = state.results,
                    resetKey = state.filters to (state.location is LocationState.Available),
                    cheapPrice = state.cheapPrice,
                    expensivePrice = state.expensivePrice,
                    currentMinute = currentMinute,
                    tankLiters = state.filters.vehicle.tankLiters,
                    onStationClick = onStationClick,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp + navInset),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

// --------------------------------------------------------------- sugerencias

/** Radio del contenedor del buscador cuando ya es el panel de sugerencias. */
private val PANEL_RADIUS = 24.dp

/** Margen para que la carga empiece tras pulsar la pill; si no empieza, no había nada que bajar. */
private const val STARTUP_LOAD_WINDOW_MS = 300L
/** Una carga más corta no enseña indicador. */
private const val INDICATOR_DELAY_MS = 300L
/** Un indicador que llega a verse se queda al menos esto, para que no parpadee. */
private const val MIN_INDICATOR_MS = 500L

/**
 * true solo si [ocupado] dura más de [RETRASO_INDICADOR_MS]; una vez visible se mantiene al menos
 * [MINIMO_INDICADOR_MS]. El efecto solo decide el estado (reloj de corrutinas); la animación del
 * indicador la llevan los specs del MotionScheme, así que sigue siendo interrumpible.
 */
@Composable
private fun rememberLoadVisible(busy: Boolean): State<Boolean> {
    val visible = remember { mutableStateOf(false) }
    var from by remember { mutableStateOf<TimeMark?>(null) }
    LaunchedEffect(busy) {
        if (busy) {
            if (!visible.value) {
                delay(INDICATOR_DELAY_MS)
                from = TimeSource.Monotonic.markNow()
                visible.value = true
            }
        } else if (visible.value) {
            val seen = from?.elapsedNow()?.inWholeMilliseconds ?: MIN_INDICATOR_MS
            if (seen < MIN_INDICATOR_MS) delay(MIN_INDICATOR_MS - seen)
            visible.value = false
        }
    }
    return visible
}

/** Icono ⇄ indicador de carga en el mismo hueco: crossfade con escala desde 0,9 (nunca desde 0). */
private fun <S> AnimatedContentTransitionScope<S>.loadIconCrossfade(expressive: MotionScheme): ContentTransform =
    (fadeIn(expressive.fastEffectsSpec()) + scaleIn(expressive.fastSpatialSpec(), initialScale = 0.9f)) togetherWith
        (fadeOut(expressive.fastEffectsSpec()) + scaleOut(expressive.fastSpatialSpec(), targetScale = 0.9f)) using
        SizeTransform(clip = false)

/** Se come los toques de lo que está oculto debajo (chips desvanecidos bajo el panel). */
private fun Modifier.blockTouches(): Modifier = pointerInput(Unit) {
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
private fun SearchWithPanel(
    panelOpen: Boolean,
    search: String,
    onSearchChange: (String) -> Unit,
    onSearch: () -> Unit,
    onFocus: (Boolean) -> Unit,
    activeFilters: Int,
    onFilters: () -> Unit,
    onRowHeight: (Int) -> Unit,
    onContainerHeight: (Int) -> Unit,
    profile: VehicleProfile?,
    modifiedProfile: Boolean,
    onProfile: () -> Unit,
    suggestions: Suggestions,
    onBrand: (String) -> Unit,
    onStation: (String) -> Unit,
    onPlace: (Place) -> Unit
) {
    val expressive = remember { MotionScheme.expressive() }
    val density = LocalDensity.current
    var rowHeight by remember { mutableStateOf(56.dp) }

    val progress by animateFloatAsState(
        if (panelOpen) 1f else 0f,
        expressive.defaultSpatialSpec()
    )
    // Píldora (radio = alto / 2) → tarjeta. En dp y no en %, para que el rebote se vea.
    val shape = RoundedCornerShape(lerp(rowHeight / 2, PANEL_RADIUS, progress).coerceAtLeast(0.dp))
    val opaque by animateFloatAsState(if (panelOpen) 1f else 0f, expressive.defaultEffectsSpec())
    val almostGrown by remember { derivedStateOf { progress > 0.7f } }
    val panelAlpha by animateFloatAsState(
        if (panelOpen && almostGrown) 1f else 0f,
        if (panelOpen) expressive.defaultEffectsSpec() else expressive.fastEffectsSpec()
    )
    // Sigue compuesto mientras se desvanece; al quitarse, el contenedor encoge (camino inverso).
    val composedPanel by remember(panelOpen) { derivedStateOf { panelOpen || panelAlpha > 0f } }

    // Vidrio sobre el mapa: el contenido hereda onSurface (Surface lo hacia antes).
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { onContainerHeight(it.height) }
                // Antes que animateContentSize: el vidrio toma el tamaño animado y su sombra no se recorta.
                .floatingGlass(shape, opaqueProgress = opaque)
                .animateContentSize(expressive.defaultSpatialSpec())
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged {
                        rowHeight = with(density) { it.height.toDp() }
                        onRowHeight(it.height)
                    }
                    .padding(horizontal = 12.dp, vertical = 2.dp)
            ) {
                // 32 dp dentro de una fila de 60: no cambia su alto.
                if (profile != null) {
                    ProfileChip(profile = profile, modified = modifiedProfile, onClick = onProfile)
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
                    value = search,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            // Con el chip de perfil al lado no cabe la frase entera.
                            if (profile != null) "Buscar…" else "Buscar gasolinera o ciudad...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { onFocus(it.isFocused) }
                )
                if (search.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Borrar búsqueda")
                    }
                }
                BadgedBox(
                    badge = {
                        if (activeFilters > 0) Badge { Text("$activeFilters") }
                    }
                ) {
                    IconButton(onClick = onFilters) {
                        Icon(AppIcons.Tune, contentDescription = "Filtros")
                    }
                }
            }
            if (composedPanel) {
                SuggestionsPanel(
                    suggestions = suggestions,
                    // Mientras se desvanece al cerrar ya no se puede elegir otra vez.
                    active = panelOpen,
                    onBrand = onBrand,
                    onStation = onStation,
                    onPlace = onPlace,
                    modifier = Modifier.graphicsLayer { alpha = panelAlpha }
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
private fun SearchAreaPill(compact: Boolean, loading: Boolean, onClick: () -> Unit) {
    val expressive = remember { MotionScheme.expressive() }
    // 40 dp de alto: con 8 dp a cada lado del hueco de 24 dp queda un círculo exacto.
    val start by animateDpAsState(if (compact) 8.dp else 12.dp, expressive.fastSpatialSpec())
    val end by animateDpAsState(if (compact) 8.dp else 16.dp, expressive.fastSpatialSpec())
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(40.dp)
                .floatingGlass(CircleShape, 3.dp)
                .clickable(enabled = !compact, role = Role.Button, onClick = onClick)
                .semantics { if (compact) contentDescription = "Buscando en esta zona" }
                .padding(start = start, end = end)
        ) {
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = loading,
                    transitionSpec = { loadIconCrossfade(expressive) },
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
                visible = !compact,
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
private fun SuggestionsPanel(
    suggestions: Suggestions,
    active: Boolean,
    onBrand: (String) -> Unit,
    onStation: (String) -> Unit,
    onPlace: (Place) -> Unit,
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
        val hasBrands = suggestions.brands.isNotEmpty()
        val hasStations = suggestions.stations.isNotEmpty()
        val hasPlaces = suggestions.places.isNotEmpty() || suggestions.searchingPlaces
        if (hasBrands) {
            suggestions.brands.forEach { brand ->
                PanelRow(active = active, onClick = { onBrand(brand) }, start = {
                    Icon(AppIcons.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }) {
                    Text("Solo ${brand.titleFormat()}", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        // Lugares antes que gasolineras: quien escribe una ciudad quiere ir allí, no a una calle con ese nombre.
        if (hasPlaces) {
            if (hasBrands) PanelSeparator()
            if (suggestions.searchingPlaces) {
                LinearWavyProgressIndicator(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            suggestions.places.forEach { place ->
                PanelRow(active = active, onClick = { onPlace(place) }, start = {
                    Icon(Icons.Filled.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }) {
                    Text(
                        place.name,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (place.detail.isNotBlank()) {
                        Text(
                            place.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        if (hasStations) {
            if (hasBrands || hasPlaces) PanelSeparator()
            suggestions.stations.forEach { item ->
                val g = item.station
                PanelRow(
                    active = active,
                    onClick = { onStation(g.id) },
                    start = { BrandLogo(g.brandLabel, size = 28.dp) },
                    end = {
                        Text(
                            formatPrice(item.price),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                ) {
                    Text(
                        g.brandLabel.titleFormat(),
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        g.locality.titleFormat(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (suggestions.emptyState) {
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
private fun PanelSeparator() {
    HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), thickness = 0.5.dp)
}

@Composable
private fun PanelRow(
    active: Boolean,
    onClick: () -> Unit,
    start: @Composable () -> Unit,
    end: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = active, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) { start() }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { content() }
        if (end != null) {
            Spacer(Modifier.width(8.dp))
            end()
        }
    }
}

// ----------------------------------------------------------------- combustibles

@Composable
internal fun FuelRow(
    selectedItem: FuelType,
    onChange: (FuelType) -> Unit,
    overMap: Boolean = true,
    margin: Dp = 0.dp
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = margin)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FuelType.entries.filter { it.primary }.forEach { fuel ->
            FuelChip(
                text = fuel.label,
                selectedItem = fuel == selectedItem,
                overMap = overMap,
                // Repetir el ya elegido no cambia nada: ni recarga ni háptica.
                onClick = { if (fuel != selectedItem) onChange(fuel) }
            )
        }
        Box {
            // "Otros" abre un menú, no selecciona: se anuncia como desplegable.
            FuelChip(
                text = if (selectedItem.primary) "Otros" else selectedItem.label,
                selectedItem = !selectedItem.primary,
                role = Role.DropdownList,
                overMap = overMap,
                onClick = { menuOpen = true }
            )
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                FuelType.entries.filter { !it.primary }.forEach { fuel ->
                    DropdownMenuItem(
                        text = { Text(fuel.label) },
                        onClick = {
                            onChange(fuel)
                            menuOpen = false
                        }
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------- estados

@Composable
private fun InitialLoad(location: LocationState, modifier: Modifier = Modifier) {
    val (title, text) = when (location) {
        LocationState.Unknown, LocationState.Requesting ->
            "Buscando tu ubicación…" to "Así solo descargamos los precios de tu zona."
        is LocationState.Available ->
            "Descargando precios de tu zona…" to "Después se guardan en el móvil y la app abre al instante."
        else -> "Descargando precios de toda España…" to
            "Sin ubicación hay que bajar el listado completo (~12 MB); la primera vez tarda unos segundos."
    }
    Message(title = title, text = text, icon = null, modifier = modifier) {}
}

@Composable
private fun Message(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = AppIcons.Pump,
    actions: @Composable () -> Unit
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
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            }
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            actions()
        }
    }
}

@Composable
private fun NoResults(
    state: ExploreUiState,
    onViewAll: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasFilters = state.activeFilters > 0 || state.filters.search.isNotBlank()
    Message(
        title = "No hay gasolineras con este criterio",
        text = if (hasFilters) "Prueba a ampliar el radio o quitar marcas o filtros." else "No se encontraron datos.",
        modifier = modifier
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Con texto ya se busca en toda España: el botón no cambiaría nada.
            if (state.filters.radiusKm != null && state.filters.search.isBlank()) {
                Button(onClick = onViewAll) { Text("Ver toda España") }
            }
            if (hasFilters) {
                Button(onClick = onClear) { Text("Limpiar filtros") }
            }
        }
    }
}

// --------------------------------------------------------------- tarjeta

@Composable
internal fun StationCard(
    item: StationItem,
    level: PriceLevel,
    currentMinute: LocalDateTime = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()) },
    tankLiters: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = item.station
    val name = g.brandLabel.ifBlank { "Gasolinera" }
    val address = remember(g.id) { g.address.trim().trimEnd(',').trim().titleFormat() }
    val locality = remember(g.id) { g.locality.titleFormat() }

    val currentOpeningStatus = remember(g.id, g.schedule, currentMinute) {
        openingStatus(g.schedule, currentMinute)
    }
    // Largo para TalkBack; en pantalla va el corto.
    val spokenOpening = currentOpeningStatus?.let { openingText(it) } ?: if (g.opens24h) "Abierta · 24 h" else null
    val opening = currentOpeningStatus?.let { shortOpeningText(it) } ?: if (g.opens24h) "24 h" else null

    val cost = tankCost(item.price, tankLiters)
    // Frente a la abierta más cercana (la referencia); null si no llega al umbral.
    val savings = item.savings
    val savingsText = when {
        item.isReference -> "Más cercana"
        savings == null -> null
        savings > 0 -> "Ahorras ${formatDecimal(savings, 2)} €"
        savings < 0 -> "+${formatDecimal(-savings, 2)} €"
        else -> null
    }

    val description = buildList {
        add(name)
        add(spokenPrice(item.price))
        level.spoken?.let(::add)
        item.distanceKm?.let { add("a ${spokenDistance(it)}") }
        if (locality.isNotBlank()) add(locality)
        spokenOpening?.let(::add)
        if (item.closed) add("cerrada ahora")
        when {
            item.isReference -> add("es la más cercana")
            savings == null -> Unit
            savings > 0 -> add("ahorras ${formatDecimal(savings, 2)} euros frente a la más cercana")
            savings < 0 -> add("${formatDecimal(-savings, 2)} euros más que la más cercana")
        }
        cost?.let { add("llenar el depósito, ${formatDecimal(it, 0)} euros") }
    }.joinToString(", ")

    val priceColors = LocalPriceColors.current
    val dotColor = if (item.closed) priceColors.expensive else when (currentOpeningStatus) {
        OpeningStatus.Open24h -> priceColors.cheap
        is OpeningStatus.Open -> {
            val nowMinute = currentMinute.hour * 60 + currentMinute.minute
            val diff = currentOpeningStatus.closesAtMinute - nowMinute
            val remainingMinutes = if (diff <= 0) diff + 24 * 60 else diff
            if (remainingMinutes in 1..60) {
                priceColors.notice
            } else {
                priceColors.cheap
            }
        }
        is OpeningStatus.Closed -> priceColors.expensive
        null -> if (g.opens24h) priceColors.cheap else null
    }

    // Dentro del sheet, el ámbito de su AnimatedContent (tarjeta → cabecera de la ficha, con logo y
    // precio). Fuera, el de navegación: la tarjeta entera → DetalleScreen.
    val sheetScope = LocalSheetAnimatedScope.current
    val scope = sheetScope ?: navigationScope()

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().sharedLimits("card-${g.id}", scope, MaterialTheme.shapes.medium),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clearAndSetSemantics { contentDescription = description },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cerrada: se atenúa el contenido, no la píldora de precio (el precio se sigue leyendo).
            val contentAlpha = if (item.closed) CLOSED_ALPHA else 1f
            BrandLogo(
                brandLabel = g.brandLabel,
                size = 36.dp,
                modifier = Modifier.alpha(contentAlpha).sharedItem("logo-${g.id}", sheetScope)
            )
            Column(Modifier.weight(1f).alpha(contentAlpha), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (locality.isNotBlank()) "$address · $locality" else address,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Distancia y apertura en línea; el punto de color lleva el estado de apertura.
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.distanceKm?.let {
                        Text(formatDistance(it), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (item.distanceKm != null && opening != null) {
                        Text("·", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (opening != null) {
                        if (dotColor != null) Box(Modifier.size(6.dp).background(dotColor, CircleShape))
                        Text(opening, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    // Va al final; si no cabe se recorta el ahorro (con elipsis), nunca la apertura.
                    if (savingsText != null) {
                        if (item.distanceKm != null || opening != null) {
                            Text("·", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            savingsText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (savings != null && savings > 0 && !item.isReference) priceColors.cheap else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PricePill(
                    price = item.price,
                    level = level,
                    online = true,
                    modifier = Modifier.sharedLimits("precio-${g.id}", sheetScope, MaterialTheme.shapes.small)
                )
                if (cost != null) {
                    Text("Llenar ${formatEuros(cost)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Alfa del contenido de una tarjeta cerrada ahora. */
private const val CLOSED_ALPHA = 0.6f
