# Explorar sin ubicación — plan

> **Para quien ejecute:** `mobiai-mobile-executing-plans-with-subagents` (un subagente por tarea; la sesión principal coordina, revisa y hace las preguntas al usuario). Pasos con casillas `- [ ]`; se marcan al terminar cada uno. El modelo de cada tarea va en su título: **Sonnet** si hay lógica, TDD o diagnóstico; **Haiku** si es mecánica. **Escalar a Opus (esfuerzo high o xhigh)** si el mismo fallo sale dos veces, si la causa raíz de la Tarea 1 no es la hipótesis H1 o si una revisión vuelve a fallar (`AGENTS.md` §1).

> **Reglas duras:** carpeta de trabajo `C:\Users\Tidop\AppData\Roaming\warp\Warp\data\worktrees\GasolinerasKMP\refactor-arquitectura` (Git Bash: `/c/Users/Tidop/AppData/Roaming/warp/Warp/data/worktrees/GasolinerasKMP/refactor-arquitectura`; **todo comando empieza por `cd <esa ruta> &&`**). Rama **`feat/explorar-sin-ubicacion`** (ya creada desde `origin/master`, `35f366a`); un solo PR. Gradle siempre **con candado** y con `timeout: 600000` o en segundo plano, como en `docs/plans/2026-10-24-web-primera-version.md` §3 (`L="$(cygpath -u "$TEMP")/gasolineras-gradle.lock"; until mkdir "$L" 2>/dev/null; do sleep 20; done; ./gradlew <tareas> --console=plain -q 2>&1 | tail -30; rmdir "$L"`); las tareas web (`wasmJsBrowserTest`, `wasmJsBrowser*Distribution`) se lanzan solas. **Sin dependencias nuevas.** Textos de usuario solo en `shared/src/commonMain/composeResources/values/strings.xml`; código, KDoc y nombres de tests en inglés. Las decisiones por plataforma, solo en la raíz de navegación (`AppNavigation`/`ExploreHost`, que ya bajan `showMap`). Solo `git add` de ficheros concretos; un commit local por tarea, con prefijo de tipo y **sin** `Co-Authored-By` ni firma; sin `push`, PR, merge, `rebase`, `reset` ni `stash` (`AGENTS.md` §8–§9).

**Objetivo:** tres arreglos en Explorar, en este orden: (1) que la barra «Cambios sin guardar» no tape el selector Mejor/Barata/Cerca sin mapa; (2) que un sitio elegido a mano cuente como posición para ordenar y para el radio, y que el orden mostrado sin posición sea el que de verdad se aplica; (3) que, sin ubicación, salga una vez por sesión un popup para elegir ciudad o calle y radio, y después un chip fijo «Sin ubicación, elegir sitio» que lo reabre.

**Arquitectura:** la lógica nueva es pura y se prueba en `commonTest`: `listPanelTop` (maquetación sin mapa), `shownSortOrder` (orden aplicado), `placePrompt` (popup, chip o nada) y `recenterShown` (botón de ubicación). El `ExploreViewModel` guarda en memoria (sin persistir) si el popup ya se ofreció y la consulta del popup, que es **un flujo distinto** del buscador principal; todo llega a la UI dentro del único `uiState` y entra por `onEvent`. La UI son componentes sin estado: `PlacePickerDialog`, `NoLocationChip` y `RadiusSelector`. `PlaceField` y `PlaceSuggestions` suben de `features/route` a `core/ui/components` porque los usa una segunda funcionalidad (`AGENTS.md` §6; `ArchitectureTest` prohíbe importar una funcionalidad desde otra). Todo es código común: el popup y el chip salen también en Android e iOS cuando no hay ubicación.

**Pila:** la de `master` (Kotlin 2.4.21, Compose Multiplatform 1.12.2, Koin 4.2.2), kotlin.test con `runTest` y fakes (`FakeRoutePlanner`, `FakeProfilesRepository`, `LocationRepositoryImpl` real), y Playwright (Chromium) para la comprobación en el navegador.

**Plataforma:** KMP (Android, iOS y web `wasmJs`). Lo que cambia en Android e iOS: el popup y el chip cuando se deniega la ubicación, el orden mostrado sin posición (se ve «Barata» en vez de un «Mejor» que no se aplica) y el radio de Filtros, que se activa con un sitio elegido. El botón de ubicación con mapa no cambia.

Fuentes: `AGENTS.md`; `docs/plans/2026-10-24-web-primera-version.md` (§3, convenciones de ejecución y prueba en navegador); `docs/handoff/2026-10-24-web-r7-pr3.md` (fleco «Explorar no tiene aviso de permiso denegado») y `docs/handoff/2026-10-24-web-r7-pr4.md` (línea base: host **566**, navegador **510**).

---

## 0. Punto de partida comprobado en el código (2026-10-26, `35f366a`)

Rutas desde `shared/src/commonMain/kotlin/com/example/gasolineras/`.

