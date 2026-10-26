# Evaluación `expect/actual` frente a biblioteca (R5, 2026-10-24)

> Bloque R5 de `docs/hoja-de-ruta.md`. Rama `docs/evaluacion-plataforma`, cortada de `master` en `654d69a`. Solo documento: no se ha añadido ninguna dependencia ni se ha compilado nada. Punto de partida: `docs/refactor/19-spike-web.md` §2 (cada `actual` de web) y §11.3 (qué es biblioteca y qué es propio); este informe **no repite sus tablas** y se remite a ellas por sección.
>
> **Etiquetas** (como el informe 19): **VERIFICADO** = comprobado el 2026-10-24 en el repositorio o en una fuente primaria citada en §8 (API de GitHub, listados de Maven Central, registro npm); **DOCUMENTADO** = lo dice la documentación oficial o el README citado; **SUPUESTO** = deducido sin prueba directa. Ninguna biblioteca se ha probado dentro del proyecto.

## 0. Resumen y veredicto

**Casi todo se queda como interfaz o `expect` propio; el mapa es la única pieza donde una biblioteca multiplataforma tendría sentido, y hoy no sirve para web.**

- **Recuento** (VERIFICADO): hay **13 `expect fun/val`** en `commonMain`, cada uno con un `actual` en `androidMain`, `iosMain` y `wasmJsMain`, más `AppDatabaseConstructor` (`expect object` que genera KSP): **14**. El informe 19 §2 contaba 15 porque incluía `adsAvailable` y `rememberAdsPrivacy`, que desde R12b son funciones comunes de `core/platform/Ads.kt`. De los cuatro `expect` de anuncios quedan **dos** (`BannerAd`, `NativeAdSlot`); la línea de R7 de la hoja de ruta («los cuatro `expect` de `core/platform/Ads.kt`») está desfasada (§5).
- **Mapa**: mantener osmdroid (Android) y MapKit (iOS) detrás del contrato actual y hacer el spike de MapLibre Compose en R10, no antes. **MapLibre Compose no publica `wasm-js`** (solo `-js`) y su documentación dice que Kotlin/Wasm «no está soportado aún» y que la API no es estable (VERIFICADO y DOCUMENTADO, §2.1): **no resuelve el mapa web de R7**. Lo que pesa para migrar Android es que **osmdroid está archivado** (último push 2024-11-20, VERIFICADO).
- **Mapa web en R7**: sin mapa en la primera versión (lista + «Cómo llegar» con Google Maps, que ya existe en `rememberBrowser`) y mapa web propio en R10 (R5-D2).
- **Ubicación**: es la otra pieza que R7 necesita. **Compass 4.0.1 sí publica `wasm-js`** para geolocalización y permisos (VERIFICADO), pero en Android dejaría de usar Play Services salvo que se añada su artefacto opcional, y nuestro `minSdk` es 24. Recomendado: escribir solo el `actual` de web con `navigator.geolocation` y dejar Android e iOS como están (R5-D3).
- **Alertas y notificaciones**: KMPNotifier **no sustituye** al trabajo periódico de `AlertsWorker`; solo mostraría la notificación. Sin cambios en Android; iOS se decide en R10 con un spike de `BGTaskScheduler` (R5-D4).
- **Anuncios**: se mantiene el contrato propio y el puente Swift que recomienda D7-A de la revisión de anuncios (aún sin confirmar: se pregunta al empezar R10-ios-anuncios); las bibliotecas KMP de AdMob son de terceros pequeños y ninguna publica web (R5-D5).
- **Abrir enlaces, compartir, ficheros, widget**: sin cambios. Solo un respaldo de «compartir» en web (copiar al portapapeles), a condición de comprobar antes `LocalClipboard` en `wasmJs` (R5-D6, R5-D7).
- **Ya tratado en otro documento y no se reabre aquí**: almacenamiento (Room, DataStore, `PriceCache`: D3 del informe 18, aplicada en R3, y la propuesta D9 del informe 19), lectura bloqueante (D2 del informe 18, aplicada en R3), «atrás» del navegador (D10, recomendación pendiente de R7), barras del sistema, motor HTTP (Ktor) y la estrategia de anuncios (D7-A y D8-A **recomendadas** en la revisión de anuncios y planificadas en R10-ios-anuncios y R12f; se confirman al empezar esos bloques).

**Decididas el 2026-10-24: R5-D2** (sin mapa web en R7; el mapa web va al final de R10, §5) **y R5-D3** (ubicación web con `navigator.geolocation` en el `actual` de web, §5). Ya no queda ninguna decisión que bloquee R7. **Bloquean R10**: R5-D1 (mapa nativo) y R5-D4 (alertas en iOS); R5-D5 confirma lo que ya fija R10-ios-anuncios.

## 1. Inventario

Todos los `expect` están en `shared/src/commonMain/kotlin/com/example/gasolineras/` (VERIFICADO con una búsqueda de `expect` en `commonMain`). Los ficheros `actual` siguen el patrón `X.android.kt` / `X.ios.kt` / `X.wasmJs.kt` en el mismo paquete. Para lo que hace cada `actual` de web y qué le falta, ver el informe 19 §2; aquí se añaden Android e iOS y el estado real de cada plataforma.

### 1.1 Los 13 `expect` y `AppDatabaseConstructor`

Estado: **real** = funciona con la plataforma; **mínimo** = funciona con menos de lo que pide el contrato; **desactivado** = no hace nada o declara `available = false`; **no-op** = no aplica en la plataforma.

