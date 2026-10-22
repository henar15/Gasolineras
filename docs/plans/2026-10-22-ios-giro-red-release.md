# Grupo iOS (R1e, R1d, R1c) Implementation Plan

> **For agentic workers:** Use `mobiai-mobile-executing-plans-with-subagents` (recommended) or `mobiai-mobile-executing-plans` to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Arreglar los tres fallos de iOS que salieron de R1 (workflow solo Debug, listado bloqueado por ATS, crash al girar) en una sola rama y un solo PR, con un commit por bloque.

**Architecture:** R1e es solo CI (`ios.yml`). R1d es configuración de plataforma (`Info.plist`, excepción ATS por dominio) más conservar la causa de `IOException` en `AppError.NetworkUnavailable` y en el log (Kermit, ya en el proyecto). R1c extrae el cálculo de `mapLower` a una función pura del dominio de UI de Explore que recorta a 0 y tolera `NaN`.

**Tech Stack:** Kotlin Multiplatform, Compose Multiplatform, Ktor (Darwin), Kermit, GitHub Actions (macOS), Xcode.

**Platform:** KMP (iOS sobre todo; el cambio de R1c y R1d-código también corre en Android).

Referencias: `docs/verificacion/2026-10-22-ios.md` (hallazgos 1, 2 y 3), `docs/hoja-de-ruta.md` (bloques R1c, R1d, R1e), `AGENTS.md` §4, §6, §7.

---

## Decisiones ya tomadas (no se reabren)

- Una rama `fix/ios-giro-red-release` desde `origin/master`, sin upstream. Orden de commits: **docs de agrupación → R1e → R1d → R1c → traspaso**.
- R1d: excepción ATS **solo** para `sedeaplicaciones.minetur.gob.es`, `NSExceptionRequiresForwardSecrecy = false`. Nada global.
- R1c: arreglo A (función pura que recorta a 0 y tolera `NaN`). La opción B (anclas recalculadas en la misma composición) queda para R8.
- Sin dependencias nuevas (Kermit 2.2.0 ya está). Sin push, PR ni lanzamiento del workflow: lo hace el usuario.

## Estructura de ficheros

| Fichero | Acción | Bloque |
|---|---|---|
| `docs/hoja-de-ruta.md`, `AGENTS.md` (§11) | Modificar (agrupación; el cambio de `f4edeca`) | docs |
| `.github/workflows/ios.yml` | Modificar | R1e |
| `iosApp/iosApp/Info.plist` | Modificar | R1d |
| `shared/src/commonMain/kotlin/com/example/gasolineras/core/error/AppError.kt` | Modificar (`cause`) | R1d |
| `shared/src/commonMain/kotlin/com/example/gasolineras/core/network/NetworkErrors.kt` | Modificar (conservar causa y log) | R1d |
| `shared/src/commonTest/kotlin/com/example/gasolineras/core/network/NetworkErrorsTest.kt` | Crear | R1d |
| `shared/src/commonMain/kotlin/com/example/gasolineras/features/explore/ui/ExploreLayout.kt` | Modificar (función pura) | R1c |
| `shared/src/commonMain/kotlin/com/example/gasolineras/features/explore/ui/ExploreScreenContent.kt` | Modificar (líneas 140-147) | R1c |
| `shared/src/commonTest/kotlin/com/example/gasolineras/features/explore/ui/ExploreLayoutTest.kt` | Crear | R1c |
| `docs/verificacion/2026-10-22-ios.md` | Modificar (resultado y cómo verificar en el iPhone) | R1c/R1d/R1e |
| `docs/handoff/2026-10-22-grupo-ios-fase1.md` | Crear | cierre |

---

### Task 0: Docs de agrupación (commit 1)

**Files:** `docs/hoja-de-ruta.md`, `AGENTS.md`

