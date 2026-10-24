package com.example.gasolineras.core.platform

import com.example.gasolineras.testing.FakeAdsSdk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdsControllerTest {
    private val granted = ConsentSnapshot(canRequestAds = true, privacyOptionsRequired = false)
    private val denied = ConsentSnapshot(canRequestAds = false, privacyOptionsRequired = false)
    private val deniedWithOptions = ConsentSnapshot(canRequestAds = false, privacyOptionsRequired = true)

    private fun createController(sdk: FakeAdsSdk, scope: CoroutineScope): DefaultAdsController =
        DefaultAdsController(sdk, scope)

    @Test
    fun `given start called twice then refresh and initialize run once`() = runTest {
        // GIVEN
        val sdk = FakeAdsSdk(afterRefresh = granted)
        val controller = createController(sdk, this)

        // WHEN
        controller.start()
        controller.start()
        advanceUntilIdle()

        // THEN
        assertEquals(1, sdk.refreshCalls)
        assertEquals(1, sdk.initializeCalls)
    }

    @Test
    fun `given granted consent when started then ready`() = runTest {
        // GIVEN
        val controller = createController(FakeAdsSdk(afterRefresh = granted), this)

        // WHEN
        controller.start()
        advanceUntilIdle()

        // THEN
        assertTrue(controller.state.value.ready)
    }

    @Test
    fun `given no consent when started then never initialized and not ready`() = runTest {
        // GIVEN
        val required = ConsentSnapshot(canRequestAds = false, privacyOptionsRequired = true)
        val sdk = FakeAdsSdk(cached = required, afterRefresh = required)
        val controller = createController(sdk, this)

        // WHEN
        controller.start()
        advanceUntilIdle()

        // THEN
        assertEquals(0, sdk.initializeCalls)
        assertEquals(
            AdsState(canRequestAds = false, initialized = false, privacyOptionsRequired = true),
            controller.state.value
        )
    }

    @Test
    fun `given consent cached from a previous session when the refresh fails then the cached state is kept and ads still start`() =
        runTest {
            // GIVEN
            val sdk = FakeAdsSdk(cached = granted).apply { failRefresh = true }
            val controller = createController(sdk, this)

            // WHEN
            controller.start()
            advanceUntilIdle()

            // THEN
            assertTrue(controller.state.value.ready)
            assertEquals(1, sdk.initializeCalls)
        }

    @Test
    fun `given ready when the user withdraws consent then not ready and when granted again then ready without a second initialize`() =
        runTest {
            // GIVEN
            val sdk = FakeAdsSdk(afterRefresh = granted)
            val controller = createController(sdk, this)
            controller.start()
            advanceUntilIdle()
            assertTrue(controller.state.value.ready)

            // WHEN the user withdraws consent
            sdk.afterPrivacyOptions = denied
            controller.showPrivacyOptions()
            advanceUntilIdle()

            // THEN
            assertFalse(controller.state.value.ready)

            // WHEN the user grants it again
            sdk.afterPrivacyOptions = granted
            controller.showPrivacyOptions()
            advanceUntilIdle()

            // THEN
            assertTrue(controller.state.value.ready)
            assertEquals(1, sdk.initializeCalls)
        }

    @Test
    fun `given the form requires privacy options then the state says so`() = runTest {
        // GIVEN
        val required = ConsentSnapshot(canRequestAds = true, privacyOptionsRequired = true)
        val controller = createController(FakeAdsSdk(afterRefresh = required), this)

        // WHEN
        controller.start()
        advanceUntilIdle()

        // THEN
        assertTrue(controller.state.value.privacyOptionsRequired)
        assertFalse(DisabledAdsController.state.value.privacyOptionsRequired)
    }

    @Test
    fun `given the scope is cancelled while the refresh is suspended then nothing is published and initialize does not run`() =
        runTest {
            // GIVEN
            val sdk = FakeAdsSdk(cached = deniedWithOptions, afterRefresh = granted).apply {
                refreshGate = CompletableDeferred()
            }
            val job = Job()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler) + job)
            val controller = createController(sdk, scope)
            controller.start()
            advanceUntilIdle()
            assertEquals(1, sdk.refreshCalls)

            // WHEN
            job.cancel()
            advanceUntilIdle()

            // THEN
            assertEquals(AdsState(privacyOptionsRequired = true), controller.state.value)
            assertEquals(0, sdk.initializeCalls)
            assertTrue(job.children.none { it.isActive })
        }

    @Test
    fun `given the sdk throws on initialize then it is treated as not initialized and nothing escapes`() = runTest {
        // GIVEN
        val sdk = FakeAdsSdk(afterRefresh = granted).apply { failInitialize = true }
        val controller = createController(sdk, this)

        // WHEN
        controller.start()
        advanceUntilIdle()

        // THEN
        assertEquals(1, sdk.initializeCalls)
        assertEquals(AdsState(canRequestAds = true, initialized = false), controller.state.value)
        assertFalse(controller.state.value.ready)
    }

    @Test
    fun `given the scope is cancelled while initialize is suspended then it is not marked initialized and the work stops`() =
        runTest {
            // GIVEN
            val sdk = FakeAdsSdk(cached = granted).apply { initializeGate = CompletableDeferred() }
            val job = Job()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler) + job)
            val controller = createController(sdk, scope)
            controller.start()
            advanceUntilIdle()
            assertEquals(1, sdk.initializeCalls)

            // WHEN
            job.cancel()
            advanceUntilIdle()

            // THEN
            assertFalse(controller.state.value.initialized)
            assertEquals(0, sdk.refreshCalls)
        }

    @Test
    fun `given a refresh still pending when the privacy form is opened then the form result is not overwritten by the older refresh`() =
        runTest {
            // GIVEN
            val sdk = FakeAdsSdk(cached = denied, afterRefresh = denied, afterPrivacyOptions = granted).apply {
                refreshGate = CompletableDeferred()
            }
            val controller = createController(sdk, this)
            controller.start()
            advanceUntilIdle()
            assertEquals(1, sdk.refreshCalls)

            // WHEN
            controller.showPrivacyOptions()
            advanceUntilIdle()
            sdk.refreshGate?.complete(Unit)
            advanceUntilIdle()

            // THEN
            assertTrue(controller.state.value.canRequestAds)
            assertTrue(controller.state.value.ready)
        }

    @Test
    fun `given the privacy form fails then the state is kept`() = runTest {
        // GIVEN
        val sdk = FakeAdsSdk(afterRefresh = granted, afterPrivacyOptions = denied).apply { failPrivacyOptions = true }
        val controller = createController(sdk, this)
        controller.start()
        advanceUntilIdle()
        val before = controller.state.value

        // WHEN
        controller.showPrivacyOptions()
        advanceUntilIdle()

        // THEN
        assertEquals(1, sdk.privacyOptionsCalls)
        assertEquals(before, controller.state.value)
        assertTrue(controller.state.value.ready)
    }

    @Test
    fun `given the sdk cannot initialize then never ready`() = runTest {
        // GIVEN
        val sdk = FakeAdsSdk(afterRefresh = granted).apply { initializeResult = false }
        val controller = createController(sdk, this)

        // WHEN
        controller.start()
        advanceUntilIdle()

        // THEN
        assertEquals(1, sdk.initializeCalls)
        assertFalse(controller.state.value.initialized)
        assertFalse(controller.state.value.ready)
    }
}
