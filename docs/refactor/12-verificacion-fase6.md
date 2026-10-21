# Verificación de la Fase 6 — Cimientos (2026-10-19)

> Rama `refactor/arquitectura-kmp`. Objetivo: errores como tipo, repositorios detrás de interfaces, inyección con Koin, ajustes en DataStore, y reloj e ids inyectables.

## Qué se ha hecho (un commit por tanda)

| Tanda | Detalle |
|---|---|
| Errores | `AppError` (sellada, 8 casos: red, servidor, respuesta no válida, sin datos, ubicación, origen desconocido, ruta no encontrada, desconocido) y `AppError.asString()` con los primeros recursos de `composeResources/values/strings.xml`. `runSuspendCatching` y `rethrowIfCurrentCoroutineCancelled` en `core/utils`; `toNetworkError()` y `translateNetworkErrors` en `core/network` traducen Ktor, E/S y serialización. Repositorios y APIs lanzan `AppError`; los ViewModels guardan `AppError?` (nunca `e.message`) |
| Tests de red | `ktor-client-mock` (solo tests, aprobada por el usuario) con `TestHttpClient`: 500, 404, fallo de red, cuerpo roto, caché caducada con red caída, sin ruta, búsqueda de lugares |
| Interfaces | `StationRepository`, `HistoryRepository`, `FavoritesRepository`, `RefuelsRepository`, `ProfilesRepository`, `RoutePlanner` y `UserPreferencesRepository` en el dominio; las clases actuales son `*Impl`. Los ViewModels y pantallas solo conocen interfaces. `ReloadableList` comparte `items`/`reload` |
| Koin 4.2.2 | Plugin de compilador 1.2.1, `initKoin` en `commonMain`, un módulo por funcionalidad en `core/di/modules` y `platformModule` (expect/actual: `AppDirectories`, almacenamiento de DataStore). Sustituye a la clase `Dependencias`; queda `AppDependencies` como paquete transitorio. El worker de alertas obtiene sus repositorios de Koin. `RouteViewModel` recibe el combustible con `parametersOf` |
| DataStore 1.3.0-rc01 | `UserPreferencesRepositoryImpl` con almacenamiento okio, manejador de corrupción y primera lectura bloqueante (`runBlockingAtStartup`, solo para el tema). Sustituye al fichero `settings.txt` (sin migración) |
| Reloj e ids | `Clock` inyectado (`LocalClock` en composables, `FakeClock` en tests), `IdGenerator` y `Clock.localNow()`; sin `Clock.System` en la lógica salvo el binding de Koin y el valor por defecto de `LocalClock` |
| Kermit 2.2.0 | Registro en la capa de datos y de anuncios (sustituye a `android.util.Log`) |

## Puertas

| Puerta | Resultado |
|---|---|
| `./gradlew :shared:testAndroidHostTest` | **162 tests, 0 fallos** (tres ejecuciones seguidas con `--rerun`) |
| `:shared:detekt`, `:androidApp:assembleDebug`, compilación de iOS (4 tareas) | OK |
| Koin en compilación | Quitando un binding el build de iOS falla con `KOIN-D002` (comprobado); `AppModuleGraphTest` ejecuta `verify()` |
| Emulador | Arranca con el grafo real, la lista carga, y el tema Oscuro elegido en Ajustes **sobrevive a un reinicio** (el primer fotograma ya sale oscuro); se crea `user_preferences.preferences_pb` |

## `ArchitectureTest`

Dos reglas nuevas: ningún `runCatching` de la biblioteca estándar y ningún `catch` amplio sin `rethrowIfCurrentCoroutineCancelled`. Quedan 5 `runCatching` de lectura de ficheros que no son `suspend` (`PersistentList`, `StationCache`, `ProfilesRepositoryImpl`); desaparecen con Room (Fase 9). `core/di` está exento de la regla «core no importa funcionalidades» (es la raíz de composición).

## Hallazgos

- **DataStore y Windows:** con el almacenamiento por fichero de la JVM, la segunda escritura falla en Windows (`File.renameTo` no sustituye). El almacenamiento okio (`OkioStorage`) lo resuelve y es el que usa `IoTInventoryApp`.
- **`runTest` y DataStore:** la primera lectura bloquea el hilo, así que los tests usan un `Dispatchers.Default` real y esperan en tiempo real.
- **Koin y KMP:** `GlobalContext` es solo JVM; en `commonMain` se usa `KoinPlatform.getKoinOrNull()`.

## Pendiente y decisiones

- `AndroidAppConfig` (IDs de AdMob e icono de notificación) sigue como pieza transitoria: se sustituirá cuando se rediseñe la plataforma de anuncios.
- `AppDependencies` y los repositorios que aún reciben las pantallas desaparecen en las Fases 7–8.
- No se han añadido `ContentNegotiation` ni `HttpRequestRetry` de Ktor (opcionales); las cadenas de usuario siguen mayoritariamente en el código y pasan a recursos por funcionalidad.
- El worker de alertas necesita probarse con una bajada de precio real en el emulador.
