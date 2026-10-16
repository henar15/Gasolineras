package com.example.gasolineras.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Un trazo SVG (caja 24×24) con su color de relleno ARGB. */
data class TrazoLogo(val path: String, val color: Long)

/**
 * Aproximación propia y simplificada de la identidad de una marca (NO es el logo oficial):
 * fondo de color corporativo y unos pocos trazos. Si se consiguen los SVG oficiales, basta con
 * cambiar [trazos] y [fondo] aquí; tarjetas y pines lo leen de este registro.
 *
 * Los trazos se pintan en orden, así que un trazo posterior puede "recortar" uno anterior
 * pintándolo con el color del fondo (ventana del surtidor, rayos de la concha...).
 */
data class IdentidadMarca(val marca: String, val fondo: Long, val trazos: List<TrazoLogo>)

private const val BLANCO = 0xFFFFFFFF

internal val LOGOS: Map<String, IdentidadMarca> = listOf(
    // Tres cintas inclinadas que suben hacia la derecha.
    IdentidadMarca("REPSOL", BLANCO, listOf(
        TrazoLogo("M19,3L19,6L5,13L5,10Z", 0xFFFF8200),
        TrazoLogo("M19,7L19,10L5,17L5,14Z", 0xFFE4002B),
        TrazoLogo("M19,11L19,14L5,21L5,18Z", 0xFFFFC72C),
    )),
    // Círculo partido en diagonal con un hueco fino.
    IdentidadMarca("CEPSA", BLANCO, listOf(
        TrazoLogo("M5.58,17.57A8.5,8.5 0 0,1 17.57,5.58Z", 0xFFDA291C),
        TrazoLogo("M18.42,6.43A8.5,8.5 0 0,1 6.43,18.42Z", 0xFF003DA5),
    )),
    // Flor helios: disco con 8 pétalos, anillo blanco y centro amarillo.
    IdentidadMarca("BP", 0xFF007F00, listOf(
        TrazoLogo(
            "M5.7,12A6.3,6.3 0 1,1 18.3,12A6.3,6.3 0 1,1 5.7,12Z" +
                "M15.8,12A2.5,2.5 0 1,1 20.8,12A2.5,2.5 0 1,1 15.8,12Z" +
                "M13.95,16.45A2.5,2.5 0 1,1 18.95,16.45A2.5,2.5 0 1,1 13.95,16.45Z" +
                "M9.5,18.3A2.5,2.5 0 1,1 14.5,18.3A2.5,2.5 0 1,1 9.5,18.3Z" +
                "M5.05,16.45A2.5,2.5 0 1,1 10.05,16.45A2.5,2.5 0 1,1 5.05,16.45Z" +
                "M3.2,12A2.5,2.5 0 1,1 8.2,12A2.5,2.5 0 1,1 3.2,12Z" +
                "M5.05,7.55A2.5,2.5 0 1,1 10.05,7.55A2.5,2.5 0 1,1 5.05,7.55Z" +
                "M9.5,5.7A2.5,2.5 0 1,1 14.5,5.7A2.5,2.5 0 1,1 9.5,5.7Z" +
                "M13.95,7.55A2.5,2.5 0 1,1 18.95,7.55A2.5,2.5 0 1,1 13.95,7.55Z",
            0xFF99CC00
        ),
        TrazoLogo("M7.2,12A4.8,4.8 0 1,1 16.8,12A4.8,4.8 0 1,1 7.2,12Z", BLANCO),
        TrazoLogo("M8.7,12A3.3,3.3 0 1,1 15.3,12A3.3,3.3 0 1,1 8.7,12Z", 0xFFFFE600),
    )),
    // Concha: abanico de 5 gajos sobre una base; los rayos se recortan con el rojo del fondo.
    IdentidadMarca("SHELL", 0xFFDD1D21, listOf(
        TrazoLogo(
            "M10,19L4,13.5A2.67,2.67 0 0,1 5.53,8.8A2.67,2.67 0 0,1 9.53,5.89" +
                "A2.67,2.67 0 0,1 14.47,5.89A2.67,2.67 0 0,1 18.47,8.8A2.67,2.67 0 0,1 20,13.5" +
                "L14,19ZM9,18.6H15V20.6H9Z",
            0xFFFFD500
        ),
        TrazoLogo(
            "M12,18L5.92,9.28L6.11,9.03ZM12,18L9.57,6.51L9.86,6.42Z" +
                "M12,18L14.14,6.42L14.43,6.51ZM12,18L17.89,9.03L18.08,9.28Z",
            0xFFDD1D21
        ),
    )),
    // Disco naranja con una G blanca (arco de 315° más barra).
    IdentidadMarca("GALP", BLANCO, listOf(
        TrazoLogo("M3.5,12A8.5,8.5 0 1,1 20.5,12A8.5,8.5 0 1,1 3.5,12Z", 0xFFFF6A13),
        // Arco y barra en trazos separados: con giros opuestos se anularían al solaparse.
        TrazoLogo("M17.6,12A5.6,5.6 0 1,1 15.96,8.04L14.19,9.81A3.1,3.1 0 1,0 15.1,12Z", BLANCO),
        TrazoLogo("M12,10.2H17.6V12.7H12Z", BLANCO),
    )),
    // Gota blanca cruzada por una franja lima.
    IdentidadMarca("PLENOIL", 0xFF0055A5, listOf(
        TrazoLogo("M12,3.5L17.03,11.23A6,6 0 1,1 6.97,11.23Z", BLANCO),
        TrazoLogo("M6.31,12.6A6,6 0 0,0 6.1,15.6L17.9,15.6A6,6 0 0,0 17.69,12.6Z", 0xFFB5D334),
    )),
    // Ballena: cuerpo elíptico, cola en V y chorro de dos gotas.
    IdentidadMarca("BALLENOIL", 0xFF00A0DF, listOf(
        TrazoLogo(
            "M4,14A6.5,4 0 1,1 17,14A6.5,4 0 1,1 4,14ZM15.5,14L20.5,9.8L19.3,14L20.5,18.2Z",
            BLANCO
        ),
        TrazoLogo(
            "M7.4,7.6A1.2,1.2 0 1,1 9.8,7.6A1.2,1.2 0 1,1 7.4,7.6Z" +
                "M10.8,6.4A1.2,1.2 0 1,1 13.2,6.4A1.2,1.2 0 1,1 10.8,6.4Z",
            BLANCO
        ),
    )),
    // Rombo blanco con rombo naranja dentro.
    IdentidadMarca("PETRONOR", 0xFF00843D, listOf(
        TrazoLogo("M12,3.5L20.5,12L12,20.5L3.5,12Z", BLANCO),
        TrazoLogo("M12,7.5L16.5,12L12,16.5L7.5,12Z", 0xFFFF8200),
    )),
    // Escudo rojo con franja amarilla.
    IdentidadMarca("CAMPSA", BLANCO, listOf(
        TrazoLogo("M5,3.5H19V11C19,16 15.5,19 12,20.5C8.5,19 5,16 5,11Z", 0xFFC8102E),
        TrazoLogo("M5,8.2H19V11.2H5Z", 0xFFFFCD00),
    )),
    // Dos puntas de flecha espalda con espalda: roja a la izquierda, azul a la derecha.
    IdentidadMarca("CARREFOUR", BLANCO, listOf(
        TrazoLogo("M10.8,4.5L3.3,12L10.8,19.5L10.8,14.8L8,12L10.8,9.2Z", 0xFFE30613),
        TrazoLogo("M13.2,4.5L20.7,12L13.2,19.5L13.2,14.8L16,12L13.2,9.2Z", 0xFF004E9F),
    )),
    // Pájaro: dos alas en arco, roja y verde.
    IdentidadMarca("ALCAMPO", BLANCO, listOf(
        TrazoLogo("M2.5,16Q7,1.5 12.8,14.5Q7.5,9.5 2.5,16Z", 0xFFE2001A),
        TrazoLogo("M11.4,14.5Q16,0.5 21.5,7.5Q16,7.5 11.4,14.5Z", 0xFF009B3A),
    )),
    // Surtidor negro con ventana (recortada en amarillo) y manguera en gancho.
    IdentidadMarca("PETROPRIX", 0xFFFFD100, listOf(
        TrazoLogo("M6,6Q6,4 8,4H12Q14,4 14,6V19H6ZM4.5,18.8H15.5V20.6H4.5Z", 0xFF1D1D1B),
        TrazoLogo("M7.5,6H12.5V10H7.5Z", 0xFFFFD100),
        TrazoLogo(
            "M14,7H17Q19,7 19,9V15.5Q19,17.2 17.6,17.2Q16.2,17.2 16.2,15.5V11.5H17.4V9.4" +
                "Q17.4,8.6 16.6,8.6H14Z",
            0xFF1D1D1B
        ),
    )),
    // Dos velas latinas, una tras otra.
    IdentidadMarca("Q8", 0xFF1F3F87, listOf(
        TrazoLogo("M4.5,18Q8.5,10.5 11.7,4.5V18Z", 0xFFFF7F00),
        TrazoLogo("M12.8,19.5Q16.2,12.5 19.5,6.5V19.5Z", 0xFFFF7F00),
    )),
    // Chevron blanco grueso.
    IdentidadMarca("AVIA", 0xFFE30613, listOf(
        TrazoLogo("M3.5,18.5L12,5L20.5,18.5L15.8,18.5L12,12.4L8.2,18.5Z", BLANCO),
    )),
    // Tres ondas blancas apiladas.
    IdentidadMarca("DISA", 0xFF003B7A, listOf(
        TrazoLogo(
            "M4,5.8Q6,3.8 8,5.8T12,5.8T16,5.8T20,5.8L20,8.2Q18,10.2 16,8.2T12,8.2T8,8.2T4,8.2Z" +
                "M4,10.8Q6,8.8 8,10.8T12,10.8T16,10.8T20,10.8L20,13.2Q18,15.2 16,13.2T12,13.2T8,13.2T4,13.2Z" +
                "M4,15.8Q6,13.8 8,15.8T12,15.8T16,15.8T20,15.8L20,18.2Q18,20.2 16,18.2T12,18.2T8,18.2T4,18.2Z",
            BLANCO
        ),
    )),
    // Gota blanca.
    IdentidadMarca("ESCLATOIL", 0xFF6CB33F, listOf(
        TrazoLogo("M12,3.5L17.03,11.23A6,6 0 1,1 6.97,11.23Z", BLANCO),
    )),
    // Disco blanco con una "e" roja.
    IdentidadMarca("EROSKI", 0xFFE2001A, listOf(
        TrazoLogo("M3.5,12A8.5,8.5 0 1,1 20.5,12A8.5,8.5 0 1,1 3.5,12Z", BLANCO),
        TrazoLogo("M17.6,12A5.6,5.6 0 1,0 16.29,15.6L14.45,14.06A3.2,3.2 0 1,1 15.2,12Z", 0xFFE2001A),
        TrazoLogo("M6.6,10.8H17.6V13H6.6Z", 0xFFE2001A),
    )),
    // Triángulo blanco hacia arriba.
    IdentidadMarca("VALCARCE", 0xFF0069B4, listOf(
        TrazoLogo("M12,4.5L20,18.5L4,18.5Z", BLANCO),
    )),
    // Elipse blanca con óvalo verde dentro.
    IdentidadMarca("TAMOIL", 0xFFED1C24, listOf(
        TrazoLogo("M3.5,12A8.5,6.2 0 1,1 20.5,12A8.5,6.2 0 1,1 3.5,12Z", BLANCO),
        TrazoLogo("M7,12A5,3.4 0 1,1 17,12A5,3.4 0 1,1 7,12Z", 0xFF009245),
    )),
    // Hoja blanca con nervio recortado en verde.
    IdentidadMarca("AGLA", 0xFF00A859, listOf(
        TrazoLogo("M5,19Q5,6 19,5Q19,18 5,19Z", BLANCO),
        TrazoLogo("M6.2,18.4L16.5,8.1L17,8.6L6.6,18.8Z", 0xFF00A859),
    )),
).associateBy { it.marca }

/** Alias: marcas que comparten identidad (Cepsa se renombró a Moeve). */
private val ALIAS = mapOf("MOEVE" to "CEPSA")

/** Identidad de una marca ya normalizada con `marcaDe`, o null si no hay aproximación. */
fun logoDe(marca: String): IdentidadMarca? = LOGOS[ALIAS[marca] ?: marca]

/** El mismo logo como ImageVector de 24×24 (el fondo lo pone el contenedor). */
fun IdentidadMarca.imageVector(): ImageVector =
    trazos.fold(
        ImageVector.Builder(
            name = "Logo$marca",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
    ) { builder, trazo ->
        builder.addPath(
            pathData = PathParser().parsePathString(trazo.path).toNodes(),
            fill = SolidColor(Color(trazo.color))
        )
    }.build()
