# R3, Tarea 7: mediciones y comprobaciones del spike web (datos en bruto)

Datos de la Tarea 7 de `docs/plans/2026-10-23-spike-web.md`, sin interpretar. El análisis y la recomendación van en el informe de la Tarea 8 (`docs/refactor/19-spike-web.md`). Solo figura lo que se ejecutó; lo que no se probó está marcado **sin probar** al final.

## Condiciones

| Qué | Valor |
|---|---|
| Fecha | 2026-10-23, entre las 14:21 y las 14:48 (hora peninsular) |
| Máquina | Windows 11 Pro, Intel Core i9-10900X a 3,70 GHz, 31,7 GB de RAM |
| Rama y commit | `spike/web` en `54e2387` (sin cambios de código en esta tarea) |
| Build | `./gradlew :shared:wasmJsBrowserDistribution` (producción), BUILD SUCCESSFUL en 5 min 13 s, webpack 5.108.1. En esta primera ejecución el plugin de Kotlin descargó **Binaryen `version_130`** en `~/.gradle/binaryen/` (14:21:44); es la cadena de herramientas del plugin, no una dependencia del proyecto |
| Distribución de desarrollo comparada | `shared/build/dist/wasmJs/developmentExecutable`, la que dejó la Tarea 6 |
| Servidor | Estático local `r3-serve.py` (Python 3.13.7, `http.server`) en `127.0.0.1:8770`. Tipos MIME forzados (`.wasm` → `application/wasm`), `Cache-Control: no-store`, **sin compresión** y sin COOP/COEP |
| Navegador | Chromium 155.0.8059.85 de Playwright (`chromium-1217`), con interfaz, mediante el MCP de Playwright |
| Red | La del domicilio para el Ministerio; los ficheros de la app, desde `127.0.0.1` (sin latencia) |
| Compresores | `gzip` 1.14 con el nivel 6 por defecto y `brotli` 1.1.0 con `-q 11` |

## 1. Tamaño de la distribución de producción

`shared/build/dist/wasmJs/productionExecutable`, en bytes. «Primera carga» indica si Chromium lo pidió al abrir la app, según las peticiones de red de las tres cargas en frío de la §2.

| Fichero | Qué es | Sin comprimir | gzip -6 | brotli -q 11 | Primera carga |
|---|---|---:|---:|---:|---|
| `658820f72b4617efb380.wasm` | `skiko.wasm` (motor gráfico de Compose) | 8 648 883 | 3 340 030 | 2 622 336 | sí |
| `6bb961b454a710ad2922.wasm` | `GasolinerasKMP-shared.wasm` (la app, optimizada con Binaryen) | 7 590 149 | 2 222 660 | 1 601 748 | sí |
| `cab6fb608fb069727b1d.wasm` | `sqlite3.wasm` de `@sqlite.org/sqlite-wasm` 3.53.4-build2 | 868 907 | 403 436 | 348 812 | sí (desde el worker) |
| `shared.js` | entrada de webpack: código de enlace de Kotlin, `skiko.mjs`, js-joda | 546 645 | 103 209 | 83 468 | sí |
| `388.js` | worker de SQLite: nuestro `worker.js` y el `index.mjs` de sqlite-wasm | 216 215 | 63 554 | 55 576 | sí |
| `330.js` | `sqlite3-worker1.mjs` de sqlite-wasm | 210 746 | 61 853 | 54 119 | **no** |
| `d976f1c5badc3c32dda2.js` | `sqlite3-opfs-async-proxy.js` (VFS `opfs`, no el `opfs-sahpool`) | 11 283 | 4 238 | 3 788 | **no** |
| `982.js` | contexto `sqlite-wasm/dist|sync` de webpack | 2 092 | 1 128 | 1 002 | **no** |
| `index.html` | página anfitriona | 1 099 | 650 | 404 | sí |
| `composeResources/.../values/strings.commonMain.cvr` | textos | 24 187 | 8 786 | 8 171 | sí |
| `composeResources/.../drawable/logo_*.png` (17) | logotipos de marcas | 94 436 | 93 590 | 92 805 | solo los visibles (2 en la primera pantalla: 6 567 B) |
| **Total sin `.map` ni licencias** (27 ficheros) | | **18 214 642** | **6 303 134** | **4 872 229** | |
| **Primera carga** (7 ficheros y 2 logos) | | **17 902 652** | **6 148 786** | **4 726 880** | |
| `*.LICENSE.txt` (4) | avisos de licencia que extrae webpack | 8 532 | | | no |
| `*.map` (4) | mapas de fuentes | 3 547 399 | | | no |
| Directorio completo (`du -sb`) | | 21 770 573 | | | |

