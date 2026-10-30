---
paths:
  - "shared/src/commonTest/**"
  - "shared/src/androidHostTest/**"
  - "**/*Test.kt"
---

# Tests (AGENTS.md §7)

- **Disposición**: `commonTest` (todas las plataformas, con ayudas en `testing/`) y `androidHostTest` (solo JVM: Room, `ArchitectureTest`, `verify()` de Koin). Los paquetes de test replican los de producción. `commonTest` también se ejecuta en el navegador (`wasmJsBrowserTest`), donde no hay sistema de ficheros real: lo que necesite ficheros (kotlinx-io `SystemFileSystem`) va en `androidHostTest` (p. ej. `StationCacheTest`) o usa un fake (`FakePriceCache`); `ArchitectureTest` no lo vigila, pero `wasmJsBrowserTest` falla si se incumple.
- **TDD**: ninguna línea de producción sin un test fallido antes. **Excepción**: los movimientos y renombrados puramente mecánicos (separación de módulos, renombrado a inglés, mover paquetes) no llevan un test fallido nuevo; se verifican con los tests existentes en verde y las puertas de compilación (Android e iOS).
- **SQLite en tests de host**: el artefacto Android de `sqlite-bundled` solo trae nativos de Android; para los tests de Room en JVM hay que extraer la librería de escritorio de `sqlite-bundled-jvm` (misma versión) y pasársela al driver, como resuelve `IoTInventoryApp` (§8 de su `AGENTS.md`, `shared/build.gradle.kts`).
- **Advertencias como errores**: `allWarningsAsErrors` está activo en `:shared` y `:androidApp`; un aviso nuevo (API obsoleta, valor sin usar…) rompe el build. Excepciones: la compilación de metadatos (`*KotlinMetadata`), que avisa de bibliotecas duplicadas que vienen de las dependencias, y el aviso de versión del plugin de Koin, bajado a `info` con `koinCompiler { versionCheckSeverity }`.
- **Nombres**: con acentos graves, `` `given <estado> when <acción> then <resultado>`() ``, con comentarios `// GIVEN`, `// WHEN`, `// THEN`. **Sin comas** en el nombre: rompen el runner de Kotlin/Native.
- **Aserciones**: solo `kotlin.test`; `assertIs`/`assertNotNull` con smart-cast, nunca `!!`; preferir una igualdad sobre el valor completo.
- **Fakes, no mocks**: fakes escritos a mano que implementan la interfaz de dominio, en memoria y apoyados en `MutableStateFlow`; los fallos se provocan con interruptores del fake; un fake nunca es más listo que producción. Sin MockK (solo JVM); Mokkery únicamente con confirmación.
- **Datos de prueba**: *builders* y *object mothers* en `testing/`; cada clase de test tiene una función `createViewModel(...)`/`createUseCase(...)` con fakes por defecto.
- **Tiempo y asincronía**: `FakeClock`; un solo planificador por test (`runTest`), sin esperas reales; la cancelación se prueba suspendiendo al colaborador, no lanzando `CancellationException`.
- **Flujos**: Turbine; no contar emisiones de un `StateFlow` conflado.
- **Antes de dar algo por terminado**: la puerta de verificación de `AGENTS.md` §2. Nunca debilitar ni borrar una aserción para que pase.
- **Tests de UI (R11)**: `runComposeUiTest` (`androidx.compose.ui.test.v2`, dependencia `compose-ui-test`) en `commonTest`, sobre los composables sin estado (`XScreenContent`, `FiltersSheet`, `StationsSheetContent`…) con un `UiState` fijo. Detalle:
  - **Nombre y sitio**: clase `XUiTest` en el paquete de producción de la pantalla; el sufijo `UiTest` es lo que los excluye de Android host.
  - **Dónde corren**: en el navegador (`./gradlew :shared:wasmJsBrowserTest`, también en CI) y en iOS (`iosSimulatorArm64Test`, solo con Mac). **No** corren en `testAndroidHostTest`: la documentación de Compose Multiplatform dice que los tests comunes no se pueden ejecutar con la configuración local de Android, y `shared/build.gradle.kts` los filtra con `excludeTestsMatching("*UiTest")`. Karma sirve los recursos de Compose desde `shared/karma.config.d/compose-resources.js`.
  - **Arnés** (`commonTest/.../testing/`): `setAppContent` (textos reales del idioma, `FakeClock`, tema claro), `setAppContentWithKoin` (con `DisabledAdsController`, para lo que usa `PagedList` o `BannerAd`), `waitForTexts` y `waitForDescriptions`; object mothers en `UiStates.kt`.
  - **Los textos cargan por su cuenta** (recursos asíncronos en web, que Compose no cuenta como «ocupado»): esperar siempre con `waitForTexts`/`waitForDescriptions` antes de buscar, y comparar con `getString(Res.string.x)` (nunca con literales: el idioma depende del navegador). Un nodo que fusiona a sus hijos (`clearAndSetSemantics`) no tiene `Text`: buscarlo por `contentDescription`.
  - **Qué probar**: semántica y callbacks (textos, roles, `assertIsOn/Selected/Enabled`, clic → evento); el comportamiento no se prueba con capturas. Fuera: `ExploreScreenContent`, `DetailScreen` y `AppNavigation` (andamiaje enorme y mapa `expect`).
  - **Cada aserción nueva se comprueba rompiéndola una vez** (mutarla y ver que el test falla).
- **Capturas**: no hay comparación automática (sin estándar KMP que cubra web y las fuentes varían entre máquinas). Se generan con Playwright (`tools/web-checks/r11-capturas.mjs`) para revisarlas a ojo.