- [x] **Step 1:** Rama creada: `git fetch origin && git switch -c fix/ios-giro-red-release origin/master && git branch --unset-upstream`.
- [x] **Step 2:** Aplicar el diff de `f4edeca` tal cual: `git show f4edeca -- AGENTS.md docs/hoja-de-ruta.md | git apply` (su padre es `4e49813` = `origin/master`, aplica limpio). Contenido: nota «Bloques pequeños agrupados», línea «En paralelo» con el grupo iOS, encabezados de R1c/R1d/R1e con `fix/ios-giro-red-release`, «Depende de» de R1d («R1e va antes») y filas de `AGENTS.md` §11. Se aplica el diff y no `cherry-pick` porque el commit lleva solo los docs y aquí se añade también el plan.
- [ ] **Step 3:** Commit.

```bash
git add docs/hoja-de-ruta.md AGENTS.md docs/plans/2026-10-22-ios-giro-red-release.md
git commit -m "docs: R1c, R1d y R1e en una sola rama (fix/ios-giro-red-release)" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 1: R1e — workflow de iOS con Debug o Release (commit 2)

**Files:**
- Modify: `.github/workflows/ios.yml` (`on:` en la línea 4; `xcodebuild` en 28-32; ruta del `.app` en 37)
- Modify: `docs/hoja-de-ruta.md` (casilla R1e), `docs/verificacion/2026-10-22-ios.md` (hallazgo 3)

- [ ] **Step 1: Comprobar en fuentes oficiales cómo elige Kotlin/Native el tipo de build.** Context7 / documentación de JetBrains sobre `embedAndSignAppleFrameworkForXcode`: confirmar que lee la variable `CONFIGURATION` que exporta Xcode (Debug → DEBUG, otro → RELEASE) y que `-configuration Release` basta; revisar si Release cambia algo más (optimizaciones, `ENABLE_DEBUG_DYLIB`, `dSYM`). Anotar el hallazgo en `docs/verificacion/2026-10-22-ios.md`. Si hay una sorpresa (p. ej. hace falta `KOTLIN_FRAMEWORK_BUILD_TYPE`), parar y avisar. Comprobar también que `org.gradle.jvmargs=-Xmx2048M` y `kotlin.daemon.jvmargs=-Xmx2048M` (`gradle.properties`) bastan para enlazar Release (más lento y con más memoria que Debug) dentro de `timeout-minutes: 60`; si hay duda, avisar al usuario antes del run (un run fallido gasta minutos de macOS).
- [ ] **Step 2: Entrada `configuration`.** Sustituir la línea 4 por:

```yaml
on:
  workflow_dispatch:
    inputs:
      configuration:
        description: "Xcode configuration (Release has optimised Kotlin code; Debug gives readable crash reports)"
        type: choice
        options:
          - Release
          - Debug
        default: Release
```

- [ ] **Step 3: Usarla.** Pasarla por una variable de entorno del paso (`env: XCODE_CONFIG: ${{ inputs.configuration }}`, en los pasos «Build iOS app» y «Package IPA») y usar `-configuration "$XCODE_CONFIG"` y `Products/${XCODE_CONFIG}-iphoneos` en el `cp`, en vez de interpolar dentro de `run:`. Se mantiene `CODE_SIGNING_ALLOWED=NO ENABLE_DEBUG_DYLIB=NO ENABLE_PREVIEWS=NO`.
- [ ] **Step 4: Validar.** `python -I -c "import yaml,sys;d=yaml.safe_load(open('.github/workflows/ios.yml'));print(d[True]['workflow_dispatch'])"` (en YAML 1.1 `on` se parsea como `True`) y `grep -n "configuration" .github/workflows/ios.yml` (deben salir exactamente: la entrada, el `XCODE_CONFIG` de cada paso, el `-configuration` y la ruta). Si hay `actionlint` o `gh`, usarlo; si no, queda dicho que no se ha ejecutado. Expected: YAML válido, tres referencias coherentes, ningún `Debug` suelto.
- [ ] **Step 5:** Marcar `- [x]` en R1e con el resultado en una línea («`ios.yml` con entrada `configuration` (Release por defecto); sin ejecutar: falta el run en macOS») y commit.

```bash
git add .github/workflows/ios.yml docs/hoja-de-ruta.md docs/verificacion/2026-10-22-ios.md
git commit -m "chore: ios.yml con entrada configuration (Release por defecto)" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 2: R1d — ATS para el Ministerio y causa conservada (commit 3)

