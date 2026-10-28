# R8 · Rama 1 · `spike/r8-adaptive` (de usar y tirar)

> Se guarda en el spike como `docs/plans/2026-10-28-r8-spike-adaptive.md`. Lo redacta Opus y lo ejecuta Sonnet en la sesión principal.

## Contexto

La rama 5 de R8 (`feat/r8-adaptive`, A-03) tiene que convertir la ficha en una entrada de la pila de Navigation 3, con dos paneles a partir de ~720 dp (D8). Hoy la decisión de uno o dos paneles se toma en `App.kt` (`TWO_PANE_WIDTH = 840.dp`, o 600 en horizontal) y `ExploreHost.TwoPanes()` pinta un `Row` hecho a mano. La ficha de la derecha no está en la pila: sale de `ExploreViewModel.selection`.

La duda (D3) es si la biblioteca oficial `org.jetbrains.compose.material3.adaptive:adaptive-navigation3:1.3.0` sirve con nuestra pila o si hacemos una estrategia propia. El spike lo resuelve con siete criterios (CA1–CA7) y termina en la **parada P1**. El usuario ya autorizó probar la dependencia **solo en esta rama**. La rama no se integra; a `master` solo va el informe.

**Comprobado antes de escribir este plan:**
- **Plataformas:** la 1.3.0 está en Maven Central para android, iosArm64, iosSimulatorArm64 y wasmJs.
- **Versiones contra las que se compiló:** CMP 1.10.0, `navigation3-ui` 1.1.0 y `navigationevent-compose` 1.0.1. Las nuestras son CMP 1.12.2 y navigation3 1.2.0-rc01. **El riesgo es la compatibilidad binaria** (CA1/CA2).
- **API (fuentes de la 1.3.0):**
  - `rememberListDetailSceneStrategy<T>(shouldHandleSinglePaneLayout = false, backNavigationBehavior, directive: PaneScaffoldDirective = calculatePaneScaffoldDirective(currentWindowAdaptiveInfoV2()), …)` lleva `@ExperimentalMaterial3AdaptiveApi`.
  - Las entradas se marcan con `ListDetailSceneStrategy.listPane(sceneKey, detailPlaceholder)`, `detailPane()` y `extraPane()`.
  - Con un solo panel la estrategia devuelve `null` y `NavDisplay` cae en `SinglePaneSceneStrategy`.
  - **El `directive` es un parámetro:** el umbral propio de CA5 es posible en principio.
- **`NavDisplay` 1.2.0-rc01:** tiene la sobrecarga `sceneStrategies: List<SceneStrategy<T>>`.

## Enfoque (mínimo, solo para medir)

- **El ViewModel sigue mandando:** la selección vive en `ExploreViewModel`. En el modo de dos paneles se **sincroniza con la pila**: si hay estación seleccionada, `Route.Detail(id)` queda encima de `Route.Explore`; si no, se quita. El teléfono no cambia (ficha en la hoja, sin `Route.Detail`).
- **Por qué así:** el rediseño de la rama 5 (la selección sale del ViewModel) no se adelanta aquí; solo se mide si la biblioteca aguanta.
- **«Atrás» con dos paneles:** pueden dispararse dos manejadores. Uno es el `HandleBack` de Explore (`ExploreScreenContent.kt:131`), que limpia la selección. El otro es el de `NavDisplay`, que quita `Route.Detail`. Los dos convergen por la sincronización. Qué gana y si hace falta pulsar dos veces es justo lo que mide CA3.

## Tareas

- [ ] **T0 · Preparar.**
  - Worktree `C:\Users\Tidop\r8-spike` en la rama `spike/r8-adaptive`, ya creado desde `origin/master` `e611f2c` y sin upstream.
  - **`local.properties` lo copia el usuario** (el hook lo bloquea): `copy C:\Users\Tidop\r8\local.properties C:\Users\Tidop\r8-spike\local.properties`.
  - Gradle siempre con el candado (`AGENTS.md` §2, el de `gasolineras-worker`) y en segundo plano. Antes, comprobar que no queda un candado huérfano: mirar su fecha y si hay un `java` con la CPU subiendo.
