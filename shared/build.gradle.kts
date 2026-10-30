import javax.inject.Inject
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.detekt)
    alias(libs.plugins.koinCompiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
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

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    compilerOptions {
        // The build emits no warnings: a new one (a deprecated API, an unused value...) fails it.
        allWarningsAsErrors.set(true)
        // Room generates `actual` classes for its database constructor.
        freeCompilerArgs.add("-Xexpect-actual-classes")
        optIn.add("kotlinx.coroutines.ExperimentalCoroutinesApi")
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
            implementation(libs.sqlite.bundled)
            implementation(libs.androidx.work.runtime)
            implementation(libs.koin.android)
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
            implementation(libs.androidx.lifecycle.viewmodel.navigation3)
            implementation(libs.navigation3.ui)
            implementation(libs.compose.adaptive.navigation3)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.serialization.protobuf)
            implementation(libs.kotlinx.io.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.ktor.client.core)
            implementation(libs.koin.core)
            implementation(libs.room.runtime)
            implementation(libs.datastore.core)
            implementation(libs.datastore.preferences.core)
            implementation(libs.kermit)
            implementation(libs.koin.compose.viewmodel)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
            implementation(libs.compose.ui.test)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.koin.test)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.sqlite.bundled)
        }
        wasmJsMain.dependencies {
            implementation(libs.ktor.client.js)
            implementation(libs.sqlite.web)
            // Local npm package with the SQLite worker that WebWorkerSQLiteDriver talks to (createWorker() in
            // Modules.wasmJs.kt points at "sqlite-web-worker/worker.js": the name must match package.json).
            implementation(npm("sqlite-web-worker", layout.projectDirectory.dir("sqlite-web-worker").asFile))
        }
    }
}

// CMP resources (brand logos): Res in its own stable package.
compose.resources {
    packageOfResClass = "com.example.gasolineras.resources"
    publicResClass = false
}

dependencies {
    androidRuntimeClasspath(libs.compose.ui.tooling)
}

// Static analysis (detekt 2.0 alpha + compose-rules). The baseline holds today's findings: only NEW ones fail.
detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    baseline = rootProject.file("config/detekt/baseline.xml")
    source.setFrom("src/commonMain/kotlin", "src/androidMain/kotlin", "src/iosMain/kotlin", "src/wasmJsMain/kotlin")
}

dependencies {
    detektPlugins("io.nlopez.compose.rules:detekt:0.6.8")
}

dependencies {
    add("kspAndroid", libs.room.compiler)
    add("kspIosArm64", libs.room.compiler)
    add("kspIosSimulatorArm64", libs.room.compiler)
    add("kspWasmJs", libs.room.compiler)
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

// Host tests run Room on the desktop JVM, but sqlite-bundled's Android artifact only ships Android natives.
// The desktop library comes from sqlite-bundled-jvm (same version) and is handed to the driver, so the tests run on
// Linux, macOS and Windows alike.
val sqliteHostNatives: Configuration = configurations.create("sqliteHostNatives") {
    isCanBeConsumed = false
    isTransitive = false
}
dependencies { sqliteHostNatives(libs.sqlite.bundled.jvm) }

val sqliteHostNative: Pair<String, String> = run {
    val os = System.getProperty("os.name").lowercase()
    val arm = System.getProperty("os.arch") in setOf("aarch64", "arm64")
    when {
        "windows" in os -> "windows_x64" to "sqliteJni.dll"
        "mac" in os -> "osx_arm64" to "libsqliteJni.dylib"
        arm -> "linux_arm64" to "libsqliteJni.so"
        else -> "linux_x64" to "libsqliteJni.so"
    }
}

abstract class Archives @Inject constructor(val operations: ArchiveOperations)

val extractSqliteHostNative = tasks.register<Sync>("extractSqliteHostNative") {
    val archiveOperations = objects.newInstance<Archives>().operations
    val nativePath = "natives/${sqliteHostNative.first}/${sqliteHostNative.second}"
    from(sqliteHostNatives.elements.map { jars -> jars.map { archiveOperations.zipTree(it.asFile) } }) {
        include(nativePath)
        eachFile { path = name }
        includeEmptyDirs = false
    }
    into(layout.buildDirectory.dir("sqlite-host-native"))
}

tasks.withType<Test>().configureEach {
    // The Compose UI tests (`*UiTest`, in commonTest) cannot run on the Android host (JVM): they run on the web target
    // (`wasmJsBrowserTest`) and on iOS. See `.claude/rules/tests.md`.
    filter { excludeTestsMatching("*UiTest") }
    val nativeDir = extractSqliteHostNative.map { it.destinationDir.absolutePath }
    val nativeName = sqliteHostNative.second
    inputs.files(extractSqliteHostNative)
    // ArchitectureTest reads these straight from disk: a change in them has to run it again.
    inputs.dir(rootProject.layout.projectDirectory.dir("androidApp/src/main/kotlin")).withPropertyName("androidAppSources")
    inputs.dir("src/commonMain/composeResources").withPropertyName("composeResources")
    inputs.dir(rootProject.layout.projectDirectory.dir("androidApp/src/main/res")).withPropertyName("androidAppRes")
    jvmArgumentProviders.add(
        CommandLineArgumentProvider {
            listOf(
                "-Dandroidx.sqlite.driver.bundled.path=${nativeDir.get()}",
                "-Dandroidx.sqlite.driver.bundled.name=$nativeName"
            )
        }
    )
}

koinCompiler {
    // The plugin has only verified Kotlin up to 2.4.20 and warns on 2.4.21 (it works: the Fase 3 spike and the
    // build prove it). Reported as info so that warnings stay at zero and can be errors.
    versionCheckSeverity.set("info")
}

// The metadata compilation (shared iOS code) warns that some libraries come twice (the AndroidX and the JetBrains
// builds of savedstate, collection...). They come from the dependencies, not from this code, and every other
// compilation (Android, iOS arm64 and simulator, tests) does fail on warnings.
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask<*>>().matching {
    it.name.endsWith("KotlinMetadata")
}.configureEach {
    compilerOptions.allWarningsAsErrors.set(false)
}
