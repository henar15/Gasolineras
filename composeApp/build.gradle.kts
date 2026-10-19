import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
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
            implementation(libs.glance.appwidget)
            implementation(libs.glance.material3)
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

android {
    namespace = "com.example.gasolineras"
    compileSdk = 37

    // AdMob: IDs reales en admob.properties (fuera de git, como keystore.properties), solo en release.
    // Debug y cualquier build sin ese fichero usan los IDs de prueba de Google: anuncios de ejemplo que
    // se pueden pulsar sin riesgo (pulsar anuncios reales propios puede hacer que bloqueen la cuenta).
    val admob = rootProject.file("admob.properties").takeIf { it.exists() }?.let { fichero ->
        Properties().apply { fichero.inputStream().use { load(it) } }
    }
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
    // Firma de release desde keystore.properties (fuera de git). Sin ese fichero, el release sale sin
    // firmar como antes, asi que el proyecto sigue compilando en cualquier maquina.
    val firma = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { fichero ->
        Properties().apply { fichero.inputStream().use { load(it) } }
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

dependencies {
    debugImplementation(libs.compose.ui.tooling)
}
