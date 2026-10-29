package com.example.gasolineras.features.explore.ui

import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.data.ExplorationRepositoryImpl
import com.example.gasolineras.core.data.LocationRepositoryImpl
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.initialProfile
import com.example.gasolineras.core.theme.components.SheetAnchor
import com.example.gasolineras.features.explore.domain.StationSelection
import com.example.gasolineras.testing.FakeClock
import com.example.gasolineras.testing.FakeProfilesRepository
import com.example.gasolineras.testing.FakeRefuelsRepository
import com.example.gasolineras.testing.FakeRoutePlanner
import com.example.gasolineras.testing.FakeStationRepository
import com.example.gasolineras.testing.MainDispatcherHelper
import com.example.gasolineras.testing.keepHot
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * One selection, two ways to paint it (R1b): what rotating between the phone layout (detail in the sheet) and two
 * panes (detail in the right pane) shows, and what "back" unwinds in each. [PHONE] and [TWO_PANES] are the
 * `detailInSheet` the navigation layer passes down.
 */
class ExploreSelectionViewTest {

    private val main = MainDispatcherHelper()
    private val created = mutableListOf<ExploreViewModel>()
    private val profiles = FakeProfilesRepository(Profiles(listOf(initialProfile(Vehicle(), "home")), activeId = "home"))

    @BeforeTest
    fun setUp() = main.setUp()

    @AfterTest
    fun tearDown() {
        created.forEach { it.viewModelScope.cancel() }
        main.tearDown()
    }

    private fun TestScope.createViewModel(): ExploreViewModel = ExploreViewModel(
        repository = FakeStationRepository(),
        planner = FakeRoutePlanner(),
        profiles = profiles,
        refuels = FakeRefuelsRepository(),
        locationRepository = LocationRepositoryImpl(),
        exploration = ExplorationRepositoryImpl(),
        clock = FakeClock(nowMs = 1_000_000L),
        calculation = StandardTestDispatcher(main.scheduler)
    ).also {
        created += it
        keepHot(it.uiState)
        it.onEvent(ExploreEvent.ScreenOpened)
    }

    private fun TestScope.selection(vm: ExploreViewModel): StationSelection {
        advanceUntilIdle()
        return vm.uiState.value.selection
    }

    /** Presses back once the way the screen does, and returns what it did. */
    private fun TestScope.pressBack(vm: ExploreViewModel, detailInSheet: Boolean, sheet: SheetAnchor): BackStep {
        val selection = selection(vm)
        val step = backStep(
            searchPanelOpen = false,
            menuOpen = false,
            detailShown = selection.detailShown(detailInSheet),
            sheet = sheet,
            hasSelection = selection.id != null
        )
        backSelectionEvent(step, detailInSheet, sheetEnabled = true)?.let(vm::onEvent)
        return step
    }

    // ------------------------------------------------------------ rotating keeps the one selection

    @Test
    fun `given a card on the phone when the window becomes two panes then the right pane shows that station`() {
        // GIVEN
        val selection = StationSelection().selected("shell")

        // THEN
        assertEquals("shell", selection.paneDetailId(TWO_PANES))
        assertEquals("shell", selection.cardId())
    }

    @Test
    fun `given a detail on the phone when the window becomes two panes then the right pane shows it and the list stays`() {
        // GIVEN
        val selection = StationSelection().detailOpened("shell")

        // THEN
        assertEquals("shell", selection.paneDetailId(TWO_PANES))
        assertNull(selection.cardId())
        assertNull(selection.sheetDetailId(TWO_PANES))
    }

    @Test
    fun `given a detail in the right pane when the window becomes a phone then the detail opens in the sheet`() {
        // GIVEN
        val selection = StationSelection().detailOpened("plenergy")

        // THEN
        assertEquals("plenergy", selection.sheetDetailId(PHONE))
        assertNull(selection.paneDetailId(PHONE))
    }

    @Test
    fun `given a pin marked with two panes when the window becomes a phone then the sheet shows its card`() {
        // GIVEN
        val selection = StationSelection().selected("plenergy")

        // THEN
        assertNull(selection.sheetDetailId(PHONE))
        assertEquals("plenergy", selection.cardId())
    }

    @Test
    fun `given a station selected when asking which row is marked then only two panes mark it`() {
        // GIVEN
        val selection = StationSelection().selected("shell")

        // THEN
        assertEquals("shell", selection.listSelectedId(TWO_PANES))
        assertNull(selection.listSelectedId(PHONE))
    }

    @Test
    fun `given nothing selected when the layout changes then neither layout shows a station`() {
        // GIVEN
        val selection = StationSelection()

        // THEN
        assertNull(selection.sheetDetailId(PHONE))
        assertNull(selection.paneDetailId(TWO_PANES))
        assertNull(selection.cardId())
    }

    @Test
    fun `given a detail opened in the right pane when another station is opened then there is a single selection`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.DetailOpened("ballenoil"))

            // WHEN
            vm.onEvent(ExploreEvent.DetailOpened("plenergy"))

            // THEN
            assertEquals(StationSelection(id = "plenergy", detailOpen = true), selection(vm))
        }

    // ------------------------------------------------------------ back

    @Test
    fun `given two panes with a detail when back is pressed then the detail closes before the sheet`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.DetailOpened("plenergy"))

            // WHEN
            val first = pressBack(vm, TWO_PANES, SheetAnchor.HALF)
            val second = pressBack(vm, TWO_PANES, SheetAnchor.HALF)
            val third = pressBack(vm, TWO_PANES, SheetAnchor.PEEK)

            // THEN
            assertEquals(BackStep.CLOSE_DETAIL, first)
            assertEquals(BackStep.SHEET_TO_PEEK, second)
            assertEquals(BackStep.NONE, third)
            assertEquals(StationSelection(), selection(vm))
        }

    @Test
    fun `given two panes with a marked pin when back is pressed then the pane closes together with the card`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.StationSelected("plenergy"))

            // WHEN
            val first = pressBack(vm, TWO_PANES, SheetAnchor.PEEK)

            // THEN
            assertEquals(BackStep.CLOSE_DETAIL, first)
            assertEquals(StationSelection(), selection(vm))
        }

    @Test
    fun `given a phone with a detail when back is pressed then the detail folds into the card before the sheet moves`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.DetailOpened("plenergy"))

            // WHEN
            val first = pressBack(vm, PHONE, SheetAnchor.HALF)
            val second = pressBack(vm, PHONE, SheetAnchor.HALF)
            val third = pressBack(vm, PHONE, SheetAnchor.PEEK)
            val fourth = pressBack(vm, PHONE, SheetAnchor.PEEK)

            // THEN
            assertEquals(
                listOf(BackStep.CLOSE_DETAIL, BackStep.SHEET_TO_PEEK, BackStep.CLEAR_SELECTION, BackStep.NONE),
                listOf(first, second, third, fourth)
            )
            assertEquals(StationSelection(), selection(vm))
        }

    @Test
    fun `given a phone with a detail when back is pressed once then the station stays marked`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.DetailOpened("plenergy"))

            // WHEN
            pressBack(vm, PHONE, SheetAnchor.HALF)

            // THEN
            assertEquals(StationSelection(id = "plenergy", detailOpen = false), selection(vm))
        }

    private companion object {
        const val PHONE = true
        const val TWO_PANES = false
    }
}
