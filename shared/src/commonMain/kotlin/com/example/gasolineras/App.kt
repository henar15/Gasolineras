package com.example.gasolineras

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.savedstate.read
import com.example.gasolineras.core.data.StationCache
import com.example.gasolineras.core.data.StationRepository
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.shouldReturnToProfile
import com.example.gasolineras.core.network.RoutesApi
import com.example.gasolineras.core.network.StationApi
import com.example.gasolineras.core.network.createHttpClient
import com.example.gasolineras.core.platform.rememberAdsPrivacy
import com.example.gasolineras.core.platform.rememberAlertsControl
import com.example.gasolineras.core.platform.rememberLocationService
import com.example.gasolineras.core.settings.AppSettings
import com.example.gasolineras.core.settings.SettingsRepository
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.GasolinerasTheme
import com.example.gasolineras.core.theme.GlassSurface
import com.example.gasolineras.core.theme.LocalNavAnimatedVisibilityScope
import com.example.gasolineras.core.theme.LocalSharedTransitionScope
import com.example.gasolineras.core.ui.components.rememberCurrentMinute
import com.example.gasolineras.features.explore.ui.ExploreScreen
import com.example.gasolineras.features.explore.ui.ExploreUiState
import com.example.gasolineras.features.explore.ui.ExploreViewModel
import com.example.gasolineras.features.explore.ui.Tool
import com.example.gasolineras.features.favorites.data.FavoritesRepository
import com.example.gasolineras.features.favorites.ui.FavoritesScreen
import com.example.gasolineras.features.favorites.ui.FavoritesViewModel
import com.example.gasolineras.features.garage.data.ProfilesRepository
import com.example.gasolineras.features.garage.data.RefuelsRepository
import com.example.gasolineras.features.garage.ui.GarageScreen
import com.example.gasolineras.features.garage.ui.ProfileEditorScreen
import com.example.gasolineras.features.garage.ui.RefuelsScreen
import com.example.gasolineras.features.lpg.ui.LpgScreen
import com.example.gasolineras.features.lpg.ui.LpgViewModel
import com.example.gasolineras.features.route.ui.RouteScreen
import com.example.gasolineras.features.route.ui.RouteViewModel
import com.example.gasolineras.features.settings.ui.SettingsSheet
import com.example.gasolineras.features.settings.ui.SettingsViewModel
import com.example.gasolineras.features.stationdetail.data.HistoryRepository
import com.example.gasolineras.features.stationdetail.ui.DetailScreen
import dev.chrisbanes.haze.rememberHazeState
import kotlin.time.Clock

private enum class NavTarget(val route: String, val label: String, val icon: ImageVector) {
    EXPLORE("explorar", "Explorar", AppIcons.Pump),
    ROUTE("ruta", "Ruta", AppIcons.Directions),
    CAR("coche", "Mi Coche", AppIcons.DirectionsCar),
    FAVORITES("favoritas", "Favoritas", Icons.Filled.Favorite)
}

private const val ROUTE_DETAIL = "detalle"
private const val ROUTE_PLANNER = "ruta/{combustible}"
private const val ROUTE_LPG = "glp"
private const val ROUTE_REFUELS = "repostajes"
private const val ROUTE_PROFILE_NEW = "perfil/nuevo"
private const val ROUTE_PROFILE = "perfil/{id}?bifuel={bifuel}"
/** A partir de este ancho caben lista y detalle a la vez (tablet, plegable abierto, horizontal). */
private val TWO_PANE_WIDTH = 840.dp
private val TWO_PANE_WIDTH_LANDSCAPE = 600.dp

/**
 * Dependencias compartidas por todas las pantallas (DI manual: suficiente para esta app).
 */
private class Dependencies(cacheDir: String, settingsDir: String) {
    private val http = createHttpClient()
    val repository = StationRepository(
        api = StationApi(http),
        cache = StationCache(cacheDir, nowMs = { Clock.System.now().toEpochMilliseconds() })
    )
    val history = HistoryRepository(StationApi(http))
    val routes = RoutesApi(http)
    val favorites = FavoritesRepository(settingsDir)
    val refuels = RefuelsRepository(settingsDir)
    val profiles = ProfilesRepository(settingsDir)
}

/**
 * @param cacheDir datos descartables (precios descargados).
 * @param ajustesDir datos del usuario que deben sobrevivir a "borrar cache" (tema, coche, favoritas...).
 * @param peticionMasBarata cada incremento (acceso directo "Mas barata") ordena la lista por precio.
 * @param peticionFavoritas cada incremento (notificacion de bajada) abre las favoritas.
 * @param onResultados se llama cada vez que cambia la lista calculada (Android: actualiza el widget).
 */
