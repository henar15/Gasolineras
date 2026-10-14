package com.example.gasolineras

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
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
import com.example.gasolineras.ui.theme.TemaGasolineras
import kotlin.time.Clock

private const val RUTA_PRINCIPAL = "principal"
private const val RUTA_DETALLE = "detalle"
private const val RUTA_RUTA = "ruta"
private const val RUTA_GLP = "glp"
private const val RUTA_REPOSTAJES = "repostajes"
private const val RUTA_FAVORITAS = "favoritas"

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
        LaunchedEffect(peticionFavoritas) {
            if (peticionFavoritas > 0) navController.navigate(RUTA_FAVORITAS) { launchSingleTop = true }
        }

        // Surface raiz: fija onSurface como color de contenido (sin el, el texto suelto sale negro en oscuro).
        Surface(color = MaterialTheme.colorScheme.surface) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val dosPaneles = maxWidth >= ANCHO_DOS_PANELES ||
                    (maxWidth >= ANCHO_DOS_PANELES_HORIZONTAL && maxWidth > maxHeight)
                Navegacion(navController, deps, viewModel, ajustes, ajustesViewModel, dosPaneles)
            }
        }
    }
}

@Composable
private fun Navegacion(
    navController: NavHostController,
    deps: Dependencias,
    viewModel: GasolinerasViewModel,
    ajustes: Ajustes,
    ajustesViewModel: AjustesViewModel,
    dosPaneles: Boolean
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val abrirFicha: (String) -> Unit = { id -> navController.navigate("$RUTA_DETALLE/$id") }
    val volver: () -> Unit = { navController.popBackStack() }
    val abrirHerramienta: (Herramienta) -> Unit = { h ->
        navController.navigate(
            when (h) {
                Herramienta.RUTA -> "$RUTA_RUTA/${state.filtros.combustible.name}"
                Herramienta.GLP -> RUTA_GLP
                Herramienta.REPOSTAJES -> RUTA_REPOSTAJES
                Herramienta.FAVORITAS -> RUTA_FAVORITAS
            }
        )
    }

    NavHost(navController = navController, startDestination = RUTA_PRINCIPAL) {
        composable(RUTA_PRINCIPAL) {
            if (dosPaneles) {
                DosPaneles(viewModel, deps, ajustes, ajustesViewModel, abrirHerramienta)
            } else {
                Lista(viewModel, ajustes, ajustesViewModel, abrirFicha, abrirHerramienta)
            }
        }
        composable("$RUTA_DETALLE/{id}") { entrada ->
            DetalleScreen(
                viewModel = viewModel,
                historico = deps.historico,
                gasolineraId = entrada.arguments?.getString("id").orEmpty(),
                favoritas = deps.favoritas,
                onBack = volver,
                onGasolineraClick = abrirFicha
            )
        }
        composable("$RUTA_RUTA/{combustible}") { entrada ->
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
        composable(RUTA_GLP) {
            val glpViewModel = viewModel { GlpViewModel(deps.repository) }
            val repostajes by deps.repostajes.items.collectAsStateWithLifecycle()
            val ubicacionService = rememberUbicacionService()
            var mostrarAjustes by rememberSaveable { mutableStateOf(false) }
            GlpScreen(
                viewModel = glpViewModel,
                ubicacion = state.ubicacion,
                vehiculo = ajustes.vehiculo,
                repostajes = repostajes,
                onPedirUbicacion = {
                    viewModel.onUbicacionSolicitada()
                    ubicacionService.solicitar(viewModel::onUbicacionResultado)
                },
                onEditarCoche = { mostrarAjustes = true },
                onActivarBifuel = {
                    ajustesViewModel.onVehiculoChange(ajustes.vehiculo.copy(bifuelGlp = true))
                    mostrarAjustes = true
                },
                onPlanificarRuta = { navController.navigate("$RUTA_RUTA/${Combustible.GLP.name}") },
                onGasolineraClick = abrirFicha,
                onBack = volver
            )
            if (mostrarAjustes) {
                AjustesSheet(
                    ajustes = ajustes,
                    onModoTemaChange = ajustesViewModel::onModoTemaChange,
                    onAltoContrasteChange = ajustesViewModel::onAltoContrasteChange,
                    onVehiculoChange = ajustesViewModel::onVehiculoChange,
                    onCerrar = { mostrarAjustes = false }
                )
            }
        }
        composable(RUTA_REPOSTAJES) {
            RepostajesScreen(repositorio = deps.repostajes, vehiculo = ajustes.vehiculo, onBack = volver)
        }
        composable(RUTA_FAVORITAS) {
            val favoritasViewModel = viewModel { FavoritasViewModel(deps.repository, deps.favoritas) }
            FavoritasScreen(
                viewModel = favoritasViewModel,
                favoritas = deps.favoritas,
                alertas = rememberControlAlertas(),
                onGasolineraClick = abrirFicha,
                onBack = volver
            )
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
    onHerramienta: (Herramienta) -> Unit
) {
    var seleccion by rememberSaveable { mutableStateOf<String?>(null) }
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(0.45f).fillMaxHeight()) {
            Lista(viewModel, ajustes, ajustesViewModel, { seleccion = it }, onHerramienta)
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
    ajustes: Ajustes,
    ajustesViewModel: AjustesViewModel,
    onGasolineraClick: (String) -> Unit,
    onHerramienta: (Herramienta) -> Unit
) {
    GasolinerasScreen(
        viewModel = viewModel,
        ajustes = ajustes,
        onModoTemaChange = ajustesViewModel::onModoTemaChange,
        onAltoContrasteChange = ajustesViewModel::onAltoContrasteChange,
        onVehiculoChange = ajustesViewModel::onVehiculoChange,
        onGasolineraClick = onGasolineraClick,
        onHerramienta = onHerramienta,
        onPrivacidadAnuncios = rememberPrivacidadAnuncios()
    )
}
