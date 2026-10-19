@file:OptIn(ExperimentalSerializationApi::class)

package com.example.gasolineras.data.local

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import com.example.gasolineras.domain.model.ListadoGasolineras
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
private class CacheListado(
    @ProtoNumber(1) val fecha: String,
    @ProtoNumber(2) val estaciones: List<CacheEstacion>
)

@Serializable
private class CacheEstacion(
    @ProtoNumber(1) val id: String,
    @ProtoNumber(2) val rotulo: String,
    @ProtoNumber(3) val marca: String,
    @ProtoNumber(4) val direccion: String,
    @ProtoNumber(5) val codigoPostal: String,
    @ProtoNumber(6) val localidad: String,
    @ProtoNumber(7) val municipio: String,
    @ProtoNumber(8) val provincia: String,
    @ProtoNumber(9) val horario: String,
    /** NaN = sin coordenadas. */
    @ProtoNumber(10) val latitud: Double,
    @ProtoNumber(11) val longitud: Double,
    /** Ordinales de [Combustible] (paralelo a [precios]). El nombre del fichero lleva version. */
    @ProtoNumber(12) @ProtoPacked val combustibles: List<Int>,
    @ProtoNumber(13) @ProtoPacked val precios: List<Double>,
    @ProtoNumber(14) val idProvincia: String,
    @ProtoNumber(15) val idMunicipio: String,
    @ProtoNumber(16) val margen: String
)

internal fun ListadoGasolineras.aBytesCache(): ByteArray = ProtoBuf.encodeToByteArray(
    CacheListado(
        fecha = fecha,
        estaciones = gasolineras.map { g ->
            val entradas = g.precios.entries.toList()
            CacheEstacion(
                id = g.id, rotulo = g.rotulo, marca = g.marca, direccion = g.direccion,
                codigoPostal = g.codigoPostal, localidad = g.localidad, municipio = g.municipio,
                provincia = g.provincia, horario = g.horario, idProvincia = g.idProvincia,
                idMunicipio = g.idMunicipio, margen = g.margen,
                latitud = g.latitud ?: Double.NaN,
                longitud = g.longitud ?: Double.NaN,
                combustibles = entradas.map { it.key.ordinal },
                precios = entradas.map { it.value }
            )
        }
    )
)

internal fun ByteArray.aListado(): ListadoGasolineras {
    val cache = ProtoBuf.decodeFromByteArray<CacheListado>(this)
    val tipos = Combustible.entries
    return ListadoGasolineras(
        fecha = cache.fecha,
        gasolineras = cache.estaciones.map { e ->
            Gasolinera(
                id = e.id, rotulo = e.rotulo, marca = e.marca, direccion = e.direccion,
                codigoPostal = e.codigoPostal, localidad = e.localidad, municipio = e.municipio,
                provincia = e.provincia, horario = e.horario, idProvincia = e.idProvincia,
                idMunicipio = e.idMunicipio, margen = e.margen,
                latitud = e.latitud.takeUnless { it.isNaN() },
                longitud = e.longitud.takeUnless { it.isNaN() },
                precios = buildMap {
                    e.combustibles.forEachIndexed { i, ordinal -> put(tipos[ordinal], e.precios[i]) }
                }
            )
        }
    )
}
