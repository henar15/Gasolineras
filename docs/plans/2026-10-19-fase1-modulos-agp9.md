# Fase 1 — Separar módulos para AGP 9 — Plan de implementación

> **Para agentes:** usar `mobiai-mobile-executing-plans-with-subagents` (recomendado) o `mobiai-mobile-executing-plans`. Los pasos usan casillas `- [ ]` para el seguimiento. Plan maestro: `docs/plans/2026-10-19-refactor-arquitectura.md`.

**Objetivo:** pasar de un solo módulo `:composeApp` (KMP + aplicación Android, con los *flags* de compatibilidad `android.builtInKotlin=false` y `android.newDsl=false`) a `:androidApp` (aplicación) + `:shared` (librería KMP con `com.android.kotlin.multiplatform.library`), sin cambiar el comportamiento visible, con las versiones objetivo de `docs/refactor/06-versiones-objetivo.md`.

**Arquitectura:** `:shared` conserva todo `commonMain`, `iosMain`, `commonTest` y las implementaciones de plataforma de Android (`androidMain`); `:androidApp` recibe lo que depende de la aplicación: `MainActivity`, `Application`, manifiesto, recursos, widget de Glance, firma y AdMob. Lo compartido no puede depender de la aplicación, así que `Alertas.android.kt` y `Anuncios.android.kt` dejan de usar `MainActivity`, `R` y `BuildConfig` y reciben su configuración desde un soporte transitorio (`AndroidAppConfig`) que la Fase 6 sustituye por Koin.

**Pila:** Gradle 9.8.1, AGP 9.4.1, Kotlin 2.4.21, Compose Multiplatform 1.12.2, kotlinx-serialization 1.12.0-RC, kotlinx-datetime 0.8.0.

**Plataforma:** KMP (Android + iOS). Los cambios de iOS se limitan a dejar su compilación igual que hoy (cinco errores conocidos, que arregla la Fase 2).

**TDD:** esta fase es de movimientos y desacoplos mecánicos y de subida de versiones. Por la excepción del `AGENTS.md` (§7), no lleva tests fallidos nuevos: se verifica con los **117 tests existentes en verde**, las puertas de compilación y una prueba manual en el emulador.

---

## Mapa de ficheros

**Crear**
- `androidApp/build.gradle.kts`
- `androidApp/src/main/kotlin/com/example/gasolineras/GasolinerasApplication.kt` (se escribe en la Tarea 4 y se mueve en la 5)
- `shared/src/androidMain/kotlin/com/example/gasolineras/platform/AndroidAppConfig.kt`

**Mover** (`git mv`)
- `composeApp/` → `shared/`
- `shared/src/androidMain/kotlin/com/example/gasolineras/MainActivity.kt` → `androidApp/src/main/kotlin/com/example/gasolineras/MainActivity.kt`
- `shared/src/androidMain/kotlin/com/example/gasolineras/widget/GasolinerasWidget.kt` → `androidApp/src/main/kotlin/com/example/gasolineras/widget/GasolinerasWidget.kt`
- `shared/src/androidMain/res` → `androidApp/src/main/res`
- `shared/src/androidMain/AndroidManifest.xml` → `androidApp/src/main/AndroidManifest.xml`

**Modificar**
- `settings.gradle.kts`, `build.gradle.kts` (raíz), `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`
- `shared/build.gradle.kts` (reescribir)
- `shared/src/androidMain/kotlin/com/example/gasolineras/platform/Alertas.android.kt`
- `shared/src/androidMain/kotlin/com/example/gasolineras/platform/Anuncios.android.kt`
- `AGENTS.md`, `README.md`

---

### Tarea 1: Gradle 9.8.1, AGP 9.4.1, Compose Multiplatform 1.12.2 y play-services-location 21.4.0

**Ficheros:**
- Modificar: `gradle/libs.versions.toml`
- Modificar: `gradle/wrapper/gradle-wrapper.properties` (con el comando de abajo)

- [ ] **Paso 1: Subir las versiones en el catálogo**

