package com.example.gasolineras.testing

/**
 * Four real records of `EstacionesTerrestres/FiltroProvincia/28` (Ministry REST service, Madrid, 2026-10-22), cut down
 * to the fields the app reads. Station ids are the Ministry's. Prices of LPG are in EUR/L; the service does not
 * document the unit of the natural gas ones (they look like EUR/kg).
 */
object MinistryFixtures {
    const val LPG_STATION_ID = "3119"
    const val CNG_ONLY_STATION_ID = "15708"
    const val CNG_AND_LNG_STATION_ID = "16051"
    const val NO_GAS_STATION_ID = "15493"

    /** One station with LPG, one that sells only CNG, one with CNG and LNG, and one with none of them. */
    const val GAS_FUELS_RESPONSE = """{
  "Fecha": "22/10/2026 15:56:07",
  "ListaEESSPrecio": [
    {
      "C.P.": "28864",
      "Dirección": "CARRETERA M-114 KM. 0,7",
      "Horario": "L: 06:00-00:00",
      "IDEESS": "3119",
      "IDMunicipio": "4277",
      "IDProvincia": "28",
      "Latitud": "40,528028",
      "Localidad": "AJALVIR",
      "Longitud (WGS84)": "-3,480944",
      "Margen": "I",
      "Municipio": "Ajalvir",
      "Precio Gases licuados del petróleo": "1,139",
      "Precio Gasoleo A": "2,005",
      "Precio Gasolina 95 E5": "1,809",
      "Provincia": "MADRID",
      "Rótulo": "REPSOL"
    },
    {
      "C.P.": "28922",
      "Dirección": "CARRETERA ALCORCON A SAN MARTIN DE VALDEIGLESIAS KM. 1,5",
      "Horario": "L-D: 24H",
      "IDEESS": "15708",
      "IDMunicipio": "4282",
      "IDProvincia": "28",
      "Latitud": "40,357111",
      "Localidad": "ALCORCON",
      "Longitud (WGS84)": "-3,837028",
      "Margen": "D",
      "Municipio": "Alcorcón",
      "Precio Gas Natural Comprimido": "1,999",
      "Provincia": "MADRID",
      "Rótulo": "REDEXIS"
    },
    {
      "C.P.": "28350",
      "Dirección": "CALLE LIMONERO, 13",
      "Horario": "L-D: 00:00-23:59",
      "IDEESS": "16051",
      "IDMunicipio": "4317",
      "IDProvincia": "28",
      "Latitud": "40,130444",
      "Localidad": "CIEMPOZUELOS",
      "Longitud (WGS84)": "-3,650556",
      "Margen": "D",
      "Municipio": "Ciempozuelos",
      "Precio Gas Natural Comprimido": "1,969",
      "Precio Gas Natural Licuado": "1,829",
      "Provincia": "MADRID",
      "Rótulo": "MOLGAS"
    },
    {
      "C.P.": "28864",
      "Dirección": "CAMINO TORREJON, 4",
      "Horario": "L-D: 24H",
      "IDEESS": "15493",
      "IDMunicipio": "4277",
      "IDProvincia": "28",
      "Latitud": "40,528778",
      "Localidad": "AJALVIR",
      "Longitud (WGS84)": "-3,481639",
      "Margen": "D",
      "Municipio": "Ajalvir",
      "Precio Gasoleo A": "1,785",
      "Precio Gasolina 95 E5": "1,659",
      "Provincia": "MADRID",
      "Rótulo": "PLENERGY"
    }
  ],
  "ResultadoConsulta": "OK"
}"""
}