| Pieza | Estado real | Qué hace este plan |
|---|---|---|
| Barra «Cambios sin guardar» | `ProfileChangesBar` (`core/ui/components/ProfileChangesBar.kt:79`), dibujada en `ExploreOverlays` (`features/explore/ui/ExploreScreenContent.kt:301-355`) con `.align(TopCenter).padding(top = layout.headerBorder + 8.dp).offset { pillMargin }`, **fuera** de la cabecera medida: está pensada para flotar sobre el mapa | Tarea 1 |
| Lista sin mapa | `ExploreListPanel` (`features/explore/ui/ExploreSheet.kt:129-139`): `Box(Modifier.fillMaxSize().padding(top = layout.headerBorder + 8.dp))`; se dibuja **después** de `ExploreOverlays` y su primera fila es el resumen más `ConnectedButtons` (`features/explore/ui/components/StationsSheetContent.kt:130-170`), sin fondo propio | Tarea 1 |
| Indicador de actualización | `LinearWavyProgressIndicator` dentro de la columna de la cabecera (`ExploreScreenContent.kt:291-293`), por debajo de `headerHeight` (`ExploreScreenState.kt:100` solo suma buscador, hueco y chips); con mapa, `pillMargin` (8 dp) baja la barra y la píldora para dejarle sitio | Tarea 1 |
| Hoja con mapa en `EXPANDED` | `topBarHeight = layout.headerBorder + 8.dp` (`ExploreSheet.kt:49`), la misma altura que la barra; la hoja se dibuja después: **SUPUESTO** que la barra queda tapada (no superpuesta) | Se comprueba en la Tarea 1 |
| Posición de la lista | `center = effectiveCenter(location, area)` (`ExploreViewModel.kt:202`; `features/explore/domain/SearchCenter.kt:11`) alimenta `computeDistances`, `explore` (orden, radio y coste real) y `computeLoadArea`: **un sitio de Photon (`PlaceSuggestionPicked` → `searchAround` → `area`) ya cuenta como posición en el dominio** | Sin cambios en el dominio |
| `location` en el estado | `ExploreViewModel.kt:236` sustituye `location` por la ubicación real del usuario (para pintarlo en su sitio en el mapa) | Se mantiene; se añade `hasSearchPosition` |
| Distancia en la ficha | `snapshotOf` (`ExploreViewModel.kt:389-397`) publica ese `location` real: con un sitio elegido y sin GPS, las filas de la lista dicen «X km» (desde el sitio) y la ficha no da distancia. **Ya pasa hoy** con la búsqueda por zona del mapa | Fuera de alcance; no es una regresión. Se anota como problema abierto en el traspaso |
| Selector de orden | `withLocation = state.location is LocationState.Available` y `enabled = { withLocation \|\| it == SortOrder.PRICE }` (`StationsSheetContent.kt:161-168`): con un sitio elegido y sin GPS solo deja «Barata», aunque la lista ya esté ordenada desde el sitio | Tarea 2 |
| Otros usos de la misma condición | Radio de Filtros: `locationAvailable = state.location is LocationState.Available` (`ExploreScreenContent.kt:508`, `FiltersSheet.kt:61, 90, 101`); `PagedList resetKey` (`StationsSheetContent.kt:190`) | Tarea 2 |
| Orden sin posición | `sortResults(results, if (position == null) SortOrder.PRICE else filters.sortOrder, …)` (`features/explore/domain/Exploration.kt:78`): se ordena por precio, pero el selector enseña el orden del perfil (BEST por defecto, `core/domain/Profile.kt:12`) deshabilitado. Al pulsar «Barata», `filters.sortOrder` pasa a PRICE, `profileModified` sale a `true` y aparece la barra; «Mejor» no se puede volver a elegir | Tarea 2 (`shownSortOrder`) |
| Búsqueda de sitios | `places` (`ExploreViewModel.kt:244-257`) sale del texto del buscador principal, `search`. Un texto no vacío **filtra la lista por texto y fuerza `LoadArea.All`** (`features/explore/domain/LoadAreas.kt:14`): el popup **no puede reutilizar `search`** | Tarea 4: flujo `placeQuery` propio con la misma tubería |
| Elegir sitio | `ExploreActions.pickPlace` (`features/explore/ui/ExploreActions.kt:108-114`): háptica, quitar el foco, `SelectionCleared`, `PlaceSuggestionPicked` y la cámara al sitio | Se reutiliza tal cual desde el popup |
| Componentes de sitio | `PlaceField` y `PlaceSuggestions` en `features/route/ui/components/` | Suben a `core/ui/components` (Tarea 3) |
| Selector de radio | `RADII_KM = listOf(5, 10, 25, 50, null)` (`core/domain/Filters.kt:8`); grupo de `ToggleButton` en línea dentro de `FiltersSheet.kt:88-115`; evento `RadiusSelected` | Se extrae `RadiusSelector` (Tarea 3) |
| El sitio se pierde | `applyProfile` pone `area.value = null` (`ExploreViewModel.kt:456`): pasa con «Restaurar», con un cambio de perfil y al volver tras un rato fuera (`AppStarted`) | Parada **P4** |
| Botón «Centrar en mi ubicación» | `recenter()` (`ExploreActions.kt:94-99`) hace tres cosas: (a) si hay `area`, `BackToMyLocation` (**sí cambia la lista sin mapa**); (b) con ubicación, mover la cámara (**lo único muerto sin mapa**); (c) sin ubicación, volver a pedirla (en web, tras denegar, el navegador contesta al momento `PERMISSION_DENIED` y no se ve nada). Visible si `showMap \|\| detalle no en el panel` (`ExploreScreenContent.kt:157`) | Tarea 5 (`recenterShown`, decisión 1.2.3) |
| Cuándo se pide la ubicación | `exploreEffects`: si `Unknown`, `requestLocationAccess()` (`ExploreActions.kt:230-232`); `LocationRepositoryImpl` guarda la última posición conocida si llega `Unavailable` (`core/data/LocationRepositoryImpl.kt:31`) | `placePrompt` solo actúa con `Denied` o `Unavailable` |
| Vida del ViewModel | Uno solo, en la raíz de navegación (`core/navigation/AppNavigation.kt`, `ExploreHost`): sobrevive a la navegación y al giro; se pierde al cerrar la app o recargar la pestaña | «Una vez por sesión» = un campo del ViewModel (1.2.1) |
| Línea base de tests | Host 566 y navegador 510 (`docs/handoff/2026-10-24-web-r7-pr4.md:9`) | Se suman los nuevos |

---

## 1. Decisiones

### 1.1 Ya tomadas por el usuario (fijas)

- **Opción C** para la falta de ubicación: popup **una sola vez** con buscador de ciudad o calle (Photon, `PlaceSuggestionPicked`) y el selector de radio de siempre (`RadiusSelected`/`RADII_KM`, medido desde el centro del sitio elegido); si se cierra sin elegir, chip fijo **«Sin ubicación, elegir sitio»** que lo reabre; el sitio elegido es la posición de la lista y se recuerda como hoy la búsqueda por zona. Código común.
- Explorar sin mapa en web = lista fija a pantalla completa (P2 de R7, respuesta A).

### 1.2 Decisiones menores (aplicadas sin preguntar; revertibles)

1. **«Una vez» = una vez por sesión de la app, en memoria del `ExploreViewModel`**, sin persistir. Razón: es lo que pidió el usuario; el ViewModel vive en la raíz de navegación, así que el popup no vuelve a salir al navegar ni al girar, y sí al reabrir la app o recargar la pestaña (cuando lo más probable es que siga sin ubicación). Sin `DataStore` no hay clave nueva ni código de transición.
2. **El chip va dentro de la cabecera de la lista** (la columna medida de `StationsSheetContent`, encima del resumen), no como otra capa flotante a `headerBorder`: una capa más repetiría el fallo de la Tarea 1. Con mapa, el `peek` de la hoja crece solo porque esa cabecera se mide (`onSummaryHeight`).
3. **«Centrar en mi ubicación» sin mapa: visible solo cuando cambia algo** (`recenterShown`, Tarea 5): con la ubicación del usuario **y** un sitio o zona elegidos, para volver a buscar cerca de él, con la descripción «Buscar cerca de mí» en vez de «Centrar en mi ubicación». Oculto con la ubicación y sin zona (centrar no hace nada sin mapa) y oculto sin ubicación (pedirla otra vez tras denegar no hace nada visible en el navegador, y el chip ya es la entrada para elegir sitio). **Con mapa no cambia.** Se descartan: «siempre oculto sin mapa» (se perdería la vuelta a la ubicación tras elegir un sitio) y «sin ubicación, reabrir el popup» (dos botones para lo mismo).
4. **El orden mostrado es el aplicado:** `shownSortOrder(chosen, hasPosition)` (PRICE sin posición) se calcula en el dominio, lo usan `explore` y el selector, y **no** se escribe en `filters` (escribirlo marcaría el perfil como modificado, que es justo cómo el usuario llegó a la barra). Sin posición, «Barata» sale marcada y «Mejor» y «Cerca» deshabilitadas con la descripción «Activa la ubicación o elige un sitio»; al elegir un sitio vuelve el orden del perfil.
5. **Textos nuevos** (español; el usuario puede cambiarlos al revisar el plan):
   - `place_picker_title`: «¿Dónde buscas gasolineras?»
   - `place_picker_text`: «No tenemos tu ubicación. Elige una ciudad o una calle y la distancia máxima.»
   - `place_picker_field`: «Ciudad o calle»
   - `place_picker_placeholder`: «Por ejemplo, Toledo»
   - `place_picker_later`: «Ahora no»
   - `no_location_chip`: «Sin ubicación, elegir sitio» (texto del usuario)
   - `location_search_near_me`: «Buscar cerca de mí»
   - Cambian: `sheet_enable_location` «Activa la ubicación» → «Activa la ubicación o elige un sitio»; `filters_radius_help` «Necesita tu ubicación.» → «Necesita tu ubicación o un sitio elegido.»


> **Respondidas por el usuario (2026-10-26): P1 = A, P2 = A, P3 = A, P4 = B, P5 = A** (todas las recomendadas).
### 1.3 Puntos de parada: preguntas al usuario

Se hacen **de una en una**, con estas opciones. Nada que dependa de una respuesta se implementa antes de tenerla. La sesión principal puede hacerlas todas al presentar el plan, porque ninguna necesita la implementación, y así la Tarea 4 no espera.

**P1 · ¿El sitio elegido se guarda entre sesiones?** *Bloquea:* nada si sale A; con B o C, una tarea más fuera de este plan.
- **A) No:** vive en memoria, como hoy la búsqueda por zona; al reabrir la app vuelve el popup. A favor: es lo que dice la decisión C («como hoy la búsqueda por zona»); sin almacenamiento nuevo; el popup de la sesión siguiente lo resuelve en dos toques. En contra: en web, cada recarga pregunta otra vez.
- **B) Sí, en `UserPreferencesRepository`** (DataStore; `WebLocalStorage` en web), y se usa como posición mientras no haya ubicación. A favor: en web, sin permiso, la app «recuerda la ciudad». En contra: una clave y un estado nuevos que hay que saber invalidar; el popup de «una vez por sesión» deja de tener sentido.
- **C) Sí, dentro del perfil de coche** (como el radio). A favor: cada perfil, su ciudad. En contra: cambia el esquema de Room y el editor de perfiles; mezcla «dónde estoy» con «qué coche llevo».
- **Recomendada: A.** Razón: cumple lo pedido sin almacenamiento nuevo; B se puede añadir después sin rehacer nada.

