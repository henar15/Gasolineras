package com.example.gasolineras.domain.util

import kotlin.math.PI
import kotlin.math.cos

/**
 * Provincia con el recuadro (lat/lon min/max) que ocupan sus gasolineras. Generada el 2026-10-13
 * desde el listado completo del Ministerio (docs/plans/2026-10-13-provincias-tema-haptica-ux.md).
 * Sirve para decidir que provincias descargar segun la ubicacion y el radio, sin geocodificar.
 */
data class Provincia(
    val id: String,
    val nombre: String,
    val latMin: Double,
    val latMax: Double,
    val lonMin: Double,
    val lonMax: Double
)

val PROVINCIAS: List<Provincia> = listOf(
    Provincia("01", "ARABA/\u00c1LAVA", 42.4906, 43.1486, -3.1225, -2.3121),
    Provincia("02", "ALBACETE", 38.1512, 39.3673, -2.7515, -0.9430),
    Provincia("03", "ALICANTE", 37.8598, 38.8584, -1.0468, 0.1864),
    Provincia("04", "ALMER\u00cdA", 36.7097, 37.8596, -3.0039, -1.6643),
    Provincia("05", "\u00c1VILA", 40.1396, 41.1324, -5.5165, -4.3330),
    Provincia("06", "BADAJOZ", 38.0286, 39.3636, -7.1680, -4.9470),
    Provincia("07", "BALEARS (ILLES)", 38.7084, 40.0078, 1.2978, 4.2716),
    Provincia("08", "BARCELONA", 41.2014, 42.2451, 1.3994, 2.7555),
    Provincia("09", "BURGOS", 41.5736, 43.1670, -4.2452, -2.6961),
    Provincia("10", "C\u00c1CERES", 39.1328, 40.3849, -7.2983, -5.1985),
    Provincia("11", "C\u00c1DIZ", 36.0187, 36.9342, -6.4328, -5.1638),
    Provincia("12", "CASTELL\u00d3N / CASTELL\u00d3", 39.7404, 40.6636, -0.7035, 0.4752),
    Provincia("13", "CIUDAD REAL", 38.4312, 39.4603, -4.9728, -2.6916),
    Provincia("14", "C\u00d3RDOBA", 37.2269, 38.5729, -5.4433, -4.1004),
    Provincia("15", "CORU\u00d1A (A)", 42.5543, 43.7318, -9.2652, -7.8451),
    Provincia("16", "CUENCA", 39.3255, 40.4508, -3.0831, -1.2729),
    Provincia("17", "GIRONA", 41.6758, 42.4629, 1.9220, 3.2762),
    Provincia("18", "GRANADA", 36.6990, 37.9833, -4.2848, -2.3333),
    Provincia("19", "GUADALAJARA", 40.2980, 41.2144, -3.4548, -1.6833),
    Provincia("20", "GIPUZKOA", 42.9493, 43.3564, -2.5353, -1.7527),
    Provincia("21", "HUELVA", 37.0201, 38.1382, -7.4098, -6.2209),
    Provincia("22", "HUESCA", 41.4134, 42.7740, -0.7866, 0.7319),
    Provincia("23", "JA\u00c9N", 37.4116, 38.4146, -4.2613, -2.5570),
    Provincia("24", "LE\u00d3N", 42.0764, 43.0145, -6.9216, -4.9787),
    Provincia("25", "LLEIDA", 41.3651, 42.8321, 0.3930, 1.8455),
    Provincia("26", "RIOJA (LA)", 41.9828, 42.5752, -3.0132, -1.7260),
    Provincia("27", "LUGO", 42.4742, 43.6874, -7.9299, -7.0176),
    Provincia("28", "MADRID", 40.0207, 41.1349, -4.4762, -3.1123),
    Provincia("29", "M\u00c1LAGA", 36.3326, 37.2680, -5.3363, -3.8762),
    Provincia("30", "MURCIA", 37.3889, 38.6202, -1.9732, -0.7079),
    Provincia("31", "NAVARRA", 41.9266, 43.3094, -2.3740, -0.9393),
    Provincia("32", "OURENSE", 41.8252, 42.5130, -8.2460, -6.9788),
    Provincia("33", "ASTURIAS", 43.0381, 43.6082, -7.1486, -4.5574),
    Provincia("34", "PALENCIA", 41.7863, 42.8946, -4.9663, -4.0759),
    Provincia("35", "PALMAS (LAS)", 27.7533, 29.1489, -15.7957, -13.4649),
    Provincia("36", "PONTEVEDRA", 41.9108, 42.7934, -8.8836, -7.9416),
    Provincia("37", "SALAMANCA", 40.3408, 41.2363, -6.8247, -5.2008),
    Provincia("38", "SANTA CRUZ DE TENERIFE", 27.7053, 28.8316, -18.0119, -16.2086),
    Provincia("39", "CANTABRIA", 42.8051, 43.4853, -4.6062, -3.1547),
    Provincia("40", "SEGOVIA", 40.7135, 41.4398, -4.6993, -3.3839),
    Provincia("41", "SEVILLA", 36.8532, 38.0903, -6.3238, -4.6776),
    Provincia("42", "SORIA", 41.1690, 42.0278, -3.1926, -1.9265),
    Provincia("43", "TARRAGONA", 40.5333, 41.5386, 0.2844, 1.6244),
    Provincia("44", "TERUEL", 40.0635, 41.2198, -1.6519, 0.2148),
    Provincia("45", "TOLEDO", 39.3543, 40.2447, -5.3328, -2.9898),
    Provincia("46", "VALENCIA / VAL\u00c8NCIA", 38.7361, 40.1270, -1.4372, -0.0727),
    Provincia("47", "VALLADOLID", 41.1804, 42.1611, -5.3307, -4.1139),
    Provincia("48", "BIZKAIA", 42.9867, 43.4199, -3.3557, -2.4957),
    Provincia("49", "ZAMORA", 41.1714, 42.0893, -6.8385, -5.3178),
    Provincia("50", "ZARAGOZA", 41.1172, 42.4909, -2.1228, 0.2506),
    Provincia("51", "CEUTA", 35.8795, 35.8947, -5.3368, -5.3009),
    Provincia("52", "MELILLA", 35.2696, 35.2969, -2.9484, -2.9346),
)

private const val KM_POR_GRADO_LAT = 111.32

/**
 * Provincias cuyo recuadro toca el circulo de [radioKm] alrededor de la posicion. Es un
 * superconjunto (los recuadros son rectangulos): mejor descargar una provincia de mas que
 * perder gasolineras junto a una frontera provincial.
 */
fun provinciasEnRadio(lat: Double, lon: Double, radioKm: Double): Set<String> {
    val dLat = radioKm / KM_POR_GRADO_LAT
    val dLon = radioKm / (KM_POR_GRADO_LAT * cos(lat * PI / 180.0))
    return PROVINCIAS.filter {
        lat + dLat >= it.latMin && lat - dLat <= it.latMax &&
            lon + dLon >= it.lonMin && lon - dLon <= it.lonMax
    }.mapTo(mutableSetOf()) { it.id }
}

fun nombreProvincia(id: String): String? = PROVINCIAS.firstOrNull { it.id == id }?.nombre
