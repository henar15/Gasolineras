# Rendimiento, mapas y rediseño M3 Expressive + Glass — Plan

> **For agentic workers:** Use `mobiai-mobile-executing-plans-with-subagents` (recommended) or `mobiai-mobile-executing-plans` to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Que la app muestre resultados al instante en aperturas posteriores, que los mapas no se reseteen ni dependan del servidor público de OSM, y darle un lavado de cara M3 Expressive + superficies glass con colores HCT.

**Architecture:** Se mantiene MVVM + DI manual. Se añade caché en disco (stale-while-revalidate) en el repositorio, debounce de búsqueda y ubicación rápida (last known → fresca). UI: tema propio generado con HCT (MaterialKolor) desde un color semilla, componentes Expressive y blur con Haze en la "cromería" flotante (barra superior, toolbar de filtros, panel sobre el mapa).

**Tech Stack:** Kotlin 2.2.x, Compose Multiplatform 1.9.x (material3 con APIs Expressive), Ktor 3, kotlinx-io, MaterialKolor, Haze.

**Platform:** KMP (Android + iOS), Compose Multiplatform.

---

## Diagnóstico (evidencia)

### Por qué carga lento

Medido hoy con `curl` contra el endpoint que usa la app:

| Endpoint | Tamaño | Tiempo (fibra, escritorio) |
|---|---|---|
| `EstacionesTerrestres/` (toda España) | **12,2 MB**, sin gzip, sin ETag, `Cache-Control: private` | 2,9 s |
| `EstacionesTerrestres/FiltroProvincia/28` | 0,95 MB | 0,35 s |

1. **Se descargan 12 MB sin comprimir en cada apertura** y no hay caché. En 4G eso son fácilmente 5–15 s. El servidor ignora `Accept-Encoding: gzip`, así que no hay arreglo en el transporte.
2. **Parseo de 12 MB**: `ContentNegotiation` materializa el cuerpo como `String` de 12 MB y luego deserializa ~12.000 objetos con 30 `String` cada uno (≈ 1–2 s y picos de memoria en gama media). `isLenient = true` no hace falta.
3. **La ubicación llega tarde y reordena todo**: `getCurrentLocation(BALANCED)` tarda segundos; mientras, se pinta "toda España por precio" y luego salta a "cerca de ti". Percepción de lentitud + salto visual.
4. **Cada pulsación en la búsqueda** recalcula filtro + Haversine + sort de 12k elementos y, como `busqueda` forma parte de `claveReinicio`, destruye y recrea el estado de la `LazyColumn` (`key(claveReinicio)`). Sin debounce.
5. Menor: las distancias se recalculan en cada cambio de filtro aunque la ubicación no cambie.

### Mapas

- **Android (`Mapa.android.kt`)**
  - El `update` de `AndroidView` hace `overlays.clear()` + `setZoom(17)` + `setCenter` en **cada recomposición**; como `DetalleScreen` observa todo `uiState`, cualquier cambio resetea el paneo/zoom del usuario.
  - Usa teselas `MAPNIK` del servidor público de OpenStreetMap: su política prohíbe uso intensivo por apps, es lento y puede bloquear. Además no casa con modo oscuro.
  - `Configuration` se reconfigura en cada creación; `onPause/onDetach` solo al salir de composición, no sigue el ciclo de vida de la Activity.
- **iOS (`Mapa.ios.kt`)**
  - Mismo problema: `setRegion` + quitar/poner anotación en cada `update`.
  - `androidx.compose.ui.interop.UIKitView` está deprecado; el nuevo es `androidx.compose.ui.viewinterop.UIKitView`.
- No hay mapa de resultados (solo el pin del detalle). Lo dejo fuera (YAGNI) salvo que lo quieras.

### UI / otros

- `MaterialTheme {}` sin esquema: morado por defecto, sin modo oscuro, sin edge-to-edge (`Theme.Material.Light` en el manifest).
- Acciones con `TextButton("Actualizar")`, "← Atrás" en texto, sin iconos.
- **No es repo git** y **no hay `gradlew`/`gradlew.bat` ni `gradle-wrapper.jar`** → hay que regenerar el wrapper para poder compilar desde terminal.
- No hay tests.

