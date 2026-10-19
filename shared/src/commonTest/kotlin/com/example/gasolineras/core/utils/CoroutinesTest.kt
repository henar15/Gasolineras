package com.example.gasolineras.core.utils

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class CoroutinesTest {

    @Test
    fun `given a block that returns when running it then the result is a success`() = runTest {
        val result = runSuspendCatching { 42 }

        assertEquals(42, result.getOrNull())
    }

    @Test
    fun `given a block that throws when running it then the exception is captured`() = runTest {
        val result = runSuspendCatching { error("boom") }

        assertIs<IllegalStateException>(result.exceptionOrNull())
    }

    @Test
    fun `given a cancelled coroutine when its block is running then cancellation is not swallowed`() = runTest {
        var continued = false
        val job = launch {
            runSuspendCatching { awaitCancellation() }
            continued = true
        }
        runCurrent()

        job.cancel()
        job.join()

        assertFalse(continued)
        assertTrue(job.isCancelled)
    }

    @Test
    fun `given a foreign cancellation when the current coroutine is active then it is kept as a failure`() = runTest {
        val result = runSuspendCatching { throw CancellationException("someone else") }

        assertIs<CancellationException>(result.exceptionOrNull())
    }
}
