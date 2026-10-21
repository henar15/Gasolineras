# Referencia: IoTInventoryApp como plantilla (2026-10-19)

> Proyecto del mismo propietario, en `C:\Users\Tidop\AndroidStudioProjects\IoTInventoryApp` (remoto `TIDOP-USAL/iot-inventory-app`). Se leyó solo su configuración de CI, build, `AGENTS.md` y un test de arquitectura; no se modificó nada de ese proyecto.

## 1. Stack ya probado (de su `libs.versions.toml` y `shared/build.gradle.kts`)

| Pieza | IoTInventoryApp | GasolinerasKMP hoy |
|---|---|---|
| Kotlin | 2.4.20 | 2.4.21 |
| AGP | 9.3.0 | 9.1.1 |
| Compose Multiplatform | 1.12.0 | 1.12.1 |
| Plugin Android del módulo compartido | `com.android.kotlin.multiplatform.library` (`withHostTest { isIncludeAndroidResources = true }`) | `com.android.application` en el mismo módulo |
| KSP | 2.3.11 | — |
| Room | `androidx.room3` 3.0.2 + `sqlite-bundled` 2.7.0 | ficheros |
| DI | Koin 4.2.2 (`viewModelOf`, `platformModule`) | manual |
| Navegación | Navigation 3 1.1.1 + `lifecycle-viewmodel-navigation3` | Navigation Compose 2.9.2 |
| Tests de flujos | Turbine 1.2.1 + `kotlinx-coroutines-test` | solo `kotlin-test` |
| Ajustes | multiplatform-settings 1.3.0 | `ajustes.txt` |

**Consecuencia:** los riesgos de la Fase 0 (KSP + Room 3 + plugin de librería de AGP 9, Koin, Nav3) están ya resueltos en un proyecto real con Kotlin 2.4.20. Alinear versiones con las suyas reduce el spike a una confirmación.

## 2. Estructura

```
shared/src/{commonMain,androidMain,iosMain,commonTest,androidHostTest}
  commonMain/.../core/{database,di,domain,error,navigation,network,platform,settings,theme,utils}/
  commonMain/.../features/<feature>/{data,domain,ui}/
androidApp/   iosApp/ (con iosApp.xcodeproj y Config.xcconfig)
```
Tarea de tests: `./gradlew :shared:testAndroidHostTest` (responde a la duda sobre el nombre de la tarea tras la separación). Comprobación de tipos de iOS en Windows: `:shared:compileIosMainKotlinMetadata`.

## 3. CI/CD

- `ci.yml` (Ubuntu): en PR y `main`, tests de host + `assembleDebug`; APK como artefacto solo en `main`; acciones fijadas por SHA; `concurrency` cancela ejecuciones antiguas.
- `ios.yml`: **solo manual** (`workflow_dispatch`) en `macos-26` por el coste de macOS en repos privados. Compila con `xcodebuild` **sin firmar** (`CODE_SIGNING_ALLOWED=NO`), empaqueta el `.app` en un `.ipa` y lo sube como artefacto; en el iPhone se instala con **Sideloadly** firmando con un Apple ID personal. No necesita cuenta de desarrollador de pago.
- `release.yml`: al publicar una release `vX.Y.Z`, tests, APK firmado (keystore en secretos) y adjunto a la release.

## 4. Reglas de arquitectura y estado (de su `AGENTS.md`)

- Capas `ui → domain ← data`; `domain` Kotlin puro; casos de uso solo si hay lógica; `XScreen` (con ViewModel) + `XScreenContent` sin estado.
- Un `uiState: StateFlow` por ViewModel (`stateIn(WhileSubscribed(5_000))`); **intenciones por `onEvent(event)` con eventos sellados en todos los ViewModels, sin mutadores públicos**; eventos como estado, nunca `Channel`/`SharedFlow`.
- Errores: `AppError` en `core/error`, convertido a texto en la UI (`AppError.asString()`), nunca un `String` ya resuelto en el estado; prohibido `runCatching` en código `suspend` (`runSuspendCatching`); nunca capturar `Throwable`.
- Koin: un módulo por feature en `core/di/modules`, `platformModule` para lo de plataforma; `Clock` y `UuidGenerator` inyectados; `appScope` para trabajo que sobrevive a la pantalla.
- Tests: fakes escritos a mano (nada de MockK; Mokkery solo con confirmación), builders y *object mothers*, nombres `given … when … then …` con comentarios `// GIVEN/WHEN/THEN`, un solo planificador por test, Turbine con `awaitStateMatching`, `TestHttpClientFactory`.
- Cumplimiento automático: `ArchitectureTest` (host test, ~100 líneas, **sin Konsist**) lee los `import` de `commonMain/androidMain/iosMain` y falla si se rompen las reglas de capa; `AppModuleGraphTest` ejecuta `verify()` de Koin en `androidHostTest`.
- UI: tema Expressive con `MotionScheme`, tokens de tipografía y forma, accesibilidad (48 dp), i18n por recursos (`values/` español, `values-en/`), componentes compartidos en `core/theme/components/`.
- Prohibiciones (18), entre ellas: sin mutaciones de VCS por el agente ("el usuario es dueño de git"), sin dependencias sin confirmar, sin hardcodear tiempo/ids/URLs/strings, sin migración de esquema omitida (en ese proyecto hay release publicada).

## 5. Correspondencia con las decisiones del grill-me

| Decisión | Relación |
|---|---|
| D2 módulos | IoT usa `:shared` + `:androidApp` + `iosApp` (nombre distinto a `:composeApp`) |
| D3 Koin | Igual, sin plugin de compilador; verifica el grafo con `verify()` en host test |
| D4 Nav3 | Igual (1.1.1) |
| D5 errores | `AppError` en `core/error`; usa `runSuspendCatching` en vez de un `Outcome` propio — **ver pregunta pendiente** |
| D6 MVVM/MVI | **Difiere**: IoT usa `onEvent` sellado en todos los ViewModels |
| D7 persistencia | Room 3 + multiplatform-settings (D7 elegía DataStore para ajustes) |
| D8 componentes | Parecido: `core/theme/components` + componentes por feature |
| D11 tests | Igual (fakes, Turbine) |
| D12 calidad | Test de arquitectura por imports (el fallback previsto); sin detekt visible |
| D13 iOS | CI manual de iOS + `.ipa` sin firmar + Sideloadly |