| Punto (`expect`, fichero) | Contrato común | Android | iOS | Web (`wasmJs`) | Pieza de R5 |
|---|---|---|---|---|---|
| `SingleStationMap(lat, lon, title, user, modifier)` (`core/platform/Platform.kt`) | Un marcador + posición del usuario | **Real**: osmdroid `MapView` en `AndroidView` (`Map.android.kt`, 292 líneas), teselas WMTS del IGN (`IgnTiles`, CC BY 4.0), tema claro/oscuro, «mi ubicación», atribución | **Mínimo**: `MKMapView` en `UIKitView` con un `MKPointAnnotation` y región de 800 m (`Map.ios.kt`, 44 líneas) | **Desactivado**: texto `map_unavailable_web` | mapa |
| `StationsMap(points, user, route, selectedItem, onPointClick, framingKey, contentPadding, onCameraMovedByUser, cameraRequest)` (ídem) | Cientos o miles de puntos con precio y color por `PriceLevel`, ruta, selección, encuadre, eventos de cámara | **Real**: capa propia de «píldoras» (`PillsLayer.kt`, 421 líneas; `StationsMap.android.kt`, 501 líneas): colores por precio, logos de marca, ruta, toque, `onCameraMovedByUser`, `cameraRequest` | **Mínimo**: anotaciones (máx. 1500, las más baratas) con el precio como título; **sin** colores por precio, ruta, toque en punto, `onCameraMovedByUser` ni `cameraRequest` (lo dice el propio fichero) | **Desactivado**: mismo texto | mapa |
| `rememberLocationService(): LocationService` (ídem) | `request(onResult)`: puede llamar dos veces (última posición reciente y fresca); `LocationResult` Ok / PermissionDenied / Unavailable | **Real**: `RequestMultiplePermissions` (FINE y COARSE) + `FusedLocationProviderClient` de `play-services-location` 21.4.0 (`Location.android.kt`, 91 líneas) | **Real**: `CLLocationManager` con delegado, `requestWhenInUseAuthorization`, precisión 100 m, última posición si tiene menos de 10 min; `NSLocationWhenInUseUsageDescription` ya en `Info.plist` | **Desactivado**: siempre `Unavailable` (comentario: «se evalúa en R5») | ubicación |
| `rememberAlertsControl(): AlertsControl` (`core/platform/Alerts.kt`) | `available`, `scheduleWork(activeList)`, `requestPermission` | **Real**: WorkManager 2.12.0, `PeriodicWorkRequest` cada 6 h con red; `AlertsWorker : CoroutineWorker, KoinComponent` lee favoritas y `StationRepository`; canal y permiso `POST_NOTIFICATIONS` (`Alerts.android.kt`, 166 líneas) | **Desactivado**: `available = false` (`Extras.ios.kt`; pendiente `BGTaskScheduler` + `UNUserNotificationCenter`) | **Desactivado**: `available = false` | notificaciones y alertas |
| `BannerAd(modifier)`, `NativeAdSlot(gap, modifier)` (`core/platform/Ads.kt`) | Vistas de anuncio; la lógica (`AdsController`, `AdsSdk`, `DefaultAdsController`, `DisabledAdsController`, `adsAvailable()`, `rememberAdsPrivacy()`) ya es común (R12b) | **Real**: `Ads.android.kt` (236 líneas) sobre `AndroidAdsSdk` (UMP 4.0.0 + `play-services-ads` 25.5.0) | **Desactivado**: no pintan (`DisabledAdsController`) | **Desactivado**: no pintan | anuncios |
| `rememberBrowser(): (lat, lon, name) -> Unit` (`Platform.kt`) | Abrir la app de mapas con ruta al destino | **Real**: `ACTION_VIEW` con `geo:`; si no hay app, OpenStreetMap en el navegador | **Real**: `maps.apple.com/?daddr=…&dirflg=d` | **Real, sin probar en el navegador**: `window.open` de Google Maps (`dir/?api=1&destination=…`) | compartir/abrir enlaces |
| `rememberShare(): (String) -> Unit` (`Platform.kt`) | Hoja nativa de compartir texto | **Real**: `ACTION_SEND` + `createChooser` | **Real**: `UIActivityViewController` | **Real, sin probar**: `navigator.share` si existe; si no, nada | compartir/abrir enlaces |
| `ApplySystemBars(dark)` (`Platform.kt`) | Iconos de las barras según el tema | **Real**: `enableEdgeToEdge` + `SystemBarStyle.auto` | no-op | no-op | — (barras) |
| `HandleBack(active, onBack)` (`Platform.kt`) | «Atrás» del sistema mientras `active` | **Real**: `BackHandler` | no-op | no-op (D10 del informe 19) | — («atrás») |
| `runBlockingAtStartup(default, block)` (`core/utils/Blocking.kt`) | Ajustes antes del primer fotograma | `runBlocking` | `runBlocking` | valor por defecto (D2) | — |
| `platformEngine()` (`core/network/HttpClientFactory.kt`) | `HttpClientEngine` | OkHttp | Darwin | Js (Fetch) | — (ya biblioteca) |
| `platformModule` (`core/di/Modules.kt`) | Bindings de plataforma (§1.2) | ver §1.2 | ver §1.2 | ver §1.2 | ficheros, anuncios |
| `AppDatabaseConstructor` (`core/database/AppDatabase.kt`, `expect object`) | Constructor de Room | generado por KSP | generado por KSP | generado por KSP | — (ya biblioteca) |

Nota de nombres (VERIFICADO): `AGENTS.md` §6 y el brain D20 hablan de «`StationMap`, con contrato estable», pero en el código no hay ningún tipo con ese nombre: el contrato son las dos funciones `SingleStationMap` y `StationsMap` con `MapPoint` y `CameraRequest` (`Platform.kt`). En este informe «contrato del mapa» se refiere a ese par.

### 1.2 Bindings de `platformModule` (interfaces, no `expect` de UI)

| Binding | Android | iOS | Web |
|---|---|---|---|
| `AppDirectories` | `cacheDir`, `filesDir` | `NSCachesDirectory`, `NSDocumentDirectory` | no se enlaza (nadie lo pide) |
| `Storage<Preferences>` (DataStore) | `preferencesStorage(FileSystem.SYSTEM, dir)` (okio) | ídem | `WebLocalStorage` |
| `PriceCache` | `StationCache` (ProtoBuf, TTL) | ídem | `NoPriceCache` (D3; D9 propone OPFS) |
| `RoomDatabase.Builder<AppDatabase>` | `BundledSQLiteDriver` + `Dispatchers.IO` | ídem + `AppDatabaseConstructor.initialize()` | `WebWorkerSQLiteDriver` sobre OPFS (`sqlite-web-worker`, `opfs-sahpool`) |
| `AdsController` | `DefaultAdsController(AndroidAdsSdk…)` + `AdsConfig`, `AdsActivityTracker`, `AndroidNativeAds` | `DisabledAdsController` | `DisabledAdsController` |

Todo VERIFICADO en `654d69a`. Es la forma que `AGENTS.md` §3 regla 5 prefiere («una interfaz enlazada en `platformModule`… antes que clases `expect/actual`»).

### 1.3 Fuera de `:shared`

- **Widget** «más barata cerca» (`androidApp/.../widget/GasolinerasWidget.kt`, 186 líneas): Jetpack Glance 1.2.0 (`glance-appwidget`, `glance-material3`) con estado en `PreferencesGlanceState`; se actualiza cuando la app recalcula. Solo Android; no es un `expect`.
- **`AlertsWorker`** vive en `androidMain` de `:shared` (dentro del `actual` de alertas) y se configura desde `GasolinerasApplication` (`NotificationConfig`, `AndroidAppConfig`).
- **Entrada iOS**: `iosMain/.../MainViewController.kt` + `iosApp/` (SwiftUI, `iosApp.xcodeproj`, `Info.plist`). **Entrada web**: `wasmJsMain/.../Main.kt` (`ComposeViewport`), `index.html` y el paquete npm `shared/sqlite-web-worker`.
- **Bibliotecas solo Android** (de `gradle/libs.versions.toml`, VERIFICADO): osmdroid 6.1.20, `play-services-location` 21.4.0, `play-services-ads` 25.5.0, UMP 4.0.0, WorkManager 2.12.0, Glance 1.2.0. `minSdk = 24` en `:shared` y `:androidApp`.

