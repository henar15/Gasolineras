package com.example.gasolineras.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// ---------------------------------------------------------------------------
// Ubicacion: permiso + lectura de la posicion actual. Cada plataforma lo implementa.
// ---------------------------------------------------------------------------

sealed interface UbicacionResultado {
    data class Ok(val latitud: Double, val longitud: Double) : UbicacionResultado
    data object PermisoDenegado : UbicacionResultado
    data object NoDisponible : UbicacionResultado
}

interface UbicacionService {
    /**
     * Pide el permiso si hace falta y devuelve la posicion. [onResultado] puede llamarse dos
     * veces: primero con la ultima posicion conocida (si es reciente) y luego con la fresca.
     */
    fun solicitar(onResultado: (UbicacionResultado) -> Unit)
}

@Composable
expect fun rememberUbicacionService(): UbicacionService

// ---------------------------------------------------------------------------
// Mapa con un unico marcador (Android: osmdroid/OpenStreetMap, iOS: MapKit).
// ---------------------------------------------------------------------------

/** [usuario] = posicion del usuario (lat, lon) para pintarla junto a la gasolinera, si se conoce. */
@Composable
expect fun MapaGasolinera(
    latitud: Double,
    longitud: Double,
    titulo: String,
    usuario: Pair<Double, Double>?,
    modifier: Modifier = Modifier
)

// ---------------------------------------------------------------------------
// Abrir la app de mapas del sistema con indicaciones hasta el destino.
// ---------------------------------------------------------------------------

@Composable
expect fun rememberNavegador(): (latitud: Double, longitud: Double, nombre: String) -> Unit

// ---------------------------------------------------------------------------
// Iconos de la barra de estado/navegacion acordes al tema elegido en la app (no al del sistema).
// ---------------------------------------------------------------------------

@Composable
expect fun AplicarBarrasDelSistema(oscuro: Boolean)

// ---------------------------------------------------------------------------
// Compartir texto con la hoja nativa del sistema.
// ---------------------------------------------------------------------------

@Composable
expect fun rememberCompartir(): (texto: String) -> Unit
