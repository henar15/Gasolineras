# Contrato de anuncios, consentimiento y configuración de release · Plan de implementación (R12b)

> **Para agentes:** ejecutar con `mobiai-mobile-executing-plans-with-subagents` (un subagente por tarea, en serie; la sesión principal coordina y revisa). Las casillas se marcan al terminar cada tarea. Implementadores: `sonnet`; ediciones de documentación puramente mecánicas: `haiku`; revisiones: `sonnet`. TDD obligatorio en la Tarea 1 (`mobiai-mobile-tdd`, `mobiai-write-tests`).

> **Reglas duras:** worktree propio `C:\Users\Tidop\Desktop\GasolinerasKMP\.claude\worktrees\anuncios-r12ab` (Git Bash: `/c/Users/Tidop/Desktop/GasolinerasKMP/.claude/worktrees/anuncios-r12ab`; todo comando empieza por `cd <esa ruta> &&`; la carpeta compartida `...\worktrees\GasolinerasKMP\refactor-arquitectura` **no se usa**: otras sesiones le cambian la rama), rama `refactor/anuncios-contrato` (apilada sobre `docs/privacidad-publica`, R12a). Gradle siempre con el candado del PC (`L="$(cygpath -u "$TEMP")/gasolineras-gradle.lock"; until mkdir "$L" 2>/dev/null; do sleep 20; done; ./gradlew <tareas> --console=plain -q 2>&1 | tail -30; rmdir "$L"`). Ficheros temporales con prefijo `r12ab-`. Solo `git add` de ficheros concretos; commits locales con prefijo, **sin** `Co-Authored-By` ni firma; sin `push`, PR ni merge. **Sin dependencias nuevas** (no se toca `gradle/libs.versions.toml`). Nada de IDs reales de AdMob en ningún fichero versionado (`admob.properties` no se commitea; los únicos IDs que aparecen son los de prueba públicos de Google). No se toca R12c–R12f ni el código de GLP.

**Objetivo:** cambiar el `object Ads` global y `AndroidAppConfig.ads` por un contrato `AdsController` (estado + eventos) enlazado en Koin, con un puerto fino `AdsSdk` por plataforma, de modo que la lógica de consentimiento sea testeable con fakes; `canRequestAds` pasa a ser estado y gobierna los formatos; configuración de release que **falla** si faltan las claves; herramientas de prueba de consentimiento solo en debug.

**Arquitectura (D5 = A, pendiente de confirmar por el usuario):**

```
commonMain  core/platform/AdsController.kt   interface AdsController { state: StateFlow<AdsState>; start(); showPrivacyOptions() }
                                             data class AdsState(canRequestAds, initialized, privacyOptionsRequired) { val ready }
                                             interface AdsSdk (puerto)  +  class DefaultAdsController(sdk, scope)  +  object DisabledAdsController
            core/platform/Ads.kt             adsAvailable() y rememberAdsPrivacy() pasan a ser funciones comunes (koinInject);
                                             siguen expect: BannerAd y NativeAdSlot (vistas nativas, como el mapa)
androidMain AndroidAdsSdk (UMP + MobileAds) · AdsActivityTracker (Activity actual sin capturarla) · AdsConfig (desde el manifiesto)
            AndroidNativeAds (la caché de nativos que hoy vive en `object Ads`, movida tal cual: R12c la corrige)
iosMain / wasmJsMain  platformModule: single<AdsController> { DisabledAdsController }
```

`Ads.start` una vez por proceso: `DefaultAdsController.start()` es idempotente (singleton de Koin) y se llama desde `MainActivity.onCreate` sin pasar la Activity; la Activity que UMP necesita la da `AdsActivityTracker` (`ActivityLifecycleCallbacks`, referencia débil) solo mientras dura la llamada. Trabajo asíncrono en el `CoroutineScope` compartido (`appScope` de `coreModule`), nunca en `init`.

**Tecnología:** Kotlin, Koin (`koinInject`, `single`), kotlinx-coroutines (`StateFlow`), UMP 4.0.0 y `play-services-ads` 25.5.0 (ya existentes), `kotlin.test`, Gradle Kotlin DSL.

**Plataforma:** KMP (Android implementa; iOS y web quedan deshabilitados). Android e iOS no pueden romperse.

---

## Decisión pendiente del usuario (la única que afecta a R12a–R12b)

**D5 — ¿Cómo queda la capa de anuncios?** (revisión §7)

