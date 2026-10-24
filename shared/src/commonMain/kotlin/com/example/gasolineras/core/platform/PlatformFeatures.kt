package com.example.gasolineras.core.platform

/**
 * What this platform can show. It is read once, at the navigation root, and passed down as parameters: no component
 * asks which platform it runs on.
 */
data class PlatformFeatures(
    /** The station maps ([StationsMap], [SingleStationMap]) are real maps; false on web, where the list takes their place (R5-D2). */
    val stationMaps: Boolean
)