Los nombres de 20 caracteres hexadecimales (los tres `.wasm` y `d976…js`) son hashes de contenido. `330.js`, `388.js` y `982.js` son ids de trozo de webpack, **no** hashes de contenido, y `shared.js`, `index.html` y `composeResources/` tienen nombre fijo.

### Comparación con la distribución de desarrollo

| | Desarrollo | Producción |
|---|---:|---:|
| wasm de la app | 34 314 812 (gzip 7 850 682; brotli 5 132 495) | 7 590 149 (gzip 2 222 660; brotli 1 601 748) |
| `skiko.wasm` | 8 648 883 | 8 648 883 (idéntico: Binaryen no lo toca) |
| `shared.js` | 3 641 528 | 546 645 |
| Trozos del worker de SQLite | 1 874 319 + 1 828 116 | 216 215 (`388.js`) + 210 746 (`330.js`, no se carga) |
| Total sin `.map` | 51 339 181 (gzip 13 146 175; brotli 9 278 925) | 18 214 642 (gzip 6 303 134; brotli 4 872 229) |

En producción, `skiko.wasm` pasa a ser el fichero más grande. El wasm de la app de desarrollo medido aquí ocupa 34,3 MB (32,7 MiB), no los ≈43 MB citados en el encargo.

## 2. Tiempos con la build de producción

Tres cargas en frío, cada una en un contexto de navegador nuevo (sin caché, OPFS ni `localStorage`), con ventana de 1440×900. Los milisegundos se cuentan desde el inicio de la navegación (`performance.timeOrigin`).

- **FCP**: entrada `first-contentful-paint`.
- **Lista visible**: primer fotograma en que el árbol de accesibilidad (DOM en *shadow root*) tiene un `role=list` con al menos un `role=button`. Se sondea con `requestAnimationFrame`.
- **Ministerio**: medido con `request.timing()` de Playwright. `performance.getEntriesByType('resource')` da tamaño 0 porque el Ministerio no envía `Timing-Allow-Origin`.

| Carga | FCP | DOMContentLoaded | Inicio de la petición al Ministerio | Primer byte del Ministerio (desde que se pide) | Fin de la respuesta | Lista visible | Fin de la respuesta → lista |
|---|---:|---:|---:|---:|---:|---:|---:|
| 1 | 572 | 107 | 613 | 465 | 3 088 | 6 105 | 3 017 |
| 2 | 612 | 135 | 652 | 360 | 3 091 | 6 160 | 3 069 |
| 3 | 592 | 127 | 635 | 473 | 3 136 | 6 126 | 2 990 |
| **Mediana** | **592** | **127** | **635** | **465** | **3 091** | **6 126** | **3 017** |

