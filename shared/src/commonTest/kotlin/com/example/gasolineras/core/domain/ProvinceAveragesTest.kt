package com.example.gasolineras.core.domain

import com.example.gasolineras.testing.testStation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ProvinceAveragesTest {

    private fun stations(vararg prices: Double, province: String = "MADRID") =
        prices.mapIndexed { i, price ->
            testStation("s$i", province = province, prices = mapOf(FuelType.GASOLINE_95_E5 to price))
        }

    @Test
    fun `given fewer than three samples in a province when asking for the average then there is none`() {
        assertNull(provinceAverage(stations(1.90, 1.70), "MADRID", FuelType.GASOLINE_95_E5))
    }

    @Test
    fun `given three samples in a province when asking for the average then it is their mean`() {
        // WHEN
        val average = assertNotNull(provinceAverage(stations(1.90, 1.70, 1.50), "MADRID", FuelType.GASOLINE_95_E5))

        // THEN
        assertEquals(3, average.samples)
        assertEquals((1.90 + 1.70 + 1.50) / 3, average.average, 1e-9)
    }

    @Test
    fun `given stations of another province or fuel when asking for the average then they do not count`() {
        // GIVEN
        val all = stations(1.90, 1.70, 1.50) + stations(1.00, 1.00, 1.00, province = "TOLEDO")

        // THEN
        assertNull(provinceAverage(all, "MADRID", FuelType.DIESEL_A))
        assertEquals(3, provinceAverage(all, "MADRID", FuelType.GASOLINE_95_E5)?.samples)
    }
}
