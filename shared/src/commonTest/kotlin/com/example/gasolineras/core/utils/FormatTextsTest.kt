package com.example.gasolineras.core.utils

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.testing.spanishFormatTexts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FormatTextsTest {

    private val texts = spanishFormatTexts()

    @Test
    fun `given any fuel type when asking for its label then there is a non blank text`() {
        // GIVEN / WHEN / THEN
        FuelType.entries.forEach { assertTrue(texts.fuelLabel(it).isNotBlank(), "label of $it") }
    }

    @Test
    fun `given any sort order when asking for its label then there is a non blank text`() {
        // GIVEN / WHEN / THEN
        SortOrder.entries.forEach { assertTrue(texts.sortLabel(it).isNotBlank(), "label of $it") }
    }

    @Test
    fun `given diesel and gasoline fuels when building a phrase then each uses its own word`() {
        // GIVEN / WHEN / THEN
        assertEquals("diésel", texts.fuelPhrase(FuelType.DIESEL_A))
        assertEquals("diésel", texts.fuelPhrase(FuelType.BIODIESEL))
        assertEquals("gasolina", texts.fuelPhrase(FuelType.GASOLINE_95_E5))
    }

    @Test
    fun `given a blank profile name when displaying it then the default name is used`() {
        // GIVEN / WHEN / THEN
        assertEquals("Mi coche", texts.profileName(""))
        assertEquals("Mi coche", texts.profileName("   "))
        assertEquals("Furgoneta", texts.profileName("Furgoneta"))
    }

    @Test
    fun `given a blank favorite name when displaying it then the generic name is used`() {
        // GIVEN / WHEN / THEN
        assertEquals("Gasolinera", texts.favoriteName(""))
        assertEquals("REPSOL", texts.favoriteName("REPSOL"))
    }
}
