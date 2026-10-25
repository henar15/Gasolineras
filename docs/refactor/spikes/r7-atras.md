# Spike del «atrás» del navegador en web (D10, R7 Tarea 4, 2026-10-24)

> Plan: `docs/plans/2026-10-24-web-primera-version.md`, Tarea 4. Rama de spike `spike/web-atras` (local, **no se integra**): `8883068` (opción A) y `c787ea3` (opción B). Solo este informe entra en `feat/web`.
>
> **Etiquetas**: **VERIFICADO** = ejecutado en Chromium (Playwright, distribución de desarrollo servida con `tools/serve-web.py` en el puerto 8771; móvil 412 px y ordenador 1440 px); **DOCUMENTADO** = leído en el código fuente publicado de la biblioteca (`-sources.jar` de Google Maven); **SUPUESTO** = deducido sin comprobar.

## 0. Resumen

- **La opción A (`BrowserInput` de `androidx.navigationevent` 1.2.0) engancha con Navigation 3 y da un «atrás» correcto para la pila de pantallas, pero falla con los pasos de `HandleBack` de Explorar** (ficha, hoja, selección): pierde pasos o deja entradas de historial sin función. No la recomiendo para R7.
- **La opción B (entrada propia sobre el despachador, sin dependencia nueva) cumple CA1–CA6** en las pruebas hechas. Usa solo la API pública de `navigationevent` **1.1.1, que la app ya resuelve hoy**, y `kotlinx.browser`. **No hace falta subir ninguna dependencia.**
- **Escape** pasa por el despachador de `navigationevent` en cuanto el `actual` web de `HandleBack` usa `NavigationBackHandler`: cierra la ficha de la hoja y la del panel derecho. No necesita historial ni dependencia nueva (VERIFICADO).
- **Hallazgo fuera del alcance** (VERIFICADO): en `feat/web` abrir la ficha desde la hoja de Explorar **falla** con `NoParameterFoundException: Can't get injected parameter #1 ... 'FuelType'`. `ExploreHost.kt` (líneas 50 y 99) pasa `parametersOf(id)` pero el módulo `StationDetailModule` declara `{ (stationId, initialFuel: FuelType?) -> ... }`. Es del commit `2a16442` (GLP). En el spike se probó con `parametersOf(id, null)`. **Hay que arreglarlo antes de cualquier prueba web de la ficha** (y revisar Android, donde el mismo contrato aplica).

## 1. Grupos y versiones (4.1)

`:shared:dependencies --configuration wasmJsCompileClasspath` (VERIFICADO), antes del spike:

| Artefacto | Versión resuelta |
|---|---|
| `org.jetbrains.androidx.navigationevent:navigationevent-compose` (+ `-wasm-js`) | 1.1.0 (redirige a Google) |
| `androidx.navigationevent:navigationevent-compose` (+ `-wasm-js`) | 1.1.1 |
| `androidx.navigationevent:navigationevent` (+ `-wasm-js`) | 1.1.1 |

Todo llega como transitiva de `org.jetbrains.androidx.navigation3:navigation3-ui:1.2.0-rc01`. Metadatos de Maven (VERIFICADO):

| Grupo | Última estable | Notas |
|---|---|---|
| `androidx.navigationevent` (`dl.google.com`), núcleo y `-compose` | **1.2.0** (también 1.1.2, `1.2.0-rc01`) | Hay estable 1.2.x |
| `org.jetbrains.androidx.navigationevent:navigationevent-compose` (Maven Central) | **1.1.0** | No hay 1.2.x en este grupo |

Navigation 3 de JetBrains (`org.jetbrains.androidx.navigation3`, 1.2.0-rc01) trae el grupo `org.jetbrains.androidx.navigationevent` 1.1.0, que a su vez tira del grupo `androidx.navigationevent` 1.1.1.

## 2. API de `BrowserInput` (4.2, DOCUMENTADO: sources de `navigationevent-wasm-js` 1.2.0)

- `@ExperimentalNavigationEventApi public class BrowserInput(window: Window, coroutineDispatcher: CoroutineDispatcher = Dispatchers.Main) : NavigationEventInput()`. Se añade con `dispatcher.addInput(input)` y se quita con `removeInput(input)`.
- **Existe también en 1.1.1, pero como `internal`** y sin la anotación `ExperimentalNavigationEventApi`: no se puede usar sin subir a 1.2.0 (VERIFICADO: error de compilación «it is internal in file»).
- Sincroniza el historial del navegador con `NavigationEventHistory.mergedHistory` del despachador (`backInfo` de los manejadores activos + `currentInfo` del activo). Usa `history.pushState(índice, url = info.url)`, `go(delta)` y `replaceState`. Con `url == null` **no cambia la URL** (sin URLs profundas).
- **Ignora** el historial si la info actual es `NavigationEventInfo.None`. Sin `TODO` resuelto: el código admite que «reemplazar el estado con un número pisa el estado de la aplicación» y que puede haber `None` al desmontar.
- El despachador publica un historial nuevo solo cuando cambia (`oldHistory == newHistory` corta), y `BrowserInput` solo reajusta el navegador cuando el historial cambia.
- Dónde engancharlo: no hay una indicación en su KDoc; en el spike, un `DisposableEffect` en `Main.kt` dentro de `ComposeViewport { }` sobre `LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher` (VERIFICADO: el propietario no es `null` en web).

