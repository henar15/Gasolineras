package com.example.gasolineras.features.explore.domain

import com.example.gasolineras.testing.testStation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import com.example.gasolineras.core.domain.StationItem

class SearchTest {
    private fun item(id: String, brandLabel: String, locality: String, price: Double, km: Double?) =
        StationItem(testStation(id = id, brandLabel = brandLabel, locality = locality), price, km)

    @Test
    fun `given a prefix without accents when suggesting brands then at most two are returned`() {
        val r = localSuggestions("rep", emptyList(), listOf("REPSOL", "CEPSA", "REPSOL BUTANO", "BP"))
        assertEquals(listOf("REPSOL", "REPSOL BUTANO"), r.brands)
    }

    @Test
    fun `given a name or locality when searching stations then they are sorted by distance`() {
        val items = listOf(
            item("1", "BALLENOIL", "MADRID", 1.70, 5.0),
            item("2", "BALLENOIL", "GETAFE", 1.69, 2.0),
            item("3", "REPSOL", "ÁVILA", 1.80, 1.0)
        )
        assertEquals(listOf("2", "1"), localSuggestions("ballen", items, emptyList()).stations.map { it.station.id })
        assertEquals(listOf("3"), localSuggestions("avila", items, emptyList()).stations.map { it.station.id })
    }

    @Test
    fun `given a short text when suggesting then nothing is suggested`() {
        assertTrue(localSuggestions("r", emptyList(), listOf("REPSOL")).emptyState)
    }

    @Test
    fun `given the others brand when suggesting then it is not offered`() {
        assertTrue(localSuggestions("otr", emptyList(), listOf("OTRAS")).brands.isEmpty())
    }

    @Test
    fun `given accents in the main search when matching then they are ignored`() {
        // Without this, "avila" emptied the results before reaching the suggestions.
        val g = testStation(locality = "ÁVILA", province = "ÁVILA")
        assertTrue(g.isMatch("avila"))
        assertTrue(testStation(locality = "LOGROÑO").isMatch("logrono"))
    }
}