## 2. Evaluación por punto

En cada punto: qué hay, candidatos verificados, y propuesta. Las licencias y fechas de las bibliotecas salen de las comprobaciones del 2026-10-24 (§8).

### 2.1 Mapa

**Qué hay**: Android tiene un mapa completo (≈1200 líneas entre `Map.android.kt`, `StationsMap.android.kt` y `PillsLayer.kt`); iOS, uno mínimo; web, ninguno (§1.1). Es la pieza más cara de mantener por plataforma y la que más diferencias tiene.

**osmdroid** (lo que usa Android): el repositorio `osmdroid/osmdroid` está **archivado** (solo lectura), último push **2024-11-20**, Apache-2.0 (VERIFICADO, API de GitHub). Sigue funcionando, pero no recibirá arreglos: Android ya no tiene un mapa mantenido. Es el argumento más fuerte para migrar el mapa nativo, aunque no es urgente.

**MapLibre Compose** (`org.maplibre.compose:maplibre-compose`):
- Versión **0.20.0** del **2026-10-10**; de 0.16.0 a 0.20.0, cinco versiones en un mes (VERIFICADO, GitHub y `maven-metadata.xml`).
- Artefactos en Maven Central: `-android`, `-iosarm64`, `-iossimulatorarm64`, `-iosx64`, `-desktop`, `-jvm`, `-macosarm64`, **`-js`** y `maplibre-js-bindings-js`; **ningún `-wasm-js`** (VERIFICADO). La documentación oficial: Android, iOS y escritorio con MapLibre Native; navegador con MapLibre GL JS **sobre el target Kotlin/JS**; «The Kotlin/Wasm target is not yet supported»; «The API is not yet stable. Expect breaking changes between minor releases» (DOCUMENTADO). **El proyecto solo tiene target `wasmJs`** (VERIFICADO; D7 del informe 19 recomienda no añadir `js`), así que **hoy no se puede usar en web**.
- Funciones que cubrirían el contrato (DOCUMENTADO vía Context7): `GeoJsonSource` con agrupación (`cluster`, `clusterRadius`, `clusterMaxZoom`), `CircleLayer`/`SymbolLayer` con filtros, `getClusterExpansionZoom`, `onClick` en capas con `hitPadding`, `queryRenderedFeatures`, `rememberRasterTileSource` + `RasterLayer`, `MapRequestInterceptor`/`MapResourceProvider` para reescribir peticiones, ubicación del usuario con los permisos de Android.
- Notas de 0.20.0: el navegador usa MapLibre GL JS 6.12.0; los tipos de ubicación del navegador pasan a prefijo `Web`; `mbtilesUrl` y lo de sin conexión ya no están en el navegador (DOCUMENTADO).
- **Sin verificar**: teselas WMTS del IGN con `rememberRasterTileSource` (SUPUESTO que valga con una plantilla XYZ o un interceptor); rendimiento con ~12.000 puntos y agrupación en un móvil real; paridad de las «píldoras» con precio y logo; licencia del propio wrapper (SUPUESTO BSD-3-Clause, como MapLibre).
- Antecedente (brain D20): `IoTInventoryApp` lo usa con la 0.13.0 y OpenFreeMap liberty en una pantalla de selección de un punto; no es el caso de miles de puntos con precio.

**MapKit completo** (solo iOS): ampliar `Map.ios.kt` para que cumpla todo el contrato (colores por precio, ruta, toque, cámara). Sin dependencia; no aporta nada a Android (osmdroid sigue archivado) ni a web.

**Web**: sin biblioteca Kotlin que publique `wasm-js` para mapas en lo comprobado. Las vías son un `actual` propio con interoperabilidad JS sobre un paquete npm o no tener mapa en la primera versión (R5-D2):
- `maplibre-gl` (npm): **6.15.0** del **2026-10-18**, BSD-3-Clause (VERIFICADO). Es lo que usa por debajo MapLibre Compose en navegador (con la 6.12.0), de modo que el estilo y las capas serían los mismos que tendría un futuro MapLibre Compose en Android/iOS.
- `leaflet` (npm): **1.9.4** del **2023-05-18**, sin versión nueva en más de tres años; BSD-2-Clause (VERIFICADO).
- Cómo se monta un `<div>` de mapa encima del canvas de Compose en `wasmJs`: **sin verificar**. La revisión de anuncios ya dejó anotado (D8-C de `docs/designs/2026-10-23-anuncios-revision.md`) que el orden de apilado de `WebElementView` no está documentado y que hojas y diálogos quedarían debajo; un mapa en la hoja de Explorar tiene justo ese problema. Existe un artefacto `dev.sargunv.maplibre-compose:compose-html-interop-wasm-js` 0.10.4, visto solo en un resultado de búsqueda de Sonatype: SUPUESTO, sin verificar qué hace ni si sigue vigente; no se cuenta como vía.
- Cualquier paquete npm es **dependencia nueva** y exige confirmación (`AGENTS.md` §2), como se hizo con `@sqlite.org/sqlite-wasm`.

**Propuesta**: mantener el contrato y las implementaciones actuales; el spike de MapLibre Compose para Android e iOS va en R10 (lo que ya decía D20), con el archivo de osmdroid como motivo y tres criterios de salida: WMTS del IGN, ~12.000 puntos con agrupación en un móvil real y píldoras con precio. Web, sin mapa en R7 (R5-D1, R5-D2).

### 2.2 Notificaciones y alertas

**Qué hay**: solo Android, con WorkManager y un worker que consulta precios cada 6 h y decide si notificar (§1.1). iOS y web, desactivados. R7 va sin alertas (una página no consulta precios en segundo plano: informe 19 §2).

**KMPNotifier** (`mirzemehdi/KMPNotifier`): **v2.0.2** del **2026-10-22**, Apache-2.0 (VERIFICADO). Según su README (DOCUMENTADO): notificaciones **locales** en Android, iOS, escritorio y web (JS y wasmJs); push (FCM) solo Android e iOS; programadas con `scheduledAt` en Android e iOS, **sin API de repetición**; en Android 12+ la alarma exacta pide `SCHEDULE_EXACT_ALARM`/`USE_EXACT_ALARM`; en escritorio y web la programación se ignora y se muestra al momento; en iOS, `onAction` de una programada solo corre con la app en primer plano.

**Consecuencia**: KMPNotifier **muestra** una notificación; **no ejecuta** una tarea periódica. No sustituye a `AlertsWorker` (consultar el Ministerio, comparar con el umbral de cada favorita, decidir). Como mucho reemplazaría «mostrar + pedir permiso», unas 70 líneas del `actual` de Android, a cambio de una dependencia. Para iOS seguiría haciendo falta `BGTaskScheduler` con un puente propio.

**`kmpworkmanager`**: el plan del refactor lo rechazó para aquel refactor (línea 40 de `docs/plans/2026-10-19-refactor-arquitectura.md`); **no se ha reevaluado** hoy. WorkManager (`androidx.work`) es solo Android (SUPUESTO; no se buscó artefacto KMP).

