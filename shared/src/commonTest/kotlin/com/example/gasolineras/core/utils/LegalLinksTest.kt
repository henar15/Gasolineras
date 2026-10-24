package com.example.gasolineras.core.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LegalLinksTest {

    @Test
    fun `given a blank url when resolving the privacy policy link then there is no link`() {
        // GIVEN / WHEN
        val link = privacyPolicyLink("  ")

        // THEN
        assertNull(link)
    }

    @Test
    fun `given a non https url when resolving the privacy policy link then there is no link`() {
        // GIVEN / WHEN
        val link = privacyPolicyLink("http://example.org/privacidad/")

        // THEN
        assertNull(link)
    }

    @Test
    fun `given an https url when resolving the privacy policy link then it is returned trimmed`() {
        // GIVEN / WHEN
        val link = privacyPolicyLink(" https://example.org/privacidad/ ")

        // THEN
        assertEquals("https://example.org/privacidad/", link)
    }
}
