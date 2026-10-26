# AGENTS.md

**Resumen.** App Kotlin Multiplatform (Android + iOS, Compose Multiplatform) que lista las gasolineras de España con los datos del Ministerio, con mapa, ruta, favoritas con alertas, perfiles de coche y registro de repostajes. La web (`wasmJs`) se construye en R7 (`docs/plans/2026-10-24-web-primera-version.md`): la primera versión va sin mapa, alertas, widget ni anuncios. Código en inglés; textos de usuario, commits y documentación en español. **Sin usuarios ni release: no se conservan datos ni se escribe código de transición.**

> **Estado: refactor de arquitectura terminado e integrado en `master`** (PR #3, fases 1–10; plan en `docs/plans/2026-10-19-refactor-arquitectura.md`, verificación de cada fase en `docs/refactor/`, decisiones en `.mobiai/brain/`). Las reglas de este documento se hacen cumplir por `ArchitectureTest`, `detekt`, `allWarningsAsErrors` y los tests. **Lo pendiente está en §11**, ordenado por bloques en `docs/hoja-de-ruta.md`: cada sesión coge el siguiente bloque y lo lleva en su propia rama desde `origin/master`.

---

## 1. Herramientas y flujo de trabajo

- **Skills de MobiAI** (herramienta `Skill`): `mobiai-kmp`, `mobiai-mobile-tdd`, `mobiai-mobile-planning`, `mobiai-mobile-verification`, `mobiai-write-tests`, etc. Anuncia: `Usando mobiai-<nombre> para <acción>`.
- **CLI de MobiAI** (`mobiai`): `mobiai brain context|search` antes de decidir arquitectura y `mobiai brain save` después; `mobiai graph context|callers` antes de cambiar una firma. La memoria del proyecto está en `.mobiai/brain/` (versionada); el índice de `mobiai graph` se regenera y no se versiona.
- **Decisiones**: una pregunta cada vez, con opciones A/B/C, **los pros y contras de cada una y la recomendada con su razón**. Antes de afirmar «se usa más X» o «X está en estado Y», verificar contra la fuente oficial o el repositorio, no de memoria.
- **Proyecto de referencia**: `IoTInventoryApp` (mismo propietario) es la plantilla de estructura, versiones, CI, tests y reglas. No modificarlo desde aquí.
- Las instrucciones específicas de una herramienta van en su propia configuración, no aquí.

### Planes y traspaso entre sesiones

- **Ejecutar planes con subagentes**: un plan de `docs/plans/` se ejecuta siempre con `mobiai-mobile-executing-plans-with-subagents` (un subagente por tarea; la sesión principal coordina y revisa), aunque la cabecera del plan diga otra cosa. En la sesión principal solo una tarea suelta pequeña o los ajustes visuales de UI con capturas. Al terminar cada tarea se marca su casilla `- [x]` en el plan.
- **Modelos**: los planes de `docs/plans/` los redacta Opus (un subagente con `model: opus` o el consejero) y la sesión principal los revisa y los presenta. Cuando un problema se atasca (el mismo fallo dos veces, una causa raíz que no sale, una revisión que vuelve a fallar) se escala a Opus con esfuerzo high o xhigh en vez de insistir con un modelo menor. La implementación va en subagentes Sonnet (Haiku si es mecánica) y las revisiones en Sonnet.
- **Agentes en segundo plano**: cuando no se pueda abrir una sesión nueva (por ejemplo por Remote Control), se usa el agente de proyecto `gasolineras-worker` (`.claude/agents/`) con `isolation: worktree`. Trae las skills de MobiAI precargadas, un hook (`.claude/hooks/guard_bash.py`) que bloquea push, merge, PR y Gradle sin candado, y un informe final obligatorio que lista skills y subagentes usados. El hook de frontmatter está sin verificar en una ejecución real: comprobar en el primer uso que bloquea.
- **Al empezar** sobre un plan: leer el plan y el traspaso más reciente de `docs/handoff/` antes de nada.
- **Al cerrar una fase** del plan, o cuando la conversación se alargue mucho o cambie de tema, sin esperar a que se pida: casillas al día y commit propuesto; traspaso en `docs/handoff/YYYY-MM-DD-<tema>-fase<N>.md` con el formato de `/handoff` (estado, problemas abiertos, siguiente paso exacto, skills sugeridas), citando plan, commits y `.mobiai/brain/` por ruta o hash en vez de copiarlos; y proponer seguir en una sesión nueva. Las decisiones duraderas van a `mobiai brain save`; el traspaso solo lleva el estado de la tarea.
- `/handoff` guarda en `docs/handoff/`, no en la carpeta temporal.
- Salida de Gradle filtrada (`--console=plain -q 2>&1 | tail -30`): no volcar logs enteros en la conversación.

---

## 2. Datos del proyecto

### Pila (versiones solo en `gradle/libs.versions.toml`)

Objetivo, alineado con `IoTInventoryApp`: Kotlin 2.4.x, AGP 9.x con `com.android.kotlin.multiplatform.library` en el módulo compartido, Compose Multiplatform 1.12.x con Material 3 Expressive, Koin, Ktor (OkHttp / Darwin / Js), **Room 3 KMP** (`androidx.room3`, KSP; SQLite incluido en Android/iOS y `sqlite-web` con un worker propio en web) para datos de usuario, **DataStore Preferences** para ajustes, **Navigation 3**, kotlinx-serialization / coroutines / datetime / io, Turbine para tests de `Flow`. Detalle y fuentes: `docs/refactor/`.

- **Añadir una dependencia requiere confirmación expresa del usuario.**
- **detekt 2.0 alpha + compose-rules**: el spike salió bien (`docs/refactor/09-spikes-fase3.md`); activo desde la Fase 5 (`./gradlew :shared:detekt`); `config/detekt/detekt.yml` y la línea base `config/detekt/baseline.xml` (196 hallazgos heredados) hacen que solo fallen los hallazgos nuevos. Regenerar la línea base solo al limpiar hallazgos: `./gradlew :shared:detektBaseline`.

### Estructura (`:androidApp` + `:shared`; `core/` y `features/`)

```
shared/src/
  commonMain/kotlin/com/example/gasolineras/
    App.kt, ...                          # raíz de composición
    core/{data,database,di,domain,error,navigation,network,platform,settings,theme,ui,utils}/
    features/<feature>/{data,domain,ui}/ # vertical slices
  androidMain/   iosMain/   wasmJsMain/  # implementaciones de plataforma (web: R3 y R7, informes 19 y 20)
  commonTest/                            # tests de todas las plataformas; ayudas en testing/
  androidHostTest/                       # solo JVM: Room, ArchitectureTest, grafo de Koin
shared/sqlite-web-worker/                # paquete npm local: worker de SQLite (OPFS) para Room en web
androidApp/                              # entrada Android: MainActivity, manifiesto, widget, worker
iosApp/                                  # entrada iOS: SwiftUI, iosApp.xcodeproj
docs/                                    # designs/, plans/, refactor/
```

Nunca importar paquetes de plataforma (`android.*`, `platform.*`, y de navegador: `kotlinx.browser.*`, `org.w3c.*`, `org.khronos.*`) en `commonMain`. Paquete raíz y `applicationId`: `com.example.gasolineras` **de momento**; hay que cambiarlo antes de subir nada a Google Play.

### Compilar y verificar

| Qué | Comando |
|---|---|
| Tests (línea base: 602 en verde) | `./gradlew :shared:testAndroidHostTest` |
| Análisis estático (solo hallazgos nuevos) | `./gradlew :shared:detekt` |
| APK debug | `./gradlew :androidApp:assembleDebug` |
| iOS (puerta en Windows) | `./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:compileKotlinIosArm64 :shared:compileIosMainKotlinMetadata :shared:compileTestKotlinIosSimulatorArm64` (en verde desde la Fase 2) |
| Web (compilación) | `./gradlew :shared:compileKotlinWasmJs` |
| Web (distribución para servir) | `./gradlew :shared:wasmJsBrowserDistribution` (producción, en `shared/build/dist/wasmJs/productionExecutable`) o `:shared:wasmJsBrowserDevelopmentExecutableDistribution`; se sirve con un servidor estático por HTTPS o `localhost` (OPFS exige contexto seguro) y `.wasm` como `application/wasm` |

Con el target `wasmJs`, `check`, `build` y `allTests` incluyen `wasmJsBrowserTest` (los tests de `commonTest` en un navegador con Karma); por eso la verificación usa las tareas concretas de esta tabla. A 2026-10-24 `wasmJsBrowserTest` pasa (546 tests) y `check`/`build` quedan en verde, pero necesitan Chrome sin cabeza (`docs/refactor/19-spike-web.md` §1).

Enlazar y ejecutar en iOS necesita Mac: se hace por CI (workflow manual de macOS, `.ipa` sin firmar, instalación con Sideloadly), como en `IoTInventoryApp`. Los workflows son locales hasta que el usuario pida el `push`.

---

## 3. Arquitectura

```
[ UI ]     Composables, ViewModels, UiState, eventos sellados
   │ depende de interfaces de repositorio y casos de uso
   ▼
[ Domain ] modelos, interfaces de repositorio y puertos, casos de uso, motores puros
   ▲ implementado por
[ Data ]   RepositoryImpl → DataSource local/remoto (Room, DataStore, Ktor), mapeadores
```

1. **Domain** (`features/<f>/domain/`): Kotlin puro (stdlib + kotlinx). Sin Compose, Ktor, Room, DataStore, Koin ni código de plataforma. Un caso de uso existe **solo si contiene lógica** o coordina varios repositorios; si no, el ViewModel inyecta el repositorio. Filtrar, ordenar, calcular coste real o validar vive en motores puros del dominio, nunca en la UI.
2. **Data** (`features/<f>/data/`): `RepositoryImpl` → fuentes locales/remotas. Entidades y DTO no salen de esta capa. Traduce las excepciones de bajo nivel (red, E/S) a `AppError` en la frontera.
3. **UI** (`features/<f>/ui/`): `XScreen` (con ViewModel) + `XScreenContent` sin estado. Ni composables ni ViewModels tocan DAO, fuentes de datos, Ktor ni DataStore.
4. **`core/`** solo importa de las funcionalidades en sus raíces de composición (`core/di`, `core/navigation`, `core/database`). Las funcionalidades pueden depender de `core/`.
5. **Plataforma**: preferir una interfaz enlazada en `platformModule`, o `expect fun rememberX()` que devuelva una interfaz para lanzadores componibles, antes que clases `expect/actual`.
6. **Se hace cumplir por test**: `ArchitectureTest` (`androidHostTest`) lee los `import` de `commonMain`, `androidMain`, `iosMain` y `wasmJsMain` y falla si se rompen las reglas 1, 3 o 4 (y las de §4). Se corrige el import, no el test.

---

## 4. Estado, eventos, errores y asincronía

- **Estado**: cada ViewModel expone **un** `uiState: StateFlow<XUiState>`, producido con `stateIn(viewModelScope, WhileSubscribed(5_000), …)` cuando deriva de flujos; la UI lo recoge con `collectAsStateWithLifecycle()`.
- **Eventos**: las acciones del usuario entran por `fun onEvent(event: XEvent)` con una interfaz sellada por pantalla. **Un ViewModel no tiene más funciones públicas que `onEvent`.** Cada rama del `when` delega en una función privada o en una clase (≈3 líneas, sin lógica). Los eventos se nombran por lo que ocurre en la UI (`QueryChanged`, `FuelSelected`).
- **Eventos puntuales como estado**: nada de `Channel` ni `SharedFlow` del ViewModel a la UI; el resultado es estado (`saveCompleted`, `error`) y la navegación sigue al estado.
- **Errores**: `AppError` es una clase sellada que extiende `Exception`, cada error una clase final sin jerarquías intermedias. Los repositorios lanzan; el ViewModel captura con `runSuspendCatching` (o `try/catch` con `rethrowIfCurrentCoroutineCancelled()` primero) y `toAppError()`. El estado guarda `AppError?`, **nunca un `String` ya resuelto ni `e.message`**; la UI lo traduce con un `when` exhaustivo y recursos (`AppError.asString()`).
- **Cancelación**: en código `suspend` nunca `runCatching` de la biblioteca estándar, nunca `catch (e: Throwable)`, nunca `catch (e: Exception)` sin `rethrowIfCurrentCoroutineCancelled()` antes. Lo vigila `ArchitectureTest`.
- **Sin trabajo asíncrono en `init` ni en el constructor** de un ViewModel (usar `stateIn`/`WhileSubscribed` o un `initialize()` idempotente).
- Inyectar `kotlin.time.Clock` (y un generador de ids); nunca `Clock.System` ni marcas de tiempo como ids dentro de la lógica.
- El trabajo que debe sobrevivir a una pantalla corre en un `appScope` compartido (`SupervisorJob() + Dispatchers.Default`), nunca en `viewModelScope`.

---

## 5. Persistencia e inyección de dependencias

- **Contrato primero**: la UI y el dominio solo conocen interfaces de repositorio (devuelven `Flow` y lanzan `AppError`). Eso es lo que deja la web preparada.
- **Datos de usuario** (perfiles de coche, favoritas con umbral de alerta, repostajes): Room 3 (`core/database/AppDatabase`; entidades, DAO y repositorios en `features/<f>/data/`). Cada plataforma fija su controlador en `platformModule`: `BundledSQLiteDriver` con `Dispatchers.IO` en Android e iOS (fichero `gasolineras.db` en `AppDirectories.settings`) y `WebWorkerSQLiteDriver` en web (fichero `gasolineras.db` en OPFS a través del worker `shared/sqlite-web-worker`, VFS `opfs-sahpool`: sin COOP/COEP, **una sola pestaña** puede abrir la base; la segunda lo sabe por Web Locks (`StorageOwnership`, `WebStorageOwnership`) y el banner de la raíz lo dice sin «Reintentar» (D8) y exige HTTPS); `commonMain` no conoce ni el controlador ni el dispatcher. Lecturas con `Flow` que no lanzan (el operador `reading()` registra el fallo, ofrece un valor de reserva si aún no había ninguno y **espera un reintento** en vez de terminar; la app no se cae). Cada recogida que falla se anota en `ReadFailureMonitor` (puerto de dominio `StorageReads`) y un único banner de la raíz (`StorageBannerViewModel`, `StorageReadBanner` en `App.kt`) avisa con «Reintentar», que vuelve a leer en todos los consumidores a la vez; los repositorios reciben el monitor por constructor (R4b). Las escrituras `suspend` lanzan `AppError.StorageFailure`. Las operaciones que antes eran dos escrituras (crear + activar, guardar + activar) son **una sola transacción en el contrato**: Room emite en cada transacción confirmada y un estado intermedio rompería a quien sigue el perfil activo. Esquemas exportados en `shared/schemas/`; pruebas de Room en `androidHostTest` (base en memoria).
- **Ajustes** (tema, alto contraste): DataStore Preferences detrás de `UserPreferencesRepository` (fichero en Android e iOS, `WebLocalStorage` en web). En Android e iOS, una única lectura bloqueante al arrancar, en el punto de entrada de cada plataforma, para que el primer fotograma salga con el tema correcto. **En web no se puede bloquear** (D2 de R2, aplicada en R3): el primer fotograma usa los valores por defecto y la lectura real llega de forma asíncrona (`runBlockingAtStartup(default, block)` y el parámetro `startupRead` del repositorio); `index.html` pinta el fondo del tema del sistema para que no haya destello blanco.
- **Caché de precios**: detrás de la interfaz `PriceCache`, enlazada en el `platformModule` de cada plataforma. En Android e iOS, `StationCache`: ficheros descartables (ProtoBuf), con TTL y versión en el nombre; se puede borrar sin consecuencias. En web, `OpfsPriceCache` (texto con Base64 en OPFS, D9-B; si OPFS falla degrada a sin caché, como `NoPriceCache`).
- **Sin usuarios, sin migraciones**: se puede cambiar cualquier formato de datos sin compatibilidad hacia atrás; se desinstala y reinstala la app. Con Room, un cambio de esquema sin subir la versión falla al abrir la base: **solo en desarrollo** se usa `fallbackToDestructiveMigration(dropAllTables = true)` (firma de la referencia de `androidx.room3`; confirmar al integrarlo) y se exportan los esquemas. **Antes de una release se quita ese fallback, se introducen versionado y migraciones de esquema y se avisa al usuario** (en `IoTInventoryApp` está prohibido porque ya publicó).
- **Koin**: un módulo por funcionalidad en `core/di/modules` y un `platformModule`; ViewModels con `viewModelOf(::X)`. El **plugin de compilador de Koin 1.2.1** valida el grafo en compilación (también en iOS) **solo si el punto de entrada (`initKoin`, con `startKoin`) está en `commonMain` del mismo módulo `:shared`**; con una dependencia ausente el build falla con `KOIN-D001`. Además, un test de `androidHostTest` ejecuta `verify()` (solo JVM; con `@OptIn(KoinExperimentalAPI::class)`). Adoptado en la Fase 6 (`core/di`).

---

## 6. UI, diseño e i18n

- **Navegación**: Navigation 3 con rutas `@Serializable : NavKey`; un ViewModel por entrada (con los *decorators* de entrada). Las escenas adaptativas sustituyen al panel dividido hecho a mano. En web, Escape y el «atrás» del navegador pasan por el despachador de `navigationevent` (D10, opción B): el `actual` web de `HandleBack` usa `NavigationBackHandler`, y `BrowserBackBridge` (`wasmJsMain/…/core/navigation/`) mantiene una sola entrada centinela, marcada en `history.state`, mientras haya algún manejador activo (lógica pura `reduceSentinel` en `commonMain`, probada en `commonTest`); sin URLs profundas; «adelante» no reabre nada.
- **Componentes en tres niveles**: `core/theme/components` (design system: primitivas visuales sin dominio, tema, hápticos), `core/ui/components` (componentes compartidos con significado de dominio, usados por **2 o más** funcionalidades) y `features/<f>/ui/components` (locales). Un componente sube de nivel cuando lo usa una segunda funcionalidad. Los modelos de dominio que comparten varias funcionalidades (estación, combustible, coche…) viven en `core/domain`, para que `core/ui/components` no dependa de ninguna funcionalidad concreta. Los componentes son **sin estado** y reciben solo datos y callbacks, **nunca un ViewModel ni un repositorio**. `@Preview` en los públicos cuando sea posible. Tope orientativo: ~300 líneas por fichero y ~100 por composable.
- **Tema y movimiento**: `MaterialTheme.colorScheme`, `typography` y `shapes`; movimiento con `MaterialTheme.motionScheme` (nunca `spring(...)` suelto); sin `fontWeight` ni `.sp` a mano. Criterio de animación y hápticos: skill `compose-ui-feel`.
- **Accesibilidad**: objetivos táctiles de al menos 48 dp, `contentDescription` en todo icono con significado, filas conmutables con `toggleable(role = Role.Switch)`.
- **Textos**: nunca texto visible en línea; siempre `stringResource(Res.string.xxx)` desde `composeResources/values/strings.xml` (español por defecto; fuera de un `@Composable`, `getString(...)` en una función `suspend`). `ArchitectureTest` falla si aparece un literal que parezca texto en `ui/`, `core/theme` o `core/platform` (excepciones exactas en `KNOWN_LITERALS`). **Excepción documentada**: las ayudas de presentación en español de `core/utils/Formats.kt` (separador decimal, horarios, «Abierta · cierra a las…», resumen de resultados) y las etiquetas de los enumerados de dominio (`FuelType.label`, `SortOrder.label`) siguen en código: son el trabajo de la traducción y se pasan a recursos cuando se decida el inglés (`values-en`).
- **Mapa**: un componente con contrato estable (`StationMap`: estado y eventos) en el nivel de compartidos de dominio. Hoy: osmdroid en Android y MapKit básico en iOS detrás del contrato. La migración a un mapa multiplataforma se decide en una fase aparte, con spike. En web no hay mapa en la primera versión (R5-D2): `PlatformFeatures.stationMaps = false` en su `platformModule`, leído en `AppNavigation`, y Explorar, la ficha y la ruta reciben `showMap = false` (la lista ocupa el sitio del mapa).
- **Anuncios**: `AdsController` (`core/platform`, `commonMain`), enlazado en Koin, expone `state` (`ready` = `canRequestAds` y SDK iniciado; `privacyOptionsRequired`) y `start()` idempotente, que se llama desde `MainActivity.onCreate`. El puerto `AdsSdk` es por plataforma: Android `AndroidAdsSdk` (UMP y MobileAds, con `AdsActivityTracker`); iOS y web, `DisabledAdsController`. Las vistas `BannerAd` y `NativeAdSlot` son `expect` (como el mapa) y solo se pintan si `ready`. `adsAvailable()` y `rememberAdsPrivacy()` son funciones comunes. La configuración (`AdsConfig`) llega por metadatos del manifiesto desde `manifestPlaceholders`; las herramientas de prueba de consentimiento (`testDevice`, `forceEea` en `admob.properties`) solo existen en debug. El release falla (`checkReleaseAdmob`) sin `appId`, `banner` y `nativo` en `admob.properties` y rechaza los IDs de prueba de Google. Nunca IDs reales en git.
- **Estados**: `isLoading` en el estado de UI; una lista vacía siempre muestra un estado vacío.
- **Pantallas anchas**: la app tiene modo de dos paneles (tableta, plegable, horizontal). Las decisiones por tamaño de ventana viven **solo en la capa de navegación/escenas**, nunca dentro de componentes; sin truncar texto fijo ni bloquear la orientación.

---

## 7. Tests

- **Disposición**: `commonTest` (todas las plataformas, con ayudas en `testing/`) y `androidHostTest` (solo JVM: Room, `ArchitectureTest`, `verify()` de Koin). Los paquetes de test replican los de producción. `commonTest` también se ejecuta en el navegador (`wasmJsBrowserTest`), donde no hay sistema de ficheros real: lo que necesite ficheros (kotlinx-io `SystemFileSystem`) va en `androidHostTest` (p. ej. `StationCacheTest`) o usa un fake (`FakePriceCache`); `ArchitectureTest` no lo vigila, pero `wasmJsBrowserTest` falla si se incumple (`docs/refactor/19-spike-web.md` §1).
- **TDD**: ninguna línea de producción sin un test fallido antes. Antes de dividir `GasolinerasViewModel`, tests de caracterización de su comportamiento. **Excepción**: los movimientos y renombrados puramente mecánicos (separación de módulos, renombrado a inglés, mover paquetes) no llevan un test fallido nuevo; se verifican con los tests existentes en verde y las puertas de compilación (Android e iOS).
- **SQLite en tests de host**: el artefacto Android de `sqlite-bundled` solo trae nativos de Android; para los tests de Room en JVM hay que extraer la librería de escritorio de `sqlite-bundled-jvm` (misma versión) y pasársela al driver, como resuelve `IoTInventoryApp` (§8 de su `AGENTS.md`, `shared/build.gradle.kts`).
- **Advertencias como errores**: `allWarningsAsErrors` está activo en `:shared` y `:androidApp`; un aviso nuevo (API obsoleta, valor sin usar…) rompe el build. Excepciones: la compilación de metadatos (`*KotlinMetadata`), que avisa de bibliotecas duplicadas que vienen de las dependencias, y el aviso de versión del plugin de Koin, bajado a `info` con `koinCompiler { versionCheckSeverity }` porque Kotlin 2.4.21 aún no figura entre las versiones que verificó el plugin (funciona).
- **Nombres**: con acentos graves, `` `given <estado> when <acción> then <resultado>`() ``, con comentarios `// GIVEN`, `// WHEN`, `// THEN`.
- **Aserciones**: solo `kotlin.test`; `assertIs`/`assertNotNull` con smart-cast, nunca `!!`; preferir una igualdad sobre el valor completo.
- **Fakes, no mocks**: fakes escritos a mano que implementan la interfaz de dominio, en memoria y apoyados en `MutableStateFlow`; los fallos se provocan con interruptores del fake; un fake nunca es más listo que producción. Sin MockK (solo JVM); Mokkery únicamente con confirmación.
- **Datos de prueba**: *builders* y *object mothers* en `testing/`; cada clase de test tiene una función `createViewModel(...)`/`createUseCase(...)` con fakes por defecto.
- **Tiempo y asincronía**: `FakeClock`; un solo planificador por test (`runTest`), sin esperas reales; la cancelación se prueba suspendiendo al colaborador, no lanzando `CancellationException`.
- **Flujos**: Turbine; no contar emisiones de un `StateFlow` conflado.
- **Antes de dar algo por terminado**: ejecutar los tests (y, con corrutinas, tres veces con `--rerun-tasks`) y la puerta de compilación de iOS. Nunca debilitar ni borrar una aserción para que pase.
- **Tests de UI y capturas de pantalla**: pendientes (§11); la refactorización ya está estable.

---

## 8. Convenciones

- **Inglés** en identificadores, ficheros, paquetes, comentarios/KDoc y nombres de tests. **Español** en textos de usuario (recursos), mensajes de commit, este fichero y `docs/`.
- Mensajes de commit con prefijo de tipo (`feat:`, `fix:`, `refactor:`, `test:`, `docs:`, `chore:`), **sin** línea `Co-Authored-By` ni firma del agente: el autor de los commits y de los PR es siempre el usuario (decisión del 2026-10-23; no se reescribe el historial anterior).
- **Codificación**: todo en UTF-8 y con el carácter real (`á`, `ñ`, `€`, `·`), según la [guía de estilo de Android para Kotlin](https://developer.android.com/kotlin/style-guide). Los escapes `\uXXXX` se reservan para caracteres no imprimibles, con un comentario si hace falta; no se escapan caracteres imprimibles. La regla antigua del README (ASCII puro con escapes) queda derogada; los escapes que aún existen en caracteres imprimibles se sustituyen al tocar cada fichero.

---

## 9. Git

- Cada tarea nueva va en su propia rama creada desde `origin/master`. `monolith-cottontail` y `refactor/arquitectura-kmp` ya están integradas y no se tocan.
- **El agente puede** hacer `git add` de ficheros concretos y `git commit` local en la rama de trabajo, un commit por paso del plan.
- **Sin orden expresa del usuario, nunca**: `push`, merge, PR, `rebase`, `reset`, `stash`, push forzado ni cambios en ramas remotas. Antes de integrar: skills `mobiai-create-pr` y `mobiai-mobile-finishing-branch`.
- Nunca commitear secretos: `keystore.properties`, `admob.properties`, `local.properties`, claves.

---

## 10. Prohibiciones

1. **Sin mutaciones de git no autorizadas** (ver §9).
2. **Sin dependencias sin confirmar** con el usuario.
3. **Sin tiempo ni ids fijos** en la lógica: inyectar `Clock` y el generador de ids.
4. **Sin URLs, textos ni colores fijos** en composables: `stringResource(...)` y `MaterialTheme.colorScheme`.
5. **Sin `spring(...)` suelto, `fontWeight` ni `.sp` a mano** en la UI.
6. **Sin fugas de capa**: ViewModels y composables no llaman a DAO, fuentes de datos, Ktor ni DataStore; entidades y DTO no salen de `data`.
7. **Sin funciones públicas en un ViewModel salvo `onEvent`**.
8. **Sin lógica de negocio en la UI**: filtrar, ordenar y validar viven en motores puros del dominio.
9. **Sin errores tragados**: los fallos de escritura local llegan a `UiState.error`; sin `e.message` mostrado al usuario.
10. **Sin cancelación tragada** (ver §4).
11. **Sin trabajo asíncrono en `init`** de un ViewModel.
12. **Sin ViewModel ni repositorio como parámetro de un componente**.
13. **Sin código de migración ni compatibilidad de datos** hasta que el usuario avise o haya release.
14. **Sin tocar `IoTInventoryApp`** desde este proyecto.
15. **Sin secretos en claro**: claves, contraseñas o tokens nunca en texto plano ni en logs.

---

## 11. Pendiente

El orden, la división en ramas y PRs y el detalle de cada tarea están en **`docs/hoja-de-ruta.md`** (acordado el 2026-10-22). Cada sesión coge el primer bloque sin marcar cuyas dependencias ya estén en `master`, lo lleva en su rama y marca su casilla en ese mismo PR. Resumen:

| Bloque | Rama | Depende de |
|---|---|---|
| R1 Verificación en emulador e iOS (`.ipa`) | `test/verificacion-dispositivos` | — |
| R1b Selección y «atrás» en tableta | `fix/seleccion-tableta` | — |
| R1c Crash al girar en iOS | `fix/ios-giro-red-release` (un PR con R1d y R1e) | — |
| R1d Sin listado en iOS (ATS) | `fix/ios-giro-red-release` | — |
| R1e Workflow de iOS con Debug o Release | `fix/ios-giro-red-release` | — |
| R2 Revisar dependencias nuevas (y su soporte web) | `chore/revisar-dependencias` | — |
| R3 Spike web (`wasmJs`) | `spike/web` | R2 |
| R5 Evaluación `expect/actual` frente a biblioteca (3 plataformas) | `docs/evaluacion-plataforma` | R3, R1 |
| R6 GLP: investigación y modelo | `feat/glp-modelo` | — |
| R7 Primera versión web | `feat/web` (varios PRs) | R3, R5 |
| R8 Rediseño de la UI | según su plan | R6, R7 |
| R9 Traducción al inglés | `feat/ingles` | R8 |
| R10 Mapa multiplataforma, alertas y anuncios en iOS | una rama por pieza | R5, R1, R7 |
| R11 Tests de UI y capturas | `test/ui-capturas` | R8 |

Aparcado hasta una release: quitar `fallbackToDestructiveMigration` y escribir las migraciones de Room, cambiar paquete raíz y `applicationId`.