@Composable
fun App(
    cacheDir: String,
    settingsDir: String,
    cheapestRequest: Int = 0,
    favoritesRequest: Int = 0,
    onResults: (ExploreUiState) -> Unit = {}
) {
    val settingsViewModel = viewModel { SettingsViewModel(SettingsRepository(settingsDir)) }
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }
    GasolinerasTheme(mode = settings.themeMode, highContrast = settings.highContrast) {
        // Ajustes ya se leyo de forma sincrona: su coche (legado) se pasa sin volver a leer el fichero.
        val deps = remember { Dependencies(cacheDir, settingsDir) }
        // Un unico ViewModel compartido por lista y detalle (mismos datos, filtros y ubicacion).
        val viewModel = viewModel { ExploreViewModel(deps.repository, deps.routes::searchPlaces) }
        val profiles by deps.profiles.profiles.collectAsStateWithLifecycle()
        val activeProfile = profiles.active
        // Un solo efecto: el ViewModel recuerda el ultimo perfil aplicado y decide. Arrancar o cambiar de
        // perfil (o de preferencias) lo aplica entero; editar solo el coche no toca los filtros; y rotar
        // (el efecto se relanza con el mismo perfil) no hace nada. Va antes de peticionMasBarata para que
        // el acceso directo gane al arrancar.
        LaunchedEffect(activeProfile) { viewModel.syncProfile(activeProfile) }

        // Orden Mejor: los repostajes dan los litros tipicos y el minuto decide que estaciones estan cerradas.
        val recordedRefuels by deps.refuels.items.collectAsStateWithLifecycle()
        LaunchedEffect(recordedRefuels) { viewModel.onRefuels(recordedRefuels) }
        val minute = rememberCurrentMinute()
        LaunchedEffect(minute) { viewModel.onMinute(minute) }

        // Vuelta al perfil: tras UMBRAL_VUELTA_PERFIL_MS o mas fuera, Explorar regresa al perfil activo.
        // Aqui (fuera del NavHost) el ciclo de vida es el de la actividad, no el de cada destino.
        // La pantalla se entera por viewModel.reseteos y cierra ficha y selección.
        var exitMs by rememberSaveable { mutableStateOf<Long?>(null) }
        LifecycleEventEffect(Lifecycle.Event.ON_STOP) { exitMs = Clock.System.now().toEpochMilliseconds() }
        LifecycleEventEffect(Lifecycle.Event.ON_START) {
            if (shouldReturnToProfile(exitMs, Clock.System.now().toEpochMilliseconds())) {
                viewModel.applyProfile(deps.profiles.profiles.value.active)
            }
            exitMs = null
        }

        LaunchedEffect(cheapestRequest) {
            if (cheapestRequest > 0) viewModel.onSortOrderChange(SortOrder.PRICE)
        }

        val state by viewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(state.results, state.filters.fuel) {
            if (!state.loading) onResults(state)
        }

        val navController = rememberNavController()

        LaunchedEffect(favoritesRequest) {
            if (favoritesRequest > 0) {
                navController.navigate(NavTarget.FAVORITES.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }

        // Surface raiz: fija onSurface como color de contenido (sin el, el texto suelto sale negro en oscuro).
        Surface(color = MaterialTheme.colorScheme.surface) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val twoPanes = maxWidth >= TWO_PANE_WIDTH ||
                    (maxWidth >= TWO_PANE_WIDTH_LANDSCAPE && maxWidth > maxHeight)
                AppNavigation(
                    navController = navController,
                    deps = deps,
                    viewModel = viewModel,
                    settings = settings,
                    activeProfile = activeProfile,
                    settingsViewModel = settingsViewModel,
                    twoPanes = twoPanes,
                    onOpenSettings = { showSettings = true },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (showSettings) {
            SettingsSheet(
                settings = settings,
                onThemeModeChange = settingsViewModel::onThemeModeChange,
                onHighContrastChange = settingsViewModel::onHighContrastChange,
                onClose = { showSettings = false },
                onAdsPrivacy = rememberAdsPrivacy()
            )
        }
    }
}


@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AppNavigation(
    navController: NavHostController,
    deps: Dependencies,
    viewModel: ExploreViewModel,
    settings: AppSettings,
    activeProfile: VehicleProfile,
    settingsViewModel: SettingsViewModel,
    twoPanes: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val openDetail: (String) -> Unit = { id -> navController.navigate("$ROUTE_DETAIL/$id") }
    val goBack: () -> Unit = { navController.popBackStack() }
    val openTool: (Tool) -> Unit = { h ->
        when (h) {
            Tool.ROUTE -> navController.navigate("ruta/${state.filters.fuel.name}")
            Tool.LPG -> navController.navigate(ROUTE_LPG)
            Tool.REFUELS -> navController.navigate(NavTarget.CAR.route)
            Tool.FAVORITES -> navController.navigate(NavTarget.FAVORITES.route)
        }
    }

    /** null = coche nuevo. */
    val editProfile: (String?) -> Unit = { id ->
        navController.navigate(if (id == null) ROUTE_PROFILE_NEW else "perfil/$id") { launchSingleTop = true }
    }

    SharedTransitionLayout(modifier = modifier) {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            NavHost(
                navController = navController,
                startDestination = NavTarget.EXPLORE.route
            ) {
                composable(NavTarget.EXPLORE.route) {
                    if (twoPanes) {
                        TwoPanes(viewModel, deps, settings, settingsViewModel, onOpenSettings, openTool, editProfile)
                    } else {
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            StationList(viewModel, deps, settings, settingsViewModel, openDetail, onOpenSettings, openTool, detailInSheet = true, onEditProfile = editProfile)
                        }
                    }
                }
                composable(
                    route = "$ROUTE_DETAIL/{id}",
                    enterTransition = { fadeIn(tween(150)) },
                    exitTransition = { fadeOut(tween(150)) }
                ) { entry ->
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        DetailScreen(
                            viewModel = viewModel,
                            history = deps.history,
                            stationId = entry.arguments?.read { getStringOrNull("id") }.orEmpty(),
                            favorites = deps.favorites,
                            onBack = goBack,
                            onStationClick = openDetail
                        )
                    }
                }
                composable(ROUTE_PLANNER) { entry ->
                    val initial = FuelType.entries.firstOrNull { it.name == entry.arguments?.read { getStringOrNull("combustible") } }
                        ?: state.filters.fuel
                    val routeViewModel = viewModel { RouteViewModel(deps.repository, deps.routes, initial) }
                    RouteScreen(
                        viewModel = routeViewModel,
                        location = state.location,
                        vehicle = activeProfile.vehicle,
                        onStationClick = openDetail,
                        onBack = goBack
                    )
                }
                composable(NavTarget.ROUTE.route) {
                    val routeViewModel = viewModel { RouteViewModel(deps.repository, deps.routes, state.filters.fuel) }
                    RouteScreen(
                        viewModel = routeViewModel,
                        location = state.location,
                        vehicle = activeProfile.vehicle,
                        onStationClick = openDetail,
                        onBack = goBack
                    )
                }
                composable(NavTarget.CAR.route) {
                    val refuels by deps.refuels.items.collectAsStateWithLifecycle()
                    val profiles by deps.profiles.profiles.collectAsStateWithLifecycle()
                    GarageScreen(
                        profiles = profiles,
                        refuels = refuels,
                        onActivate = deps.profiles::activate,
                        onEdit = editProfile,
                        onViewRefuels = { navController.navigate(ROUTE_REFUELS) },
                        onViewLpg = { navController.navigate(ROUTE_LPG) },
                        onBack = goBack
                    )
                }
                composable(ROUTE_PROFILE_NEW) {
                    ProfileEditorScreen(
                        profile = null,
                        canDelete = false,
                        onSave = { deps.profiles.activate(deps.profiles.create(it.name, it.type, it.vehicle, it.search)) },
                        onDelete = {},
                        onBack = goBack
                    )
                }
                composable(
                    ROUTE_PROFILE,
                    arguments = listOf(navArgument("bifuel") { type = NavType.BoolType; defaultValue = false })
                ) { entry ->
                    val id = entry.arguments?.read { getStringOrNull("id") }.orEmpty()
                    val activateBifuel = entry.arguments?.read { getBooleanOrNull("bifuel") } ?: false
                    val profiles by deps.profiles.profiles.collectAsStateWithLifecycle()
                    // Se fija al entrar: al borrarlo, la pantalla sigue pintando el suyo mientras sale.
                    val profile = remember(id) { deps.profiles.profiles.value.items.firstOrNull { it.id == id } }
                    if (profile == null) {
                        LaunchedEffect(Unit) { navController.popBackStack() }
                    } else {
                        ProfileEditorScreen(
                            profile = profile,
                            initialBifuel = activateBifuel,
                            canDelete = profiles.items.size > 1,
                            onSave = deps.profiles::refresh,
                            onDelete = {
                                deps.profiles.delete(id)
                                navController.popBackStack()
                            },
                            onBack = goBack
                        )
                    }
                }
                composable(ROUTE_REFUELS) {
                    RefuelsScreen(repository = deps.refuels, vehicle = activeProfile.vehicle, onBack = goBack)
                }
                composable(NavTarget.FAVORITES.route) {
                    val favoritesViewModel = viewModel { FavoritesViewModel(deps.repository, deps.favorites) }
                    FavoritesScreen(
                        viewModel = favoritesViewModel,
                        favorites = deps.favorites,
                        alerts = rememberAlertsControl(),
                        onStationClick = openDetail,
                        onBack = goBack
                    )
                }
                composable(ROUTE_LPG) {
                    val lpgViewModel = viewModel { LpgViewModel(deps.repository) }
                    val refuels by deps.refuels.items.collectAsStateWithLifecycle()
                    val locationService = rememberLocationService()
                    LpgScreen(
                        viewModel = lpgViewModel,
                        location = state.location,
                        vehicle = activeProfile.vehicle,
                        refuels = refuels,
                        onRequestLocation = {
                            viewModel.onLocationRequested()
                            locationService.request(viewModel::onLocationResult)
                        },
                        onEditCar = { editProfile(activeProfile.id) },
                        // No se guarda nada: el editor nace con el bifuel como cambio pendiente.
                        onActivateBifuel = {
                            navController.navigate("perfil/${activeProfile.id}?bifuel=true") { launchSingleTop = true }
                        },
                        onPlanRoute = { navController.navigate("ruta/${FuelType.LPG.name}") },
                        onStationClick = openDetail,
                        onBack = goBack
                    )
                }
            }
        }
    }
}

