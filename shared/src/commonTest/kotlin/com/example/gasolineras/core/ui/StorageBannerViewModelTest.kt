package com.example.gasolineras.core.ui

import com.example.gasolineras.core.database.ReadFailureMonitor
import com.example.gasolineras.core.database.reading
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.testing.FakeStorageOwnership
import com.example.gasolineras.testing.FakeStorageReads
import com.example.gasolineras.testing.MainDispatcherHelper
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class StorageBannerViewModelTest {

    private val main = MainDispatcherHelper()

    @BeforeTest
    fun setUp() {
        main.setUp()
    }

    @AfterTest
    fun tearDown() {
        main.tearDown()
    }

    private fun createViewModel(
        reads: FakeStorageReads = FakeStorageReads(),
        ownership: FakeStorageOwnership = FakeStorageOwnership()
    ) = StorageBannerViewModel(reads, ownership)

    /** Keeps the state subscribed (it is shared with `WhileSubscribed`) and returns what it emitted. */
    private fun TestScope.collecting(viewModel: StorageBannerViewModel): List<StorageBannerUiState> {
        val states = mutableListOf<StorageBannerUiState>()
        backgroundScope.launch(main.testDispatcher) { viewModel.uiState.collect { states += it } }
        return states
    }

    @Test
    fun `given the reads work when the view model is created then there is no error`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel()

            // WHEN
            val states = collecting(viewModel)

            // THEN
            assertEquals(StorageBannerUiState(error = null), viewModel.uiState.value)
            assertEquals(listOf(StorageBannerUiState(error = null)), states)
        }

    @Test
    fun `given a read was already failing when the view model is created then the state starts with the error`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val reads = FakeStorageReads(initial = AppError.StorageReadFailure())

            // WHEN
            val viewModel = createViewModel(reads)

            // THEN
            assertEquals(StorageBannerUiState(AppError.StorageReadFailure()), viewModel.uiState.value)
        }

    @Test
    fun `given a read fails while the state is observed when it fails then the state shows the error`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val reads = FakeStorageReads()
            val viewModel = createViewModel(reads)
            val states = collecting(viewModel)

            // WHEN
            reads.breakReads()

            // THEN
            assertEquals(StorageBannerUiState(AppError.StorageReadFailure()), states.last())
        }

    @Test
    fun `given the warning is shown when retry is clicked then the reads are asked to retry exactly once`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val reads = FakeStorageReads(initial = AppError.StorageReadFailure())
            val viewModel = createViewModel(reads)

            // WHEN
            viewModel.onEvent(StorageBannerEvent.RetryClicked)

            // THEN
            assertEquals(1, reads.retries)
        }

    @Test
    fun `given a warning when the reads recover then the warning goes away`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val reads = FakeStorageReads(initial = AppError.StorageReadFailure())
            val viewModel = createViewModel(reads)
            val states = collecting(viewModel)

            // WHEN
            reads.repairReads()

            // THEN
            assertEquals(StorageBannerUiState(error = null), states.last())
            assertEquals(0, reads.retries)
        }

    @Test
    fun `given the retry fails again when retry is clicked twice then the warning stays and each click is counted`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val reads = FakeStorageReads(initial = AppError.StorageReadFailure())
            val viewModel = createViewModel(reads)
            val states = collecting(viewModel)

            // WHEN
            viewModel.onEvent(StorageBannerEvent.RetryClicked)
            viewModel.onEvent(StorageBannerEvent.RetryClicked)

            // THEN
            assertEquals(StorageBannerUiState(AppError.StorageReadFailure()), states.last())
            assertEquals(2, reads.retries)
        }

    @Test
    fun `given another tab holds the database when the view model is created then the state shows it without retry`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val ownership = FakeStorageOwnership(heldElsewhere = true)

            // WHEN
            val viewModel = createViewModel(ownership = ownership)

            // THEN
            assertEquals(StorageBannerUiState(AppError.StorageInOtherTab(), canRetry = false), viewModel.uiState.value)
        }

    @Test
    fun `given another tab holds the database and a read fails when the state is observed then the other tab wins`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val reads = FakeStorageReads()
            val viewModel = createViewModel(reads, FakeStorageOwnership(heldElsewhere = true))
            val states = collecting(viewModel)

            // WHEN
            reads.breakReads()

            // THEN
            assertEquals(StorageBannerUiState(AppError.StorageInOtherTab(), canRetry = false), states.last())
        }

    @Test
    fun `given the state is observed when another tab takes the database then the state switches to the other tab`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val ownership = FakeStorageOwnership()
            val viewModel = createViewModel(ownership = ownership)
            val states = collecting(viewModel)

            // WHEN
            ownership.takenByAnotherTab()

            // THEN
            assertEquals(StorageBannerUiState(AppError.StorageInOtherTab(), canRetry = false), states.last())
        }

    @Test
    fun `given this tab holds the database when a read fails then the read failure can be retried`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val reads = FakeStorageReads()
            val viewModel = createViewModel(reads)
            val states = collecting(viewModel)

            // WHEN
            reads.breakReads()

            // THEN
            assertEquals(StorageBannerUiState(AppError.StorageReadFailure(), canRetry = true), states.last())
        }

    /** A user's-data read that fails or works depending on [broken], read through the real monitor. */
    private class SwitchableRead(monitor: ReadFailureMonitor) {
        var broken = true

        val flow = flow {
            check(!broken) { "database disk image is malformed" }
            emit(REAL_VALUE)
            awaitCancellation()
        }.reading("test data", monitor) { FALLBACK_VALUE }
    }

    private fun TestScope.startReading(read: SwitchableRead) {
        backgroundScope.launch(main.testDispatcher) { read.flow.collect { } }
    }

    @Test
    fun `given a real failing read when it is repaired and retry is clicked then the warning goes away`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val monitor = ReadFailureMonitor()
            val read = SwitchableRead(monitor)
            val viewModel = StorageBannerViewModel(monitor, FakeStorageOwnership())
            val states = collecting(viewModel)
            startReading(read)
            assertEquals(StorageBannerUiState(AppError.StorageReadFailure()), states.last())

            // WHEN
            read.broken = false
            viewModel.onEvent(StorageBannerEvent.RetryClicked)

            // THEN
            assertEquals(StorageBannerUiState(error = null), states.last())
        }

    @Test
    fun `given a real read that keeps failing when retry is clicked then the warning stays`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val monitor = ReadFailureMonitor()
            val read = SwitchableRead(monitor)
            val viewModel = StorageBannerViewModel(monitor, FakeStorageOwnership())
            val states = collecting(viewModel)
            startReading(read)

            // WHEN
            viewModel.onEvent(StorageBannerEvent.RetryClicked)
            viewModel.onEvent(StorageBannerEvent.RetryClicked)

            // THEN
            assertEquals(StorageBannerUiState(AppError.StorageReadFailure()), states.last())
        }

    private companion object {
        const val REAL_VALUE = 1
        const val FALLBACK_VALUE = 0
    }
}
