package com.example.gasolineras.core.platform

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

/**
 * Ads configuration read from the merged manifest `<meta-data>` entries, so release and debug builds
 * differ only in what Gradle injects there.
 *
 * Consent test tools ([testDeviceId], [forceEea]) are honoured only in debuggable builds.
 */
data class AdsConfig(
    val enabled: Boolean,
    val bannerUnitId: String,
    val nativeUnitId: String,
    val debug: Boolean,
    val testDeviceId: String?,
    val forceEea: Boolean,
) {
    companion object {
        const val KEY_BANNER_UNIT = "com.example.gasolineras.ads.BANNER_UNIT"
        const val KEY_NATIVE_UNIT = "com.example.gasolineras.ads.NATIVE_UNIT"
        const val KEY_TEST_DEVICE = "com.example.gasolineras.ads.TEST_DEVICE"
        const val KEY_FORCE_EEA = "com.example.gasolineras.ads.FORCE_EEA"

        val DISABLED = AdsConfig(
            enabled = false,
            bannerUnitId = "",
            nativeUnitId = "",
            debug = false,
            testDeviceId = null,
            forceEea = false,
        )

        /** [read] returns the metadata value for a key as text (`metaData.get(key)?.toString()`). */
        fun fromManifest(read: (String) -> String?, debuggable: Boolean): AdsConfig {
            val banner = read(KEY_BANNER_UNIT).usable()
            val native = read(KEY_NATIVE_UNIT).usable()
            return AdsConfig(
                enabled = banner != null && native != null,
                bannerUnitId = banner.orEmpty(),
                nativeUnitId = native.orEmpty(),
                debug = debuggable,
                testDeviceId = if (debuggable) read(KEY_TEST_DEVICE).usable() else null,
                forceEea = debuggable && read(KEY_FORCE_EEA)?.trim().equals("true", ignoreCase = true),
            )
        }

        /** Reads the real manifest metadata of the running app; debuggable comes from `FLAG_DEBUGGABLE`. */
        // Bundle.get(String) is deprecated only because of its generic return; the typed getters would
        // drop Boolean/Int values that the manifest merger produces from `android:value="true"` or "123".
        @Suppress("DEPRECATION")
        fun fromManifest(context: Context): AdsConfig {
            val info = context.packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
            val metaData = info.metaData
            val debuggable = info.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
            return fromManifest({ key -> metaData?.get(key)?.toString() }, debuggable)
        }

        /** Blank values and the literal text "null" (an unresolved placeholder) count as absent. */
        private fun String?.usable(): String? =
            this?.trim()?.takeUnless { it.isEmpty() || it == "null" }
    }
}