- **Descarga del listado**: cuerpo de 12 105 351 B en unos 2,0 s por carga.
- **Análisis**: «Fin de la respuesta → lista» es una **cota superior**. Incluye la decodificación del JSON en Wasm, el mapeo del listado completo, el filtrado (la lista muestra 10 838 estaciones con Gasolina 95 E5 y 11 172 con Diésel A; no se contó cuántas trae el JSON), la ordenación y la composición. El sondeo del DOM en cada fotograma también añade algo de coste a la cifra. No se puede aislar desde fuera sin tocar código.
- **Ficheros de la app** (desde `127.0.0.1`): `shared.js` se pide a los 10–36 ms, los dos `.wasm` grandes a los 96–129 ms, el worker `388.js` a los ~300 ms y `sqlite3.wasm` y los textos a los ~600 ms.
- **Indicativo, CPU ralentizada ×4** (una sola carga, `Emulation.setCPUThrottlingRate` 4, ventana de 390×844, misma red): FCP 2 392 ms, fin de la respuesta del Ministerio 5 256 ms y lista visible 18 975 ms. El sondeo por fotograma también pesa con la CPU ralentizada, así que esta cifra es pesimista.

### Lo que transfiere cada servidor

- **Servidor local**: no comprime y envía los tamaños de la columna «Sin comprimir». Con un alojamiento que comprima, la primera carga sería de unos **6,1 MB con gzip** o **4,7 MB con brotli** (cálculo de la §1), frente a 17,9 MB sin comprimir.
- **Ministerio** (`sedeaplicaciones.minetur.gob.es`, `Microsoft-IIS/10.0`): Chromium pidió `accept-encoding: gzip, deflate, br, zstd`, pero la respuesta llegó **sin `Content-Encoding`**: 12 105 351 B de JSON sin comprimir. También envía `Cache-Control: private` (sin `max-age`, `ETag` ni `Last-Modified`) y `Access-Control-Allow-Origin: *`.

## 3. Avisos de webpack y consola

### Avisos de webpack

El encargo hablaba de «compiled with 3 warnings»; en **producción son 5** («compiled with 5 warnings»). Se localizaron volviendo a ejecutar la misma configuración de webpack que genera Gradle, con `stats.warnings` activado y la salida fuera del repositorio (`r3-webpack-stats.config.js` en el scratchpad).

| # | Aviso | Dónde | Origen |
|---|---|---|---|
| 1 | `Critical dependency: the request of a dependency is an expression` | `@sqlite.org/sqlite-wasm/dist/sqlite3-worker1.mjs` 93:10-40 | `Module["locateFile"]` → `new URL(path, import.meta.url)` con una ruta variable. Entra por `index.mjs` 17331 (`sqlite3Worker1Promiser.defaultConfig.worker`), que importa nuestro `worker.js` |
| 2 | Ídem | `sqlite3-worker1.mjs` 15637:44-78 | `new Worker(new URL(proxyUri, import.meta.url))`, el proxy asíncrono del VFS `opfs` |
| 3 | Ídem | `GasolinerasKMP-shared.import-object.mjs` 721:50-62 | Ktor: `'io.ktor.client.utils.makeImport' : (name) => import(name)` (importación dinámica de `ktor-client-js`) |
| 4 | `asset size limit` (244 KiB) | `shared.js` y los tres `.wasm` | Solo en modo producción |
| 5 | `entrypoint size limit` | `main` (534 KiB) | Solo en modo producción |

Los avisos 1–3 coinciden en número con los «3 warnings» de la build de desarrollo de la Tarea 6. Esa build **no** se volvió a ejecutar con detalle, así que la correspondencia uno a uno es un supuesto. Ninguno impidió el arranque. Los avisos 1 y 2 vienen de código de sqlite-wasm que con `opfs-sahpool` no se ejecuta: `330.js`, `d976…js` y `982.js` no se pidieron en ninguna carga.

### Consola de producción

En cada carga salieron los mismos tres mensajes, sin errores de Room:

