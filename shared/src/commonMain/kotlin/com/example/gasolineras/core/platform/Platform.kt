package com.example.gasolineras.core.platform

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.gasolineras.core.ui.components.PriceLevel
import com.example.gasolineras.core.utils.GeoCoordinate

// ---------------------------------------------------------------------------
// Ubicacion: permiso + lectura de la posicion actual. Cada plataforma lo implementa.
// ---------------------------------------------------------------------------

sealed interface LocationResult {
    data class Ok(val latitude: Double, val longitude: Double) : LocationResult
    data object PermissionDenied : LocationResult
    data object Unavailable : LocationResult
}

interface LocationService {
    /**
     * Pide el permiso si hace falta y devuelve la posicion. [onResultado] puede llamarse dos
     * veces: primero con la ultima posicion conocida (si es reciente) y luego con la fresca.
     */
    fun request(onResult: (LocationResult) -> Unit)
}

@Composable
expect fun rememberLocationService(): LocationService

// ---------------------------------------------------------------------------
// Mapa con un unico marcador (Android: osmdroid/OpenStreetMap, iOS: MapKit).
// ---------------------------------------------------------------------------

/** [usuario] = posicion del usuario (lat, lon) para pintarla junto a la gasolinera, si se conoce. */
@Composable
expect fun SingleStationMap(
    latitude: Double,
    longitude: Double,
    title: String,
    user: Pair<Double, Double>?,
    modifier: Modifier = Modifier
)

// ---------------------------------------------------------------------------
// Mapa con muchas gasolineras (cientos o miles) y, opcionalmente, una ruta.
// ---------------------------------------------------------------------------

/** [etiqueta] = precio corto ("1,459") que se ve al acercarse; [nivel] colorea el punto. */
data class MapPoint(
    val id: String,
    val lat: Double,
    val lon: Double,
    val label: String,
    val level: PriceLevel,
    /** Marca normalizada (marcaDe); vacío = sin logo. */
    val brand: String = "",
    /** Precio numérico, para ordenar las píldoras de barata a cara. */
    val price: Double = 0.0
)

/**
 * Pide mover la cámara: [punto] null = a la posición del usuario. Cada [id] distinto se atiende una
 * vez. [encuadrarPuntos] = encuadrar todos los puntos actuales (resultados de una búsqueda); manda
 * sobre [punto].
 */
data class CameraRequest(val id: Int, val point: GeoCoordinate? = null, val framePoints: Boolean = false)

/**
 * @param ruta vacia si no hay ruta que pintar.
 * @param claveEncuadre cuando cambia, el mapa encuadra todos los puntos (o la ruta). La pantalla
 *   solo la cambia al llegar los primeros datos; filtros y búsqueda NO reencuadran.
 * @param onCamaraMovidaPorUsuario centro de la cámara tras un gesto del usuario (no tras un encuadre).
 * @param peticionCamara mueve la cámara una vez por cada [PeticionCamara.id] nuevo: al usuario, a
 *   un punto o encuadrando los puntos. null = ninguna (la ruta no la usa).
 */
@Composable
expect fun StationsMap(
    points: List<MapPoint>,
    user: Pair<Double, Double>?,
    route: List<GeoCoordinate>,
    selectedItem: String?,
    onPointClick: (String) -> Unit,
    framingKey: Any?,
    /** Zona tapada por la interfaz de encima (la atribucion del mapa se coloca dentro). */
    contentPadding: PaddingValues = PaddingValues(),
    onCameraMovedByUser: (GeoCoordinate) -> Unit = {},
    cameraRequest: CameraRequest? = null,
    modifier: Modifier = Modifier
)

// ---------------------------------------------------------------------------
// Abrir la app de mapas del sistema con indicaciones hasta el destino.
// ---------------------------------------------------------------------------

@Composable
expect fun rememberBrowser(): (latitude: Double, longitude: Double, name: String) -> Unit

// ---------------------------------------------------------------------------
// Iconos de la barra de estado/navegacion acordes al tema elegido en la app (no al del sistema).
// ---------------------------------------------------------------------------

@Composable
expect fun ApplySystemBars(dark: Boolean)

// ---------------------------------------------------------------------------
// Boton/gesto "atras" del sistema. Android: BackHandler. iOS no tiene atras del sistema.
// ---------------------------------------------------------------------------

/** Mientras [activo], el atras del sistema llama a [onAtras] en vez de salir de la pantalla. */
@Composable
expect fun HandleBack(active: Boolean, onBack: () -> Unit)

// ---------------------------------------------------------------------------
// Compartir texto con la hoja nativa del sistema.
// ---------------------------------------------------------------------------

@Composable
expect fun rememberShare(): (text: String) -> Unit