## 3. Escape (4.3)

Con el `actual` de `HandleBack` reescrito con `NavigationBackHandler(state = rememberNavigationEventState(...), isBackEnabled = active, onBackCompleted = onBack)`:

- **Compila sin declarar `navigationevent-compose`** (llega como transitiva de `navigation3-ui`) (VERIFICADO). Al ser un uso directo de una transitiva, conviene declararla en `wasmJsMain` si se integra.
- **Escape cierra la ficha de la hoja (412 px) y la del panel derecho (1440 px)**, y encadena los pasos de Explorar: ficha → hoja a la posición mínima → selección (VERIFICADO; 412 px: 3 Escape; 1440 px: la ficha y luego hoja/selección). Antes del cambio no lo hacía (`19-spike-web.md` §7, no repetido aquí con el `actual` vacío).
- Conclusión: **Escape entra por el despachador de `navigationevent`** y lo atiende el `NavigationBackHandler` activo más interno. Escape **no sale de la app** (no hay historial que consumir): con nada abierto no hace nada (VERIFICADO).

## 4. Opción A: `BrowserInput` 1.2.0 (4.4, commit `8883068`)

Cambios: catálogo `navigationevent = "1.2.0"` con `androidx.navigationevent:navigationevent` y `:navigationevent-compose`, ambos en `wasmJsMain.dependencies`; `Main.kt` con el `DisposableEffect`; `HandleBack` web con `NavigationBackHandler`.

- **Dependencias** (VERIFICADO): quedan **una sola versión de cada artefacto** (`androidx.navigationevent:*` 1.1.1 -> 1.2.0). Sigue `org.jetbrains.androidx.navigationevent:navigationevent-compose[-wasm-js]:1.1.0`, que solo redirige. No hay clases duplicadas visibles en el árbol. Android no cambia (la dependencia es de `wasmJsMain`).
- **HandleBack con `NavigationEventInfo.None`**: la entrada no aparece en el historial (`BrowserInput` ignora `None`) y «atrás» con el menú abierto **sale de la app** (VERIFICADO).
- **Con una info propia no `None`** (`object : NavigationEventInfo()` en `currentInfo` y `backInfo = listOf(...)`): ficha → atrás → cierra la ficha (sí); luego el siguiente atrás **sale de la app** aunque queden la hoja y la selección (VERIFICADO): el historial no cambia entre pasos y `BrowserInput` no rearma la entrada. Con una info que cambia tras cada paso (contador global) el comportamiento es distinto según el caso y **no es fiable** (VERIFICADO): 2 pasos de 3 en la mayoría de ejecuciones, 3 en otras; y tras el último paso queda **una entrada muerta** (el editor → garaje → Explorar → hoja necesitó **dos** atrás más de lo esperado antes de salir).
- No encontré la causa raíz (hay carreras entre `go`, `popstate` y la recomposición dentro de `BrowserInput`); está marcada experimental y con `TODO`. Dejé de insistir tras el segundo intento fallido.

### Criterios con A

| CA | Resultado A |
|---|---|
| CA1 | **Parcial** (VERIFICADO): Explorar → Mi coche (garaje) → Editar coche: atrás ×2 vuelve a Explorar; después de eso, un atrás extra de la hoja y **un atrás muerto** antes de salir |
| CA2 | **No** (VERIFICADO): menú y ficha dependen del rearmado; ver arriba |
| CA3 | Sí para Escape (no usa historial) |
| CA4 | Sí (Editar → Mi coche, no Explorar) |
| CA5 | No comprobado con A |
| CA6 | No comprobado con A |
| CA7 | No repetido con A |

## 5. Opción B: entrada propia (4.5, commit `c787ea3`)

`BrowserBackInput` (`wasmJsMain/.../core/platform/BrowserBackInput.kt`, ~70 líneas) extiende `NavigationEventInput` (pública en 1.1.1):

