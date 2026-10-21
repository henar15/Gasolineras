package com.example.gasolineras.core.network

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText

class StationApi(private val client: HttpClient) {

    /** All of Spain: ~12 MB uncompressed. Only when it cannot be narrowed by province. */
    suspend fun fetchAllJson(): String = client.get("$BASE/EstacionesTerrestres/").bodyAsText()

    /** One province by its INE code ("05"): tens or hundreds of KB. */
    suspend fun fetchProvinceJson(provinceId: String): String =
        client.get("$BASE/EstacionesTerrestres/FiltroProvincia/$provinceId").bodyAsText()

    /**
     * Prices of one product in one municipality on a given day ([date] = "dd-MM-yyyy"). ~7 KB: small enough to
     * request several days and paint the evolution.
     */
    suspend fun fetchHistoryJson(date: String, municipalityId: String, productId: String): String =
        client.get("$BASE/EstacionesTerrestresHist/FiltroMunicipioProducto/$date/$municipalityId/$productId")
            .bodyAsText()

    private companion object {
        const val BASE = "https://sedeaplicaciones.minetur.gob.es/ServiciosRESTCarburantes/PreciosCarburantes"
    }
}
