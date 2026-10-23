# Spike web con `wasmJs` (R3, 2026-10-23)

> Bloque R3 de `docs/hoja-de-ruta.md`. Plan: `docs/plans/2026-10-23-spike-web.md`. Rama `spike/web`, commits `7189b22`…`cf76eed` más el cierre de esta tarea. Datos en bruto: `docs/refactor/spikes/r3-compilacion-inicial.txt` (primera compilación), `docs/refactor/spikes/r3-segunda-pestana-consola.txt` (segunda pestaña), `docs/refactor/spikes/r3-mediciones.md` (tamaños, tiempos, rutas, accesibilidad, alojamiento) y las capturas `docs/refactor/spikes/r3-*.png`. Este informe interpreta esos datos y **no repite sus tablas**.
>
> **Etiquetas**: **VERIFICADO** = ejecutado en esta rama (con el commit o el fichero de datos que lo prueba); **DOCUMENTADO** = lo dice una fuente oficial citada en §13; **SUPUESTO** = deducido sin prueba directa; **OBSERVADO EN T5** = lo vio el agente de la Tarea 5 y no quedó registro en el repositorio (no reproducido en esta tarea).

## 0. Resumen y veredicto

**Sí: `:shared` compila para `wasmJs` y la app arranca y funciona en el navegador con el mismo `App()` y el mismo grafo de Koin que Android e iOS** (VERIFICADO, Chromium 155, `17c6f10`, `r3-mediciones.md` §2 y §4–§5). Android e iOS no se han roto: 424 tests de host ×3 con `--rerun-tasks`, detekt, puerta de iOS y `assembleDebug` en verde (verificación del cierre de D6, en el traspaso). **`wasmJsBrowserTest` pasa (378 tests, 0 fallos)**: tras la Tarea 8 daba 382 tests y 29 fallos porque cuatro clases de `commonTest` usaban el sistema de ficheros real de kotlinx-io, que no existe en el navegador; ya no lo usan (§1) y `check`/`build` incluyen la tarea. Hace falta Chrome sin cabeza en cualquier máquina o CI que ejecute `check`. El CI actual no lo lanza.

- **Funciona** (VERIFICADO): Explorar con el listado del Ministerio (≈12 MB por CORS), ficha, favoritas, coches, repostajes, GLP, la pantalla de ruta abre (sin mapa; la búsqueda y el cálculo de una ruta no se probaron), tema claro/oscuro con Expressive y MaterialKolor, dos paneles a 1440 px (un panel con hoja a 820 px), y persistencia tras recargar: Room 3 sobre OPFS (perfil activo, favorita) y DataStore sobre `localStorage` (tema).
- **Hizo falta tocar código común** solo donde web lo obliga: `sqlite-bundled` y `Dispatchers.IO` fuera de `commonMain`, D2 (lectura inicial de ajustes inyectable), D3 (caché de precios detrás de `PriceCache`) y un fallo **nuestro** que solo salía en web (`stringArrayResource` vacío en la primera composición). Detalle en §3.
- **Reservas**:
  1. Kotlin/Wasm y Compose para web son **Beta** (DOCUMENTADO).
  2. **Una sola pestaña** puede abrir la base (VFS `opfs-sahpool`); la segunda arranca sin datos de usuario y sin avisar (VERIFICADO, `r3-segunda-pestana-consola.txt`).
  3. **Peso**: 17,9 MB sin comprimir en la primera carga, 6,1 MB con gzip y 4,7 MB con brotli (cálculo local); lista visible a ~6,1 s en un PC potente y ~19 s con la CPU ralentizada ×4 (VERIFICADO, `r3-mediciones.md` §1–§2).
  4. **Sin historial del navegador**: «atrás» saca de la app y recargar pierde la pila (VERIFICADO; D4).
  5. **Sin mapa, ubicación, alertas ni anuncios** en web (los `actual` son mínimos, §2).
  6. **HTTPS obligatorio** para tener persistencia (VERIFICADO).
  7. **Solo se probó Chromium**.

**Veredicto: viable para R7** con `wasmJs`, a condición de resolver antes de publicar el aviso de la segunda pestaña, el «atrás» del navegador y el alojamiento con compresión (§11 y §12).

## 1. Qué compila y qué no (antes y después)

| Momento | `:shared:compileKotlinWasmJs` | Fuente |
|---|---|---|
| Tras añadir el target (`aa6af69`) | **Falla solo por 15 `expect` sin `actual`** (`platformModule`, `platformEngine`, los cuatro de anuncios, alertas, ubicación, los dos mapas, navegador, barras del sistema, «atrás», compartir y `runBlockingAtStartup`). La resolución de dependencias **no falla**: todas las transitivas publican `wasm-js`. `kspKotlinWasmJs` **genera** `AppDatabase_Impl` y `AppDatabaseConstructor`. Ningún error de API ausente en común: los dos problemas previsibles (`sqlite-bundled`, `Dispatchers.IO`) ya se habían quitado en `7189b22` | VERIFICADO, `r3-compilacion-inicial.txt` |
| Tras los `actual` (`0192b00`) | **Compila**, con `allWarningsAsErrors` activo y sin bajar ningún aviso para el target | VERIFICADO |
| Al cierre (Tarea 8) | Compila; `:shared:wasmJsBrowserDevelopmentExecutableDistribution` se genera (webpack «compiled with 3 warnings», los de §11.2) y `:shared:compileTestKotlinWasmJs` también compila | VERIFICADO; comandos en `docs/handoff/2026-10-23-spike-web.md` |

Efectos secundarios del target (VERIFICADO en `aa6af69`/`ef9fccc`, comprobado de nuevo en la Tarea 8):