- Mientras haya algún manejador activo (`onHasEnabledHandlersChanged`), mantiene **una sola entrada centinela** en el historial (`history.pushState(null, "", null)`: sin URL).
- `popstate` con la entrada armada → `dispatchOnBackCompleted()`; el despachador llama al `onBackCompleted` del manejador más interno (los de `HandleBack` y el de Navigation 3 comparten despachador). Tras 60 ms (recomposición) revisa si siguen manejadores y rearma.
- Sin manejadores activos, retira la centinela con `history.back()` (ignorando ese `popstate`). Con nada abierto no hay centinela y atrás sale de la app.
- `HandleBack` web: `NavigationBackHandler(state = rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = active, onBackCompleted = onBack)`.
- Solo usa API pública de 1.1.1 y `kotlinx.browser`. Necesita `@OptIn(ExperimentalWasmJsInterop::class)` (`allWarningsAsErrors`).

### Criterios con B (VERIFICADO en Chromium)

| CA | Resultado B |
|---|---|
| CA1 | **Sí**: editor → garaje → Explorar; luego el paso de la hoja y después sale a la página anterior. Tres atrás dentro de la app y el cuarto sale (4 de 4 ejecuciones con la ficha; 1 ejecución completa del editor) |
| CA2 | **Sí**: panel de sugerencias se cierra (el texto queda); menú se cierra; ficha en la hoja (412 px): ficha → hoja → salir. Ficha en el panel (1440 px): cierra la ficha y limpia la selección/hoja en 2 atrás y el tercero sale (Escape hizo lo mismo en 2 pulsaciones útiles). La cadena exacta del panel derecho **no se contrastó paso a paso** con la lista de `BackStep` |
| CA3 | **Sí**: Escape cierra la ficha de la hoja y del panel derecho; en el editor y el garaje saca un paso cada vez |
| CA4 | **Sí**: Editar coche sin cambios → Mi coche (no Explorar) |
| CA5 | **Sí**: con cambios, atrás muestra «¿Descartar cambios?» |
| CA6 | **Sí**: recargar vuelve a Explorar y la URL no cambia (`http://127.0.0.1:8771/`). **Defecto**: tras recargar quedan entradas centinela viejas y hacen falta ~2 atrás de más antes de salir (VERIFICADO; mejora: marcar la centinela con `history.state` y reutilizarla al arrancar) |
| CA7 | **Sí**: `:androidApp:assembleDebug` y `:shared:testAndroidHostTest` en verde en `spike/web-atras` |

## 6. Qué habría que subir (dependencias)

- **Opción B: nada.** `androidx.navigationevent:navigationevent` 1.1.1 y `navigationevent-compose` 1.1.1 ya se resuelven; conviene **declararlas explícitamente** en `wasmJsMain` (hoy son transitivas de `navigation3-ui`), con la misma versión que se resuelve, y esa declaración sí es una entrada nueva en el catálogo que requiere la confirmación del usuario.
- **Opción A** (no recomendada): `androidx.navigationevent:navigationevent` y `navigationevent-compose` **1.2.0** (grupo `androidx.navigationevent`, no el de JetBrains, que está en 1.1.0). Sube de 1.1.1 a 1.2.0 las transitivas `androidx.navigationevent:*-wasm-js`; `org.jetbrains.androidx.navigationevent:*:1.1.0` queda como redirección. API experimental (`@ExperimentalNavigationEventApi`).

## 7. Recomendación para P1

**B**: entrada propia, sin dependencia nueva, ~70 líneas, con los defectos conocidos (rearmado tras recargar) corregibles. A depende de una clase experimental con carreras y no da una cadena de «atrás» fiable para los pasos de Explorar.

Condiciones para llevarlo a R7:
1. Arreglar antes el fallo de Koin de la ficha en `ExploreHost` (§0).
2. Marcar la entrada centinela y reutilizarla al arrancar (recarga), y poner tests donde se pueda (el despachador y el fake de la ventana en `commonTest`/`wasmJsTest` si hay lógica separable).
3. Revisar el rearmado con un retraso fijo de 60 ms: es una heurística (SUPUESTO que basta en equipos lentos; VERIFICADO solo en esta máquina).
4. Reabrir A cuando `BrowserInput` salga de experimental y deje de ignorar los pasos sin cambio de historial.

## 8. Sin verificar

- La causa raíz de los fallos de A (carreras de `go`/`popstate`/recomposición).
- El botón «atrás» del ratón (SUPUESTO equivalente) y «adelante» del navegador.
- Otros navegadores (solo Chromium con Playwright) y táctil/gesto de atrás en móviles.
- Cadena de `BackStep` exacta con B en 1440 px y con el panel de sugerencias dentro de otras pantallas.
- CA5 y CA6 con A, CA7 con A.
- La pestaña extra de Playwright mostró el aviso «No se pudieron leer tus datos guardados» (OPFS de una sola pestaña, `19-spike-web.md` §0.2): no es del spike.