**P2 · Si la ubicación llega más tarde con un sitio elegido** (se concede el permiso después, o el GPS vuelve). *Bloquea:* el paso 4.7 de la Tarea 4.
- **A) Se queda el sitio:** la lista no se mueve; aparece el botón «Buscar cerca de mí» (1.2.3) para cambiar; el chip desaparece. A favor: la lista no cambia sola; ya es lo que hace `effectiveCenter` con la zona del mapa; cero código. En contra: el usuario que concede el permiso puede esperar ver lo suyo sin pulsar nada.
- **B) Se pasa sola a la ubicación** (`area = null` al llegar `Available`). A favor: «concedo y veo lo mío». En contra: la lista salta sin que el usuario lo pida; rompe la búsqueda por zona del mapa, que hoy sobrevive a una lectura nueva del GPS.
- **C) Se pregunta** con un snackbar «Usar tu ubicación». A favor: decide el usuario. En contra: texto, botón y estado nuevos.
- **Recomendada: A.** Razón: coherente con el mapa y sin sorpresas; el botón cubre el cambio.

**P3 · Si se vuelve a denegar en la misma sesión, ¿vuelve el popup?** (con mapa, el botón de ubicación pide el permiso otra vez). *Bloquea:* el paso 4.6 de la Tarea 4.
- **A) No: queda el chip.** A favor: «una vez» significa una vez; nada se impone dos veces. En contra: ninguno claro.
- **B) Sí, en cada denegación nueva.** A favor: siempre se ofrece la salida. En contra: insistente; en Android la segunda denegación llega sin diálogo del sistema y el popup saldría «solo».
- **C) Sí, pero solo si la denegación viene de que el usuario pidió la ubicación a mano.** A favor: responde a un gesto suyo. En contra: hay que distinguir el origen de la petición (estado nuevo en el ViewModel) por un caso raro.
- **Recomendada: A.** Razón: es la lectura literal de «una sola vez» y el chip está siempre a la vista.

**P4 · ¿«Restaurar», un cambio de perfil o volver tras un rato fuera borran el sitio elegido?** *Bloquea:* el paso 4.8 de la Tarea 4 (una regla en `applyProfile` y su test).
- **A) Sí, como hoy la zona:** `applyProfile` pone `area = null`, vuelve el chip y la lista queda otra vez sin posición. A favor: cero código; «Restaurar» deja exactamente el perfil. En contra: cambiar el radio en el popup ya hace salir la barra (P5); pulsar «Restaurar» quita también el sitio, y el usuario vuelve al punto de partida de los fallos 2 y 3.
- **B) No, mientras no haya ubicación propia:** sin ubicación, el sitio elegido es la posición, no un filtro del perfil. `applyProfile` solo borra `area` si `location` es `Available` (con ubicación, todo sigue como hoy). Se pierde al elegir otro sitio o con «Buscar cerca de mí». A favor: «Restaurar» devuelve los filtros del perfil sin dejar la lista sin posición. En contra: una regla más en `applyProfile`; con ubicación y sin ella, «Restaurar» hace cosas distintas con la zona.
- **C) Solo lo borra volver tras un rato fuera** (`AppStarted`), no «Restaurar» ni un cambio de perfil. A favor: tras una ausencia larga se pregunta de nuevo. En contra: el chip vuelve sin que el usuario haga nada, y hace falta distinguir el origen de `applyProfile`.
- **Recomendada: B.** Razón: es la única en la que «Restaurar», que la barra ofrece justo después de tocar el radio del popup, no reproduce el fallo 2.

**P5 · ¿El radio elegido en el popup cuenta como cambio sin guardar?** *Bloquea:* nada si sale A; con B o C, una tarea más.
- **A) Sí:** es `RadiusSelected`, como en Filtros; si difiere del perfil sale la barra (que tras la Tarea 1 ya no tapa nada) y se puede guardar en el perfil. A favor: una sola regla en toda la app; cero código. En contra: el usuario ve «Cambios sin guardar» justo después de usar el popup.
- **B) No:** `isModified` no mira el radio mientras no haya ubicación propia. A favor: sin barra tras el popup. En contra: una excepción en una regla de dominio; un radio que no se puede guardar en el perfil desde la barra.
- **C) El popup guarda el radio en el perfil activo** directamente. A favor: sin barra y persistido. En contra: escribe en el perfil sin que el usuario lo pida; en la siguiente sesión con ubicación ese radio también se aplica.
- **Recomendada: A.** Razón: la barra ya no molesta tras la Tarea 1, y B y C son excepciones que hay que explicar.

---

## 2. Reparto y orden

Un PR en `feat/explorar-sin-ubicacion`. **Orden:** Tarea 1 (fallo visible, independiente) → Tarea 2 (prerrequisito de la 4: sin `hasSearchPosition` el sitio elegido sigue sin desbloquear el orden) → Tarea 3 (mecánica; la 5 la necesita) → Tarea 4 (lógica; espera a P4 y conviene tener P2 y P3) → Tarea 5 (UI) → Tarea 6 (puerta, navegador y cierre). Todas tocan `ExploreScreenContent.kt`, `StationsSheetContent.kt` o `strings.xml`: **en serie**.

**Puerta** (la de `docs/plans/2026-10-24-web-primera-version.md` §3, con candado, cada orden en su propia invocación): `:shared:testAndroidHostTest` (**×3 con `--rerun-tasks`** en la Tarea 6: hay corrutinas) → `:shared:detekt` → iOS (`:shared:compileKotlinIosSimulatorArm64 :shared:compileKotlinIosArm64 :shared:compileIosMainKotlinMetadata :shared:compileTestKotlinIosSimulatorArm64`) → `:androidApp:assembleDebug` → `:shared:compileKotlinWasmJs` → `:shared:wasmJsBrowserTest` (sola) → `:shared:wasmJsBrowserDistribution` (sola). Las Tareas 1–5 pasan como mínimo `testAndroidHostTest`, `detekt` y `compileKotlinWasmJs` antes de su commit.

**Navegador** (como en R7 §3): `python tools/serve-web.py shared/build/dist/wasmJs/productionExecutable 8770` en segundo plano; Chromium con el plugin de Playwright (`mcp__plugin_playwright_playwright__*`, cargarlas con `ToolSearch`) en `http://127.0.0.1:8770/`; esperar a la lista con `browser_wait_for` (hasta ~6 s), no con esperas fijas. Anchos **412×915**, **820×1180**, **865×900** (el del usuario) y **1440×900**; tema oscuro y claro con `browser_emulate_media`. Capturas en `docs/refactor/spikes/r7-sin-ubicacion-<caso>-<ancho>-<tema>.png`.

**Ubicación en Playwright** (con `browser_run_code_unsafe` sobre el contexto):
- **Concedida:** `await context.grantPermissions(['geolocation']); await context.setGeolocation({ latitude: 40.4168, longitude: -3.7038 });` y recargar.
- **Denegada:** `await context.clearPermissions();` y recargar. **No dar por hecho** qué hace un contexto sin permiso: comprobarlo antes con `browser_evaluate` → `await new Promise(r => navigator.geolocation.getCurrentPosition(() => r('ok'), e => r(e.code), { timeout: 5000 }))`. Lo esperado es `1` (`PERMISSION_DENIED`). Si sale `3` (`TIMEOUT`, el aviso de permiso sigue pendiente), la app recibe `Unavailable`: también vale para el popup, pero se anota en el traspaso que el caso «denegado» de verdad no se ha probado en Chromium.

---

## 3. Tareas