**Files:**
- Modify: `iosApp/iosApp/Info.plist`
- Modify: `shared/src/commonMain/kotlin/com/example/gasolineras/core/error/AppError.kt:9-13`
- Modify: `shared/src/commonMain/kotlin/com/example/gasolineras/core/network/NetworkErrors.kt:16-24`
- Create: `shared/src/commonTest/kotlin/com/example/gasolineras/core/network/NetworkErrorsTest.kt`
- Modify: `docs/hoja-de-ruta.md`, `docs/verificacion/2026-10-22-ios.md`

- [ ] **Step 0: Comprobaciones previas.** (a) Callers del cambio de constructor: `mobiai graph callers`/`callsites` sobre `AppError.NetworkUnavailable` y `toNetworkError` (el parámetro por defecto debe mantener compilando a todos). (b) Kermit en tests de host: el `log.w` se ejecutará en cada traducción de `IOException` (`RoutesApiTest`, `StationRepositoryTest`…). En Android, Kermit escribe a logcat por `android.util.Log`; `shared/build.gradle.kts` solo tiene `isIncludeAndroidResources = true` en `withHostTest` (sin `isReturnDefaultValues`). Si un test de host lanza «not mocked», no se añade `kermit-test` (dependencia, requiere confirmación): se resuelve decidiendo con el usuario, o registrando el log solo en `iosMain`/vía un `LogWriter` propio sin dependencias. Esto se sabe en el Step 2/4.
- [ ] **Step 1: Test que falla** (`NetworkErrorsTest.kt`):

```kotlin
package com.example.gasolineras.core.network

import com.example.gasolineras.core.error.AppError
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertSame

class NetworkErrorsTest {

    @Test
    fun `given an IOException when translating it then NetworkUnavailable keeps it as the cause`() {
        // GIVEN
        val original = IOException("NSURLErrorDomain -1200: secure connection failed")

        // WHEN
        val error = original.toNetworkError()

        // THEN
        assertIs<AppError.NetworkUnavailable>(error)
        assertSame(original, error.cause)
    }

    @Test
    fun `given an AppError when translating it then it is returned untouched`() {
        // GIVEN
        val original = AppError.NoDataAvailable()

        // WHEN / THEN
        assertSame(original, original.toNetworkError())
    }
}
```

- [ ] **Step 2: Verlo fallar.** `./gradlew :shared:testAndroidHostTest --tests "*NetworkErrorsTest*" --console=plain -q 2>&1 | tail -30`. Expected: no compila / `cause` es `null` (falla `assertSame`).
- [ ] **Step 3: Implementar.** `AppError`: `sealed class AppError(message: String? = null, cause: Throwable? = null) : Exception(message, cause)` y `class NetworkUnavailable(cause: Throwable? = null) : AppError(cause = cause)` (la igualdad por clase no cambia). `NetworkErrors.kt`:

```kotlin
private val log = Logger.withTag("Network")

fun Throwable.toNetworkError(): AppError = when (this) {
    is AppError -> this
    is ResponseException -> AppError.ServerError(response.status.value)
    is HttpRequestTimeoutException, is ConnectTimeoutException, is SocketTimeoutException, is IOException -> {
        // The user only sees "no connection"; the real reason (ATS, TLS, DNS...) stays in the log and as the cause.
        log.w(this) { "Request failed: ${this::class.simpleName}: $message" }
        AppError.NetworkUnavailable(this)
    }
    ...
}
```

  Importar `co.touchlab.kermit.Logger`. No se muestra `e.message` en la UI (el `message` del `AppError` sigue siendo `null`). Comprobar antes que `ArchitectureTest` (reglas de `Logger`, `catch`, imports) no choca.
