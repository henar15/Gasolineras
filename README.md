<p align="center">
  <img src="docs/images/readme/hero.webp" width="100%"
       alt="Cartel de precios con Gasolina 95 E5 a 1,639 €/L junto a tres pantallas de la app: mapa con lista, ficha de una gasolinera y el mapa en tema oscuro">
</p>

# Gasolineras

Encuentra la gasolinera más barata cerca de ti o en tu ruta, con los precios oficiales que publica el Ministerio para
la Transición Ecológica para toda España. Una sola base de código en Kotlin Multiplatform y Compose Multiplatform para
Android e iOS, con la web prevista desde la arquitectura.

## La app

<table>
  <tr>
    <td width="33%"><img src="docs/images/readme/01-explorar.webp" alt="Mapa de Madrid con las gasolineras coloreadas por precio y la lista ordenada por mejor opción"></td>
    <td width="33%"><img src="docs/images/readme/02-ficha.webp" alt="Ficha de una gasolinera con el precio destacado, la diferencia con la media provincial y todos sus precios"></td>
    <td width="33%"><img src="docs/images/readme/03-historico.webp" alt="Gráfica de los últimos 30 días y barras del día de la semana más barato"></td>
  </tr>
  <tr>
    <td valign="top"><b>Explorar.</b> Mapa y lista a la vez, coloreados por precio. Ordena por mejor opción, más barata
      o más cerca, y cada fila dice cuánto ahorras y cuánto cuesta llenar tu depósito.</td>
    <td valign="top"><b>Ficha.</b> Horario, distancia, lado de la carretera y cuánto se aleja de la media de la
      provincia.</td>
    <td valign="top"><b>Histórico.</b> Evolución de los últimos 30 días y el día de la semana en que suele estar más
      barata.</td>
  </tr>
  <tr>
    <td><img src="docs/images/readme/04-ruta.webp" alt="Ruta de Madrid a Valencia con 151 gasolineras en el camino y el tramo más largo sin ninguna"></td>
    <td><img src="docs/images/readme/05-mi-coche.webp" alt="Perfil del coche con depósito, consumo y autonomía estimada"></td>
    <td><img src="docs/images/readme/06-oscuro.webp" alt="Explorar en tema oscuro"></td>
  </tr>
  <tr>
    <td valign="top"><b>En mi ruta.</b> Las gasolineras a lo largo del camino, la más barata con su punto kilométrico y
      los tramos sin ninguna comparados con tu autonomía.</td>
    <td valign="top"><b>Mi coche.</b> Perfiles con depósito, consumo y combustible; el perfil activo decide qué busca
      Explorar al abrir. Registro de repostajes con consumo real y gasto mensual.</td>
    <td valign="top"><b>Tema oscuro</b> y de alto contraste, con Material 3 Expressive.</td>
  </tr>
</table>

<p align="center">
  <img src="docs/images/readme/07-dos-paneles.webp" width="100%"
       alt="En horizontal, la lista de gasolineras a la izquierda y la ficha de la seleccionada a la derecha">
</p>

En tableta, plegable u horizontal, la lista y la ficha conviven en **dos paneles**.

Además: **favoritas** con aviso de bajada de precio, comparativa de **¿me conviene el GLP?** según tus kilómetros y
consumos, **widget** de Android con la más barata cerca y arranque inmediato con el último listado guardado. Sin
permiso de ubicación, la app ordena por precio en toda España.

<sub>Capturas del emulador de Android 16 con la ubicación simulada en la Puerta del Sol (Madrid) y precios reales del
21 de octubre de 2026.</sub>

## Cómo está hecha

```
[ UI ]     Compose: pantalla con estado + contenido sin estado; ViewModel con onEvent y un único uiState
   │
   ▼
[ Domain ] Kotlin puro: modelos, contratos de repositorio y motores (orden, filtros, coste real, ruta)
   ▲
[ Data ]   Repositorios sobre Room 3, DataStore, Ktor y una caché de precios en ficheros
```

Cada funcionalidad es una porción vertical con sus tres capas, y lo común vive en `core/`:

```
shared/src/
  commonMain/kotlin/com/example/gasolineras/
    App.kt                                # tema, ajustes y raíz de navegación
    core/{data,database,di,domain,error,navigation,network,platform,settings,theme,ui,utils}/
    features/{explore,stationdetail,favorites,garage,lpg,route,settings}/{data,domain,ui}/
  androidMain/  iosMain/                  # ubicación, mapa, alertas y anuncios de cada plataforma
  commonTest/   androidHostTest/          # tests de todas las plataformas / solo JVM (Room, arquitectura, Koin)
androidApp/                               # entrada Android: MainActivity, manifiesto, widget
iosApp/                                   # entrada iOS: SwiftUI + iosApp.xcodeproj
```

Las reglas no dependen de la buena voluntad: `ArchitectureTest` lee los `import` y falla si una capa invade otra, si
aparece texto de interfaz fuera de los recursos o si se traga una cancelación; Koin valida el grafo de dependencias al
compilar; detekt y `allWarningsAsErrors` cierran el resto.

