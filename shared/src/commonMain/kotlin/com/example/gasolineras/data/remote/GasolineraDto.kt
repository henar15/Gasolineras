package com.example.gasolineras.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PreciosCarburantesResponse(
    @SerialName("Fecha") val fecha: String = "",
    @SerialName("ListaEESSPrecio") val lista: List<EstacionDto> = emptyList(),
    @SerialName("ResultadoConsulta") val resultado: String = ""
)

// Los nombres de campo del servicio llevan espacios, tildes y puntos: por eso los SerialName.
@Serializable
data class EstacionDto(
    @SerialName("IDEESS") val id: String = "",
    @SerialName("IDProvincia") val idProvincia: String = "",
    @SerialName("IDMunicipio") val idMunicipio: String = "",
    /** Lado de la carretera: D (derecho), I (izquierdo), N (no aplica). */
    @SerialName("Margen") val margen: String = "",
    @SerialName("R\u00f3tulo") val rotulo: String = "",
    @SerialName("Direcci\u00f3n") val direccion: String = "",
    @SerialName("C.P.") val codigoPostal: String = "",
    @SerialName("Localidad") val localidad: String = "",
    @SerialName("Municipio") val municipio: String = "",
    @SerialName("Provincia") val provincia: String = "",
    @SerialName("Horario") val horario: String = "",
    @SerialName("Latitud") val latitud: String = "",
    @SerialName("Longitud (WGS84)") val longitud: String = "",
    @SerialName("Precio Gasolina 95 E5") val gasolina95E5: String = "",
    @SerialName("Precio Gasolina 95 E10") val gasolina95E10: String = "",
    @SerialName("Precio Gasolina 95 E5 Premium") val gasolina95E5Premium: String = "",
    @SerialName("Precio Gasolina 95 E25") val gasolina95E25: String = "",
    @SerialName("Precio Gasolina 95 E85") val gasolina95E85: String = "",
    @SerialName("Precio Gasolina 98 E5") val gasolina98E5: String = "",
    @SerialName("Precio Gasolina 98 E10") val gasolina98E10: String = "",
    @SerialName("Precio Gasolina Renovable") val gasolinaRenovable: String = "",
    @SerialName("Precio Gasoleo A") val gasoleoA: String = "",
    @SerialName("Precio Gasoleo Premium") val gasoleoPremium: String = "",
    @SerialName("Precio Gasoleo B") val gasoleoB: String = "",
    @SerialName("Precio Di\u00e9sel Renovable") val dieselRenovable: String = "",
    @SerialName("Precio Biodiesel") val biodiesel: String = "",
    @SerialName("Precio Gases licuados del petr\u00f3leo") val glp: String = "",
    @SerialName("Precio Gas Natural Comprimido") val gnc: String = "",
    @SerialName("Precio Gas Natural Licuado") val gnl: String = "",
    @SerialName("Precio Biogas Natural Comprimido") val biogasNc: String = "",
    @SerialName("Precio Biogas Natural Licuado") val biogasNl: String = "",
    @SerialName("Precio Bioetanol") val bioetanol: String = "",
    @SerialName("Precio Hidrogeno") val hidrogeno: String = "",
    @SerialName("Precio Metanol") val metanol: String = "",
    @SerialName("Precio Amoniaco") val amoniaco: String = "",
    @SerialName("Precio Adblue") val adblue: String = ""
)

/** EstacionesTerrestresHist/FiltroMunicipioProducto: solo el precio del producto pedido. */
@Serializable
data class HistoricoResponse(
    @SerialName("Fecha") val fecha: String = "",
    @SerialName("ListaEESSPrecio") val lista: List<HistoricoDto> = emptyList()
)

@Serializable
data class HistoricoDto(
    @SerialName("IDEESS") val id: String = "",
    @SerialName("PrecioProducto") val precio: String = ""
)
