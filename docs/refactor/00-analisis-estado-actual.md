# Refactor de arquitectura — Análisis del estado actual

> Rama: `refactor/arquitectura-kmp` (parte de `monolith-cottontail` @ `721aeb3`). Fecha: 2026-10-19.
> Alcance: Android + iOS. La web solo se **prepara** (límites limpios), no se toca.
> Memoria del proyecto: `.mobiai/brain/` (versionada). Grafo: `.mobiai/graph/` (regenerable, ignorado).

## 1. Qué es la app hoy

- 1 módulo Gradle (`:composeApp`) con `commonMain`, `androidMain`, `iosMain`, `commonTest`. ~16.000 líneas Kotlin en 113 ficheros.
- UI 100 % Compose Multiplatform (Material 3 Expressive). Android completo; iOS sin verificar en Mac (el README lo admite).
- Línea base: `./gradlew :composeApp:testDebugUnitTest` → **117 tests, 0 fallos** (1 min).

## 2. Librerías y versiones (de `gradle/libs.versions.toml`)

| Área | Librería | Versión repo | Nota verificada (fuentes en §6) |
|---|---|---|---|
| Lenguaje | Kotlin | 2.4.21 | 2.4.20 trae Swift export alpha, contexto de parámetros estable |
| Build | AGP / Gradle | 9.1.1 / 9.6.0 | El README dice AGP 9.4: está desfasado |
| UI | Compose Multiplatform | 1.12.1 | Existe 1.12.2 |
| UI | Material3 (KMP) | 1.12.0-alpha03 | Alpha; es la que acompaña a CMP 1.12 (Expressive) |
| Navegación | Navigation Compose (JetBrains) | 2.9.2 | CMP 1.12 trae 2.10.0-rc01; Navigation 3 KMP disponible desde CMP 1.10 |
| Ciclo de vida | lifecycle viewmodel/runtime-compose | 2.11.0 | Alineado con CMP 1.12 |
| Async | kotlinx-coroutines | 1.11.0 | — |
| Serialización | kotlinx-serialization json/protobuf | 1.11.0 | JSON (red, perfiles), ProtoBuf (caché) |
| E/S | kotlinx-io-core | 0.9.1 | Ficheros; **no hay `SystemFileSystem` en wasmJs** |
| Fechas | kotlinx-datetime | 0.7.1 | — |
| Red | Ktor client (okhttp / darwin) | 3.6.0 | — |
| Tema | MaterialKolor 5.0.1, Haze 2.0.1 | — | KMP |
| Android-only | osmdroid 6.1.20, play-services-location/ads, UMP, WorkManager 2.12.0, Glance 1.2.0 | — | Todo tras `expect/actual` o en `androidMain` |
| Tests | kotlin-test, coroutines-test | — | Sin Turbine, sin tests de UI |

No hay: DI, base de datos, logging, gestión de errores propia, análisis estático, cobertura.

## 3. Decisiones vigentes (heredadas)

1. **MVVM con `StateFlow`**; ViewModels creados con `viewModel { … }` en `App.kt`.
2. **DI manual**: clase privada `Dependencias` en `App.kt`, pasada por parámetros.
3. **Persistencia en ficheros** (`perfiles.json` con escritura atómica, `favoritas.json`, `repostajes.json`, `ajustes.txt`, caché ProtoBuf). Dos carpetas: `cacheDir` (descartable) y `ajustesDir` (usuario).
4. **Red**: Ktor devuelve `String`, el repositorio parsea. `expectSuccess = true`. Photon y OSRM públicos.
5. **Navegación** con rutas string y un `GasolinerasViewModel` compartido entre lista y detalle.
6. **Plataforma** por `expect fun @Composable rememberX()` (ubicación, mapas, anuncios, alertas, atrás, compartir).
7. **Módulo único con AGP 9 en modo legado** (`android.builtInKotlin=false`, `android.newDsl=false`).
8. **Código fuente en ASCII** con escapes `\uXXXX` (README); el código nuevo ya no lo respeta (p. ej. `App.kt`).

## 4. Problemas de arquitectura (medidos)