---

## Decisiones tomadas (pragmáticas)

- **Caché en disco con stale-while-revalidate** en lugar de cambiar a endpoints por provincia: el radio puede cruzar provincias y no sabemos la provincia sin geocodificar. Con caché, solo la primera apertura es lenta; el resto es instantáneo y se refresca en segundo plano si los datos tienen > 30 min (el Ministerio actualiza cada ~30 min).
- **Mapas: arreglar osmdroid/MapKit y cambiar teselas a CARTO Voyager / Dark Matter** (CDN rápido, sin clave, coherentes con tema claro/oscuro). Migrar a MapLibre Compose sería más bonito (vectorial, un solo código) pero supone otra dependencia nativa grande y subir más versiones; no compensa para un pin.
- **Diseño: M3 Expressive como base + glass solo en superficies flotantes** (barra superior/búsqueda, toolbar flotante de orden/filtros, panel sobre el mapa). Glass en todo perjudica legibilidad de precios.
- **Color HCT con MaterialKolor** (`com.materialkolor:material-kolor`), estilo `PaletteStyle.Expressive`, semilla verde petróleo `#00696D` → tonos HCT para claro/oscuro. En Android 12+ se usa color dinámico del sistema si existe.
- Se mantiene la convención del repo: **código fuente en ASCII con escapes `\uXXXX`**.

---

## Fase 0 — Preparación

### Task 0: Git + wrapper + subida de versiones

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `composeApp/build.gradle.kts`
- Create: `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` (generados)

- [ ] `git init && git add -A && git commit -m "chore: estado inicial"` (baseline para poder revertir).
- [ ] Regenerar wrapper (requiere Gradle local o Android Studio): `gradle wrapper --gradle-version 8.14.3`.
- [ ] Compilar baseline sin cambios: `./gradlew :composeApp:assembleDebug` → BUILD SUCCESSFUL.
- [ ] Subir versiones (verificar la última estable compatible en el momento de ejecutar; estas son las mínimas que traen material3 Expressive en CMP):

```toml
[versions]
agp = "8.11.1"
kotlin = "2.2.20"
compose-multiplatform = "1.9.0"
androidx-activityCompose = "1.10.1"
androidx-lifecycle = "2.9.4"
androidx-navigation = "2.9.0"
kotlinx-coroutines = "1.10.2"
kotlinx-serialization = "1.9.0"
kotlinx-io = "0.8.0"
ktor = "3.3.0"
materialkolor = "3.0.1"
haze = "1.6.10"

[libraries]
# ... existentes ...
kotlinx-io-core = { module = "org.jetbrains.kotlinx:kotlinx-io-core", version.ref = "kotlinx-io" }
materialkolor = { module = "com.materialkolor:material-kolor", version.ref = "materialkolor" }
haze = { module = "dev.chrisbanes.haze:haze", version.ref = "haze" }
haze-materials = { module = "dev.chrisbanes.haze:haze-materials", version.ref = "haze" }
```

- [ ] En `commonMain.dependencies` añadir `libs.kotlinx.io.core`, `libs.materialkolor`, `libs.haze`, `libs.haze.materials` y, para iconos, `org.jetbrains.compose.material:material-icons-core` (solo los básicos: ArrowBack, Tune, Refresh, MyLocation, Navigation, Search; nada de `icons-extended`, que pesa mucho).
- [ ] Arreglar deprecaciones que salgan (p.ej. `UIKitView` → `androidx.compose.ui.viewinterop.UIKitView`).
- [ ] `./gradlew :composeApp:assembleDebug` → OK. Commit `chore: actualizar toolchain`.

---

## Fase 1 — Rendimiento