### Tarea 1: La barra «Cambios sin guardar» tapa el orden sin mapa (Sonnet; skill `mobiai-mobile-debugging`; Opus si H1 no se confirma)

**Files:** Modify `features/explore/ui/ExploreLayout.kt`, `features/explore/ui/ExploreScreenContent.kt`, `features/explore/ui/ExploreSheet.kt`; Test `shared/src/commonTest/kotlin/com/example/gasolineras/features/explore/ui/ExploreLayoutTest.kt`.

**Hipótesis de partida H1:** sin mapa, `ExploreListPanel` empieza a `headerBorder + 8.dp` (`ExploreSheet.kt:136`), la **misma** altura a la que `ExploreOverlays` coloca `ProfileChangesBar` (`ExploreScreenContent.kt:331`). La barra es una capa flotante pensada para el hueco entre la cabecera y la hoja (sobre el mapa); sin mapa nadie empuja la lista hacia abajo, y la lista (sin fondo, dibujada después) pinta su resumen y los botones Mejor/Barata/Cerca **encima** de la barra. Por la misma causa, el indicador de actualización (`ExploreScreenContent.kt:291`), que queda fuera de `headerHeight`, cae sobre el resumen mientras `updating`. **Con mapa** no se superpone: en `PEEK`/`HALF` la barra flota sobre el mapa y en `EXPANDED` la hoja la tapa (SUPUESTO; se comprueba en 1.2).

- [x] **1.1 Reproducir en web** (sin tocar código): distribución de producción (puerta, último paso; con candado y sola), servidor y Chromium con **ubicación denegada**. Para que salga la barra, cambiar de combustible con los chips (`FuelSelected`: `profileModified` pasa a `true`). Capturas a 412, 820, 865 (oscuro) y 1440: `r7-sin-ubicacion-barra-antes-<ancho>-<tema>.png`. Anotar si la barra queda debajo o encima de los botones (con H1, la lista va **encima**) y si los botones de la barra responden al pulsarlos.
- [x] **1.2 Comprobar el lado Android** (con mapa): si hay un emulador o un dispositivo (`android` CLI o `mobiai-android-device`), `:androidApp:assembleDebug`, instalar, cambiar de combustible y capturar la hoja en `PEEK`, `HALF` y `EXPANDED`. Si no hay ninguno, anotar «SIN VERIFICAR en Android» y seguir: el arreglo solo toca la rama sin mapa. Si en `EXPANDED` la barra queda tapada por la hoja, se anota como problema abierto en el traspaso (es otro fallo, fuera de este plan).
- [x] **1.3 Confirmar o descartar H1** leyendo el árbol en tiempo de ejecución si hace falta (`browser_snapshot` muestra la semántica de Compose: «Cambios sin guardar» y los botones de orden). **Si H1 no se confirma, parar y escalar a Opus** con las capturas; no probar parches a ciegas.
- [x] **1.4 Test que falla** en `ExploreLayoutTest.kt` (no existe `listPanelTop`, no compila):

```kotlin
    @Test
    fun `given neither the changes bar nor the update indicator when placing the list without a map then it starts under the header`() {
        // WHEN
        val top = listPanelTop(headerBorder = 100.dp, indicatorGap = 0.dp, barGap = 0.dp)

        // THEN
        assertEquals(108.dp, top)
    }

    @Test
    fun `given the changes bar when placing the list without a map then the list starts under the bar`() {
        // GIVEN: a 48 dp bar plus its 8 dp gap
        val barGap = 56.dp

        // WHEN
        val top = listPanelTop(headerBorder = 100.dp, indicatorGap = 0.dp, barGap = barGap)

        // THEN
        assertEquals(164.dp, top)
    }

    @Test
    fun `given the update indicator and the changes bar when placing the list without a map then both gaps add up`() {
        // WHEN
        val top = listPanelTop(headerBorder = 100.dp, indicatorGap = 8.dp, barGap = 56.dp)

        // THEN
        assertEquals(172.dp, top)
    }
```

- [x] **1.5 Implementación** en `ExploreLayout.kt`:

```kotlin
/**
 * Top of the list when there is no map. The "Unsaved changes" bar and the update indicator are overlays laid out
 * under the header (they float over the map); without a map the list must start below them, or they cover its first
 * row (the order buttons).
 */
internal fun listPanelTop(headerBorder: Dp, indicatorGap: Dp, barGap: Dp): Dp = headerBorder + 8.dp + indicatorGap + barGap
```

  En `ExploreScreenContent.kt`, subir de `ExploreOverlays` a `ExploreScreenContent` el cálculo de `pillMargin`, `barVisible`, `barHeight` y `barGap` (los mismos `animateDpAsState` con `motion.fastSpatialSpec()`), pasárselos a `ExploreOverlays` como parámetros y a `ExploreListPanel` como `top: () -> Dp = { listPanelTop(layout.headerBorder, pillMargin, barGap) }`. En `ExploreSheet.kt`, `ExploreListPanel` sustituye `padding(top = …)` por una colocación leída en la fase de *layout* (la animación no recompone la lista en cada fotograma):

```kotlin
    Box(
        Modifier
            .fillMaxSize()
            .layout { measurable, constraints ->
                val topPx = top().roundToPx().coerceIn(0, constraints.maxHeight)
                val placeable = measurable.measure(
                    constraints.copy(minHeight = 0, maxHeight = constraints.maxHeight - topPx)
                )
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, topPx) }
            }
    ) {
        ExploreSheetBody(state, screen, actions, layout, detail, bottomClearance = CONTROLS_CLEARANCE)
    }
```

  La rama con mapa (`ExploreSheet`) no cambia.
- [x] **1.6 Verificación:** `ExploreLayoutTest` en verde, `:shared:testAndroidHostTest`, `:shared:detekt`, `:shared:compileKotlinWasmJs` y distribución; repetir 1.1 y guardar `r7-sin-ubicacion-barra-despues-<ancho>-<tema>.png`: la barra queda entre los chips y el resumen, la lista baja con la animación de la barra al aparecer y sube al desaparecer, y los tres botones de la barra responden. Con «Actualizando» (forzar recarga), el indicador tampoco tapa el resumen.
- [x] **1.7 Commit:** `git add` de los cuatro ficheros y de las capturas, y `git commit -m "fix: sin mapa, la barra de cambios sin guardar ya no tapa el orden"`.

### Tarea 2: Un sitio elegido cuenta como posición; el orden mostrado es el aplicado (Sonnet, TDD)

**Files:** Modify `features/explore/domain/Exploration.kt`, `features/explore/ui/ExploreUiState.kt`, `features/explore/ui/ExploreViewModel.kt` (`buildUiState`), `features/explore/ui/components/StationsSheetContent.kt`, `features/explore/ui/ExploreScreenContent.kt` (`ExploreDialogs`), `composeResources/values/strings.xml`; Create `shared/src/commonTest/kotlin/com/example/gasolineras/features/explore/domain/ShownSortOrderTest.kt`; Test `…/features/explore/ui/BuildUiStateTest.kt`, `…/features/explore/ui/ExploreViewModelCharacterizationTest.kt`.

- [x] **2.1 Tests que fallan** (dominio), `ShownSortOrderTest.kt`:

```kotlin
class ShownSortOrderTest {

    @Test
    fun `given no position when choosing the shown order then it is price whatever was chosen`() {
        // WHEN
        val shown = SortOrder.entries.map { shownSortOrder(chosen = it, hasPosition = false) }

        // THEN
        assertEquals(List(SortOrder.entries.size) { SortOrder.PRICE }, shown)
    }

    @Test
    fun `given a position when choosing the shown order then it is the chosen one`() {
        // WHEN
        val shown = SortOrder.entries.map { shownSortOrder(chosen = it, hasPosition = true) }

        // THEN
        assertEquals(SortOrder.entries, shown)
    }
}
```

- [x] **2.2 Tests que fallan** (`BuildUiStateTest.kt`, mismos datos `data`, `sun`, `LITERS` y `NOW` del fichero):

