# GasolinerasKMP

App Kotlin Multiplatform (Android + iOS) con Compose Multiplatform y arquitectura MVVM que lista las
gasolineras de Espana con los datos del Ministerio (API REST de Precios de Carburantes, EstacionesTerrestres).

## Funciones

- **Ubicacion:** al abrir la app pide permiso y localiza al usuario. Si lo deniega, la app sigue
  funcionando ordenando por precio en toda Espana.
- **Orden:** mas barata, mas cercana o equilibrada (precio + coste del desvio; supone deposito de 50 L y
  6 L/100 km, ida y vuelta).
- **Filtros:** combustible (23 tipos), radio (5/10/25/50 km/todas), precio maximo, solo 24 h, marca y
  busqueda por texto (municipio, provincia, rotulo, direccion o C.P.). Con texto escrito el radio no se aplica.
- **Detalle:** al pulsar una gasolinera se abre una pantalla con mapa del punto exacto, direccion, horario,
  distancia, todos los precios, comparacion con la media provincial y boton "Como llegar".

- **Arranque rapido:** el ultimo listado se guarda en el movil (ProtoBuf, ~2 MB) y se muestra al
  instante; si tiene mas de 30 min se refresca en segundo plano. Solo la primera apertura espera a la red.
- **Diseno:** Material 3 Expressive con colores generados en HCT (MaterialKolor, semilla verde petroleo),
  modo claro/oscuro y superficies "glass" (Haze) en la barra de busqueda y la barra de orden.

- **Carga progresiva:** la lista muestra 20 gasolineras y carga otras 20 al acercarte al final. Se reinicia
  al cambiar filtros, orden o ubicacion. Es paginacion de visualizacion: el servicio del Ministerio devuelve
  todos los datos de una vez.

## Estructura (MVVM)

```
shared/src/commonMain/kotlin/com/example/gasolineras/
├── App.kt                         # NavHost (lista -> detalle) + DI manual + ViewModel compartido
├── data/
│   ├── local/                     # CacheEstaciones + CacheCodec (ProtoBuf)
│   ├── remote/                    # Ktor: GasolineraApi, DTOs, factoria del HttpClient
│   └── repository/                # GasolineraRepository (DTO -> modelo de dominio)
├── domain/
│   ├── model/                     # Gasolinera, Combustible
│   └── util/                      # Geo (Haversine), Marcas
├── platform/Plataforma.kt         # expect: ubicacion, mapa, abrir app de mapas
└── ui/
    ├── list/                      # GasolinerasViewModel (StateFlow), pantalla, hoja de filtros, Filtros.kt
    ├── detail/                    # DetalleScreen
    └── format/                    # formato de precios y distancias
shared/src/androidMain/             # actual: FusedLocation (Play Services), mapa osmdroid con teselas del IGN
androidApp/                         # aplicacion Android: MainActivity, manifiesto, recursos, widget
shared/src/iosMain/                 # actual: CoreLocation, MapKit
```

## Android
1. Android Studio -> Open -> carpeta del proyecto (la que contiene `settings.gradle.kts`).
2. Ejecuta la configuracion `androidApp`.
3. **Emulador:** usa una imagen "Google APIs" o "Google Play" y fija la ubicacion en Espana
   (`...` > Location > busca una ciudad > Set location). La ubicacion por defecto es California.

El mapa usa el mapa base del IGN (WMTS, datos abiertos CC BY 4.0, sin clave; solo cubre Espana).
El servidor publico de OpenStreetMap bloquea (403) a las apps que no cumplen su politica de uso, y CARTO
ya exige clave.

Requisitos de build: JDK 17, AGP 9.4.1 / Gradle 9.8.1 (wrapper incluido), compileSdk 37.
Los modulos son `:androidApp` (aplicacion) y `:shared` (libreria KMP con `com.android.kotlin.multiplatform.library`).

## iOS
El proyecto Xcode esta en `iosApp/iosApp.xcodeproj`; su fase de script "Compile Kotlin Framework" ejecuta
`./gradlew :shared:embedAndSignAppleFrameworkForXcode` y enlaza el framework `Shared`. Version minima de iOS: 16.

- **En Windows** se comprueba que el codigo de iOS compila con `./gradlew :shared:compileKotlinIosSimulatorArm64`
  (enlazar y ejecutar necesitan un Mac).
- **Sin Mac:** el workflow manual `.github/workflows/ios.yml` (GitHub Actions > "iOS build" > Run workflow)
  compila en un runner de macOS sin firmar y sube `Gasolineras.ipa` como artefacto. Se instala en el iPhone con
  Sideloadly, que lo firma con un Apple ID personal. Los minutos de macOS cuestan mucho mas que los de Linux en
  repositorios privados: se lanza solo a mano.
- **Con Mac:** abre `iosApp/iosApp.xcodeproj` en Xcode, pon tu `TEAM_ID` en `iosApp/Configuration/Config.xcconfig`
  y ejecuta.

La clave `NSLocationWhenInUseUsageDescription` ya esta en `iosApp/iosApp/Info.plist`.
El codigo de plataforma de iOS (ubicacion y mapa) esta sin probar en un dispositivo; el mapa de iOS es una version
basica (sin colores por precio, ruta ni toque en un punto).

## Notas
- La respuesta del servicio pesa ~12 MB sin comprimir (el servidor no admite gzip); la primera carga puede
  tardar unos segundos. Las siguientes salen de la cache.
- Los precios llegan con coma decimal y vacios si la estacion no vende ese combustible; se normalizan en el repositorio.
- Versiones en `gradle/libs.versions.toml`; si Android Studio sugiere actualizar, puedes subirlas.
- El codigo fuente esta en UTF-8 con los caracteres reales (la regla antigua de ASCII con escapes \uXXXX esta derogada; ver `AGENTS.md`). Los escapes que aun quedan en caracteres imprimibles se sustituyen al tocar cada fichero.
