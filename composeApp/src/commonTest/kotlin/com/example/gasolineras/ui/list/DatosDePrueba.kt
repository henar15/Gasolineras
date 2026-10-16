package com.example.gasolineras.ui.list

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera

/** Gasolinera con valores por defecto en todos los campos: cada test cambia solo lo que mira. */
internal fun gasolineraDePrueba(
    id: String = "1",
    rotulo: String = "G$id",
    marca: String = "OTRAS",
    direccion: String = "",
    codigoPostal: String = "28001",
    localidad: String = "MADRID",
    municipio: String = localidad,
    provincia: String = "MADRID",
    idProvincia: String = "28",
    idMunicipio: String = "4354",
    margen: String = "D",
    horario: String = "",
    latitud: Double? = 40.4168,
    longitud: Double? = -3.7038,
    precios: Map<Combustible, Double> = mapOf(Combustible.GASOLINA_95_E5 to 1.70)
) = Gasolinera(
    id = id, rotulo = rotulo, marca = marca, direccion = direccion, codigoPostal = codigoPostal,
    localidad = localidad, municipio = municipio, provincia = provincia, idProvincia = idProvincia,
    idMunicipio = idMunicipio, margen = margen, horario = horario, latitud = latitud, longitud = longitud,
    precios = precios
)