- [ ] **T1 · Medida de base (CA7, antes de la dependencia).**
  - `./gradlew :androidApp:assembleDebug` y `./gradlew :shared:wasmJsBrowserDistribution`, cada uno con candado y por separado.
  - Anotar en el informe el tamaño de `androidApp/build/outputs/apk/debug/*.apk` y la suma de `shared/build/dist/wasmJs/productionExecutable` (`du -sb`).
- [ ] **T2 · Dependencia** (autorizada para el spike).
  - `gradle/libs.versions.toml`: `compose-adaptive = "1.3.0"` y `compose-adaptive-navigation3 = { module = "org.jetbrains.compose.material3.adaptive:adaptive-navigation3", version.ref = "compose-adaptive" }`.
  - `shared/build.gradle.kts`: añadirla a `commonMain.dependencies`.
  - `./gradlew :shared:compileKotlinWasmJs`. Si falla por binarios, se anota el error literal (CA1 falla) y se salta a T6, pruebas e informe.
  - Commit `chore: spike, adaptive-navigation3 1.3.0`.
- [ ] **T3 · Umbral propio y estrategia.**
  - `App.kt`: `TWO_PANE_WIDTH = 720.dp` (D8), conservando la regla de horizontal ≥ 600.
  - `AppNavigation.kt`: con el `twoPanes` que ya llega, construir el directive.
    - Forma: `paneDirective(twoPanes) = calculatePaneScaffoldDirective(currentWindowAdaptiveInfoV2()).copy(maxHorizontalPartitions = if (twoPanes) 2 else 1)`.
    - Si `copy` no existe, usar el constructor público y anotarlo.
  - Pasar a `NavDisplay(sceneStrategies = listOf(rememberListDetailSceneStrategy<NavKey>(directive = …)))` con `@OptIn(ExperimentalMaterial3AdaptiveApi::class)`.
  - **Anotar cada opt-in que pida el compilador** (CA2).
- [ ] **T4 · Entradas con metadatos.**
  - `Route.Explore`: `metadata = ListDetailSceneStrategy.listPane(detailPlaceholder = { NoStationSelected() })`. `NoStationSelected` pasa de `private` a `internal` en `ExploreHost.kt`.
  - `Route.Detail`: `metadata = fastFade() + ListDetailSceneStrategy.detailPane()`.
  - Con dos paneles, la entrada de Explore pinta `host.ListPane(detailInSheet = false)` en lugar de `host.TwoPanes()`. `TwoPanes` queda sin usar (se anota; no se borra en el spike).
- [ ] **T5 · Sincronización selección ↔ pila** (solo con `twoPanes`).
  - En la entrada de Explore, un `LaunchedEffect` sobre `state.selection.paneDetailId(detailInSheet = false)` (de `ExploreSelectionView.kt`).
    - Con un id distinto del de arriba: quitar los `Route.Detail` que haya encima de Explore y añadir `Route.Detail(id)`.
    - Con `null`: quitarlos.
  - En el `onBack` de la entrada `Route.Detail`: `navigator.back()` y `ExploreEvent.SelectionCleared`.
  - El `onStationClick` de la ficha (gasolinera cercana) emite `ExploreEvent.DetailOpened(it)` cuando hay dos paneles (como hoy en `TwoPanes`) y `push` cuando hay uno.
  - Compilar Android y web. Commit `feat: spike, lista y ficha con ListDetailSceneStrategy`.
- [ ] **T6 · Medidas y evidencias** (la columna CA de la tabla de abajo). Capturas en `docs/designs/capturas-r8/spike/`.
- [ ] **T7 · Informe** `docs/refactor/21-spike-adaptive.md`.
  - Contenido: CA1–CA7, cada uno con PASA/FALLA y evidencia (comando y salida resumida, captura o tamaño); opt-ins; errores literales; recomendación para P1.
  - Commit `docs: informe del spike de adaptive-navigation3`.
