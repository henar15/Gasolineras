package com.example.gasolineras

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.gasolineras.data.remote.GasolineraApi
import com.example.gasolineras.data.remote.createHttpClient
import com.example.gasolineras.data.repository.GasolineraRepository
import com.example.gasolineras.ui.detail.DetalleScreen
import com.example.gasolineras.ui.list.GasolinerasScreen
import com.example.gasolineras.ui.list.GasolinerasViewModel

private const val RUTA_LISTA = "lista"
private const val RUTA_DETALLE = "detalle"

@Composable
fun App() {
    MaterialTheme {
        // DI manual: suficiente para esta app. Si crece, valorar Koin.
        val repository = remember {
            GasolineraRepository(GasolineraApi(createHttpClient()))
        }
        // Un unico ViewModel compartido por lista y detalle (mismos datos, filtros y ubicacion).
        val viewModel = viewModel { GasolinerasViewModel(repository) }
        val navController = rememberNavController()

        NavHost(navController = navController, startDestination = RUTA_LISTA) {
            composable(RUTA_LISTA) {
                GasolinerasScreen(
                    viewModel = viewModel,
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
