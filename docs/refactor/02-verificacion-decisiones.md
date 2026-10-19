# Verificación de las decisiones del grill-me (2026-10-19)

> Tras corregir dos errores en la investigación de persistencia, se revisó cada decisión contra fuentes primarias.
> Veredictos: **se mantiene**, **se mantiene con ajustes**, **a confirmar**.

| Decisión | Veredicto | Resumen |
|---|---|---|
| D2 Módulos: `:androidApp` + `:composeApp` | Se mantiene con ajustes | La tarea de tests cambia; Konsist sí soporta Kotlin 2.4.21 |
| D3 Koin + plugin de compilador | Se mantiene con ajustes | Se corrige una afirmación mía; reglas de diseño nuevas |
| D4 Navigation 3 | Se mantiene con ajustes | Riesgo concreto en iOS (CMP-9338) y ViewModel por entrada |
| D5 `Outcome<T, E : AppError>` | Se mantiene | Rich Errors aún no existe; la ruta de migración sigue abierta |
| D6 MVVM + MVI ligero | **A confirmar** | La guía oficial no recomienda un manejador único de acciones |
| D7 Interfaces + Room 3 + DataStore | Se mantiene | Spike de KSP pendiente (Fase 0) |
| D8 Componentes en tres niveles | Se mantiene | — |