**Propuesta**: Android sin cambios. iOS en R10 con un spike propio (`BGTaskScheduler` + `UNUserNotificationCenter`) en el que se compare también `kmpworkmanager`; KMPNotifier solo si el spike muestra que ahorra código real (R5-D4). Web: sin alertas.

### 2.3 Anuncios

**Qué hay**: contrato propio y lógica en común desde R12b; solo dos `expect` de vista (§1.1). Lo planificado: iOS con **puente Swift propio (D7-A)** en R10-ios-anuncios; web sin anuncios, **R12f condicional** (D8-A). Ambas son las **recomendadas** de `docs/designs/2026-10-23-anuncios-revision.md`, que deja D4–D9 para preguntarlas al empezar el bloque que las usa (D7 en R10-ios-anuncios, D8 en R12f; VERIFICADO en ese documento): no están confirmadas por el usuario. Aquí no se reabren; R5-D5 solo aporta lo hallado hoy para cuando se pregunte D7.

**Bibliotecas KMP de AdMob** halladas (C6 de la hoja de hechos): `dev.avinya.ads:admob-cmp` 2.1.0 (Apache-2.0; en Maven Central solo `-android`, `-iosarm64`, `-iossimulatorarm64`, **sin `-js` ni `-wasm-js`**, VERIFICADO); `mobile-development-group/MultiAds` (no archivado, último push 2026-04-11, Apache-2.0, 1 estrella, VERIFICADO); `Meet-Miyani/admob-compose-multiplatform` (no archivado, último push 2026-10-08, Apache-2.0, 33 estrellas, VERIFICADO). Las tres son de terceros pequeños, ninguna de Google y ninguna con web. La revisión de anuncios (D7-B) ya desaconsejó Basic-Ads y AdMob CMP por mantenedor único, `minSdk` 26 y beta; AdMob CMP es probablemente el mismo `admob-cmp` de arriba (SUPUESTO, sin verificar).

**Propuesta**: mantener el contrato y la recomendación D7-A. Una biblioteca habría que adaptarla a `AdsController`/`AdsSdk` y a la plantilla nativa con los requisitos de la política (etiqueta, altura reservada, consentimiento), y no aporta web (R5-D5).

### 2.4 Widget

Glance es solo Android. Para iOS sería WidgetKit en Swift con un App Group para compartir datos (SUPUESTO, conocimiento general no verificado hoy); en web no hay widget. No se halló ninguna biblioteca multiplataforma de widgets (SUPUESTO). Nadie ha pedido widget en iOS. **Propuesta: sin cambios** (R5-D7); si algún día se pide en iOS, es un bloque propio de Swift, no una biblioteca.

### 2.5 Ubicación

**Qué hay**: real en Android (Play Services) e iOS (`CLLocationManager`); en web, siempre `Unavailable`. Es lo que R7 necesita para «cerca de mí» y la ruta desde la posición (informe 19 §2 y §11.1 punto 4).

**Compass** (`dev.jordond.compass`):
- **4.0.1** del **2026-10-02**, MIT (VERIFICADO).
- Artefactos `geolocation`, `geolocation-mobile`, `geolocation-browser`, `permissions`, `permissions-mobile`, `core`… con variantes `-android`, `-iosarm64`, `-js` **y `-wasm-js`** (p. ej. `geolocation-wasm-js`, `geolocation-browser-wasm-js`, `permissions-wasm-js`) (VERIFICADO). README: geolocalización en Android, iOS, escritorio y navegador JS/Wasm, con permisos incluidos (DOCUMENTADO).
- 4.0.0/4.0.1: **ya no depende de Google Play Services**; `geolocation-mobile` usa el `LocationManager` de la plataforma (en API 31+, su proveedor fusionado; **por debajo de la 31, GPS o red según la prioridad, con primeras posiciones más lentas y variables**); el proveedor de Play Services pasa al artefacto opcional `geolocation-android-gms`, y `play-services-location` deja de ser transitiva (DOCUMENTADO). Con nuestro `minSdk = 24` (VERIFICADO), mantener la calidad actual en Android 7–11 obliga a añadir `geolocation-android-gms`, con lo que Play Services vuelve.
- Dependencias de la 4.0.1: Ktor 3.6.0, Kotlin 2.4.20, AGP 9.4.1, Compose Multiplatform 1.12.1 (DOCUMENTADO, notas de versión); el proyecto está en 3.6.0 / 2.4.21 / 9.4.1 / 1.12.2, así que deberían ser compatibles (SUPUESTO hasta compilar).
- **Sin verificar**: los dos disparos de nuestro `request` (última posición y fresca), la distinción `PermissionDenied`/`Unavailable`, y que la geolocalización del navegador exija HTTPS (SUPUESTO, API de contexto seguro; la web ya exige HTTPS por OPFS).

**moko-permissions** (`icerockdev/moko-permissions`): no archivado, último push **2025-08-28**, Apache-2.0, «permissions controls for mobile (android & ios)» (VERIFICADO): **sin web** y sin actividad en 14 meses. Descartado. (`moko-geo` no se comprobó.)

**Propuesta**: mantener los `actual` de Android e iOS, que funcionan y ya cumplen el contrato, y escribir solo el de web con `navigator.geolocation` (sin dependencia). Compass queda como alternativa razonable si se quiere un único código (R5-D3).

**Ficha de Compass para consultar en otros proyectos** (VERIFICADO el 2026-10-24, API de GitHub): `jordond/compass`, MIT, creada en 2024-03, 459 estrellas, último push 2026-10-21, 26 incidencias abiertas; versiones frecuentes (3.1.0 el 2026-07-18, 3.3.0 el 2026-08-18, 4.0.0 y 4.0.1 el 2026-10-02). Cubre geolocalización, geocodificación directa e inversa y permisos en Android, iOS, escritorio y navegador (JS y Wasm). Es la biblioteca KMP **dedicada a ubicación** con más estrellas que encontré; la siguiente, `icerockdev/moko-geo` (243 estrellas, Apache-2.0), no tiene push desde 2025-08-29 y no consta soporte web. Las estrellas son un indicio de uso, no una medida: Maven Central no publica descargas. Para permisos en general existe además `MohamedRejeb/Calf` (1748 estrellas, Apache-2.0, activa), de la que no se comprobó el soporte de ubicación ni de Wasm. Para una app nueva sin código de ubicación previo, Compass es el primer candidato a evaluar; en este proyecto no compensa porque Android e iOS ya funcionan (R5-D3).

### 2.6 Compartir y abrir enlaces

**Abrir navegación** (`rememberBrowser`): no es solo «abrir un enlace»; **elige la URL según la plataforma** (`geo:` con respaldo OSM en Android, `maps.apple.com` en iOS, Google Maps en web). `LocalUriHandler` (`openUri`, en el conjunto común de Compose; lanza `IllegalArgumentException` si el URI no es válido o no se puede tratar, DOCUMENTADO) solo sustituiría la llamada final; la URL habría que seguir construyéndola por plataforma, y el respaldo de Android (sin app de mapas → OSM) depende de capturar esa excepción. Que en `wasmJs` abra pestaña nueva y que en iOS lance la app de mapas con `geo:`/`maps.apple.com`: **SUPUESTO, sin verificar**.

