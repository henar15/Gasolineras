package com.example.gasolineras.core.utils

import kotlin.test.Test
import kotlin.test.assertEquals

class PricePartsTest {
    @Test
    fun `given a price when splitting it then the last digit is the thousandth`() {
        assertEquals(PriceParts(main = "1,59", thousandth = '9'), priceParts(1.599))
    }

    @Test
    fun `given a round price when splitting it then the zeros are kept`() {
        assertEquals(PriceParts(main = "1,60", thousandth = '0'), priceParts(1.6))
    }

    @Test
    fun `given a price that rounds up when splitting it then the carry goes into the main part`() {
        assertEquals(PriceParts(main = "1,60", thousandth = '0'), priceParts(1.5999))
    }

    @Test
    fun `given a price of two whole digits when splitting it then the main part keeps them`() {
        assertEquals(PriceParts(main = "10,50", thousandth = '0'), priceParts(10.5))
    }

    @Test
    fun `given a price when splitting it then the parts read back as the whole price`() {
        assertEquals("1,599", priceParts(1.599).whole)
    }
}