| | A favor | En contra |
|---|---|---|
| **A. Controlador + puerto `AdsSdk` en Koin; las vistas siguen `expect`** *(el plan asume esta)* | La lógica de consentimiento se prueba con fake; sigue `AGENTS.md` §3.5 y §5; mismo patrón que el mapa; el puente de iOS (R10) solo tendrá que implementar `AdsSdk` y las vistas | Dos mecanismos (interfaz para estado/eventos, `expect` para vistas) |
| **B. Dejarlo como está** | Nada que tocar | Sin tests posibles, objeto global y `lateinit` estático; el resto de R12b (estado, `appScope`, `start` único) no se puede hacer limpio |
| **C. Interfaz completa con fábricas de vistas** | Un solo mecanismo | Más indirección para dibujar vistas nativas desde `commonMain`; R12c y R12d la tocarían más |

**Recomendada: A.** Razón: da los tests y la inyección que pide el bloque sin reescribir cómo se dibujan las vistas (que R12c quita/cambia), y es lo que el puente de iOS necesitará.

## Lo comprobado y lo supuesto

| Afirmación | Marca |
|---|---|
| `requestConsentInfoUpdate` **toma una `Activity`** y Google recomienda llamarla **en cada arranque de la app**; `loadAndShowConsentFormIfRequired(activity)` va después; `canRequestAds()` es `false` hasta la primera actualización y conviene comprobarlo también justo tras pedirla (consentimiento de una sesión anterior) | **VERIFICADA** (https://developers.google.com/admob/android/privacy, leída hoy) |
| `ConsentDebugSettings.Builder(context).setDebugGeography(DEBUG_GEOGRAPHY_EEA).addTestDeviceHashedId(id)` solo funciona en dispositivos de prueba; los emuladores lo son por defecto; `consentInformation.reset()` es **solo para pruebas** y no debe ir en producción | **VERIFICADA** (misma página) |
| `showPrivacyOptionsForm(activity, listener)` se llama al pulsar el elemento de opciones; se ofrece si `privacyOptionsRequirementStatus == REQUIRED` | **VERIFICADA** (misma página) |
| UMP ≥ 3.0.0: sin mensajes configurados, `canRequestAds()` es `true`; el comentario de `Ads.android.kt:95-96` («sin formulario no hay anuncios en el EEE») es falso | **VERIFICADA** (revisión §2.4: nota oficial de UMP 3.0.0, reverificada) |
| `MobileAds.initialize` fuera del hilo principal es lo que hace el ejemplo oficial; cuántas veces conviene llamarla | **VERIFICADA** la primera parte (revisión §2.1); la página de privacidad no dice nada de la frecuencia → se llama **una vez por proceso** (práctica del ejemplo oficial, **SUPUESTA** como norma) |
| Que el formulario de UMP **salga en un emulador con el App ID de prueba** y la zona EEA forzada, sin mensaje publicado en AdMob | **NO COMPROBADA**; sin mensaje publicado puede no salir ningún formulario. La prueba de la Tarea 7 puede quedar en «sin verificar» hasta R12e |
| `preReleaseBuild` es un punto de enganche válido en AGP 9 para fallar el release | **SUPUESTA**; la Tarea 5 la comprueba empíricamente |

## Estructura de ficheros

| Fichero | Acción |
|---|---|
| `shared/src/commonMain/.../core/platform/AdsController.kt` | Crear: `AdsState`, `ConsentSnapshot`, `AdsSdk`, `AdsController`, `DefaultAdsController`, `DisabledAdsController` |
| `shared/src/commonMain/.../core/platform/Ads.kt` | Modificar: `adsAvailable()` y `rememberAdsPrivacy()` comunes; `BannerAd` y `NativeAdSlot` siguen `expect`; cabecera corregida |
| `shared/src/commonTest/.../testing/FakeAdsSdk.kt` | Crear |
| `shared/src/commonTest/.../core/platform/AdsControllerTest.kt` | Crear |
| `shared/src/androidMain/.../core/platform/AdsConfig.kt` | Crear (sale de `AndroidAppConfig.kt`): `AdsConfig` + `fromManifest` |
| `shared/src/androidMain/.../core/platform/AdsActivityTracker.kt`, `AndroidAdsSdk.kt`, `AndroidNativeAds.kt` | Crear |
| `shared/src/androidMain/.../core/platform/Ads.android.kt` | Modificar: sin `object Ads`; `BannerAd`/`NativeAdSlot` leen `AdsController.state.ready` y `AdsConfig` por `koinInject` |
| `shared/src/androidMain/.../core/platform/AndroidAppConfig.kt` | Modificar: se quitan `AdsConfig` y `ads` (queda `notifications`) |
| `shared/src/androidMain/.../core/di/Modules.android.kt` | Modificar: bindings de anuncios |
| `shared/src/iosMain/.../core/di/Modules.ios.kt`, `shared/src/wasmJsMain/.../core/di/Modules.wasmJs.kt` (rutas por confirmar con `codegraph`) | Modificar: `single<AdsController> { DisabledAdsController }` |
| `shared/src/iosMain/.../core/platform/Extras.ios.kt:94-106`, `shared/src/wasmJsMain/.../core/platform/Ads.wasmJs.kt` | Modificar: se quitan los `actual` de `adsAvailable` y `rememberAdsPrivacy` |
| `shared/src/androidHostTest/.../core/platform/AdsConfigTest.kt` | Crear |
| `androidApp/build.gradle.kts`, `androidApp/src/main/AndroidManifest.xml` | Modificar: IDs por `manifestPlaceholders`, release que falla |
| `androidApp/src/main/kotlin/.../GasolinerasApplication.kt`, `MainActivity.kt` | Modificar |
| `AGENTS.md` §6 | Modificar: mapa de anuncios |
| `docs/hoja-de-ruta.md` (R12b), `docs/handoff/2026-10-23-anuncios-contrato.md` | Modificar / crear al cerrar |

---

### Tarea 1: Controlador de anuncios con puerto y fake (TDD, `commonMain`)

**Files:** `AdsController.kt`, `FakeAdsSdk.kt`, `AdsControllerTest.kt`.

- [ ] **Paso 1: esqueleto que compila** (sin comportamiento) en `AdsController.kt`:

```kotlin
package com.example.gasolineras.core.platform

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** What the consent platform says right now. */
data class ConsentSnapshot(val canRequestAds: Boolean, val privacyOptionsRequired: Boolean)

data class AdsState(
    val canRequestAds: Boolean = false,
    val initialized: Boolean = false,
    val privacyOptionsRequired: Boolean = false
) {
    /** Ads may be requested: there is consent AND the SDK is up. Consent can be withdrawn later, so both are tracked. */
    val ready: Boolean get() = canRequestAds && initialized
}

/** Thin port over the platform ad and consent SDKs; everything with logic lives in [DefaultAdsController]. */
interface AdsSdk {
    /** Consent known without the network (a previous session). */
    fun cachedConsent(): ConsentSnapshot

    /** Updates the consent information and shows the form if one is required. Throws on failure. */
    suspend fun refreshConsent(): ConsentSnapshot

    /** Opens the privacy options form. Throws on failure. */
    suspend fun showPrivacyOptions(): ConsentSnapshot

    /** Starts the ad SDK (off the main thread). Called at most once per process by the controller. */
    suspend fun initialize()
}

interface AdsController {
    val state: StateFlow<AdsState>

    /** Idempotent: only the first call per process does anything. */
    fun start()

    fun showPrivacyOptions()
}

class DefaultAdsController(private val sdk: AdsSdk, private val scope: CoroutineScope) : AdsController {
    private val _state = MutableStateFlow(AdsState())
    override val state: StateFlow<AdsState> = _state

    override fun start() = Unit

    override fun showPrivacyOptions() = Unit
}

/** iOS and web: no ad network yet; never ready, no privacy option. */
object DisabledAdsController : AdsController {
    override val state: StateFlow<AdsState> = MutableStateFlow(AdsState())
    override fun start() = Unit
    override fun showPrivacyOptions() = Unit
}
```

- [ ] **Paso 2: `FakeAdsSdk`** en `testing/` (a mano, en memoria, interruptores; nunca más listo que producción):

```kotlin
class FakeAdsSdk(
    var cached: ConsentSnapshot = ConsentSnapshot(canRequestAds = false, privacyOptionsRequired = false),
    var afterRefresh: ConsentSnapshot = cached,
    var afterPrivacyOptions: ConsentSnapshot = afterRefresh
) : AdsSdk {
    var failRefresh = false
    var refreshCalls = 0
    var initializeCalls = 0
    var privacyOptionsCalls = 0
    /** When set, refreshConsent suspends until this is completed (to test cancellation and ordering). */
    var refreshGate: CompletableDeferred<Unit>? = null

    override fun cachedConsent() = cached
    override suspend fun refreshConsent(): ConsentSnapshot {
        refreshCalls++
        refreshGate?.await()
        if (failRefresh) throw IllegalStateException("consent update failed")
        return afterRefresh
    }
    override suspend fun showPrivacyOptions(): ConsentSnapshot { privacyOptionsCalls++; return afterPrivacyOptions }
    override suspend fun initialize() { initializeCalls++ }
}
```

- [ ] **Paso 3: tests (rojo)** en `AdsControllerTest` (patrón del repositorio: `createController(...)` con fakes por defecto, `runTest`, `` `given … when … then …` ``, `// GIVEN/WHEN/THEN`). Casos, todos sobre `controller.state.value` tras `advanceUntilIdle()`, con el `TestScope` como `scope`:
  1. `given start called twice then refresh and initialize run once` (`refreshCalls == 1`, `initializeCalls == 1`).
  2. `given granted consent when started then ready` (`ready == true`).
  3. `given no consent when started then never initialized and not ready` (`initializeCalls == 0`, `ready == false`).
  4. `given consent cached from a previous session when the refresh fails then the cached state is kept and ads still start` (`failRefresh = true`, `cached` concedido → `ready == true`, sin excepción).
  5. `given ready when the user withdraws consent then not ready, and when granted again then ready without a second initialize` (usa `showPrivacyOptions()` con `afterPrivacyOptions` denegado y luego concedido; `initializeCalls == 1`).
  6. `given the form requires privacy options then the state says so` (`privacyOptionsRequired == true`; y `false` tras `Disabled`).
  7. `given the scope is cancelled while the refresh is suspended then nothing is published and nothing is swallowed` (`refreshGate` sin completar; `scope.cancel()` con un `Job` hijo; el estado sigue siendo el inicial; sin excepción visible).
  Ejecutar `./gradlew :shared:testAndroidHostTest --tests "*AdsControllerTest"`; **deben fallar por aserción** los casos 1–6 (el esqueleto no hace nada); el 7 puede pasar.
- [ ] **Paso 4: implementación mínima.** `start()`: si ya arrancó, vuelve; marca; publica `cachedConsent()`; `scope.launch { … }` que (a) si ya se puede pedir, inicializa; (b) `runSuspendCatching { sdk.refreshConsent() }` (la utilidad del proyecto: no traga la cancelación) → en éxito publica la instantánea, en fallo conserva el estado y registra con el logger común si `commonMain` ya lo usa (si no, sin log); (c) si `canRequestAds` y no inicializado, `sdk.initialize()` **una sola vez** (bandera puesta antes de lanzar) y publica `initialized = true`. `showPrivacyOptions()`: `scope.launch` + `runSuspendCatching` + publica y, si procede, inicializa. Una función privada `apply(snapshot)` que fusiona la instantánea con el estado. Sin trabajo en `init`.
- [ ] **Paso 5:** los siete tests en verde; luego `:shared:detekt`.
- [ ] **Paso 6:** commit `refactor: AdsController con puerto AdsSdk y tests con fake (R12b)`.

### Tarea 2: Configuración desde el manifiesto (TDD, `androidHostTest`)

**Files:** `AdsConfig.kt` (androidMain), `AdsConfigTest.kt` (androidHostTest), `AndroidAppConfig.kt`.

- [ ] **Paso 1:** esqueleto `data class AdsConfig(val enabled: Boolean, val bannerUnitId: String, val nativeUnitId: String, val debug: Boolean, val testDeviceId: String?, val forceEea: Boolean)` y `companion fun fromManifest(read: (String) -> String?, debuggable: Boolean): AdsConfig = TODO()` → mejor `DISABLED` constante para que compile y los tests fallen por aserción. Claves de metadatos: `com.example.gasolineras.ads.BANNER_UNIT`, `…NATIVE_UNIT`, `…TEST_DEVICE`, `…FORCE_EEA`.
- [ ] **Paso 2: tests (rojo)**: (1) con las dos unidades presentes → `enabled == true`; (2) unidad en blanco o ausente (o el texto `"null"`) → `enabled == false` (una release mal configurada no pide anuncios con basura); (3) `debuggable = false` → `testDeviceId == null` y `forceEea == false` **aunque** los metadatos los traigan (las herramientas de prueba son solo de debug); (4) `debuggable = true` con `TEST_DEVICE=ABC` y `FORCE_EEA=true` → se leen.
- [ ] **Paso 3:** implementar `fromManifest`; moverse `AdsConfig` fuera de `AndroidAppConfig.kt` y quitar `ads` de `AndroidAppConfig` (queda solo `notifications`). El `fromManifest(context)` real lee `packageManager.getApplicationInfo(..., GET_META_DATA).metaData` y `FLAG_DEBUGGABLE` (en la Tarea 4).
- [ ] **Paso 4:** tests en verde; commit `refactor: configuración de anuncios desde el manifiesto, solo debug para herramientas de prueba (R12b)`.

### Tarea 3: Puerto de Android (UMP + MobileAds) sin tests de JVM

**Files:** `AdsActivityTracker.kt`, `AndroidAdsSdk.kt`, `AndroidNativeAds.kt`.

- [ ] **Paso 1:** `AdsActivityTracker(app: Application)`: `ActivityLifecycleCallbacks` que guardan en `WeakReference<Activity>` la última creada/iniciada/reanudada y la limpian en `onActivityDestroyed` si es la misma; `fun current(): Activity?`.
- [ ] **Paso 2:** `AndroidAdsSdk(context, config, tracker)` implementa `AdsSdk`:
  - `cachedConsent()` y `refreshConsent()`: `UserMessagingPlatform.getConsentInformation(context)`; `refreshConsent` usa `suspendCancellableCoroutine` sobre `requestConsentInfoUpdate(activity, params, ok, fail)` y después `loadAndShowConsentFormIfRequired(activity)` (la `Activity` sale de `tracker.current()`; si es `null`, lanza `IllegalStateException`, que el controlador registra); devuelve `ConsentSnapshot(info.canRequestAds(), info.privacyOptionsRequirementStatus == REQUIRED)`. Si falla la actualización **no** se asume nada: se lanza.
  - **Solo en debug** (`config.debug`): `ConsentDebugSettings.Builder(context)` con `addTestDeviceHashedId(config.testDeviceId)` si existe y `setDebugGeography(DEBUG_GEOGRAPHY_EEA)` si `config.forceEea`; y `info.reset()` **antes** de la actualización únicamente cuando `forceEea` está activo (para repetir la prueba del formulario en cada arranque). En release esas llamadas ni se compilan en la ruta (`if (config.debug)`) y no hay `reset()`.
  - `showPrivacyOptions()`: `UserMessagingPlatform.showPrivacyOptionsForm(activity, …)` con `suspendCancellableCoroutine`.
  - `initialize()`: `withContext(Dispatchers.IO) { MobileAds.initialize(context) {…} }` esperando la callback; si `!config.enabled` no hace nada y el estado no llega a `ready`.
  - El comentario falso de `Ads.android.kt:95-96` **desaparece** con este código; en su lugar, KDoc: «Sin mensaje publicado en AdMob, UMP ≥ 3.0.0 devuelve `canRequestAds() == true`; el mensaje se publica en R12e».
- [ ] **Paso 3:** `AndroidNativeAds(config)`: mover **tal cual** (sin mejoras: R12c las hace) `natives`, `pendingItems`, `savedNative`, `loadNative` y `release()` desde el `object Ads`, usando `config.nativeUnitId`.
- [ ] **Paso 4:** `:shared:compileDebugKotlinAndroid` (o la tarea equivalente del módulo KMP-Android; confirmar con `./gradlew :shared:tasks --all | findstr -i compile`) sin avisos (`allWarningsAsErrors`). Commit `refactor: AndroidAdsSdk, AdsActivityTracker y AndroidNativeAds (R12b)`.

### Tarea 4: Enlazado, composables y limpieza

**Files:** `Modules.android.kt`, módulos de iOS y web, `Ads.kt`, `Ads.android.kt`, `Extras.ios.kt`, `Ads.wasmJs.kt`, `GasolinerasApplication.kt`, `MainActivity.kt`.

- [ ] **Paso 1:** en `platformModule` de Android: `single { AdsConfig.fromManifest(androidContext()) }`, `single { AdsActivityTracker(androidContext() as Application).also { … registerActivityLifecycleCallbacks(it) } }` (se registra al construirse; **instanciarlo en `GasolinerasApplication.onCreate`** con `get()` para no perder la primera Activity), `single<AdsController> { DefaultAdsController(AndroidAdsSdk(androidContext(), get(), get()), get<CoroutineScope>()) }` y `single { AndroidNativeAds(get()) }`. En iOS y web: `single<AdsController> { DisabledAdsController }`.
- [ ] **Paso 2:** `Ads.kt` común: `adsAvailable()` = `koinInject<AdsController>().state.collectAsState().value.ready`; `rememberAdsPrivacy()` devuelve `{ controller.showPrivacyOptions() }` (recordada) o `null` según `privacyOptionsRequired`. Quitar sus `actual` de Android, iOS y web.
- [ ] **Paso 3:** `Ads.android.kt`: borrar `object Ads` y `activityRef`; `BannerAd` y `NativeAdSlot` hacen `val ready by koinInject<AdsController>().state.collectAsState()` y `if (!ready.ready) return` (**gobierna `canRequestAds`**: al retirar el consentimiento los formatos desaparecen); IDs por `koinInject<AdsConfig>()`; nativos por `koinInject<AndroidNativeAds>()`. La plantilla nativa y el banner **no cambian** (R12c).
- [ ] **Paso 4:** `MainActivity`: `private val ads: AdsController by inject()`, `private val nativeAds: AndroidNativeAds by inject()`; `onCreate` → `ads.start()`; `onDestroy` → `if (isFinishing) nativeAds.release()`. `GasolinerasApplication`: quitar `AndroidAppConfig.ads = …` (queda `notifications`) y los imports.
- [ ] **Paso 5:** compilar y probar: `:shared:testAndroidHostTest` (los nuevos + los 472 de línea base), `:shared:detekt`, `:androidApp:assembleDebug` (en este punto el `build.gradle.kts` aún usa `BuildConfig.ADMOB_*`: **ya no se leen**, se quitan en la Tarea 5), puerta de iOS de `AGENTS.md` §2 y `ArchitectureTest`. Commit `refactor: anuncios enlazados en Koin; canRequestAds gobierna los formatos (R12b)`.

### Tarea 5: Configuración de Gradle: App ID real solo en release y release que falla

**Files:** `androidApp/build.gradle.kts`, `androidApp/src/main/AndroidManifest.xml`.

- [ ] **Paso 1:** manifiesto: dentro de `<application>`, junto al `APPLICATION_ID` existente (`${admobAppId}`), cuatro `<meta-data>` (`com.example.gasolineras.ads.BANNER_UNIT` → `${adsBannerUnit}`, `NATIVE_UNIT` → `${adsNativeUnit}`, `TEST_DEVICE` → `${adsTestDevice}`, `FORCE_EEA` → `${adsForceEea}`).
- [ ] **Paso 2:** `build.gradle.kts`: quitar `manifestPlaceholders["admobAppId"]` y los `buildConfigField` de `ADMOB_*` de `defaultConfig` y de `release`. `buildTypes.debug`: `admobAppId` = `ca-app-pub-3940256099942544~3347511713` (el de prueba, **siempre**), unidades = las de prueba actuales, `adsTestDevice`/`adsForceEea` desde `admob.properties` (`testDevice`, `forceEea`, opcionales) o `""`/`"false"`. `buildTypes.release`: `admobAppId`, `adsBannerUnit`, `adsNativeUnit` desde `admob.properties` (`appId`, `banner`, `nativo`) o `""`; `adsTestDevice = ""`, `adsForceEea = "false"`.
- [ ] **Paso 3:** una comprobación enganchada a `preReleaseBuild` (si el nombre falla en AGP 9, usar la tarea de manifiesto de release; se comprueba en el paso 4) que lanza `GradleException` con el mensaje en español «El release necesita admob.properties con appId, banner y nativo (ver README)» si falta el fichero o alguna de las tres claves, o si alguna está en blanco, o si no empieza por `ca-app-pub-`, o si alguna coincide con un ID de prueba de Google (`3940256099942544`). La comprobación se ejecuta al construir el release, no al sincronizar ni al compilar debug.
- [ ] **Paso 4: verificación (sin tocar IDs reales):** (a) sin `admob.properties` (o renombrado temporalmente a `r12ab-admob.properties.bak` y restaurado después), `./gradlew :androidApp:preReleaseBuild` **falla** con ese mensaje; (b) con un `admob.properties` temporal de **valores de prueba** → falla por «ID de prueba» (comprueba el guardia); (c) con claves con forma válida pero inventadas (`ca-app-pub-0000000000000000~0000000000`, etc.), `preReleaseBuild` **pasa**; (d) `:androidApp:assembleDebug` sigue verde y el manifiesto fusionado de debug (`androidApp/build/intermediates/merged_manifests/debug/…/AndroidManifest.xml`, solo lectura) lleva el App ID de prueba. Restaurar siempre el estado del fichero real del usuario y no dejar el temporal.
- [ ] **Paso 5:** documentar en el `README` (sección de compilar) las claves de `admob.properties` y que el release falla sin ellas. Commit `feat: el release de Android falla sin las claves de AdMob; App ID real solo en release (R12b)`.

### Tarea 6: Documentación (`haiku` o `sonnet`)

- [ ] **Paso 1:** `AGENTS.md` §6: nuevo punto «**Anuncios**» con el mapa: `AdsController` (estado `ready` = `canRequestAds` y SDK iniciado) en Koin; `AdsSdk` puerto por plataforma (Android: `AndroidAdsSdk`; iOS y web: `DisabledAdsController`); vistas `BannerAd`/`NativeAdSlot` `expect`; configuración por metadatos del manifiesto (`AdsConfig`); herramientas de prueba de consentimiento solo en debug (`testDevice`, `forceEea` en `admob.properties`); el release falla sin `appId`/`banner`/`nativo`; nada de IDs reales en git. Actualizar el aviso de §2 si cambia algún comando.
- [ ] **Paso 2:** cabecera de `Ads.kt` ya corregida en la Tarea 4; comprobar que ningún comentario siga diciendo que sin formulario no hay anuncios (`grep -rn "no ads in the" shared/src`).
- [ ] **Paso 3:** commit `docs: mapa de anuncios en AGENTS.md (R12b)`.

### Tarea 7: Verificación completa del bloque y prueba en emulador

- [ ] **Paso 1 (`mobiai-mobile-verification`, evidencia fresca):** `:shared:testAndroidHostTest` **tres veces** con `--rerun-tasks` (consola filtrada); `:shared:detekt` (sin hallazgos nuevos); puerta iOS de `AGENTS.md` §2 (`compileKotlinIosSimulatorArm64 compileKotlinIosArm64 compileIosMainKotlinMetadata compileTestKotlinIosSimulatorArm64`); `:shared:compileKotlinWasmJs`; `:androidApp:assembleDebug`.
- [ ] **Paso 2 (emulador, si hay):** `adb devices`; si hay emulador, instalar el debug con `forceEea=true` en un `admob.properties` temporal y comprobar en logcat el filtro `Ads`: arranque único tras girar la pantalla, `canRequestAds` y si UMP muestra un formulario y el botón «Privacidad de anuncios». **Honestidad:** con el App ID de prueba y sin mensaje publicado puede no haber formulario (NO COMPROBADO arriba); en ese caso el criterio «muestra el formulario de UMP y el botón» queda **sin verificar hasta R12e** y se anota así; no se marca como hecho lo que no se vio.
- [ ] **Paso 3 (`sonnet`, revisión):** revisar el diff completo contra este plan y `AGENTS.md` §3–§4 (sin trabajo en `init`, cancelación, estado en vez de eventos) y que no haya IDs reales. Corregir.
- [ ] **Paso 4:** marcar R12b en `docs/hoja-de-ruta.md` (con la salvedad del emulador si procede) y escribir el traspaso `docs/handoff/2026-10-23-anuncios-contrato.md` (estado, problemas abiertos, siguiente paso exacto, skills). Commit `docs: R12b cerrado y traspaso`.

## Autocomprobación del plan

- Cobertura de R12b: interfaz con fake en lugar de `object Ads`/`AndroidAppConfig` (T1, T4); `start` una vez sin capturar la Activity (T1, T3 `AdsActivityTracker`); `canRequestAds` como estado que gobierna formatos (T1, T4 paso 3); `appScope` en lugar de `CoroutineScope(Dispatchers.IO)` (T1, T4 paso 1); `ConsentDebugSettings` + dispositivo de prueba + `reset()` solo en debug (T2 test 3, T3 paso 2); release falla sin las tres claves y App ID real solo en release (T5); comentario falso corregido (T3 paso 2); `AGENTS.md` §6 (T6).
- Riesgos: (1) UMP exige `Activity` en cada llamada: si la Activity se recrea durante un formulario, puede cortarse — **no comprobado**; (2) el Koin compiler plugin valida el grafo en compilación: si se queja de `AdsController` en `platformModule`, se registra en el módulo correspondiente; (3) `preReleaseBuild` (supuesto); (4) `FORCE_EEA` con `reset()` solo para pruebas.
- Fuera de alcance (R12c/R12d): caducidad de nativos, banner, validador, `applicationContext` del `AdLoader`, Next-Gen.

## Ajustes tras la revisión de Opus (obligatorios; prevalecen sobre lo anterior)

1. **Hilo (T3 paso 2):** el controlador corre en `appScope` (`Dispatchers.Default`). Dentro de `AndroidAdsSdk`, `requestConsentInfoUpdate`, `loadAndShowConsentFormIfRequired` y `showPrivacyOptionsForm` se envuelven en `withContext(Dispatchers.Main)`. Que UMP exija el hilo principal es **SUPUESTO** (no leído en la documentación); se añade a la tabla «comprobado/supuesto».
2. **`initialize()` y `enabled` (T1/T3):** `AdsSdk.initialize()` devuelve `Boolean` (`false` si no se pudo o `!config.enabled`); el controlador solo publica `initialized = true` si devuelve `true`. Nuevo test con el fake: `given the sdk cannot initialize then never ready`. El fake gana `var initializeResult = true`.
3. **Lectura de metadatos (T2/T5):** `<meta-data android:value="true">` llega al `Bundle` como Boolean y un ID solo numérico como Int: el lector es `metaData.get(key)?.toString()`. Test nuevo en `AdsConfigTest` con un lector que devuelve valores no String (`true`, `123`).
4. **Release y configuration cache (T5 paso 3):** `gradle.properties` tiene `org.gradle.configuration-cache=true`. El mensaje de error se calcula en una variable `String?` local al configurar y la tarea cierra solo sobre ella (o una tarea propia con `@Input` de la que depende `preReleaseBuild`); nada captura el `admob` del script en un `doFirst`. El paso 4 comprueba también que no hay avisos ni errores de configuration cache (`--configuration-cache` activo en la ejecución).
5. **Rojos de T1 (paso 3):** el caso 3 usa `cached` con `privacyOptionsRequired = true` y comprueba ese estado (así falla con el esqueleto); el caso 7 usa un `cached` distinto del estado inicial y comprueba que no se llega a `initialize`; si aun así pasa con el esqueleto, se declara **test de regresión**, no rojo.
6. **Grafo de Koin (T4):** `AppModuleGraphTest` solo cubre `appModule`; el enlace de `platformModule` de Android lo garantiza únicamente el plugin de compilador de Koin al compilar Android (se anota en el traspaso). Opcional: `verify()` de `platformModule` con `Context` y `Application` en `extraTypes`. El «riesgo 2» queda así: si el plugin se queja, se corrige el enlace en `Modules.android.kt` (no hay otro módulo).
7. **Paso que faltaba (T4 paso 1):** añadir el `fromManifest(context)` real (lee `packageManager.getApplicationInfo(…, GET_META_DATA).metaData` y `FLAG_DEBUGGABLE`) y usar `androidApplication()` en lugar de `androidContext() as Application`.
8. **Solape con R12c:** anotar en el bloque R12c de la hoja de ruta que, al quitar el banner (D3-B), hay que quitar también la clave `banner` de la comprobación del release, del manifiesto y de `AdsConfig` (si no, el release seguirá exigiendo un ID inútil). R12b mantiene la clave porque `BannerAd` sigue existiendo en este bloque.
9. **Casilla de R12b:** la hoja de ruta pide ver el formulario de UMP y el botón «Privacidad de anuncios»; si no se ve en el emulador, la **casilla principal queda sin marcar** (sub-casillas: código y tests hechos; prueba del formulario pendiente hasta R12e), como en R12a.
10. **Solape con GLP:** cambios mínimos y localizados en `AGENTS.md` §6, `docs/hoja-de-ruta.md` y los tres `Modules.*.kt` (sin reordenar ni reformatear); antes de integrar, rehacer la rama sobre `origin/master` una vez integrado GLP (con el `rebase` que autorice el usuario).
11. **D5** sigue sin confirmar: no se ejecuta nada de este plan hasta que el usuario responda.