```kotlin
    @Test
    fun `given no position when building the state then there is no search position and price is the shown order`() {
        // WHEN
        val state = buildUiState(data, Filters(sortOrder = SortOrder.BEST), LocationState.Denied, typicalLiters = LITERS, now = NOW)

        // THEN
        assertEquals(false, state.hasSearchPosition)
        assertEquals(SortOrder.PRICE, state.shownSortOrder)
        assertEquals(SortOrder.BEST, state.filters.sortOrder)
    }

    @Test
    fun `given a position when building the state then the shown order is the chosen one`() {
        // WHEN
        val state = buildUiState(data, Filters(sortOrder = SortOrder.DISTANCE), sun, typicalLiters = LITERS, now = NOW)

        // THEN
        assertEquals(true, state.hasSearchPosition)
        assertEquals(SortOrder.DISTANCE, state.shownSortOrder)
    }
```

- [x] **2.3 Tests que fallan** (`ExploreViewModelCharacterizationTest.kt`, con su `viewModel()`, `settled` e `ids()`; importar `Place` y `GeoCoordinate`):

```kotlin
    @Test
    fun `given the location is denied when a place is picked then the list is measured and sorted from the place`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = viewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            advanceUntilIdle()
            vm.onEvent(ExploreEvent.SortOrderSelected(SortOrder.DISTANCE))

            // WHEN
            vm.onEvent(ExploreEvent.PlaceSuggestionPicked(Place("Madrid", "Madrid", GeoCoordinate(40.4168, -3.7038))))
            advanceUntilIdle()
            val state = vm.settled { it.hasSearchPosition && it.results.isNotEmpty() }

            // THEN
            assertEquals(LocationState.Denied, state.location)
            assertEquals(SortOrder.DISTANCE, state.shownSortOrder)
            assertEquals(listOf("A", "F", "B", "C"), state.ids())
        }

    @Test
    fun `given the location is denied when nothing is picked then price is shown and the profile order is untouched`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = viewModel()

            // WHEN
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            advanceUntilIdle()
            val state = vm.settled { it.results.isNotEmpty() }

            // THEN
            assertEquals(false, state.hasSearchPosition)
            assertEquals(SortOrder.PRICE, state.shownSortOrder)
            assertEquals(SortOrder.BEST, state.filters.sortOrder)
            assertEquals(false, state.profileModified)
        }
```

- [x] **2.4 Implementación.** `Exploration.kt`:

```kotlin
/** Without a position there is no distance: whatever order was chosen, the list goes by price. */
fun shownSortOrder(chosen: SortOrder, hasPosition: Boolean): SortOrder = if (hasPosition) chosen else SortOrder.PRICE
```

  `Exploration` gana `val sortOrder: SortOrder` («the order really applied»); `explore` calcula `val order = shownSortOrder(filters.sortOrder, position != null)`, se lo pasa a `sortResults` (en lugar de la expresión de la línea 78) y lo devuelve. `ExploreUiState` gana:

```kotlin
    /** There is a point to measure distances from: the user's location or a chosen place or area. */
    val hasSearchPosition: Boolean = false,
    /** The order really applied: [Filters.sortOrder], or price when there is no position. */
    val shownSortOrder: SortOrder = SortOrder.PRICE,
```

  `buildUiState` los rellena con `hasSearchPosition = u is LocationState.Available` (`u` ya es el centro efectivo) y `shownSortOrder = exploration.sortOrder`. En `StationsSheetContent.kt`: `val withPosition = state.hasSearchPosition`; `selected = state.shownSortOrder`; `onSelection = { if (it != state.shownSortOrder) onSortOrderChange(it) }`; `enabled = { withPosition || it == SortOrder.PRICE }`; `resetKey = state.filters to state.hasSearchPosition`. En `ExploreDialogs`: `locationAvailable = state.hasSearchPosition` (el parámetro de `FiltersSheet` se renombra a `positionKnown`). `strings.xml`: los dos textos que cambian (1.2.5).
- [x] **2.5 Verificación:** los 6 tests nuevos en verde y los de siempre también (en particular `given the location is denied when listing then the whole country loads sorted by price without distances`, que no cambia). Después `:shared:testAndroidHostTest`, `:shared:detekt` y `:shared:compileKotlinWasmJs`.
- [x] **2.6 Commit:** `git commit -m "fix: un sitio elegido cuenta como posición y el orden mostrado es el aplicado"` (con `git add` de los ficheros de **Files**).

### Tarea 3: Buscador de sitios y selector de radio reutilizables (Haiku, mecánica)

**Files:** Move `features/route/ui/components/PlaceField.kt` and `PlaceSuggestions.kt` → `core/ui/components/` (paquete `com.example.gasolineras.core.ui.components`); Modify their imports in `features/route/ui/` (`grep -rn "PlaceField\|PlaceSuggestions" shared/src`); Create `features/explore/ui/components/RadiusSelector.kt`; Modify `features/explore/ui/FiltersSheet.kt`.

Excepción de `AGENTS.md` §7: es un movimiento sin cambio de comportamiento, así que no lleva test que falle; se verifica con los tests existentes en verde y las puertas de compilación.

- [x] **3.1** Mover los dos ficheros con `git mv`, cambiar su `package` y actualizar los `import` de la ruta. No cambia ni una línea de su cuerpo.
- [x] **3.2** Extraer de `FiltersSheet.kt:92-115` el `Row` de `ToggleButton` a:

```kotlin
/** The maximum distance, one choice among [RADII_KM] (null = all Spain), as a connected button group. */
@Composable
internal fun RadiusSelector(
    selected: Int?,
    enabled: Boolean,
    onChange: (Int?) -> Unit,
    modifier: Modifier = Modifier
)
```

  con el mismo cuerpo, y llamarlo desde `FiltersSheet` (`RadiusSelector(filters.radiusKm, positionKnown, onRadiusChange)`).
- [x] **3.3 Verificación:** `ArchitectureTest` en verde (ninguna funcionalidad importa otra), `:shared:testAndroidHostTest`, `:shared:detekt`, `:shared:compileKotlinWasmJs` y la puerta de iOS. En el navegador, Ruta sigue sugiriendo sitios (escribir «Toledo» en «Hasta»).
- [x] **3.4 Commit:** `git add` de los ficheros movidos, creados y modificados, y `git commit -m "refactor: buscador de sitios y selector de radio reutilizables"`.

### Tarea 4: Estado del selector de sitio sin ubicación (Sonnet, TDD; **bloquea: P4** para el paso 4.8; P3 y P2 para los pasos 4.6 y 4.7)

**Files:** Create `features/explore/domain/PlacePrompt.kt`, `shared/src/commonTest/kotlin/com/example/gasolineras/features/explore/domain/PlacePromptTest.kt`, `shared/src/commonTest/kotlin/com/example/gasolineras/features/explore/ui/ExploreViewModelPlacePickerTest.kt`; Modify `features/explore/ui/ExploreViewModel.kt`, `features/explore/ui/ExploreUiState.kt`.

- [x] **4.1 Tests que fallan** (dominio), `PlacePromptTest.kt`. Lugar de prueba: `private val toledo = GeoCoordinate(39.8628, -4.0273)`.

