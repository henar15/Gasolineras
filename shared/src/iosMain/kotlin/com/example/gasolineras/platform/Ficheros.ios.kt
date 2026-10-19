package com.example.gasolineras.platform

import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

/** En Apple, kotlinx-io 0.9.1 hace rename(2): atómico y sustituye al destino si existe. */
actual fun moverReemplazando(origen: String, destino: String) {
    SystemFileSystem.atomicMove(Path(origen), Path(destino))
}