- [ ] **Step 4: Tests en verde.** El mismo comando; después `AppErrorTest` y `RoutesApiTest`/`StationRepositoryTest` siguen en verde: `./gradlew :shared:testAndroidHostTest --console=plain -q 2>&1 | tail -30`.
- [ ] **Step 5: ATS.** Comprobar en la documentación de Apple / Context7 las claves exactas (`NSAppTransportSecurity`, `NSExceptionDomains`, `NSExceptionRequiresForwardSecrecy`; si hacen falta `NSIncludesSubdomains` o `NSExceptionMinimumTLSVersion`; el host es `https`, así que no se toca `NSExceptionAllowsInsecureHTTPLoads`). Añadir al `Info.plist`:

```xml
	<key>NSAppTransportSecurity</key>
	<dict>
		<key>NSExceptionDomains</key>
		<dict>
			<key>sedeaplicaciones.minetur.gob.es</key>
			<dict>
				<key>NSExceptionRequiresForwardSecrecy</key>
				<false/>
			</dict>
		</dict>
	</dict>
```

  (conservar las claves existentes; solo ese host.) Validar: `python -I -c "import plistlib;print(plistlib.load(open('iosApp/iosApp/Info.plist','rb')))"`.
- [ ] **Step 6: Documentar cómo verificar en el iPhone** en `docs/verificacion/2026-10-22-ios.md`: instalar el `.ipa` de esta rama; el listado carga; el histórico de una ficha carga; la búsqueda de Ruta (Photon) sigue funcionando; si el listado sigue sin cargar, leer el log (Xcode/Console con el dispositivo, etiqueta `Network`) y descartar la causa ATS.
- [ ] **Step 7:** Marcar `- [x]` en R1d con el resultado (sin poder probar en el iPhone: queda como «Te toca») y commit.

```bash
git add iosApp/iosApp/Info.plist shared/src/commonMain/kotlin/com/example/gasolineras/core/error/AppError.kt shared/src/commonMain/kotlin/com/example/gasolineras/core/network/NetworkErrors.kt shared/src/commonTest/kotlin/com/example/gasolineras/core/network/NetworkErrorsTest.kt docs/hoja-de-ruta.md docs/verificacion/2026-10-22-ios.md
git commit -m "fix: excepción ATS para el Ministerio y causa de red conservada (iOS)" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 3: R1c — crash al girar en iOS (commit 4)

**Files:**
- Modify: `shared/src/commonMain/kotlin/com/example/gasolineras/features/explore/ui/ExploreLayout.kt`
- Modify: `shared/src/commonMain/kotlin/com/example/gasolineras/features/explore/ui/ExploreScreenContent.kt:140-147`
- Create: `shared/src/commonTest/kotlin/com/example/gasolineras/features/explore/ui/ExploreLayoutTest.kt`
- Modify: `docs/hoja-de-ruta.md`, `docs/verificacion/2026-10-22-ios.md`

- [ ] **Step 1: Esqueleto con el comportamiento actual** en `ExploreLayout.kt` y `ExploreScreenContent.kt:145` llamándolo ya (refactor puro, el test pasa por el mismo código que producción; así se ve el fallo por aserción y no por compilación):

```kotlin
/**
 * Height the sheet covers at [anchorPositionPx], measured from the top of a layout [totalHeightPx] tall.
 * The anchors catch up with the window one frame late, so after a size change the anchor may belong to the previous
 * height: the result is clamped to 0 (a negative padding crashes Compose) and a missing anchor ([Float.NaN]) counts as 0.
 */
