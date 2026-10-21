package com.example.gasolineras.core.utils

import kotlin.math.pow

/** Every character of the encoding is its value plus this offset. */
private const val CHAR_OFFSET = 63

/** Each character carries 5 bits of the number; the 6th one says that more characters follow. */
private const val CHUNK_BITS = 5
private const val CHUNK_MASK = 0x1f
private const val CONTINUATION_BIT = 0x20

private const val DEFAULT_PRECISION = 5

/** Google encoded polyline (the one OSRM returns with geometries=polyline, precision 5). */
fun decodePolyline(encoded: String, precision: Int = DEFAULT_PRECISION): List<GeoCoordinate> {
    val factor = 10.0.pow(precision)
    val points = ArrayList<GeoCoordinate>()
    var i = 0
    var lat = 0
    var lon = 0
    fun next(): Int {
        var result = 0
        var offsetAmount = 0
        var b: Int
        do {
            b = encoded[i++].code - CHAR_OFFSET
            result = result or ((b and CHUNK_MASK) shl offsetAmount)
            offsetAmount += CHUNK_BITS
        } while (b >= CONTINUATION_BIT)
        return if (result and 1 != 0) (result shr 1).inv() else result shr 1
    }
    while (i < encoded.length) {
        lat += next()
        lon += next()
        points.add(GeoCoordinate(lat / factor, lon / factor))
    }
    return points
}
