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

- **Carga progresiva:** la lista muestra 20 gasolineras y carga otras 20 al acercarte al final. Se reinicia
  al cambiar filtros, orden o ubicacion. Es paginacion de visualizacion: el servicio del Ministerio devuelve
  todos los datos de una vez.

## Estructura (MVVM)

```
composeApp/src/commonMain/kotlin/com/example/gasolineras/
├── App.kt                         # NavHost (lista -> detalle) + DI manual + ViewModel compartido
├── data/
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
composeApp/src/androidMain/        # actual: FusedLocation (Play Services), mapa osmdroid/OpenStreetMap
composeApp/src/iosMain/            # actual: CoreLocation, MapKit
```

## Android
1. Android Studio -> Open -> carpeta del proyecto (la que contiene `settings.gradle.kts`).
2. Ejecuta la configuracion `composeApp`.
3. **Emulador:** usa una imagen "Google APIs" o "Google Play" y fija la ubicacion en Espana
   (`...` > Location > busca una ciudad > Set location). La ubicacion por defecto es California.

El mapa usa OpenStreetMap (sin clave de API). Su servidor de teselas publico es solo para uso ligero.

## iOS (necesita Mac con Xcode)
Las fuentes Swift estan en `iosApp/iosApp`, pero falta el `.xcodeproj`. Dos opciones:
- Crea con el asistente de Android Studio (File > New > New Project > Kotlin Multiplatform) un proyecto
  de prueba y copia su `iosApp.xcodeproj` a `iosApp/`, sustituyendo las fuentes Swift por las de aqui; o
- Crea un proyecto "App" SwiftUI en Xcode dentro de `iosApp/`, anade una Run Script phase con
  `cd "$SRCROOT/.." && ./gradlew :composeApp:embedAndSignAppleFrameworkForXcode` y enlaza el framework `ComposeApp`.

**Obligatorio para la ubicacion:** anade al `Info.plist` de la app iOS la clave
`NSLocationWhenInUseUsageDescription` con un texto como "Usamos tu ubicacion para mostrar las gasolineras
mas cercanas". Sin ella iOS cierra la app al pedir el permiso.

El codigo iOS (ubicacion y mapa) no se ha podido compilar en un Mac: es la parte mas probable de necesitar
retoques menores.

## Notas
- La respuesta del servicio pesa varios MB; la primera carga puede tardar unos segundos.
- Los precios llegan con coma decimal y vacios si la estacion no vende ese combustible; se normalizan en el repositorio.
- Versiones en `gradle/libs.versions.toml`; si Android Studio sugiere actualizar, puedes subirlas.
- El codigo fuente esta en ASCII puro (acentos como escapes \uXXXX) para evitar problemas de codificacion en Windows.