- `check`, `build` y `allTests` incluyen ahora `wasmJsBrowserTest` y `wasmJsTest` (VERIFICADO con `:shared:check --dry-run` en la Tarea 8): los tests de `commonTest` compilados a wasm y ejecutados con Karma en un navegador.
- **Ejecutado en la Tarea 8** (VERIFICADO): `:shared:wasmJsBrowserTest` encuentra Chrome sin cabeza en este PC y daba **382 tests, 29 fallos**, todos con `UnsupportedOperationException: Module os cannot be imported in this environment`, es decir, `SystemFileSystem`/`SystemTemporaryDirectory` de kotlinx-io no existen en el navegador (lo que el informe 18 daba como documentado para `js`, comprobado en `wasmJs`). Fallaban `StationCacheTest` (4), `StationGasPricesTest` (4), `StationRepositoryTest` (6) y `ExploreViewModelCharacterizationTest` (15, a través de `testing/SeededRepository`), que creaban un directorio temporal real para la caché.
- **Corregido (D6, VERIFICADO)**: `StationCacheTest`, que prueba la caché de ficheros en sí, se movió sin cambios a `androidHostTest` (mismo paquete); `StationGasPricesTest`, `StationRepositoryTest` y `SeededRepository` usan ahora `FakePriceCache` (en memoria; el caso «caché vencida» pone `staleEntries = true` en lugar de avanzar el reloj, y el vencimiento por TTL sigue cubierto por `StationCacheTest`). Ninguna aserción se borró ni se debilitó. `commonTest` ya no contiene ningún uso de `SystemFileSystem`. Resultado: **`:shared:wasmJsBrowserTest` = 378 tests, 0 fallos** (los 382 menos los 4 movidos, que siguen corriendo en la JVM). `check` y `build` quedan en verde; necesitan Chrome sin cabeza para Karma (en una máquina o CI sin él, SUPUESTO que `wasmJsBrowserTest` falle por no encontrar navegador).
- El CI (`.github/workflows/ci.yml`) llama a tareas concretas (`:shared:detekt :shared:testAndroidHostTest :androidApp:assembleDebug`), no a `check` ni a `build`, así que **no le afecta**.
- La primera ejecución descarga la cadena de herramientas de JS del plugin de Kotlin (Node.js, Yarn) y, en producción, Binaryen `version_130` en `~/.gradle/binaryen/` (`r3-mediciones.md`, «Condiciones»). No son dependencias del proyecto.
- `kotlin-js-store/wasm/yarn.lock` queda versionado (`ef9fccc`).
- `detekt.source` incluye `src/wasmJsMain/kotlin` (`aa6af69`).

## 2. Los 15 `expect` y su `actual` de `wasmJs`

Todos en `shared/src/wasmJsMain/kotlin/com/example/gasolineras/` (`0192b00`, `ef9fccc`). La columna «R5» es la pieza de la evaluación de R5 a la que pertenece (`docs/hoja-de-ruta.md`, R5: mapa, notificaciones y alertas, anuncios, widget, ubicación, compartir/abrir enlaces, ficheros).

| `expect` (fichero común) | `actual` de web | Qué hace | Qué le falta para R7 | R5 |
|---|---|---|---|---|
| `platformModule` (`core/di/Modules.kt`) | `core/di/Modules.wasmJs.kt` | `Storage<Preferences>` = `WebLocalStorage`; `PriceCache` = `NoPriceCache`; `RoomDatabase.Builder` con `WebWorkerSQLiteDriver(createWorker())` y sin contexto de consultas propio. No enlaza `AppDirectories` (nadie lo pide desde `2a19d30`) | Aviso de segunda pestaña (D8), caché de precios (D9), quizá `TRUNCATE` (§4.1) | ficheros |
| `platformEngine` (`core/network/HttpClientFactory.kt`) | `core/network/PlatformEngine.wasmJs.kt` | `Js.create()` (Fetch) | Nada para lo probado; el tiempo total de 90 s no se ha comprobado (§10) | — (ya es biblioteca: Ktor) |
| `adsAvailable` (`core/platform/Ads.kt`) | `core/platform/Ads.wasmJs.kt` | `false` | Nada: R7 va sin anuncios (R12f, condicional) | anuncios |
| `BannerAd` | ídem | no pinta nada | Nada (R12c lo saca del contrato) | anuncios |
| `NativeAdSlot` | ídem | no pinta nada | Nada | anuncios |
| `rememberAdsPrivacy` | ídem | `null` (sin entrada de privacidad de anuncios) | Nada | anuncios |
| `rememberAlertsControl` (`core/platform/Alerts.kt`) | `core/platform/Alerts.wasmJs.kt` | `available = false`; el permiso nunca se concede | Nada: R7 va sin alertas | notificaciones y alertas |
| `rememberLocationService` (`core/platform/Platform.kt`) | `core/platform/Location.wasmJs.kt` | siempre `LocationResult.Unavailable` | **Sí**: «cerca de mí» y la ruta desde la posición necesitan la geolocalización del navegador (exige HTTPS, SUPUESTO por ser API de contexto seguro) | ubicación |
| `SingleStationMap` | `core/platform/Map.wasmJs.kt` | texto «El mapa aún no está disponible en la versión web» (recurso `map_unavailable_web`) | **Sí**: mapa web | mapa |
| `StationsMap` | ídem | el mismo texto | **Sí**: mapa web (la hoja de Explorar y la ruta se apoyan en él) | mapa |
| `rememberBrowser` | `core/platform/Browser.wasmJs.kt` | `window.open` de Google Maps con destino, en otra pestaña | Probado solo en código; abrirlo desde la ficha **sin probar** | compartir/abrir enlaces |
| `ApplySystemBars` | `core/platform/SystemBars.wasmJs.kt` | nada | Opcional: `<meta name="theme-color">` (SUPUESTO) | — |
| `HandleBack` | `core/platform/BackHandler.wasmJs.kt` | nada | **Sí**: ver §7 y D10 | — (navegación) |
| `rememberShare` | `core/platform/Share.wasmJs.kt` | `navigator.share` si existe; si el usuario cierra la hoja, la promesa rechazada se ignora; sin `navigator.share` no hace nada | Alternativa sin Web Share (copiar al portapapeles); **sin probar** en el navegador | compartir/abrir enlaces |
| `runBlockingAtStartup` (`core/utils/Blocking.kt`) | `core/utils/Blocking.wasmJs.kt` | devuelve el valor por defecto (D2) | Nada | — |
| *(16.º)* `AppDatabaseConstructor` | generado por `kspWasmJs` | | Nada | — |

