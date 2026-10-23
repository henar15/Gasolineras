# Plan: aviso visible cuando falla una lectura de Room (R4b)

Rama `fix/aviso-lectura-room` (desde `origin/master` `6cd2c3e`, sin `push`). Bloque R4b de `docs/hoja-de-ruta.md`.
**Estado: pendiente de aprobación; no se ha tocado código.** El usuario ya eligió la forma del aviso (banner discreto,
sin bloquear, con «Reintentar»); este plan decide el resto y deja señaladas las decisiones D1–D4.

## Punto de partida (verificado en el código)

- `reading()` (`core/database/StorageErrors.kt`) está en tres repositorios: `FavoritesRepositoryImpl.items`,
  `RefuelsRepositoryImpl.items` y `ProfilesRepositoryImpl.profiles`. Ante un fallo registra, emite un valor de reserva
  si no había llegado ninguno (lista vacía; coche por defecto sin guardar) y **termina**.
- Como el flujo termina, hoy no hay forma de «volver a lanzar la lectura»: quien lo recoge (`stateIn` de un
  ViewModel) ya no recibe nada más hasta que el ViewModel se destruye. El reintento obliga a cambiar `reading()`.
- Consumidores de esos tres flujos: Explorar, Garage, Editor, Repostajes, GLP, Ruta, Favoritas, Ficha y el
  `AlertsWorker`. Los contratos (`items`/`profiles`) son `Flow<List<…>>` sin lugar para un error.
- `AppError.StorageFailure` dice «guardar» (`error_storage`); para una lectura el texto no sirve.
- Raíz de la UI: `App.kt` (ya resuelve `SettingsViewModel` y `ExploreViewModel` de la actividad y dibuja
  `AppNavigation` sobre un `Surface`).

## Decisiones

### D1. Dónde vive el estado del aviso (la que pidió el usuario)
- **A. Por pantalla**: `readError: AppError?` en el `UiState` de cada pantalla que lee (~8) y un banner en cada una.
  + es el patrón de las escrituras (`UiState.error`). − hay que cambiar los contratos de tres repositorios para que
  puedan comunicar el fallo (o devolver un `Result` por emisión), tocar ~8 ViewModels y ~8 pantallas, y el mismo fallo
  saldría repetido en cada pantalla que se abre; R8 rehace las pantallas y lo rehará todo.
- **B. Compartido, un único aviso en la raíz (recomendada)**: los repositorios cuentan el fallo en un monitor único
  (`ReadFailureMonitor`, detrás del puerto de dominio `StorageReads`) y un `StorageBannerViewModel` de la raíz lo
  expone como `AppError?`. + un solo ViewModel, un solo banner y un solo reintento para toda la app; los contratos de
  los repositorios y los demás ViewModels **no cambian**; el aviso sale una sola vez sea cual sea la pantalla. −
  introduce un estado compartido nuevo (lo que la hoja de ruta llamaba «B») y el aviso no dice qué pantalla/dato
  falló (basta: el texto habla de «tus datos guardados»); el banner flota sobre cualquier pantalla (ver D4).
- **C. Por repositorio** (un aviso por tipo de dato). + dice qué dato falló (coches, favoritas o repostajes). − tres banners posibles a la vez; no aporta nada al usuario.

### D2. Cómo se reintenta (el flujo termina hoy)
- **A. `reading()` deja de terminar: tras un fallo espera una señal de reintento del monitor y vuelve a recoger la
  fuente (recomendada).** + los consumidores no cambian: simplemente reciben el valor bueno cuando llega (y el valor
  de reserva se sustituye por los datos reales); el reintento es de verdad una nueva lectura (en `profiles` repite
  también la siembra del coche por defecto). − `reading()` pasa de «registra y termina» a «registra y espera»:
  un colector queda suspendido (barato; se cancela con su ámbito) y los tests de fin de flujo cambian.
- **B. Los ViewModels vuelven a suscribirse** (un evento que reinicia `stateIn`). + `reading()` sigue siendo «registra y termina», sin cambiar su contrato. − obliga a tocar todos los
  consumidores; descartada.

### D3. Qué error guarda el estado
- **A. Nuevo `AppError.StorageReadFailure` (recomendada)**: clase final, texto propio «No se pudieron leer tus datos
  guardados.»; la UI lo traduce en el `when` exhaustivo de `AppError.asString()` (que obliga a añadirlo).
- **B. Reutilizar `StorageFailure`**. + ninguna clase de error nueva ni rama nueva en el `when`. − `error_storage` habla de guardar; habría que cambiar su texto y perder la
  precisión de las escrituras.

### D4. Dónde se dibuja el banner
- **A. Tarjeta superpuesta abajo, sobre la barra de navegación del sistema, con animación de entrada/salida
  (recomendada)**: como un snackbar persistente: no empuja el contenido ni cambia los márgenes que cada pantalla ya
  calcula, y deja libre la búsqueda de arriba. − puede cubrir un poco la lista/hoja del mapa de Explorar y el FAB
  mientras dure el fallo (solo con la base ilegible).