## D2 — Módulos Gradle
- La [guía oficial de modularización](https://developer.android.com/topic/modularization) dice que un proyecto pequeño puede quedarse en un módulo y advierte contra la sobremodularización. Sin umbral numérico: depende del crecimiento esperado.
- **Ajuste 1 (tests):** con `com.android.kotlin.multiplatform.library` no hay variantes y los tests de host son opt-in (`withHostTest { }`). La tarea `testDebugUnitTest` de la línea base (117 tests) cambiará de nombre; hay que localizarla tras la separación (`tasks --all | grep -i test`) y actualizar todas las verificaciones del plan.
- **Ajuste 2 (test de arquitectura):** Konsist 0.18.1 (2026-10-10) declara `kotlin-compiler-embeddable` **2.4.21** en su POM y `.module`: coincide con el Kotlin del proyecto. La página de compatibilidad de su doc está desfasada (2.0.20). Fallback sin dependencia: un test de ~30 líneas que recorra los `import` por paquete.

## D3 — Koin
- **Corrección a lo que dije:** "el compile de iOS detectaría los errores del grafo" es solo cierto bajo condiciones. Según la [página de seguridad en compilación](https://insert-koin.io/docs/reference/koin-compiler/compile-safety): un módulo de librería **sin punto de entrada no recibe diagnósticos de dependencias que faltan**; la página no confirma KMP ni iOS; Kotlin 2.4.21 no está en la lista verificada del plugin (avisa y continúa).
- **`verify()` de `koin-test` es solo JVM** (en Android, `androidVerify()`), usa reflexión y no está en `commonTest`; la propia doc 4.2 dice que el plugin lo hace innecesario donde aplica. El "test de verificación del grafo" será un complemento en tests de host/JVM, no la defensa principal.
- **Reglas de diseño (van a AGENTS.md):**
  1. Un único `initKoin(...)` en `commonMain` de `:composeApp` (con el plugin aplicado ahí) llamado desde `androidApp` y desde `MainViewController`; así el punto de entrada ve todo el grafo.
  2. Bindings de plataforma en `androidMain`/`iosMain` de `:composeApp`; `androidApp` solo pasa `androidContext`.
  3. Usar el DSL del plugin (`single<T>()`, `factory<T>()`, `viewModel<T>()`), no `single { A(get()) }`: las lambdas manuales no añaden aristas al chequeo de ciclos.
  4. `koin-compose-navigation3` está marcado `@KoinExperimentalAPI` en toda su superficie: preferir `entryProvider` de Nav3 + `koinViewModel { parametersOf(route) }`.
  5. Los módulos cargados con `loadKoinModules` tras `startKoin` quedan fuera del chequeo.
- Plugin 1.2.1 (2026-09-10) estable. Plan B si rompe con 2.4.21: fijar Kotlin 2.4.20.

## D4 — Navigation 3
- [CMP-9338](https://youtrack.jetbrains.com/issue/CMP-9338): en iOS, el gesto de deslizar para volver se salta un `onBack` bloqueado y muestra brevemente la pantalla anterior. En YouTrack figura **resuelto** (2026-01-05, estado "Answered", objetivo Navigation3 1.0.0-alpha05, sin versión de arreglo): **no hay confirmación de que esté arreglado**. Es exactamente la cascada de atrás de este proyecto (`ManejarAtras`: ficha → sheet → …, ver `docs/designs/2026-10-16-google-maps-view-design.md` §5).
- El spike debe probar la **cascada de atrás en iOS**, no solo la navegación básica.
- Un ViewModel por entrada exige `rememberViewModelStoreNavEntryDecorator()` y `rememberSaveableStateHolderNavEntryDecorator()`; sin ellos todas las entradas comparten el almacén de la Activity.
- **Punto de planificación:** hoy el `GasolinerasViewModel` se comparte entre lista y detalle (`viewModel.gasolineraPorId`). Con ViewModel por entrada, el detalle necesitará otra fuente de estado (p. ej. las "estaciones conocidas" del repositorio).
- Las animaciones compartidas tienen API (`sharedTransitionScope` en `NavDisplay`); la paridad en el port multiplataforma sigue sin confirmar.

## D5 — Errores
- Rich Errors ([KEEP-0462](https://github.com/Kotlin/KEEP/blob/main/proposals/KEEP-0462-rich-errors.md)) sigue en discusión pública; no está en Kotlin 2.4. No cambia la decisión.
- La guía oficial de [producción de estado](https://developer.android.com/topic/architecture/ui-layer/state-production) usa el mismo patrón de reenviar `CancellationException`, lo que confirma el fallo detectado en los `runCatching` sobre funciones `suspend`.
- Mantener `Outcome` en las fronteras de repositorio y caso de uso para que una migración futura sea local.

## D6 — MVVM y MVI ligero
- La [guía de eventos de UI](https://developer.android.com/topic/architecture/ui-layer/events) recomienda **una función con nombre por acción** (`refreshNews()`, `userMessageShown()`), no un manejador genérico ni un tipo sellado de eventos. `sealed Action` + `onAction` es práctica de la comunidad (Orbit 12.0.1, Circuit; ambos activos), no guía de Google.
- Sí está alineado con la guía lo que de verdad arregla el ViewModel gigante: **extraer la lógica a clases** y elevar el estado.
- Los eventos puntuales van **como estado consumible**, no como canal (alineado con lo decidido).
- Regla nueva, ya confirmada por la guía: **no lanzar trabajo asíncrono en `init`**. El `GasolinerasViewModel` actual lo hace (`init { viewModelScope.launch { … collectLatest … } }`).
- Pendiente de confirmar con el usuario: MVI ligero (`Action` + `onAction`) en Explorar y Ruta, o funciones por acción en todas.

## D7 — Persistencia
- Se mantiene (ver `01-investigacion-persistencia.md`). El riesgo de KSP con el plugin de librería de AGP 9 entra en la Fase 0.

## Fase 0 — Spikes agrupados tras la separación AGP 9
Verificar juntos, con Kotlin 2.4.21 y el plugin `com.android.kotlin.multiplatform.library`:
1. KSP + Room 3.
2. Plugin de compilador de Koin (grafo + punto de entrada común).
3. Konsist (o el fallback de imports).
4. Navigation 3 en iOS: cascada de atrás (CMP-9338) y animaciones compartidas.
5. Nueva tarea de tests de host y `compileKotlinIosSimulatorArm64` / `compileTestKotlinIosSimulatorArm64` como puertas.

Plan B si algún plugin rompe: fijar Kotlin 2.4.20 (versión contra la que se verificó el plugin de Koin y se construyó Metro).
