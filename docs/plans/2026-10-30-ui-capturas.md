# R11 · Tests de UI y capturas (`test/ui-capturas`)

## Contexto
R8 y R9 están cerrados. R11 (`docs/hoja-de-ruta.md:269`) pide tests de UI y capturas; hoy no hay arnés de Compose (`.claude/rules/tests.md`: «pendientes»). Los cambios visuales de R8 y R9 solo se han comprobado con Playwright sobre el árbol de accesibilidad web (`tools/web-checks/`), que no ve la semántica de Compose, no cubre Android ni iOS y no corre en CI.

**Decisiones del usuario (2026-10-30), tras investigar lo que usa la comunidad** (documentación oficial de Compose Multiplatform, mayo de 2026, y artículos; resumen en la conversación):
- **Arnés estándar de JetBrains**: dependencia nueva `org.jetbrains.compose.ui:ui-test` (misma versión que Compose, 1.12.2) en `commonTest`, con `runComposeUiTest`. Confirmada expresamente (`AGENTS.md` §2).
- **Dónde corre**: `wasmJsBrowserTest` (Chromium, aquí con el rodeo de Karma de `docs/handoff/2026-10-30-r8-rama10.md`) e iOS (`iosSimulatorArm64Test`, solo con Mac o CI de macOS). **No** corre en `testAndroidHostTest`: la documentación dice que los tests comunes no se pueden ejecutar con la configuración local de Android; se excluyen con un filtro.
- **Capturas**: sin comparación automática (no hay estándar KMP que cubra web y las fuentes varían entre máquinas). Se generan con Playwright como imágenes de revisión.

Aportes de la skill `testing-setup` de Google (2026-10-28) que encajan: matriz de capturas con anchos 400, 610 y 900 dp y fuente al 150 %; «el comportamiento no se prueba con capturas»; fakes antes que mocks; matchers semánticos primero.

## Reparto en dos PR (una rama cada una, en este orden)

