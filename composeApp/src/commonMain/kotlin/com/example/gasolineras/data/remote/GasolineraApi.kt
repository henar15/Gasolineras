package com.example.gasolineras.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText

class GasolineraApi(private val client: HttpClient) {

    /** Toda Espana: ~12 MB sin comprimir. Solo cuando no se puede acotar por provincia. */
    suspend fun obtenerTodasJson(): String = client.get("$BASE/EstacionesTerrestres/").bodyAsText()

    /** Una provincia por su codigo INE ("05"): decenas o cientos de KB. */
    suspend fun obtenerProvinciaJson(idProvincia: String): String =
        client.get("$BASE/EstacionesTerrestres/FiltroProvincia/$idProvincia").bodyAsText()

    private companion object {
        const val BASE = "https://sedeaplicaciones.minetur.gob.es/ServiciosRESTCarburantes/PreciosCarburantes"
    }
}