En `gradle/libs.versions.toml`, sección `[versions]`, cambiar:

```toml
agp = "9.4.1"
compose-multiplatform = "1.12.2"
play-services-location = "21.4.0"
```

- [ ] **Paso 2: Actualizar el *wrapper* de Gradle**

Ejecutar desde la raíz del repositorio:

```bash
./gradlew wrapper --gradle-version 9.8.1 --distribution-type bin
```

Esperado: `BUILD SUCCESSFUL` y `gradle/wrapper/gradle-wrapper.properties` con `distributionUrl=https\://services.gradle.org/distributions/gradle-9.8.1-bin.zip`.

- [ ] **Paso 3: Compilar y probar con la estructura actual**

```bash
./gradlew :composeApp:testDebugUnitTest :composeApp:assembleDebug --console=plain
```

Esperado: `BUILD SUCCESSFUL`. Contar los tests con:

```bash
python - <<'EOF'
import glob, re
t = f = e = 0
for p in glob.glob('composeApp/build/test-results/testDebugUnitTest/*.xml'):
    m = re.search(r'tests="(\d+)" skipped="\d+" failures="(\d+)" errors="(\d+)"', open(p, encoding='utf8').read(600))
    if m: t += int(m[1]); f += int(m[2]); e += int(m[3])
print("tests", t, "failures", f, "errors", e)
EOF
```

Esperado: `tests 117 failures 0 errors 0`.

Si AGP 9.4.1 rechaza `android.newDsl=false` o `android.builtInKotlin=false`: AGP 9.4 documenta la salida por módulo `android.newDsl.optOut=:composeApp`. Sustituir la línea `android.newDsl=false` de `gradle.properties` por `android.newDsl.optOut=:composeApp`, repetir el paso 3 y anotar el cambio en el mensaje del commit. Estas líneas se eliminan en la Tarea 5.

- [ ] **Paso 4: Confirmar que la puerta de iOS sigue como antes**

```bash
./gradlew :composeApp:compileKotlinIosSimulatorArm64 --console=plain
```

Esperado: `BUILD FAILED` con **exactamente** los 5 errores conocidos (`App.kt` líneas 289, 297, 344 y 345 por `getString`/`getBoolean` sobre `SavedState`; `Ubicacion.ios.kt` línea 47 por `timeIntervalSinceNow`). Si aparece un error nuevo, parar y diagnosticarlo.

- [ ] **Paso 5: Commit**

```bash
git add gradle/libs.versions.toml gradle/wrapper/gradle-wrapper.properties gradle/wrapper/gradle-wrapper.jar gradlew gradlew.bat
git commit -m "build: Gradle 9.8.1, AGP 9.4.1, CMP 1.12.2 y play-services-location 21.4.0" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Tarea 2: kotlinx-serialization 1.12.0-RC

**Ficheros:** modificar `gradle/libs.versions.toml`.

Motivo: rendimiento con la respuesta de ~12 MB y excepciones de deserialización envueltas en `JsonException` (ver `docs/refactor/06-versiones-objetivo.md`).

- [ ] **Paso 1:** en `[versions]`, `kotlinx-serialization = "1.12.0-RC"`.
- [ ] **Paso 2:** `./gradlew :composeApp:testDebugUnitTest --console=plain`. Esperado: 117 tests, 0 fallos. Si un test de `CacheEstacionesTest` o `PerfilesRepositorioTest` espera un tipo de excepción de deserialización concreto y falla por el envoltorio, ajustar **el test** para aceptar `JsonException` (es el nuevo contrato de la biblioteca) y anotarlo en el commit.
- [ ] **Paso 3:** `./gradlew :composeApp:assembleDebug`. Esperado: `BUILD SUCCESSFUL`.
- [ ] **Paso 4: Commit**

```bash
git add gradle/libs.versions.toml
git commit -m "build: kotlinx-serialization 1.12.0-RC" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Tarea 3: kotlinx-datetime 0.8.0

**Ficheros:** modificar `gradle/libs.versions.toml`.