## 3. Cambios en código común y por qué

| Commit | Cambio | Por qué lo obliga web |
|---|---|---|
| `7189b22` | `getRoomDatabase` ya no fija `BundledSQLiteDriver` ni `Dispatchers.IO`; cada plataforma los pone en su builder y `sqlite-bundled` pasa a `androidMain`/`iosMain` | `sqlite-bundled` no publica `wasm-js` y `Dispatchers.IO` no existe en wasm (informe 18, §4). Movimiento mecánico, sin test nuevo (`AGENTS.md` §7) |
| `aa6af69` | Target `wasmJs`, `kspWasmJs`, `ktor-client-js` y `sqlite-web` en `wasmJsMain`, `detekt.source` | El propio target |
| `9083ce5` | `runBlockingAtStartup(default, block)` y `UserPreferencesRepositoryImpl(startupRead = …)` | D2: el navegador no puede bloquear su único hilo. Android e iOS siguen bloqueando (`UserPreferencesRepositoryTest` intacto); test nuevo `UserPreferencesStartupReadTest` |
| `89a3ebe`, `420c650` | `PriceCache` (interfaz) con `StationCache` (ficheros) y `NoPriceCache`; se enlaza en el `platformModule` de cada plataforma, no en `coreModule` | D3: `SystemFileSystem` de kotlinx-io falla en el navegador; enlazarlo por plataforma evita sobrescribir definiciones de Koin. Tests `PriceCacheTest` y `FakePriceCache` |
| `2a19d30` | `AppDirectories` deja de ser tipo externo del grafo común | Web no tiene directorios y ya nadie común los pide |
| `1da18f0` | `ArchitectureTest` lee también `wasmJsMain` y prohíbe `kotlinx.browser`, `org.w3c` y `org.khronos` en `commonMain`; el JavaScript en línea (`js("…")`) no cuenta como texto de usuario | Que las reglas de capas, cancelación y textos valgan también para web |
| `0192b00` | Recurso `map_unavailable_web` | Texto del marcador de posición del mapa (sin literales en la UI) |
| `1544296` | `List<String>.itemOrBlank` (`core/ui/StringArrays.kt`) en `BestDay` y `RefuelStatsSection`, con test | **Fallo nuestro**: en web `stringArrayResource` devuelve una lista vacía hasta que llegan las cadenas (Compose Resources las carga de forma asíncrona en web y bloqueando en Android/iOS) y `BestDaySkeleton` lanzaba `IndexOutOfBoundsException` al abrir la ficha |

## 4. Bibliotecas en el navegador

### 4.1 Room 3 + `sqlite-web` + worker propio

- **Cómo**: `WebWorkerSQLiteDriver` habla con un worker que aporta el proyecto: el paquete npm local `shared/sqlite-web-worker` (`worker.js` adaptado del worker de pruebas de AndroidX, Apache-2.0, con cabecera y aviso de modificación; `@sqlite.org/sqlite-wasm` fijado a `3.53.4-build2`). Webpack lo empaqueta a partir del especificador `sqlite-web-worker/worker.js` (VERIFICADO, `ef9fccc`).
- **VFS `opfs-sahpool`** en vez de `opfs`: no necesita `SharedArrayBuffer`, así que la página **no necesita COOP/COEP** (DOCUMENTADO en la guía de persistencia de SQLite Wasm; VERIFICADO: todo funcionó sin esas cabeceras, `r3-mediciones.md` §7).
- **Persistencia y transacciones** (VERIFICADO, Tarea 6 y `r3-mediciones.md` §4): el perfil activo, la favorita y el tema sobreviven a recargar y a «atrás/adelante»; `insertAndActivate` y `toggle` dejan el estado correcto.
- **Una sola pestaña** (VERIFICADO, `r3-segunda-pestana-consola.txt`): con la primera pestaña abierta, la segunda no puede crear los *access handles* (`NoModificationAllowedError`); el worker responde con un error claro, Room lanza `SQLiteException`, las lecturas registran `AppError.StorageFailure` y dan su valor de reserva, y **la app no se cae ni avisa**. DOCUMENTADO: sahpool «no admite varias conexiones simultáneas a la misma base», inicializarlo en una segunda pestaña «fallará», y desde la 3.50 existe `pauseVfs()` para una concurrencia cooperativa.
- **Sin HTTPS** (VERIFICADO, `r3-mediciones.md` §7): sin contexto seguro no hay OPFS; Room falla al arrancar con un mensaje claro y la lista y `localStorage` siguen funcionando.
- **WAL** (HALLAZGO, medido en el navegador por la Tarea 5; sin registro en el repositorio): con `opfs-sahpool` WAL cae a `delete`: `PRAGMA journal_mode=WAL` devuelve `delete` y `PRAGMA journal_mode=TRUNCATE` devuelve `truncate`. Room pide WAL y no se entera. Sugerencia para R7: fijar `JournalMode.TRUNCATE` en el builder de web (no se aplicó porque no hubo errores). DOCUMENTADO: en Wasm, WAL exige `locking_mode=exclusive` justo tras abrir y **no aporta concurrencia**; a sahpool puede darle «una ligera mejora de rendimiento».
- **`Long` como `Double`** (HALLAZGO, leído en el código del controlador `sqlite-web` 2.7.1; no ejecutado): el controlador manda los `Long` al worker como `Double`, lo que corrompe valores por encima de 2^53. Hoy no afecta: los ids son `String` y las marcas de tiempo están en milisegundos, muy por debajo de 2^53.
- **Migración destructiva**: `fallbackToDestructiveMigration` está en el builder común, pero **no se ha probado** un cambio real de versión en web (§10).
- **Riesgo de la versión de SQLite** (DOCUMENTADO): la guía de persistencia avisa de «un fallo latente de bloqueo en versiones anteriores a la 3.54» que puede corromper la base cuando hay **varias conexiones en el mismo hilo** con sahpool. Usamos `3.53.4-build2`. Las notas de Room 3.0.0-alpha04 restringen web a **un único pool de conexión** (DOCUMENTADO), con lo que el fallo no debería aplicar; queda **sin verificar** solo que esa restricción siga vigente en la etiqueta 3.0.3 (cuántos `open` recibe nuestro worker). Es un argumento concreto para subir a `3.54.1-build1` (D12).

