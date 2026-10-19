package com.example.gasolineras.core.platform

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
actual fun moveReplacing(origin: String, destination: String) {
    val source = File(origin)
    val a = File(destination)
    if (source.renameTo(a)) return
    if (!source.exists()) throw IOException("No existe $origin")
    source.copyTo(a, overwrite = true)
    if (!source.delete()) throw IOException("No se pudo borrar $origin tras copiarlo")
}