Cambios de la 0.8.0: solo se desaconseja serializar `TimeZone`, que el repo no hace (usa `TimeZone`, `toLocalDateTime`, `LocalDateTime`, `DayOfWeek`, `LocalDate`, `DatePeriod`, `minus`, `plus`, `number`, `isoDayNumber`, `atStartOfDayIn`).

- [ ] **Paso 1:** en `[versions]`, `kotlinx-datetime = "0.8.0"`.
- [ ] **Paso 2:** `./gradlew :composeApp:testDebugUnitTest :composeApp:assembleDebug --console=plain`. Esperado: 117 tests, 0 fallos, build correcto. Si aparece un error de compilación en alguno de los símbolos anteriores, corregir esa llamada con la API equivalente de 0.8.0 (leer el error; no cambiar de versión).
- [ ] **Paso 3: Commit**

```bash
git add gradle/libs.versions.toml
git commit -m "build: kotlinx-datetime 0.8.0" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Tarea 4: Desacoplar el código de plataforma de Android de la aplicación (sin cambiar de módulo)

**Por qué antes de mover:** tras la separación, `:shared` no puede referenciar `MainActivity`, `R` ni `BuildConfig`. Hacerlo antes, con un único módulo, deja el movimiento posterior puramente mecánico.

**Ficheros:**
- Crear: `composeApp/src/androidMain/kotlin/com/example/gasolineras/platform/AndroidAppConfig.kt`
- Crear: `composeApp/src/androidMain/kotlin/com/example/gasolineras/GasolinerasApplication.kt`
- Modificar: `composeApp/src/androidMain/AndroidManifest.xml`
- Modificar: `composeApp/src/androidMain/kotlin/com/example/gasolineras/MainActivity.kt`
- Modificar: `composeApp/src/androidMain/kotlin/com/example/gasolineras/platform/Alertas.android.kt`
- Modificar: `composeApp/src/androidMain/kotlin/com/example/gasolineras/platform/Anuncios.android.kt`

- [ ] **Paso 1: Crear el soporte transitorio de configuración**

`composeApp/src/androidMain/kotlin/com/example/gasolineras/platform/AndroidAppConfig.kt`:

```kotlin
package com.example.gasolineras.platform

/** AdMob unit ids. The app module owns them because they depend on the build type. */
data class AdsConfig(val bannerUnitId: String, val nativeUnitId: String)

/** What the price-drop notification needs from the app module: a monochrome small icon. */
data class NotificationConfig(val smallIconRes: Int)

/** Intent actions shared by the app module (entry point, shortcuts) and platform code (notifications). */
object AppIntentActions {
    const val CHEAPEST = "com.example.gasolineras.MAS_BARATA"
    const val FAVORITES = "com.example.gasolineras.FAVORITAS"
}

/**
 * Transitional holder: the app module sets it once in `Application.onCreate`. Phase 6 replaces it with
 * Koin bindings in the platform module.
 */
object AndroidAppConfig {
    lateinit var ads: AdsConfig
    lateinit var notifications: NotificationConfig
}
```

- [ ] **Paso 2: Crear la clase `Application`**

`composeApp/src/androidMain/kotlin/com/example/gasolineras/GasolinerasApplication.kt`:

```kotlin
package com.example.gasolineras

import android.app.Application
import com.example.gasolineras.platform.AdsConfig
import com.example.gasolineras.platform.AndroidAppConfig
import com.example.gasolineras.platform.NotificationConfig

class GasolinerasApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        AndroidAppConfig.ads = AdsConfig(
            bannerUnitId = BuildConfig.ADMOB_BANNER,
            nativeUnitId = BuildConfig.ADMOB_NATIVO
        )
        AndroidAppConfig.notifications = NotificationConfig(smallIconRes = R.drawable.ic_launcher_monochrome)
    }
}
```

- [ ] **Paso 3: Declararla en el manifiesto**

En `composeApp/src/androidMain/AndroidManifest.xml`, añadir `android:name=".GasolinerasApplication"` como primer atributo de `<application ...>`:

```xml
    <application
        android:name=".GasolinerasApplication"
        android:allowBackup="true"