- [ ] **T8 · Parada P1.** Avisar al usuario para que pruebe a mano (abajo) y decida A, B o C.

## Criterios y cómo se comprueban

| CA | Comprobación | Pasa si |
|---|---|---|
| CA1 | Puerta de iOS (`AGENTS.md` §2) y `:shared:compileKotlinWasmJs`, con candado | verde |
| CA2 | `:androidApp:assembleDebug` (`allWarningsAsErrors`) | verde, sin avisos; opt-ins anotados |
| CA3 | Web a 820 y 1440 px (distribución servida en 8770, `tools/web-checks/lib.mjs` de la rama 0 copiado al spike o guion suelto en el scratchpad): abrir ficha, Escape y luego el «atrás» del navegador. Repetir a 412 (un panel, ficha en la hoja) | una pulsación cierra la ficha en los tres anchos; otra más no sale de la app mientras quede algo abierto |
| CA4 | Emulador `emulator-5554` en horizontal (≥ 600 dp, dos paneles) y en vertical: gesto de atrás predictivo con la ficha abierta | anima y cierra la ficha; nada se rompe |
| CA5 | Web a 820 px y emulador de tableta en vertical (o `adb shell wm size 1600x2560` + densidad para ~760 dp; restaurar con `wm size reset`) | dos paneles entre 720 y 839 dp |
| CA6 | Android con dos paneles: mapa en el panel de la lista, hoja arrastrable | mapa visible, hoja sin romperse |
| CA7 | Tamaños de T1 frente a los mismos tras T5 | se anota la diferencia (no bloquea) |

Además, sin bloquear: `:shared:testAndroidHostTest` y `:shared:detekt` para ver si se rompe algo existente. Se anota y no se arregla, porque el spike no se integra.

## Prueba manual del usuario (en la parada P1)

1. **Web:** abrir `http://localhost:8770` a unos 820 px de ancho. Debe haber lista y ficha lado a lado. Probar Escape y el «atrás» del navegador con la ficha abierta.
2. **Emulador o móvil Android:** instalar el APK del spike. En horizontal, dos paneles con mapa; gesto de atrás con la ficha abierta. En vertical, la ficha sigue en la hoja como siempre.
3. Decidir **P1**:
   - **A:** adoptar la dependencia en la rama 5. Recomendada si pasan CA1–CA6.
   - **B:** estrategia propia en `core/navigation`. Recomendada si fallan CA5 o CA3.
   - **C:** seguir con `TwoPanes` y solo bajar el umbral.

## Ficheros que se tocan (solo en el spike)

`gradle/libs.versions.toml`, `shared/build.gradle.kts`, `shared/src/commonMain/kotlin/com/example/gasolineras/App.kt`, `core/navigation/AppNavigation.kt`, `core/navigation/ExploreHost.kt`. Además: `docs/refactor/21-spike-adaptive.md`, `docs/designs/capturas-r8/spike/` y este plan.

## Fuera de alcance

- Sin TDD ni tests nuevos: es código de usar y tirar, que no entra en `master`.
- Sin quitar la selección del ViewModel, sin borrar `TwoPanes` y sin tocar iOS más allá de compilar. Enlazar y ejecutar iOS necesita Mac.
- Sin push del spike salvo orden del usuario. El informe llega a `master` por una rama `docs/` o dentro de la rama 5, según P1.

## Rama 2 (`feat/r8-tokens`)

Depende de la rama 0 en `master` (`ArchitectureTest.kt` y el grafo del plan de R8 §2), así que **espera al merge del PR #47**, que es decisión del usuario. Cuando esté integrada, su plan se redacta con Opus en modo plan a partir del esbozo de §5 del plan de R8 y arranca en paralelo con lo que quede del spike.
