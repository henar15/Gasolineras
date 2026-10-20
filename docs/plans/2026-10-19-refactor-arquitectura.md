# Refactor de arquitectura KMP — Plan por fases

> **Para agentes:** usar `mobiai-mobile-executing-plans-with-subagents` (recomendado) o `mobiai-mobile-executing-plans`. Este documento es el **plan maestro**: fija fases, orden, dependencias y puertas de verificación. **Cada fase tendrá su propio plan detallado** (pasos de 2–5 minutos, con código y comandos exactos, TDD) que se redacta y se aprueba **justo antes de ejecutarla**, porque depende de lo que haya dejado la fase anterior.

**Objetivo:** pasar GasolinerasKMP a una arquitectura limpia por capas y por funcionalidad (vertical slices), con estado elevado, errores tipados, DI, persistencia con contrato y navegación modernas, verificable en Android e iOS y preparada para la web, sin cambiar el comportamiento visible.

**Arquitectura:** módulos `:shared` (compartido, plugin de librería de AGP 9) + `:androidApp` + `iosApp`; `core/` y `features/<f>/{data,domain,ui}`; MVVM con `onEvent`; `AppError` como excepción sellada; Koin; Room 3 + DataStore; Navigation 3. Las 21 decisiones y su investigación: `.mobiai/brain/`, `docs/refactor/` y `AGENTS.md`.

**Pila:** Kotlin 2.4.x, AGP 9.x, Compose Multiplatform 1.12.x, Koin, Room 3 (KSP, sqlite-bundled), DataStore Preferences, Navigation 3, Ktor, Turbine.

**Plataforma:** KMP (Android + iOS). Web: solo contratos preparados.

**Rama:** `refactor/arquitectura-kmp` (desde `origin/master`). Commits locales, uno por paso; sin push ni PR hasta orden expresa.

---

## 0. Puertas de verificación (se aplican al cerrar cada fase)

| Puerta | Hoy (`:composeApp`) | Tras la Fase 1 (`:shared`) |
|---|---|---|
| Tests | `./gradlew :composeApp:testDebugUnitTest` (línea base: 117 en verde) | `./gradlew :shared:testAndroidHostTest` |
| Android | `./gradlew :composeApp:assembleDebug` | `./gradlew :androidApp:assembleDebug` |
| iOS (Windows) | `compileKotlinIosSimulatorArm64` y compañeras — en verde desde la Fase 2 | en verde |
| Arquitectura | — | `ArchitectureTest` desde la Fase 4 |

Regla: una fase no se cierra con una puerta en rojo. Los renombrados y movimientos mecánicos se verifican con los tests existentes y las puertas; el resto, con TDD (test fallido primero).

## 1. Decisiones de este plan que necesitan tu confirmación

1. **Versiones — CONFIRMADO por el usuario:** la última estable de todo, y una RC o beta solo si aporta cambios significativos. Tabla verificada y fuentes en `docs/refactor/06-versiones-objetivo.md`. Resumen: Gradle 9.8.1, AGP 9.4.1, Kotlin 2.4.21, CMP 1.12.2, kotlinx-datetime 0.8.0, **kotlinx-serialization 1.12.0-RC**, **Navigation 3 1.2.0-rc01** y **DataStore 1.3.0-rc01** (RC adoptadas); el resto, ya en su última estable. Plan B si un plugin falla: fijar Kotlin 2.4.20.
2. **Lista única de dependencias — CONFIRMADA por el usuario** (con **Kermit 2.2.0 añadido**; sugeridas aparte, sin añadir: `ktor-client-mock` para los tests de red, `ktor-client-content-negotiation` + `ktor-serialization-kotlinx-json` y `HttpRequestRetry` para Ktor). Se añaden:
   - DI: `koin-core`, `koin-compose`, `koin-compose-viewmodel`, `koin-android` (androidMain) y `koin-test` (tests de host).
   - Persistencia: `androidx.room3:room3-runtime`, `room3-compiler` (KSP), `androidx.sqlite:sqlite-bundled`, plugins `com.google.devtools.ksp` y `androidx.room3`; `androidx.datastore:datastore-preferences-core` y `datastore-core` en 1.3.0-rc01.
   - Navegación: `org.jetbrains.androidx.navigation3:navigation3-ui`, `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3`; `org.jetbrains.compose.material3.adaptive:adaptive-navigation3` 1.3.0, ya estable (escenas de dos paneles).
   - Tests: `app.cash.turbine:turbine`.
   - UI: `compose.uiToolingPreview` también en `commonMain` (para `@Preview`).
   - Spike con salida limpia: detekt 2.0 alpha y compose-rules.
   - Se **quitan**: `org.jetbrains.androidx.navigation:navigation-compose` y `kotlinx-io-core` cuando deje de usarse.
   - Registro de eventos: **Kermit** 2.2.0 (añadido a petición del usuario).
   - **No se añaden**: Coil, MapLibre, kmpworkmanager, multiplatform-settings.
