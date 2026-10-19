package com.example.gasolineras.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FuelPricesResponse(
    @SerialName("Fecha") val date: String = "",
    @SerialName("ListaEESSPrecio") val items: List<StationDto> = emptyList(),
    @SerialName("ResultadoConsulta") val result: String = ""
)

// Los nombres de campo del servicio llevan espacios, tildes y puntos: por eso los SerialName.
@Serializable
data class StationDto(
    @SerialName("IDEESS") val id: String = "",
    @SerialName("IDProvincia") val provinceId: String = "",
    @SerialName("IDMunicipio") val municipalityId: String = "",
    /** Lado de la carretera: D (derecho), I (izquierdo), N (no aplica). */
    @SerialName("Margen") val margin: String = "",
    @SerialName("R\u00f3tulo") val brandLabel: String = "",
    @SerialName("Direcci\u00f3n") val address: String = "",
    @SerialName("C.P.") val postalCode: String = "",
    @SerialName("Localidad") val locality: String = "",
    @SerialName("Municipio") val municipality: String = "",
    @SerialName("Provincia") val province: String = "",
    @SerialName("Horario") val schedule: String = "",
    @SerialName("Latitud") val latitude: String = "",
    @SerialName("Longitud (WGS84)") val longitude: String = "",
    @SerialName("Precio Gasolina 95 E5") val gasoline95E5: String = "",
    @SerialName("Precio Gasolina 95 E10") val gasoline95E10: String = "",
    @SerialName("Precio Gasolina 95 E5 Premium") val gasoline95E5Premium: String = "",
    @SerialName("Precio Gasolina 95 E25") val gasoline95E25: String = "",
    @SerialName("Precio Gasolina 95 E85") val gasoline95E85: String = "",
    @SerialName("Precio Gasolina 98 E5") val gasoline98E5: String = "",
    @SerialName("Precio Gasolina 98 E10") val gasoline98E10: String = "",
    @SerialName("Precio Gasolina Renovable") val renewableGasoline: String = "",
    @SerialName("Precio Gasoleo A") val dieselA: String = "",
    @SerialName("Precio Gasoleo Premium") val dieselPremium: String = "",
    @SerialName("Precio Gasoleo B") val dieselB: String = "",
    @SerialName("Precio Di\u00e9sel Renovable") val renewableDiesel: String = "",
    @SerialName("Precio Biodiesel") val biodiesel: String = "",
    @SerialName("Precio Gases licuados del petr\u00f3leo") val lpg: String = "",
    @SerialName("Precio Gas Natural Comprimido") val cng: String = "",
    @SerialName("Precio Gas Natural Licuado") val lng: String = "",
    @SerialName("Precio Biogas Natural Comprimido") val biogasCng: String = "",
    @SerialName("Precio Biogas Natural Licuado") val biogasLng: String = "",
    @SerialName("Precio Bioetanol") val bioethanol: String = "",
    @SerialName("Precio Hidrogeno") val hydrogen: String = "",
    @SerialName("Precio Metanol") val methanol: String = "",
    @SerialName("Precio Amoniaco") val ammonia: String = "",
    @SerialName("Precio Adblue") val adblue: String = ""
)

/** EstacionesTerrestresHist/FiltroMunicipioProducto: solo el precio del producto pedido. */
@Serializable
data class HistoryResponse(
    @SerialName("Fecha") val date: String = "",
    @SerialName("ListaEESSPrecio") val items: List<HistoryDto> = emptyList()
)

@Serializable
data class HistoryDto(
    @SerialName("IDEESS") val id: String = "",
    @SerialName("PrecioProducto") val price: String = ""
)
