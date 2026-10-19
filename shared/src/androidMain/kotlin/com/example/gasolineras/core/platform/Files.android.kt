package com.example.gasolineras.core.platform

import java.io.File
import java.io.IOException

/**
 * `File.renameTo` is rename(2): atomic and, on Android (Linux), it replaces the destination if both are on the same
 * file system, which is the case for the temporary file next to the target. Works since API 1.
 *
 * If it returns false (another file system, or a desktop JVM like the one in the Windows tests, where rename does not
 * replace an existing destination) the file is copied and the source deleted. That path is no longer atomic: if it is
 * cut halfway through the copy the destination may be left incomplete, but the source stays intact.
 */
actual fun moveReplacing(origin: String, destination: String) {
    val source = File(origin)
    val a = File(destination)
    if (source.renameTo(a)) return
    if (!source.exists()) throw IOException("No existe $origin")
    source.copyTo(a, overwrite = true)
    if (!source.delete()) throw IOException("No se pudo borrar $origin tras copiarlo")
}