- **B. Franja fija arriba** (la app la reserva en un `Column`). + nunca tapa contenido. − las pantallas gestionan los *insets* por su cuenta
  (borde a borde) y habría que coordinar ambos; empuja todo el contenido.
- **No se añade botón de cerrar** (no estaba en lo aprobado): el banner desaparece solo cuando una lectura vuelve a
  funcionar o cuando nadie está leyendo (ver abajo). Si estorba en dispositivo, «Ocultar» es un cambio pequeño.

## Comprobación de que los consumidores no cambian (hecha)

`grep` en `commonMain`, `androidMain`, `iosMain` y `androidApp`: ningún consumidor de `FavoritesRepository.items`,
`RefuelsRepository.items` o `ProfilesRepository.profiles` depende de que el flujo **termine** (ni `toList`, `last`,
`single` ni `count`). Todos usan `combine(...)`/`collect` dentro de `stateIn`/`launch`, o `first()` (Explorar 497/507/
512, Favoritas 85/90, Editor 161/183, Repostajes 110/111 y `Alerts.android.kt:100`). `first()` recibe el valor de
reserva, que se emite **antes** de esperar el reintento, así que no se cuelga; al cancelarse retira su token.
`combine` ya no termina nunca tras un fallo (antes terminaba cuando terminaban todas sus fuentes): sin efecto, porque
Room nunca completa el flujo.

## Diseño

```
FavoritesRepositoryImpl ┐                      core/domain/StorageReads (puerto, Kotlin puro)
RefuelsRepositoryImpl   ├─ reading(what, monitor) ──► core/database/ReadFailureMonitor (implementa StorageReads)
ProfilesRepositoryImpl  ┘                                   │ failure: StateFlow<AppError.StorageReadFailure?>
                                                            ▼
                              core/ui/StorageBannerViewModel  ── uiState: StorageBannerUiState(error: AppError?)
                                       │  onEvent(StorageBannerEvent.RetryClicked)  → StorageReads.retry()
                                       ▼
                              App.kt: StorageReadBanner(error, onRetry) sobre AppNavigation (core/ui/components)
```

- `ReadFailureMonitor`: guarda el conjunto de *colectores que están fallando ahora* (un token por recogida, no por
  nombre), de modo que dos pantallas que recogen el mismo repositorio cuentan por separado y un colector cancelado
  (pantalla cerrada, `WhileSubscribed`) se retira solo: el banner no se queda colgado si ya nadie lee. `failure`
  es `StateFlow<AppError.StorageReadFailure?>` (nulo si el conjunto está vacío). `retry()` incrementa un contador
  (`StateFlow<Int>`) que despierta a los colectores que esperan. No es un `Channel` ni un `SharedFlow` hacia la UI.
- `reading(what, monitor, fallback)` (con un indicador propio de «valor de reserva ya ofrecido» aparte de «ha llegado
  un valor»: un segundo fallo no repite la reserva): bucle «recoger la fuente; al primer valor, retirar mi token; ante fallo,
  registrar, emitir el valor de reserva si no había llegado ninguno, poner mi token y esperar a que el contador cambie
  respecto al de antes de recoger; repetir». Si la fuente termina sin fallo, termina. La cancelación pasa intacta
  (`rethrowIfCurrentCoroutineCancelled()` antes de cualquier `catch (Exception)`, `finally` retira el token).
- `StorageBannerViewModel(reads: StorageReads)` en `core/ui/` (`ArchitectureTest` lo clasifica como capa UI: solo
  prohíbe Ktor, Room, DataStore y kotlinx-io; y `core` puede importar de `core/domain`; es transversal, no es de una
  funcionalidad): `uiState` con `stateIn(WhileSubscribed(5_000))`; **solo `onEvent`
  público**; sin trabajo en `init`; el estado guarda `AppError?`, nunca texto.
- Koin: `single { ReadFailureMonitor() }` enlazado a `StorageReads` en `databaseModule`; los tres repositorios lo
  reciben; `viewModelOf(::StorageBannerViewModel)` en un módulo de núcleo. El plugin de Koin y `verify()` validan el
  grafo.
- Texto en `composeResources/values/strings.xml`: `error_storage_read` y `storage_read_retry` («Reintentar»). Sin
  literales en la UI.
- Estética (skill `compose-ui-feel`): `Surface` con `colorScheme.errorContainer`/`onErrorContainer`, forma de
  `MaterialTheme.shapes`, tipografía `bodyMedium`, botón de texto ≥ 48 dp, `liveRegion` para lectores de pantalla;
  entrada/salida con `AnimatedVisibility` y especificaciones de `MaterialTheme.motionScheme`
  (`fastSpatialSpec`/`fastEffectsSpec`), sin `spring(...)` suelto, sin `fontWeight` ni `.sp`.