**Compartir** (`rememberShare`): Android e iOS ya usan las hojas nativas; web, `navigator.share`. No se halló biblioteca multiplataforma verificada. Lo único que falta es el respaldo de web cuando no existe Web Share (Firefox de escritorio, por ejemplo: SUPUESTO): copiar al portapapeles. `LocalClipboard`/`ClipEntry` en `wasmJs` **no se pudo verificar** (ni Context7 ni la búsqueda): hay que comprobarlo en el código fuente de Compose Multiplatform 1.12 antes de usarlo. Compose Multiplatform 1.13.0-beta01 es la última en Maven Central; el proyecto usa 1.12.2 estable (VERIFICADO).

**Propuesta**: mantener los dos `expect`. En R7, respaldo de «compartir» en web con el portapapeles, previa comprobación de `LocalClipboard` en `wasmJs`; si no está, `navigator.clipboard.writeText` en el propio `actual` (R5-D6). Probar los dos en el navegador, que el informe 19 §10 deja pendiente.

### 2.7 Ficheros

La app no importa ni exporta ficheros; solo guarda caché, base y ajustes en su directorio, ya con bibliotecas (okio, kotlinx-io, Room, DataStore) detrás de `platformModule` (§1.2). FileKit (`io.github.vinceglb:filekit-*`) publica `-android`, `-iosarm64`, `-js` y `-wasm-js` (VERIFICADO), pero es un selector y guardado de ficheros **sin caso de uso** hoy; no se evaluó su versión ni su licencia. **Propuesta: sin cambios** hasta que exista una función de exportar o importar (p. ej. repostajes), y entonces evaluar FileKit (R5-D7).

### 2.8 Permisos

No hay un `expect` de permisos: cada `actual` pide el suyo (ubicación en Android con `ActivityResultContracts`, en iOS con `CLLocationManager`; notificaciones en Android dentro de `AlertsControl.requestPermission`). Las dos bibliotecas comprobadas son Compass `permissions` (con `-wasm-js`, VERIFICADO; la parte de permisos va con la de ubicación) y moko-permissions (solo móvil, inactiva). **Propuesta**: sin capa de permisos común mientras haya dos permisos y cada uno viva con su función; si se adopta Compass para ubicación (R5-D3 B), sus permisos vienen con ella.

### 2.9 Ya tratados en otros documentos (no se reabren aquí)

Algunas son decisiones del usuario (D2, D3, D20) y otras recomendaciones pendientes de su bloque (D9, D10, D7-A, D8-A).

| Pieza | Estado | Decisión |
|---|---|---|
| Ajustes, base de datos | Bibliotecas (DataStore, Room 3); en web cambian almacenamiento y controlador en `platformModule` | Informe 19 §11.3 |
| Caché de precios | Interfaz `PriceCache` por plataforma; web `NoPriceCache` | D3 del informe 18 (aplicada en R3, informe 19 §3) y D9 del informe 19 (§12) |
| Lectura bloqueante al arrancar | `runBlockingAtStartup`; web devuelve el valor por defecto | D2 del informe 18 (aplicada en R3, informe 19 §3) |
| «Atrás» del navegador | `HandleBack` no-op en web | D10 del informe 19: spike de `androidx.navigationevent` ≥ 1.2.0 (`BrowserInput`) o `history.pushState` propio |
| Barras del sistema | No-op en iOS y web | Informe 19 §2 (opcional `theme-color`, SUPUESTO) |
| Motor HTTP | Ktor con motor por plataforma | Informe 19 §11.3 |
| Mapa como contrato y migración con spike | — | Brain D20 (2026-10-19) |
| Anuncios iOS / web | Puente Swift propio / sin anuncios | D7-A y D8-A **recomendadas** en `docs/designs/2026-10-23-anuncios-revision.md`, sin confirmar; se preguntan al empezar R10-ios-anuncios y R12f |

## 3. Tabla resumen

Coste: S = días, M = una o dos semanas, L = más (SUPUESTO, orden de magnitud).

| Punto | Recomendación | Coste | Riesgo | Bloque |
|---|---|---|---|---|
| Mapa Android/iOS | **Mantener** detrás del contrato; **spike** de MapLibre Compose al empezar R10 | spike M; migración L | osmdroid archivado; MapLibre Compose con API inestable; WMTS del IGN y 12.000 puntos sin verificar | R10 |
| Mapa web | **Sin mapa en R7** (lista + «Cómo llegar»); mapa web propio con `maplibre-gl` por npm en R10 | R7: S; R10: M–L | Interoperabilidad DOM sobre el canvas sin documentar; dependencia npm a confirmar | R7 (sin mapa), R10 |
| Ubicación | **Mantener** Android e iOS; `actual` de web con `navigator.geolocation` | S | Permiso y HTTPS en web sin probar | R7 |
| Alertas y notificaciones | **Mantener** Android; iOS con **spike** (`BGTaskScheduler`, comparando `kmpworkmanager`); web sin alertas | iOS: M | iOS decide cuándo corre la tarea; sin garantía de 6 h (SUPUESTO) | R10 |
| Anuncios | **Mantener** contrato y D7-A | — (ya en su bloque) | Ninguno nuevo | R10-ios-anuncios, R12f |
| Widget | **Mantener** (solo Android) | — | — | — |
| Compartir / abrir enlaces | **Mantener**; respaldo de portapapeles en web | S | `LocalClipboard` en `wasmJs` sin verificar | R7 |
| Ficheros | **Mantener** | — | — | — |
| Permisos | **Mantener** (cada uno con su función) | — | — | — |
| Almacenamiento, «atrás», barras, lectura inicial, HTTP | Ya decidido | — | — | R7 (D9, D10) |

## 4. Efecto en la hoja de ruta

**R7 no cambia de dependencias** (sigue «R3 y R5»), pero su línea «Mapa según R5» queda concretada: la primera versión web **no lleva mapa**. Lo que se puede hacer sin biblioteca multiplataforma:

- Las pantallas que hoy pintan `StationsMap` (la hoja de Explorar y la ruta) funcionan en web con la lista; el `actual` de web sigue mostrando `map_unavailable_web`. R7 decide si la lista ocupa el sitio del mapa o se mantiene el aviso (es una cuestión de pantalla, no de plataforma).
- La ficha ya ofrece «Cómo llegar» con Google Maps (`rememberBrowser` de web): falta probarlo en el navegador.
- La ruta depende de Photon y OSRM, no del mapa; sin mapa se pierde verla dibujada, no calcularla (que el cálculo funcione en web está sin probar, informe 19 §10).
- Ubicación con `navigator.geolocation` en el `actual` de web (R5-D3).

