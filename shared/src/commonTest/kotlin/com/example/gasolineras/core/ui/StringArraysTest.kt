package com.example.gasolineras.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class StringArraysTest {

    @Test
    fun `given a loaded array when asking for an item then it returns that item`() {
        // GIVEN
        val weekdays = listOf("L", "M", "X", "J", "V", "S", "D")

        // WHEN
        val item = weekdays.itemOrBlank(2)

        // THEN
        assertEquals("X", item)
    }

    @Test
    fun `given an array that has not loaded yet when asking for an item then it returns a blank label`() {
        // GIVEN: on web, stringArrayResource is empty until its strings arrive
        val notLoaded = emptyList<String>()

        // WHEN
        val item = notLoaded.itemOrBlank(0)

        // THEN
        assertEquals("", item)
    }
}
