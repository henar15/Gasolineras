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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.example.gasolineras.data.local.Ajustes
import com.example.gasolineras.data.local.AjustesRepositorio
import com.example.gasolineras.data.local.CacheEstaciones
import com.example.gasolineras.data.local.FavoritasRepositorio
import com.example.gasolineras.data.local.PerfilesRepositorio
import com.example.gasolineras.data.local.RepostajesRepositorio
import com.example.gasolineras.data.remote.GasolineraApi
import com.example.gasolineras.data.remote.RutasApi
import com.example.gasolineras.data.remote.createHttpClient
import com.example.gasolineras.data.repository.GasolineraRepository
import com.example.gasolineras.data.repository.HistoricoRepository
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.PerfilCoche
import com.example.gasolineras.domain.model.Vehiculo
import com.example.gasolineras.domain.model.debeVolverAlPerfil
import com.example.gasolineras.platform.rememberControlAlertas
import com.example.gasolineras.platform.rememberPrivacidadAnuncios
import com.example.gasolineras.platform.rememberUbicacionService
import com.example.gasolineras.ui.ajustes.AjustesSheet
import com.example.gasolineras.ui.ajustes.AjustesViewModel
import com.example.gasolineras.ui.coche.MiCocheScreen
import com.example.gasolineras.ui.componentes.rememberMinutoActual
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
import com.example.gasolineras.ui.perfil.EditorPerfilScreen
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
private const val RUTA_PERFIL_NUEVO = "perfil/nuevo"
private const val RUTA_PERFIL = "perfil/{id}?bifuel={bifuel}"
/** A partir de este ancho caben lista y detalle a la vez (tablet, plegable abierto, horizontal). */
private val ANCHO_DOS_PANELES = 840.dp
private val ANCHO_DOS_PANELES_HORIZONTAL = 600.dp

/**
 * Dependencias compartidas por todas las pantallas (DI manual: suficiente para esta app).
 * @param cocheHeredado el coche que había en Ajustes: solo se usa para migrarlo al primer perfil.
 */
private class Dependencias(cacheDir: String, ajustesDir: String, cocheHeredado: Vehiculo) {
    private val http = createHttpClient()
    val repository = GasolineraRepository(
        api = GasolineraApi(http),
        cache = CacheEstaciones(cacheDir, ahoraMs = { Clock.System.now().toEpochMilliseconds() })
    )
    val historico = HistoricoRepository(GasolineraApi(http))
    val rutas = RutasApi(http)
    val favoritas = FavoritasRepositorio(ajustesDir)
    val repostajes = RepostajesRepositorio(ajustesDir)
    val perfiles = PerfilesRepositorio(ajustesDir, cocheHeredado)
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
        // Ajustes ya se leyo de forma sincrona: su coche (legado) se pasa sin volver a leer el fichero.
        val deps = remember { Dependencias(cacheDir, ajustesDir, ajustesViewModel.ajustes.value.vehiculo) }
        // Un unico ViewModel compartido por lista y detalle (mismos datos, filtros y ubicacion).
        val viewModel = viewModel { GasolinerasViewModel(deps.repository, deps.rutas::buscarLugares) }
        val perfiles by deps.perfiles.perfiles.collectAsStateWithLifecycle()
        val perfilActivo = perfiles.activo
        // Un solo efecto: el ViewModel recuerda el ultimo perfil aplicado y decide. Arrancar o cambiar de
        // perfil (o de preferencias) lo aplica entero; editar solo el coche no toca los filtros; y rotar
        // (el efecto se relanza con el mismo perfil) no hace nada. Va antes de peticionMasBarata para que
        // el acceso directo gane al arrancar.
        LaunchedEffect(perfilActivo) { viewModel.sincronizarPerfil(perfilActivo) }

        // Orden Mejor: los repostajes dan los litros tipicos y el minuto decide que estaciones estan cerradas.
        val repostajesRegistrados by deps.repostajes.items.collectAsStateWithLifecycle()
        LaunchedEffect(repostajesRegistrados) { viewModel.onRepostajes(repostajesRegistrados) }
        val minuto = rememberMinutoActual()
        LaunchedEffect(minuto) { viewModel.onMinuto(minuto) }

        // Vuelta al perfil: tras UMBRAL_VUELTA_PERFIL_MS o mas fuera, Explorar regresa al perfil activo.
        // Aqui (fuera del NavHost) el ciclo de vida es el de la actividad, no el de cada destino.
        // La pantalla se entera por viewModel.reseteos y cierra ficha y selección.
        var salidaMs by rememberSaveable { mutableStateOf<Long?>(null) }
        LifecycleEventEffect(Lifecycle.Event.ON_STOP) { salidaMs = Clock.System.now().toEpochMilliseconds() }
        LifecycleEventEffect(Lifecycle.Event.ON_START) {
            if (debeVolverAlPerfil(salidaMs, Clock.System.now().toEpochMilliseconds())) {
                viewModel.aplicarPerfil(deps.perfiles.perfiles.value.activo)
            }
            salidaMs = null
        }

