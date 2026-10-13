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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.gasolineras.data.local.Ajustes
import com.example.gasolineras.data.local.AjustesRepositorio
import com.example.gasolineras.data.local.CacheEstaciones
import com.example.gasolineras.data.remote.GasolineraApi
import com.example.gasolineras.data.remote.createHttpClient
import com.example.gasolineras.data.repository.GasolineraRepository
import com.example.gasolineras.data.repository.HistoricoRepository
import com.example.gasolineras.ui.ajustes.AjustesViewModel
import com.example.gasolineras.ui.detail.DetalleScreen
import com.example.gasolineras.ui.list.GasolinerasScreen
import com.example.gasolineras.ui.list.GasolinerasUiState
import com.example.gasolineras.ui.list.GasolinerasViewModel
import com.example.gasolineras.ui.list.Orden
import com.example.gasolineras.ui.theme.Iconos
import com.example.gasolineras.ui.theme.TemaGasolineras
import kotlin.time.Clock

private const val RUTA_LISTA = "lista"
private const val RUTA_DETALLE = "detalle"

/** A partir de este ancho caben lista y detalle a la vez (tablet, plegable abierto, horizontal). */
private val ANCHO_DOS_PANELES = 840.dp
private val ANCHO_DOS_PANELES_HORIZONTAL = 600.dp

/**
 * @param cacheDir datos descartables (precios descargados).
 * @param ajustesDir datos del usuario que deben sobrevivir a "borrar cache" (tema elegido).
 * @param peticionMasBarata cada incremento (acceso directo "Mas barata") ordena la lista por precio.
 * @param onResultados se llama cada vez que cambia la lista calculada (Android: actualiza el widget).
 */
@Composable
fun App(
    cacheDir: String,
    ajustesDir: String,
    peticionMasBarata: Int = 0,
    onResultados: (GasolinerasUiState) -> Unit = {}
) {
    val ajustesViewModel = viewModel { AjustesViewModel(AjustesRepositorio(ajustesDir)) }
    val ajustes by ajustesViewModel.ajustes.collectAsStateWithLifecycle()

    TemaGasolineras(modo = ajustes.modoTema, altoContraste = ajustes.altoContraste) {
        // DI manual: suficiente para esta app. Si crece, valorar Koin.
        val api = remember { GasolineraApi(createHttpClient()) }
        val repository = remember {
            GasolineraRepository(
                api = api,
                cache = CacheEstaciones(cacheDir, ahoraMs = { Clock.System.now().toEpochMilliseconds() })
            )
        }
        val historico = remember { HistoricoRepository(api) }
        // Un unico ViewModel compartido por lista y detalle (mismos datos, filtros y ubicacion).
        val viewModel = viewModel { GasolinerasViewModel(repository) }
        // El coche vive en Ajustes; la lista lo necesita para el orden "Equilibrada".
        LaunchedEffect(ajustes.vehiculo) { viewModel.onVehiculoChange(ajustes.vehiculo) }

        LaunchedEffect(peticionMasBarata) {
            if (peticionMasBarata > 0) viewModel.onOrdenChange(Orden.PRECIO)
        }

        val state by viewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(state.resultados, state.filtros.combustible) {
            if (!state.cargando) onResultados(state)
        }

        // Surface raiz: fija onSurface como color de contenido (sin el, el texto suelto sale negro en oscuro).
        Surface(color = MaterialTheme.colorScheme.surface) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val dosPaneles = maxWidth >= ANCHO_DOS_PANELES ||
                    (maxWidth >= ANCHO_DOS_PANELES_HORIZONTAL && maxWidth > maxHeight)
                if (dosPaneles) {
                    DosPaneles(viewModel, historico, ajustes, ajustesViewModel)
                } else {
                    UnPanel(viewModel, historico, ajustes, ajustesViewModel)
                }
            }
        }
    }
}

/** Movil en vertical: lista y detalle son pantallas distintas con navegacion. */
@Composable
private fun UnPanel(
    viewModel: GasolinerasViewModel,
    historico: HistoricoRepository,
    ajustes: Ajustes,
    ajustesViewModel: AjustesViewModel
) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = RUTA_LISTA) {
        composable(RUTA_LISTA) {
            Lista(viewModel, ajustes, ajustesViewModel) { id -> navController.navigate("$RUTA_DETALLE/$id") }
        }
        composable("$RUTA_DETALLE/{id}") { entrada ->
            DetalleScreen(
                viewModel = viewModel,
                historico = historico,
                gasolineraId = entrada.arguments?.getString("id").orEmpty(),
                onBack = { navController.popBackStack() },
                onGasolineraClick = { id -> navController.navigate("$RUTA_DETALLE/$id") }
            )
        }
    }
}

/** Pantallas anchas: lista a la izquierda y la ficha seleccionada a la derecha. */
@Composable
private fun DosPaneles(
    viewModel: GasolinerasViewModel,
    historico: HistoricoRepository,
    ajustes: Ajustes,
    ajustesViewModel: AjustesViewModel
) {
    var seleccion by rememberSaveable { mutableStateOf<String?>(null) }
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(0.45f).fillMaxHeight()) {
            Lista(viewModel, ajustes, ajustesViewModel) { seleccion = it }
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
                        historico = historico,
                        gasolineraId = id,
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
    onGasolineraClick: (String) -> Unit
) {
    GasolinerasScreen(
        viewModel = viewModel,
        ajustes = ajustes,
        onModoTemaChange = ajustesViewModel::onModoTemaChange,
        onAltoContrasteChange = ajustesViewModel::onAltoContrasteChange,
        onVehiculoChange = ajustesViewModel::onVehiculoChange,
        onGasolineraClick = onGasolineraClick
    )
}