### 4.2 DataStore

`WebLocalStorage(PreferencesSerializer, name = PREFERENCES_FILE_NAME)` (VERIFICADO): el tema persiste; en `localStorage` quedan `user_preferences.preferences_pb` (en base64) y su clave de versión (`r3-mediciones.md` §4). Con D2, el primer fotograma usa los valores por defecto (tema del sistema) y la lectura real llega después; `index.html` pinta el fondo de la superficie del tema según `prefers-color-scheme` para que no haya destello blanco. **Sin medir**: el cambio visible cuando el tema guardado no coincide con el del sistema (oscuro guardado con sistema claro, por ejemplo).

### 4.3 Ktor (`ktor-client-js`)

Motor Fetch (VERIFICADO): descarga el listado completo del Ministerio (12 105 351 B en ~2,0 s) Photon y OSRM **no se han llamado desde la app** (la pantalla de ruta abre, `r3-mediciones.md` §5; su CORS se comprobó en R2 por cabeceras). DOCUMENTADO (informe 18): el motor Js solo respeta el tiempo **total** de `HttpTimeout`; `createHttpClient` fija también los de conexión y socket, que en web no tienen efecto y no dieron error. El vencimiento a los 90 s **no se ha provocado**. Ktor aporta además el aviso 3 de webpack (importación dinámica, §11.2).

### 4.4 Koin y su plugin de compilador

`initKoin()` en `commonMain` sirve igual para web (`Main.kt`, `17c6f10`); `compileKotlinWasmJs` compila con el plugin aplicado y la app resuelve todo el grafo al arrancar (VERIFICADO). Que el plugin **valide** el grafo también al compilar para wasm es SUPUESTO (README: JS/WASM admitidos con DSL). `verify()` sigue siendo solo JVM.

### 4.5 Navigation 3

Las ocho rutas abren y no se vio ningún choque de `contentKey` (VERIFICADO por la interfaz, sin inspeccionar los valores; `r3-mediciones.md` §5). Historial y «atrás»: §7.

### 4.6 Compose Resources, Haze, MaterialKolor, Kermit

- **Compose Resources**: textos y logotipos cargan; dos diferencias de web (VERIFICADO): carga **asíncrona** (el fallo de `stringArrayResource` de §3) y el error de consola no bloqueante «Accessing memory via wasmExports is deprecated», que provoca `copyArrayBufferToWasmMemory` de `components-resources` 1.12.2 (`r3-mediciones.md` §3).
- **Haze** compila y pinta sin errores; el desenfoque **no se pudo valorar** (detrás solo hay el marcador del mapa). **MaterialKolor** y el tema Expressive se ven coherentes en claro y oscuro a tres anchos (capturas `r3-explorar-*`, `r3-ficha-*`; comparación a simple vista, no contra Android).
- **Kermit**: los registros de la app salen en la consola del navegador con su etiqueta, p. ej. `(Database)` (VERIFICADO, `r3-segunda-pestana-consola.txt`).
- **skiko** emite dos avisos `WebGL: INVALID_ENUM … WEBGL_debug_renderer_info` sin efecto visible (VERIFICADO).

### 4.7 kotlinx-datetime

La zona `SYSTEM` se acepta (D5). `@js-joda/core` 3.2.0 aparece en `kotlin-js-store/wasm/yarn.lock`; que lo traiga kotlinx-datetime es SUPUESTO.

## 5. Tamaño y arranque

Cifras completas en `r3-mediciones.md` §1–§2 (build de producción con Binaryen, Chromium 155, Intel i9-10900X, servidor local sin compresión). Resumen:

- **Primera carga**: 17 902 652 B sin comprimir; **6 148 786 B con gzip -6** y **4 726 880 B con brotli -q 11** (cálculo local, no medido con un servidor que comprima). El total de la distribución sin `.map` es 18 214 642 B (6 303 134 gzip; 4 872 229 brotli).
- **Ficheros mayores**: `skiko.wasm` 8,6 MB (no lo optimiza Binaryen); wasm de la app 7,6 MB en producción frente a 34,3 MB en desarrollo; `sqlite3.wasm` 0,87 MB.
- **Tiempos** (mediana de tres cargas en frío): FCP 592 ms; la petición al Ministerio empieza a los 635 ms (no antes del primer fotograma de Compose); respuesta completa a los ~3,1 s; **lista visible a ~6,1 s**, de los que ~3,0 s son análisis, filtrado y composición (cota superior). Con la CPU ×4 (una carga, indicativa): FCP 2,4 s y lista a ~19 s.
- **Datos externos**: el Ministerio no comprime (12,1 MB de JSON por carga) y responde `Cache-Control: private` sin `max-age`, `ETag` ni `Last-Modified`, así que la caché HTTP del navegador no lo reutiliza (SUPUESTO sobre la reutilización; las cabeceras están VERIFICADAS). Con `NoPriceCache`, **cada sesión descarga ≈12 MB** y vuelve a analizarlos.

## 6. Alojamiento, navegadores y HTTPS

Requisitos VERIFICADOS o DOCUMENTADOS (`r3-mediciones.md` §7–§8):