**R10 no cambia de dependencias** (R5, R1d, R7), pero se concreta su contenido: (1) spike de MapLibre Compose en Android e iOS con los tres criterios de §2.1; (2) mapa web propio sobre `maplibre-gl` (paquete npm a confirmar), con un spike previo del montaje del `<div>` sobre el canvas; (3) alertas en iOS con spike de `BGTaskScheduler`. Si el spike (1) sale bien y MapLibre Compose publica `wasm-js` para entonces, (1) y (2) se funden.

**Texto propuesto** (para aplicarlo en la rama que cierre R5; este informe no toca la hoja de ruta):

- **R7, «Qué»**: «lista, ficha, favoritas, coches, repostajes y ruta en el navegador; sin alertas, widget ni anuncios (el `actual` de `wasmJs` de los dos `expect` de `core/platform/Ads.kt`, `BannerAd` y `NativeAdSlot`, no pinta nada; la publicidad web es R12f, condicional). **Sin mapa en la primera versión** (R5-D2): la lista sustituye al mapa y la ficha abre Google Maps; la ubicación usa `navigator.geolocation` en el `actual` de web (R5-D3). Al empezar se quita la prohibición 14 de `AGENTS.md`.»
- **R10, «Qué»**: «(1) spike de MapLibre Compose en Android e iOS detrás del contrato del mapa (`SingleStationMap`/`StationsMap`), con WMTS del IGN, ~12.000 puntos con agrupación en un móvil real y píldoras con precio como criterios (osmdroid está archivado desde 2024-11); (2) mapa web propio sobre `maplibre-gl` (npm, a confirmar) con un spike previo del `<div>` sobre el canvas, salvo que MapLibre Compose publique `wasm-js` antes; (3) alertas en iOS con `BGTaskScheduler` + `UNUserNotificationCenter`, comparando `kmpworkmanager`. Ver `docs/refactor/20-evaluacion-plataforma.md`.»
- **R10-ios-anuncios, «Qué», punto (1)**: cambiar «los `actual` de iOS (`NativeAdSlot` con `UIKitView`, `adsAvailable`, `rememberAdsPrivacy`)» por «los `actual` de iOS de `BannerAd` y `NativeAdSlot` (`UIKitView`); `adsAvailable()` y `rememberAdsPrivacy()` ya son comunes desde R12b y solo dependen del estado del `AdsController`».
- **R2, «Resultado»**: «R5 parte de 15 `expect`» es histórico; si se toca, añadir «(13 + `AppDatabaseConstructor` tras R12b, informe 20 §0)».
- **R5, «Hecho cuando»**: pide el documento en `docs/designs/`; este informe va en `docs/refactor/` junto al 18 y al 19. Cambiar la ruta en la hoja de ruta o mover el fichero, a elección del usuario.

## 5. Decisiones para el usuario

Numeradas **R5-D1…** para no chocar con D6–D12 del informe 19 ni con D1–D9 de la revisión de anuncios. En cada una, la recomendada va al final con su razón. **Ninguna aplicada**: este bloque es solo documento.

**R5-D1. Mapa de Android e iOS.** *Decidida por el usuario el 2026-10-26: B (spike de MapLibre Compose en R10, con A como resultado si no cumple los criterios).*
- A) **Mantener osmdroid + MapKit detrás del contrato** sin más. A favor: cero trabajo; Android funciona y tiene todo el contrato. En contra: osmdroid está archivado (sin arreglos desde 2024-11); iOS sigue sin colores por precio, ruta, toque ni cámara; dos implementaciones distintas que mantener, y una tercera cuando llegue web.
- B) **Spike de MapLibre Compose en R10** (Android e iOS), con criterios de salida: WMTS del IGN, ~12.000 puntos con agrupación en un móvil real, píldoras con precio y logo. A favor: un único mapa nativo mantenido; agrupación, toque en capa y reescritura de peticiones documentados; mismo motor que `maplibre-gl` en web, así que estilo y capas se reutilizarían. En contra: dependencia nueva (a confirmar); API inestable entre versiones menores (DOCUMENTADO); no resuelve web hoy (sin `wasm-js`); rendimiento, WMTS y licencia del wrapper sin verificar; rehacer ~1200 líneas de Android.
- C) **MapKit completo en iOS** y Android tal cual. A favor: sin dependencia; iOS alcanza el contrato con la API del sistema. En contra: no toca el problema de osmdroid; triplica el trabajo cuando llegue el mapa web; dos capas de «píldoras» escritas a mano.
- **Recomendada: B, programada en R10 y no antes**, con A como resultado si el spike no cumple los criterios. Razón: el riesgo real es que osmdroid no se mantiene; B es la única opción que lo resuelve y además acerca iOS al contrato, y R10 es donde D20 ya lo había situado.

**R5-D2. Mapa web en R7.** *Decidida por el usuario el 2026-10-24: C en R7 y el mapa web al final de R10, eligiendo biblioteca entonces.*
- **Datos añadidos al decidir (2026-10-24)**: Explorar es el inicio de la app (`Route.Explore`: mapa con lista); sin mapa, la lista sigue funcionando. MapLibre Compose con `wasm-js` está hecho en un borrador (#1081) parado hasta que salga Compose 1.13 estable (hoy solo beta; el proyecto usa 1.12.2), sin fecha (issue #209, comentario del 2026-09-08). Descargas npm semanales: Leaflet 5,4 M, maplibre-gl 4,1 M, OpenLayers 0,48 M; estrellas: 45,8 k, 11,9 k y 12,6 k. Leaflet no publica versión desde la 1.9.4 (2023). **Al empezar el paso del mapa web hay que repetir esta comprobación** (¿MapLibre Compose ya publica `wasm-js`? ¿qué Compose usa el proyecto?) y elegir entonces entre esperar a MapLibre Compose, `maplibre-gl` o Leaflet; cualquier paquete npm exige confirmación.
- A) **`maplibre-gl` por npm con un `actual` propio de interoperabilidad JS.** A favor: biblioteca activa (6.15.0 del 2026-10-18, BSD-3-Clause, VERIFICADO); mismo motor que MapLibre Compose, con lo que encaja con R5-D1 B. En contra: dependencia npm nueva (a confirmar, `AGENTS.md` §2); montar un `<div>` sobre el canvas de Compose sin documentar (D8-C de la revisión de anuncios: hojas y diálogos quedarían debajo, y en Explorar el mapa vive bajo una hoja); código JS propio para capas, píldoras y eventos; sin probar.
- B) **Leaflet por npm** con el mismo esquema. A favor: API sencilla; las teselas de imagen del IGN (como hoy en Android) son su caso natural (SUPUESTO). En contra: los mismos problemas de A; sin versión desde 2023-05-18 (1.9.4); otro motor distinto del nativo.
- C) **Sin mapa en la primera versión web**: lista y «Cómo llegar» con Google Maps, que ya existe. A favor: cero dependencias y cero interoperabilidad; R7 se centra en lo que el spike dejó pendiente (segunda pestaña, «atrás», caché, alojamiento); no se tira trabajo si luego llega MapLibre Compose con `wasm-js`. En contra: la web pierde el mapa de Explorar y el dibujo de la ruta; primera impresión más pobre.
- D) **Esperar a que MapLibre Compose publique `wasm-js`.** A favor: un único código para las tres plataformas. En contra: sin fecha; su documentación solo dice «not yet supported»; bloquearía R7 por algo que no depende de nosotros.
- Nota: MapLibre Compose **sí** publica `-js`; solo serviría hoy en web si D7 del informe 19 (pendiente, recomendada A: solo `wasmJs`) se respondiera B, lo que duplica compilación, pruebas y tamaño. No se reabre aquí.
- **Recomendada: C en R7, y A en R10 si para entonces MapLibre Compose sigue sin `wasm-js`.** Razón: es la única opción sin dependencia nueva ni interoperabilidad sin verificar, y R7 ya tiene bastante trabajo propio de web; A es la mejor vía con mapa porque comparte motor con R5-D1 B.

