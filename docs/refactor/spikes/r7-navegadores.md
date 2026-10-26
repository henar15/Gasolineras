# R7: la web en Firefox y WebKit (Tarea 27)

Fecha: 2026-10-26. Rama `feat/web-pagina`, distribución de producción (`:shared:wasmJsBrowserDistribution`, sin cambios desde la anterior) servida con `tools/serve-web.py` en el puerto 8770. Navegadores instalados con permiso expreso del usuario (P5 = A) desde un directorio temporal fuera del repositorio (`npm i playwright` + `npx playwright install firefox webkit`; no se tocó `package.json` ni ninguna dependencia del repositorio).

## 0. Qué se probó y con qué

| | Firefox | WebKit |
|---|---|---|
| Versión | **157.0** (Playwright 1.64.1, `firefox-1555`) | **27.2** (Playwright 1.64.1, `webkit-2370`) |
| Disco | 347 MB | 171 MB (descarga de 60,2 MiB) |
| Arranca la app (Kotlin/Wasm) | sí | sí |

**El WebKit de Playwright no es Safari.** En Windows es una compilación de WebKit del proyecto Playwright (la cadena de agente dice `Version/27.2 Safari/605.1.15`, pero no es el Safari de macOS ni de iOS). Lo que falla solo ahí (§3.1) **no demuestra** que falle en Safari real, y lo que pasa **no demuestra** que pase en Safari. Safari real sigue sin comprobar (necesita Mac o dispositivo).

Método: Playwright (Node) con navegador sin cabeza, 412 y 1440 px de ancho, contexto nuevo con geolocalización falsa en Madrid (40,4168; -3,7038). La app pinta en canvas: se leen los controles del árbol de accesibilidad (`ariaSnapshot`) y se pulsa con el ratón en el centro de su caja. Compartir **sin abrir nunca la hoja real del sistema**: Web Share sustituido por un falso que guarda su argumento; sin Web Share, `navigator.clipboard.writeText` envuelto (se anota la llamada y el resultado real). Ubicación denegada: `navigator.geolocation` falso que devuelve `code: 1` (Playwright no permite denegar de forma explícita en Firefox y WebKit). Etiquetas: **VERIFICADO** = ejecutado y observado; el resto está descrito en la celda.

## 1. Resultado (navegador × punto)

| Punto | Firefox 157 (412 y 1440) | WebKit 27.2 de Playwright (412 y 1440) |
|---|---|---|
| Carga y lista | VERIFICADO: lista en ~4 s (208 gasolineras cerca, «desde 1,599 €/L») | Lista **VERIFICADO**, pero **FALLO** de almacenamiento: banner «No se pudieron leer tus datos guardados» desde el primer fotograma (§3.1) |
| Ubicación concedida | VERIFICADO (distancias desde la posición falsa) | VERIFICADO |
| Ubicación denegada | VERIFICADO (falso): diálogo «¿Dónde buscas gasolineras? No tenemos tu ubicación…» | VERIFICADO (falso): el mismo diálogo |
| Ficha | VERIFICADO | VERIFICADO |
| «Cómo llegar» abre pestaña | VERIFICADO: abre una pestaña a `consent.google.com/m?continue=https://www.google.com/maps/dir/?api=1&destination=40.373306,-3.649611…` (Google redirige al consentimiento; el destino llega intacto) | VERIFICADO con **clic sintético** (§3.1: el banner tapa el botón); misma URL |
| «Compartir» con Web Share (falso) | VERIFICADO: el falso recibe nombre, precio, dirección y enlace de Google Maps; sin «Copiado» | VERIFICADO (clic sintético): idéntico |
| «Compartir» sin Web Share | VERIFICADO: «Copiado al portapapeles» y `writeText` real resuelto (`ok`). Firefox no tiene `navigator.share` en esta versión (`typeof` = `undefined`): es el camino normal | VERIFICADO (clic sintético): igual; WebKit tampoco expone `navigator.share` aquí |
| Favorita | VERIFICADO (a 1440 con ratón; a 412 solo con clic sintético por el FAB encima, §3.3) | Se pulsa (clic sintético), pero **no se guarda** (§3.1) |
| Favorita persiste al recargar (OPFS) | **VERIFICADO**: aparece en «Favoritas y alertas» tras recargar | **FALLO**: lista vacía y banner de almacenamiento |
| Tema oscuro persiste (`localStorage`) | **VERIFICADO**: `localStorage` guarda `theme_mode: DARK`; tras recargar la app pinta oscuro (captura) | **VERIFICADO**: igual (captura de 1440) |
| Segunda pestaña con aviso (Web Locks) | **VERIFICADO**: «La app ya está abierta en otra pestaña; ciérrala para guardar cambios» | VERIFICADO el aviso, pero la primera pestaña ya no tenía base (§3.1), así que no prueba la exclusión real |
| Escape cierra la ficha | VERIFICADO | VERIFICADO |
| «Atrás» | VERIFICADO: cierra la ficha y la URL sigue siendo la de la app | VERIFICADO |
| Ruta Madrid → Toledo | **FALLO**: no se calcula (§3.2) | **FALLO**: no se calcula (mismo error, §3.2) |