| Requisito | Estado |
|---|---|
| HTTPS (contexto seguro) para OPFS | VERIFICADO sin él falla Room; DOCUMENTADO (MDN, `getDirectory`) |
| `Content-Type: application/wasm` | DOCUMENTADO: `instantiateStreaming` lo exige y el cargador de la app no tiene alternativa; servir otro tipo **sin probar** |
| Compresión gzip o brotli de `.wasm` y `.js` | Recomendado por las cifras de §5 |
| COOP/COEP | **No hacen falta** (VERIFICADO con sahpool) |
| Caché | `immutable` solo para los nombres con hash de contenido (los tres `.wasm` y `d976…js`); `no-cache` para `index.html`, `shared.js`, los trozos numerados y `composeResources/` |
| Mapas de fuentes | 3,5 MB de `.map`: decidir si se publican |

**Navegadores**: solo se probó Chromium 155 de Playwright (Firefox y WebKit no están instalados). DOCUMENTADO (Kotlin): por defecto, Chrome/Edge y derivados de Chromium 119, Firefox 120 y Safari 18.2; versiones anteriores de Safari «no compatibles». Kotlin/Wasm sigue en Beta. sahpool funciona según SQLite desde Safari 16.4, así que el límite lo pone Kotlin/Wasm, no SQLite (DOCUMENTADO).

Proveedores concretos (GitHub Pages, Netlify, Firebase Hosting, Cloudflare Pages…): tipos MIME, compresión y cabeceras propias **sin verificar** (D11).

## 7. Navigation 3: historial del navegador y `HandleBack`

**Afecta: sí.** VERIFICADO (`r3-mediciones.md` §5):

- La app no añade entradas al historial: el «atrás» del navegador sale de la app (a la página anterior) y «adelante» la arranca de cero en Explorar. Recargar desde cualquier pantalla vuelve a Explorar. Los datos persisten; la pila se pierde (D4 confirmada).
- **Escape** saca la última entrada de la pila de Navigation 3 (Editor → Garaje → Explorar), pero **no cierra** lo que depende de `HandleBack`: la ficha del panel derecho en dos paneles y la ficha dentro de la hoja en el móvil. Cierra la hoja modal de Ajustes (con el fallo de accesibilidad de §8). Qué componente atiende Escape no se ha comprobado en el código de la biblioteca.
- El botón «atrás» del ratón: SUPUESTO que equivale al del navegador.

**Novedad respecto al informe 18** (VERIFICADO el 2026-10-23 en la API de YouTrack y en las notas de versión): **CMP-8924 («Integrate Browser History with Nav3») está cerrada desde el 2026-08-31 con estado «Answered», sin arreglo**: JetBrains dice que el trabajo lo hace Google en `androidx.navigationevent` (`BrowserInput.wasmJs.kt`). Las notas de `navigationevent` recogen en la **1.2.0-alpha03** «hacer `BrowserInput` público en los targets `wasmJs` como API experimental», y la **1.2.0 es estable desde el 2026-10-07**. Nuestro árbol resuelve **`navigationevent` 1.1.1** en `wasmJsCompileClasspath` (VERIFICADO con `:shared:dependencies` en la Tarea 8), anterior a `BrowserInput`. Por tanto «esperar a CMP-8924» ya no es una opción: las opciones reales están en D10.

## 8. Accesibilidad y entrada

VERIFICADO con Playwright (`r3-mediciones.md` §6); **ningún lector de pantalla real**.

- Compose web expone un árbol de accesibilidad en el DOM con botones bien etiquetados, listas, encabezados y campos de texto.
- **Fallos**: (1) el campo de búsqueda es un `textbox` **sin nombre accesible**; (2) tras cerrar con Escape la hoja modal de Ajustes, el árbol se queda con los 8 nodos de la hoja hasta recargar (reproducido dos veces; con el botón «Cerrar hoja» sin probar); (3) el `canvas` intercepta los clics sobre los nodos (afecta a la automatización, no al usuario).
- **Teclado**: Tab recorre la lista con foco visible y Enter abre la ficha; se escribe bien en los campos. **Ratón**: la rueda primero despliega la hoja y luego desplaza la lista. **Selección de texto**: no hay (como en móvil). **Táctil**: sin probar.

## 9. Riesgos

1. **Beta** (DOCUMENTADO): Kotlin/Wasm y Compose para web; API como `ComposeViewport` siguen siendo experimentales (`@OptIn` en `Main.kt`). Una subida de Kotlin o de CMP puede romper web sin tocar Android ni iOS.
2. **Una sola pestaña con sahpool** (VERIFICADO): la segunda pestaña trabaja sin datos de usuario y sin avisar; las escrituras fallan con `StorageFailure`. Encaja con R4b, pero el mensaje genérico no explica la causa (D8).
3. **`Long` → `Double`** en el controlador 2.7.1 (HALLAZGO, leído en el código): corrupción silenciosa por encima de 2^53 si algún día se guarda un entero así; hoy no afecta (ids `String`, marcas en ms).
   - **WAL cae a `delete` con sahpool** (HALLAZGO, medido en T5: `PRAGMA journal_mode=WAL` devuelve `delete`, `TRUNCATE` devuelve `truncate`): sin impacto observado; para R7, `JournalMode.TRUNCATE` en el builder de web.
4. **SQLite Wasm anterior a 3.54** (DOCUMENTADO): fallo latente de bloqueo con varias conexiones en el mismo hilo (§4.1). Room 3.0.0-alpha04 restringe web a un único pool de conexión (DOCUMENTADO), así que probablemente no aplica; sin verificar que siga vigente en 3.0.3.
5. **Ministerio sin compresión ni caché** (VERIFICADO): ≈12 MB y ~5 s de descarga y análisis en cada sesión en un PC; mucho más en móvil (D9).
6. **skiko de 8,6 MB** (VERIFICADO): es el fichero más grande y no depende de nosotros.
7. **La carga empieza tras el primer fotograma** (VERIFICADO): la petición al Ministerio sale a los ~635 ms; adelantarla exigiría pedirla antes de Compose (SUPUESTO que se gane ese margen).
8. **CPU lenta** (VERIFICADO, indicativo): ~19 s hasta la lista con la CPU ×4; no se ha medido en un móvil real.
9. **Worker propio**: mantenemos `worker.js` (211 líneas) y la versión fijada de `@sqlite.org/sqlite-wasm`; las actualizaciones de seguridad de SQLite no llegan solas.
10. **`wasmJsBrowserTest` dentro de `check`/`build`** (VERIFICADO): tras D6 **pasa** (378 tests, 0 fallos) y `check`/`build` quedan en verde, pero necesitan un navegador para Karma: cualquier CI o máquina que ejecute `check` debe tener Chrome sin cabeza (en este PC lo encontró; en una máquina sin él, SUPUESTO que falle por otra causa). El CI actual no lo lanza.
11. **Accesibilidad**: los dos fallos de §8; el de Escape deja la pantalla inaccesible para un lector de pantalla hasta recargar (SUPUESTO que un lector real se comporte como la snapshot de Playwright).
12. **Avisos de consola y de webpack** heredados de bibliotecas (§11.2): ruido, no fallos; pueden ocultar avisos nuevos.

