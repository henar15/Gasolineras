package com.example.gasolineras

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.gasolineras.data.local.Ajustes
import com.example.gasolineras.data.local.AjustesRepositorio
import com.example.gasolineras.data.local.CacheEstaciones
import com.example.gasolineras.data.local.FavoritasRepositorio
import com.example.gasolineras.data.local.RepostajesRepositorio
import com.example.gasolineras.data.remote.GasolineraApi
import com.example.gasolineras.data.remote.RutasApi
import com.example.gasolineras.data.remote.createHttpClient
import com.example.gasolineras.data.repository.GasolineraRepository
import com.example.gasolineras.data.repository.HistoricoRepository
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.platform.rememberControlAlertas
import com.example.gasolineras.platform.rememberPrivacidadAnuncios
import com.example.gasolineras.platform.rememberUbicacionService
import com.example.gasolineras.ui.ajustes.AjustesSheet
import com.example.gasolineras.ui.ajustes.AjustesViewModel
import com.example.gasolineras.ui.coche.MiCocheScreen
import com.example.gasolineras.ui.detail.DetalleScreen
import com.example.gasolineras.ui.favoritas.FavoritasScreen
import com.example.gasolineras.ui.favoritas.FavoritasViewModel
import com.example.gasolineras.ui.glp.GlpScreen
import com.example.gasolineras.ui.glp.GlpViewModel
import com.example.gasolineras.ui.list.GasolinerasScreen
import com.example.gasolineras.ui.list.GasolinerasUiState
import com.example.gasolineras.ui.list.GasolinerasViewModel
import com.example.gasolineras.ui.list.Herramienta
import com.example.gasolineras.ui.list.Orden
import com.example.gasolineras.ui.repostajes.RepostajesScreen
import com.example.gasolineras.ui.ruta.RutaScreen
import com.example.gasolineras.ui.ruta.RutaViewModel
import com.example.gasolineras.ui.theme.Iconos
import com.example.gasolineras.ui.theme.LocalNavAnimatedVisibilityScope
import com.example.gasolineras.ui.theme.LocalSharedTransitionScope
import com.example.gasolineras.ui.theme.SuperficieGlass
import com.example.gasolineras.ui.theme.TemaGasolineras
import dev.chrisbanes.haze.rememberHazeState
import kotlin.time.Clock

private enum class DestinoNav(val ruta: String, val etiqueta: String, val icono: ImageVector) {
    EXPLORAR("explorar", "Explorar", Iconos.Surtidor),
    RUTA("ruta", "Ruta", Iconos.Directions),
    COCHE("coche", "Mi Coche", Iconos.DirectionsCar),
    FAVORITAS("favoritas", "Favoritas", Icons.Filled.Favorite)
}

private const val RUTA_DETALLE = "detalle"
private const val RUTA_RUTA_PARAMETRIZADA = "ruta/{combustible}"
private const val RUTA_GLP = "glp"
private const val RUTA_REPOSTAJES = "repostajes"
/** A partir de este ancho caben lista y detalle a la vez (tablet, plegable abierto, horizontal). */
private val ANCHO_DOS_PANELES = 840.dp
private val ANCHO_DOS_PANELES_HORIZONTAL = 600.dp

