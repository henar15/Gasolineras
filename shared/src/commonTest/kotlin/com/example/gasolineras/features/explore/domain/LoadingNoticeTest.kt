package com.example.gasolineras.features.explore.domain

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LoadingNoticeTest {

    @Test
    fun `the loading notice yields to the place dialog`() {
        assertFalse(showInitialLoad(loading = true, prompt = PlacePrompt.DIALOG))
    }

    @Test
    fun `the loading notice shows while loading with no dialog open`() {
        assertTrue(showInitialLoad(loading = true, prompt = PlacePrompt.NONE))
        assertTrue(showInitialLoad(loading = true, prompt = PlacePrompt.CHIP))
    }

    @Test
    fun `no loading notice once loaded`() {
        assertFalse(showInitialLoad(loading = false, prompt = PlacePrompt.NONE))
        assertFalse(showInitialLoad(loading = false, prompt = PlacePrompt.DIALOG))
    }
}
