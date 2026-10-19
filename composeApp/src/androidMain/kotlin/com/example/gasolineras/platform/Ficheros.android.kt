package com.example.gasolineras.platform

import java.io.File
import java.io.IOException

/**
 * `File.renameTo` es rename(2): atómico y, en Android (Linux), sustituye al destino si están en el mismo
 * sistema de ficheros, que es lo que pasa con el temporal junto al fichero. Funciona desde API 1.
 *
 * Si devuelve false (otro sistema de ficheros, o una JVM de escritorio como la de los tests en Windows,
 * donde rename no sustituye a un destino que existe) se copia y se borra el origen. Esa vía ya no es
 * atómica: si se corta a mitad de la copia el destino puede quedar a medias, pero el origen sigue intacto.
 */
actual fun moverReemplazando(origen: String, destino: String) {
    val de = File(origen)
    val a = File(destino)
    if (de.renameTo(a)) return
    if (!de.exists()) throw IOException("No existe $origen")
    de.copyTo(a, overwrite = true)
    if (!de.delete()) throw IOException("No se pudo borrar $origen tras copiarlo")
}
