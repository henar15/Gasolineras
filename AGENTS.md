# AGENTS.md

**Resumen.** App Kotlin Multiplatform (Android, iOS y web `wasmJs`, Compose Multiplatform) que lista las gasolineras de España con los datos del Ministerio, con mapa, ruta, favoritas con alertas, perfiles de coche y registro de repostajes. La web no tiene mapa, alertas, widget ni anuncios. Código en inglés; textos de usuario, commits y documentación en español. **Sin usuarios ni release: no se conservan datos ni se escribe código de transición.**

Las reglas de este documento se hacen cumplir con `ArchitectureTest`, `detekt`, `allWarningsAsErrors` y los tests. Lo pendiente está en `docs/hoja-de-ruta.md` (§11). Decisiones de arquitectura: `.mobiai/brain/`.

**Detalle por área** (Claude Code lo carga solo al tocar esos ficheros; otros agentes, leedlo antes de trabajar en esa área):

- Persistencia, caché, ajustes y Koin: `.claude/rules/persistencia.md`
- UI, navegación, mapa, anuncios e i18n: `.claude/rules/ui.md`
- Tests: `.claude/rules/tests.md`

---

## 1. Flujo de trabajo

- **Decisiones**: una pregunta cada vez, con opciones A/B/C, pros y contras de cada una y la recomendada con su razón. Antes de afirmar «se usa más X» o «X está en estado Y», verificar contra la fuente oficial o el repositorio, no de memoria.
- **Memoria del proyecto**: `mobiai brain context|search` antes de decidir arquitectura y `mobiai brain save` después (`.mobiai/brain/`, versionada).
- **Tamaño de la tarea**: lo pequeño (se entiende, riesgo acotado, se retomaría con la petición y `git diff`) va en la sesión principal, con el test del módulo. Lo grande empieza con un plan en `docs/plans/` hecho en plan mode; se ejecuta en la sesión principal y solo se delega a subagentes una tarea independiente y grande, o tareas en paralelo que no tocan los mismos ficheros. Al terminar cada tarea se marca su casilla `- [x]` con el hash del commit.
- **TDD**: ninguna línea de producción sin un test que falle antes, salvo movimientos y renombrados puramente mecánicos (detalle en `.claude/rules/tests.md`).
- **Atascos** (el mismo fallo dos veces, una causa raíz que no sale): skill `deep-debug` (Opus) en vez de insistir.
- **Agente en segundo plano**: cuando no se pueda abrir una sesión nueva (por ejemplo por Remote Control), el agente de proyecto `gasolineras-worker` con `isolation: worktree`. Su hook bloquea push, merge, PR y Gradle sin candado.
- **Al empezar** sobre un plan: leer el plan y el traspaso más reciente de `docs/handoff/`.
- **Al cerrar una fase** o si la conversación se alarga o cambia de tema: casillas al día, commit propuesto y traspaso en `docs/handoff/YYYY-MM-DD-<tema>-fase<N>.md` (estado, problemas abiertos, siguiente paso exacto), citando plan, commits y `.mobiai/brain/` por ruta o hash. `/handoff` guarda en `docs/handoff/`, no en la carpeta temporal.
- **Proyecto de referencia**: `IoTInventoryApp` (mismo propietario) es la plantilla de estructura, versiones, CI, tests y reglas. No modificarlo desde aquí.

---

## 2. Pila, estructura y comandos

Kotlin 2.4.x, AGP 9.x (`com.android.kotlin.multiplatform.library` en `:shared`), Compose Multiplatform 1.12.x con Material 3 Expressive, Koin (con plugin de compilador), Ktor, **Room 3 KMP** (`androidx.room3`, KSP), DataStore Preferences, **Navigation 3**, kotlinx-serialization / coroutines / datetime / io, Turbine. Versiones solo en `gradle/libs.versions.toml`; detalle y fuentes en `docs/refactor/`.

- **Añadir una dependencia requiere confirmación expresa del usuario.**
- **detekt 2.0 alpha + compose-rules**: `config/detekt/detekt.yml` y la línea base `config/detekt/baseline.xml` hacen que solo fallen los hallazgos nuevos. Regenerar la línea base solo al limpiar hallazgos: `./gradlew :shared:detektBaseline`.

```
shared/src/
  commonMain/kotlin/com/example/gasolineras/
    App.kt, ...                          # raíz de composición
    core/{data,database,di,domain,error,navigation,network,platform,settings,theme,ui,utils}/
    features/<feature>/{data,domain,ui}/ # vertical slices
  androidMain/   iosMain/   wasmJsMain/  # implementaciones de plataforma
  commonTest/                            # tests de todas las plataformas; ayudas en testing/
  androidHostTest/                       # solo JVM: Room, ArchitectureTest, grafo de Koin
shared/sqlite-web-worker/                # paquete npm local: worker de SQLite (OPFS) para Room en web
androidApp/                              # entrada Android: MainActivity, manifiesto, widget, worker
iosApp/                                  # entrada iOS: SwiftUI, iosApp.xcodeproj
docs/                                    # designs/, plans/, refactor/, handoff/, hoja-de-ruta.md
```

