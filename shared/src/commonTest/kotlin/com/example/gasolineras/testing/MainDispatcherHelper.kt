package com.example.gasolineras.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/**
 * Installs one test dispatcher as `Dispatchers.Main` (the one `viewModelScope` uses). Share [scheduler] with every
 * other dispatcher a test injects: a second clock is one `advanceUntilIdle()` cannot drain.
 * Adapted from IoTInventoryApp.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherHelper(
    val scheduler: TestCoroutineScheduler = TestCoroutineScheduler(),
    val testDispatcher: TestDispatcher = UnconfinedTestDispatcher(scheduler)
) {
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    fun tearDown() {
        Dispatchers.resetMain()
    }
}