3. **Proyecto Xcode — APROBADO:** se adapta el `iosApp.xcodeproj` de `IoTInventoryApp` (sin XcodeGen), con solo lectura del original.
4. **Orden de fases — APROBADO** tal como está (sección siguiente).

## 2. Fases

### Fase 1 — Separar módulos para AGP 9 (sin cambiar comportamiento) — ✅ COMPLETADA (2026-10-19)
- Crear `:androidApp` (`com.android.application`) y convertir `:composeApp` en `:shared` con `com.android.kotlin.multiplatform.library` (`withHostTest`, `androidResources`).
- A `:androidApp`: `MainActivity`, `AndroidManifest.xml`, `res/` (iconos, tema, `shortcuts.xml`, XML del widget), el widget Glance y su receptor, la configuración de firma y AdMob (`BuildConfig`, `admob.properties`, `keystore.properties`).
- **Acoplamientos a romper** (lo compartido no puede depender de la app): `Alertas.android.kt` usa `MainActivity` y `R.drawable.ic_launcher_monochrome`; `Anuncios.android.kt` usa `BuildConfig.ADMOB_*`; el widget usa `MainActivity`. Solución: pequeñas interfaces de configuración (`NotificationConfig`, `AdsConfig`) que `:androidApp` implementa y entrega al módulo compartido; el intent de abrir la app se obtiene con `getLaunchIntentForPackage`.
- `App()` sigue recibiendo `cacheDir`/`ajustesDir`/callbacks hasta la Fase 6.
- **Cierre:** 117 tests en verde con la nueva tarea; `:androidApp:assembleDebug` verde; APK instalable y probado en el emulador (misma pantalla, mismo comportamiento).

### Fase 2 — iOS en verde y verificación sin Mac — ✅ COMPLETADA (2026-10-19; el workflow de iOS está sin ejecutar hasta que se pueda hacer `push`)
- Corregir los 5 errores de compilación de iOS: 4 de `SavedState.getString/getBoolean` en `App.kt` (parche mínimo, la navegación se reescribe en la Fase 8) y `NSDate.timeIntervalSinceNow` en `Ubicacion.ios.kt`.
- Adaptar `iosApp.xcodeproj` y `Config.xcconfig` desde `IoTInventoryApp` (fase de script que ejecuta `embedAndSignAppleFrameworkForXcode`), ajustando nombre del framework, identificador y versión mínima de iOS.
- Crear `.github/workflows/ci.yml` (Ubuntu: tests de host + `assembleDebug` en PR y rama principal) y `.github/workflows/ios.yml` (**manual**, macOS: `xcodebuild` sin firmar, empaqueta `.ipa`, artefacto; instalación con Sideloadly). Los ficheros quedan locales hasta que pidas el `push`.
- **Cierre:** `compileKotlinIosSimulatorArm64` y `compileIosMainKotlinMetadata` en verde; workflows revisados.

### Fase 3 — Spikes (cada uno con salida limpia) — ✅ COMPLETADA (2026-10-19; ver `docs/refactor/09-spikes-fase3.md`)
1. KSP + Room 3 + plugin de librería de AGP 9 con Kotlin 2.4.21 (compilar una base de prueba y un test de host).
2. Navigation 3 en iOS: pila de rutas serializables y **cascada de atrás** (CMP-9338) en el simulador/`.ipa`; animaciones compartidas.
3. detekt 2.0 alpha + compose-rules (método largo, clase grande, complejidad, reglas de Compose).
4. `verify()` de Koin en un test de host con un módulo mínimo.
- **Cierre:** informe en `docs/refactor/` y decisión de seguir o activar el plan B de cada spike.