## Tareas (TDD, un commit por tarea, subagentes en serie)

Cada tarea: test rojo visto fallar → código → verde. Gradle siempre con el candado del PC.

- [x] 1. **Monitor y `reading()` con reintento.** Tests en `ReadFailureTest` y nuevo `ReadFailureMonitorTest`
  (Turbine, `runTest`, fuentes que se hacen fallar/arreglar con un interruptor): fallo sin valores previos → valor de
  reserva + `failure` activo; **reintento correcto** → nuevo valor y `failure` nulo; **fallo repetido** → sigue activo y
  no se emite otro valor de reserva; fallo tras valores → se conserva el último; dos colectores fallando → se retira
  uno y el aviso sigue; colector cancelado mientras espera → retirado; cancelación no emite reserva. Código:
  `AppError.StorageReadFailure`, `core/domain/StorageReads`, `core/database/ReadFailureMonitor`, `reading()` nuevo.
- [x] 2. **Repositorios y DI.** Tests: los tres repositorios, con DAO falso conmutable, avisan al monitor y se
  recuperan al reintentar (favoritas, repostajes y coches; en coches, tras arreglar el DAO el reintento repite la
  siembra y emite los coches reales, no el de reserva). Código: constructores con el monitor, `databaseModule`,
  tests de `androidHostTest` que construyen los repositorios.
- [x] 3. **`StorageBannerViewModel`.** Tests con `FakeStorageReads` (a mano, `MutableStateFlow` + contador de
  reintentos): sin fallo → `error = null`; con fallo → `AppError.StorageReadFailure`; `RetryClicked` llama a
  `retry()`; tras el reintento correcto vuelve a nulo; fallo repetido → sigue. Código: ViewModel, eventos, estado,
  módulo Koin.
- [x] 4. **Banner y texto.** `AppError.asString()` (rama nueva), recursos, `StorageReadBanner` sin estado con
  `@Preview`, enganche en `App.kt` (overlay inferior con `AnimatedVisibility`). Comprobaciones: `ArchitectureTest`
  (sin literales), `verify()` de Koin, compilación Android e iOS. Sin test de UI (pendiente en §11 de `AGENTS.md`).
- [x] 5. **Documentación.** Casilla R4b y resultado en `docs/hoja-de-ruta.md`; `AGENTS.md` §5 (`reading()` ya no
  termina; el aviso) y línea base de tests; traspaso `docs/handoff/2026-10-23-r4b-aviso-lectura.md`;
  `mobiai brain save` de D1–D4 si el usuario las confirma.
- [x] 6. **Verificación final** tras el último cambio: `./gradlew :shared:testAndroidHostTest --rerun-tasks` ×3,
  `:shared:detekt`, puerta de iOS y `:androidApp:assembleDebug`.

## Notas de ejecución (para los subagentes, que arrancan en frío)

- **Directorio de trabajo**: `C:/Users/Tidop/Desktop/GasolinerasKMP/.claude/worktrees/aviso-lectura-room` (rama
  `fix/aviso-lectura-room`). Editar y ejecutar Gradle **solo ahí**. El directorio de la sesión
  (`refactor-arquitectura`) lo usa otra sesión (R6b): no tocarlo. Sin `isolation: worktree`.
- **CodeGraph indexa el otro directorio**, no este: su código puede ser de R6b o estar desfasado. Leer los ficheros
  con `Read` por ruta absoluta de este worktree y no editar a partir de la salida de CodeGraph.
- `local.properties` (ignorado por git, copiado del checkout principal) ya está en este worktree; no se añade al
  commit. Con el candado de Gradle del PC en cada ejecución.
- Solo `git add` de ficheros concretos; commits locales con prefijo y `Co-Authored-By`; sin `push`, PR ni merge.

## Riesgos y lo que no se podrá comprobar aquí

- Apariencia, posición (D4) y solapes del banner **en dispositivo**; sin test de UI.
- **Base corrupta real**: los tests la simulan con DAO falsos que lanzan; con un fichero `gasolineras.db` ilegible
  de verdad (y la siembra/`BundledSQLiteDriver`) solo se prueba a mano: sobrescribir el fichero con basura y arrancar.
- Con la base ilegible, `ProfilesRepositoryImpl` ofrece un coche de reserva sin guardar: mientras tanto, editarlo falla
  con `error_storage` (como ya estaba). El banner no cambia eso.
- Sin feedback visible de «reintentando»: si el fallo persiste, el banner sigue igual al pulsar. Si resulta confuso,
  se añade un estado `retrying` (no incluido).
- Toca `App.kt` y `AppErrorExt.kt` (R3 y R8 pueden tocar el primero); no toca `Consumption.kt`, `LpgAnalysis.kt` ni los
  modelos de combustible (R6b).
- Sin dependencias nuevas.
