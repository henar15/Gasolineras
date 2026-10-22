package com.example.gasolineras.core.network

import com.example.gasolineras.core.error.AppError
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertSame

class NetworkErrorsTest {
    @Test
    fun `given an IOException when translating it then NetworkUnavailable keeps it as the cause`() {
        // GIVEN
        val original = IOException("NSURLErrorDomain -1200: secure connection failed")

        // WHEN
        val error = original.toNetworkError()

        // THEN
        assertIs<AppError.NetworkUnavailable>(error)
        assertSame(original, error.cause)
    }

    @Test
    fun `given an AppError when translating it then it is returned untouched`() {
        // GIVEN
        val original = AppError.NoDataAvailable()

        // WHEN / THEN
        assertSame(original, original.toNetworkError())
    }
}