### Fase 4 — Red de seguridad — ✅ COMPLETADA (2026-10-19; ver `docs/refactor/10-verificacion-fase4.md`)
- Utilidades de test: `FakeClock`, `MainDispatcherHelper`, `TestHttpClientFactory`, *builders* y *object mothers*, `awaitStateMatching`.
- **Tests de caracterización** de `GasolinerasViewModel` (carga, filtros, orden Mejor, perfiles, ubicación) y de los repositorios actuales, con fakes y Turbine.
- `ArchitectureTest` inicial (importes de capas, `runCatching`, funciones públicas en ViewModels) con las violaciones conocidas en una lista de excepciones que se irá vaciando.
- **Cierre:** tests nuevos en verde; la lista de excepciones refleja exactamente las violaciones medidas (`domain` → `ui`, `data` → `ui`/`platform`, 15 ficheros de `ui` → `data`).

### Fase 5 — ✅ COMPLETADA (2026-10-19; ver `docs/refactor/11-verificacion-fase5.md`) Renombrado a inglés y nueva estructura (D9) — termina activando detekt con línea base (antes el renombrado la invalidaría) y reescribiendo el `ArchitectureTest` para `core/` y `features/`
- Una fase mecánica, en tandas con un commit cada una: dominio y datos primero (`Gasolinera`→`Station`, `Combustible`→`FuelType`, `PerfilCoche`→`VehicleProfile`, `Repostaje`→`Refuel`, `Favorita`→`Favorite`, `Vehiculo`→`Vehicle`, `Orden`→`SortOrder`, `Filtros`→`Filters`), luego `ui`, `platform` y los tests; ficheros, paquetes y comentarios incluidos.
- Mover a `core/` y `features/<f>/{data,domain,ui}`. Funcionalidades propuestas: `explore` (lista, mapa, filtros, búsqueda), `stationdetail`, `route`, `lpg`, `favorites`, `garage` (perfiles y repostajes), `settings`.
- Borrar el código de migración (v1→v2 de perfiles, coche heredado, claves antiguas). Sin `@SerialName` ni compatibilidad de datos (sin usuarios). Subir la versión de la caché de precios.
- El paquete raíz `com.example.gasolineras` **no cambia**.
- **Cierre:** mismas puertas en verde; se actualiza la lista de excepciones de `ArchitectureTest`.

### Fase 6 — ✅ COMPLETADA (2026-10-19; ver `docs/refactor/12-verificacion-fase6.md`) Cimientos
- `AppError` + `runSuspendCatching` + `AppError.asString()` con recursos (primeros textos a `composeResources`); los repositorios traducen las excepciones de bajo nivel.
- Koin: `core/di` con un módulo por funcionalidad y `platformModule`; sustituye a la clase `Dependencias` de `App.kt`; el worker de alertas deja de crear su propio grafo; test `verify()`.
- Interfaces de repositorio en `domain` (devuelven `Flow` y lanzan `AppError`) con las implementaciones actuales en ficheros detrás.
- DataStore Preferences detrás de `UserPreferencesRepository` con lectura inicial bloqueante en `MainActivity` y en `MainViewController`.
- `Clock` y generador de ids inyectables.
- **Cierre:** tests, `ArchitectureTest` (sin `runCatching` en `suspend`), puertas.

### Fase 7 — ✅ COMPLETADA (2026-10-20; ver `docs/refactor/13-verificacion-fase7.md`) Funcionalidades una a una (cada una: TDD, `onEvent`, estado elevado, componentes, textos a recursos)
Orden de menor a mayor riesgo: `settings` → `favorites` (incluye alertas) → `garage` (perfiles y repostajes) → `lpg` → `route`. Cada funcionalidad: contenedor con estado + contenido sin estado, ViewModel solo con `onEvent`, lógica a motores/casos de uso puros, componentes en su nivel (D8), sin literales, pruebas de ViewModel con fakes.

