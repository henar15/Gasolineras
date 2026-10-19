# Verificación de la Fase 1 (2026-10-19)

> Plan: `docs/plans/2026-10-19-fase1-modulos-agp9.md`. Rama `refactor/arquitectura-kmp`. Todo lo siguiente se ejecutó en esta sesión, con salida real.

## Commits de la fase

| Commit | Contenido |
|---|---|
| `91cdbb2` | Gradle 9.8.1, AGP 9.4.1, CMP 1.12.2 y play-services-location 21.4.0 |
| `6ae99c2` | kotlinx-serialization 1.12.0-RC |
| `a66f15f` | kotlinx-datetime 0.8.0 |
| `dc7d591` | Desacoplo de alertas y anuncios de `MainActivity`, `R` y `BuildConfig` (`AndroidAppConfig`, `GasolinerasApplication`) |
| `c359de8` | Separación en `:androidApp` y `:shared` (plugin de librería de AGP 9, sin los *flags* de compatibilidad) |

## Puertas

| Puerta | Resultado |
|---|---|
| `./gradlew :shared:testAndroidHostTest` | **117 tests, 0 fallos, 0 errores** (los mismos que la línea base) |
| `./gradlew :androidApp:assembleDebug` | `BUILD SUCCESSFUL`; APK de 24,9 MB |
| `./gradlew :shared:compileKotlinIosSimulatorArm64` | `BUILD FAILED` con **exactamente los mismos 5 errores** de antes (`App.kt:289,297,344,345` y `Ubicacion.ios.kt:47`); sin regresiones. Se arreglan en la Fase 2 |
| Referencias de lo compartido a la app (`MainActivity`, `BuildConfig`, `R`) | Ninguna |

Los tests se volvieron a ejecutar tras cada subida de versión (resultados con marca de tiempo posterior al cambio). Las subidas de `kotlinx-serialization 1.12.0-RC` y `kotlinx-datetime 0.8.0` no obligaron a tocar ningún test.

Incidencia durante la ejecución: un `sed` demasiado amplio modificó también la línea de la librería `play-services-location` del catálogo; se detectó con `git diff` antes de compilar y se restauró.

## Prueba manual en el emulador (Pixel_9a, build de depuración, ubicación fijada en Madrid)

| Comprobación | Resultado |
|---|---|
| Arranque, mapa del IGN y punto de ubicación | Correcto |
| Descarga de precios y lista (209 gasolineras desde 1,659 €/L) | Correcto |
| Mapa con píldoras de precio y logos, ficha de estación | Correcto |
| Formulario de consentimiento de anuncios (UMP, IDs de prueba) | Aparece: `Anuncios.iniciar` y `AndroidAppConfig.ads` funcionan |
| Acción directa `MAS_BARATA` (`am start -a …MAS_BARATA`) | Ordena por «Barata» |
| Acción `FAVORITAS` | Abre «Favoritas y alertas» |
| Acceso directo (`mas_barata`) y receptor del widget | Registrados en el sistema (`dumpsys shortcut`, `dumpsys appwidget`) |
| Alerta de precio: favorita con umbral, ejecución del `AlertasWorker` | Notificación «PLENERGY: 1,709 €/L — Gasolina 95 E5 en Ajalvir ha bajado de 2,209 €/L», icono monocromo de surtidor (`AndroidAppConfig.notifications`), favorita marcada como avisada |
| Tocar la notificación | Abre «Favoritas y alertas» (`getLaunchIntentForPackage` + `AppIntentActions.FAVORITES`) |
| Excepciones en `logcat` (`AndroidRuntime:E`) | Ninguna |

**No comprobado visualmente:** el widget colocado en la pantalla de inicio, el banner de anuncios, la rotación y el modo oscuro. Los dos primeros solo se verificaron a nivel de registro en el sistema.

## Observaciones

- `MAS_BARATA` solo cambia el orden y no navega a Explorar si se está en otra pantalla (comportamiento anterior, no una regresión).
- WorkManager no ejecuta un trabajo periódico forzado antes de su hora programada; para repetir la prueba hubo que borrar los datos de la app y reabrir favoritas (la primera ejecución sí es inmediata).
