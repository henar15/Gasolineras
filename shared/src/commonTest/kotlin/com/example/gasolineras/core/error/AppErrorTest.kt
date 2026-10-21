package com.example.gasolineras.core.error

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class AppErrorTest {

    @Test
    fun `given an AppError when converting it then the same instance comes back`() {
        val error = AppError.NetworkUnavailable()

        assertSame(error, error.toAppError())
    }

    @Test
    fun `given a plain exception when converting it then it becomes Unknown with its message`() {
        val error = IllegalStateException("boom").toAppError()

        assertIs<AppError.Unknown>(error)
        assertEquals("boom", error.message)
    }

    @Test
    fun `given a blank message or null when converting then Unknown has no message`() {
        assertNull(IllegalStateException("  ").toAppError().message)
        assertNull((null as Throwable?).toAppError().message)
    }

    @Test
    fun `given two errors of the same kind when comparing then they are equal`() {
        assertEquals(AppError.NetworkUnavailable(), AppError.NetworkUnavailable())
        assertEquals(AppError.ServerError(500), AppError.ServerError(500))
        assertNotEquals(AppError.ServerError(500), AppError.ServerError(503))
        assertNotEquals<AppError>(AppError.NetworkUnavailable(), AppError.NoDataAvailable())
    }
}
