package com.example.gasolineras.core.network

/**
 * How this client identifies itself to the public servers it calls (Photon, OSRM). Bound per platform in
 * `platformModule`: Android and iOS send their own `User-Agent` (the usage policies of those servers ask for it); the
 * browser does not, because `User-Agent` is not an allowed CORS request header there and the routing server rejects
 * the preflight.
 */
data class ClientIdentity(val userAgent: String?) {
    companion object {
        /** The value the native apps send. */
        const val NATIVE_USER_AGENT = "GasolinerasKMP/1.0 (com.example.gasolineras)"
    }
}