## 10. Lo que no se pudo verificar

- **Firefox, Safari/WebKit**, Edge y Chrome fuera de Playwright; móviles reales, táctil y lectores de pantalla.
- **Servidor con compresión** y proveedores de alojamiento concretos; servir el wasm con un tipo MIME incorrecto.
- **Migración destructiva** en web con un cambio real de versión de esquema.
- **El vencimiento de `HttpTimeout`** (90 s) con el motor Js.
- **Buscar un destino (Photon) y calcular una ruta (OSRM)** desde la app en el navegador; tampoco las teselas del IGN (no hay mapa).
- Que la restricción de Room en web a un único pool de conexión (DOCUMENTADA en las notas de 3.0.0-alpha04) siga vigente en la etiqueta 3.0.3, y por tanto que el fallo de bloqueo con varias conexiones de SQLite Wasm anterior a 3.54 no aplique (§4.1).
- El cambio de tema visible con D2 cuando el tema guardado difiere del del sistema.
- `rememberShare` y `rememberBrowser` pulsados en el navegador; `ProfileEditor(startBifuel = true)`.
- El desenfoque de Haze sobre un mapa real.
- Qué componente atiende Escape; los valores reales de `contentKey`.
- Los hallazgos de la Tarea 5 (WAL → `delete`, medido en el navegador; `Long` → `Double`, leído en el código del controlador) no se han reproducido en esta tarea.

## 11. Recomendación

### 11.1 Para R7

**Seguir con `wasmJs`.** Orden de trabajo propuesto (cada punto, un PR o un paso del plan de R7):

1. **Integrar `spike/web`** en `master` según D6 (con A, el arreglo previo de los 29 tests de `commonTest` ya está hecho) y decidir D7–D12.
2. **R4b antes de R7** (aviso de lectura fallida): la segunda pestaña es su caso real en web; añadir el aviso específico de D8.
3. **Arreglos baratos detectados aquí**, con test cuando haya lógica: nombre accesible del campo de búsqueda (recurso de texto); «atrás» del navegador según D10 (incluido que `HandleBack` cierre la ficha en dos paneles y en la hoja); fijar `TRUNCATE` en el builder de web **solo si** se mide alguna ventaja o aparece un error (hoy no hay ninguno).
4. **Ubicación** con la geolocalización del navegador (R5 decide si con biblioteca o `actual` propio).
5. **Caché de precios** según D9.
6. **Mapa web** según R5/R10.
7. **Alojamiento** según D11, con la lista de requisitos de §6 comprobada en el proveedor elegido.
8. **Probar Firefox y WebKit** (instalar los navegadores de Playwright pide permiso de descarga) y un móvil real antes de publicar.

### 11.2 Ruido conocido: qué hacer

- **Avisos de webpack** (5 en producción): los 3 «Critical dependency» vienen de sqlite-wasm (código del VFS `opfs` que no usamos) y de la importación dinámica de Ktor; los 2 de tamaño son del modo producción. **Dejarlos** y anotarlos; silenciar los de tamaño con un `webpack.config.d` solo si molestan (SUPUESTO que baste).
- **`330.js`** (~210 KB, `sqlite3-worker1.mjs`): se empaqueta pero **no se descarga** en ninguna carga; solo ocupa sitio en el alojamiento. Dejarlo.
- **Error «wasmExports is deprecated»**: es de `components-resources` 1.12.2; desaparecerá al subir CMP. Dejarlo.
- **`TRUNCATE`**: ver el punto 3 de §11.1.
- **Escape y la hoja de Ajustes**: reproducirlo con la siguiente versión de CMP antes de buscar un rodeo propio.

### 11.3 Para R5

| Pieza | Propuesta de partida para R5 |
|---|---|
| Motor HTTP | Ya es biblioteca (Ktor): no hay nada que evaluar |
| Ajustes, base de datos | Ya son biblioteca (DataStore, Room); en web solo cambian el almacenamiento y el controlador en `platformModule` |
| Caché de precios (ficheros) | Interfaz propia (`PriceCache`) con implementación por plataforma; en web, OPFS o nada (D9) |
| Mapa | Candidato a biblioteca multiplataforma (decisión D20 del brain: spike de MapLibre Compose o MapKit); web es el caso que más lo justifica |
| Ubicación | Interfaz propia con `actual` por plataforma o biblioteca: R5 compara; en web es `navigator.geolocation` |
| Abrir enlaces, compartir | Probablemente basta Compose (`LocalUriHandler`, portapapeles) más `navigator.share`: SUPUESTO, R5 lo comprueba |
| «Atrás» del navegador | Específico de web: D10 |
| Alertas, widget | Sin web en R7: los `actual` se quedan como no disponibles |
| Anuncios | Sin web (R12f, condicional) |
| Barras del sistema, lectura bloqueante | Específicos de plataforma y ya resueltos en web (no-op y D2) |

## 12. Decisiones para el usuario