/** Pantallas anchas: lista a la izquierda y la ficha seleccionada a la derecha. */
@Composable
private fun TwoPanes(
    viewModel: ExploreViewModel,
    deps: Dependencies,
    settings: AppSettings,
    settingsViewModel: SettingsViewModel,
    onOpenSettings: () -> Unit,
    onTool: (Tool) -> Unit,
    onEditProfile: (String?) -> Unit
) {
    var selection by rememberSaveable { mutableStateOf<String?>(null) }
    // Igual que en GasolinerasScreen: cada perfil aplicado de verdad cierra la ficha del panel derecho.
    val resets by viewModel.resets.collectAsStateWithLifecycle()
    var resetHandled by rememberSaveable { mutableIntStateOf(resets) }
    LaunchedEffect(resets) {
        if (resets != resetHandled) {
            resetHandled = resets
            selection = null
        }
    }
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(0.45f).fillMaxHeight()) {
            StationList(viewModel, deps, settings, settingsViewModel, { selection = it }, onOpenSettings, onTool, detailInSheet = false, onEditProfile = onEditProfile)
        }
        VerticalDivider()
        Box(Modifier.weight(0.55f).fillMaxHeight()) {
            val id = selection
            if (id == null) {
                Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(
                        12.dp,
                        Alignment.CenterVertically
                    )
                ) {
                    Icon(AppIcons.Pump, contentDescription = null, modifier = Modifier.size(48.dp))
                    Text(
                        "Elige una gasolinera de la lista para ver su ficha.",
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                // key: cada ficha empieza limpia (combustible destacado, scroll, historico).
                key(id) {
                    DetailScreen(
                        viewModel = viewModel,
                        history = deps.history,
                        stationId = id,
                        favorites = deps.favorites,
                        onBack = null,
                        onStationClick = { selection = it }
                    )
                }
            }
        }
    }
}

