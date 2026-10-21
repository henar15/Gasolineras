# Verificación de la Fase 9 — Room 3 (2026-10-20)

> Rama `refactor/arquitectura-kmp`. Objetivo: perfiles, favoritas y repostajes en Room 3 con el contrato de `AGENTS.md` §5 (lecturas con `Flow`, escrituras `suspend` que lanzan `AppError`), sin importador ni migraciones. Plan: `docs/plans/2026-10-20-fase9-room3.md`.

## Qué se ha hecho (un commit por tanda)

| Tanda | Commit | Detalle |
|---|---|---|
| 9.1 Infraestructura | `a6df987` | Catálogo (`ksp` 2.3.12, `room3` 3.0.3, `sqlite` 2.7.1), plugins, `kspAndroid`/`kspIosArm64`/`kspIosSimulatorArm64`, `room3 { schemaDirectory }`, `-Xexpect-actual-classes`, tarea `extractSqliteHostNative` para los tests de host. `core/database/AppDatabase` (`BundledSQLiteDriver`, `Dispatchers.IO`, `fallbackToDestructiveMigration(dropAllTables = true)` solo en desarrollo), builders en `platformModule` (Android: `Context`; iOS: ruta), `databaseModule` |
| 9.2 Repostajes | `ea14b5f` | `RefuelEntity`/`RefuelDao`; `AppError.StorageFailure` (+ texto); helper `writing {}` que traduce lo que lance Room; `RefuelsViewModel` con `loading` y `error` (el borrador vuelve si falla el guardado), `GarageViewModel`, `ErrorSnackbarEffect` y `snackbarHost` en `ToolScreen` |
| 9.3 Favoritas | `d14864c` | `FavoriteEntity`/`FavoriteDao` (`toggle` = una transacción; orden de inserción por `rowid`); desaparece `reload()` (Room invalida en proceso: el *worker* y la pantalla comparten la base); `FavoritesViewModel` con `listLoaded` y `writeError`; la ficha muestra el error de guardar una favorita; `AlertsWorker` lee con `first()` |
| 9.4 Perfiles | `8cbcc0b` | `ProfileEntity` plana (un campo por columna, marcas en JSON) y `ProfileDao` con transacciones (`seedIfEmpty`, `activate`, `insertAndActivate`, `replace`, `deleteKeepingOne`). Contrato nuevo: `createAndActivate`, `refreshAndActivate`, `refresh`, `activate`, `delete`. `ProfileEditorViewModel` con `ScreenOpened` (ya no lee en el constructor), `loading`, `saving` y `error`; Garage, Repostajes, GLP, Ruta y Explorar adaptados al `Flow` |
| 9.5 Limpieza | este commit | Fuera `PersistentList`, `ReloadableList`, `Files.*` y `moveReplacing`; `StationCache.read` captura solo `IOException`/`NumberFormatException`; `decodePolyline` pasa a `core/utils/Polyline.kt` (lo usaba `core/network`); línea base de detekt a 196; `ArchitectureTest` con la lista de excepciones **vacía** |

## Decisiones de la fase

- **Una operación = una transacción**: Room emite una vez por transacción confirmada. `activate(create(...))` y `refresh` + `activate` mostrarían un estado intermedio (coche nuevo sin activar) a quien sigue el perfil activo —el fallo de la Fase 8, que borraba la exploración—, así que el contrato ofrece `createAndActivate` y `refreshAndActivate`. Un test de host comprueba que ninguna emisión intermedia rompe la invariante.
- **El perfil por defecto se siembra antes de que nada llegue a los consumidores** (`onStart { seedIfEmpty }`, atómico) y el flujo descarta listas vacías (`Profiles.active` lanza con una lista vacía).
- **Sin lectura bloqueante de Room al arrancar** (eso se reservó a los ajustes): los ViewModels arrancan en estado de carga (`loading`, `listLoaded`, `profiles = null`) y las pantallas lo muestran como «cargando», no como «vacío».
- **El estado de carga de cada pantalla es suyo**: Explorar ya admitía `profiles = null`; Garage lo ignora hasta tener coches; el editor no muestra el formulario hasta leer el coche.
- **Errores de escritura = estado**: `StorageFailure` llega a `UiState.error` (o `writeError`) y se muestra una vez en un `Snackbar` (`ErrorSnackbarEffect`), con evento `ErrorDismissed`. Explorar reutiliza su `error` y descarta el aviso «guardado» si la escritura falla.
- **Navegación tras escritura**: el editor sale solo cuando la escritura terminó (`finished`), porque si saliera antes se limpiaría el ViewModel y se cancelaría la escritura. `saving` ignora los toques mientras tanto.
- **Lecturas fallidas** (Room corrupto, disco lleno al sembrar) no se capturan: la app falla en vez de seguir con datos falsos. Si se quiere degradar, es una tarea aparte.
- `fallbackToDestructiveMigration` solo actúa al cambiar el número de versión; en desarrollo se subió la versión en cada tanda (1 → 3). **Antes de una release hay que quitarlo y escribir migraciones** (comentado en `AppDatabase.kt`).

