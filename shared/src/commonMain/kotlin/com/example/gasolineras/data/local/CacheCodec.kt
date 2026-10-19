@file:OptIn(ExperimentalSerializationApi::class)

package com.example.gasolineras.data.local

import com.example.gasolineras.domain.model.FuelType
import com.example.gasolineras.domain.model.Station
import com.example.gasolineras.domain.model.StationListing
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import kotlinx.serialization.protobuf.ProtoNumber
import kotlinx.serialization.protobuf.ProtoPacked

/*
 * Formato de la cache: ProtoBuf con solo lo que usa la app. Frente al JSON del Ministerio
 * (12 MB, 30 campos de texto por estacion casi todos vacios) ocupa una fraccion y se lee
 * varias veces mas rapido; ademas evita repetir la normalizacion (marcas, precios).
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
    /** NaN = sin coordenadas. */
    @ProtoNumber(10) val latitude: Double,
    @ProtoNumber(11) val longitude: Double,
    /** Ordinales de [Combustible] (paralelo a [precios]). El nombre del fichero lleva version. */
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