Nunca importar paquetes de plataforma (`android.*`, `platform.*` y de navegador: `kotlinx.browser.*`, `org.w3c.*`, `org.khronos.*`) en `commonMain`. Paquete raíz y `applicationId`: `com.example.gasolineras` **de momento**; hay que cambiarlo antes de subir nada a Google Play.

| Qué | Comando |
|---|---|
| Tests | `./gradlew :shared:testAndroidHostTest` |
| Análisis estático (solo hallazgos nuevos) | `./gradlew :shared:detekt` |
| APK debug | `./gradlew :androidApp:assembleDebug` |
| Puerta iOS (en Windows) | `./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:compileKotlinIosArm64 :shared:compileIosMainKotlinMetadata :shared:compileTestKotlinIosSimulatorArm64` |
| Web (compilación) | `./gradlew :shared:compileKotlinWasmJs` |
| Web (distribución) | `./gradlew :shared:wasmJsBrowserDistribution` (en `shared/build/dist/wasmJs/productionExecutable`); servir por HTTPS o `localhost` (OPFS exige contexto seguro) y `.wasm` como `application/wasm` |

- Con `wasmJs`, `check`, `build` y `allTests` incluyen `wasmJsBrowserTest` (Karma, necesita Chrome sin cabeza); por eso se usan las tareas concretas de la tabla.
- Salida de Gradle filtrada (`--console=plain -q`, solo las líneas de error); nunca volcar logs enteros. Las compilaciones largas, en segundo plano y diciendo qué corre.
- Si hay un `gasolineras-worker` en marcha, Gradle solo con el candado de su definición: nunca dos Gradle a la vez en este PC.
- Enlazar y ejecutar en iOS necesita Mac: se hace por CI (workflow manual de macOS, `.ipa` sin firmar, Sideloadly).

### Puerta de verificación (antes de dar algo por terminado o marcar una casilla)

1. `:shared:testAndroidHostTest` (con corrutinas, tres veces con `--rerun-tasks`).
2. `:shared:detekt`.
3. La puerta iOS de la tabla.
4. `:androidApp:assembleDebug`.

Trampas conocidas: líneas de más de 120 caracteres (detekt `MaxLineLength`) y comas en los nombres de los tests, que rompen el runner de Kotlin/Native. Nunca debilitar ni borrar una aserción para que pase.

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

## 5–7. Persistencia, UI y tests

Movidos a `.claude/rules/` (ver el principio de este fichero) para que solo se carguen al trabajar en esa área: §5 en `persistencia.md`, §6 en `ui.md` y §7 en `tests.md`. La puerta de verificación que antes estaba en §7 está ahora en §2.

---

## 8. Convenciones

- **Inglés** en identificadores, ficheros, paquetes, comentarios/KDoc y nombres de tests. **Español** en textos de usuario (recursos), mensajes de commit, este fichero y `docs/`.
- Mensajes de commit con prefijo de tipo (`feat:`, `fix:`, `refactor:`, `test:`, `docs:`, `chore:`), **sin** línea `Co-Authored-By` ni firma del agente: el autor de los commits y de los PR es siempre el usuario.
- **Codificación**: todo en UTF-8 y con el carácter real (`á`, `ñ`, `€`, `·`), según la [guía de estilo de Android para Kotlin](https://developer.android.com/kotlin/style-guide). Los escapes `\uXXXX` solo para caracteres no imprimibles; los que aún existan en caracteres imprimibles se sustituyen al tocar cada fichero.

---

## 9. Git

- Cada tarea nueva va en su propia rama creada desde `origin/master` (`git switch -c <rama> origin/master` y `git branch --unset-upstream`). Antes del primer commit, `git status -sb` y `git remote -v`: si no hay `origin` o la rama no sale de `origin/master`, parar y avisar (hay copias antiguas del repositorio en el equipo).
- **El agente puede** hacer `git add` de ficheros concretos y `git commit` local en la rama de trabajo, un commit por paso del plan.
- **Sin orden expresa del usuario, nunca**: `push`, merge, PR, `pull`, `rebase`, `reset`, `stash`, `cherry-pick`, `clean`, push forzado ni cambios en ramas remotas. Antes de integrar: skills `mobiai-create-pr` y `mobiai-mobile-finishing-branch`.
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

El orden, las ramas, las dependencias y el detalle de cada bloque están en **`docs/hoja-de-ruta.md`**. Cada sesión coge el primer bloque sin marcar cuyas dependencias ya estén en `master`, lo lleva en su rama y marca su casilla en ese mismo PR.

Aparcado hasta una release: quitar `fallbackToDestructiveMigration` y escribir las migraciones de Room, cambiar paquete raíz y `applicationId`.
