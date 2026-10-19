package com.example.gasolineras.core.network

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText

class StationApi(private val client: HttpClient) {

    /** Toda Espana: ~12 MB sin comprimir. Solo cuando no se puede acotar por provincia. */
    suspend fun fetchAllJson(): String = client.get("$BASE/EstacionesTerrestres/").bodyAsText()

    /** Una provincia por su codigo INE ("05"): decenas o cientos de KB. */
    suspend fun fetchProvinceJson(provinceId: String): String =
        client.get("$BASE/EstacionesTerrestres/FiltroProvincia/$provinceId").bodyAsText()

    /**
     * Precios de un producto en un municipio un dia concreto ([fecha] = "dd-MM-yyyy").
     * ~7 KB: es lo bastante pequeno para pedir varios dias y pintar la evolucion.
     */
    suspend fun fetchHistoryJson(date: String, municipalityId: String, productId: String): String =
        client.get("$BASE/EstacionesTerrestresHist/FiltroMunicipioProducto/$date/$municipalityId/$productId")
            .bodyAsText()

    private companion object {
        const val BASE = "https://sedeaplicaciones.minetur.gob.es/ServiciosRESTCarburantes/PreciosCarburantes"
    }
}
