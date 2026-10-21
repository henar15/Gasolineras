@file:OptIn(ExperimentalSerializationApi::class)

package com.example.gasolineras.core.data

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationListing
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import kotlinx.serialization.protobuf.ProtoNumber
import kotlinx.serialization.protobuf.ProtoPacked

/*
 * Cache format: ProtoBuf with only what the app uses. Compared with the Ministry JSON (12 MB, 30 text fields per
 * station, almost all empty) it takes a fraction and reads several times faster; it also avoids repeating the
 * normalization (brands, prices).
 */

@Serializable
private class CachedListing(
    @ProtoNumber(1) val date: String,
    @ProtoNumber(2) val stations: List<CachedStation>
)

@Serializable
private class CachedStation(
    @ProtoNumber(1) val id: String,
    @ProtoNumber(2) val brandLabel: String,
    @ProtoNumber(3) val brand: String,
    @ProtoNumber(4) val address: String,
    @ProtoNumber(5) val postalCode: String,
    @ProtoNumber(6) val locality: String,
    @ProtoNumber(7) val municipality: String,
    @ProtoNumber(8) val province: String,
    @ProtoNumber(9) val schedule: String,
    /** NaN = no coordinates. */
    @ProtoNumber(10) val latitude: Double,
    @ProtoNumber(11) val longitude: Double,
    /** Ordinals of [FuelType] (parallel to [prices]). The file name carries a version. */
    @ProtoNumber(12) @ProtoPacked val fuels: List<Int>,
    @ProtoNumber(13) @ProtoPacked val prices: List<Double>,
    @ProtoNumber(14) val provinceId: String,
    @ProtoNumber(15) val municipalityId: String,
    @ProtoNumber(16) val margin: String
)

internal fun StationListing.toCacheBytes(): ByteArray = ProtoBuf.encodeToByteArray(
    CachedListing(
        date = date,
        stations = stations.map { g ->
            val entryList = g.prices.entries.toList()
            CachedStation(
                id = g.id, brandLabel = g.brandLabel, brand = g.brand, address = g.address,
                postalCode = g.postalCode, locality = g.locality, municipality = g.municipality,
                province = g.province, schedule = g.schedule, provinceId = g.provinceId,
                municipalityId = g.municipalityId, margin = g.margin,
                latitude = g.latitude ?: Double.NaN,
                longitude = g.longitude ?: Double.NaN,
                fuels = entryList.map { it.key.ordinal },
                prices = entryList.map { it.value }
            )
        }
    )
)

internal fun ByteArray.toListing(): StationListing {
    val cache = ProtoBuf.decodeFromByteArray<CachedListing>(this)
    val types = FuelType.entries
    return StationListing(
        date = cache.date,
        stations = cache.stations.map { e ->
            Station(
                id = e.id, brandLabel = e.brandLabel, brand = e.brand, address = e.address,
                postalCode = e.postalCode, locality = e.locality, municipality = e.municipality,
                province = e.province, schedule = e.schedule, provinceId = e.provinceId,
                municipalityId = e.municipalityId, margin = e.margin,
                latitude = e.latitude.takeUnless { it.isNaN() },
                longitude = e.longitude.takeUnless { it.isNaN() },
                prices = buildMap {
                    e.fuels.forEachIndexed { i, ordinal -> put(types[ordinal], e.prices[i]) }
                }
            )
        }
    )
}