**Pila:** Kotlin 2.4, AGP 9 (`com.android.kotlin.multiplatform.library`), Compose Multiplatform 1.12 con Material 3
Expressive, Navigation 3, Koin, Ktor, Room 3 (datos del usuario), DataStore (ajustes), kotlinx-serialization /
coroutines / datetime / io y Kermit. Las versiones están solo en `gradle/libs.versions.toml`.

Las reglas completas de arquitectura, código y trabajo están en [`AGENTS.md`](AGENTS.md); las decisiones y la
verificación de cada fase del refactor, en [`docs/refactor/`](docs/refactor/).

## Compilar y verificar

| Qué | Comando |
|---|---|
| Tests (JVM, incluye Room con SQLite de escritorio) | `./gradlew :shared:testAndroidHostTest` |
| Análisis estático (solo hallazgos nuevos) | `./gradlew :shared:detekt` |
| APK debug | `./gradlew :androidApp:assembleDebug` |
| Puerta de iOS (Windows/Linux) | `./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:compileKotlinIosArm64 :shared:compileIosMainKotlinMetadata :shared:compileTestKotlinIosSimulatorArm64` |

Requisitos: JDK 17, Gradle 9.8.1 (wrapper incluido) y `compileSdk` 37. Las advertencias del compilador rompen el build.

### Android

1. Android Studio → Open → la carpeta que contiene `settings.gradle.kts`.
2. Ejecuta la configuración `androidApp`.
3. En el emulador, usa una imagen «Google APIs» o «Google Play» y fija la ubicación en España (`...` → Location →
   busca una ciudad → Set location); la ubicación por defecto es California.

Los datos del usuario (coches, favoritas, repostajes) viven en una base Room (`gasolineras.db`). Mientras no haya
release, el esquema se recrea al cambiar de versión (`fallbackToDestructiveMigration`); antes de publicar se quitará y
se escribirán migraciones (`AGENTS.md` §11).

### Anuncios (AdMob) en Android

Las claves reales van en `admob.properties` en la raíz del proyecto (fuera de git, como `keystore.properties`):

| Clave | Obligatoria | Uso |
|---|---|---|
| `appId` | en release | App ID de AdMob (`ca-app-pub-…~…`) |
| `banner` | en release | unidad del banner (`ca-app-pub-…/…`) |
| `nativo` | en release | unidad del anuncio nativo (`ca-app-pub-…/…`) |
| `testDevice` | no (solo debug) | ID del dispositivo de prueba de consentimiento |
| `forceEea` | no (solo debug) | `true` para simular el EEE en el formulario de consentimiento |

El debug usa siempre los IDs de prueba de Google. **El release falla** («El release necesita admob.properties con
appId, banner y nativo») si falta el fichero o alguna clave, si está en blanco, si no empieza por `ca-app-pub-` o si es
un ID de prueba de Google.

### iOS

El proyecto Xcode está en `iosApp/iosApp.xcodeproj`; su fase «Compile Kotlin Framework» ejecuta
`./gradlew :shared:embedAndSignAppleFrameworkForXcode` y enlaza el framework `Shared`. Versión mínima: iOS 16.

- **Sin Mac:** el workflow manual `.github/workflows/ios.yml` (Actions → «iOS build» → Run workflow) compila en un
  runner de macOS sin firmar y sube `Gasolineras.ipa` como artefacto, que se instala con Sideloadly y un Apple ID
  personal. Se lanza solo a mano porque los minutos de macOS son caros en repositorios privados.
- **Con Mac:** abre `iosApp/iosApp.xcodeproj`, pon tu `TEAM_ID` en `iosApp/Configuration/Config.xcconfig` y ejecuta.

El código de iOS (ubicación, mapa básico con MapKit, Room, navegación) compila, pero aún no se ha probado en un
dispositivo. Faltan las alertas de precio y los anuncios.

## Datos y atribuciones

- **Precios:** API REST de Precios de Carburantes del Ministerio para la Transición Ecológica (`EstacionesTerrestres`).
  La respuesta pesa unos 12 MB y el servidor no admite gzip, así que la primera carga tarda unos segundos; las
  siguientes salen de una caché de 30 minutos. Los precios llegan con coma decimal y vacíos si la estación no vende ese
  combustible; el repositorio los normaliza.
- **Mapa base:** © IGN España, WMTS con datos abiertos CC BY 4.0, sin clave (solo cubre España). El servidor público
  de OpenStreetMap bloquea a las apps que no cumplen su política de uso, y CARTO exige clave.
- **Rutas:** OSRM con datos © OpenStreetMap.
- **Privacidad:** [`docs/sitio-publico/privacidad`](docs/sitio-publico/privacidad/index.html) (plantilla con huecos; la URL pública llegará con el dominio, R12a).

Los textos de la interfaz están en español en `shared/src/commonMain/composeResources/values/strings.xml`, y todo el
código está en UTF-8 con los caracteres reales.