```kotlin
class PlacePromptTest {

    private val toledo = GeoCoordinate(39.8628, -4.0273)
    private val madrid = LocationState.Available(40.4168, -3.7038)

    @Test
    fun `given the location is still unknown when deciding the prompt then nothing is offered`() {
        assertEquals(PlacePrompt.NONE, placePrompt(LocationState.Unknown, area = null, PickerMemory()))
    }

    @Test
    fun `given the location is being requested when deciding the prompt then nothing is offered`() {
        assertEquals(PlacePrompt.NONE, placePrompt(LocationState.Requesting, area = null, PickerMemory()))
    }

    @Test
    fun `given the location is available when deciding the prompt then nothing is offered`() {
        assertEquals(PlacePrompt.NONE, placePrompt(madrid, area = null, PickerMemory()))
    }

    @Test
    fun `given the location is denied and a chosen area when deciding the prompt then nothing is offered`() {
        assertEquals(PlacePrompt.NONE, placePrompt(LocationState.Denied, area = toledo, PickerMemory()))
    }

    @Test
    fun `given the location is denied and the picker was never offered when deciding the prompt then the dialog opens`() {
        assertEquals(PlacePrompt.DIALOG, placePrompt(LocationState.Denied, area = null, PickerMemory()))
    }

    @Test
    fun `given the location is unavailable and the picker was never offered when deciding the prompt then the dialog opens`() {
        assertEquals(PlacePrompt.DIALOG, placePrompt(LocationState.Unavailable, area = null, PickerMemory()))
    }

    @Test
    fun `given the picker was dismissed when deciding the prompt then the chip is offered`() {
        assertEquals(PlacePrompt.CHIP, placePrompt(LocationState.Denied, area = null, PickerMemory(offered = true)))
    }

    @Test
    fun `given the picker was dismissed and reopened from the chip when deciding the prompt then the dialog opens`() {
        val memory = PickerMemory(offered = true, reopened = true)
        assertEquals(PlacePrompt.DIALOG, placePrompt(LocationState.Denied, area = null, memory))
    }
}
```

  (Al escribirlos, cada test lleva sus comentarios `// GIVEN`, `// WHEN` y `// THEN` aunque sean de una línea, como pide `AGENTS.md` §7; aquí se abrevian. Igual en los de una línea de la Tarea 5.)
- [x] **4.2 Implementación** de `PlacePrompt.kt`:

```kotlin
package com.example.gasolineras.features.explore.domain

/** What Explore offers when there is nowhere to measure distances from. */
enum class PlacePrompt { NONE, DIALOG, CHIP }

/**
 * What the session remembers about the place picker. [offered]: it was already shown and closed (or a place was
 * picked), so it does not open on its own again. [reopened]: the user asked for it again from the chip.
 */
data class PickerMemory(val offered: Boolean = false, val reopened: Boolean = false)

/**
 * Without the user's location and without a chosen place, the picker opens once per session; after that a chip offers
 * it. While the location is still being resolved nothing is offered (it may yet arrive).
 */
fun placePrompt(location: LocationState, area: GeoCoordinate?, memory: PickerMemory): PlacePrompt = when {
    area != null || location is LocationState.Available -> PlacePrompt.NONE
    location is LocationState.Unknown || location is LocationState.Requesting -> PlacePrompt.NONE
    memory.reopened || !memory.offered -> PlacePrompt.DIALOG
    else -> PlacePrompt.CHIP
}
```

- [x] **4.3 Tests que fallan** (ViewModel), `ExploreViewModelPlacePickerTest.kt`, con la misma preparación que `ExploreViewModelCharacterizationTest` (`MainDispatcherHelper`, `created` cancelado en `@AfterTest`, `SeededRepository`, `LocationRepositoryImpl` real, `FakeClock` a mediodía) y dos ayudas copiadas de `ExploreViewModelProfileEventsTest.kt:51-69`: `private fun TestScope.createViewModel(planner: FakeRoutePlanner = FakeRoutePlanner(places = listOf(toledoPlace))): ExploreViewModel`, que hace `keepHot(it.uiState)` (`testing/TestScopeHelpers.kt:11`) **antes** de enviar `ScreenOpened`, y `private fun TestScope.state(vm: ExploreViewModel): ExploreUiState { advanceUntilIdle(); return vm.uiState.value }`. **No se lee `vm.uiState.value` sin `keepHot`:** `uiState` es un `stateIn(…, WhileSubscribed)` que nadie recoge dentro del ViewModel, así que sin suscriptor devuelve siempre el estado inicial (`placePicker` en `NONE`, `Filters()`) y los tests fallarían o pasarían en vacío hiciera lo que hiciera la implementación. Datos: `toledoPlace = Place("Toledo", "Castilla-La Mancha", GeoCoordinate(39.8628, -4.0273))` y dos estaciones, `"T"` en Toledo (precio 1.60) y `"M"` en Madrid (precio 1.50), ambas 24 h:

```kotlin
    @Test
    fun `given the location is denied when the screen settles then the place picker opens`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()

            // WHEN
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            advanceUntilIdle()

            // THEN
            assertEquals(PlacePrompt.DIALOG, vm.uiState.first { !it.loading }.placePicker.prompt)
        }

    @Test
    fun `given the location is still being requested when the screen settles then no picker is offered`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()

            // WHEN
            vm.onEvent(ExploreEvent.LocationRequested)
            advanceUntilIdle()

            // THEN: read from a live emission (the state is kept hot), not from the initial value
            val requesting = state(vm)
            assertEquals(LocationState.Requesting, requesting.location)
            assertEquals(PlacePrompt.NONE, requesting.placePicker.prompt)
        }

    @Test
    fun `given the open picker when it is dismissed then the chip is offered`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))

            // WHEN
            vm.onEvent(ExploreEvent.PlacePickerDismissed)
            advanceUntilIdle()

            // THEN
            assertEquals(PlacePrompt.CHIP, state(vm).placePicker.prompt)
        }

    @Test
    fun `given the chip when it is clicked then the picker opens again`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            vm.onEvent(ExploreEvent.PlacePickerDismissed)

            // WHEN
            vm.onEvent(ExploreEvent.NoLocationChipClicked)
            advanceUntilIdle()

            // THEN
            assertEquals(PlacePrompt.DIALOG, state(vm).placePicker.prompt)
        }

    @Test
    fun `given the picker when a place is typed then Photon places are offered and the list is not filtered by text`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))

            // WHEN
            vm.onEvent(ExploreEvent.PlaceQueryChanged("Toledo"))
            advanceUntilIdle()
            val state = vm.uiState.first { it.placePicker.places.isNotEmpty() }

            // THEN
            assertEquals(PlacePickerUiState(PlacePrompt.DIALOG, "Toledo", listOf(toledoPlace)), state.placePicker)
            assertEquals("", state.filters.search)
        }

    @Test
    fun `given the picker when a place is picked then it closes and the list is measured from the place`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            vm.onEvent(ExploreEvent.PlaceQueryChanged("Toledo"))

            // WHEN
            vm.onEvent(ExploreEvent.PlaceSuggestionPicked(toledoPlace))
            advanceUntilIdle()
            val state = vm.uiState.first { it.hasSearchPosition && !it.loading && it.results.isNotEmpty() }

            // THEN
            assertEquals(PlacePickerUiState(PlacePrompt.NONE, query = ""), state.placePicker)
            assertEquals(toledoPlace.point, state.area)
            assertEquals(listOf("T"), state.results.map { it.station.id })
        }

    @Test
    fun `given the picker when a radius is selected then the radius filter changes`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))

            // WHEN
            vm.onEvent(ExploreEvent.RadiusSelected(25))
            advanceUntilIdle()

            // THEN
            assertEquals(25, state(vm).filters.radiusKm)
        }
```

  (En el de «picked», «M» está a ~70 km de Toledo, fuera del radio por defecto de 10 km.)
- [x] **4.4 Implementación en el ViewModel.** Eventos nuevos en `ExploreEvent`:

```kotlin
    /** The place picker offered when there is no location (and the chip that reopens it). */
    sealed interface PlacePicker : ExploreEvent

    /** Text typed in the picker; it searches places only, it never filters the list. */
    data class PlaceQueryChanged(val text: String) : PlacePicker

    data object PlacePickerDismissed : PlacePicker

    data object NoLocationChipClicked : PlacePicker
```

  Estado nuevo en `ExploreUiState.kt`:

```kotlin
/** The place picker: what it offers, the text typed in it and the places found for that text. */
data class PlacePickerUiState(
    val prompt: PlacePrompt = PlacePrompt.NONE,
    val query: String = "",
    val places: List<Place> = emptyList(),
    val searching: Boolean = false
)
```

  y el campo `val placePicker: PlacePickerUiState = PlacePickerUiState()` en `ExploreUiState`. En `ExploreViewModel`:
  - `private val pickerMemory = MutableStateFlow(PickerMemory())` y `private val placeQuery = MutableStateFlow("")`.
  - La tubería de `places` (líneas 244-257) pasa a `private fun photonPlaces(query: Flow<String>): Flow<SearchedPlaces>` con el mismo cuerpo; `places = photonPlaces(search)` y `pickerPlaces = photonPlaces(placeQuery)`.
  - `private val placePicker = combine(location, area, pickerMemory, placeQuery, pickerPlaces) { l, a, m, q, p -> PlacePickerUiState(placePrompt(l, a, m), q, p.places, p.searching) }`, y `uiState` lo añade agrupándolo con `resetCount` y `selection` en el `combine` interior (`combine(resetCount, selection, placePicker, ::Triple)`).
  - `onEvent`: `is ExploreEvent.PlacePicker -> onPlacePicker(event)`, y `PlaceSuggestionPicked -> pickPlace(event.place)`. Este hace `searchAround(event.place.point)`, `pickerMemory.value = PickerMemory(offered = true)` y `placeQuery.value = ""`, venga el sitio del popup o del buscador principal.
  - `onPlacePicker`: `PlaceQueryChanged -> placeQuery.value = event.text`; `PlacePickerDismissed -> { pickerMemory.value = PickerMemory(offered = true); placeQuery.value = "" }`; `NoLocationChipClicked -> pickerMemory.update { it.copy(reopened = true) }`.
  - Si `detekt` marca `TooManyFunctions` o `LargeClass` **nuevos** en `ExploreViewModel` (la línea base no se regenera para esto), se saca la parte del selector a una clase simple `PlacePickerFlow` en el mismo paquete (recibe `planner`, `location`, `area` y expone `state: Flow<PlacePickerUiState>` y `onEvent`), como `ExploreActions` saca la de la pantalla.
- [x] **4.5** Los 7 tests de 4.3 y los 8 de 4.1 en verde.
- [x] **4.6 Test de P3** (según la respuesta). Con **A** (recomendada):

```kotlin
    @Test
    fun `given the picker was dismissed when the location is denied again then the chip stays`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            vm.onEvent(ExploreEvent.PlacePickerDismissed)

            // WHEN
            vm.onEvent(ExploreEvent.LocationRequested)
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            advanceUntilIdle()

            // THEN
            assertEquals(PlacePrompt.CHIP, state(vm).placePicker.prompt)
        }
```

  Con **B**, el mismo test espera `DIALOG`, y en `onEvent`, `LocationResultReceived(PermissionDenied)` con `location.value is Requesting` pone `pickerMemory.value = PickerMemory()`. Con **C**, parar y replantear con la sesión principal (hace falta saber el origen de la petición).
- [x] **4.7 Test de P2** (según la respuesta). Con **A** (recomendada), ya pasa sin código:

```kotlin
    @Test
    fun `given a picked place when the location arrives later then the list stays on the place`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            vm.onEvent(ExploreEvent.PlaceSuggestionPicked(toledoPlace))

            // WHEN
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.Ok(40.4168, -3.7038)))
            advanceUntilIdle()
            val state = vm.uiState.first { it.location is LocationState.Available && !it.loading }

            // THEN
            assertEquals(toledoPlace.point, state.area)
            assertEquals(PlacePrompt.NONE, state.placePicker.prompt)
        }
```

  Con **B**, espera `assertNull(state.area)` y se implementa en `LocationResultReceived`: si llega `Ok` y la ubicación anterior no era `Available`, `area.value = null`. Con **C**, parar y replantear.
- [x] **4.8 Regla de P4** (según la respuesta). Con **B** (recomendada), test que falla:

```kotlin
    @Test
    fun `given the location is denied and a picked place when the profile is restored then the place is kept`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            vm.onEvent(ExploreEvent.PlaceSuggestionPicked(toledoPlace))
            vm.onEvent(ExploreEvent.RadiusSelected(25))

            // WHEN
            vm.onEvent(ExploreEvent.ProfileRestored)
            advanceUntilIdle()
            val restored = state(vm)

            // THEN
            assertEquals(toledoPlace.point, restored.area)
            assertEquals(PlacePrompt.NONE, restored.placePicker.prompt)
            assertEquals(false, restored.profileModified)
        }

    @Test
    fun `given the user's location and a picked place when the profile is restored then the place is cleared`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.Ok(40.4168, -3.7038)))
            vm.onEvent(ExploreEvent.PlaceSuggestionPicked(toledoPlace))

            // WHEN
            vm.onEvent(ExploreEvent.ProfileRestored)
            advanceUntilIdle()

            // THEN
            assertNull(state(vm).area)
        }
```

  Implementación: en `applyProfile`, `if (location.value is LocationState.Available) area.value = null` en lugar de `area.value = null`, con un KDoc que diga por qué («without the user's own location the picked place is the position, not a filter of the profile»). Con **A**, solo el segundo test, más uno que espere `PlacePrompt.CHIP` tras «Restaurar» sin ubicación; sin cambios en `applyProfile`. Con **C**, parar y replantear (hace falta distinguir el origen de `applyProfile`).
- [x] **4.9 Verificación:** los tests nuevos y los de siempre en verde (`ExploreViewModelProfileEventsTest` incluido), `:shared:testAndroidHostTest`, `:shared:detekt`, `:shared:compileKotlinWasmJs` y la puerta de iOS.
- [x] **4.10 Commit:** `git add` de los ficheros de **Files**, y `git commit -m "feat: estado del selector de sitio cuando no hay ubicación"`.

### Tarea 5: Popup, chip y botón de ubicación (Sonnet; TDD en la parte pura)

**Files:** Create `features/explore/ui/components/PlacePickerDialog.kt`, `features/explore/ui/components/NoLocationChip.kt`, `features/explore/ui/Recenter.kt`, `shared/src/commonTest/kotlin/com/example/gasolineras/features/explore/ui/RecenterTest.kt`; Modify `features/explore/ui/ExploreScreenContent.kt`, `features/explore/ui/ExploreSheet.kt`, `features/explore/ui/components/StationsSheetContent.kt`, `composeResources/values/strings.xml`.

- [x] **5.1 Tests que fallan**, `RecenterTest.kt`:

```kotlin
class RecenterTest {

    private val madrid = LocationState.Available(40.4168, -3.7038)
    private val toledo = GeoCoordinate(39.8628, -4.0273)

    @Test
    fun `given a map when deciding the location button then it is shown whatever the location`() {
        // WHEN
        val shown = listOf(LocationState.Denied, LocationState.Unknown, madrid).map {
            recenterShown(showMap = true, location = it, area = null, detailFillsPanel = false)
        }

        // THEN
        assertEquals(listOf(true, true, true), shown)
    }

    @Test
    fun `given no map and the user's location without a chosen area when deciding the location button then it is hidden`() {
        assertEquals(false, recenterShown(showMap = false, location = madrid, area = null, detailFillsPanel = false))
    }

    @Test
    fun `given no map, the user's location and a chosen area when deciding the location button then it is shown`() {
        assertEquals(true, recenterShown(showMap = false, location = madrid, area = toledo, detailFillsPanel = false))
    }

    @Test
    fun `given no map and the location denied when deciding the location button then it is hidden`() {
        assertEquals(false, recenterShown(showMap = false, location = LocationState.Denied, area = toledo, detailFillsPanel = false))
    }

    @Test
    fun `given no map and the detail filling the panel when deciding the location button then it is hidden`() {
        assertEquals(false, recenterShown(showMap = false, location = madrid, area = toledo, detailFillsPanel = true))
    }
}
```

- [x] **5.2 Implementación** de `Recenter.kt`:

```kotlin
/**
 * Whether the location button is offered. With a map it always is (it moves the camera or asks for the location).
 * Without one it only shows when it changes the list: back from a chosen area to the user's own location. Centering
 * does nothing without a map, asking again after a browser denial returns at once, and without location the chip
 * "Sin ubicación, elegir sitio" is the way in. Hidden as well while the detail fills the panel (it would float over it).
 */