| # | Hallazgo | Evidencia |
|---|---|---|
| A1 | `domain` depende de `ui` | `domain/model/Perfil.kt` importa `ui.list.Filtros`, `Orden`, `RADIO_POR_DEFECTO_KM` |
| A2 | `data` depende de `ui` y `platform` | `PerfilesRepositorio` importa `ui.list.Orden` y `platform.moverReemplazando` |
| A3 | `ui` habla con `data` directamente | 15 ficheros de `ui` importan `data.*`; pantallas reciben `FavoritasRepositorio`, `RepostajesRepositorio`, `HistoricoRepository` |
| A4 | God-ViewModel | `GasolinerasViewModel` 597 líneas: descarga, filtro, orden, perfiles, ubicación, búsqueda, sugerencias |
| A5 | Lógica de negocio dentro de `ui` | `construirUiState` (filtro + orden + coste real + ahorro) vive en `ui/list` |
| A6 | Pantallas gigantes | `GasolinerasScreen` 1.719 líneas; `ContenidoDetalleGasolinera` 729; `RutaScreen` 643 |
| A7 | `App.kt` hace de raíz de composición, navegación, ciclo de vida y reglas de perfil | 507 líneas |
| A8 | Sin sistema de errores | 25 `runCatching/catch`; `e.message` llega al usuario; los fallos se convierten en `String`/`Boolean` |
| A9 | Segundo grafo de dependencias en Android | `AlertasWorker` construye su propio `HttpClient` + repositorios fuera de `App` |
| A10 | Persistencia atada a ficheros | `ListaPersistente` usa `SystemFileSystem` directo: sin interfaz, sin camino a web |
| A11 | Estado de UI que son reglas de negocio | `cambioDePerfil`, `marcarGuardado`, `reseteos`, `debeVolverAlPerfil` coordinados a mano entre `App.kt` y VM |
| A12 | Build | Módulo único + flags legado; se rompe con AGP 10 |
| A13 | Testing | Solo funciones puras y repos; 0 tests de ViewModel y de UI; sin `Turbine` |
| A14 | **iOS no compila hoy** | `:composeApp:compileKotlinIosSimulatorArm64` falla con 5 errores: `App.kt:289,297,344,345` (`SavedState.getString/getBoolean` no existen en KMP) y `Ubicacion.ios.kt:47` (`NSDate.timeIntervalSinceNow`). El compilador de klibs sí corre en Windows: sirve de puerta de verificación sin Mac (enlazar y ejecutar siguen necesitando Mac/Xcode). |

## 5. Referencia actual (documentación oficial, 2026-10)

- **AGP 9 + KMP**: el plugin KMP deja de ser compatible con `com.android.application`/`library` en el mismo módulo. El módulo compartido usa `com.android.kotlin.multiplatform.library` (bloque `kotlin { androidLibrary { … } }`) y la app Android pasa a un módulo propio `androidApp`. Gradle ≥ 9.1. `debugImplementation` pasa a `androidRuntimeClasspath`. Estructura oficial: `composeApp` (compartido) + `androidApp` + `iosApp`.
- **Compose Multiplatform 1.12.2**: Skia M150; iOS con scroll de listas más fluido; Material3 sigue en `1.12.0-alpha03`; Navigation 2.10.0-rc01; Navigation3 1.2.0-rc01; lifecycle 2.11.0.
- **Navigation 3 (KMP)**: soportado en Android, iOS, escritorio y web desde CMP 1.10 (`org.jetbrains.androidx.navigation3:navigation3-ui`). Rutas `@Serializable : NavKey`; en no-JVM hay que registrar las rutas con `SavedStateConfiguration`/`SerializersModule`. Es "más reescritura que migración". El back stack es tuyo.
- **Kotlin 2.4.x**: context parameters y explicit backing fields estables; Swift export alpha (sealed → enum exhaustivo, `Flow` → `AsyncSequence`); `watchosArm32` deprecado.
- **DI en KMP**: Koin 4.2.2 (runtime, service locator con DSL, `koin-core-viewmodel` KMP); Metro 1.4.5 (plugin de compilador, validación en compilación, KMP, probado con Kotlin 2.5-Beta1; advierte que los plugins de compilador no son API estable); `kotlin-inject-anvil` en mantenimiento.
- **Persistencia**: DataStore KMP 1.2.x (preferencias, Android+iOS+desktop; sin web). Room KMP ahora como `androidx.room3` (3.1.0-alpha01 en la doc, driver `BundledSQLiteDriver`). SQLDelight sigue siendo la opción SQL-first madura.
- **Arquitectura Android (oficial)**: UI → (dominio opcional) → datos; flujo unidireccional; fuente única de verdad; el dominio solo cuando aporta (lógica compleja o reutilizada); ViewModel como state holder cuyo ciclo de vida es el de la pantalla.
- **Calidad**: Kover 0.9.8; detekt/ktlint (sin fuente primaria que confirme detekt 2.0 → verificar al adoptarlo).

## 6. Fuentes

- JetBrains, [Migrating to AGP 9 with the Android-KMP library plugin](https://kotlinlang.org/docs/multiplatform/multiplatform-project-agp-9-migration.html)
- JetBrains, [What's new in Compose Multiplatform 1.12](https://kotlinlang.org/docs/multiplatform/whats-new-compose-112.html)
- JetBrains, [Navigation 3 in Compose Multiplatform](https://kotlinlang.org/docs/multiplatform/compose-navigation-3.html)
- JetBrains, [What's new in Kotlin 2.4.20](https://kotlinlang.org/docs/whatsnew2420.html) y [Kotlin 2.4.0](https://blog.jetbrains.com/kotlin/2026/06/kotlin-2-4-0-released/)
- Android, [Room para KMP](https://developer.android.com/kotlin/multiplatform/room), [DataStore para KMP](https://developer.android.com/kotlin/multiplatform/datastore), [Guía de arquitectura](https://developer.android.com/topic/architecture)
- [Metro](https://zacsweers.github.io/metro/latest/) y sus [releases](https://github.com/ZacSweers/metro/releases); [Koin releases](https://github.com/InsertKoinIO/koin/releases)
