package com.example.gasolineras.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText

class GasolineraApi(private val client: HttpClient) {

    /** JSON crudo: se parsea fuera de Ktor y se guarda tal cual en la cache. */
    suspend fun obtenerEstacionesJson(): String = client.get(URL).bodyAsText()

    private companion object {
        const val URL =
            "https://sedeaplicaciones.minetur.gob.es/ServiciosRESTCarburantes/PreciosCarburantes/EstacionesTerrestres/"
    }
}
