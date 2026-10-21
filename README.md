# GasolinerasKMP

App Kotlin Multiplatform (Android + iOS) con Compose Multiplatform que lista las gasolineras de España con los
datos del Ministerio para la Transición Ecológica (API REST de Precios de Carburantes, EstacionesTerrestres). La web
no está implementada: el código está preparado para ella (contratos por interfaz, sin dependencias de plataforma en
`commonMain`).

> Las reglas de arquitectura, de código y de trabajo están en [`AGENTS.md`](AGENTS.md). Las decisiones y la
> verificación de cada fase del refactor, en [`docs/refactor/`](docs/refactor/).

## Funciones

- **Mapa y lista** de gasolineras cercanas, con ubicación, búsqueda por texto, orden (mejor, barata, cerca), radio,
  precio máximo, solo 24 h y marca. Sin permiso de ubicación se ordena por precio en toda España.
- **Ficha** de cada gasolinera: mapa del punto, horario, comparación con la media provincial, evolución de 30 días,
  mejor día de la semana y «Cómo llegar».
- **Perfiles de coche** (depósito, consumo, GLP, qué busca Explorar al abrir), **registro de repostajes** con consumo
  real y gasto mensual, y **comparativa GLP**.
- **Gasolineras en mi ruta** (OSRM) con el desvío y los tramos sin gasolineras según la autonomía del coche.
- **Favoritas** con aviso de bajada de precio (Android: WorkManager) y widget.
- Tema claro/oscuro/alto contraste (Material 3 Expressive), arranque rápido con el último listado en caché.

## Estructura

```
shared/src/
  commonMain/kotlin/com/example/gasolineras/
    App.kt                                # tema, ajustes y raíz de navegación
    core/{data,database,di,domain,error,navigation,network,platform,settings,theme,ui,utils}/
    features/{explore,stationdetail,favorites,garage,lpg,route,settings}/{data,domain,ui}/
  androidMain/  iosMain/                  # implementaciones de plataforma (ubicación, mapa, alertas, anuncios)
  commonTest/   androidHostTest/          # tests de todas las plataformas / solo JVM (Room, arquitectura, Koin)
androidApp/                               # entrada Android: MainActivity, manifiesto, widget
iosApp/                                   # entrada iOS: SwiftUI + iosApp.xcodeproj
docs/                                     # designs/, plans/, refactor/
```

Capas por funcionalidad (vertical slice): `domain` (Kotlin puro, motores y contratos de repositorio), `data`
(repositorios sobre Room, DataStore, Ktor y ficheros de caché) y `ui` (ViewModel con `onEvent` y un único `uiState`,
pantalla con estado y contenido sin estado). `ArchitectureTest` hace cumplir las reglas leyendo los `import`.

Pila: Kotlin 2.4, AGP 9 (`com.android.kotlin.multiplatform.library`), Compose Multiplatform 1.12, Koin (con
validación del grafo en compilación), Ktor, **Room 3** (datos del usuario), **DataStore** (ajustes), **Navigation 3**,
kotlinx-serialization / coroutines / datetime / io y Kermit. Las versiones están solo en
`gradle/libs.versions.toml`.

## Compilar y verificar

| Qué | Comando |
|---|---|
| Tests (JVM, incluye Room con SQLite de escritorio) | `./gradlew :shared:testAndroidHostTest` |
| Análisis estático (solo hallazgos nuevos) | `./gradlew :shared:detekt` |
| APK debug | `./gradlew :androidApp:assembleDebug` |
| Puerta de iOS (Windows/Linux) | `./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:compileKotlinIosArm64 :shared:compileIosMainKotlinMetadata :shared:compileTestKotlinIosSimulatorArm64` |

Requisitos: JDK 17, Gradle 9.8.1 (wrapper incluido), `compileSdk` 37. Las advertencias del compilador rompen el
build (`allWarningsAsErrors`).

## Android

1. Android Studio → Open → carpeta del proyecto (la que contiene `settings.gradle.kts`).
2. Ejecuta la configuración `androidApp`.
3. **Emulador:** usa una imagen «Google APIs» o «Google Play» y fija la ubicación en España
   (`...` → Location → busca una ciudad → Set location). La ubicación por defecto es California.

El mapa usa el mapa base del IGN (WMTS, datos abiertos CC BY 4.0, sin clave; solo cubre España). El servidor público
de OpenStreetMap bloquea (403) a las apps que no cumplen su política de uso, y CARTO ya exige clave.

Los datos del usuario (coches, favoritas, repostajes) están en una base Room (`gasolineras.db`). **Mientras no haya
release** el esquema se recrea al cambiar de versión (`fallbackToDestructiveMigration`); antes de publicar hay que
quitarlo y escribir migraciones (ver `AGENTS.md` §11).

## iOS

El proyecto Xcode está en `iosApp/iosApp.xcodeproj`; su fase de script «Compile Kotlin Framework» ejecuta
`./gradlew :shared:embedAndSignAppleFrameworkForXcode` y enlaza el framework `Shared`. Versión mínima de iOS: 16.

- **Sin Mac:** el workflow manual `.github/workflows/ios.yml` (GitHub Actions → «iOS build» → Run workflow) compila en
  un runner de macOS sin firmar y sube `Gasolineras.ipa` como artefacto. Se instala en el iPhone con Sideloadly, que
  lo firma con un Apple ID personal. Los minutos de macOS cuestan mucho más que los de Linux en repositorios
  privados: se lanza solo a mano.
- **Con Mac:** abre `iosApp/iosApp.xcodeproj` en Xcode, pon tu `TEAM_ID` en `iosApp/Configuration/Config.xcconfig` y
  ejecuta.

El código de iOS (ubicación, mapa básico con MapKit, Room, navegación) **compila pero no se ha probado en un
dispositivo**. Faltan por hacer en iOS las alertas de precio y los anuncios.

## Notas

- La respuesta del servicio pesa ~12 MB sin comprimir (el servidor no admite gzip): la primera carga puede tardar
  unos segundos; las siguientes salen de la caché de precios (ficheros descartables, con TTL de 30 min).
- Los precios llegan con coma decimal y vacíos si la estación no vende ese combustible; se normalizan en el
  repositorio.
- Los textos de usuario están en `shared/src/commonMain/composeResources/values/strings.xml` (español). Un test
  impide literales nuevos en la interfaz.
- Todo el código está en UTF-8 con los caracteres reales.