Lo no cubierto: no se probó «atrás» con nada abierto (salir de la app), el mapa (no existe en web) ni el táctil.

## 2. Capturas

`docs/refactor/spikes/r7-navegadores-*.png`: lista en Firefox (412 y 1440) y WebKit (412, con el banner), favorita tras recargar en Firefox, tema oscuro tras recargar (Firefox 412), segunda pestaña (Firefox 412 y WebKit 412), «Copiado» (Firefox 1440), ruta sin calcular (Firefox y WebKit, 412), ubicación denegada (WebKit 412) y ficha de WebKit con el banner encima de la barra de acciones (1440).

## 3. Fallos (no se arreglan aquí; para la hoja de ruta)

### 3.1 WebKit de Playwright: sin almacenamiento SQLite (OPFS)

- Síntoma: la consola da `SQLite storage unavailable: the OPFS VFS (opfs-sahpool) could not start: …` y `Reading cars/refuels from the local database failed`. Favoritas, coches y repostajes no se guardan; sale el banner «No se pudieron leer tus datos guardados».
- Causa comprobada con una prueba mínima: en un contexto normal, `navigator.storage.getDirectory()` y crear un fichero fallan con `UnknownError: … unknown transient reason`; en un contexto persistente sí se crea el fichero, pero `createSyncAccessHandle()` desde un worker responde `NotSupportedError: Backend does not support this operation`. `opfs-sahpool` necesita justo esa llamada. Es una limitación de esta compilación de WebKit en Windows; **no se sabe si Safari 17/18 en macOS o iOS la tiene** (en teoría soporta `createSyncAccessHandle` en workers desde Safari 15.2). Pendiente de comprobar en un Mac o un iPhone.
- Consecuencia de diseño, aunque el navegador sea raro: el banner de lectura de almacenamiento (`StorageReadBanner`) queda **encima de la barra de acciones de la ficha** («Cómo llegar», «Compartir», «Favorita») y encima del FAB «Herramientas», y se llevan los clics del ratón (en WebKit hubo que activar esos botones con un clic sintético sobre su nodo de accesibilidad). Si el almacenamiento falla en cualquier navegador, el usuario pierde esas acciones mientras el banner esté. Para R8.

### 3.2 La ruta falla en Firefox y en WebKit (CORS con `User-Agent`)

- La petición a OSRM (`https://router.project-osrm.org/route/v1/driving/…`) lleva la cabecera `User-Agent: GasolinerasKMP/1.0 (com.example.gasolineras)`. En Firefox y WebKit un script **puede** poner esa cabecera, y eso obliga a una petición previa (preflight) que OSRM rechaza porque su `Access-Control-Allow-Headers` solo admite `X-Requested-With` y `Content-Type`.
- Firefox: `Cross-Origin Request Blocked … header ‘user-agent’ is not allowed according to header ‘Access-Control-Allow-Headers’ from CORS preflight response` (`NS_ERROR_DOM_BAD_URI`). WebKit: `Request header field User-Agent is not allowed by Access-Control-Allow-Headers`. En la pantalla no sale nada: se queda en «Planifica tu ruta» (el error no llega al usuario).
- En Chromium no se repitió aquí; se supone que funciona porque su `fetch` descarta esa cabecera (SUPUESTO), y por eso no se vio antes. Photon (búsqueda de sitios) y el Ministerio sí responden con las mismas cabeceras.
- Posible arreglo para un bloque nuevo: no enviar `User-Agent` en el cliente web (`wasmJs`) o enviarlo solo en Android e iOS, y mostrar el error de ruta en la pantalla. **Comprobar el resto de llamadas externas** de la app (geocodificación, etc.) con la misma regla.

### 3.3 Ya conocido, sin cambios

- A 412 px el FAB «Herramientas» tapa «Favorita» (accesibilidad 2.1): con el ratón no se puede pulsar; solo un clic sintético sobre el nodo de accesibilidad lo activa (no lo activan ni Enter ni Espacio).
- El nombre accesible de «Favorita» no cambia al marcarla (siempre «Favorita», sin estado): no se puede distinguir por el árbol; se comprobó por la pantalla de Favoritas.
- Aviso de consola `Accessing memory via wasmExports is deprecated` en ambos navegadores (ya anotado en R3/R7). Firefox añade el aviso de la instrucción `try` de excepciones de WebAssembly obsoleta (`try_table`).

## 4. Lo que no se ha comprobado

- **Safari real** (macOS e iOS): no hay Mac. Lo de WebKit es una compilación de Playwright en Windows y no sustituye a Safari; en concreto OPFS de `opfs-sahpool` y la ruta (§3.2, probable pero no comprobada) están por confirmar en Safari.
- Web Share nativo real (no existe en estos dos navegadores de Playwright; se usó el falso) y la hoja del sistema.
- Denegar la ubicación de verdad (se usó un falso, que ejercita el código de la app pero no el aviso del navegador).
- Firefox en macOS y Linux, Firefox móvil y Chrome móvil.
- Rendimiento y tamaño de carga en estos navegadores.