Numeración a continuación de D1–D5 del informe 18. En cada una, la recomendada va al final con su razón. **Ninguna se ha aplicado en el código**, salvo el paso previo de D6 (los tests de ficheros, ya movidos): el spike deja el código tal como está descrito arriba. En la documentación, `AGENTS.md` ya lista los comandos de web (lo pedía el plan) y su §7 añade la regla de que `commonTest` no use ficheros reales, que es cierta desde el arreglo de D6 (con B o C, basta con borrar esa frase).

**D6. ¿El target `wasmJs` entra en `master` tal cual?**
- A) **Sí, tal cual.** A favor: R7 parte de algo que funciona; `compileKotlinWasmJs` y `ArchitectureTest` detectan pronto un `expect` nuevo sin `actual` web o un import de navegador en común; los cambios comunes (D2, D3, `sqlite-bundled`) ya están probados en Android e iOS. En contra: `check` y `build` necesitan un navegador (Chrome sin cabeza) para Karma en cualquier CI o máquina que los ejecute (los 29 tests que fallaban por usar ficheros reales ya están arreglados, §1); la primera compilación descarga Node, Yarn y Binaryen; cada `expect` nuevo pide también un `actual` de web; el CI no se ve afectado porque lanza tareas concretas.
- B) **Sí, pero detrás de una propiedad de Gradle** (`-Pweb`), apagado por defecto. A favor: Android e iOS compilan como antes y nadie descarga la cadena de JS sin querer. En contra: lógica de build nueva; `wasmJsMain` se pudre sin que nadie lo note (un `expect` nuevo rompe web en silencio), justo lo que la opción A detecta.
- C) **En una rama aparte de larga duración.** A favor: `master` no cambia. En contra: divergencia con cada bloque que toque `expect`, `platformModule` o `AppDatabase` (R4b, R6c, R12b…); los cambios comunes ya probados se quedarían fuera o habría que separarlos.
- **Recomendada: A.** El paso previo ya está hecho en esta rama (2026-10-23, VERIFICADO): `StationCacheTest` vive en `androidHostTest`; `StationGasPricesTest`, `StationRepositoryTest` y `SeededRepository` usan `FakePriceCache`; `commonTest` no usa `SystemFileSystem`; `:shared:wasmJsBrowserTest` da 378 tests y 0 fallos, y `check`/`build` quedan en verde (§1). Además, `:shared:compileKotlinWasmJs` entra en la tabla «Compilar y verificar» de `AGENTS.md` (hecho en esta rama). Razón: el coste de A es tiempo de compilación y un Chrome sin cabeza donde se ejecute `check`; el de B y C es que web se rompa sin aviso antes de R7. **Decisión del usuario (2026-10-23): A.** El target `wasmJs` entra en `master` tal cual; no hace falta cambiar código en esta rama.

**D7. ¿Solo `wasmJs` o también `js`?**
- A) **Solo `wasmJs`.** A favor: una sola salida, la que se ha probado; Compose y Room publican para ella. En contra: Safari anterior a 18.2 no la ejecuta (DOCUMENTADO).
- B) **También `js`.** A favor: más navegadores antiguos. En contra: duplica compilación, pruebas y tamaño; no se ha probado; el `contentKey` por nombre simple de Navigation 3 está documentado como riesgo en `js`.
- C) **Decidir con datos de uso tras publicar.** A favor: se decide con tráfico real. En contra: si hace falta, llega tarde para los primeros usuarios.
- **Recomendada: A** (ya era la del informe 18): el spike demuestra `wasmJs` y `js` es una superficie entera más sin datos que la justifiquen; reabrir con C si las estadísticas lo piden.

**D8. Persistencia con varias pestañas (`opfs-sahpool` admite una).**
- A) **Aceptarlo** y que R4b muestre su aviso genérico de lectura fallida. A favor: cero trabajo extra. En contra: el mensaje no dice que la causa es otra pestaña; en la segunda pestaña los cambios no se guardan.
- B) **Detectarlo y avisar** («La app ya está abierta en otra pestaña; ciérrala para guardar cambios»), por ejemplo con la API Web Locks o `BroadcastChannel` desde un `actual` de web, sin dependencias (SUPUESTO que baste). A favor: claro para el usuario y barato. En contra: sigue sin permitir dos pestañas útiles.
- C) **Concurrencia real**: `pauseVfs()` de sahpool (3.50+, cooperativa), un `SharedWorker` que sirva la base a todas las pestañas, o el VFS `opfs` (exige COOP/COEP, que pueden bloquear peticiones entre orígenes sin CORP; SUPUESTO). A favor: varias pestañas funcionan. En contra: worker más complejo y sin probar; el `SharedWorker` no lo admite el protocolo de `WebWorkerSQLiteDriver` tal cual (SUPUESTO).
- **Recomendada: B** en R7, apoyada en R4b: el caso de dos pestañas es raro en una app de consulta y B lo hace comprensible sin tocar el worker.

**D9. Caché de precios en web** (el Ministerio no deja cachear: ≈12 MB por sesión).
- A) **Mantener D3** (`NoPriceCache`). A favor: cero código; respeta la decisión del 2026-10-22. En contra: cada visita descarga y analiza 12 MB (≈5 s en un PC potente; ~19 s hasta la lista con CPU ×4); malo con datos móviles.
- B) **`PriceCache` sobre OPFS** (un fichero por clave con el mismo formato ProtoBuf y TTL que Android/iOS, o DataStore con `WebOpfsStorage`). A favor: la interfaz ya existe; ahorra la descarga y el análisis del JSON (guarda el listado ya procesado); sin dependencias nuevas. En contra: código de web nuevo con su test; OPFS también exige HTTPS; la cuota del navegador es SUPUESTO que admita ~12 MB.
- C) **Cache Storage o IndexedDB** desde un `actual`. A favor: pensadas para blobs. En contra: más interoperabilidad propia y otro mecanismo distinto del de Android/iOS.
- **Recomendada: B, pero no en el primer PR de R7**: los datos de §5 justifican reabrir D3 antes de publicar, y la interfaz `PriceCache` hace que sea un cambio local a `wasmJsMain`.