### Task 1: Caché en disco + parseo fuera de Ktor

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/data/local/CacheEstaciones.kt`
- Modify: `data/remote/GasolineraApi.kt`, `data/remote/HttpClientFactory.kt`, `data/repository/GasolineraRepository.kt`, `App.kt`, `MainActivity.kt`, `iosMain/.../MainViewController.kt`
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/data/local/CacheEstacionesTest.kt`

Diseño: la API devuelve el JSON crudo (`String`); el repositorio lo parsea en `Dispatchers.Default` y lo guarda tal cual en `<cacheDir>/estaciones.json`. El repositorio expone un `Flow<EstadoCarga>`: emite primero la caché (si hay) y, si tiene más de 30 min o no existe, descarga y emite lo nuevo.

```kotlin
// data/local/CacheEstaciones.kt
package com.example.gasolineras.data.local

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString

class CacheEstaciones(directorio: String, private val ahora: () -> Long) {
    private val datos = Path(directorio, "estaciones.json")
    private val marca = Path(directorio, "estaciones.ts")

    fun leer(): Pair<String, Long>? = runCatching {
        if (!SystemFileSystem.exists(datos) || !SystemFileSystem.exists(marca)) return null
        val json = SystemFileSystem.source(datos).buffered().use { it.readString() }
        val ts = SystemFileSystem.source(marca).buffered().use { it.readString() }.toLong()
        json to ts
    }.getOrNull()

    fun guardar(json: String) {
        SystemFileSystem.sink(datos).buffered().use { it.writeString(json) }
        SystemFileSystem.sink(marca).buffered().use { it.writeString(ahora().toString()) }
    }

    fun caducada(ts: Long): Boolean = ahora() - ts > TTL_MS

    companion object { const val TTL_MS = 30 * 60 * 1000L }
}
```

```kotlin
// GasolineraApi.kt
suspend fun obtenerEstacionesJson(): String = client.get(URL).bodyAsText()
```

```kotlin
// GasolineraRepository.kt (núcleo)
private val json = Json { ignoreUnknownKeys = true }

fun gasolineras(forzarRed: Boolean = false): Flow<Result<ListadoGasolineras>> = flow {
    val cache = withContext(Dispatchers.Default) { cache.leer() }
    if (cache != null) emit(runCatching { parsear(cache.first) })
    if (forzarRed || cache == null || this@GasolineraRepository.cache.caducada(cache.second)) {
        emit(runCatching {
            val crudo = api.obtenerEstacionesJson()
            val listado = parsear(crudo)            // si falla el parseo no se pisa la caché
            withContext(Dispatchers.Default) { this@GasolineraRepository.cache.guardar(crudo) }
            listado
        })
    }
}

private suspend fun parsear(crudo: String) = withContext(Dispatchers.Default) {
    val r = json.decodeFromString<PreciosCarburantesResponse>(crudo)
    ListadoGasolineras(r.fecha, r.lista.map { it.toDomain() }.distinctBy { it.id })
}
```

- `HttpClientFactory`: quitar `ContentNegotiation` (ya no se usa) e `isLenient`.
- `App(cacheDir: String)`: Android pasa `cacheDir.absolutePath`; iOS `NSSearchPathForDirectoriesInDomains(NSCachesDirectory, NSUserDomainMask, true).first() as String`. `ahora = { Clock.System.now().toEpochMilliseconds() }` (`kotlin.time.Clock` en Kotlin 2.2).

- [ ] Test (commonTest, directorio temporal con `SystemTemporaryDirectory`): guardar → leer devuelve mismo JSON y ts; `caducada` es false a los 29 min y true a los 31 min con reloj falso; leer sin ficheros → null.
- [ ] `./gradlew :composeApp:testDebugUnitTest` → PASS.
- [ ] Commit `perf: cache en disco de estaciones (stale-while-revalidate)`.

### Task 2: ViewModel consume el Flow + estado "actualizando"

**Files:** Modify `ui/list/GasolinerasViewModel.kt`, `ui/list/Filtros.kt`

