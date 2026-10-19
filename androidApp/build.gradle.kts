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
