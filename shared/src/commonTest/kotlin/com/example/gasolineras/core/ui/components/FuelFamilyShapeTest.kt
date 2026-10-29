package com.example.gasolineras.core.ui.components

import com.example.gasolineras.core.domain.FuelFamily
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.family
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class FuelFamilyShapeTest {
    @Test
    fun `given each labelled family when asking its shape then it is the one on the nozzle`() {
        assertEquals(FamilyShape.CIRCLE, FuelFamily.GASOLINE.shape)
        assertEquals(FamilyShape.SQUARE, FuelFamily.DIESEL.shape)
        assertEquals(FamilyShape.DIAMOND, FuelFamily.GAS.shape)
    }

    @Test
    fun `given the other family when asking its shape then there is none`() {
        assertNull(FuelFamily.OTHER.shape)
    }

    @Test
    fun `given every primary fuel when asking the shape of its family then it has one`() {
        FuelType.entries.filter { it.primary }.forEach { assertNotNull(it.family.shape, "$it") }
    }
}