internal fun recenterShown(
    showMap: Boolean,
    location: LocationState,
    area: GeoCoordinate?,
    detailFillsPanel: Boolean
): Boolean = showMap || (!detailFillsPanel && location is LocationState.Available && area != null)
```

  En `ExploreScreenContent.kt`, `showRecenter = recenterShown(showMap, state.location, state.area, detailFillsPanel = selection.sheetDetailId(actions.detailInSheet) != null)`, y `RecenterButton` recibe su descripción: `location_center` con mapa y `location_search_near_me` sin él. `recenter()` no cambia: sin mapa solo llega a la rama `BackToMyLocation`, porque la cámara no hace nada.
- [x] **5.3 Componentes sin estado** (con `@Preview` si el resto de `components/` lo usa):
  - `NoLocationChip(onClick: () -> Unit, modifier: Modifier = Modifier)`: `AssistChip` con `Icons.Filled.Place` (de `material-icons-core`, sin dependencia nueva), texto `no_location_chip`, mínimo 48 dp de alto táctil.
  - `PlacePickerDialog(query: String, places: List<Place>, searching: Boolean, radiusKm: Int?, onQueryChange: (String) -> Unit, onPick: (Place) -> Unit, onRadiusChange: (Int?) -> Unit, onDismiss: () -> Unit)`: `AlertDialog` con título `place_picker_title` y, en `text`, una `Column` con `place_picker_text`, `PlaceField(label = place_picker_field, text = query, empty = place_picker_placeholder, onText = onQueryChange, onFocus = {}, onDelete = { onQueryChange("") })`, `RadiusSelector(radiusKm, enabled = true, onRadiusChange)` y `PlaceSuggestions(places, searching, offerLocation = false, onPick = { it?.let(onPick) }, modifier = Modifier.heightIn(max = 240.dp))`. `dismissButton` con `place_picker_later` y `onDismissRequest = onDismiss` (atrás de Android, toque fuera y Escape en web). Sin `confirmButton`: se confirma eligiendo un sitio.
- [x] **5.4 Montaje.** En `ExploreDialogs`:

```kotlin
    val picker = state.placePicker
    if (picker.prompt == PlacePrompt.DIALOG) {
        PlacePickerDialog(
            query = picker.query,
            places = picker.places,
            searching = picker.searching,
            radiusKm = state.filters.radiusKm,
            onQueryChange = { actions.onEvent(ExploreEvent.PlaceQueryChanged(it)) },
            onPick = actions::pickPlace,
            onRadiusChange = {
                haptics.selection()
                actions.onEvent(ExploreEvent.RadiusSelected(it))
            },
            onDismiss = { actions.onEvent(ExploreEvent.PlacePickerDismissed) }
        )
    }
```

  En `StationsSheetContent`, parámetro nuevo `onNoLocationChip: () -> Unit`; dentro de la columna medida de la cabecera, antes del resumen: `if (state.placePicker.prompt == PlacePrompt.CHIP) NoLocationChip(onNoLocationChip)`. `ExploreSheetBody` lo pasa como `{ actions.onEvent(ExploreEvent.NoLocationChipClicked) }`. Si `detekt` marca un `LongParameterList` **nuevo** en `StationsSheetContent`, se agrupan los callbacks de la cabecera (`onSortOrderChange`, `onNoLocationChip`) en una clase `ListHeaderActions`; la línea base no se regenera.
- [x] **5.5 Textos:** los nuevos de 1.2.5 en `strings.xml`. `ArchitectureTest` (`no hardcoded user text`) en verde.
- [x] **5.6 Verificación:** los 5 tests de `RecenterTest`, `:shared:testAndroidHostTest`, `:shared:detekt`, la puerta de iOS, `:androidApp:assembleDebug` y `:shared:compileKotlinWasmJs`.
- [x] **5.7 Commit:** `git add` de los ficheros de **Files**, y `git commit -m "feat: elegir un sitio cuando no hay ubicación"`.

### Tarea 6: Puerta, comprobación en el navegador y cierre (Sonnet)

**Files:** Create capturas `docs/refactor/spikes/r7-sin-ubicacion-*.png`, `docs/handoff/2026-10-26-explorar-sin-ubicacion.md`; Modify este plan (casillas), `docs/hoja-de-ruta.md` (si recoge el fleco de PR3 «Explorar no tiene aviso de permiso denegado»).

- [x] **6.1 Puerta completa** (§2), con `testAndroidHostTest` **×3 con `--rerun-tasks`**. Cifras esperadas: host 566 y navegador 510 más los tests nuevos (6 de la Tarea 2, 3 de la 1, 8 + 7 + los de las paradas de la 4 y 5 de la 5). Contar con el comando de R7 §3.
- [x] **6.2 Ubicación denegada** (cómo se pone y cómo se comprueba, §2), a 412, 820, 865 y 1440, en oscuro y en claro:
  - (a) Al cargar sale el popup **una vez**; la lista de detrás va por precio, con «Barata» marcada y «Mejor» y «Cerca» deshabilitadas.
  - (b) Escribir «Toledo»: salen sitios de Photon y la lista **no** se filtra por texto. Elegir radio 25 y después el sitio: el popup se cierra; la lista dice «… en esta zona»; «Mejor» marcada y activa; «Cerca» ordena por distancia desde Toledo. Sale la barra (radio distinto del perfil) **sin tapar** el orden.
  - (c) «Restaurar»: se comporta según P4.
  - (d) Recargar la página (sesión nueva): el popup vuelve a salir (según P1 = A). Cerrarlo con «Ahora no»: queda el chip **dentro de la cabecera de la lista**, sin tapar nada. El chip lo reabre. Escape lo cierra.
  - (e) Con el popup abierto, el «atrás» del navegador (centinela de PR4): anotar si cierra el popup, si cierra otra cosa o si sale de la app. Si no lo cierra, problema abierto en el traspaso, no se arregla aquí.
  - (f) El botón de ubicación no aparece.
- [x] **6.3 Ubicación concedida** (Madrid, §2), a 412 y 1440: no hay popup ni chip; el botón de ubicación no aparece sin zona. Elegir «Toledo» desde el buscador principal: aparece el botón con «Buscar cerca de mí»; pulsarlo devuelve la lista a Madrid y el botón desaparece.
- [x] **6.4 Android (con mapa)**, si hay emulador (como en 1.2): denegar el permiso al abrir y comprobar que sale el popup, que el chip se ve en la cabecera de la hoja en `PEEK` y que elegir un sitio mueve la cámara. Si no hay emulador, «SIN VERIFICAR en Android» en el traspaso.
- [x] **6.5 Cierre:** casillas al día; `docs/hoja-de-ruta.md`: si recoge el fleco de PR3, se marca resuelto citando este plan; `mobiai brain save decision --title "Explorar sin ubicación: popup una vez por sesión y chip" --platform kmp --area explore --status active --body "2026-10-26. Plan docs/plans/2026-10-26-explorar-sin-ubicacion.md. Sin ubicación: popup (Photon + radio) una vez por sesión, en memoria del ExploreViewModel; después, chip «Sin ubicación, elegir sitio». Un sitio elegido es posición (hasSearchPosition); el orden mostrado es el aplicado (shownSortOrder, PRICE sin posición, sin escribirlo en filters). Sin mapa, el botón de ubicación solo se ve con ubicación y zona elegida. Respuestas: P1=…, P2=…, P3=…, P4=…, P5=…"`; traspaso `docs/handoff/2026-10-26-explorar-sin-ubicacion.md` (formato de `/handoff`: estado, problemas abiertos, siguiente paso exacto, skills sugeridas; commits por hash).
- [x] **6.6 Commit:** `git add` de las capturas, el traspaso, este plan, `docs/hoja-de-ruta.md` (si cambió) y `.mobiai/brain/memories/decisions.md`, y `git commit -m "docs: Explorar sin ubicación verificado"`. Proponer el PR al usuario (`mobiai-create-pr` y `mobiai-mobile-finishing-branch` solo con su orden).
