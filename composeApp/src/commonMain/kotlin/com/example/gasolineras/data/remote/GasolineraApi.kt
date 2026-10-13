package com.example.gasolineras.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get

class GasolineraApi(private val client: HttpClient) {

    suspend fun obtenerEstaciones(): PreciosCarburantesResponse =
        client.get(URL).body()

    private companion object {
        const val URL =
            "https://sedeaplicaciones.minetur.gob.es/ServiciosRESTCarburantes/PreciosCarburantes/EstacionesTerrestres/"
    }
}