/** Dependencias compartidas por todas las pantallas (DI manual: suficiente para esta app). */
private class Dependencias(cacheDir: String, ajustesDir: String) {
    private val http = createHttpClient()
    val repository = GasolineraRepository(
        api = GasolineraApi(http),
        cache = CacheEstaciones(cacheDir, ahoraMs = { Clock.System.now().toEpochMilliseconds() })
    )
    val historico = HistoricoRepository(GasolineraApi(http))
    val rutas = RutasApi(http)
    val favoritas = FavoritasRepositorio(ajustesDir)
    val repostajes = RepostajesRepositorio(ajustesDir)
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
    ajustesDir: String,
    peticionMasBarata: Int = 0,
    peticionFavoritas: Int = 0,
    onResultados: (GasolinerasUiState) -> Unit = {}
) {
    val ajustesViewModel = viewModel { AjustesViewModel(AjustesRepositorio(ajustesDir)) }
    val ajustes by ajustesViewModel.ajustes.collectAsStateWithLifecycle()
    var mostrarAjustes by rememberSaveable { mutableStateOf(false) }
    TemaGasolineras(modo = ajustes.modoTema, altoContraste = ajustes.altoContraste) {
        val deps = remember { Dependencias(cacheDir, ajustesDir) }
        // Un unico ViewModel compartido por lista y detalle (mismos datos, filtros y ubicacion).
        val viewModel = viewModel { GasolinerasViewModel(deps.repository) }
        // El coche vive en Ajustes; la lista lo necesita para el orden "Equilibrada".
        LaunchedEffect(ajustes.vehiculo) { viewModel.onVehiculoChange(ajustes.vehiculo) }

        LaunchedEffect(peticionMasBarata) {
            if (peticionMasBarata > 0) viewModel.onOrdenChange(Orden.PRECIO)
        }

        val state by viewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(state.resultados, state.filtros.combustible) {
            if (!state.cargando) onResultados(state)
        }

        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val rutaActual = navBackStackEntry?.destination?.route.orEmpty()
        val destinoActual = DestinoNav.entries.firstOrNull { d ->
            rutaActual == d.ruta || (d == DestinoNav.RUTA && rutaActual.startsWith("ruta"))
        }?.ruta ?: DestinoNav.EXPLORAR.ruta

        LaunchedEffect(peticionFavoritas) {
            if (peticionFavoritas > 0) {
                navController.navigate(DestinoNav.FAVORITAS.ruta) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }

        val navegarDestino: (String) -> Unit = { ruta ->
            navController.navigate(ruta) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        val mostrarBarraInferior = DestinoNav.entries.any { d ->
            rutaActual == d.ruta || (d == DestinoNav.RUTA && rutaActual.startsWith("ruta"))
        }

        // Surface raiz: fija onSurface como color de contenido (sin el, el texto suelto sale negro en oscuro).
        Surface(color = MaterialTheme.colorScheme.surface) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val dosPaneles = maxWidth >= ANCHO_DOS_PANELES ||
                    (maxWidth >= ANCHO_DOS_PANELES_HORIZONTAL && maxWidth > maxHeight)
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (mostrarBarraInferior && !dosPaneles) {
                            BarraNavegacionApp(
                                destinoActual = destinoActual,
                                onNavegar = navegarDestino
                            )
                        }
                    }
                ) { padding ->
                    Row(
                        Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .consumeWindowInsets(padding)
                    ) {
                        if (dosPaneles && mostrarBarraInferior) {
                            RailNavegacionApp(
                                destinoActual = destinoActual,
                                onNavegar = navegarDestino
                            )
                            VerticalDivider()
                        }
                        Navegacion(
                            navController = navController,
                            deps = deps,
                            viewModel = viewModel,
                            ajustes = ajustes,
                            ajustesViewModel = ajustesViewModel,
                            dosPaneles = dosPaneles,
                            onAbrirAjustes = { mostrarAjustes = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (mostrarAjustes) {
            AjustesSheet(
                ajustes = ajustes,
                onModoTemaChange = ajustesViewModel::onModoTemaChange,
                onAltoContrasteChange = ajustesViewModel::onAltoContrasteChange,
                onVehiculoChange = ajustesViewModel::onVehiculoChange,
                onCerrar = { mostrarAjustes = false },
                onPrivacidadAnuncios = rememberPrivacidadAnuncios()
            )
        }
    }
}

@Composable
private fun BarraNavegacionApp(
    destinoActual: String,
    onNavegar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            modifier = Modifier.fillMaxWidth()
        ) {
            DestinoNav.entries.forEach { d ->
                NavigationBarItem(
                    selected = destinoActual == d.ruta,
                    onClick = { onNavegar(d.ruta) },
                    icon = { Icon(d.icono, contentDescription = d.etiqueta) },
                    label = { Text(d.etiqueta) }
                )
            }
        }
    }
}

@Composable
private fun RailNavegacionApp(
    destinoActual: String,
    onNavegar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        containerColor = Color.Transparent,
        modifier = modifier
    ) {
        DestinoNav.entries.forEach { d ->
            NavigationRailItem(
                selected = destinoActual == d.ruta,
                onClick = { onNavegar(d.ruta) },
                icon = { Icon(d.icono, contentDescription = d.etiqueta) },
                label = { Text(d.etiqueta) }
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun Navegacion(
    navController: NavHostController,
    deps: Dependencias,
    viewModel: GasolinerasViewModel,
    ajustes: Ajustes,
    ajustesViewModel: AjustesViewModel,
    dosPaneles: Boolean,
    onAbrirAjustes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val abrirFicha: (String) -> Unit = { id -> navController.navigate("$RUTA_DETALLE/$id") }
    val volver: () -> Unit = { navController.popBackStack() }
    val abrirHerramienta: (Herramienta) -> Unit = { h ->
        when (h) {
            Herramienta.RUTA -> navController.navigate("ruta/${state.filtros.combustible.name}")
            Herramienta.GLP -> navController.navigate(RUTA_GLP)
            Herramienta.REPOSTAJES -> navController.navigate(DestinoNav.COCHE.ruta)
            Herramienta.FAVORITAS -> navController.navigate(DestinoNav.FAVORITAS.ruta)
        }
    }

    SharedTransitionLayout(modifier = modifier) {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            NavHost(
                navController = navController,
                startDestination = DestinoNav.EXPLORAR.ruta
            ) {
                composable(DestinoNav.EXPLORAR.ruta) {
                    if (dosPaneles) {
                        DosPaneles(viewModel, deps, ajustes, ajustesViewModel, onAbrirAjustes, abrirHerramienta)
                    } else {
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            Lista(viewModel, deps, ajustes, ajustesViewModel, abrirFicha, onAbrirAjustes, abrirHerramienta)
                        }
                    }
                }
                composable(
                    route = "$RUTA_DETALLE/{id}",
                    enterTransition = { fadeIn(tween(150)) },
                    exitTransition = { fadeOut(tween(150)) }
                ) { entrada ->
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        DetalleScreen(
                            viewModel = viewModel,
                            historico = deps.historico,
                            gasolineraId = entrada.arguments?.getString("id").orEmpty(),
                            favoritas = deps.favoritas,
                            onBack = volver,
                            onGasolineraClick = abrirFicha
                        )
                    }
                }
                composable(RUTA_RUTA_PARAMETRIZADA) { entrada ->
                    val inicial = Combustible.entries.firstOrNull { it.name == entrada.arguments?.getString("combustible") }
                        ?: state.filtros.combustible
                    val rutaViewModel = viewModel { RutaViewModel(deps.repository, deps.rutas, inicial) }
                    RutaScreen(
                        viewModel = rutaViewModel,
                        ubicacion = state.ubicacion,
                        vehiculo = ajustes.vehiculo,
                        onGasolineraClick = abrirFicha,
                        onBack = volver
                    )
                }
                composable(DestinoNav.RUTA.ruta) {
                    val rutaViewModel = viewModel { RutaViewModel(deps.repository, deps.rutas, state.filtros.combustible) }
                    RutaScreen(
                        viewModel = rutaViewModel,
                        ubicacion = state.ubicacion,
                        vehiculo = ajustes.vehiculo,
                        onGasolineraClick = abrirFicha,
                        onBack = volver
                    )
                }
                composable(DestinoNav.COCHE.ruta) {
                    val repostajes by deps.repostajes.items.collectAsStateWithLifecycle()
                    MiCocheScreen(
                        vehiculo = ajustes.vehiculo,
                        repostajes = repostajes,
                        onEditarCoche = onAbrirAjustes,
                        onVerRepostajes = { navController.navigate(RUTA_REPOSTAJES) },
                        onVerGlp = { navController.navigate(RUTA_GLP) }
                    )
                }
                composable(RUTA_REPOSTAJES) {
                    RepostajesScreen(repositorio = deps.repostajes, vehiculo = ajustes.vehiculo, onBack = volver)
                }
                composable(DestinoNav.FAVORITAS.ruta) {
                    val favoritasViewModel = viewModel { FavoritasViewModel(deps.repository, deps.favoritas) }
                    FavoritasScreen(
                        viewModel = favoritasViewModel,
                        favoritas = deps.favoritas,
                        alertas = rememberControlAlertas(),
                        onGasolineraClick = abrirFicha,
                        onBack = volver
                    )
                }
                composable(RUTA_GLP) {
                    val glpViewModel = viewModel { GlpViewModel(deps.repository) }
                    val repostajes by deps.repostajes.items.collectAsStateWithLifecycle()
                    val ubicacionService = rememberUbicacionService()
                    GlpScreen(
                        viewModel = glpViewModel,
                        ubicacion = state.ubicacion,
                        vehiculo = ajustes.vehiculo,
                        repostajes = repostajes,
                        onPedirUbicacion = {
                            viewModel.onUbicacionSolicitada()
                            ubicacionService.solicitar(viewModel::onUbicacionResultado)
                        },
                        onEditarCoche = onAbrirAjustes,
                        onActivarBifuel = {
                            ajustesViewModel.onVehiculoChange(ajustes.vehiculo.copy(bifuelGlp = true))
                            onAbrirAjustes()
                        },
                        onPlanificarRuta = { navController.navigate("ruta/${Combustible.GLP.name}") },
                        onGasolineraClick = abrirFicha,
                        onBack = volver
                    )
                }
            }
        }
    }
}

/** Pantallas anchas: lista a la izquierda y la ficha seleccionada a la derecha. */
@Composable
private fun DosPaneles(
    viewModel: GasolinerasViewModel,
    deps: Dependencias,
    ajustes: Ajustes,
    ajustesViewModel: AjustesViewModel,
    onAbrirAjustes: () -> Unit,
    onHerramienta: (Herramienta) -> Unit
) {
    var seleccion by rememberSaveable { mutableStateOf<String?>(null) }
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(0.45f).fillMaxHeight()) {
            Lista(viewModel, deps, ajustes, ajustesViewModel, { seleccion = it }, onAbrirAjustes, onHerramienta)
        }
        VerticalDivider()
        Box(Modifier.weight(0.55f).fillMaxHeight()) {
            val id = seleccion
            if (id == null) {
                Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(
                        12.dp,
                        Alignment.CenterVertically
                    )
                ) {
                    Icon(Iconos.Surtidor, contentDescription = null, modifier = Modifier.size(48.dp))
                    Text(
                        "Elige una gasolinera de la lista para ver su ficha.",
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                // key: cada ficha empieza limpia (combustible destacado, scroll, historico).
                key(id) {
                    DetalleScreen(
                        viewModel = viewModel,
                        historico = deps.historico,
                        gasolineraId = id,
                        favoritas = deps.favoritas,
                        onBack = null,
                        onGasolineraClick = { seleccion = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun Lista(
    viewModel: GasolinerasViewModel,
    deps: Dependencias,
    ajustes: Ajustes,
    ajustesViewModel: AjustesViewModel,
    onGasolineraClick: (String) -> Unit,
    onAbrirAjustes: () -> Unit,
    onHerramienta: (Herramienta) -> Unit
) {
    GasolinerasScreen(
        viewModel = viewModel,
        ajustes = ajustes,
        historico = deps.historico,
        favoritas = deps.favoritas,
        onModoTemaChange = ajustesViewModel::onModoTemaChange,
        onAltoContrasteChange = ajustesViewModel::onAltoContrasteChange,
        onVehiculoChange = ajustesViewModel::onVehiculoChange,
        onGasolineraClick = onGasolineraClick,
        onAbrirAjustes = onAbrirAjustes,
        onHerramienta = onHerramienta,
        onPrivacidadAnuncios = rememberPrivacidadAnuncios()
    )
}
