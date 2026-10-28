package com.example.gasolineras.core.data

import kotlin.test.Test
import kotlin.test.assertEquals

class AddressFormatTest {

    @Test
    fun `given the street type written twice when normalizing then the repeated word is dropped`() {
        // GIVEN / WHEN
        val address = normalizeAddress("CALLE CALLE DE LADERA DE LOS ALMENDROS, 3")

        // THEN
        assertEquals("CALLE DE LADERA DE LOS ALMENDROS, 3", address)
    }

    @Test
    fun `given the repetition in different case when normalizing then it is dropped too`() {
        // GIVEN / WHEN
        val address = normalizeAddress("Avenida AVENIDA DE ESPAÑA, 1")

        // THEN
        assertEquals("AVENIDA DE ESPAÑA, 1", address)
    }

    @Test
    fun `given a second word that only starts like the first when normalizing then nothing changes`() {
        // GIVEN / WHEN
        val address = normalizeAddress("CALLE CALLEJA, 2")

        // THEN
        assertEquals("CALLE CALLEJA, 2", address)
    }

    @Test
    fun `given real Ministry addresses without repetition when normalizing then they only lose the outer spaces`() {
        // GIVEN
        val raw = listOf("CARRETERA M-114 KM. 0,7", "  CAMINO TORREJON, 4 ", "CALLE LIMONERO, 13")

        // WHEN
        val addresses = raw.map(::normalizeAddress)

        // THEN
        assertEquals(listOf("CARRETERA M-114 KM. 0,7", "CAMINO TORREJON, 4", "CALLE LIMONERO, 13"), addresses)
    }

    @Test
    fun `given a repeated number when normalizing then it is kept`() {
        // GIVEN / WHEN
        val address = normalizeAddress("12 12 DE OCTUBRE")

        // THEN
        assertEquals("12 12 DE OCTUBRE", address)
    }

    @Test
    fun `given an already normalized address when normalizing again then it does not change`() {
        // GIVEN
        val once = normalizeAddress("CALLE CALLE DE LADERA DE LOS ALMENDROS, 3")

        // WHEN
        val twice = normalizeAddress(once)

        // THEN
        assertEquals(once, twice)
    }
}