### Fase 8 — ✅ COMPLETADA (2026-10-20; ver `docs/refactor/14-verificacion-fase8.md`) Explorar, ficha de estación y Navigation 3
- Dividir `GasolinerasViewModel` (597 líneas) en `ExploreViewModel` + motores puros (filtrar/ordenar/coste real/ahorro, sugerencias y lugares, sincronización de perfil, estado de ubicación); `GasolinerasScreen` (1.719 líneas) en contenedor + contenido + componentes.
- Contrato `StationMap` (estado y eventos) con las implementaciones actuales detrás.
- Navigation 3: rutas `@Serializable : NavKey`, un ViewModel por entrada (con los *decorators*), escenas adaptativas en lugar de `DosPaneles`; la ficha deja de depender del `GasolinerasViewModel` compartido y lee de las «estaciones conocidas» del repositorio. Se quita `navigation-compose`.
- **Cierre:** puertas, cascada de atrás probada en el `.ipa`, comportamiento visible igual.

### Fase 9 — ✅ COMPLETADA (2026-10-20; ver `docs/refactor/15-verificacion-fase9.md`) Room 3
- Perfiles, favoritas y repostajes pasan de ficheros a Room 3 repositorio a repositorio, sin importador. En desarrollo: `fallbackToDestructiveMigration(dropAllTables = true)`; esquemas exportados.
- Tests de integración de Room en `androidHostTest` (SQLite de escritorio extraído de `sqlite-bundled-jvm`).

### Fase 10 — ✅ COMPLETADA (2026-10-20; ver `docs/refactor/16-verificacion-fase10.md`) Cierre
- Repaso de los textos que queden fuera de recursos; activar `allWarningsAsErrors` tras corregir las advertencias obsoletas; si el spike fue bien, activar detekt y compose-rules; actualizar README y `docs/`; vaciar la lista de excepciones de `ArchitectureTest`.
- Quedan fuera de este refactor (seguimientos): migración del mapa (MapLibre Compose o MapKit completo), alertas y anuncios en iOS, traducción al inglés, tests de UI y capturas de pantalla, web, cambio de `applicationId`, versionado de esquemas y release.

## 3. Riesgos y mitigaciones

| Riesgo | Mitigación |
|---|---|
| El plugin de librería de AGP 9 rompe KSP o los tests | Fase 3 con plan B (Kotlin 2.4.20 o Room diferido) |
| Cascada de atrás en iOS con Navigation 3 (CMP-9338) | Spike en la Fase 3, prueba en `.ipa` en la Fase 8; plan B: mantener la navegación actual en iOS |
| Diff enorme del renombrado | Tandas con un commit cada una y puertas tras cada tanda |
| Regresiones de comportamiento al dividir `GasolinerasViewModel` | Tests de caracterización de la Fase 4 antes de tocarlo |
| iOS solo verificable por compilación en Windows | `.ipa` por CI manual y pruebas en iPhone al cerrar fases 2, 8 y 10 |
| Conflictos si entra algo en `master` durante la Fase 5 | Rebasar justo antes de empezar la fase (con tu orden) |

## 4. Estimación por fase (orientativa)

| Fase | Tamaño |
|---|---|
| 1, 2, 3, 4 | pequeñas–medianas |
| 5, 6 | medianas–grandes |
| 7 | grande (cinco funcionalidades) |
| 8 | la más grande |
| 9, 10 | medianas |

## 5. Autorrevisión

- **Cobertura de requisitos:** AGP 9 y módulos (F1), iOS y CI (F2), spikes (F3), red de seguridad y TDD (F4), inglés (F5), errores, DI, persistencia con contrato y ajustes (F6), MVVM/`onEvent`, estado elevado, componentes y textos (F7–F8), navegación (F8), Room (F9), calidad (F3/F10).
- **Sin marcadores de relleno:** los pasos con código y comandos exactos se redactan en el plan detallado de cada fase, a propósito.
- **Coherencia de nombres:** los nombres en inglés de la Fase 5 son propuestos y se confirman en su plan detallado.