**D10. Historial del navegador y «atrás»** (CMP-8924 cerrada sin arreglo, §7).
- A) **`androidx.navigationevent` ≥ 1.2.0 con `BrowserInput`** (experimental en `wasmJs`). A favor: es la vía oficial que señala JetBrains; 1.2.0 es estable. En contra: subida de una dependencia transitiva (pide confirmación); API experimental; **sin comprobar** si Navigation 3 de JetBrains 1.2.0-rc01 lo engancha ni si da URLs o solo «atrás».
- B) **La biblioteca comunitaria** de prueba de concepto citada en el informe 18. A favor: funciona hoy según su autor. En contra: dependencia nueva y no oficial.
- C) **`HandleBack` de web propio** con `history.pushState` y `popstate` (sin URLs). A favor: sin dependencias; arregla también la ficha que no se cierra con Escape. En contra: código propio de interoperabilidad que habrá que quitar cuando llegue A.
- D) **Nada.** A favor: cero trabajo. En contra: «atrás» saca al usuario de la app.
- **Recomendada: A como pequeño spike al empezar R7**, y C si A no engancha con Navigation 3: es la ruta oficial y el coste de comprobarlo es bajo.

**D11. Alojamiento y compresión.**
- A) **GitHub Pages**. A favor: gratis, HTTPS, junto al repositorio. En contra: cabeceras propias, compresión del `.wasm` y tipo MIME **sin verificar**.
- B) **Un estático con cabeceras configurables** (Netlify, Cloudflare Pages, Firebase Hosting…). A favor: suelen permitir `Cache-Control` por ruta y comprimir (SUPUESTO; sin verificar por proveedor). En contra: otra cuenta y otro panel.
- C) **Servidor o CDN propio en el dominio de R12a**. A favor: control total. En contra: mantenimiento y coste.
- **Recomendada: B en el dominio propio de R12a**, eligiendo el proveedor en R7 con la lista de §6 comprobada de verdad (HTTPS, `application/wasm`, brotli o gzip, `immutable` para lo que lleva hash).

**D12. Repaso de los artefactos nuevos** (prometido «al final de R3/R5»).

| Artefacto | Versión | Por qué | Valoración |
|---|---|---|---|
| `androidx.sqlite:sqlite-web` | 2.7.1 (la de `sqlite`) | Único controlador web oficial de Room 3 | Mantener |
| `io.ktor:ktor-client-js` | 3.6.0 (la de Ktor) | Motor oficial de Ktor para navegador | Mantener |
| `@sqlite.org/sqlite-wasm` (npm) | `3.53.4-build2` (2026-10-02) | SQLite oficial en Wasm, usado por el worker | **Subir a `3.54.1-build1`** (última del registro npm, 2026-10-19): deja atrás el fallo de bloqueo que la guía sitúa antes de la 3.54 (§4.1). Es de hace cuatro días: probarla en el navegador (persistencia, segunda pestaña) antes de fijarla |
| `sqlite-web-worker` (paquete local) | 0.0.0 | Nuestro worker | Mantener; revisar el worker de AndroidX en cada subida de `sqlite` |
| `androidx.sqlite:sqlite-async` | — | Autorizado «si hace falta» | **No hizo falta** (no está en el catálogo y la app funciona; VERIFICADO) |
| `@js-joda/core` 3.2.0, `ws` 8.20.1 (npm, transitivos) | — | Aparecen en `yarn.lock` | Orígenes SUPUESTOS (kotlinx-datetime; herramientas de Node/Ktor). Sin acción |
| `org.jetbrains.kotlinx:kotlinx-browser` | 0.5.0, transitiva (VERIFICADO con `:shared:dependencies`) | La traen las dependencias de web (SUPUESTO que sea Compose) | Sin acción: no se declara |

- A) **Mantener todo y subir sqlite-wasm a 3.54.1-build1** tras probarla en el navegador. A favor: sale del rango de versiones con un fallo documentado de corrupción; el resto son las opciones oficiales. En contra: una prueba más en el navegador.
- B) **Mantener todo tal cual.** A favor: lo probado. En contra: nos quedamos con un fallo documentado anterior a 3.54.
- C) **Sustituir el worker propio** por un paquete de terceros. A favor: menos código nuestro. En contra: dependencia nueva sin candidato evaluado; el worker es pequeño y sigue al de AndroidX.
- **Recomendada: A**, como primer paso técnico de R7.

## 13. Fuentes

Consultadas el 2026-10-22/23 (las de R2 están en el §8 del informe 18).

- Kotlin/Wasm: estado Beta (https://kotlinlang.org/docs/wasm-overview.html) y navegadores mínimos (https://kotlinlang.org/docs/wasm-configuration.html#browser-versions).
- SQLite Wasm, persistencia y VFS `opfs-sahpool` (concurrencia, `pauseVfs`, WAL, fallo de bloqueo anterior a 3.54, COOP/COEP, Safari 16.4): https://sqlite.org/wasm/doc/trunk/persistence.md.
- Registro npm de `@sqlite.org/sqlite-wasm` (`npm view`, `dist-tags.latest` = `3.54.1-build1`).
- MDN: `StorageManager.getDirectory()` (contexto seguro) y `WebAssembly.instantiateStreaming()` (tipo MIME).
- YouTrack CMP-8924 (API pública: estado «Answered», cerrada el 2026-08-31, comentario del responsable sobre `navigationevent`).
- Notas de versión de AndroidX `navigationevent` (1.2.0-alpha03: `BrowserInput` público y experimental en `wasmJs`; 1.2.0 del 2026-10-07).
- Notas de versión de Room 3 y KDoc de `WebWorkerSQLiteDriver` (protocolo del worker); worker de pruebas de AndroidX (`sqlite/sqlite-web-worker-test/web-worker/worker.js`, Apache-2.0); repositorio `danysantiago/room-web-demo` (investigación del plan).
- Notas de DataStore 1.3.0 (`WebLocalStorage`) y documentación de Ktor (tiempos de espera por motor), ya citadas en el informe 18.