```

- [ ] **Paso 4: `MainActivity` usa las acciones compartidas**

En `MainActivity.kt`: añadir `import com.example.gasolineras.platform.AppIntentActions`, sustituir el cuerpo de `procesar` y eliminar el `companion object` con `ACCION_MAS_BARATA` y `ACCION_FAVORITAS`:

```kotlin
    private fun procesar(intent: Intent?) {
        when (intent?.action) {
            AppIntentActions.CHEAPEST -> peticionMasBarata++
            AppIntentActions.FAVORITES -> peticionFavoritas++
        }
    }
```

- [ ] **Paso 5: La notificación no usa `MainActivity` ni `R`**

En `Alertas.android.kt`: eliminar los imports `com.example.gasolineras.MainActivity` y `com.example.gasolineras.R`. `AndroidAppConfig` y `AppIntentActions` están en el mismo paquete (`com.example.gasolineras.platform`), así que no necesitan import. Sustituir en `notificar` el bloque `val abrir = ...` por:

```kotlin
        val abrir = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.setAction(AppIntentActions.FAVORITES)
            ?.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            ?.let { launch ->
                PendingIntent.getActivity(
                    context,
                    f.id.hashCode(),
                    launch,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            }
```

y `.setSmallIcon(R.drawable.ic_launcher_monochrome)` por `.setSmallIcon(AndroidAppConfig.notifications.smallIconRes)`. `setContentIntent(abrir)` acepta `null`.

- [ ] **Paso 6: Los anuncios no usan `BuildConfig`**

En `Anuncios.android.kt`: eliminar `import com.example.gasolineras.BuildConfig`; sustituir `BuildConfig.ADMOB_NATIVO` por `AndroidAppConfig.ads.nativeUnitId` (línea ~134) y `BuildConfig.ADMOB_BANNER` por `AndroidAppConfig.ads.bannerUnitId` (línea ~195).

- [ ] **Paso 7: Verificar que lo compartido ya no referencia la app**

```bash
git grep -nE "MainActivity|BuildConfig|com\.example\.gasolineras\.R\b|\bR\.(drawable|string|mipmap)" -- 'composeApp/src/androidMain/kotlin/com/example/gasolineras/platform' 'composeApp/src/commonMain' 'composeApp/src/iosMain'
```

Esperado: sin resultados.

- [ ] **Paso 8: Tests y build**

```bash
./gradlew :composeApp:testDebugUnitTest :composeApp:assembleDebug --console=plain
```

Esperado: 117 tests, 0 fallos; `BUILD SUCCESSFUL`.

- [ ] **Paso 9: Commit**

```bash
git add composeApp/src/androidMain
git commit -m "refactor(android): desacoplar alertas y anuncios de MainActivity, R y BuildConfig" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Tarea 5: Separar los módulos `:androidApp` y `:shared` (atómica)

Esta tarea es un único commit: en cuanto el módulo compartido deja de ser una aplicación hay que cambiar de plugin y mover la aplicación a la vez.

**Ficheros:** ver «Mapa de ficheros».

- [ ] **Paso 1: Renombrar el módulo y mover lo de la aplicación**

```bash
git mv composeApp shared
mkdir -p androidApp/src/main/kotlin/com/example/gasolineras/widget
git mv shared/src/androidMain/kotlin/com/example/gasolineras/MainActivity.kt androidApp/src/main/kotlin/com/example/gasolineras/MainActivity.kt
git mv shared/src/androidMain/kotlin/com/example/gasolineras/GasolinerasApplication.kt androidApp/src/main/kotlin/com/example/gasolineras/GasolinerasApplication.kt
git mv shared/src/androidMain/kotlin/com/example/gasolineras/widget/GasolinerasWidget.kt androidApp/src/main/kotlin/com/example/gasolineras/widget/GasolinerasWidget.kt
git mv shared/src/androidMain/res androidApp/src/main/res
git mv shared/src/androidMain/AndroidManifest.xml androidApp/src/main/AndroidManifest.xml
```

- [ ] **Paso 2: `settings.gradle.kts`**

Sustituir la última línea `include(":composeApp")` por:

```kotlin
include(":androidApp")
include(":shared")
```

- [ ] **Paso 3: Plugin de librería en el catálogo y en la raíz**

En `gradle/libs.versions.toml`, sección `[plugins]`, añadir:

```toml
androidLibrary = { id = "com.android.kotlin.multiplatform.library", version.ref = "agp" }
```

En `build.gradle.kts` (raíz), añadir dentro de `plugins { ... }`:

```kotlin
    alias(libs.plugins.androidLibrary) apply false
```

- [ ] **Paso 4: `gradle.properties`**

Eliminar las líneas (con su comentario):

```properties
# AGP 9 + KMP en el mismo modulo: se mantiene el modelo antiguo hasta separar el modulo Android.
android.builtInKotlin=false
android.newDsl=false
```

y añadir `kotlin.native.ignoreDisabledTargets=true`. Si en la Tarea 1 se sustituyó `android.newDsl=false` por `android.newDsl.optOut=:composeApp`, eliminar también esa línea.

- [ ] **Paso 5: Reescribir `shared/build.gradle.kts`**

```kotlin
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        // Must differ from the app namespace (com.example.gasolineras).
        namespace = "com.example.gasolineras.shared"
        compileSdk = 37
        minSdk = 24

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    compilerOptions {
        optIn.add("androidx.compose.material3.ExperimentalMaterial3Api")
        optIn.add("androidx.compose.material3.ExperimentalMaterial3ExpressiveApi")
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.ui.tooling.preview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.play.services.location)
            implementation(libs.osmdroid.android)
            implementation(libs.play.services.ads)
            implementation(libs.user.messaging.platform)
            implementation(libs.androidx.work.runtime)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.material.icons.core)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.materialkolor)
            implementation(libs.haze)
            implementation(libs.haze.blur)
            implementation(libs.haze.blur.materials)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.androidx.navigation.compose)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.serialization.protobuf)
            implementation(libs.kotlinx.io.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.ktor.client.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
    }
}

// Recursos de CMP (logos de marca): Res en un paquete propio y estable.
compose.resources {
    packageOfResClass = "com.example.gasolineras.resources"
    publicResClass = false
}

dependencies {
    androidRuntimeClasspath(libs.compose.ui.tooling)
}
```

(Los comentarios en español de este fichero se conservan como están; la Fase 5 traduce los comentarios.)

- [ ] **Paso 6: Crear `androidApp/build.gradle.kts`**

```kotlin
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

// AdMob: IDs reales en admob.properties (fuera de git, como keystore.properties), solo en release.
// Debug y cualquier build sin ese fichero usan los IDs de prueba de Google: anuncios de ejemplo que
// se pueden pulsar sin riesgo (pulsar anuncios reales propios puede hacer que bloqueen la cuenta).
val admob = rootProject.file("admob.properties").takeIf { it.exists() }?.let { fichero ->
    Properties().apply { fichero.inputStream().use { load(it) } }
}

// Firma de release desde keystore.properties (fuera de git). Sin ese fichero, el release sale sin
// firmar, asi que el proyecto sigue compilando en cualquier maquina.
val firma = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { fichero ->
    Properties().apply { fichero.inputStream().use { load(it) } }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

dependencies {
    implementation(projects.shared)

    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.runtime)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.glance.appwidget)
    implementation(libs.glance.material3)

    debugImplementation(libs.compose.ui.tooling)
}

android {
    namespace = "com.example.gasolineras"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.example.gasolineras"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        manifestPlaceholders["admobAppId"] =
            admob?.getProperty("appId") ?: "ca-app-pub-3940256099942544~3347511713"
        buildConfigField("String", "ADMOB_BANNER", "\"ca-app-pub-3940256099942544/9214589741\"")
        buildConfigField("String", "ADMOB_NATIVO", "\"ca-app-pub-3940256099942544/2247696110\"")
    }
    buildFeatures {
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        if (firma != null) {
            create("release") {
                storeFile = rootProject.file(firma.getProperty("storeFile"))
                storePassword = firma.getProperty("storePassword")
                keyAlias = firma.getProperty("keyAlias")
                keyPassword = firma.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            if (firma != null) signingConfig = signingConfigs.getByName("release")
            if (admob != null) {
                buildConfigField("String", "ADMOB_BANNER", "\"${admob.getProperty("banner")}\"")
                buildConfigField("String", "ADMOB_NATIVO", "\"${admob.getProperty("nativo")}\"")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
```

- [ ] **Paso 7: Compilar la aplicación y corregir visibilidades**

```bash
./gradlew :androidApp:assembleDebug --console=plain
```

Esperado: `BUILD SUCCESSFUL`. Posibles errores y su arreglo:
- *«Unresolved reference»* de un símbolo de `:shared` (por ejemplo `GasolinerasUiState`, `formatearDecimal`, `formatearDistancia`, `App`): son públicos hoy; si alguno resultara `internal`, hacerlo público (es la API que `:androidApp` consume).
- *«Cannot access class ... Check your module classpath»*: añadir a `androidApp` la dependencia que falte con la misma entrada del catálogo que usaba `:composeApp` (p. ej. `libs.compose.foundation`).
- Manifiesto: `Theme.Gasolineras`, `@mipmap/ic_launcher*` y `@xml/*` ahora son recursos de `:androidApp`; el `R` de `com.example.gasolineras` los incluye.

- [ ] **Paso 8: Commit**

```bash
git add -A settings.gradle.kts build.gradle.kts gradle.properties gradle/libs.versions.toml shared androidApp
git commit -m "build: separar :androidApp y :shared (plugin de libreria de AGP 9)" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

(`git add -A` limitado a esas rutas para no incluir ficheros ajenos; comprobar con `git status` que no se cuela ninguno de `local.properties`, `admob.properties` o `keystore.properties`.)

---

### Tarea 6: Verificación de la fase

- [ ] **Paso 1: Tests**

```bash
./gradlew :shared:tasks --all --console=plain | grep -i "test"
./gradlew :shared:testAndroidHostTest --console=plain
```

Esperado: existe `testAndroidHostTest` y termina con `BUILD SUCCESSFUL`. Contar los tests:

```bash
python - <<'EOF'
import glob, re
t = f = e = 0
for p in glob.glob('shared/build/test-results/testAndroidHostTest/*.xml'):
    m = re.search(r'tests="(\d+)" skipped="\d+" failures="(\d+)" errors="(\d+)"', open(p, encoding='utf8').read(600))
    if m: t += int(m[1]); f += int(m[2]); e += int(m[3])
print("tests", t, "failures", f, "errors", e)
EOF
```

Esperado: `tests 117 failures 0 errors 0`. Si el nombre de la tarea o el directorio de resultados difieren, localizar el real con el primer comando y actualizar `AGENTS.md` (Tarea 7).

- [ ] **Paso 2: Build de Android**

```bash
./gradlew :androidApp:assembleDebug --console=plain
```

Esperado: `BUILD SUCCESSFUL`; el APK está en `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

- [ ] **Paso 3: Puerta de iOS sin regresiones**

```bash
./gradlew :shared:compileKotlinIosSimulatorArm64 --console=plain
```

Esperado: `BUILD FAILED` con **solo** los mismos 5 errores de antes (los arregla la Fase 2). Cualquier error adicional es una regresión de esta fase: corregirla.

- [ ] **Paso 4: Prueba manual en el emulador**

```bash
"$LOCALAPPDATA/Android/Sdk/emulator/emulator.exe" -list-avds
```

Arrancar el AVD `Pixel_9a` (o el que figure) y, con él en marcha:

```bash
ADB="$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
"$ADB" devices
"$ADB" install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
"$ADB" shell am start -n com.example.gasolineras/.MainActivity
"$ADB" shell am start -a com.example.gasolineras.MAS_BARATA -n com.example.gasolineras/.MainActivity
"$ADB" shell am start -a com.example.gasolineras.FAVORITAS -n com.example.gasolineras/.MainActivity
"$ADB" exec-out screencap -p > scratch-fase1.png
```

Comprobar a mano y anotar el resultado de cada punto: la lista carga y se ordena; la acción `MAS_BARATA` ordena por precio; la acción `FAVORITAS` abre favoritas; el mapa carga; el widget se puede añadir y muestra la más barata; un banner de prueba de AdMob aparece (IDs de prueba); modo claro/oscuro y rotación sin fallos.
Para la notificación: marcar una favorita con umbral por encima del precio actual, localizar el trabajo con `"$ADB" shell dumpsys jobscheduler | grep -i gasolineras` y lanzarlo con `"$ADB" shell cmd jobscheduler run -f com.example.gasolineras <jobId>`; esperado: notificación con el icono monocromo que, al tocarla, abre favoritas.

- [ ] **Paso 5: Guardar la evidencia**

Anotar en `docs/refactor/07-verificacion-fase1.md` (crear) el resultado de los pasos 1 a 4, con el número de tests, las tareas ejecutadas y los puntos manuales comprobados.

---

### Tarea 7: Documentación y memoria

**Ficheros:** `AGENTS.md`, `README.md`, `docs/plans/2026-10-19-refactor-arquitectura.md`.

- [ ] **Paso 1: `AGENTS.md`**: en §2 «Compilar y verificar», dejar solo la columna del destino (`:shared`, `:androidApp`) con el nombre real de la tarea de tests confirmado en la Tarea 6, quitar «Hoy», y en la nota de estructura cambiar «hoy un solo módulo `:composeApp`» por «`:androidApp` + `:shared` desde la Fase 1».
- [ ] **Paso 2: `README.md`**: corregir las secciones «Estructura» (módulos nuevos), «Android» (ejecutar la configuración `androidApp`) y «Requisitos de build» (AGP 9.4.1, Gradle 9.8.1, JDK 17), y eliminar el párrafo que dice que `android.builtInKotlin=false`/`android.newDsl=false` mantienen el modelo de un módulo.
- [ ] **Paso 3: Plan maestro**: marcar la Fase 1 como completada.
- [ ] **Paso 4: Memoria**

```bash
mobiai brain save decision --title "Fase 1 completada: modulos :androidApp y :shared" --platform kmp --area build --status active --body "<resumen real: versiones, tarea de tests, numero de tests, resultado de la prueba manual>"
```

- [ ] **Paso 5: Commit**

```bash
git add AGENTS.md README.md docs .mobiai/brain
git commit -m "docs: Fase 1 completada, modulos :androidApp y :shared" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

## Autorrevisión

- **Cobertura:** versiones objetivo de la fase (Tareas 1–3), desacoplo de `MainActivity`/`R`/`BuildConfig` (Tarea 4), separación de módulos y retirada de los *flags* (Tarea 5), verificación con tests, build, iOS y emulador (Tarea 6), documentación y memoria (Tarea 7).
- **Consistencia de nombres:** `AndroidAppConfig`, `AdsConfig(bannerUnitId, nativeUnitId)`, `NotificationConfig(smallIconRes)` y `AppIntentActions.CHEAPEST/FAVORITES` se usan igual en las Tareas 4 y 5.
- **Riesgos de la fase y qué hacer:** (1) AGP 9.4.1 rechaza algún *flag* antiguo → salida `android.newDsl.optOut` (Tarea 1); (2) símbolos internos que la app necesita → hacerlos públicos (Tarea 5, paso 7); (3) nombre real de la tarea de tests distinto del esperado → se localiza y se documenta (Tarea 6); (4) la serialización 1.12.0-RC cambia el tipo de las excepciones → se ajustan los tests afectados (Tarea 2).
- **Fuera de alcance:** arreglar los errores de iOS (Fase 2), Koin y la eliminación de `AndroidAppConfig` (Fase 6), traducción de comentarios y renombrados (Fase 5).