/** @param onGasolineraClick solo se usa con [fichaEnSheet] = false (dos paneles); en móvil la ficha va en el sheet. */
@Composable
private fun StationList(
    viewModel: ExploreViewModel,
    deps: Dependencies,
    settings: AppSettings,
    settingsViewModel: SettingsViewModel,
    onStationClick: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onTool: (Tool) -> Unit,
    detailInSheet: Boolean,
    onEditProfile: (String?) -> Unit
) {
    val profiles by deps.profiles.profiles.collectAsStateWithLifecycle()
    ExploreScreen(
        detailInSheet = detailInSheet,
        viewModel = viewModel,
        settings = settings,
        history = deps.history,
        favorites = deps.favorites,
        onThemeModeChange = settingsViewModel::onThemeModeChange,
        onHighContrastChange = settingsViewModel::onHighContrastChange,
        onStationClick = onStationClick,
        onOpenSettings = onOpenSettings,
        onTool = onTool,
        onAdsPrivacy = rememberAdsPrivacy(),
        profiles = profiles,
        onActivateProfile = deps.profiles::activate,
        onSaveToProfile = { id, search ->
            deps.profiles.profiles.value.items.firstOrNull { it.id == id }?.let { profile ->
                deps.profiles.refresh(profile.copy(search = search))
                deps.profiles.activate(id)
            }
        },
        onSaveAsNew = { name, type, search ->
            val vehicle = deps.profiles.profiles.value.active.vehicle
            deps.profiles.activate(deps.profiles.create(name, type, vehicle, search))
        },
        onEditProfile = onEditProfile
    )
}
