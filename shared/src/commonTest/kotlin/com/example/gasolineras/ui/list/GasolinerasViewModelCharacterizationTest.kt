package com.example.gasolineras.ui.list

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import com.example.gasolineras.domain.model.PreferenciasBusqueda
import com.example.gasolineras.domain.model.perfilInicial
import com.example.gasolineras.domain.model.Vehiculo
import com.example.gasolineras.platform.UbicacionResultado
import com.example.gasolineras.testing.MainDispatcherHelper
import com.example.gasolineras.testing.SeededRepository
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Characterizes what GasolinerasViewModel does today (Phase 4 safety net): the tests freeze current behavior so the
 * later split of the ViewModel cannot change it unnoticed. Every station is open 24 h and the clock is fixed, so
 * nothing depends on the time of day.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GasolinerasViewModelCharacterizationTest {

    private val main = MainDispatcherHelper()
    private var seeded: SeededRepository? = null
    private val created = mutableListOf<GasolinerasViewModel>()

    @BeforeTest
    fun setUp() = main.setUp()

    @AfterTest
    fun tearDown() {
        // Nothing clears a ViewModel in a test: cancel its scope so it cannot touch the deleted cache afterwards.
        created.forEach { it.viewModelScope.cancel() }
        main.tearDown()
        seeded?.close()
    }

    // Madrid centre. B, C and F are 3, 8 and 2 km north; D is 40 km away (outside the default 10 km radius).
    private val madrid = UbicacionResultado.Ok(40.4168, -3.7038)
    private val noon = LocalDateTime(2026, 10, 19, 12, 0)

    private fun station(
        id: String,
        northKm: Double,
        price: Double,
        brand: String = "OTRAS",
        fuel: Combustible = Combustible.GASOLINA_95_E5
    ): Gasolinera = gasolineraDePrueba(
        id = id,
        rotulo = if (brand == "OTRAS") "ROTULO $id" else "$brand $id",
        marca = brand,
        horario = "L-D: 24H",
        latitud = 40.4168 + northKm / 111.0,
        longitud = -3.7038,
        precios = mapOf(fuel to price)
    )

    private val stations = listOf(
        station("A", northKm = 0.0, price = 1.90),
        station("B", northKm = 3.0, price = 1.70),
        station("C", northKm = 8.0, price = 1.50),
        station("D", northKm = 40.0, price = 1.40),
        station("E", northKm = 1.0, price = 1.60, fuel = Combustible.GASOLEO_A),
        station("F", northKm = 2.0, price = 1.75, brand = "REPSOL")
    )

    private fun TestScope.viewModel(data: List<Gasolinera> = stations): GasolinerasViewModel {
        val repo = SeededRepository(data).also { seeded = it }
        return GasolinerasViewModel(
            repository = repo.repository,
            calculo = StandardTestDispatcher(main.scheduler),
            ahoraInicial = noon
        ).also { created += it }
    }

    private suspend fun GasolinerasViewModel.settled(
        condition: (GasolinerasUiState) -> Boolean = { true }
    ): GasolinerasUiState = uiState.first { !it.cargando && !it.actualizando && it.fecha.isNotEmpty() && condition(it) }

    private fun GasolinerasUiState.ids(): List<String> = resultados.map { it.gasolinera.id }

    @Test
    fun `given a fresh cache when the location arrives then it lists the stations inside the default radius`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()

            vm.onUbicacionResultado(madrid)
            advanceUntilIdle()
            val state = vm.settled { it.resultados.isNotEmpty() }

            assertEquals(setOf("A", "B", "C", "F"), state.ids().toSet())
            assertEquals("19/10/2026 10:00:00", state.fecha)
            assertEquals(EstadoUbicacion.Disponible(40.4168, -3.7038), state.ubicacion)
            assertNull(state.error)
        }

    @Test
    fun `given the default best order when listing then the cheapest real cost comes first`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()

            vm.onUbicacionResultado(madrid)
            advanceUntilIdle()
            val state = vm.settled { it.resultados.isNotEmpty() }

            assertEquals(Orden.MEJOR, state.filtros.orden)
            assertTrue(state.resultados.all { it.costeReal != null })
            assertEquals(state.resultados.sortedBy { it.costeReal }.map { it.gasolinera.id }, state.ids())
            assertEquals(1, state.resultados.count { it.esReferencia })
        }

    @Test
    fun `given the price order when listing then stations are sorted by price ascending`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.onOrdenChange(Orden.PRECIO)

            vm.onUbicacionResultado(madrid)
            advanceUntilIdle()
            val state = vm.settled { it.resultados.isNotEmpty() }

            assertEquals(listOf("C", "B", "F", "A"), state.ids())
        }

    @Test
    fun `given the distance order when listing then stations are sorted by distance ascending`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.onOrdenChange(Orden.DISTANCIA)

            vm.onUbicacionResultado(madrid)
            advanceUntilIdle()
            val state = vm.settled { it.resultados.isNotEmpty() }

            assertEquals(listOf("A", "F", "B", "C"), state.ids())
            assertNotNull(state.resultados.first().distanciaKm)
        }

    @Test
    fun `given no radius limit when listing then far stations are included`() = runTest(main.testDispatcher) {
        val vm = viewModel()
        vm.onRadioChange(null)

        vm.onUbicacionResultado(madrid)
        advanceUntilIdle()
        val state = vm.settled { it.resultados.isNotEmpty() }

        assertEquals(setOf("A", "B", "C", "D", "F"), state.ids().toSet())
    }

    @Test
    fun `given another fuel when listing then only stations selling it appear`() = runTest(main.testDispatcher) {
        val vm = viewModel()
        vm.onCombustibleChange(Combustible.GASOLEO_A)

        vm.onUbicacionResultado(madrid)
        advanceUntilIdle()
        val state = vm.settled { it.resultados.isNotEmpty() }

        assertEquals(listOf("E"), state.ids())
        assertEquals(1.60, state.resultados.single().precio)
    }

    @Test
    fun `given a maximum price when listing then dearer stations are dropped and the filter counts as active`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.onPrecioMaxChange(1.72)

            vm.onUbicacionResultado(madrid)
            advanceUntilIdle()
            val state = vm.settled { it.resultados.isNotEmpty() }

            assertEquals(setOf("B", "C"), state.ids().toSet())
            assertEquals(1, state.filtrosActivos)
        }

    @Test
    fun `given a brand filter when listing then only that brand appears`() = runTest(main.testDispatcher) {
        val vm = viewModel()
        vm.onMarcaToggle("REPSOL")

        vm.onUbicacionResultado(madrid)
        advanceUntilIdle()
        val state = vm.settled { it.resultados.isNotEmpty() }

        assertEquals(listOf("F"), state.ids())
        assertTrue("REPSOL" in state.marcasDisponibles)
    }

    @Test
    fun `given a text search when the debounce passes then the radius is ignored and the whole country is searched`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.onUbicacionResultado(madrid)
            advanceUntilIdle()
            vm.settled { it.resultados.isNotEmpty() }

            vm.onBusquedaChange("rotulo d")
            advanceUntilIdle()
            val state = vm.settled { it.filtros.busqueda == "rotulo d" && it.ambito == "toda España" }

            assertEquals(listOf("D"), state.ids())
            assertEquals("toda España", state.ambito)
        }

    @Test
    fun `given the location is still unknown when waiting then nothing is loaded yet`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()

            advanceUntilIdle()
            val state = vm.uiState.value

            assertTrue(state.cargando)
            assertTrue(state.resultados.isEmpty())
            assertEquals(EstadoUbicacion.Desconocida, state.ubicacion)
        }

    @Test
    fun `given the location is denied when listing then the whole country loads sorted by price without distances`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.onOrdenChange(Orden.DISTANCIA)

            vm.onUbicacionResultado(UbicacionResultado.PermisoDenegado)
            advanceUntilIdle()
            val state = vm.settled { it.resultados.isNotEmpty() }

            assertEquals(EstadoUbicacion.Denegada, state.ubicacion)
            assertEquals("toda España", state.ambito)
            assertEquals(listOf("D", "C", "B", "F", "A"), state.ids())
            assertTrue(state.resultados.all { it.distanciaKm == null })
        }

    @Test
    fun `given active filters when clearing them then fuel and order stay and the rest resets`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.onUbicacionResultado(UbicacionResultado.PermisoDenegado)
            vm.onCombustibleChange(Combustible.GASOLINA_95_E10)
            vm.onOrdenChange(Orden.PRECIO)
            vm.onPrecioMaxChange(1.0)
            vm.onSolo24hChange(true)
            vm.onMarcaToggle("REPSOL")
            vm.onBusquedaChange("algo")

            vm.limpiarFiltros()
            advanceUntilIdle()
            val state = vm.settled()

            assertEquals(Combustible.GASOLINA_95_E10, state.filtros.combustible)
            assertEquals(Orden.PRECIO, state.filtros.orden)
            assertNull(state.filtros.precioMax)
            assertEquals(false, state.filtros.solo24h)
            assertEquals(emptySet(), state.filtros.marcas)
            assertEquals("", state.filtros.busqueda)
            assertEquals(Vehiculo(), state.filtros.vehiculo)
        }

    @Test
    fun `given loaded data when asking for a station id then it is found and unknown ids are not`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.onUbicacionResultado(madrid)
            advanceUntilIdle()
            vm.settled { it.resultados.isNotEmpty() }

            assertEquals("B", vm.gasolineraPorId("B")?.id)
            assertNull(vm.gasolineraPorId("no-such-id"))
        }

    @Test
    fun `given fewer than three samples in a province when asking for the average then there is none`() =
        runTest(main.testDispatcher) {
            val vm = viewModel(stations.take(2))
            vm.onUbicacionResultado(madrid)
            advanceUntilIdle()
            vm.settled { it.resultados.isNotEmpty() }

            assertNull(vm.mediaProvincia("MADRID", Combustible.GASOLINA_95_E5))
        }

    @Test
    fun `given three samples in a province when asking for the average then it is their mean`() =
        runTest(main.testDispatcher) {
            val vm = viewModel(stations.take(3))
            vm.onUbicacionResultado(madrid)
            advanceUntilIdle()
            vm.settled { it.resultados.isNotEmpty() }

            val media = assertNotNull(vm.mediaProvincia("MADRID", Combustible.GASOLINA_95_E5))
            assertEquals(3, media.muestras)
            assertEquals((1.90 + 1.70 + 1.50) / 3, media.media, 1e-9)
        }

    private val profile = perfilInicial(Vehiculo(), "p1").let {
        it.copy(busqueda = PreferenciasBusqueda(Combustible.GASOLEO_A, Orden.PRECIO, radioKm = 25, marcas = setOf("REPSOL")))
    }

    @Test
    fun `given the first profile sync when applying it then filters come from the profile and the reset counter rises`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()

            vm.sincronizarPerfil(profile)
            val state = vm.uiState.first { it.filtros.combustible == Combustible.GASOLEO_A }

            assertEquals(Orden.PRECIO, state.filtros.orden)
            assertEquals(25, state.filtros.radioKm)
            assertEquals(setOf("REPSOL"), state.filtros.marcas)
            assertEquals(1, vm.reseteos.value)
        }

    @Test
    fun `given an applied profile when only its vehicle changes then the exploration is kept`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.sincronizarPerfil(profile)
            vm.onBusquedaChange("centro")
            vm.uiState.first { it.filtros.busqueda == "centro" }
            val withOtherTank = profile.copy(vehiculo = Vehiculo(litrosDeposito = 30))

            vm.sincronizarPerfil(withOtherTank)
            val state = vm.uiState.first { it.filtros.vehiculo.litrosDeposito == 30 }

            assertEquals("centro", state.filtros.busqueda)
            assertEquals(1, vm.reseteos.value)
        }

    @Test
    fun `given an applied profile when another profile arrives then the exploration resets and the counter rises`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.sincronizarPerfil(profile)
            vm.onBusquedaChange("centro")
            vm.uiState.first { it.filtros.busqueda == "centro" }
            val other = perfilInicial(Vehiculo(), "p2")

            vm.sincronizarPerfil(other)
            val state = vm.uiState.first { it.filtros.busqueda.isEmpty() && it.filtros.combustible == other.busqueda.combustible }

            assertEquals(2, vm.reseteos.value)
            assertEquals(other.busqueda.orden, state.filtros.orden)
        }
}
