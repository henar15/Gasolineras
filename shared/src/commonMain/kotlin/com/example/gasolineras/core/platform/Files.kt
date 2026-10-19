package com.example.gasolineras.core.platform

/**
 * Mueve [origen] a [destino] sustituyendo al destino si ya existe. Es lo que usan los repositorios para
 * escribir de forma atómica (fichero temporal y luego mover).
 *
 * No se usa `SystemFileSystem.atomicMove` en Android: kotlinx-io tira de su artefacto JVM, que necesita
 * `java.nio.file.Files` (API 26+), y en Android 7.0/7.1 (API 24-25) lanza UnsupportedOperationException.
 *
 * @throws kotlinx.io.IOException si no se ha podido mover.
 */
expect fun moveReplacing(origin: String, destination: String)