## Cambios de comportamiento y tests retirados

| Cambio | Detalle |
|---|---|
| Datos antiguos | `profiles.json`, `favorites.json` y `refuels.json` se abandonan sin importar (no hay usuarios) |
| Pruebas de lectura tolerante | Desaparecen los 6 tests de `ProfilesRepositoryTest` basados en ficheros (JSON corrupto, copia `.corrupt-…`, enums inválidos, escritura atómica, `moveReplacing`): con SQLite no aplican. Los casos que sí aplican (crear/activar, no borrar el último, activo borrado, nombre recortado, perfil por defecto) están ahora en `androidHostTest` con Room |
| Orden de favoritas | Por inserción (`rowid`), igual que antes |

## Puertas

| Puerta | Resultado |
|---|---|
| `./gradlew :shared:testAndroidHostTest` | **341 tests, 0 fallos**; tres pasadas con `--rerun-tasks` en verde |
| `:shared:detekt` | OK; línea base en **196** hallazgos |
| `compileKotlinIosSimulatorArm64`, `compileKotlinIosArm64`, `compileIosMainKotlinMetadata`, `compileTestKotlinIosSimulatorArm64` | OK (KSP de Room en los dos destinos de iOS) |
| `:androidApp:assembleDebug` | OK |
| `AppModuleGraphTest` | `verify()` con `RoomDatabase.Builder` como tipo externo |
| `ArchitectureTest` | **Lista de excepciones vacía** |
| Emulador (Pixel 9a, instalación limpia en cada tanda) | Repostajes: alta, listado, resumen en Mi coche y persistencia tras reiniciar. Favoritas: marcar desde la ficha, aparece en Favoritas con precio, persiste tras reiniciar, borrar muestra el estado vacío. Perfiles: coche por defecto sembrado, crear «Furgo» (queda activo), activar el otro, persistir tras reiniciar, borrar desde el editor con confirmación |

## Sin verificar / pendiente

- **Room en iOS en ejecución**: solo compila (KSP incluido). La base y el driver incluido en un dispositivo se prueban con el `.ipa`.
- **Forzar un fallo de Room en el emulador**: los errores de escritura se cubren con tests de ViewModel (fakes con interruptor de fallo) y de repositorio (base cerrada), pero no se han provocado en la app.
- **Notificación de bajada de precio y `AlertsWorker`**: el worker ya no recarga; se lee con `first()` y escribe con `refresh`. Compila y su lógica no cambia, pero no se ha ejecutado en el emulador.
- **Prueba de rendimiento del primer fotograma**: sin lectura bloqueante, Explorar pinta «cargando» hasta la primera emisión de perfiles (milisegundos en el emulador). No se ha medido en un dispositivo lento.
- Una pasada de tests falló una vez por `UncaughtExceptionsBeforeTest` (excepción sin capturar de otro test) al ejecutarse junto con el resto de tareas; no se reprodujo en nueve pasadas posteriores. Si reaparece, mirar primero las corrutinas de Room de los tests de `androidHostTest`.
- **Dependencias nuevas** (aprobadas en el plan): KSP, `room3-runtime`/`room3-compiler`, `sqlite-bundled` (+ `sqlite-bundled-jvm` solo para tests de host) y el plugin `androidx.room3`.