- `Datos` gana `actualizando: Boolean` (hay datos en pantalla y se está refrescando en segundo plano). `cargando` solo es true si no hay nada que mostrar.
- `cargar(forzar: Boolean = false)` recoge `repository.gasolineras(forzar)`; en éxito sustituye datos; en error, si ya hay datos, se conserva la lista y se muestra el error como aviso (snackbar), no a pantalla completa.
- Botón refrescar → `cargar(forzar = true)`.

- [ ] Commit `perf: mostrar cache al instante y refrescar en segundo plano`.

### Task 3: Debounce de búsqueda + distancias cacheadas + clave de lista

**Files:** Modify `ui/list/GasolinerasViewModel.kt`, `ui/list/GasolinerasScreen.kt`

- `filtros` para el cálculo: `filtros.debounce { if (it.busqueda != anterior) 250 else 0 }` — más simple: separar `busqueda` en su propio `MutableStateFlow` y combinar `busqueda.debounce(250)`; el `TextField` lee el valor inmediato.
- Precalcular distancias solo cuando cambian `datos` o `ubicacion`: `combine(datos, ubicacion) { … DoubleArray de distancias por índice }` y en `construirUiState` leer `distancias[i]`.
- `claveReinicio` sin `busqueda` crudo (usar los filtros ya debounced desde `uiState.filtros`).

- [ ] Test (commonTest) de `construirUiState` (hacerlo `internal`): radio 10 km excluye estación a 12 km; orden DISTANCIA ordena por distancia; sin ubicación cae a PRECIO.
- [ ] Commit `perf: debounce de busqueda y distancias precalculadas`.

### Task 4: Ubicación rápida

**Files:** Modify `androidMain/.../platform/Ubicacion.android.kt`, `iosMain/.../platform/Ubicacion.ios.kt`, `platform/Plataforma.kt`

- Android: primero `lastLocation`; si existe y tiene < 10 min, emitir ya. Después `getCurrentLocation(PRIORITY_HIGH_ACCURACY)` y emitir de nuevo solo si se movió > 300 m. El callback de `solicitar` puede llamarse hasta 2 veces (documentarlo en la interfaz).
- iOS: emitir `manager.location` si es reciente antes de `requestLocation()`.
- La lista no se reinicia si la segunda lectura está a < 300 m (evita el salto).

- [ ] Verificar en emulador: con ubicación fijada, la lista aparece ordenada "cerca de ti" sin pasar por "toda España".
- [ ] Commit `perf: ubicacion inicial desde ultima conocida`.

---

## Fase 2 — Mapas

### Task 5: Android osmdroid sin resets + teselas CARTO por tema

**Files:** Modify `androidMain/.../platform/Mapa.android.kt`

- `Configuration.getInstance().load(...)` una sola vez; user agent = packageName.
- Teselas: `XYTileSource("CartoVoyager", 0, 20, 256, ".png", arrayOf("https://a.basemaps.cartocdn.com/rastertiles/voyager/", "https://b.basemaps.cartocdn.com/rastertiles/voyager/"), "© OpenStreetMap © CARTO")`; en oscuro `.../dark_all/`. Elegir con `isSystemInDarkTheme()`.
- Centrar/zoom y crear el marcador en `factory` y en un `LaunchedEffect(latitud, longitud)`; `update` vacío → ya no se resetea con cada recomposición.
- Ciclo de vida: `LifecycleEventObserver` sobre `LocalLifecycleOwner` → `onResume/onPause`, `onDetach` en `onDispose`.
- Marcador tintado con `colorScheme.primary` (drawable vectorial de pin) en vez del icono por defecto de osmdroid.
- Atribución visible (obligatoria): pequeño texto glass en esquina inferior.

### Task 6: iOS MapKit sin resets

**Files:** Modify `iosMain/.../platform/Mapa.ios.kt`

- Import `androidx.compose.ui.viewinterop.UIKitView`.
- Configurar región + anotación en `factory`; recordar última coordenada y solo re-centrar si cambia.
- `mapView.overrideUserInterfaceStyle` sigue el tema.

- [ ] Verificar en emulador: hacer zoom/pan en el detalle, cambiar algo (volver de background) → el mapa no salta.
- [ ] Commit `fix(mapas): no resetear camara en recomposicion; teselas CARTO por tema`.

