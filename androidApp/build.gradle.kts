import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

// AdMob: real IDs in admob.properties (outside git, like keystore.properties), release only.
// Debug always uses Google's test IDs (sample ads that can be tapped safely; tapping your own real
// ads can get the account blocked). The release build fails without valid real IDs.
val admob = rootProject.file("admob.properties").takeIf { it.exists() }?.let { file ->
    Properties().apply { file.inputStream().use { load(it) } }
}

// Release signing from keystore.properties (outside git). Without that file the release comes out
// unsigned, so the project still builds on any machine.
val signing = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { file ->
    Properties().apply { file.inputStream().use { load(it) } }
}

fun admobValue(key: String): String = admob?.getProperty(key)?.trim().orEmpty()

// Computed at configuration time as a plain String? so the task below captures nothing else
// (the configuration cache cannot serialize the script's Properties).
val releaseAdsError: String? = run {
    val keys = listOf("appId", "banner", "nativo")
    val values = keys.map { admobValue(it) }
    val invalid = values.any {
        it.isBlank() || !it.startsWith("ca-app-pub-") || it.contains("3940256099942544")
    }
    if (invalid) "El release necesita admob.properties con appId, banner y nativo (ver README)" else null
}

val disableDebugAds: Boolean = providers.gradleProperty("disableAds")
    .map { it.equals("true", ignoreCase = true) }
    .getOrElse(false)

val checkReleaseAdmob = tasks.register("checkReleaseAdmob") {
    group = "verification"
    description = "Fails if admob.properties lacks real AdMob IDs (release builds only)."
    val error = releaseAdsError
    doLast { if (error != null) throw GradleException(error) }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(checkReleaseAdmob) }

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
        // The build emits no warnings: a new one fails it.
        allWarningsAsErrors.set(true)
    }
}

dependencies {
    implementation(projects.shared)

    implementation(libs.androidx.activity.compose)
    implementation(libs.koin.android)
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
        if (signing != null) {
            create("release") {
                storeFile = rootProject.file(signing.getProperty("storeFile"))
                storePassword = signing.getProperty("storePassword")
                keyAlias = signing.getProperty("keyAlias")
                keyPassword = signing.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            if (signing != null) signingConfig = signingConfigs.getByName("release")
            manifestPlaceholders["admobAppId"] = admobValue("appId")
            manifestPlaceholders["adsBannerUnit"] = admobValue("banner")
            manifestPlaceholders["adsNativeUnit"] = admobValue("nativo")
            manifestPlaceholders["adsTestDevice"] = ""
            manifestPlaceholders["adsForceEea"] = "false"
        }
        getByName("debug") {
            // Google's test IDs, always: a real App ID must never reach a debug build.
            manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
            manifestPlaceholders["adsBannerUnit"] =
                if (disableDebugAds) "" else "ca-app-pub-3940256099942544/9214589741"
            manifestPlaceholders["adsNativeUnit"] =
                if (disableDebugAds) "" else "ca-app-pub-3940256099942544/2247696110"
            // Consent testing tools (debug only), optional in admob.properties.
            manifestPlaceholders["adsTestDevice"] = admobValue("testDevice")
            manifestPlaceholders["adsForceEea"] = admobValue("forceEea").ifBlank { "false" }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