**R5-D3. Ubicación.** *Decidida por el usuario el 2026-10-24: B (solo el `actual` de web con `navigator.geolocation`); Compass queda anotado como ficha para otros proyectos (§2.5).*
- A) **Compass 4.0.x en las tres plataformas.** A favor: MIT, activa (4.0.1 del 2026-10-02), publica `wasm-js` para geolocalización y permisos (VERIFICADO); un único código y permisos incluidos; dependencias alineadas con las nuestras. En contra: dependencia nueva (a confirmar); en Android deja Play Services y, con `minSdk = 24`, por debajo de la API 31 da primeras posiciones más lentas y variables salvo que se añada `geolocation-android-gms` (DOCUMENTADO); hay que rehacer dos `actual` que funcionan y comprobar nuestro contrato (dos disparos, `PermissionDenied` frente a `Unavailable`), sin verificar.
- B) **Mantener los `actual` de Android e iOS y escribir solo el de web con `navigator.geolocation`.** A favor: sin dependencia; Android e iOS no se tocan; el `actual` de web es pequeño y encaja en el contrato (última posición con `maximumAge` y fresca después: SUPUESTO). En contra: interoperabilidad JS propia que mantener; tres implementaciones.
- C) **Compass solo en web** (`geolocation-browser`). A favor: no se escribe interoperabilidad JS. En contra: dependencia nueva para una función pequeña; dos modelos distintos de ubicación en el mismo proyecto.
- **Recomendada: B.** Razón: Android e iOS ya cumplen el contrato y cambiarlos solo trae riesgo (Play Services, `minSdk` 24); el hueco es web, y ahí `navigator.geolocation` basta sin pedir una dependencia.

**R5-D4. Alertas en iOS y notificaciones.** *Decidida por el usuario el 2026-10-26: B (puente propio con `BGTaskScheduler` + `UNUserNotificationCenter`, comparando `kmpworkmanager` en el spike).*
- A) **Spike de `BGTaskScheduler` propio + KMPNotifier** para mostrar la notificación y el permiso en iOS (y quizá en Android). A favor: KMPNotifier activa (v2.0.2 del 2026-10-22, Apache-2.0) y quita el código de mostrar y pedir permiso. En contra: dependencia nueva para la parte pequeña del problema; no ejecuta la tarea periódica, que sigue siendo propia; sin API de repetición; en iOS `onAction` solo en primer plano.
- B) **Puente propio** en iOS (`BGTaskScheduler` + `UNUserNotificationCenter` desde `iosMain` o Swift) detrás del mismo `AlertsControl`, comparando en el spike `kmpworkmanager`. A favor: sin dependencia de partida; mismo contrato; la lógica de decidir (favoritas y umbral) ya es común. En contra: código Swift o de interoperabilidad que solo se prueba en Mac o CI; iOS decide cuándo corre la tarea, así que el «cada 6 h» no está garantizado (SUPUESTO).
- C) **No hacer alertas en iOS.** A favor: cero trabajo. En contra: iOS sin una función que Android tiene; la hoja de ruta la prevé en R10.
- **Recomendada: B.** Razón: lo difícil es la tarea en segundo plano, que ninguna biblioteca evaluada resuelve; KMPNotifier solo entraría si el spike muestra que ahorra código real, y `kmpworkmanager` se compara allí en vez de decidirlo a ciegas.

**R5-D5. Anuncios.** *Aparcada por el usuario el 2026-10-26 con el resto de los anuncios hasta el final del desarrollo; se pregunta al empezar R10-ios-anuncios.*
- A) **Mantener el contrato propio y el puente Swift (D7-A).** A favor: es la recomendada de la revisión de anuncios y el bloque R10-ios-anuncios ya está escrito sobre ella; contrato y lógica comunes desde R12b; cumple la política con la plantilla propia; puerta de Windows intacta. En contra: Swift solo compila en macOS (varias ejecuciones de CI).
- B) **Biblioteca de terceros** (`admob-cmp`, MultiAds, `admob-compose-multiplatform`). A favor: menos Swift. En contra: proyectos pequeños, ninguno de Google (MultiAds con 1 estrella); sin web; habría que adaptarla al contrato y a la plantilla nativa; la revisión de anuncios ya desaconsejó esta vía (D7-B, con Basic-Ads y AdMob CMP, probablemente el mismo `admob-cmp`).
- C) **Sin anuncios en iOS.** A favor: cero trabajo. En contra: deja iOS sin ingresos si se publica; es la C de D7 («aplazar hasta decidir App Store») llevada al extremo.
- **Recomendada: A**, a confirmar cuando se pregunte D7 al empezar R10-ios-anuncios. Razón: lo hallado hoy no da motivo para cambiar la recomendación de D7-A; las bibliotecas no aportan web ni madurez.

**R5-D6. Abrir enlaces y compartir.** *Aplicada: A (con la parada P4 de R7, el usuario eligió copiar al portapapeles y avisar, `rememberShare(onCopy)`; PR3 de R7).*
- A) **Mantener los dos `expect` y añadir en web el respaldo de portapapeles** para compartir cuando no hay `navigator.share`. A favor: sin dependencia; Android e iOS no cambian; la URL por plataforma sigue donde está. En contra: un poco más de código de web.
- B) **Migrar a `LocalUriHandler` + `LocalClipboard`** de Compose. A favor: menos `expect`. En contra: la URL se seguiría construyendo por plataforma (§2.6); el respaldo a OSM de Android pasa a depender de capturar una excepción; soporte en `wasmJs` de ambos **sin verificar**.
- C) **Mantener tal cual**, sin respaldo. A favor: cero trabajo. En contra: en navegadores sin Web Share, «compartir» no hace nada.
- **Recomendada: A**, y **antes de escribirlo, comprobar en el código fuente de Compose Multiplatform 1.12 si `LocalClipboard` funciona en `wasmJs`**: si funciona, el respaldo lo usa; si no, `navigator.clipboard.writeText` en el `actual`. Razón: B no ahorra lógica y añade incertidumbre; C deja una función muda.

