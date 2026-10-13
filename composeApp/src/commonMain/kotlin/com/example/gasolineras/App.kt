package com.example.gasolineras

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.gasolineras.data.local.AjustesRepositorio
import com.example.gasolineras.data.local.CacheEstaciones
import com.example.gasolineras.data.remote.GasolineraApi
import com.example.gasolineras.data.remote.createHttpClient
import com.example.gasolineras.data.repository.GasolineraRepository
import com.example.gasolineras.ui.ajustes.AjustesViewModel
import com.example.gasolineras.ui.detail.DetalleScreen
import com.example.gasolineras.ui.list.GasolinerasScreen
import com.example.gasolineras.ui.list.GasolinerasViewModel
import com.example.gasolineras.ui.theme.TemaGasolineras
import kotlin.time.Clock

private const val RUTA_LISTA = "lista"
private const val RUTA_DETALLE = "detalle"

/**
 * @param cacheDir datos descartables (precios descargados).
 * @param ajustesDir datos del usuario que deben sobrevivir a "borrar cache" (tema elegido).
 */
@Composable
fun App(cacheDir: String, ajustesDir: String) {
    val ajustesViewModel = viewModel { AjustesViewModel(AjustesRepositorio(ajustesDir)) }
    val ajustes by ajustesViewModel.ajustes.collectAsStateWithLifecycle()

    TemaGasolineras(modo = ajustes.modoTema, altoContraste = ajustes.altoContraste) {
        // DI manual: suficiente para esta app. Si crece, valorar Koin.
        val repository = remember {
            GasolineraRepository(
                api = GasolineraApi(createHttpClient()),
                cache = CacheEstaciones(cacheDir, ahoraMs = { Clock.System.now().toEpochMilliseconds() })
            )
        }
        // Un unico ViewModel compartido por lista y detalle (mismos datos, filtros y ubicacion).
        val viewModel = viewModel { GasolinerasViewModel(repository) }
        // El coche vive en Ajustes; la lista lo necesita para el orden "Equilibrada".
        LaunchedEffect(ajustes.vehiculo) { viewModel.onVehiculoChange(ajustes.vehiculo) }
        val navController = rememberNavController()

        // Surface raiz: fija onSurface como color de contenido (sin el, el texto suelto sale negro en oscuro).
        Surface(color = MaterialTheme.colorScheme.surface) {
            NavHost(navController = navController, startDestination = RUTA_LISTA) {
                composable(RUTA_LISTA) {
                    GasolinerasScreen(
                        viewModel = viewModel,
                        ajustes = ajustes,
                        onModoTemaChange = ajustesViewModel::onModoTemaChange,
                        onAltoContrasteChange = ajustesViewModel::onAltoContrasteChange,
                        onVehiculoChange = ajustesViewModel::onVehiculoChange,
                        onGasolineraClick = { id -> navController.navigate("$RUTA_DETALLE/$id") }
                    )
                }
                composable("$RUTA_DETALLE/{id}") { entrada ->
                    val id = entrada.arguments?.getString("id").orEmpty()
                    DetalleScreen(
                        viewModel = viewModel,
                        gasolineraId = id,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
