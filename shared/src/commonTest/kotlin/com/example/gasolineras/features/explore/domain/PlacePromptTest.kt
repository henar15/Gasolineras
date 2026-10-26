package com.example.gasolineras.features.explore.domain

import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.utils.GeoCoordinate
import kotlin.test.Test
import kotlin.test.assertEquals

class PlacePromptTest {

    private val toledo = GeoCoordinate(39.8628, -4.0273)
    private val madrid = LocationState.Available(40.4168, -3.7038)

    @Test
    fun `given the location is still unknown when deciding the prompt then nothing is offered`() {
        // GIVEN
        val location = LocationState.Unknown

        // WHEN
        val prompt = placePrompt(location, area = null, PickerMemory())

        // THEN
        assertEquals(PlacePrompt.NONE, prompt)
    }

    @Test
    fun `given the location is being requested when deciding the prompt then nothing is offered`() {
        // GIVEN
        val location = LocationState.Requesting

        // WHEN
        val prompt = placePrompt(location, area = null, PickerMemory())

        // THEN
        assertEquals(PlacePrompt.NONE, prompt)
    }

    @Test
    fun `given the location is available when deciding the prompt then nothing is offered`() {
        // GIVEN
        val location = madrid

        // WHEN
        val prompt = placePrompt(location, area = null, PickerMemory())

        // THEN
        assertEquals(PlacePrompt.NONE, prompt)
    }

    @Test
    fun `given the location is denied and a chosen area when deciding the prompt then nothing is offered`() {
        // GIVEN
        val location = LocationState.Denied

        // WHEN
        val prompt = placePrompt(location, area = toledo, PickerMemory())

        // THEN
        assertEquals(PlacePrompt.NONE, prompt)
    }

    @Test
    fun `given the location is denied and the picker was never offered when deciding the prompt then the dialog opens`() {
        // GIVEN
        val location = LocationState.Denied

        // WHEN
        val prompt = placePrompt(location, area = null, PickerMemory())

        // THEN
        assertEquals(PlacePrompt.DIALOG, prompt)
    }

    @Test
    fun `given the location is unavailable and the picker was never offered when deciding the prompt then the dialog opens`() {
        // GIVEN
        val location = LocationState.Unavailable

        // WHEN
        val prompt = placePrompt(location, area = null, PickerMemory())

        // THEN
        assertEquals(PlacePrompt.DIALOG, prompt)
    }

    @Test
    fun `given the picker was dismissed when deciding the prompt then the chip is offered`() {
        // GIVEN
        val memory = PickerMemory(offered = true)

        // WHEN
        val prompt = placePrompt(LocationState.Denied, area = null, memory)

        // THEN
        assertEquals(PlacePrompt.CHIP, prompt)
    }

    @Test
    fun `given the picker was dismissed and reopened from the chip when deciding the prompt then the dialog opens`() {
        // GIVEN
        val memory = PickerMemory(offered = true, reopened = true)

        // WHEN
        val prompt = placePrompt(LocationState.Denied, area = null, memory)

        // THEN
        assertEquals(PlacePrompt.DIALOG, prompt)
    }
}
