package com.example.gasolineras.platform

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.gasolineras.domain.util.PuntoGeo
import com.example.gasolineras.ui.componentes.NivelPrecio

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
// Mapa con muchas gasolineras (cientos o miles) y, opcionalmente, una ruta.
// ---------------------------------------------------------------------------

/** [etiqueta] = precio corto ("1,459") que se ve al acercarse; [nivel] colorea el punto. */
data class PuntoMapa(
    val id: String,
    val lat: Double,
    val lon: Double,
    val etiqueta: String,
    val nivel: NivelPrecio,
    /** Marca normalizada (marcaDe); vacío = sin logo. */
    val marca: String = "",
    /** Precio numérico, para ordenar las píldoras de barata a cara. */
    val precio: Double = 0.0
)

/**
 * Pide mover la cámara: [punto] null = a la posición del usuario. Cada [id] distinto se atiende una
 * vez. [encuadrarPuntos] = encuadrar todos los puntos actuales (resultados de una búsqueda); manda
 * sobre [punto].
 */
data class PeticionCamara(val id: Int, val punto: PuntoGeo? = null, val encuadrarPuntos: Boolean = false)

/**
 * @param ruta vacia si no hay ruta que pintar.
 * @param claveEncuadre cuando cambia, el mapa encuadra todos los puntos (o la ruta). La pantalla
 *   solo la cambia al llegar los primeros datos; filtros y búsqueda NO reencuadran.
 * @param onCamaraMovidaPorUsuario centro de la cámara tras un gesto del usuario (no tras un encuadre).
 * @param peticionCamara mueve la cámara una vez por cada [PeticionCamara.id] nuevo: al usuario, a
 *   un punto o encuadrando los puntos. null = ninguna (la ruta no la usa).
 */
@Composable
expect fun MapaGasolineras(
    puntos: List<PuntoMapa>,
    usuario: Pair<Double, Double>?,
    ruta: List<PuntoGeo>,
    seleccionado: String?,
    onPuntoClick: (String) -> Unit,
    claveEncuadre: Any?,
    /** Zona tapada por la interfaz de encima (la atribucion del mapa se coloca dentro). */
    contentPadding: PaddingValues = PaddingValues(),
    onCamaraMovidaPorUsuario: (PuntoGeo) -> Unit = {},
    peticionCamara: PeticionCamara? = null,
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
// Boton/gesto "atras" del sistema. Android: BackHandler. iOS no tiene atras del sistema.
// ---------------------------------------------------------------------------

/** Mientras [activo], el atras del sistema llama a [onAtras] en vez de salir de la pantalla. */
@Composable
expect fun ManejarAtras(activo: Boolean, onAtras: () -> Unit)

// ---------------------------------------------------------------------------
// Compartir texto con la hoja nativa del sistema.
// ---------------------------------------------------------------------------

@Composable
expect fun rememberCompartir(): (texto: String) -> Unit
