package com.example.gasolineras.core.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AdsConfigTest {

    private fun reader(vararg entries: Pair<String, Any?>): (String) -> String? {
        val map = mapOf(*entries)
        // Same shape as the real reader: Bundle.get(key)?.toString()
        return { key -> map[key]?.toString() }
    }

    private val banner = AdsConfig.KEY_BANNER_UNIT
    private val native = AdsConfig.KEY_NATIVE_UNIT
    private val testDevice = AdsConfig.KEY_TEST_DEVICE
    private val forceEea = AdsConfig.KEY_FORCE_EEA

    @Test
    fun `given both units present when reading then enabled with those ids`() {
        // GIVEN
        val read = reader(banner to "ca-app-pub-1/1", native to "ca-app-pub-1/2")

        // WHEN
        val config = AdsConfig.fromManifest(read, debuggable = false)

        // THEN
        assertTrue(config.enabled)
        assertEquals("ca-app-pub-1/1", config.bannerUnitId)
        assertEquals("ca-app-pub-1/2", config.nativeUnitId)
    }

    @Test
    fun `given blank banner unit when reading then not enabled`() {
        val config = AdsConfig.fromManifest(reader(banner to "  ", native to "ca-app-pub-1/2"), debuggable = false)
        assertFalse(config.enabled)
    }

    @Test
    fun `given absent native unit when reading then not enabled`() {
        val config = AdsConfig.fromManifest(reader(banner to "ca-app-pub-1/1"), debuggable = false)
        assertFalse(config.enabled)
    }

    @Test
    fun `given the text null as a unit when reading then not enabled`() {
        val config = AdsConfig.fromManifest(reader(banner to "null", native to "ca-app-pub-1/2"), debuggable = false)
        assertFalse(config.enabled)
    }

    @Test
    fun `given non debuggable build when metadata has test tools then they are ignored`() {
        // GIVEN
        val read = reader(banner to "b", native to "n", testDevice to "ABC", forceEea to "true")

        // WHEN
        val config = AdsConfig.fromManifest(read, debuggable = false)

        // THEN
        assertNull(config.testDeviceId)
        assertFalse(config.forceEea)
        assertFalse(config.debug)
    }

    @Test
    fun `given debuggable build when metadata has test tools then they are read`() {
        // GIVEN
        val read = reader(banner to "b", native to "n", testDevice to "ABC", forceEea to "true")

        // WHEN
        val config = AdsConfig.fromManifest(read, debuggable = true)

        // THEN
        assertEquals("ABC", config.testDeviceId)
        assertTrue(config.forceEea)
        assertTrue(config.debug)
    }

    @Test
    fun `given debuggable build when test tools are blank then they are off`() {
        val read = reader(banner to "b", native to "n", testDevice to "", forceEea to "false")
        val config = AdsConfig.fromManifest(read, debuggable = true)
        assertNull(config.testDeviceId)
        assertFalse(config.forceEea)
    }

    @Test
    fun `given non string manifest values when reading then they are converted through toString`() {
        // GIVEN a Boolean true and a numeric-only Int, as Bundle returns them
        val read = reader(banner to 123, native to 456, testDevice to 789, forceEea to true)

        // WHEN
        val config = AdsConfig.fromManifest(read, debuggable = true)

        // THEN
        assertTrue(config.enabled)
        assertEquals("123", config.bannerUnitId)
        assertEquals("456", config.nativeUnitId)
        assertEquals("789", config.testDeviceId)
        assertTrue(config.forceEea)
    }
}