internal fun coveredHeightPx(totalHeightPx: Float, anchorPositionPx: Float): Float =
    totalHeightPx - anchorPositionPx
```

- [ ] **Step 2: Test** (`ExploreLayoutTest.kt`; `computeSheetAnchors` es público en `core.theme.components`):

```kotlin
package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.core.theme.components.SheetAnchor
import com.example.gasolineras.core.theme.components.computeSheetAnchors
import kotlin.test.Test
import kotlin.test.assertEquals

class ExploreLayoutTest {

    @Test
    fun `given anchors of a taller window when the window shrinks then the covered height is not negative`() {
        // GIVEN anchors computed for a portrait window of 2000 px, still in use after rotating to 800 px
        val portraitAnchors = computeSheetAnchors(totalHeight = 2000f, peekHeight = 100f, topBarHeight = 200f)
        val landscapeTotal = 800f

        // WHEN
        val covered = coveredHeightPx(landscapeTotal, portraitAnchors.positionOf(SheetAnchor.PEEK))

        // THEN
        assertEquals(0f, covered)
    }

    @Test
    fun `given anchors of the same height when computing the covered height then it is the gap below the anchor`() {
        val anchors = computeSheetAnchors(totalHeight = 1000f, peekHeight = 120f, topBarHeight = 150f)

        assertEquals(120f, coveredHeightPx(1000f, anchors.positionOf(SheetAnchor.PEEK)))
        assertEquals(500f, coveredHeightPx(1000f, anchors.positionOf(SheetAnchor.HALF)))
    }

    @Test
    fun `given a missing anchor when computing the covered height then it is zero`() {
        assertEquals(0f, coveredHeightPx(1000f, Float.NaN))
    }
}
```

- [ ] **Step 3: Verlo fallar.** `./gradlew :shared:testAndroidHostTest --tests "*ExploreLayoutTest*" --console=plain -q 2>&1 | tail -30`. Expected: FAIL el primero (`expected 0.0 but was -1100.0`) y el tercero (NaN). El segundo pasa.
- [ ] **Step 4: Arreglo mínimo.**

```kotlin
internal fun coveredHeightPx(totalHeightPx: Float, anchorPositionPx: Float): Float =
    if (anchorPositionPx.isNaN()) 0f else (totalHeightPx - anchorPositionPx).coerceAtLeast(0f)
```

  (`ExploreScreenContent.kt` ya lo llama desde el Step 1: `with(density) { coveredHeightPx(totalHeightPx, a.positionOf(destination)).toDp() }`).
- [ ] **Step 5: Verde ×3.** `./gradlew :shared:testAndroidHostTest --rerun-tasks --console=plain -q 2>&1 | tail -30` tres veces seguidas.
- [ ] **Step 6: Vista dividida al volver a vertical (investigación, sin ampliar el alcance).** Leer `App.kt:66-76`, `AppNavigation` / `ExploreHost` / `TwoPanes` y cómo Compose iOS entrega `maxWidth`/`maxHeight` al girar. Antes de crear un bloque nuevo, comparar con R1b (selección y escena por panel en `ExploreHost`/`TwoPanes`): si la causa cae ahí, se añade la observación de iOS a R1b en lugar de un `R1f` duplicado. Hipótesis a descartar con evidencia de código: (a) `maxWidth`/`maxHeight` de `BoxWithConstraints` no se actualizan tras la rotación; (b) el estado de escena (`TwoPanes`) se conserva y no se recompone; (c) el crash previo deja la app en un estado raro. Resultado en `docs/verificacion/2026-10-22-ios.md`: «explicado y arreglado aquí» (solo si el arreglo cabe en la capa de navegación y es trivial) o, lo esperable sin dispositivo, **bloque nuevo `R1f` en `docs/hoja-de-ruta.md`** con la hipótesis y qué medir en el iPhone. Las decisiones por tamaño de ventana siguen solo en navegación/escenas (`AGENTS.md` §6).
- [ ] **Step 7:** Marcar `- [x]` en R1c con el resultado y commit.

```bash
git add shared/src/commonMain/kotlin/com/example/gasolineras/features/explore/ui/ExploreLayout.kt shared/src/commonMain/kotlin/com/example/gasolineras/features/explore/ui/ExploreScreenContent.kt shared/src/commonTest/kotlin/com/example/gasolineras/features/explore/ui/ExploreLayoutTest.kt docs/hoja-de-ruta.md docs/verificacion/2026-10-22-ios.md
git commit -m "fix: mapLower nunca negativo al cambiar de tamaño (crash al girar en iOS)" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 4: Verificación final y traspaso (commit 5)