- 2 avisos `WebGL: INVALID_ENUM: getParameter: invalid parameter name, WEBGL_debug_renderer_info not enabled` (de skiko, dentro de `shared.js`).
- 1 error `Accessing memory via wasmExports is deprecated. Use kotlin.wasm.unsafe.wasmMemory or update dependencies` (https://kotl.in/vr3szr).
  - **Lo emite** el `Proxy` que Kotlin 2.4.21 pone en `wasmExports`, la primera vez que alguien lee `wasmExports.memory`.
  - **Lo provoca** Compose Multiplatform `components-resources` 1.12.2: `org.jetbrains.compose.resources.copyArrayBufferToWasmMemory` hace `new Uint8Array(wasmExports.memory.buffer).set(data, ptr)` al copiar los recursos (textos `.cvr`, PNG).
  - El `wasmExports` de `skiko.mjs` es una variable local de Emscripten y **no** lo dispara.
  - Se resolverá cuando `components-resources` use `kotlin.wasm.unsafe.wasmMemory`. Hasta entonces sale el aviso, pero los recursos se cargan bien.

## 4. Prueba de humo de la persistencia en producción

Todo se hizo en el origen `127.0.0.1:8770`, con una sola pestaña y ventana de 1440×900.

1. Se creó el coche «Furgo prod» (Diésel A) y quedó activo. Se marcó una favorita (PLENERGY, Arrecife) y se puso el tema Oscuro en Ajustes.
2. Tras «atrás» y «adelante» (navegación `back_forward`, que vuelve a cargar la página) y tras recargar, siguen el perfil activo «Furgo prod», la favorita y el tema oscuro.
3. En `localStorage` quedan `user_preferences.preferences_pb` (DataStore, `{"s/theme_mode":"DARK"}` en base64) y `datastore_LOCAL_user_preferences.preferences_pb_version`.
4. En consola no apareció ningún error de base de datos.

## 5. Navigation 3: rutas, «atrás», recarga y Escape

| Ruta (`Route.kt`) | Cómo se abrió | Resultado |
|---|---|---|
| `Explore` | arranque | se abre; a 1440×900 con dos paneles |
| `Detail` | desde Favoritas (entrada de la pila) | se abre con «Atrás». En dos paneles, Explorar muestra la ficha en su panel sin entrada en la pila |
| `RoutePlanner` | Herramientas → En mi ruta | se abre («Gasolineras en mi ruta») |
| `Garage` | Herramientas → Mi coche | se abre |
| `Refuels` | Mi coche → Registrar primer repostaje | se abre («Mis repostajes») |
| `Lpg` | Herramientas → ¿Me conviene el GLP? | se abre («¿GLP o gasolina?») |
| `Favorites` | Herramientas → Favoritas y alertas | se abre |
| `ProfileEditor` | Añadir coche (`profileId = null`) y Editar Mi coche (con id) | se abren «Nuevo coche» y «Editar coche» (con «Borrar este coche»); guardar funciona |

- **`contentKey`**: no se vio ningún choque. Dos fichas distintas seguidas (Arafo y después Arrecife) muestran cada una su estación, y el editor nuevo y el existente muestran cada uno su contenido. Solo se observó la interfaz; los valores de `contentKey` no se inspeccionaron.
- **«Atrás» del navegador**: la app no añade entradas al historial (`history.length` = 2, `about:blank` y la app). Con «atrás» se sale a `about:blank`. Con «adelante» la app arranca de cero en Explorar: la pila se pierde y los datos persisten.
- **Recargar** desde Garaje o Favoritas lleva a Explorar: la pila se pierde (D4 confirmada).
- **Escape** (observado; el mecanismo no se ha comprobado en el código de la biblioteca):
  - **Saca la última entrada de la pila de Navigation 3**: Editor → Garaje → Explorar, y Ficha → Favoritas. En la raíz no hace nada.
  - **No cierra** la ficha del panel derecho en dos paneles (1440×900), ni la ficha dentro de la hoja en el móvil (390×844). Las dos dependen de `HandleBack`, que en web no hace nada. La ficha de la hoja tiene su botón de cerrar.
  - **Cierra** la hoja modal de Ajustes, pero ver el fallo de accesibilidad en la §6.
- **Cómo afecta**: el «atrás» del navegador saca al usuario de la app y recargar le devuelve a Explorar. Se supone, **sin probar**, que el botón «atrás» del ratón equivale al del navegador. Las opciones las valora el informe de la Tarea 8: esperar a CMP-8924, una biblioteca comunitaria, un `HandleBack` web propio (Escape y `history.pushState`) o no hacer nada. Aquí no se arregló nada.

## 6. Aspecto, entrada y accesibilidad

### Capturas

Capturas a 60 % (`deviceScaleFactor` 0,6), en contextos nuevos con tema «Sistema» (`prefers-color-scheme` emulado):

- `r3-explorar-movil-claro.png` (390×844)
- `r3-ficha-movil-oscuro.png` (390×844, ficha en la hoja)
- `r3-ficha-tableta-claro.png` (820×1180: **un panel con hoja**, no dos)
- `r3-explorar-tableta-oscuro.png` (820×1180)
- `r3-ficha-ordenador-claro.png` (1440×900, dos paneles)
- `r3-explorar-ordenador-oscuro.png` (1440×900)

Qué se ve en ellas:

- **Tema Expressive y MaterialKolor**: el claro y el oscuro se pintan con formas, chips, segmentados y la tarjeta de precio coherentes. Es una comparación a simple vista, no contra Android.
- **Haze** (`floatingGlass`, `GlassSurface`): compila y pinta sin errores. El desenfoque **no se puede valorar** porque detrás solo hay el marcador de posición del mapa.

### Entrada

- **Rueda del ratón**: la primera vez despliega la hoja y después desplaza la lista.
- **Selección de texto arrastrando**: no selecciona nada (`getSelection()` vacío), igual que en móvil, sin `SelectionContainer`.
- **Teclado**:
  - Tab mueve el foco por las filas de la lista, con resaltado visible y desplazamiento automático, y Enter abre la ficha.
  - Se escribe bien en los campos de texto (nombre del coche).
  - El foco del DOM se queda en el `canvas`.
- **Táctil**: **sin probar**.

### Accesibilidad

Compose web expone un árbol de accesibilidad en el DOM (`role` y `aria-label` sobre el canvas) y la snapshot de Playwright lo lee. Contiene:

- Botones con etiquetas descriptivas (p. ej. «PLENERGY, 1,289 euros por litro, de las más baratas, Arafo, Abierta 24 h, llenar el depósito, 64 euros»).
- `list`, `heading` y `textbox`.

Problemas observados:

1. **El campo de búsqueda sale como `textbox` sin nombre accesible.**
2. **Tras cerrar con Escape la hoja modal de Ajustes**, el árbol de accesibilidad se queda **solo con los 8 nodos de la hoja** y desaparece el resto de la pantalla hasta recargar, aunque la interfaz siga funcionando. Se reprodujo dos veces, las dos tras pulsar Escape; la primera hubo además un clic en coordenadas ya caducadas. Cerrar solo con el botón «Cerrar hoja» está **sin probar**.
3. Los nodos de accesibilidad están debajo del `canvas`, que intercepta los clics. En Playwright hay que pulsar por coordenadas, porque `locator.click()` agota el tiempo.

No se probó ningún lector de pantalla real.

## 7. Alojamiento (implicaciones para R7)

- **COOP/COEP**: no hacen falta. Todo lo anterior se hizo sin esas cabeceras, con `opfs-sahpool`.
- **Contexto seguro (HTTPS)**:
  - **Probado**: con un origen HTTP no seguro (`http://r3-inseguro.example/`, que Playwright intercepta y sirve desde `127.0.0.1:8770`), `isSecureContext` es `false` y `navigator.storage.getDirectory` no existe. Room falla al arrancar («SQLite storage unavailable: this browser has no Origin Private File System (OPFS)» y `AppError.StorageFailure` en las lecturas de coches y repostajes). Aun así la lista se carga, y `localStorage` (DataStore) funciona.
  - Sale además el aviso «Clipboard API is not available in insecure contexts».
  - MDN (https://developer.mozilla.org/en-US/docs/Web/API/StorageManager/getDirectory) marca `StorageManager.getDirectory()` como «Secure context: available only in secure contexts (HTTPS)». `127.0.0.1` y `localhost` cuentan como seguros, por eso la prueba local normal funciona.
  - **R7 necesita HTTPS** para tener persistencia.
- **`Content-Type: application/wasm`**: el servidor local lo forzaba y las tres respuestas `.wasm` llegaron con ese tipo. El cargador de la app (`GasolinerasKMP-shared.mjs`) usa `WebAssembly.instantiateStreaming(fetch(...))` sin alternativa. Según MDN (https://developer.mozilla.org/en-US/docs/WebAssembly/Reference/JavaScript_interface/instantiateStreaming_static), con un tipo MIME distinto de `application/wasm` la promesa se rechaza con `TypeError`. El cargador de skiko (Emscripten) sí tiene alternativa. Servir el wasm con otro tipo está **sin probar**.
- **Compresión**: el alojamiento debería comprimir `.wasm` y `.js` (gzip o brotli; §2).
- **Caché**:
  - Los nombres con hash de contenido (los tres `.wasm` y `d976…js`) admiten `Cache-Control: immutable` con un `max-age` largo.
  - `index.html`, `shared.js`, `330.js`, `388.js`, `982.js` y `composeResources/` necesitan revalidación (`no-cache`). Los trozos numerados cambian de contenido sin cambiar de nombre.
- **Mapas de fuentes**: la distribución lleva 3,5 MB de `.map`; queda por decidir si se publican.
- **Proveedores concretos** (GitHub Pages, Netlify, Firebase Hosting): qué tipos MIME envían, si comprimen y si permiten cabeceras propias está **sin verificar** en este spike. La búsqueda no dio documentación oficial concluyente.

## 8. Navegadores

- **Probado**: solo Chromium 155.0.8059.85 de Playwright (`chromium-1217`).
- **Firefox y WebKit de Playwright**: en `%LOCALAPPDATA%\ms-playwright` no están instalados (solo hay `chromium-1217`, `chromium_headless_shell-1217`, `ffmpeg-1011`, `mcp-chrome-10dd7c7` y `winldd-1007`). No se instalaron, así que el arranque en ellos está **sin probar**.
- **Mínimos documentados**: según la documentación de Kotlin (https://kotlinlang.org/docs/wasm-configuration.html#browser-versions, consultada el 2026-10-23), funcionan por defecto:
  - Chrome 119
  - navegadores basados en Chromium (Edge, Brave, Opera, Samsung Internet) 119
  - Firefox 120 (el 119 activando `javascript.options.wasm_gc`)
  - Safari/WebKit 18.2 («For older versions: Not supported»)
- **Estado**: https://kotlinlang.org/docs/wasm-overview.html dice que Kotlin/Wasm «is still in Beta».

## Sin probar o supuesto

- El tamaño transferido con compresión es un cálculo local (gzip -6 y brotli -q 11). No se midió con un servidor que comprima.
- Los tiempos se midieron en una máquina de sobremesa potente. La cifra con CPU ×4 es indicativa, de una sola carga, y no se ha medido en ningún móvil real.
- No se aisló el tiempo de análisis del JSON.
- No se probaron Firefox, WebKit ni Safari, ni dispositivos táctiles, lectores de pantalla o Edge y Chrome de escritorio fuera de Playwright.
- No se probó `ProfileEditor(startBifuel = true)` (botón «Configurar coche con GLP»).
- No se sabe en código qué gestiona Escape en Navigation 3 (se observó el comportamiento).
- No se probó el Content-Type incorrecto del wasm, ni las cabeceras y la compresión de GitHub Pages, Netlify o Firebase.
- No se valoró el desenfoque de Haze sobre un mapa real.