        LaunchedEffect(peticionMasBarata) {
            if (peticionMasBarata > 0) viewModel.onOrdenChange(Orden.PRECIO)
        }

        val state by viewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(state.resultados, state.filtros.combustible) {
            if (!state.cargando) onResultados(state)
        }

        val navController = rememberNavController()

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

        // Surface raiz: fija onSurface como color de contenido (sin el, el texto suelto sale negro en oscuro).
        Surface(color = MaterialTheme.colorScheme.surface) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val dosPaneles = maxWidth >= ANCHO_DOS_PANELES ||
                    (maxWidth >= ANCHO_DOS_PANELES_HORIZONTAL && maxWidth > maxHeight)
                Navegacion(
                    navController = navController,
                    deps = deps,
                    viewModel = viewModel,
                    ajustes = ajustes,
                    perfilActivo = perfilActivo,
                    ajustesViewModel = ajustesViewModel,
                    dosPaneles = dosPaneles,
                    onAbrirAjustes = { mostrarAjustes = true },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (mostrarAjustes) {
            AjustesSheet(
                ajustes = ajustes,
                onModoTemaChange = ajustesViewModel::onModoTemaChange,
                onAltoContrasteChange = ajustesViewModel::onAltoContrasteChange,
                onCerrar = { mostrarAjustes = false },
                onPrivacidadAnuncios = rememberPrivacidadAnuncios()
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
    perfilActivo: PerfilCoche,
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

    /** null = coche nuevo. */
    val editarPerfil: (String?) -> Unit = { id ->
        navController.navigate(if (id == null) RUTA_PERFIL_NUEVO else "perfil/$id") { launchSingleTop = true }
    }

    SharedTransitionLayout(modifier = modifier) {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            NavHost(
                navController = navController,
                startDestination = DestinoNav.EXPLORAR.ruta
            ) {
                composable(DestinoNav.EXPLORAR.ruta) {
                    if (dosPaneles) {
                        DosPaneles(viewModel, deps, ajustes, ajustesViewModel, onAbrirAjustes, abrirHerramienta, editarPerfil)
                    } else {
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            Lista(viewModel, deps, ajustes, ajustesViewModel, abrirFicha, onAbrirAjustes, abrirHerramienta, fichaEnSheet = true, onEditarPerfil = editarPerfil)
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
                            gasolineraId = entrada.arguments?.read { getStringOrNull("id") }.orEmpty(),
                            favoritas = deps.favoritas,
                            onBack = volver,
                            onGasolineraClick = abrirFicha
                        )
                    }
                }
                composable(RUTA_RUTA_PARAMETRIZADA) { entrada ->
                    val inicial = Combustible.entries.firstOrNull { it.name == entrada.arguments?.read { getStringOrNull("combustible") } }
                        ?: state.filtros.combustible
                    val rutaViewModel = viewModel { RutaViewModel(deps.repository, deps.rutas, inicial) }
                    RutaScreen(
                        viewModel = rutaViewModel,
                        ubicacion = state.ubicacion,
                        vehiculo = perfilActivo.vehiculo,
                        onGasolineraClick = abrirFicha,
                        onBack = volver
                    )
                }
                composable(DestinoNav.RUTA.ruta) {
                    val rutaViewModel = viewModel { RutaViewModel(deps.repository, deps.rutas, state.filtros.combustible) }
                    RutaScreen(
                        viewModel = rutaViewModel,
                        ubicacion = state.ubicacion,
                        vehiculo = perfilActivo.vehiculo,
                        onGasolineraClick = abrirFicha,
                        onBack = volver
                    )
                }
                composable(DestinoNav.COCHE.ruta) {
                    val repostajes by deps.repostajes.items.collectAsStateWithLifecycle()
                    val perfiles by deps.perfiles.perfiles.collectAsStateWithLifecycle()
                    MiCocheScreen(
                        perfiles = perfiles,
                        repostajes = repostajes,
                        onActivar = deps.perfiles::activar,
                        onEditar = editarPerfil,
                        onVerRepostajes = { navController.navigate(RUTA_REPOSTAJES) },
                        onVerGlp = { navController.navigate(RUTA_GLP) },
                        onBack = volver
                    )
                }
                composable(RUTA_PERFIL_NUEVO) {
                    EditorPerfilScreen(
                        perfil = null,
                        puedeBorrar = false,
                        onGuardar = { deps.perfiles.activar(deps.perfiles.crear(it.nombre, it.tipo, it.vehiculo, it.busqueda)) },
                        onBorrar = {},
                        onBack = volver
                    )
                }
                composable(
                    RUTA_PERFIL,
                    arguments = listOf(navArgument("bifuel") { type = NavType.BoolType; defaultValue = false })
                ) { entrada ->
                    val id = entrada.arguments?.read { getStringOrNull("id") }.orEmpty()
                    val activarBifuel = entrada.arguments?.read { getBooleanOrNull("bifuel") } ?: false
                    val perfiles by deps.perfiles.perfiles.collectAsStateWithLifecycle()
                    // Se fija al entrar: al borrarlo, la pantalla sigue pintando el suyo mientras sale.
                    val perfil = remember(id) { deps.perfiles.perfiles.value.lista.firstOrNull { it.id == id } }
                    if (perfil == null) {
                        LaunchedEffect(Unit) { navController.popBackStack() }
                    } else {
                        EditorPerfilScreen(
                            perfil = perfil,
                            bifuelInicial = activarBifuel,
                            puedeBorrar = perfiles.lista.size > 1,
                            onGuardar = deps.perfiles::actualizar,
                            onBorrar = {
                                deps.perfiles.borrar(id)
                                navController.popBackStack()
                            },
                            onBack = volver
                        )
                    }
                }
                composable(RUTA_REPOSTAJES) {
                    RepostajesScreen(repositorio = deps.repostajes, vehiculo = perfilActivo.vehiculo, onBack = volver)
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
                        vehiculo = perfilActivo.vehiculo,
                        repostajes = repostajes,
                        onPedirUbicacion = {
                            viewModel.onUbicacionSolicitada()
                            ubicacionService.solicitar(viewModel::onUbicacionResultado)
                        },
                        onEditarCoche = { editarPerfil(perfilActivo.id) },
                        // No se guarda nada: el editor nace con el bifuel como cambio pendiente.
                        onActivarBifuel = {
                            navController.navigate("perfil/${perfilActivo.id}?bifuel=true") { launchSingleTop = true }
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
    onHerramienta: (Herramienta) -> Unit,
    onEditarPerfil: (String?) -> Unit
) {
    var seleccion by rememberSaveable { mutableStateOf<String?>(null) }
    // Igual que en GasolinerasScreen: cada perfil aplicado de verdad cierra la ficha del panel derecho.
    val reseteos by viewModel.reseteos.collectAsStateWithLifecycle()
    var reseteoAtendido by rememberSaveable { mutableIntStateOf(reseteos) }
    LaunchedEffect(reseteos) {
        if (reseteos != reseteoAtendido) {
            reseteoAtendido = reseteos
            seleccion = null
        }
    }
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(0.45f).fillMaxHeight()) {
            Lista(viewModel, deps, ajustes, ajustesViewModel, { seleccion = it }, onAbrirAjustes, onHerramienta, fichaEnSheet = false, onEditarPerfil = onEditarPerfil)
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

/** @param onGasolineraClick solo se usa con [fichaEnSheet] = false (dos paneles); en móvil la ficha va en el sheet. */
@Composable
private fun Lista(
    viewModel: GasolinerasViewModel,
    deps: Dependencias,
    ajustes: Ajustes,
    ajustesViewModel: AjustesViewModel,
    onGasolineraClick: (String) -> Unit,
    onAbrirAjustes: () -> Unit,
    onHerramienta: (Herramienta) -> Unit,
    fichaEnSheet: Boolean,
    onEditarPerfil: (String?) -> Unit
) {
    val perfiles by deps.perfiles.perfiles.collectAsStateWithLifecycle()
    GasolinerasScreen(
        fichaEnSheet = fichaEnSheet,
        viewModel = viewModel,
        ajustes = ajustes,
        historico = deps.historico,
        favoritas = deps.favoritas,
        onModoTemaChange = ajustesViewModel::onModoTemaChange,
        onAltoContrasteChange = ajustesViewModel::onAltoContrasteChange,
        onGasolineraClick = onGasolineraClick,
        onAbrirAjustes = onAbrirAjustes,
        onHerramienta = onHerramienta,
        onPrivacidadAnuncios = rememberPrivacidadAnuncios(),
        perfiles = perfiles,
        onActivarPerfil = deps.perfiles::activar,
        onGuardarEnPerfil = { id, busqueda ->
            deps.perfiles.perfiles.value.lista.firstOrNull { it.id == id }?.let { perfil ->
                deps.perfiles.actualizar(perfil.copy(busqueda = busqueda))
                deps.perfiles.activar(id)
            }
        },
        onGuardarComoNuevo = { nombre, tipo, busqueda ->
            val vehiculo = deps.perfiles.perfiles.value.activo.vehiculo
            deps.perfiles.activar(deps.perfiles.crear(nombre, tipo, vehiculo, busqueda))
        },
        onEditarPerfil = onEditarPerfil
    )
}