**Files:** Create `docs/handoff/2026-10-22-grupo-ios-fase1.md`

- [ ] **Step 1: Verificación con evidencia fresca** (`mobiai-mobile-verification`, salida filtrada):

```bash
./gradlew :shared:testAndroidHostTest --rerun-tasks --console=plain -q 2>&1 | tail -30     # x3
./gradlew :shared:detekt --console=plain -q 2>&1 | tail -30
./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:compileKotlinIosArm64 :shared:compileIosMainKotlinMetadata :shared:compileTestKotlinIosSimulatorArm64 --console=plain -q 2>&1 | tail -30
./gradlew :androidApp:assembleDebug --console=plain -q 2>&1 | tail -30
```

  Expected: todo en verde (línea base 341 tests + los nuevos), sin hallazgos nuevos de detekt, `allWarningsAsErrors` sin avisos.
- [ ] **Step 2: Traspaso** `docs/handoff/2026-10-22-grupo-ios-fase1.md` con el formato de `/handoff`: estado, problemas abiertos, siguiente paso exacto, skills sugeridas; con los pasos exactos para el usuario: `git push -u origin fix/ios-giro-red-release` (pide confirmación), `gh workflow run ios.yml --ref fix/ios-giro-red-release -f configuration=Release`, descarga del artefacto `ios-ipa`, instalación con Sideloadly; y la lista de qué comprobar en el iPhone: listado e histórico cargan; vertical → horizontal → vertical → horizontal sin cierre; ¿desaparece el stuttering en Release?; ¿persiste la vista dividida en vertical?; cascada de «atrás» de Navigation 3 (CMP-9338), favoritas/Room y transiciones (si el atrás falla: bloque `fix/navegacion-ios`).
- [ ] **Step 3:** Proponer `mobiai brain save` con lo duradero (el servidor del Ministerio no ofrece ECDHE y ATS lo bloquea; en iOS un cambio de tamaño no recrea el estado como en Android, así que el código que depende de anclas/tamaños debe tolerar valores de otra altura).
- [ ] **Step 4:** Commit `docs: traspaso del grupo iOS (R1c, R1d, R1e)` y pedir al usuario el push y el PR (`mobiai-create-pr` solo con su orden).

---

## Dependencias y ejecución

Las tareas 1, 2 y 3 tocan ficheros distintos salvo `docs/hoja-de-ruta.md` y `docs/verificacion/2026-10-22-ios.md` (casillas y notas), por eso van **en serie**, un subagente por tarea y revisión de especificación y de calidad antes del commit. Gradle no se lanza en paralelo (bloqueos del directorio de compilación).

## Autorrevisión

- Cobertura: R1e (T1), R1d ATS + causa en log (T2), R1c función pura + test negativo/NaN + investigación de la vista dividida (T3), verificación y traspaso (T4), docs de agrupación (T0).
- Sin marcadores pendientes; nombres coherentes (`coveredHeightPx`, `NetworkUnavailable(cause)`).
- Riesgo conocido: la parte de iOS (ATS, Release, giro) no se puede ejecutar aquí; queda como «Te toca» con la lista de comprobación.
