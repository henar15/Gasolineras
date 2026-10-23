package com.example.gasolineras.core.database

import com.example.gasolineras.core.error.AppError
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/** The monitor counts the collectors that are failing right now, one token per collection. */
class ReadFailureMonitorTest {

    @Test
    fun `given a new monitor when retrying then there is still no failure`() {
        // GIVEN
        val monitor = ReadFailureMonitor()

        // WHEN
        monitor.retry()

        // THEN: retrying with nothing failing does not invent a failure
        assertNull(monitor.failure.value)
    }

    @Test
    fun `given two collectors failing when one is cleared then the failure stays until the other is cleared`() {
        // GIVEN
        val monitor = ReadFailureMonitor()
        val first = Any()
        val second = Any()
        monitor.markFailing(first)
        monitor.markFailing(second)

        // WHEN
        monitor.clear(first)

        // THEN
        assertIs<AppError.StorageReadFailure>(monitor.failure.value)

        // WHEN
        monitor.clear(second)

        // THEN
        assertNull(monitor.failure.value)
    }

    @Test
    fun `given a collector marked twice when it is cleared once then the failure is gone`() {
        // GIVEN: a collector that fails again after a retry is still one collector
        val monitor = ReadFailureMonitor()
        val token = Any()
        monitor.markFailing(token)
        monitor.markFailing(token)

        // WHEN
        monitor.clear(token)

        // THEN
        assertNull(monitor.failure.value)
    }

    @Test
    fun `given a token that never failed when it is cleared then the other failure stays`() {
        // GIVEN
        val monitor = ReadFailureMonitor()
        monitor.markFailing(Any())

        // WHEN
        monitor.clear(Any())

        // THEN
        assertIs<AppError.StorageReadFailure>(monitor.failure.value)
    }

    @Test
    fun `given a monitor when retrying then the retry count changes so waiting collectors wake up`() {
        // GIVEN
        val monitor = ReadFailureMonitor()
        val before = monitor.retryCount()

        // WHEN
        monitor.retry()

        // THEN
        assertNotEquals(before, monitor.retryCount())
    }
}