---

## Fase 3 — Rediseño

### Task 7: Tema HCT + Expressive

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/theme/Tema.kt`
- Create: `androidMain/.../ui/theme/ColorDinamico.android.kt`, `iosMain/.../ui/theme/ColorDinamico.ios.kt` (expect/actual que devuelve `ColorScheme?` dinámico o null)
- Modify: `App.kt`, `MainActivity.kt` (`enableEdgeToEdge()`), `AndroidManifest.xml` (`android:theme="@android:style/Theme.Material.NoActionBar"` + windowBackground transparente)

```kotlin
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TemaGasolineras(content: @Composable () -> Unit) {
    val oscuro = isSystemInDarkTheme()
    val esquema = colorDinamico(oscuro) ?: rememberDynamicColorScheme(
        seedColor = Color(0xFF00696D),          // verde petroleo; HCT genera las paletas tonales
        isDark = oscuro,
        style = PaletteStyle.Expressive,
        specVersion = ColorSpec.SpecVersion.SPEC_2025
    )
    MaterialExpressiveTheme(
        colorScheme = esquema,
        motionScheme = MotionScheme.expressive(),
        shapes = Shapes(                         // esquinas mas redondeadas, caracter Expressive
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(28.dp),
            extraLarge = RoundedCornerShape(36.dp)
        ),
        content = content
    )
}
```

- Colores semánticos extra derivados en HCT para precio barato / caro: `MaterialKolor` `Hct.from(…)` tono 40/80 de matiz verde (≈145°) y rojo (≈25°) con el mismo croma que `primary`, para que armonicen con la semilla (`Color.harmonize(primary)`).
- Si `MaterialExpressiveTheme` no fuese público en la versión de CMP elegida, fallback a `MaterialTheme(colorScheme, shapes, typography)` y usar solo los componentes Expressive disponibles.

- [ ] Commit `feat(ui): tema HCT con MaterialKolor y M3 Expressive`.

### Task 8: Lista — glass + Expressive

**Files:** Modify `ui/list/GasolinerasScreen.kt`, `ui/list/ListaPaginada.kt`; Create `ui/componentes/Glass.kt`

- `Glass.kt`: `Modifier.glass(state: HazeState)` = `hazeEffect(state, HazeMaterials.ultraThin(containerColor = colorScheme.surface))` + borde 1 dp `outlineVariant.copy(alpha = .4f)` + forma `extraLarge`. Un solo sitio para ajustar el efecto.
- La `LazyColumn` ocupa toda la pantalla con `Modifier.hazeSource(hazeState)` y `contentPadding` que incluye la altura de la cromería.
- Arriba, flotando y glass: `SearchBar`-like (TextField redondeado con icono Search) + fila de chips de combustible + línea de ubicación ("Cerca de ti · 10 km" con icono `MyLocation`).
- Abajo, flotando y glass: `HorizontalFloatingToolbar` (Expressive) con `ButtonGroup`/`ToggleButton` de orden (Barata · Cercana · Equilibrada) + botón `Tune` con badge de filtros activos que abre el sheet.
- Tarjeta de gasolinera: `ElevatedCard` con forma `large`; precio grande (`headlineSmall`, tabular) en una "píldora" `primaryContainer`; distancia y "24 h" como chips de asistencia; indicador de color barato/caro respecto a la mediana de los resultados (verde/rojo HCT de Task 7).
- Carga: `LoadingIndicator` (Expressive) en vez de `CircularProgressIndicator`; si hay datos y `actualizando`, `LinearWavyProgressIndicator` fino bajo la barra glass.
- Errores con datos en pantalla → `Snackbar`.
- Animaciones: `Modifier.animateItem()` en los items para que el reordenado se vea fluido.

### Task 9: Filtros sheet

**Files:** Modify `ui/list/FiltrosSheet.kt`

- Radio como `ButtonGroup` conectado (5 · 10 · 25 · 50 · Todas) en vez de chips.
- Slider de precio con el nuevo estilo Expressive (`Slider` con `SliderDefaults.Track` de pista gruesa).
- Contenedor del sheet con `containerColor = surfaceContainerLow` (sin glass: el sheet tapa contenido, la legibilidad manda).

### Task 10: Detalle — mapa a sangre + panel glass

**Files:** Modify `ui/detail/DetalleScreen.kt`

- Mapa ocupa ~45 % superior a sangre (bajo la status bar). Botón atrás circular glass flotando sobre el mapa (icono `ArrowBack`).
- Contenido en una hoja con esquinas superiores `extraLarge` que solapa 24 dp el mapa (`hazeSource` en el mapa no es posible —es una vista nativa—; aquí el "glass" se simula con `surfaceContainer` al 92 % + sombra; anotarlo).
- Precio del combustible seleccionado como hero (`displaySmall`) + comparación con la media provincial como barra/medidor con color HCT barato/caro.
- "Cómo llegar" como `ExtendedFloatingActionButton` (icono `Navigation`), forma Expressive.
- Lista de precios en `ListItem`s con divisores sutiles.

- [ ] Tras Tasks 8–10: `./gradlew :composeApp:assembleDebug`, instalar en emulador, capturas en claro y oscuro de lista, filtros y detalle.
- [ ] Commit `feat(ui): rediseno lista, filtros y detalle (expressive + glass)`.

---

## Verificación final

- [ ] `./gradlew :composeApp:testDebugUnitTest` → PASS.
- [ ] `./gradlew :composeApp:assembleDebug` → OK.
- [ ] Emulador Android: 1ª apertura (red) vs 2ª apertura (caché) — anotar tiempos hasta primer resultado (objetivo 2ª < 1 s).
- [ ] Escribir en la búsqueda rápido: sin tirones.
- [ ] Detalle: pan/zoom del mapa persiste; teselas cambian con modo oscuro.
- [ ] iOS: `./gradlew :composeApp:compileKotlinIosSimulatorArm64` (solo comprobable en Mac; no hay `.xcodeproj` — ver README).
- [ ] Actualizar README (caché, CARTO, tema).

## Fuera de alcance (a propósito)

- Mapa con todos los resultados / clusterización.
- MapLibre / mapas vectoriales.
- Koin u otra DI.
- Crear el `.xcodeproj` de iOS.

---

## Ejecucion (2026-10-13): desviaciones respecto al plan

- **Toolchain:** las versiones del plan ya no eran las actuales. Compose 1.12 exige AGP 9.1+, y Haze 2 /
  MaterialKolor 5 exigen compileSdk 37. Final: Kotlin 2.4.21, CMP 1.12.1, material3 1.12.0-alpha03,
  AGP 9.4.1 (con `android.builtInKotlin=false` / `android.newDsl=false`), Gradle 9.6. CMP 1.12 ya no publica
  `iosX64`: se elimina ese target.
- **Cache:** guardar el JSON crudo seguia costando ~6 s en abrir (release, emulador: 2,4 s de lectura y
  3,9 s de parseo). Se guarda el listado ya procesado en ProtoBuf: 2,0 MB frente a 12,2 MB, ~1,1 s hasta
  tener datos en el mismo emulador.
- **Mapas:** CARTO exige ya clave en todos sus estilos, y el servidor de OpenStreetMap devuelve 403
  ("App is not following tile usage policy"); el mapa original seguramente ya salia bloqueado. Se usa el
  mapa base del IGN (WMTS, CC BY 4.0, sin clave). El modo oscuro aplica un filtro de color.
- **Glass:** Haze 2 trae un `hazeGlass` con refraccion, pero es experimental; se usa `hazeBlur` + materiales.
- **Color dinamico del sistema (Android 12+):** descartado a proposito: la marca y los colores de precio
  barato/caro se derivan en HCT de la semilla, y el fondo de pantalla del usuario los romperia.
- **iOS:** no se puede compilar desde Windows; `Mapa.ios.kt` y `Ubicacion.ios.kt` no estan verificados.