**R5-D7. Ficheros y widget.** *Decidida por el usuario el 2026-10-26: ficheros A (sin cambios, nada de FileKit de momento) y widget A (Android sigue como está; el widget de iOS se reabre cuando exista cuenta de desarrollador de Apple: WidgetKit en Swift con App Group; con cuenta gratuita y Sideloadly hay un tope de 10 identificadores de app por semana y los App Groups pueden fallar, SUPUESTO de fuentes de terceros).*
- A) **Sin cambios.** A favor: no hay caso de uso (ni importar ni exportar; nadie pidió widget en iOS). En contra: ninguno hoy.
- B) **Evaluar FileKit ya** (versión, licencia, diálogos en las tres plataformas). A favor: la decisión estaría lista si llega una exportación. En contra: sin función que lo pida; la evaluación caducaría.
- C) **Planificar ya un widget de iOS con WidgetKit** como bloque propio (Swift + App Group). A favor: paridad con Android. En contra: nadie lo ha pedido; Swift solo compila en Mac/CI; el enfoque está sin verificar (§2.4).
- **Recomendada: A.** Reabrir FileKit si llega una exportación (p. ej. de repostajes) y WidgetKit si se pide el widget en iOS.

## 6. Qué no se pudo verificar

- **Licencia del wrapper `maplibre-compose`** (solo SUPUESTO BSD-3-Clause, como MapLibre).
- **Ejecutar cualquier biblioteca dentro del proyecto**: no se ha añadido ninguna dependencia ni compilado nada.
- **Rendimiento de MapLibre** con ~12.000 puntos y píldoras con precio; **WMTS del IGN** con `rememberRasterTileSource`.
- **`LocalUriHandler` y `LocalClipboard` en `wasmJs`** (solo la interfaz común está documentada); `LocalUriHandler` en iOS con `geo:`/`maps.apple.com`.
- **Compass en nuestro flujo** de permiso y ubicación (dos disparos, `PermissionDenied`/`Unavailable`); **`geolocation-browser` en HTTPS**.
- **Mantenimiento de las bibliotecas de anuncios** más allá de la fecha del último push; ninguna es de Google. `admob-cmp` y su número de estrellas salen de un agregador, no de su repositorio.
- **`kmpworkmanager`** y otras alternativas KMP a WorkManager (no reevaluadas); que `androidx.work` no tenga artefacto KMP.
- **Montar un `<div>` de mapa sobre el canvas** de Compose en `wasmJs`; qué hace `dev.sargunv.maplibre-compose:compose-html-interop-wasm-js` 0.10.4 y si sigue vigente.
- **WidgetKit + App Group** para un widget de iOS y la inexistencia de una biblioteca de widgets multiplataforma (conocimiento general).
- **Versión y licencia de FileKit**; `moko-geo`.
- Que exista una biblioteca oficial de Google para AdMob multiplataforma (no se buscó fuente oficial).
- `rememberBrowser` y `rememberShare` pulsados en un navegador (pendiente desde el informe 19 §10).
- Los costes S/M/L de §3 son estimaciones de orden de magnitud.

## 7. Datos que conviene vigilar

- MapLibre Compose publica a ritmo alto (cinco versiones en un mes) y su API no es estable: si R10 empieza semanas después de este informe, repetir la comprobación de artefactos `-wasm-js` antes de decidir R5-D2 en R10.
- `maplibre-gl` 6.15.0 frente a la 6.12.0 que usa MapLibre Compose 0.20.0: si se elige R5-D2 A y luego R5-D1 B, alinear la versión de npm con la del wrapper.
- Compose Multiplatform 1.13.0-beta01 ya está en Maven Central: la comprobación de `LocalClipboard`/`LocalUriHandler` en `wasmJs` conviene hacerla contra la versión que use R7.

## 8. Fuentes

Consultadas el **2026-10-24**.

- MapLibre Compose: API de GitHub `https://api.github.com/repos/maplibre/maplibre-compose` (y `/releases`); listado de Maven Central `https://repo1.maven.org/maven2/org/maplibre/compose/` y su `maven-metadata.xml`; documentación `https://maplibre.org/maplibre-compose/` (plataformas, Kotlin/Wasm no soportado, API no estable, notas de 0.20.0); Context7 `/maplibre/maplibre-compose` (agrupación, capas, `onClick`, teselas raster, interceptores, ubicación).
- osmdroid: `https://api.github.com/repos/osmdroid/osmdroid` (archivado, último push, licencia).
- npm: `https://registry.npmjs.org/maplibre-gl` y `https://registry.npmjs.org/leaflet` (versión, fecha, licencia).
- Compass: `https://api.github.com/repos/jordond/compass` (y `/releases`, README, notas de 4.0.0/4.0.1); `https://repo1.maven.org/maven2/dev/jordond/compass/` y `…/geolocation/maven-metadata.xml`.
- moko-permissions: `https://api.github.com/repos/icerockdev/moko-permissions`.
- KMPNotifier: `https://api.github.com/repos/mirzemehdi/KMPNotifier` (y `/releases`, README).
- Anuncios: `https://repo1.maven.org/maven2/dev/avinya/ads/`; `https://api.github.com/repos/mobile-development-group/MultiAds`; `https://api.github.com/repos/Meet-Miyani/admob-compose-multiplatform`; agregadores klibs.io y Sonatype (búsqueda).
- FileKit: `https://repo1.maven.org/maven2/io/github/vinceglb/` (artefactos `filekit-*`).
- Compose: `https://composables.com` (referencia de `UriHandler`/`LocalUriHandler`) e índice de la referencia de Android; `https://repo1.maven.org/maven2/org/jetbrains/compose/ui/ui/` (última versión).
- Repositorio, en `654d69a`: `shared/src/commonMain/.../core/platform/Platform.kt`, `Ads.kt`, `Alerts.kt`, `core/di/Modules.kt`, `core/utils/Blocking.kt`, `core/network/HttpClientFactory.kt`, `core/database/AppDatabase.kt`; los `actual` de `androidMain`, `iosMain` y `wasmJsMain`; `gradle/libs.versions.toml`; `shared/build.gradle.kts` y `androidApp/build.gradle.kts` (`minSdk`); `androidApp/.../widget/GasolinerasWidget.kt`.
- Documentos del proyecto: `docs/refactor/18-revision-dependencias.md` (D2, D3), `docs/refactor/19-spike-web.md` (§2, §10, §11.3, §12), `docs/designs/2026-10-23-anuncios-revision.md` (D7, D8), `.mobiai/brain/memories/decisions.md` (D20), `docs/plans/2026-10-19-refactor-arquitectura.md` (línea 40), `docs/hoja-de-ruta.md` (R2, R5, R7, R10, R10-ios-anuncios, R12f).
