package com.example.gasolineras.core.data

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PriceCacheTextTest {

    @Test
    fun `given an entry when it is encoded and decoded then the bytes and the time come back`() {
        // GIVEN
        val bytes = byteArrayOf(0, 1, -1, 127, -128, 42)

        // WHEN
        val entry = assertNotNull(PriceCacheText.decode(PriceCacheText.encode(1_700_000_000_000, bytes)))

        // THEN
        assertEquals(1_700_000_000_000, entry.savedAtMs)
        assertContentEquals(bytes, entry.data)
    }

    @Test
    fun `given a text cut before the bytes when it is decoded then it is a miss`() {
        assertNull(PriceCacheText.decode("1700000000000"))
    }

    @Test
    fun `given a text with a broken time or broken bytes when it is decoded then it is a miss`() {
        assertNull(PriceCacheText.decode("yesterday\nAAEC"))
        assertNull(PriceCacheText.decode("1700000000000\n%%%"))
    }
}
