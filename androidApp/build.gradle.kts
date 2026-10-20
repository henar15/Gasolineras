import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

// AdMob: real IDs in admob.properties (outside git, like keystore.properties), release only.
// Debug and any build without that file use Google's test IDs: sample ads that can be tapped safely
// (tapping your own real ads can get the account blocked).
val admob = rootProject.file("admob.properties").takeIf { it.exists() }?.let { file ->
    Properties().apply { file.inputStream().use { load(it) } }
}

// Release signing from keystore.properties (outside git). Without that file the release comes out
// unsigned, so the project still builds on any machine.
val signing = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { file ->
    Properties().apply { file.inputStream().use { load(it) } }
}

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