### R11-1 · arnés y tests de UI
**T0 · spike (para confirmar lo que la exploración no pudo verificar).** Añadir `compose-ui-test` a `gradle/libs.versions.toml` y a `commonTest.dependencies` (`shared/build.gradle.kts`), y un test mínimo de `StorageReadBanner` (el composable más simple). Comprobar en `wasmJsBrowserTest`: que monta, que `getString(Res.string.…)` carga a tiempo (los recursos son asíncronos en web: `waitUntil` si hace falta), que `allWarningsAsErrors` con `@OptIn(ExperimentalTestApi::class)` compila y que la puerta iOS (`compileTestKotlinIosSimulatorArm64`) sigue verde. **Si el spike falla, se para y se informa** (no se improvisa otro arnés).
**T1 · exclusión de Android host.** En `tasks.withType<Test>().configureEach` (`shared/build.gradle.kts:152`): `filter { excludeTestsMatching("*UiTest") }`. Convención: los tests de UI se llaman `XScreenUiTest`/`XUiTest` y viven en el paquete de producción de su pantalla (`commonTest`). Comprobar que `testAndroidHostTest` los salta y que `wasmJsBrowserTest` los corre.
**T2 · utilidades** en `commonTest/.../testing/`:
- `UiTestHarness.kt`: `ComposeUiTest.setAppContent { }` envuelve en `LocalFormatTexts provides rememberFormatTexts()` (los reales, no el fixture: así prueba `values/` y `values-en`), `LocalClock provides FakeClock`, `GasolinerasTheme(ThemeMode.LIGHT)` y `Surface`; y una variante con `KoinApplication` que enlaza `DisabledAdsController` (`core/platform/AdsController.kt:114`) para lo que usa `PagedList` o `BannerAd`.
- `UiStates.kt`: object mothers de `VehicleProfile`, `Refuel`, `Favorite`, `StationItem` y de los `UiState` con campos obligatorios (`GarageUiState`, `RefuelsUiState`, `ProfileEditorUiState`). Reutilizan `testStation` (`TestData.kt`); los `profile()`/`refuel()`/`favorite()` privados de los tests de ViewModel se suben aquí sin tocar esos tests.
- Texto esperado siempre con `getString(Res.string.x)` (neutral al idioma del navegador); nada de literales en español en los tests nuevos.
**T3 · tests** (TDD: son pruebas de caracterización de código ya existente, sin cambios de producción; el rojo es la compilación sin arnés y luego cada aserción se comprueba rompiendo una a propósito):
1. `StorageReadBannerUiTest` (reintento solo con `onRetry`; `liveRegion`).
2. `FiltersSheetUiTest` (switch 24 h `assertIsOn/Off`, marcas seleccionables, «Limpiar» y «Ver resultados» → callbacks).
3. `FavoritesScreenContentUiTest` (cargando sin vacío, vacío con título y botón, lista con quitar/alerta, `alertsAvailable`).
4. `RefuelsScreenContentUiTest` (cargando, vacío sin FAB, con datos y FAB → `NewRefuelOpened`, borrar, error).
5. `ProfileEditorScreenContentUiTest` (Guardar deshabilitado con nombre en blanco en un coche nuevo y habilitado en uno existente: regla de R9-1; `saving`; confirmaciones).
6. `RouteScreenContentUiTest` (`showMap = false`: calculando, error con reintento, vacío, con resultado y `BestStopCard`).
7. `SettingsSheetContentUiTest` (tema, alto contraste `assertIsOn`, botones de privacidad solo con callback).
8. `StationDetailUiTest` (con Koin: favorito `Switch`, tabla de precios `RadioButton`, tendencia con error) y `StationsListUiTest` (`PagedList`/`StationCard`, con Koin: descripción fusionada, clic → id, error, vacío).
9. `GarageScreenContentUiTest` (perfiles `RadioButton`, añadir coche, resumen de repostajes).
- Fuera: `ExploreScreenContent`, `DetailScreen`, `AppNavigation` y los envoltorios con ViewModel (andamiaje enorme y mapa `expect`); queda anotado en el traspaso.
- Animaciones infinitas (`LoadingIndicator`): `mainClock.autoAdvance = false` o no usar `loading = true` donde bloquee `waitForIdle`.
**T4 · convenciones**: `.claude/rules/tests.md` (sustituye «pendientes») con dónde van, cómo se llaman, cómo se ejecutan y por qué están fuera de Android host; casillas de R11 en `docs/hoja-de-ruta.md`.
**CI**: en `.github/workflows/ci.yml`, un job `web-tests` con `./gradlew :shared:wasmJsBrowserTest` (Chrome sin cabeza ya está en el runner). No verificable aquí; se anota como pendiente.

### R11-2 · capturas
**T5**: `tools/web-checks/r11-capturas.mjs` (reutiliza `lib.mjs`): recorre Explorar, filtros, ficha, Favoritas, Garaje, Repostajes, Ruta y Ajustes con la matriz de la skill: anchos 400, 610 y 900 dp, claro/oscuro, español/inglés y fuente al 150 % en el móvil (`deviceScaleFactor`/zoom de texto del navegador), a `docs/designs/capturas-r11/` (solo un subconjunto se versiona) y un índice HTML para revisar de un vistazo. La parte de pantallas profundas depende de que el guion llegue a ellas por la UI de lienzo; lo que no se alcance se anota.
**T6**: paso opcional de CI que sube las capturas como artefacto.

## Fuera de alcance
Comparación automática de capturas (golden), Robolectric y Roborazzi, un destino `jvm`, tests de UI en Android instrumentado (`connectedAndroidTest`, necesita emulador), tests de `ExploreScreenContent`.

## Verificación
- Spike T0 en verde antes de seguir.
- `wasmJsBrowserTest`: los tests de UI nuevos pasan; cada aserción se comprueba una vez rompiéndola a propósito.
- `testAndroidHostTest` ×3 con `--rerun-tasks` (sin los `*UiTest`), `detekt` sin tocar la línea base, puerta iOS completa (incluye `compileTestKotlinIosSimulatorArm64`), `assembleDebug`, `compileKotlinWasmJs`.
- `ArchitectureTest` no lee `commonTest`: no se rompe. No se toca producción (sin `testTag`), así que sus reglas de literales no se ven afectadas.
- Al terminar cada PR: casillas, traspaso en `docs/handoff/`, copia del plan en `docs/plans/2026-10-30-ui-capturas.md`. Pendiente del usuario: correr los tests en iOS (Mac o CI de macOS) y el paso de CI en GitHub.