## 9. Resultado en PR4 (P1 = B, sin retraso fijo)

Build de producción (`:shared:wasmJsBrowserDistribution`) servido con `tools/serve-web.py` en el puerto 8770 y probado con Chromium (Playwright), `page.goBack()` y `history.forward()`. `L0` es `history.length` al cargar; nunca se superó `L0 + 1` (un solo centinela). Las entradas son `history.length` / `history.state`. Etiqueta: VERIFICADO en Chromium; el botón real de Chrome y los demás navegadores quedan sin verificar (ver abajo).

| Caso | 412×915 | 1440×900 |
|---|---|---|
| CA1 Mi coche → Editar coche | Al abrir «Mi coche» (hoja «Tus coches»): `3 / {"gasolinerasBack":true}`; al abrir el editor sigue `3 / marcado` (un solo centinela). VERIFICADO | no probado |
| CA4 «atrás» desde el editor | **Desviación del plan**: un «atrás» lleva a **Explorar** (no a «Mi coche») y `history.state` pasa a `null`; el siguiente sale a `about:blank`. Son **2** «atrás», no 3. La flecha de la propia pantalla da el mismo resultado (Explorar sin la hoja), así que no es un doble paso del puente: la hoja «Tus coches» no se restaura al volver del editor. Captura `r7-atras-editor-412.png` (Explorar). VERIFICADO | no probado |
| CA2a panel de sugerencias («Mad») | «atrás» lo cierra, el texto «Mad» se queda, `null`. VERIFICADO | igual. VERIFICADO |
| CA2b herramientas (hoja «Filtros») | «atrás» la cierra, `null`. VERIFICADO | igual. VERIFICADO |
| CA2c ficha abierta desde la lista | «atrás» la cierra y quita la selección, `null`; otro «atrás» sale a `about:blank`. Captura `r7-atras-ficha-412.png`. VERIFICADO | igual, ficha en el panel derecho (queda el aviso «Elige una gasolinera…»). Captura `r7-atras-ficha-1440.png`; otro «atrás» sale a `about:blank`. VERIFICADO |
| CA5 editor con cambios | Con «Moto» marcado, «atrás» muestra «¿Descartar cambios?» y `history.state` sigue marcado. «Descartar» lleva a Explorar (no a «Mi coche», mismo motivo que CA4) y `null`; otro «atrás» sale a `about:blank`. Captura `r7-atras-editor-descartar-412.png`. VERIFICADO | no probado |
| Escape retira el centinela | Con la ficha abierta, Escape la cierra, `history.state` pasa a `null` y un solo «atrás» sale a `about:blank`. VERIFICADO | no probado |
| «Adelante» | Tras cerrar la ficha con «atrás» (`null`), `history.forward()` produce 2 `popstate` (llegar al centinela y retirarlo), la ficha no se reabre, `null`, y un «atrás» sale a `about:blank`. VERIFICADO | no probado |
| CA6 recarga con la ficha abierta | Tras recargar: Explorar sin ficha, misma URL, `history.state` `null`. Al abrir la ficha y pulsar «atrás» se cierra **sin recargar la página** (marcador en `window` intacto). Captura `r7-atras-recarga-412.png`. VERIFICADO | no probado |

**SUPUESTO del diseño 4 (entrada anterior tras recargar).** No se cumplió en Chromium con Playwright: con la marca `window.__r7 = 1` puesta tras la recarga, el «atrás» siguiente a la ficha cerrada **no recargó** la app: el marcador siguió y el contador de `popstate` subió (3 en total), es decir, fue un `popstate` del mismo documento a una entrada con `state` `null`, que el reductor ignora (fase `IDLE`, sin acciones). Hizo falta **1 «atrás» de más** antes de `about:blank`, como se esperaba, pero sin recarga. Es una diferencia de comportamiento respecto a la especificación que se suponía; con el botón real de Chrome puede ser distinto.

**Consola.** Sin excepciones nuevas (nada de «This input is not added to any dispatcher»). Solo los avisos conocidos: WebGL `WEBGL_debug_renderer_info`, `memory via wasmExports is deprecated` y geolocalización bloqueada.

**Sin verificar.** El botón real de «atrás» de Chrome y Alt+← (la regla de Chrome que se salta las entradas añadidas sin activación del usuario; `page.goBack()` probablemente no la aplica: 23.1, a cargo del usuario), Firefox y Safari (PR5), el gesto de «atrás» en móviles, y CA1/CA4/CA5/Escape/«Adelante»/CA6 a 1440 px.
