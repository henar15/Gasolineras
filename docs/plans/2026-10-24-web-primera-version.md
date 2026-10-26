# Primera versión web (R7) — plan

> **Para quien ejecute:** `mobiai-mobile-executing-plans-with-subagents` (un subagente por tarea; la sesión principal coordina, revisa y hace las preguntas al usuario). Pasos con casillas `- [ ]`; se marcan al terminar cada uno. El modelo de cada tarea va en su título: **Sonnet** si hay lógica, TDD o interoperabilidad; **Haiku** si es mecánica. **Escalar a Opus (esfuerzo high o xhigh)** si el mismo fallo sale dos veces, si una causa raíz no sale o si una revisión vuelve a fallar (`AGENTS.md` §1).

> **Reglas duras:** carpeta de trabajo `C:\Users\Tidop\AppData\Roaming\warp\Warp\data\worktrees\GasolinerasKMP\refactor-arquitectura` (Git Bash: `/c/Users/Tidop/AppData/Roaming/warp/Warp/data/worktrees/GasolinerasKMP/refactor-arquitectura`; **todo comando empieza por `cd <esa ruta> &&`**). PR1 va en la rama `feat/web` (ya creada desde `origin/master`, `2772ef6`); cada PR siguiente, en su rama desde `origin/master` cuando el anterior esté integrado (§2). Gradle siempre con el candado del PC: `L="$(cygpath -u "$TEMP")/gasolineras-gradle.lock"; until mkdir "$L" 2>/dev/null; do sleep 20; done; ./gradlew <tareas> --console=plain -q 2>&1 | tail -30; rmdir "$L"` (en adelante, **«con candado»**). **Las tareas de web** (`wasmJsBrowserTest`, `wasmJsBrowser*Distribution`, `kotlinWasm*YarnLock`) **se lanzan solas dentro del candado**: nunca a la vez que otra invocación de Gradle ni que otro subagente que compile. **Sin dependencias nuevas** salvo la que el usuario confirme en P1 (y ningún paquete npm nuevo). Textos de usuario solo en `shared/src/commonMain/composeResources/values/strings.xml` (excepción: el HTML estático de `index.html`, §1.3); código, KDoc y nombres de tests en inglés. Solo `git add` de ficheros concretos; un commit local por tarea con prefijo de tipo, **sin** `Co-Authored-By` ni firma (`AGENTS.md` §8); sin `push`, PR, merge, `rebase`, `reset` ni `stash` (`AGENTS.md` §9).

**Objetivo:** que lista, ficha, favoritas, coches, repostajes y ruta funcionen en el navegador (`wasmJs`) sin mapa, con ubicación del navegador, aviso de segunda pestaña, «atrás» del navegador y Escape, compartir con respaldo, y una página de entrada correcta; y dejar decididos la caché de precios (D9) y el alojamiento (D11).

**Arquitectura:** las decisiones de plataforma se toman en la raíz de navegación (`AppNavigation`/`ExploreHost`) a partir de un `PlatformFeatures` enlazado en el `platformModule` de cada plataforma, y bajan como parámetros: ningún componente pregunta por la plataforma. La lógica pura nueva (mapeo de errores de geolocalización, estado del aviso de almacenamiento, paso de «atrás» sin hoja) vive en `commonMain` y se prueba en `commonTest`; los `actual` de web son cáscaras finas de `js()` que se comprueban en el navegador. El aviso de segunda pestaña es un puerto de dominio nuevo (`StorageOwnership`) que combina con el de R4b (`StorageReads`).

**Pila:** Kotlin 2.4.21 (Kotlin/Wasm, Beta), Compose Multiplatform 1.12.2, Navigation 3 1.2.0-rc01, Koin 4.2.2 con su plugin, Room 3.0.3 + `sqlite-web` 2.7.1 + worker propio (`@sqlite.org/sqlite-wasm`), kotlin.test, Turbine/`runTest`, Playwright (Chromium) para la comprobación en navegador.

**Plataforma:** KMP (Android + iOS + web `wasmJs`). En Android e iOS **no cambia lo que ve el usuario**, con tres salvedades que hay que revisar: (1) el nombre accesible del buscador (Tarea 6) puede cambiar lo que anuncia TalkBack, y por eso se comprueba en un emulador antes de integrar PR1; (2) la firma de `rememberShare` gana un parámetro, que Android e iOS no usan (Tarea 18); (3) si P6 = B, `PriceCache` pasa a `suspend` (PR6). Por lo demás, solo reciben parámetros con el valor de hoy y dos bindings nuevos.

Fuentes: `AGENTS.md`; `docs/hoja-de-ruta.md` (R7 y su entorno: R4b, R8, R9, R10, R12f); `docs/refactor/19-spike-web.md` (§2, §4, §5, §6, §7, §8, §10, §11, §12); `docs/refactor/20-evaluacion-plataforma.md` (§1, §2.5, §2.6, §4, §5); `docs/handoff/2026-10-23-spike-web.md`; `docs/refactor/spikes/r3-segunda-pestana-consola.txt`; `.mobiai/brain/memories/decisions.md` (web R3, R5-D2).

---

## 0. Punto de partida comprobado en el código (2026-10-24, `2772ef6`)

Rutas desde `shared/src/` salvo que se diga otra cosa; `…/` = `kotlin/com/example/gasolineras/`.

| Pieza | Estado real | Qué hace este plan |
|---|---|---|
| Prohibición 14 de `AGENTS.md` §10 («Sin tocar la web fuera de sus bloques») | Vigente | Se quita en la Tarea 1 (paso 0) |
| `wasmJsMain/…/core/platform/Location.wasmJs.kt` | Siempre `LocationResult.Unavailable` | `navigator.geolocation` (R5-D3), Tareas 14–15 |
| Contrato `LocationService.request` (`commonMain/…/core/platform/Platform.kt:14-20`) | «*may* be called twice» (última reciente y fresca); Android (`Location.android.kt:71-91`) e iOS (`Location.ios.kt:68-87`) dan hasta dos respuestas | En web, **una sola** llamada a `getCurrentPosition` con `maximumAge` de 10 min (como el `MAX_AGE` de Android e iOS): cumple el contrato, que permite una o dos |
| `LocationResult` (`commonMain/…/core/domain/LocationResult.kt`) | `Ok(lat, lon)`, `PermissionDenied`, `Unavailable` | Sin cambios |
| Segunda pestaña | El worker falla en `installOpfsSAHPoolVfs` (`createSyncAccessHandle` → `NoModificationAllowedError`, `r3-segunda-pestana-consola.txt`) y guarda `initError` **para siempre** (`shared/sqlite-web-worker/worker.js:150-153, 198-203`): «Reintentar» no puede recuperar esa pestaña ni aunque se cierre la otra | Puerto `StorageOwnership` + Web Locks (D8), Tareas 16–17, con P3 |
| Aviso de R4b | `StorageReads.failure: StateFlow<AppError.StorageReadFailure?>` (`commonMain/…/core/domain/StorageReads.kt`), `StorageBannerViewModel(reads)` (`core/ui/StorageBannerViewModel.kt`), `StorageReadBanner(error, onRetry)` (`core/ui/components/StorageReadBanner.kt:36`), dibujado en `App.kt:119-139` | El tipo de `failure` no admite otro error: hace falta un puerto y un `AppError` nuevos |
| `HandleBack` web (`wasmJsMain/…/core/platform/BackHandler.wasmJs.kt`) | No hace nada | Spike D10 (Tarea 4) y PR4 |
| «Atrás» de Explorar | `backStep` puro y probado (`features/explore/ui/BackStep.kt`, `ExploreBackTest`); `ExploreScreenContent.kt:132` lo engancha con `HandleBack`; dos paneles: `ExploreHost.TwoPanes` (`core/navigation/ExploreHost.kt:82-108`) | Falta solo el `actual` de web (PR4) |
| `navigationevent` en el árbol | Caché de Gradle: `androidx.navigationevent:navigationevent{,-compose}` **1.1.1** (con `-wasm-js`) y `org.jetbrains.androidx.navigationevent:navigationevent-compose` **1.1.0** (con `-wasm-js`): **dos grupos** | El spike decide qué grupo sube y si se mezclan (Tarea 4) |
| `rememberShare` web (`wasmJsMain/…/core/platform/Share.wasmJs.kt`) | `navigator.share` si existe; si no, nada. Devuelve `(String) -> Unit`: no hay forma de avisar de «copiado» | Respaldo de portapapeles (R5-D6) con P4, Tarea 18 |
| `rememberBrowser` web (`Browser.wasmJs.kt`) | `window.open` de Google Maps, sin probar en el navegador | Prueba en Chromium (Tarea 19) |
| Mapas web (`Map.wasmJs.kt`) | Texto `map_unavailable_web` (`strings.xml:393`) en `StationsMap` y `SingleStationMap` | Sin mapa (R5-D2): Explorar (`ExploreScreenContent.kt:152`, capa `ExploreMapLayer` y hoja `ExploreSheet`), ficha (`DetailScreen.kt:107-136`, mapa del 40 %) y ruta (`RouteResultSection.kt:64-72`, mapa del 42 %); PR2 con P2 |
| Campo de búsqueda | `TextField` sin nombre accesible (`features/explore/ui/components/SearchWithPanel.kt:149-174`, informe 19 §8) | Tarea 6 |
| `index.html` (`wasmJsMain/resources/index.html`) | `lang="es"`, título «Gasolineras», icono vacío (`data:,`), fondo del tema del sistema | Icono, descripción, `theme-color`, aviso de carga, `<noscript>` (PR5) |
| `@sqlite.org/sqlite-wasm` (`shared/sqlite-web-worker/package.json:8`) | `3.53.4-build2`; lock en `kotlin-js-store/wasm/yarn.lock` | `3.54.1-build1` (D12), Tarea 5 |
| CI (`.github/workflows/ci.yml:29`) | `:shared:detekt :shared:testAndroidHostTest :androidApp:assembleDebug`: **no compila web** | Se añade `:shared:compileKotlinWasmJs` (Tarea 3) |
| Servidor local de pruebas | `r3-serve.py` de R3 **no está en git** | `tools/serve-web.py` (Tarea 2) |
| Línea base de tests | `AGENTS.md` §2 dice 524; el resultado de R6e en la hoja de ruta dice 541 | Se **mide** en la Tarea 2; no se da por buena ninguna de las dos |
| Caché de precios web | `NoPriceCache` (`commonMain/…/core/data/PriceCache.kt:17`); `PriceCache` es **síncrona** (`read`/`save` no son `suspend`) y OPFS solo tiene API asíncrona en el hilo principal | D9 es pregunta (P6); si sale B, PR6 la pasa a `suspend` |

---

## 1. Decisiones

### 1.1 Ya tomadas por el usuario (fijas; se citan, no se reabren)

- **D6** (informe 19 §12): el target `wasmJs` está en `master` tal cual.
- **D7**: solo `wasmJs`, no `js`.
- **D8**: detectar la segunda pestaña y avisar con el mensaje **«La app ya está abierta en otra pestaña; ciérrala para guardar cambios»**, con Web Locks o `BroadcastChannel` desde un `actual` de web, sin dependencias (SUPUESTO que baste: se comprueba en la Tarea 17), apoyado en el banner de R4b. Se elige **Web Locks** (`navigator.locks`): da a la vez «quién tiene la base» y «cuándo la suelta», que `BroadcastChannel` obliga a reconstruir con mensajes.
- **D10**: spike al empezar de `androidx.navigationevent` ≥ 1.2.0 con `BrowserInput`; si no engancha con Navigation 3, `HandleBack` propio con `history.pushState`/`popstate` (sin URLs). **Subir esa dependencia exige confirmación del usuario tras el spike**: punto de parada P1.
- **D12**: tras probarla en el navegador (persistencia y segunda pestaña), `@sqlite.org/sqlite-wasm` a `3.54.1-build1`; el resto de artefactos se mantiene.
- **R5-D2**: sin mapa en la primera versión; la lista sustituye al mapa en Explorar y en la ruta; la ficha abre Google Maps con `rememberBrowser`. El mapa web va al final de R10.
- **R5-D3**: ubicación web solo con `navigator.geolocation` en el `actual` de web, cumpliendo el contrato; Android e iOS no cambian; sin dependencia nueva.
- **R5-D6** (recomendada, aplicable): se mantienen los `expect` de compartir y abrir; respaldo de portapapeles en web cuando no hay `navigator.share`, comprobando antes en el código fuente de Compose Multiplatform si `LocalClipboard` funciona en `wasmJs` (si no, `navigator.clipboard.writeText` en el `actual`).
- **Sin alertas, widget ni anuncios en web** (los `actual` ya no hacen nada: `Alerts.wasmJs.kt`, `Ads.wasmJs.kt`; R12f es condicional y otro bloque).

### 1.2 Puntos de parada: preguntas al usuario

Se hacen **de una en una**, en el momento que marca cada tarea, con estas opciones. Nada que dependa de una respuesta se implementa antes de tenerla.

**P1 · «Atrás» del navegador tras el spike (D10).** *Cuándo:* al terminar la Tarea 4. *Bloquea:* PR4 (no bloquea PR2 ni PR3, que siguen mientras tanto).
- **A) Subir `navigationevent` a 1.2.x (en el grupo que haya resuelto el spike) y usar `BrowserInput`.** A favor: vía oficial que señala JetBrains (CMP-8924); poco código propio. En contra: dependencia directa nueva en `wasmJsMain` (o subida de una transitiva); API experimental; riesgo de clases duplicadas si se mezclan los grupos `androidx.*` y `org.jetbrains.androidx.*`.
- **B) Puente propio** con `history.pushState`/`popstate` sobre el despachador de `navigationevent` que ya hay (1.1.x), sin URLs. A favor: sin dependencias; sincroniza la pila de `NavDisplay` y los `HandleBack`. En contra: interoperabilidad propia que se tira cuando A funcione; depende de API del despachador que el spike tiene que confirmar.
- **C) Solo Escape** (el `actual` de `HandleBack`) y aplazar el «atrás» del navegador. A favor: lo mínimo. En contra: el botón «atrás» del navegador sigue sacando de la app.
- **Recomendada: A si el spike cumple los criterios CA1–CA7 (Tarea 4); si no, B.** Razón: A es la ruta oficial y cuesta poco si engancha; B es el plan de respaldo ya acordado en D10.

**P2 · Qué se ve en Explorar sin mapa.** **RESPONDIDA por el usuario el 2026-10-24: A (lista fija a pantalla completa); no se vuelve a preguntar.** *Cuándo:* antes de empezar PR2. *Bloquea:* PR2.
- **A) Lista fija a pantalla completa:** sin capa de mapa ni hoja arrastrable; bajo la cabecera (buscador y chips) la lista ocupa todo el alto (en el móvil, la ficha se abre en ese mismo sitio); el botón de ubicación y el menú de herramientas, abajo a la derecha. En dos paneles (≥ 840 dp), lista a la izquierda y ficha a la derecha, como hoy. La ficha y la ruta, sin la franja del mapa. A favor: aprovecha la pantalla; no queda ningún texto de «no disponible»; nada que arrastrar en vano. En contra: una rama nueva en `ExploreScreenContent` (con el parámetro, Android e iOS no la ven); el rediseño de R8 la rehará.
- **B) Mantener la hoja de tres anclajes** y cambiar el texto del marcador por algo útil (por ejemplo, el resumen de resultados). A favor: casi sin código. En contra: una hoja que se arrastra sobre un hueco vacío; en PEEK y HALF se pierde media pantalla.
- **C) Hoja que arranca abierta del todo** con el mismo marcador detrás. A favor: poco código. En contra: se puede bajar y aparece el hueco; el texto «no disponible» sigue a la vista.
- **Recomendada: A.** Razón: es lo que dice R5-D2 («la lista sustituye al mapa») y la única opción en la que no se ve un hueco; el coste queda detrás de un parámetro.
- *Fuera de esta pregunta (R8):* ancho máximo de la lista en un navegador de escritorio con un solo panel (600–840 dp) y la tarjeta de estación seleccionada.

**P3 · Qué pasa en la segunda pestaña cuando se cierra la primera.** **RESPONDIDA por el usuario el 2026-10-24: A (la segunda pestaña se recarga sola); no se vuelve a preguntar.** *Cuándo:* antes de la Tarea 16. *Bloquea:* Tareas 16–17. El texto del aviso es el de D8 y **no se cambia**; «Reintentar» se oculta en ese aviso en las tres opciones, porque no puede funcionar (`initError` permanente, §0).
- **A) La segunda pestaña se recarga sola** cuando la primera suelta la base (Web Locks avisa). A favor: cero textos nuevos; la pestaña pasa a funcionar sin que el usuario haga nada; no hay nada guardado que perder (esa pestaña no podía guardar). En contra: una recarga inesperada (~6 s, informe 19 §5) y se pierde lo que estuviera escribiendo en un formulario.
- **B) El aviso cambia** a «La otra pestaña se ha cerrado; recarga esta para guardar cambios» con un botón «Recargar». A favor: el usuario decide cuándo. En contra: un texto y un botón nuevos (necesitan tu visto bueno) y un puerto de recarga más.
- **C) Nada:** el aviso de D8 se queda hasta que el usuario recargue a mano. A favor: lo mínimo. En contra: el aviso sigue diciendo «ciérrala» cuando ya está cerrada y no dice que hay que recargar.
- **Recomendada: A.** Razón: es la única que deja la pestaña útil sin texto nuevo, y la segunda pestaña no tiene cambios guardables que perder.

**P4 · Compartir en un navegador sin Web Share (Firefox de escritorio, SUPUESTO).** **RESPONDIDA por el usuario el 2026-10-24: B (copiar y avisar con «Copiado al portapapeles»); no se vuelve a preguntar.** *Cuándo:* antes de la Tarea 18. *Bloquea:* Tarea 18.
- **A) Copiar al portapapeles sin avisar.** A favor: el contrato `rememberShare(): (String) -> Unit` no cambia; Android e iOS intactos. En contra: el usuario pulsa «Compartir» y no ve que pase nada.
- **B) Copiar y avisar** con un snackbar «Copiado al portapapeles»: `rememberShare(onCopied: () -> Unit = {})`; Android e iOS reciben el parámetro y no lo usan (una línea cada uno; su comportamiento no cambia). A favor: el usuario sabe qué ha pasado. En contra: la firma del `expect` cambia (lo dice R5-D6 A: «Android e iOS no cambian» de comportamiento, y no cambian).
- **C) Ocultar «Compartir»** en web cuando no hay `navigator.share`. A favor: nada engañoso. En contra: se pierde la función en Firefox; hace falta una capacidad dinámica más.
- **Recomendada: B.** Razón: A deja un botón mudo y C quita una función que el portapapeles resuelve.

**P5 · Probar en Firefox y WebKit.** *Cuándo:* Tarea 27. *Bloquea:* solo esa tarea.
- **A) Instalar los navegadores de Playwright** (`npx playwright install firefox webkit`: descarga de unos cientos de MB desde los servidores de Playwright; **pide tu permiso**) y pasar la lista de comprobación en los dos. A favor: automatizable y repetible. En contra: el WebKit de Playwright no es Safari (SUPUESTO que se parezca lo bastante).
- **B) Que pruebes tú** en tu Firefox y en Safari 18.2+ (iPhone o Mac) con la lista de la Tarea 27. A favor: navegadores reales. En contra: trabajo tuyo.
- **C) Solo Chromium.** En contra: Firefox y Safari sin probar al publicar.
- **Recomendada: A y, antes de publicar, B solo para Safari en un iPhone.** Razón: A cubre lo automatizable y Safari real es el navegador con más riesgo (informe 19 §6).

**P6 · Caché de precios en web (D9 del informe 19, abierta).** *Cuándo:* Tarea 29 (al cerrar PR5). Opciones y razones en el informe 19 §12, D9: A) mantener `NoPriceCache`; B) `PriceCache` sobre OPFS; C) Cache Storage o IndexedDB. **Recomendada: B, en un PR propio (PR6) después de PR5 y antes de publicar**: cada visita descarga y analiza ≈12 MB (≈5 s en un PC potente, ~19 s con CPU ×4; informe 19 §5). Si sale A o C, PR6 no se hace (C necesitaría su propio plan).

**P7 · Alojamiento, compresión y dominio (D11, abierta).** *Cuándo:* Tarea 29. Opciones del informe 19 §12, D11: A) GitHub Pages; B) estático con cabeceras configurables (Netlify, Cloudflare Pages, Firebase Hosting…); C) servidor propio. **Recomendada: B**, eligiendo el proveedor con las comprobaciones de la Tarea 30 hechas de verdad. **El dominio propio depende de R12a, que está sin rellenar**, así que se pregunta además:
- **A) R7 se da por hecho publicado en el subdominio del proveedor** (por ejemplo `*.pages.dev` o `*.netlify.app`), y el dominio propio llega con R12a. A favor: R7 no espera a nada externo. En contra: una URL que luego cambia.
- **B) R7 se da por hecho sin publicar** (todo verificado en local) y la publicación va con R12a. A favor: una sola URL pública. En contra: nadie prueba la compresión ni las cabeceras reales hasta entonces.
- **C) Esperar a R12a** para cerrar R7. En contra: R7 queda bloqueado por algo que no depende del código.
- **Recomendada: A.** Razón: valida HTTPS, `application/wasm`, compresión y caché en un servidor real sin depender del dominio. **Crear la cuenta y publicar es tuyo** (es contenido público: el agente no publica).

### 1.3 Decisiones menores (aplicadas sin preguntar; revertibles)

1. **`PlatformFeatures` en `platformModule`** (y no un `expect val`): `AGENTS.md` §3 regla 5 prefiere una interfaz o valor enlazado en `platformModule`; el plugin de Koin comprueba en compilación que las tres plataformas lo enlazan; se lee **solo** en la raíz de navegación y baja como parámetro (`showMap`), así que ningún componente conoce la plataforma.
2. **Geolocalización con una sola llamada** (`maximumAge` 10 min, `timeout` 20 s, sin alta precisión): el contrato permite una o dos respuestas y el navegador ya devuelve al momento una posición reciente si la tiene.
3. **`TRUNCATE` no se aplica**: el informe 19 §11.1 lo condiciona a medir ventaja o a un error; no hay forma barata de medirlo sin instrumentar el worker y no hay ningún error (con sahpool WAL cae a `delete` sin consecuencias). Se anota en la Tarea 5.
4. **CI compila web** (`:shared:compileKotlinWasmJs`): es el motivo de D6 (que web no se rompa en silencio). `wasmJsBrowserTest` **no** entra en CI (necesita Chrome sin cabeza y alarga el run). Se valida en el primer `push`, que hace el usuario.
5. **`tools/serve-web.py`** (biblioteca estándar de Python, sin dependencia) para servir la distribución en `127.0.0.1` con `.wasm` como `application/wasm`.
6. **`index.html`**: icono SVG sacado del icono de la app (surtidor de Material sobre `#00696D`, `androidApp/src/main/res/drawable/ic_launcher_foreground.xml` y `values/ic_launcher_colors.xml`); `theme-color` estático por `prefers-color-scheme` (los dos colores de fondo que ya usa la página), sin sincronizarlo con el tema elegido en la app; aviso de carga y `<noscript>` en español dentro del HTML (no pueden salir de `composeResources`: Compose aún no ha arrancado).
7. **Aviso de segunda pestaña sin «Reintentar»**: `StorageBannerUiState.canRetry`; el componente recibe `onRetry: (() -> Unit)?`.

---

## 2. Reparto en PRs y orden

| PR | Rama | Contenido | Depende de | Paradas |
|---|---|---|---|---|
| **PR1** | `feat/web` | Paso 0 (`AGENTS.md`, brain, hoja de ruta), servidor local y línea base, CI con web, **spike D10** (en rama local aparte; solo su informe entra en el PR), sqlite-wasm 3.54.1 (D12), nombre accesible del buscador | `origin/master` | P1 (se pregunta al acabar el spike, **sin esperar**) |
| **PR2** | `feat/web-sin-mapa` | `PlatformFeatures`; Explorar, ficha y ruta sin mapa; primera prueba de Photon y OSRM desde el navegador | PR1 integrado | P2 (antes de empezar) |
| **PR3** | `feat/web-plataforma` | Ubicación (`navigator.geolocation`), aviso de segunda pestaña (D8), compartir con portapapeles, `rememberBrowser` probado | PR2 integrado (los dos tocan los tres `Modules.*.kt`) | P3, P4 |
| **PR4** | `feat/web-atras` | «Atrás» del navegador y Escape según P1 (incluida la ficha en la hoja y en dos paneles) | PR3 integrado y P1 respondida | — |
| **PR5** | `feat/web-pagina` | `index.html`, icono, aviso de carga, accesibilidad básica comprobada, Firefox/WebKit, verificación completa | PR4 integrado | P5, P6, P7 |
| **PR6** *(solo si P6 = B)* | `feat/web-cache-opfs` | `PriceCache` `suspend` + caché en OPFS | PR5 integrado | — |
| **Cierre** | la rama del último PR | Comprobaciones del proveedor (si P7 = A), casilla de R7, traspaso | P7 respondida | — |

**Por qué este orden:** PR1 junta lo barato y lo que desbloquea (paso 0, D12 «como primer paso técnico», informe 19 §12) y arranca el spike de D10 al principio, como pide D10, para que el usuario conteste P1 mientras se hacen PR2 y PR3. PR2 va antes que PR3 porque es lo que más cambia la primera impresión y su decisión (P2) es independiente. PR3 junta las tres piezas de plataforma pequeñas (todas tocan `core/platform` o `Modules.*.kt`, por eso en serie con PR2). PR4 espera a P1. PR5 cierra con la página, la prueba en otros navegadores y las dos decisiones que el informe 19 manda tomar «al final de R7». **Cada PR es autónomo**: compila y pasa la puerta completa (§3) por sí mismo.

**Ramas:** cada PR desde `origin/master` cuando el anterior esté integrado (`git switch -c <rama> origin/master && git branch --unset-upstream`, hoja de ruta, «Cómo se usa»). Si el usuario aún no ha integrado el anterior y quiere seguir, la rama nueva se corta de la del PR anterior y se dice en su descripción (PR apilado).

**En serie, también el spike:** solo hay una copia de trabajo, así que la Tarea 4 se hace entera (en su rama local `spike/web-atras`, con sus cambios **commiteados en esa rama** antes de volver a `feat/web`; `stash` está prohibido) y después se sigue con las Tareas 5–6. El paralelismo que importa es otro: **la respuesta a P1 llega mientras se hacen PR2 y PR3**. El resto, también en serie: casi todo toca `strings.xml`, `Modules.*.kt` o `ExploreScreenContent.kt`.

**Cuándo preguntar:** P2, P3 y P4 son preguntas de producto que no necesitan nada de la implementación (la prueba de P3 ya está en §0). La sesión principal puede hacerlas al presentar este plan, de una en una, para que PR2 y PR3 no esperen. P1 va al terminar la Tarea 4; P5, P6 y P7, al cerrar PR5.

---

## 3. Convenciones de ejecución

**Gradle y el tiempo límite de la herramienta Bash.** La distribución de producción (Binaryen), `wasmJsBrowserTest` y la puerta de iOS pasan con facilidad de los 120 s por defecto de la herramienta. Si la herramienta mata el shell a medias, `rmdir "$L"` no se ejecuta y todos los `until mkdir` siguientes esperan para siempre. Por eso cada invocación «con candado» se lanza con **`timeout: 600000`**, o con **`run_in_background`** y esperando el aviso de que ha terminado. **Recuperación:** si existe `$TEMP/gasolineras-gradle.lock` y no hay ningún proceso de Gradle vivo (`tasklist //FI "IMAGENAME eq java.exe"` sin ningún `GradleDaemon` o `GradleWrapperMain` en `wmic process where "name='java.exe'" get CommandLine`), se borra el directorio (`rmdir "$(cygpath -u "$TEMP")/gasolineras-gradle.lock"`) y se anota en el traspaso. Si hay un Gradle vivo de otra sesión, se espera.

**Puerta de un PR** (con candado, en este orden, cada una en su propia invocación):
1. `./gradlew :shared:testAndroidHostTest` (y **×3 con `--rerun-tasks`** en los PR con corrutinas: PR3 y PR6). Esperado: 0 fallos; la cifra, la medida en la Tarea 2 más los tests nuevos.
2. `./gradlew :shared:detekt` → sin hallazgos nuevos.
3. Puerta de iOS: `./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:compileKotlinIosArm64 :shared:compileIosMainKotlinMetadata :shared:compileTestKotlinIosSimulatorArm64` → verde.
4. `./gradlew :androidApp:assembleDebug` → verde, sin avisos (`allWarningsAsErrors`).
5. `./gradlew :shared:compileKotlinWasmJs` → verde.
6. `./gradlew :shared:wasmJsBrowserTest` (sola) → 0 fallos (necesita Chrome sin cabeza; en este PC lo encuentra, informe 19 §1).
7. `./gradlew :shared:wasmJsBrowserDistribution` (sola) → `shared/build/dist/wasmJs/productionExecutable` generado.

**Contar tests:** `grep -ho '<testsuite [^>]*' shared/build/test-results/testAndroidHostTest/*.xml | grep -o ' tests="[0-9]*"' | grep -o '[0-9]\+' | awk '{s+=$1} END {print s}'` (y lo mismo con `shared/build/test-results/wasmJsBrowserTest/*.xml`; si la carpeta tiene otro nombre, `ls shared/build/test-results/`).

**Probar en el navegador:**
1. Distribución de producción (puerta, paso 7).
2. Servidor, en segundo plano (fuera del candado: no es Gradle): `python tools/serve-web.py shared/build/dist/wasmJs/productionExecutable 8770`. Se para al terminar la comprobación.
3. Chromium con el plugin de Playwright (`mcp__plugin_playwright_playwright__*`, cargarlas con `ToolSearch`) o el navegador integrado (`mcp__Claude_Browser__*`) en `http://127.0.0.1:8770/` (contexto seguro: OPFS y geolocalización funcionan).
4. Anchos: **412×915** (móvil), **820×1180** (tableta vertical, un panel), **1440×900** (escritorio, dos paneles); claro y oscuro (`browser_emulate_media`).
5. Capturas en `docs/refactor/spikes/r7-<tema>-<ancho>-<tema>.png`; consola guardada si hay errores.
6. **Esperar a la lista**: hasta ~6 s en este PC (informe 19 §5); usar `browser_wait_for` con un texto de la lista, no esperas fijas.

**Al cerrar cada PR:** casillas al día; `AGENTS.md` donde cambie una regla; `mobiai brain save` de lo duradero; traspaso `docs/handoff/2026-10-24-web-r7-pr<N>.md` (formato de `/handoff`: estado, problemas abiertos, siguiente paso exacto, skills sugeridas; cita el plan y los commits por hash); proponer el PR al usuario (`mobiai-create-pr` y `mobiai-mobile-finishing-branch` solo con su orden).

---

## 4. Tareas

### PR1 · `feat/web` — base de la web

#### Tarea 1: Paso 0 — la web deja de ser intocable (Haiku, documentación)

**Files:** Modify `AGENTS.md` (línea de resumen, §2 «Estructura», §10); Modify `docs/hoja-de-ruta.md` (bloque R7); brain.

- [x] **1.1** `AGENTS.md`, línea 3 (resumen): sustituir «La web llega después (bloques R3 y R7 de `docs/hoja-de-ruta.md`); hasta entonces el código se mantiene preparado para ella.» por «La web (`wasmJs`) se construye en R7 (`docs/plans/2026-10-24-web-primera-version.md`): la primera versión va sin mapa, alertas, widget ni anuncios.»
- [x] **1.2** `AGENTS.md` §2 «Estructura»: el comentario `# implementaciones de plataforma (web: R3, informe 19)` pasa a `# implementaciones de plataforma (web: R3 y R7, informes 19 y 20)`.
- [x] **1.3** `AGENTS.md` §10: borrar el punto 14 («Sin tocar la web fuera de sus bloques…») y renumerar «Sin tocar `IoTInventoryApp`» a 14 y «Sin secretos en claro» a 15. Buscar referencias a «prohibición 14» o «§10.14» en `docs/` y `.mobiai/` (`Grep "prohibición 14|§10\.14|prohibicion 14"`): las de la hoja de ruta (R7, «Al empezar se quita la prohibición 14») se dejan, son historia.
- [x] **1.4** `docs/hoja-de-ruta.md`, bloque R7: añadir tras «Hecho cuando» la línea «- **Plan**: `docs/plans/2026-10-24-web-primera-version.md` (PR1–PR5 y PR6 si D9 = B; paradas P1–P7). Prohibición 14 de `AGENTS.md` retirada al empezar (PR1).»
- [x] **1.5** Brain: `mobiai brain save decision --title "R7: la web se construye; fuera la prohibición 14 de AGENTS.md" --platform kmp --area web --status active --body "2026-10-24. R7 empieza con el plan docs/plans/2026-10-24-web-primera-version.md. Se retira la prohibición 14 (no tocar la web fuera de sus bloques). Decisiones fijas que el plan aplica: D6, D7, D8 (Web Locks), D10 (spike de navigationevent con parada), D12, R5-D2, R5-D3, R5-D6. Abiertas: P1-P7 del plan (D9 y D11 entre ellas)."`
- [x] **1.6 Commit:** `git add AGENTS.md docs/hoja-de-ruta.md .mobiai/brain/memories/decisions.md docs/plans/2026-10-24-web-primera-version.md` y `git commit -m "docs: R7 empieza, plan de la web y fuera la prohibición de tocarla"`.

#### Tarea 2: Servidor local y línea base medida (Haiku)

**Files:** Create `tools/serve-web.py`.

- [x] **2.1** Crear `tools/serve-web.py`:

```python
"""Local static server for the web build (R7).

Serves a directory on 127.0.0.1 (a secure context, so OPFS and geolocation work) with .wasm as application/wasm and
no caching, like the server used to measure R3. No compression: that is the hosting provider's job (D11).

Usage: python tools/serve-web.py [directory] [port]
"""
import functools
import http.server
import sys

ROOT = sys.argv[1] if len(sys.argv) > 1 else "shared/build/dist/wasmJs/productionExecutable"
PORT = int(sys.argv[2]) if len(sys.argv) > 2 else 8770


class Handler(http.server.SimpleHTTPRequestHandler):
    extensions_map = {
        **http.server.SimpleHTTPRequestHandler.extensions_map,
        ".wasm": "application/wasm",
        ".js": "text/javascript",
        ".mjs": "text/javascript",
        ".svg": "image/svg+xml",
    }

    def end_headers(self):
        self.send_header("Cache-Control", "no-store")
        super().end_headers()


if __name__ == "__main__":
    server = http.server.ThreadingHTTPServer(("127.0.0.1", PORT), functools.partial(Handler, directory=ROOT))
    print(f"Serving {ROOT} on http://127.0.0.1:{PORT}/")
    server.serve_forever()
```

- [x] **2.2 Línea base** (con candado, cada una sola): `./gradlew :shared:testAndroidHostTest --rerun-tasks` y `./gradlew :shared:wasmJsBrowserTest`. Contar con los comandos de §3. **Anotar las dos cifras en el traspaso de PR1** y, si la de host no es la de `AGENTS.md` §2 (524), corregir esa línea en la Tarea 7.
- [x] **2.3** `./gradlew :shared:wasmJsBrowserDistribution` (con candado, sola); arrancar el servidor en segundo plano y abrir `http://127.0.0.1:8770/` en Chromium: la lista aparece (comportamiento de R3). Parar el servidor.
- [x] **2.4 Commit:** `git add tools/serve-web.py` y `git commit -m "chore: servidor local para probar la web"`.

#### Tarea 3: CI compila también la web (Haiku)

**Files:** Modify `.github/workflows/ci.yml:29`.

- [x] **3.1** Línea 29: `./gradlew :shared:detekt :shared:testAndroidHostTest :androidApp:assembleDebug :shared:compileKotlinWasmJs`.
- [x] **3.2** Validar el YAML con un parseo local (`python -c "import yaml,sys; yaml.safe_load(open('.github/workflows/ci.yml'))"`; si no hay PyYAML, revisar a ojo que solo cambia esa línea). **Sin verificar** hasta el primer `push` (lo hace el usuario): que el runner de Ubuntu compile wasm sin pasos extra (SUPUESTO: compilar a klib no necesita Node).
- [x] **3.3 Commit:** `git add .github/workflows/ci.yml` y `git commit -m "ci: compilar también la web"`.

#### Tarea 4: Spike de «atrás» del navegador (D10) (Sonnet; Opus si el mismo fallo sale dos veces)

**Files:** Create (en `feat/web`) `docs/refactor/spikes/r7-atras.md`. Todo lo demás, en la rama local **`spike/web-atras`** (`git switch -c spike/web-atras feat/web`), que **no se integra**.

**Criterios de aceptación** (se comprueban en Chromium con la distribución de desarrollo `:shared:wasmJsBrowserDevelopmentExecutableDistribution`, servida con `tools/serve-web.py shared/build/dist/wasmJs/developmentExecutable`; si la carpeta tiene otro nombre, `ls shared/build/dist/wasmJs/`):
- **CA1** «Atrás» del navegador: Explorar → Mi Coche → Editar coche (sin cambios); atrás ×2 vuelve a Explorar; un atrás más, con nada abierto, sale de la app (a la página anterior del historial).
- **CA2** Cadena de `BackStep` en Explorar con «atrás» del navegador: panel de sugerencias abierto → se cierra; menú de herramientas → se cierra; ficha en la hoja (412 px) → se cierra; ficha del panel derecho (1440 px) → se cierra; luego la selección; luego sale.
- **CA3** **Escape** hace lo mismo que CA1 y CA2 (incluidas la ficha en la hoja y la del panel derecho, que hoy no cierra: informe 19 §7).
- **CA4** Un «atrás» o un Escape = **un** paso (no hay doble pop: Editar coche sin cambios → Mi Coche, no Explorar).
- **CA5** Editar coche **con cambios**: atrás/Escape muestra el diálogo de descartar (`ProfileEditorScreen.kt:53`, `HandleBack(active = state.hasChanges)`).
- **CA6** Recargar sigue funcionando (vuelve a Explorar: la pila se pierde, D4 aceptada) y la URL no cambia (sin URLs profundas).
- **CA7** Android intacto: `:androidApp:assembleDebug` y `:shared:testAndroidHostTest` en verde en la rama del spike.

- [x] **4.1 Grupos y versiones** (con candado): `./gradlew :shared:dependencies --configuration wasmJsCompileClasspath --console=plain -q 2>&1 | grep -i navigationevent` → anotar qué artefactos y grupos resuelve hoy (esperado: `androidx.navigationevent:*:1.1.1` y `org.jetbrains.androidx.navigationevent:navigationevent-compose:1.1.0`, según la caché). Leer (WebFetch, sin descargar artefactos) los `maven-metadata.xml` de `https://dl.google.com/android/maven2/androidx/navigationevent/navigationevent/maven-metadata.xml`, `https://dl.google.com/android/maven2/androidx/navigationevent/navigationevent-compose/maven-metadata.xml` y `https://repo1.maven.org/maven2/org/jetbrains/androidx/navigationevent/navigationevent-compose/maven-metadata.xml`: ¿hay 1.2.x estable en cada grupo? ¿qué grupo trae Navigation 3 de JetBrains 1.2.0-rc01?
- [x] **4.2 API de `BrowserInput`**: Context7 (`resolve-library-id` «androidx navigationevent», luego `query-docs` «BrowserInput wasmJs NavigationEventDispatcher addInput browser history») y, si no basta, el código fuente de AndroidX (`https://github.com/androidx/androidx/tree/androidx-main/navigationevent/navigationevent/src`, carpeta `wasmJsMain` o `webMain`). Anotar en el informe: firma del constructor, cómo se añade al despachador, si es `@Experimental…` y qué hace con `history` (¿`pushState`? ¿URLs?).
- [x] **4.3 ¿Quién atiende Escape hoy?** En la rama del spike, sustituir el `actual` de `HandleBack` (`wasmJsMain/…/core/platform/BackHandler.wasmJs.kt`) por uno basado en el `NavigationBackHandler` de `navigationevent-compose` que **ya resuelve** (1.1.x; nombre y parámetros exactos según 4.2, por ejemplo `NavigationBackHandler(state = rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = active, onBackCompleted = onBack)`). Compilar (`:shared:compileKotlinWasmJs`, con candado) y comprobar CA3 en el navegador: si Escape cierra la ficha de la hoja y la del panel derecho, Escape pasa por el despachador de `navigationevent` y **la parte de Escape no necesita dependencia nueva** (anotarlo: si compila sin declarar `navigationevent-compose`, es una transitiva usada directamente; declararla sería también dependencia a confirmar en P1).
- [x] **4.4 Opción A** (en la rama del spike): añadir al catálogo la versión 1.2.x del grupo elegido en 4.1 y declararla en `wasmJsMain.dependencies`; enganchar `BrowserInput` donde diga su KDoc (candidato: un `DisposableEffect` en `Main.kt`, dentro de `ComposeViewport { … }`, que añade la entrada al despachador de `LocalNavigationEventDispatcherOwner.current` y la quita en `onDispose`). Comprobar con `:shared:dependencies` que no quedan dos versiones de las mismas clases en grupos distintos. Distribución de desarrollo y CA1–CA7.
- [x] **4.5 Si A no engancha**: describir en el informe por qué (no compila, clases duplicadas, no llega a `NavDisplay`, rompe CA4…) y comprobar la base de la opción B: ¿se puede crear una entrada propia del despachador 1.1.x que dispare «atrás completado» (clase y método exactos) y consultar si hay algún manejador activo? Probarlo con un `popstate` mínimo (sin pila de historial aún) para CA1.
- [x] **4.6a Guardar el spike en su rama:** `git add` de los ficheros tocados en 4.3–4.5 (catálogo, `shared/build.gradle.kts`, `BackHandler.wasmJs.kt`, `Main.kt` y lo que haga falta) y `git commit -m "spike: «atrás» del navegador con navigationevent (no se integra)"` **en `spike/web-atras`**. Comprobar con `git status` que no queda nada sin commitear y volver con `git switch feat/web` (nunca `stash`).
- [x] **4.6 Informe** `docs/refactor/spikes/r7-atras.md` (en `feat/web`, citando el hash del commit de 4.6a): grupos y versiones (4.1), API (4.2), resultado de Escape (4.3), CA1–CA7 con A (y la base de B si hizo falta), dependencias exactas que habría que subir (grupo, artefacto, versión, transitivas que cambian) y la recomendación para P1. Etiquetas VERIFICADO/DOCUMENTADO/SUPUESTO como el informe 19.
- [ ] **4.7 Parada P1:** la sesión principal presenta al usuario el informe y la pregunta P1 (§1.2). **No se espera la respuesta**: se sigue con la Tarea 5. La rama `spike/web-atras` se queda local (no se borra hasta cerrar PR4).
- [x] **4.8 Commit** (en `feat/web`): `git add docs/refactor/spikes/r7-atras.md` y `git commit -m "docs: spike de «atrás» del navegador en web (D10)"`.

#### Tarea 5: `@sqlite.org/sqlite-wasm` 3.54.1-build1 (D12) (Sonnet)

**Files:** Modify `shared/sqlite-web-worker/package.json:8`, `kotlin-js-store/wasm/yarn.lock`; Create `docs/refactor/spikes/r7-sqlite-wasm.md`.

- [x] **5.1** `package.json`: `"@sqlite.org/sqlite-wasm": "3.54.1-build1"`.
- [x] **5.2 Nombre de la tarea del lock** (con candado): `./gradlew tasks --all --console=plain -q 2>&1 | grep -i yarn`. Esperado (SUPUESTO): `kotlinWasmUpgradeYarnLock` en el proyecto raíz. Ejecutarla (con candado, sola). Comprobar: `grep -n "sqlite-wasm" kotlin-js-store/wasm/yarn.lock` muestra `3.54.1-build1` y ninguna `3.53.4`.
- [x] **5.3** `./gradlew :shared:wasmJsBrowserDistribution` (con candado, sola) → verde; los avisos de webpack siguen siendo los conocidos (informe 19 §11.2: 3 «Critical dependency» y 2 de tamaño).
- [x] **5.4 Persistencia** en Chromium (412 px): crear un coche, marcar una favorita y elegir tema oscuro; recargar (y cerrar y reabrir la pestaña): los tres siguen. Captura `r7-sqlite-persistencia.png`.
- [x] **5.5 Segunda pestaña:** con la primera abierta, abrir otra en la misma dirección: la app arranca, no se cae, muestra el aviso de lectura de R4b y la consola registra `NoModificationAllowedError` (como `r3-segunda-pestana-consola.txt`). Guardar la consola en `docs/refactor/spikes/r7-sqlite-segunda-pestana.txt`.
- [x] **5.6 Si 5.3–5.5 fallan:** volver a `3.53.4-build2` (5.1 y 5.2 al revés), anotar el fallo en el informe y **parar** (pregunta al usuario: mantener la versión anterior o investigar).
- [x] **5.7 Informe** `docs/refactor/spikes/r7-sqlite-wasm.md`: versión, resultado de 5.3–5.5 y la nota de `TRUNCATE` (decisión menor 3 de §1.3: no se aplica; criterio para reabrir: un error de diario o una medida de ventaja).
- [x] **5.8 Commit:** `git add shared/sqlite-web-worker/package.json kotlin-js-store/wasm/yarn.lock docs/refactor/spikes/r7-sqlite-wasm.md docs/refactor/spikes/r7-sqlite-*.png docs/refactor/spikes/r7-sqlite-segunda-pestana.txt` y `git commit -m "chore: sqlite-wasm 3.54.1-build1 en el worker web (D12)"`.

#### Tarea 6: Nombre accesible del campo de búsqueda (Sonnet)

**Files:** Modify `shared/src/commonMain/kotlin/com/example/gasolineras/features/explore/ui/components/SearchWithPanel.kt:149-174`, `strings.xml`.

*Sin test de unidad: es semántica de UI (los tests de UI son R11); se verifica en el árbol de accesibilidad del navegador.*

- [x] **6.1** `strings.xml`, junto a `search_hint` (`:347`): `<string name="search_field_label">Buscar gasolinera o ciudad</string>`.
- [x] **6.2** En `SearchWithPanel.kt`, antes del `TextField`: `val searchLabel = stringResource(Res.string.search_field_label)`; en su `modifier`, tras `.onFocusChanged { … }`: `.semantics { contentDescription = searchLabel }` (los imports `semantics` y `contentDescription` ya existen o se añaden; `contentDescription` ya está importado en `:46`). Import `com.example.gasolineras.resources.search_field_label`.
- [x] **6.3** Distribución (con candado, sola) y Chromium: en `browser_snapshot`, el `textbox` del buscador tiene nombre «Buscar gasolinera o ciudad». **Si no lo tiene**, no probar más variantes a ciegas: anotar el árbol y escalar a Opus (alternativas: `label` del `TextField`, `Modifier.semantics { this.text … }`), con la pregunta al usuario si cambia el aspecto.
- [ ] **6.4 Puerta antes de integrar PR1: TalkBack en Android.** Instalar el APK de debug en el AVD `Pixel_9a` (skill `mobiai-android-device`; si el PC está cargado o no arranca, se lo pide al usuario) con TalkBack activado, tocar el buscador vacío y con «Madrid» escrito. **Esperado:** anuncia el campo de búsqueda y, con texto, el texto escrito (como hoy). Si en vez del texto escrito solo lee «Buscar gasolinera o ciudad», aplicar el nombre solo en web no es una opción (sería lógica de plataforma en un componente): escalar a Opus para usar otra propiedad de semántica que no tape el texto, y volver a 6.3. El resultado (con captura o lo que diga el usuario) va al traspaso de PR1.
- [x] **6.5** `./gradlew :shared:testAndroidHostTest --tests "com.example.gasolineras.ArchitectureTest"` (con candado) → verde.
- [x] **6.6 Commit:** `git add` de `SearchWithPanel.kt` y `strings.xml`; `git commit -m "fix: nombre accesible del campo de búsqueda"`.

#### Tarea 7: Cierre de PR1 (sesión principal)

- [x] **7.1** Puerta completa de §3 (sin ×3: PR1 no toca corrutinas).
- [x] **7.2** `AGENTS.md` §2: línea base de tests con la cifra medida (Tarea 2 más el resultado de 7.1). `docs/refactor/19-spike-web.md` no se toca (es el informe del spike; lo nuevo va en `docs/refactor/spikes/r7-*`).
- [x] **7.3** Traspaso `docs/handoff/2026-10-24-web-r7-pr1.md` (estado, P1 pendiente o respondida, cifras de tests, siguiente paso: P2 y PR2). Commit `docs: R7 PR1 hecho`.
- [x] **7.4** Proponer al usuario el PR de `feat/web` (no se hace `push` sin su orden).

---

### PR2 · `feat/web-sin-mapa` — Explorar, ficha y ruta sin mapa

**Antes de empezar: parada P2** (§1.2). Las Tareas 8–13 describen la opción **A** (recomendada). Si el usuario elige B o C, la sesión principal pide a Opus una versión de estas tareas para esa opción antes de seguir.

#### Tarea 8: `PlatformFeatures` en las tres plataformas (Haiku, mecánica)

**Files:** Create `shared/src/commonMain/kotlin/com/example/gasolineras/core/platform/PlatformFeatures.kt`; Modify `shared/src/androidMain/kotlin/com/example/gasolineras/core/di/Modules.android.kt`, `shared/src/iosMain/kotlin/com/example/gasolineras/core/di/Modules.ios.kt`, `shared/src/wasmJsMain/kotlin/com/example/gasolineras/core/di/Modules.wasmJs.kt`.

*Sin test nuevo: es cableado; el plugin de compilador de Koin falla con `KOIN-D001` si una plataforma no lo enlaza y `AppModuleGraphTest` lo comprueba en la JVM.*

- [x] **8.1** `PlatformFeatures.kt`:

```kotlin
package com.example.gasolineras.core.platform

/**
 * What this platform can show. It is read once, at the navigation root, and passed down as parameters: no component
 * asks which platform it runs on.
 */
data class PlatformFeatures(
    /** The station maps ([StationsMap], [SingleStationMap]) are real maps; false on web, where the list takes their place (R5-D2). */
    val stationMaps: Boolean
)
```

- [x] **8.2** En cada `platformModule`: Android e iOS `single { PlatformFeatures(stationMaps = true) }`; web `single { PlatformFeatures(stationMaps = false) }` (import `com.example.gasolineras.core.platform.PlatformFeatures`).
- [x] **8.3** Puerta de iOS, `:androidApp:assembleDebug`, `:shared:compileKotlinWasmJs` (con candado) y `--tests "com.example.gasolineras.core.di.AppModuleGraphTest"` → verde.
- [x] **8.4 Commit:** `git add` de los cuatro ficheros; `git commit -m "feat: PlatformFeatures dice si la plataforma tiene mapa"`.

#### Tarea 9: Explorar sin hoja: «atrás» no mueve una hoja que no existe (Sonnet, TDD)

**Files:** Modify `features/explore/ui/BackStep.kt`; Test `shared/src/commonTest/kotlin/com/example/gasolineras/features/explore/ui/ExploreBackTest.kt`.

Sin mapa la hoja no se compone, pero su estado (`rememberBottomSheet3AnchorsState(initialValue = SheetAnchor.HALF)`, `ExploreScreen.kt:62`) se queda en HALF: `backStep` devolvería `SHEET_TO_PEEK` y un «atrás» se perdería.

- [x] **9.1 Esqueleto** en `BackStep.kt` (comportamiento de hoy: la posición real):

```kotlin
/** The sheet position back must consider. Without a sheet (no map: the list fills the screen) it never moves it. */
internal fun sheetForBack(sheetEnabled: Boolean, current: SheetAnchor): SheetAnchor = current
```

- [x] **9.2 Tests que fallan** en `ExploreBackTest.kt`:

```kotlin
    @Test
    fun `given no sheet and nothing open when back is pressed then it leaves Explore although the sheet state says half`() {
        // GIVEN: without a map the sheet is never laid out and its state keeps its initial HALF
        val sheet = sheetForBack(sheetEnabled = false, current = SheetAnchor.HALF)

        // WHEN
        val result = step(sheet = sheet)

        // THEN
        assertEquals(BackStep.NONE, result)
    }

    @Test
    fun `given no sheet and a detail when back is pressed then the detail closes and nothing else`() {
        // GIVEN
        val sheet = sheetForBack(sheetEnabled = false, current = SheetAnchor.EXPANDED)

        // WHEN / THEN
        assertEquals(BackStep.CLOSE_DETAIL, step(detailShown = true, sheet = sheet))
        assertEquals(BackStep.NONE, step(sheet = sheet))
    }

    @Test
    fun `given a sheet when back reads its position then it is the real one`() {
        assertEquals(SheetAnchor.EXPANDED, sheetForBack(sheetEnabled = true, current = SheetAnchor.EXPANDED))
    }
```

- [x] **9.3 Rojo** (con candado): `./gradlew :shared:testAndroidHostTest --tests "com.example.gasolineras.features.explore.ui.ExploreBackTest"` → fallan por aserción los dos primeros (`SHEET_TO_PEEK` y `SHEET_TO_HALF` en vez de `NONE`); pasa el tercero.
- [x] **9.4 Implementación:** `if (sheetEnabled) current else SheetAnchor.PEEK`.
- [x] **9.5 Verde** en `ExploreBackTest`.
- [x] **9.6 Commit:** `git add` de `BackStep.kt` y `ExploreBackTest.kt`; `git commit -m "feat: sin hoja, «atrás» en Explorar no intenta moverla"`.

#### Tarea 10: Explorar con la lista a pantalla completa cuando no hay mapa (Sonnet)

**Files:** Modify `core/navigation/ExploreHost.kt`, `core/navigation/AppNavigation.kt:110`, `features/explore/ui/ExploreScreen.kt`, `features/explore/ui/ExploreActions.kt`, `features/explore/ui/ExploreScreenContent.kt`.

*Sin test de UI (R11); la lógica que cambia está en la Tarea 9. Se comprueba en la Tarea 13 y con `assembleDebug` (Android pasa siempre `showMap = true`: mismo código que hoy).*

- [x] **10.1 Raíz de navegación.** `ExploreHost`: añadir `val showMap: Boolean` (tras `onEditProfile`). En `AppNavigation` (`:110`): `val features = koinInject<PlatformFeatures>()` (import `org.koin.compose.koinInject` y `PlatformFeatures`) y `ExploreHost(exploreViewModel, onOpenSettings, openTool, onEditProfile = { id -> navigator.push(Route.ProfileEditor(id)) }, showMap = features.stationMaps)`. `ListPane` pasa `showMap = showMap` a `ExploreScreen`.
- [x] **10.2 `ExploreScreen`:** parámetro `showMap: Boolean = true` (tras `detailInSheet`, con KDoc «false on web (R5-D2): no map layer and no draggable sheet; the list or the detail fills the screen under the header»); lo pasa a `rememberExploreActions(…, sheetEnabled = showMap)` y a `ExploreScreenContent(…, showMap = showMap)`.
- [x] **10.3 `ExploreActions`:** parámetro de constructor `private val sheetEnabled: Boolean` tras `detailInSheet` (KDoc: «false without a map: there is no sheet to move»), y en `rememberExploreActions` el parámetro `sheetEnabled: Boolean` que se le pasa. Cambios:
  - `openDetail`: `if (detailInSheet && sheetEnabled) { scope.launch { … } }`.
  - `selectPin`: `if (sheetEnabled) scope.launch { sheetState.animateTo(SheetAnchor.PEEK, sheetSpec) }`.
  - `nextBackStep`: `sheet = sheetForBack(sheetEnabled, sheetState.currentValue)`.
- [x] **10.4 `ExploreScreenContent`:** parámetro `showMap: Boolean` (tras `navigation`). En el `BoxWithConstraints` (`:150-156`):

```kotlin
        val layout = ExploreLayout(maxHeight, totalHeightPx, navInset, headerBorder, peekHeight, mapLower)

        if (showMap) ExploreMapLayer(state, screen, actions, layout)
        ExploreHeader(state, screen, actions, panelOpen)
        ExploreOverlays(state, screen, actions, layout, panelOpen, areaLoadVisible)
        if (showMap) {
            ExploreSheet(state, screen, sheetState, actions, layout, detail)
        } else {
            ExploreListPanel(state, screen, actions, layout, detail)
        }
        ExploreControls(
            screen, sheetState, actions, navigation, layout,
            requestingLocation = state.location is LocationState.Requesting,
            followSheet = showMap
        )
```

- [x] **10.5** Extraer el contenido del lambda de `BottomSheet3Anclajes` en `ExploreSheet` (`:376-430`, desde `val selection = state.selection` hasta el cierre del `SharedTransitionLayout`) a `@Composable private fun ExploreSheetBody(state: ExploreUiState, screen: ExploreScreenState, actions: ExploreActions, layout: ExploreLayout, detail: StationDetailSlot)`, que declara dentro su `val motion = MaterialTheme.motionScheme` y `val currentMinute = rememberCurrentMinute()`. `ExploreSheet` queda como `BottomSheet3Anclajes(…) { ExploreSheetBody(state, screen, actions, layout, detail) }`. Añadir:

```kotlin
/** Without a map (web, R5-D2): the list, or the detail on a phone, fills the screen under the header. */
@Composable
private fun ExploreListPanel(
    state: ExploreUiState,
    screen: ExploreScreenState,
    actions: ExploreActions,
    layout: ExploreLayout,
    detail: StationDetailSlot
) {
    Box(Modifier.fillMaxSize().padding(top = layout.headerBorder + 8.dp)) {
        ExploreSheetBody(state, screen, actions, layout, detail)
    }
}
```

- [x] **10.6 `ExploreControls`:** parámetro `followSheet: Boolean`; `controlsVisible` pasa a `remember(followSheet) { derivedStateOf { !followSheet || (a.size > 0 && !sheetState.offset.isNaN() && sheetState.offset >= a.positionOf(SheetAnchor.HALF) - 1f) } }` (con `val a = sheetState.anchors` dentro, como hoy). Las posiciones ya caen al borde inferior cuando `sheetState.offset` es `NaN` (hoja nunca medida, `:471-481` y `:507-511`): no cambian.
- [x] **10.7** `:androidApp:assembleDebug`, `:shared:compileKotlinWasmJs`, puerta de iOS y `--tests "com.example.gasolineras.features.explore.ui.*"` (con candado) → verde. detekt: si `LongParameterList` salta en `ExploreControls` o `ExploreActions`, añadir la excepción local con `@Suppress("LongParameterList")` y su razón en un comentario (no tocar la línea base).
- [x] **10.8 Commit:** `git add` de los cinco ficheros; `git commit -m "feat: Explorar sin mapa muestra la lista a pantalla completa"`.

#### Tarea 11: Ficha sin la franja del mapa (Sonnet)

**Files:** Modify `features/stationdetail/ui/DetailScreen.kt`, `core/navigation/AppNavigation.kt:164-173`, `core/navigation/ExploreHost.kt:98-103`.

- [x] **11.1** `DetailScreen`: parámetro `showMap: Boolean = true` (KDoc: «false on web: no map strip; the detail starts at the top with its own close action»). Dentro del `BoxWithConstraints`, la rama `else` (estación conocida) pasa a:

```kotlin
        } else if (!showMap) {
            StationDetailContent(
                state = state,
                onEvent = viewModel::onEvent,
                onStationClick = onStationClick,
                modifier = Modifier.fillMaxSize().statusBarsPadding(),
                onBack = onBack,
                showBackAction = onBack != null
            )
        } else {
            // the current map box + Surface, unchanged
        }
```

y el botón flotante de «atrás» (`:157-174`) solo se pinta `if (onBack != null && showMap)` (sin mapa, la cabecera de la ficha ya lleva su cierre: `StationDetailContent.kt:191`, `onClose = onBack.takeIf { showBackAction }`).
- [x] **11.2** `AppNavigation`, entrada `Route.Detail`: `showMap = features.stationMaps` (mover `val features = koinInject<PlatformFeatures>()` a donde lo vean `exploreEntries` y `toolEntries`: pasarlo como parámetro `showMap: Boolean` a las dos funciones de extensión). `ExploreHost.TwoPanes`: `DetailScreen(…, showMap = showMap)`.
- [x] **11.3** `:androidApp:assembleDebug` y `:shared:compileKotlinWasmJs` (con candado) → verde.
- [x] **11.4 Commit:** `git add` de los tres ficheros; `git commit -m "feat: la ficha sin mapa empieza arriba con su botón de cerrar"`.

#### Tarea 12: Ruta sin mapa (Haiku)

**Files:** Modify `features/route/ui/RouteScreen.kt:48-171`, `features/route/ui/components/RouteResultSection.kt:45-72`, `core/navigation/AppNavigation.kt:181-187`.

- [x] **12.1** `RouteResultSection`: parámetro `showMap: Boolean = true`; el `StationsMap(…)` de `:64-72` va dentro de `if (showMap) { … }`. Con `showMap = false` la `LazyColumn` ocupa todo el alto (está en un `Column`: no hace falta más).
- [x] **12.2** `RouteScreen` y `RouteScreenContent`: parámetro `showMap: Boolean = true`, que llega a `RouteBody` (`private fun RouteBody(state, onEvent, onStationClick, showMap: Boolean)`) y de ahí a `RouteResultSection(…, showMap = showMap)`. `AppNavigation`, entrada `Route.RoutePlanner`: `RouteScreen(…, showMap = showMap)`.
- [x] **12.3** `:androidApp:assembleDebug`, `:shared:compileKotlinWasmJs` y `--tests "com.example.gasolineras.features.route.*"` (con candado) → verde.
- [x] **12.4 Commit:** `git add` de los tres ficheros; `git commit -m "feat: la ruta sin mapa muestra solo la lista"`.

#### Tarea 13: Comprobación en el navegador y cierre de PR2 (Sonnet; cierre, sesión principal)

- [x] **13.1** Distribución de producción, servidor y Chromium (§3). Capturas en los tres anchos, claro y oscuro: Explorar con la lista (`r7-sin-mapa-explorar-*`), ficha en la hoja a 412 px y en el panel derecho a 1440 px (`r7-sin-mapa-ficha-*`), ruta calculada (`r7-sin-mapa-ruta-*`). En ninguna sale `map_unavailable_web`.
- [x] **13.2 Photon y OSRM por primera vez desde el navegador** (informe 19 §10): en Ruta, escribir «Madrid» en «Desde» y «Toledo» en «Hasta», elegir las sugerencias y calcular. Esperado: sugerencias (Photon) y una ruta con estaciones (OSRM). Anotar en la consola cualquier error de CORS o de tiempo. Si falla, **parar**: es un fallo nuevo (bloque aparte, no se arregla aquí).
- [x] **13.3** «Atrás»: en la ficha a 412 px, el botón de cerrar vuelve a la lista (Escape y el «atrás» del navegador son PR4).
- [x] **13.4** Puerta completa de §3.
- [x] **13.5** `AGENTS.md` §6 «Mapa»: añadir «En web no hay mapa en la primera versión (R5-D2): `PlatformFeatures.stationMaps = false` en su `platformModule`, leído en `AppNavigation`, y Explorar, la ficha y la ruta reciben `showMap = false` (la lista ocupa el sitio del mapa).» `mobiai brain save decision` con P2 y ese mecanismo. Traspaso `docs/handoff/2026-10-24-web-r7-pr2.md`. Commit `docs: R7 PR2 hecho` (incluye las capturas).

---

### PR3 · `feat/web-plataforma` — ubicación, segunda pestaña y compartir

#### Tarea 14: Error de geolocalización del navegador → `LocationResult` (Sonnet, TDD)

**Files:** Create `shared/src/commonMain/kotlin/com/example/gasolineras/core/platform/Geolocation.kt`; Create test `shared/src/commonTest/kotlin/com/example/gasolineras/core/platform/GeolocationTest.kt`.

Va en `commonMain` (Kotlin puro, sin imports de navegador) para que se pruebe con `testAndroidHostTest` y en el navegador con `wasmJsBrowserTest`; el `actual` de web solo reenvía el código.

- [x] **14.1 Esqueleto:**

```kotlin
package com.example.gasolineras.core.platform

import com.example.gasolineras.core.domain.LocationResult

/** Codes of the W3C Geolocation API (`GeolocationPositionError.code`). */
const val GEOLOCATION_PERMISSION_DENIED = 1
const val GEOLOCATION_POSITION_UNAVAILABLE = 2
const val GEOLOCATION_TIMEOUT = 3

/** What a failed browser geolocation means for the [LocationService] contract. */
fun geolocationFailure(code: Int): LocationResult = LocationResult.Unavailable
```

- [x] **14.2 Tests que fallan** (`GeolocationTest.kt`):

```kotlin
package com.example.gasolineras.core.platform

import com.example.gasolineras.core.domain.LocationResult
import kotlin.test.Test
import kotlin.test.assertEquals

class GeolocationTest {

    @Test
    fun `given the user denied the permission when the browser fails then the result is permission denied`() {
        assertEquals(LocationResult.PermissionDenied, geolocationFailure(GEOLOCATION_PERMISSION_DENIED))
    }

    @Test
    fun `given the position cannot be obtained when the browser fails then the result is unavailable`() {
        assertEquals(LocationResult.Unavailable, geolocationFailure(GEOLOCATION_POSITION_UNAVAILABLE))
    }

    @Test
    fun `given the browser timed out when it fails then the result is unavailable`() {
        assertEquals(LocationResult.Unavailable, geolocationFailure(GEOLOCATION_TIMEOUT))
    }

    @Test
    fun `given an unknown error code when the browser fails then the result is unavailable`() {
        // GIVEN codes the specification does not define
        val codes = listOf(0, 4, 99)

        // WHEN
        val results = codes.map(::geolocationFailure).toSet()

        // THEN
        assertEquals(setOf<LocationResult>(LocationResult.Unavailable), results)
    }
}
```

- [x] **14.3 Rojo** (con candado, `--tests "com.example.gasolineras.core.platform.GeolocationTest"`): falla por aserción el de permiso denegado; pasan los otros (caracterizan lo que no cambia).
- [x] **14.4 Implementación:** `if (code == GEOLOCATION_PERMISSION_DENIED) LocationResult.PermissionDenied else LocationResult.Unavailable`.
- [x] **14.5 Verde.**
- [x] **14.6 Commit:** `git add` de los dos ficheros; `git commit -m "feat: traducción de los errores de geolocalización del navegador"`.

#### Tarea 15: Ubicación web con `navigator.geolocation` (R5-D3) (Sonnet)

**Files:** Modify `shared/src/wasmJsMain/kotlin/com/example/gasolineras/core/platform/Location.wasmJs.kt`.

- [x] **15.1** Sustituir el fichero entero:

```kotlin
package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.gasolineras.core.domain.LocationResult

/** A position up to 10 minutes old is good enough, as on Android and iOS: the browser then answers at once. */
private const val MAX_AGE_MS = 10 * 60 * 1000

/** After this the browser gives up and reports a timeout (unavailable). */
private const val TIMEOUT_MS = 20_000

/**
 * The browser's geolocation (R5-D3). One request answers once: a recent position if the browser has one, otherwise a
 * fresh one, or the failure. The contract allows one or two answers. It needs a secure context (HTTPS or localhost):
 * on plain HTTP the browser denies it, which arrives as [LocationResult.PermissionDenied].
 */
@Composable
actual fun rememberLocationService(): LocationService = remember { BrowserLocationService() }

private class BrowserLocationService : LocationService {
    override fun request(onResult: (LocationResult) -> Unit) {
        currentPosition(
            maximumAgeMs = MAX_AGE_MS,
            timeoutMs = TIMEOUT_MS,
            onPosition = { latitude, longitude -> onResult(LocationResult.Ok(latitude, longitude)) },
            onError = { code -> onResult(geolocationFailure(code)) }
        )
    }
}

// The parameters are read by the JavaScript body, which detekt cannot see. Without the API it reports code 2
// (position unavailable).
@Suppress("UnusedParameter")
@OptIn(ExperimentalWasmJsInterop::class)
private fun currentPosition(
    maximumAgeMs: Int,
    timeoutMs: Int,
    onPosition: (Double, Double) -> Unit,
    onError: (Int) -> Unit
): Unit = js(
    """{
    if (!navigator.geolocation) {
        onError(2);
    } else {
        navigator.geolocation.getCurrentPosition(
            function (p) { onPosition(p.coords.latitude, p.coords.longitude); },
            function (e) { onError(e.code); },
            { maximumAge: maximumAgeMs, timeout: timeoutMs, enableHighAccuracy: false });
    }
}"""
)
```

- [x] **15.2** `:shared:compileKotlinWasmJs` y `:shared:detekt` (con candado) → verde. Si Kotlin/Wasm no acepta las lambdas como parámetros de `js()` (SUPUESTO que sí), escalar a Opus antes de cambiar el diseño.
- [x] **15.3 Navegador** (Chromium, 412 px), con `browser_run_code_unsafe` sobre el contexto de Playwright: (a) `await context.grantPermissions(['geolocation']); await context.setGeolocation({ latitude: 40.4168, longitude: -3.7038 });` → pulsar el botón de ubicación: la lista pasa a «cerca de mí» (Madrid centro) y la ficha muestra distancia. (b) `await context.clearPermissions();` y denegar → el aviso de permiso denegado que ya tiene Explorar. (c) Ruta con «Desde» vacío y ubicación concedida → «desde tu ubicación». Capturas `r7-ubicacion-*`.
- [x] **15.4 Commit:** `git add` del fichero; `git commit -m "feat: ubicación en web con navigator.geolocation (R5-D3)"`.

#### Tarea 16: Aviso de segunda pestaña: puerto, error y estado del banner (Sonnet, TDD)

**Antes: parada P3** (§1.2). Esta tarea vale para las tres opciones (en todas el aviso va sin «Reintentar»); la Tarea 17 cambia según la respuesta.

**Files:** Create `core/domain/StorageOwnership.kt`, `core/database/SoleStorageOwner.kt`, test `testing/FakeStorageOwnership.kt`; Modify `core/error/AppError.kt`, `core/error/AppErrorExt.kt`, `core/ui/StorageBannerViewModel.kt`, `core/ui/components/StorageReadBanner.kt`, `App.kt:119-139`, `Modules.android.kt`, `Modules.ios.kt`, `strings.xml`; Test `core/ui/StorageBannerViewModelTest.kt`.

- [x] **16.1 Puerto, error y fakes** (todo compila y no cambia nada aún):

```kotlin
// shared/src/commonMain/kotlin/com/example/gasolineras/core/domain/StorageOwnership.kt
package com.example.gasolineras.core.domain

import kotlinx.coroutines.flow.StateFlow

/**
 * Whether this copy of the app can use the user's saved data. On web only one browser tab can open the database
 * (opfs-sahpool); on Android and iOS there is a single process and it is always this one.
 */
interface StorageOwnership {
    /** true while another tab of the app holds the database: this one can neither read nor save the user's data. */
    val heldElsewhere: StateFlow<Boolean>
}
```

```kotlin
// shared/src/commonMain/kotlin/com/example/gasolineras/core/database/SoleStorageOwner.kt
package com.example.gasolineras.core.database

import com.example.gasolineras.core.domain.StorageOwnership
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Android and iOS: one process opens the database, so nobody else ever holds it. */
object SoleStorageOwner : StorageOwnership {
    override val heldElsewhere: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()
}
```

```kotlin
// shared/src/commonTest/kotlin/com/example/gasolineras/testing/FakeStorageOwnership.kt
package com.example.gasolineras.testing

import com.example.gasolineras.core.domain.StorageOwnership
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeStorageOwnership(heldElsewhere: Boolean = false) : StorageOwnership {
    private val state = MutableStateFlow(heldElsewhere)
    override val heldElsewhere: StateFlow<Boolean> = state

    /** Another tab opens the app and takes the database. */
    fun takenByAnotherTab() {
        state.value = true
    }
}
```

En `AppError.kt`, tras `StorageReadFailure`: `/** Another browser tab of the app holds the database (web, opfs-sahpool admits one): this one can save nothing. */ class StorageInOtherTab : AppError()`. En `AppErrorExt.kt`: `is AppError.StorageInOtherTab -> stringResource(Res.string.error_storage_other_tab)` (import). `strings.xml`, junto a `error_storage_read`: `<string name="error_storage_other_tab">La app ya está abierta en otra pestaña; ciérrala para guardar cambios</string>` (**texto exacto de D8**). Buscar otros `when` exhaustivos sobre `AppError` (`Grep "is AppError\." shared/src/commonMain`) y añadir la rama donde el compilador lo pida.

Bindings: `Modules.android.kt` y `Modules.ios.kt`, `single<StorageOwnership> { SoleStorageOwner }`. El de web va en la Tarea 17; hasta entonces, para que compile, `Modules.wasmJs.kt` también `single<StorageOwnership> { SoleStorageOwner }`.

`StorageBannerUiState`: `data class StorageBannerUiState(val error: AppError? = null, val canRetry: Boolean = true)` (KDoc de `canRetry`: «false when retrying cannot help: another tab holds the database»). `StorageBannerViewModel(private val reads: StorageReads, private val ownership: StorageOwnership)` y, **de momento**, `uiState` como hoy (ignora `ownership`).

En `StorageBannerViewModelTest`: `createViewModel(reads: FakeStorageReads = FakeStorageReads(), ownership: FakeStorageOwnership = FakeStorageOwnership()) = StorageBannerViewModel(reads, ownership)`, y las dos llamadas directas `StorageBannerViewModel(monitor)` (`:151`, `:170`) pasan a `StorageBannerViewModel(monitor, FakeStorageOwnership())`.

- [x] **16.2 Tests que fallan** (en `StorageBannerViewModelTest`; import `com.example.gasolineras.testing.FakeStorageOwnership`):

```kotlin
    @Test
    fun `given another tab holds the database when the view model is created then the state shows it without retry`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val ownership = FakeStorageOwnership(heldElsewhere = true)

            // WHEN
            val viewModel = createViewModel(ownership = ownership)

            // THEN
            assertEquals(StorageBannerUiState(AppError.StorageInOtherTab(), canRetry = false), viewModel.uiState.value)
        }

    @Test
    fun `given another tab holds the database and a read fails when the state is observed then the other tab wins`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val reads = FakeStorageReads()
            val viewModel = createViewModel(reads, FakeStorageOwnership(heldElsewhere = true))
            val states = collecting(viewModel)

            // WHEN
            reads.breakReads()

            // THEN
            assertEquals(StorageBannerUiState(AppError.StorageInOtherTab(), canRetry = false), states.last())
        }

    @Test
    fun `given the state is observed when another tab takes the database then the state switches to the other tab`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val ownership = FakeStorageOwnership()
            val viewModel = createViewModel(ownership = ownership)
            val states = collecting(viewModel)

            // WHEN
            ownership.takenByAnotherTab()

            // THEN
            assertEquals(StorageBannerUiState(AppError.StorageInOtherTab(), canRetry = false), states.last())
        }

    @Test
    fun `given this tab holds the database when a read fails then the read failure can be retried`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val reads = FakeStorageReads()
            val viewModel = createViewModel(reads)
            val states = collecting(viewModel)

            // WHEN
            reads.breakReads()

            // THEN
            assertEquals(StorageBannerUiState(AppError.StorageReadFailure(), canRetry = true), states.last())
        }
```

- [x] **16.3 Rojo** (con candado, `--tests "com.example.gasolineras.core.ui.StorageBannerViewModelTest"`): fallan por aserción los tres de «otra pestaña»; pasan el cuarto y los anteriores.
- [x] **16.4 Implementación** en `StorageBannerViewModel` (imports `kotlinx.coroutines.flow.combine`, `StorageOwnership`):

```kotlin
    val uiState: StateFlow<StorageBannerUiState> = combine(reads.failure, ownership.heldElsewhere, ::bannerState)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            bannerState(reads.failure.value, ownership.heldElsewhere.value)
        )
```

y, al final del fichero:

```kotlin
/** Another tab holding the database explains every failure of this one, and retrying cannot fix it. */
private fun bannerState(failure: AppError.StorageReadFailure?, heldElsewhere: Boolean): StorageBannerUiState =
    if (heldElsewhere) StorageBannerUiState(AppError.StorageInOtherTab(), canRetry = false) else StorageBannerUiState(failure)
```

- [x] **16.5 Verde** en `StorageBannerViewModelTest`, `--tests "com.example.gasolineras.core.di.*"` (incluye `StorageReadsWiringTest` y `AppModuleGraphTest`; si alguno construye el ViewModel a mano, pasarle `SoleStorageOwner`) y `ArchitectureTest`.
- [x] **16.6 Banner sin «Reintentar».** `StorageReadBanner(error: AppError, onRetry: (() -> Unit)?, modifier)`: el `TextButton` solo si `onRetry != null` (KDoc: «null hides the button: retrying cannot help»). `App.kt` `StorageBannerOverlay`: `onRetry = if (state.canRetry) { { viewModel.onEvent(StorageBannerEvent.RetryClicked) } } else null`. Comprobar que el texto de salida del `AnimatedVisibility` (`error ?: AppError.StorageReadFailure()`) sigue valiendo (el de otra pestaña no desaparece porque `heldElsewhere` no vuelve a `false` en la opción A de P3: la pestaña se recarga).
- [x] **16.7** `:androidApp:assembleDebug`, puerta de iOS y `:shared:compileKotlinWasmJs` (con candado) → verde.
- [x] **16.8 Commit:** `git add` de los ficheros de la tarea; `git commit -m "feat: estado del aviso cuando otra pestaña tiene la base (D8)"`.

#### Tarea 17: Web Locks en el `actual` de web (D8) (Sonnet)

**Files:** Create `shared/src/wasmJsMain/kotlin/com/example/gasolineras/core/database/WebStorageOwnership.kt`; Modify `Modules.wasmJs.kt`.

- [x] **17.1 Compatibilidad** (DOCUMENTADO o no): leer en MDN (`https://developer.mozilla.org/en-US/docs/Web/API/Web_Locks_API`) los navegadores que admiten `navigator.locks` y `ifAvailable`, y anotarlos en el traspaso; si alguno de los mínimos de Kotlin/Wasm (Chrome 119, Firefox 120, Safari 18.2; informe 19 §6) no lo admite, sin `navigator.locks` la pestaña se trata como dueña (comportamiento de hoy).
- [x] **17.2** `WebStorageOwnership.kt` (opción **A** de P3, recomendada):

```kotlin
package com.example.gasolineras.core.database

import com.example.gasolineras.core.domain.StorageOwnership
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Web: opfs-sahpool lets one tab open the database. The first tab to get the Web Lock owns it until it closes; any other
 * tab learns it at once ([heldElsewhere]) and, when the owner closes, reloads to take over: its worker cannot recover
 * on its own (worker.js keeps the first initialisation error).
 */
internal class WebStorageOwnership : StorageOwnership {
    private val state = MutableStateFlow(false)
    override val heldElsewhere: StateFlow<Boolean> = state.asStateFlow()

    init {
        claimDatabaseLock(onHeldElsewhere = { state.value = true }, onReleasedElsewhere = ::reloadPage)
    }
}

// The parameters are read by the JavaScript body, which detekt cannot see. The lock is never released by this tab:
// the never-ending promise keeps it until the tab closes. Without the API the tab counts as the owner (as before D8).
@Suppress("UnusedParameter")
@OptIn(ExperimentalWasmJsInterop::class)
private fun claimDatabaseLock(onHeldElsewhere: () -> Unit, onReleasedElsewhere: () -> Unit): Unit = js(
    """{
    if (navigator.locks) {
        navigator.locks.request("gasolineras-db", { ifAvailable: true }, function (lock) {
            if (lock === null) {
                onHeldElsewhere();
                navigator.locks.request("gasolineras-db", function () {
                    onReleasedElsewhere();
                    return new Promise(function () {});
                });
                return undefined;
            }
            return new Promise(function () {});
        });
    }
}"""
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun reloadPage(): Unit = js("window.location.reload()")
```

  *Variante si P3 = B:* `WebStorageOwnership` expone además `val releasedElsewhere: StateFlow<Boolean>` (en el puerto, con `SoleStorageOwner` a `false` siempre), `onReleasedElsewhere` lo pone a `true` en vez de recargar, `bannerState` añade el caso (error nuevo `StorageReleasedElsewhere` con el texto que apruebe el usuario y `canRetry = false`) y el banner recibe una acción «Recargar» por un puerto `PageReloader` enlazado en los tres `platformModule` (no-op en Android e iOS). Antes de escribirla, la sesión principal pide a Opus su desglose con tests como el de la Tarea 16. *Variante si P3 = C:* `onReleasedElsewhere = {}` y nada más.
- [x] **17.3** `Modules.wasmJs.kt`: sustituir el binding provisional por `single<StorageOwnership> { WebStorageOwnership() }` y pedir el candado **antes de crear el worker**, en el `single` del builder de Room:

```kotlin
    single<StorageOwnership> { WebStorageOwnership() }
    single {
        // Claim the tab's lock before the worker opens the database, so the tab that owns the lock gets OPFS too.
        get<StorageOwnership>()
        // No query context: there is no Dispatchers.IO on web, Room uses its default.
        Room.databaseBuilder<AppDatabase>(name = DATABASE_FILE, factory = { AppDatabaseConstructor.initialize() })
            .setDriver(WebWorkerSQLiteDriver(createWorker()))
    }
```

- [x] **17.4** `:shared:compileKotlinWasmJs` y `:shared:detekt` (con candado) → verde.
- [x] **17.5 Navegador** (Chromium, mismo contexto, dos pestañas): (a) pestaña 1 abierta; abrir la 2: sale el aviso con el texto de D8 y **sin** «Reintentar»; marcar una favorita en la 2 da el error de escritura de siempre. (b) Cerrar la 1: la 2 se recarga sola y marcar una favorita **persiste** tras recargar. (c) Una sola pestaña: no sale ningún aviso. Capturas `r7-segunda-pestana-*` y consola en `r7-segunda-pestana-consola.txt`.
- [x] **17.6 Commit:** `git add` de los dos ficheros y las capturas; `git commit -m "feat: la web detecta la segunda pestaña con Web Locks (D8)"`.

#### Tarea 18: Compartir con respaldo de portapapeles (R5-D6) (Sonnet)

**Antes: parada P4** (§1.2). Pasos para **B** (recomendada); con A, se omiten 18.3 y 18.5 y el `actual` no recibe `onCopied`; con C, la sesión principal pide a Opus el cambio.

**Files:** Modify `commonMain/…/core/platform/Platform.kt:111-112`, `androidMain/…/core/platform/Share.android.kt`, `iosMain` (fichero del `actual` de `rememberShare`: `Grep "actual fun rememberShare" shared/src/iosMain`), `wasmJsMain/…/core/platform/Share.wasmJs.kt`, `features/stationdetail/ui/StationDetailContent.kt` (`StationDetailContent` y `ActionBar`, `:157-165`, `:619-631`), `DetailScreen.kt`, `StationDetailScreen.kt`, `strings.xml`; Create `docs/refactor/spikes/r7-compartir.md`.

- [x] **18.1 ¿Funciona `LocalClipboard` en `wasmJs` con CMP 1.12.2?** Leer (WebFetch) el código de `compose-multiplatform-core` en la etiqueta de la 1.12.2 (buscar la etiqueta en `https://github.com/JetBrains/compose-multiplatform-core/tags`; carpeta `compose/ui/ui/src/webMain/kotlin/androidx/compose/ui/platform/` o la que contenga el `actual` de `Clipboard`/`ClipEntry` para web). Anotar en `r7-compartir.md`: si `setClipEntry` escribe en `navigator.clipboard`, cómo se crea un `ClipEntry` de texto en web (p. ej. `ClipEntry.withPlainText(text)`, y si es `@ExperimentalComposeUiApi`) y si hace falta activación del usuario. **Decisión:** si todo eso existe y no es interno, rama 18.4-A; si no, rama 18.4-B.
- [x] **18.2** `strings.xml`, junto a `detail_share`: `<string name="detail_share_copied">Copiado al portapapeles</string>`.
- [x] **18.3 Contrato:** `Platform.kt`: `expect fun rememberShare(onCopied: () -> Unit = {}): (text: String) -> Unit` con KDoc «[onCopied] runs when the platform had no share sheet and copied the text instead (web without Web Share).». Android e iOS: `actual fun rememberShare(onCopied: () -> Unit): (text: String) -> Unit` con el cuerpo de hoy y `@Suppress("UnusedParameter")` más el comentario «Android/iOS always have a share sheet».
- [x] **18.4-A (`LocalClipboard` sirve)** `Share.wasmJs.kt`:

```kotlin
@Composable
actual fun rememberShare(onCopied: () -> Unit): (text: String) -> Unit {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val copied by rememberUpdatedState(onCopied)
    return remember(clipboard, scope) {
        { text ->
            if (canShare()) {
                shareText(text)
            } else {
                scope.launch {
                    clipboard.setClipEntry(ClipEntry.withPlainText(text)) // the constructor found in 18.1
                    copied()
                }
            }
        }
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun canShare(): Boolean = js("!!navigator.share")
```

  (se conserva `shareText` de hoy; imports de `LocalClipboard`, `ClipEntry`, `rememberCoroutineScope`, `rememberUpdatedState`, `getValue`, `launch`; `@OptIn(ExperimentalComposeUiApi::class)` si 18.1 lo pide). Si `setClipEntry` lanza (sin permiso), capturar con `runSuspendCatching` y no avisar.
- [x] **18.4-B (`navigator.clipboard`)** `Share.wasmJs.kt`:

```kotlin
/** The browser's share sheet (Web Share) when it has one; otherwise the text is copied and [onCopied] runs. */
@Composable
actual fun rememberShare(onCopied: () -> Unit): (text: String) -> Unit {
    val copied by rememberUpdatedState(onCopied)
    return remember { { text -> shareOrCopy(text, onCopied = { copied() }) } }
}

// A dismissed sheet or a refused copy rejects the promise: it is caught so it does not show up as an unhandled error.
// The parameters are read by the JavaScript body, which detekt cannot see.
@Suppress("UnusedParameter")
@OptIn(ExperimentalWasmJsInterop::class)
private fun shareOrCopy(text: String, onCopied: () -> Unit): Unit = js(
    """{
    if (navigator.share) {
        navigator.share({ text: text }).catch(function () {});
    } else if (navigator.clipboard) {
        navigator.clipboard.writeText(text).then(function () { onCopied(); }, function () {});
    }
}"""
)
```

- [x] **18.5 La ficha avisa.** `StationDetailContent`: parámetro `onShareCopied: () -> Unit = {}` que llega a `ActionBar` y de ahí a `rememberShare(onShareCopied)`. `DetailScreen` y `StationDetailScreen`: `val scope = rememberCoroutineScope()`, `val copiedText = stringResource(Res.string.detail_share_copied)` y `onShareCopied = { scope.launch { snackbar.showSnackbar(copiedText) } }` (cada uno tiene ya su `SnackbarHostState`).
- [x] **18.6** `:androidApp:assembleDebug`, puerta de iOS, `:shared:compileKotlinWasmJs`, detekt y `ArchitectureTest` (con candado) → verde.
- [x] **18.7 Commit:** `git add` de los ficheros de la tarea; `git commit -m "feat: compartir en web copia al portapapeles si no hay Web Share (R5-D6)"`.

#### Tarea 19: Abrir y compartir en el navegador, y cierre de PR3 (Sonnet; cierre, sesión principal)

- [x] **19.1** Chromium: «Cómo llegar» en la ficha abre una pestaña nueva con `https://www.google.com/maps/dir/?api=1&destination=<lat>,<lon>` (`browser_tabs` la lista); no la bloquea el bloqueador de ventanas (si la bloquea: la activación del usuario no llega a través del canvas; anotarlo como riesgo y escalar a Opus). «Compartir», **sin abrir nunca la hoja real del sistema** (en Windows puede abrir la de Windows y colgar la prueba): (a) con Web Share, sustituirlo antes de pulsar por un falso que guarda su argumento, con `browser_evaluate`: `Object.defineProperty(navigator, 'share', { configurable: true, value: (d) => { window.__shared = d; return Promise.resolve(); } })`; tras pulsar, `window.__shared.text` contiene el nombre, el precio, la dirección y el enlace de Google Maps, y no sale «Copiado». (b) Sin Web Share (`delete Navigator.prototype.share` y `delete navigator.share` antes de pulsar): sale «Copiado al portapapeles» y el portapapeles tiene el texto (conceder `clipboard-read` y `clipboard-write` en el contexto y leer `navigator.clipboard.readText()`).
- [x] **19.2** Puerta completa de §3, con `testAndroidHostTest` **×3 `--rerun-tasks`** (el ViewModel del banner combina flujos).
- [x] **19.3** `AGENTS.md` §5 (Room): tras «**una sola pestaña** puede abrir la base», añadir «; la segunda lo sabe por Web Locks (`StorageOwnership`, `WebStorageOwnership`) y el banner de la raíz lo dice sin «Reintentar» (D8)». `mobiai brain save decision` con D8 aplicada, P3, P4 y el `maximumAge` de la geolocalización. Traspaso `docs/handoff/2026-10-24-web-r7-pr3.md`. Commit `docs: R7 PR3 hecho` (con las capturas).

---

### PR4 · `feat/web-atras` — «atrás» del navegador y Escape

**Requiere P1 respondida.** Las tareas de este PR **las desglosa Opus como anexo a este plan** (`## Anexo P1`) con el informe `r7-atras.md` delante, porque el código exacto (artefacto, clase de `BrowserInput` o de la entrada propia del despachador) sale del spike. Lo que fija este plan:

#### Tarea 20: Dependencia, si P1 = A (Haiku)

- [ ] **20.1** Añadir al catálogo **exactamente** el grupo, artefacto y versión que el usuario apruebe (informe `r7-atras.md`), declararlo en `wasmJsMain.dependencies` y comprobar con `:shared:dependencies --configuration wasmJsCompileClasspath` que no quedan dos grupos con las mismas clases. Android e iOS: `:shared:dependencies --configuration androidRuntimeClasspath` (o la que exista) sin cambios de versión de `navigationevent` salvo que el usuario lo haya aprobado. Commit `chore: navigationevent <versión> para el «atrás» del navegador (D10)`.

#### Tarea 21: `HandleBack` de web (Sonnet)

- [ ] **21.1** `BackHandler.wasmJs.kt` con el manejador de `navigationevent-compose` validado en la Tarea 4.3 (`isBackEnabled = active`, `onBackCompleted = onBack`). Con él, Escape y el «atrás» del navegador llegan a `ExploreScreenContent` (`:132`) y a `ProfileEditorScreen` (`:53`); la cadena de pasos ya está probada (`ExploreBackTest`). Commit `feat: HandleBack en web (Escape y atrás cierran la ficha)`.

#### Tarea 22: Historial del navegador (Sonnet; Opus si falla CA4 dos veces)

- [ ] **22.1 Con A:** enganchar `BrowserInput` donde diga su KDoc (Tarea 4.4).
- [ ] **22.1 Con B:** `wasmJsMain/…/core/navigation/BrowserHistory.kt` con un `@Composable fun BrowserBackBridge()` llamado en `Main.kt` dentro de `ComposeViewport { BrowserBackBridge(); App() }`: una entrada de historial «centinela» (`history.pushState` sin URL) mientras **algún** manejador de «atrás» del despachador esté activo (`NavDisplay` con pila > 1 o cualquier `HandleBack` activo; así se sincroniza la pila de Navigation 3 y no solo los `HandleBack`); en `popstate`, si hay manejador activo, se dispara «atrás completado» por la entrada propia del despachador y se vuelve a poner el centinela; si no, se deja salir. Sin URLs.
- [ ] **22.2** CA1–CA7 de la Tarea 4 en Chromium a 412 y 1440 px; capturas `r7-atras-*`. Commit `feat: el «atrás» del navegador recorre la app (D10)`.

#### Tarea 23: Cierre de PR4 (sesión principal)

- [ ] **23.1** Puerta completa de §3. `AGENTS.md` §6 «Navegación»: «En web, Escape y el «atrás» del navegador pasan por `navigationevent` (D10, `<A o B>`): `HandleBack` y la pila de `NavDisplay`; sin URLs profundas.» Borrar la rama local `spike/web-atras` (`git branch -D spike/web-atras`: es local y no se integra; si el usuario prefiere conservarla, no se borra). `mobiai brain save decision` con P1. Traspaso `docs/handoff/2026-10-24-web-r7-pr4.md`. Commit `docs: R7 PR4 hecho`.

### Anexo P1 · PR4 con P1 = B (puente propio, sin dependencia nueva)

> **Respuesta del usuario a P1: B.** Es el puente propio con `history.pushState`/`popstate` sobre el despachador de `navigationevent` **1.1.1, que ya se resuelve**. Este anexo **sustituye** a las Tareas 20–23 de arriba, que se dejan como estaban por historia; sus casillas se marcan desde aquí, en 23.6. Se ejecuta en la rama `feat/web-atras`, un subagente por tarea. Entradas: `docs/refactor/spikes/r7-atras.md` y el commit del spike `c787ea3` (rama local `spike/web-atras`; se lee con `git show c787ea3:<ruta>`, sin cambiar de rama). El código de este anexo ya incorpora lo que hace falta del spike.
>
> **Dependencias: ninguna.** No se tocan `gradle/libs.versions.toml` ni `shared/build.gradle.kts`. Llegan como transitivas de `navigation3-ui` y compilan sin declararlas (VERIFICADO en el spike, §3 y §5): `NavigationBackHandler`, `rememberNavigationEventState`, `NavigationEventInfo`, `NavigationEventInput`, `NavigationEventDispatcher` y `LocalNavigationEventDispatcherOwner`.
> - **PARADA condicional:** si alguna tarea no compila porque el compilador deja de ver esas clases, nada de declararlas por cuenta propia. Se pregunta al usuario si declara `androidx.navigationevent:navigationevent` y `:navigationevent-compose` **1.1.1** en `wasmJsMain`, que sería una entrada nueva en el catálogo.
> - Nota no bloqueante: al subir `navigation3`, la versión transitiva puede cambiar sin aviso. Se revisa entonces.

**API comprobada** (DOCUMENTADO en `navigationevent-1.1.1-sources.jar` y `navigationevent-compose-1.1.1-sources.jar` de la caché de Gradle, `~/.gradle/caches/modules-2/files-2.1/androidx.navigationevent/`):
- `rememberNavigationEventState(currentInfo: T, backInfo: List<T> = emptyList(), forwardInfo: List<T> = emptyList()): NavigationEventState<T>`, con `T : NavigationEventInfo`. `NavigationEventInfo.None` es un `object` público.
- `NavigationBackHandler(state: NavigationEventState<out NavigationEventInfo>, isBackEnabled: Boolean = true, onBackCancelled: () -> Unit = {}, onBackCompleted: () -> Unit)`. Copia `isBackEnabled` y `onBackCompleted` al manejador en un `SideEffect`, en cada composición.
- `NavigationEventInput`, abstracta y pública:
  - `onAdded(dispatcher)`, `onRemoved()` y `onHasEnabledHandlersChanged(hasEnabledHandlers)` son protegidas y abiertas.
  - `dispatchOnBackCompleted()` es protegida y final. Si no hay un gesto predictivo en curso, añade el `started` que exige el despachador.
- `NavigationEventDispatcher.addInput(input)` llama en el acto, y en este orden, a `onAdded`, `onHistoryChanged` y `onHasEnabledHandlersChanged(<valor actual>)`. Sin prioridad, la entrada recibe «hay **algún** manejador activo» (de cualquier prioridad).
- El setter de `NavigationEventHandler.isBackEnabled` llama **de forma síncrona** a `refreshEnabledHandlers()`, que avisa a las entradas **solo cuando cambia** el agregado. Consecuencias:
  - Al recomponer, si el último manejador se desactiva, la entrada lo sabe dentro del mismo `SideEffect`.
  - Si tras un paso quedan manejadores activos, **no llega ningún aviso**. Por eso el spike tenía que volver a mirar al cabo de 60 ms.

**Diseño.** Corrige los defectos del informe (§5 y §7):

1. **Rearmado inmediato, sin la espera de 60 ms.**
   - Cuando llega el `popstate` del centinela, se pone **en el acto** un centinela nuevo y después se despacha un «atrás». En ese momento los manejadores aún constan activos, porque la UI no se ha recompuesto.
   - Si al recomponer ya no queda ningún manejador, el despachador avisa con `false` y el centinela se retira con `history.back()`.
   - Siempre converge, sin temporizador ni corrutinas: donde había una espera arbitraria hay ahora un aviso que el despachador garantiza. Por eso la puerta va sin ×3.
   - **Riesgo residual:**
     - (a) Al cerrar el último paso hay un `pushState` seguido de un `back()`. No se ve, pero deja una entrada hacia «adelante» (punto 3).
     - (b) Dos «atrás» dentro del mismo fotograma: el segundo llega a un manejador que aún consta activo y puede no hacer nada en vez de salir; el usuario tiene que volver a pulsar.
   - **Alternativa** si en el navegador se ve parpadeo o se pierden pasos: rearmar tras dos `withFrameNanos` desde el `@Composable` del puente. Se escala a Opus antes de cambiarlo.
2. **Centinela marcado.** Cada centinela lleva `{ gasolinerasBack: true }` en `history.state`. El `popstate` se interpreta por la entrada en la que se cae (con marca o sin ella), y no por un indicador de «ignorar el siguiente». Así no se confunden la retirada propia, el «atrás» del usuario y el «adelante». Una retirada pendiente bloquea los `pushState` hasta que llegue su `popstate`, para no apilar entradas a medias.
3. **Botón «adelante» del navegador.** Nunca reabre nada: la app no tiene «adelante».
   - Si cae en un centinela ya retirado, la app lo vuelve a retirar sin despachar nada. El usuario no ve ningún cambio, aunque el botón «adelante» puede seguir activo.
   - Si en ese momento hay algún manejador activo, el centinela se adopta tal cual, sin añadir otra entrada.
4. **Recarga (CA6).** Al arrancar, si la entrada actual lleva la marca (se recargó sobre un centinela), se le **quita** con `history.replaceState(null, "")` y pasa a ser la entrada base de la app.
   - **No** se hace `back()` al arrancar ni se **reutiliza** como centinela (era la mejora que proponía el informe).
   - Motivo: tras recargar, la entrada de debajo pertenece al documento anterior. Volver a ella es una navegación entre documentos: recarga la app y no hay `popstate` (SUPUESTO según la especificación de HTML; se comprueba en 22b.9).
   - Si se reutilizara, el primer «atrás» con la ficha abierta recargaría la app en vez de cerrarla. Si se hiciera `back()` al arrancar, la app se cargaría dos veces.
   - **Coste aceptado:** tras recargar sobre un centinela queda **un** «atrás» de más (la entrada del documento anterior, que recarga Explorar) antes de salir. En el spike eran unos 2. No se pueden quitar entradas del historial sin la Navigation API.
5. **Lógica pura en `commonMain` y cáscara fina en web.**
   - `reduceSentinel(estado, evento) -> (estado, acciones)` va en `commonMain/…/core/navigation/BackSentinel.kt`. Se prueba en `commonTest` comparando el valor completo; es una función pura y no necesita fakes.
   - La cáscara (`BrowserBackInput` y `BrowserBackBridge`) va en `wasmJsMain/…/core/navigation/BrowserBackBridge.kt`: lee `history.state`, ejecuta las acciones y despacha.
   - Va en `core/navigation` y **no** en `core/platform`, que es donde la puso el spike. `ArchitectureTest` trata `core/platform/` como código con texto de usuario, y los `js("…")` con espacios incumplirían la regla de literales.

**La cadena de «atrás» real en web tras PR2.** Sin hoja, `sheetForBack` da `PEEK` y `closeDetailEvent(…, sheetEnabled = false)` da `SelectionCleared`, que cierra la ficha y la selección a la vez. La cadena queda así, igual a 412 y a 1440 px: panel de sugerencias → menú de herramientas → ficha (con su selección) → salir de la app. En web **no hay pasos de hoja ni de selección suelta**, a diferencia de los CA2 de la Tarea 4, medidos antes de PR2. Si apareciera un paso de selección sin ficha, se anota en el informe; no se persigue.

#### Tarea 20 (anexo): dependencia — **no aplica** (P1 = B)

Nada que hacer: con B no se sube ni se declara ninguna dependencia. La casilla 20.1 de arriba se marca como «no aplica (P1 = B)» en 23.6.

#### Tarea 21 (anexo): `HandleBack` web con `NavigationBackHandler` (Sonnet)

**Files:** Modify `shared/src/wasmJsMain/kotlin/com/example/gasolineras/core/platform/BackHandler.wasmJs.kt`.

*Sin test de unidad: solo engancha una API, y la cadena de pasos ya está probada en `ExploreBackTest`. Se comprueba con Escape en el navegador.*

- [x] **21.1 (Sonnet)** Sustituir el contenido del fichero por:

```kotlin
package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

// Back goes through the navigationevent dispatcher that Navigation 3 uses: Escape (Compose's own input) and the
// browser's back (BrowserBackBridge, core/navigation) reach the innermost enabled handler first.
@Composable
actual fun HandleBack(active: Boolean, onBack: () -> Unit) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = active,
        onBackCompleted = onBack,
    )
}
```

- [x] **21.2 (Sonnet)** Con candado, cada una en su invocación: `./gradlew :shared:compileKotlinWasmJs` y `./gradlew :shared:detekt` → verde. Si no compila por los imports de `androidx.navigationevent`, se aplica la **PARADA** de la cabecera del anexo.
- [x] **21.3 (Sonnet) Escape en Chromium** (CA3; CA4 y CA5 con Escape):
  - Preparación: `./gradlew :shared:wasmJsBrowserDistribution` (con candado, sola), servidor y Chromium según §3.
  - Escape solo llega a Compose si el lienzo tiene el foco. Antes de cada caso, clic en una zona neutra: la cabecera de la lista, nunca una tarjeta.
  - A **412×915**:
    - (a) Foco en el buscador y «Mad» escrito (panel de sugerencias abierto): Escape lo cierra y el texto se queda. Si Escape, con el foco en el campo, no cierra el panel, se anota como hallazgo y no se arregla aquí.
    - (b) Menú de herramientas abierto: Escape lo cierra.
    - (c) Ficha abierta desde la lista: Escape vuelve a la lista.
    - (d) Nada abierto: Escape no hace nada; la pantalla y la URL no cambian.
  - A **1440×900**: con la ficha en el panel derecho, Escape la cierra (y quita la selección). Otro Escape no hace nada.
  - Editar coche (Mi coche → Editar):
    - Sin cambios: Escape vuelve a Mi coche, que es un solo paso (CA4).
    - Con un cambio: Escape muestra el diálogo de descartar (CA5).
  - Capturas del estado final: `docs/refactor/spikes/r7-atras-escape-ficha-412.png` y `r7-atras-escape-ficha-1440.png`.
  - El «atrás» del navegador **aún sale de la app**: es la Tarea 22 y aquí no se comprueba.
- [x] **21.4 (Sonnet) Commit:** `git add shared/src/wasmJsMain/kotlin/com/example/gasolineras/core/platform/BackHandler.wasmJs.kt docs/refactor/spikes/r7-atras-escape-ficha-412.png docs/refactor/spikes/r7-atras-escape-ficha-1440.png` y `git commit -m "feat: HandleBack en web (Escape cierra la ficha)"`.

#### Tarea 22a (anexo): máquina del centinela, pura y probada (Sonnet, TDD)

**Files:** Create `shared/src/commonMain/kotlin/com/example/gasolineras/core/navigation/BackSentinel.kt`; Test `shared/src/commonTest/kotlin/com/example/gasolineras/core/navigation/BackSentinelTest.kt`.

- [x] **22a.1 (Sonnet) Esqueleto.** Los tipos van completos; `reduceSentinel` todavía no cambia nada:

```kotlin
// shared/src/commonMain/kotlin/com/example/gasolineras/core/navigation/BackSentinel.kt
package com.example.gasolineras.core.navigation

/** Where the browser history stands for the web back bridge (D10, option B). */
internal enum class SentinelPhase {
    /** No sentinel: the current entry is the app's plain entry. */
    IDLE,

    /** The current entry is the sentinel: the browser's back pops it, and that pop is one back step. */
    ARMED,

    /** `history.back()` was asked to drop the sentinel and its `popstate` has not arrived yet: nothing is pushed. */
    RETIRING
}

/**
 * @param handlersEnabled whether the navigationevent dispatcher has any enabled back handler (last value it sent).
 * @param started whether the bridge is attached to the dispatcher; before and after, the history is left alone.
 */
internal data class SentinelState(
    val phase: SentinelPhase = SentinelPhase.IDLE,
    val handlersEnabled: Boolean = false,
    val started: Boolean = false
)

/** What reaches the bridge. `onSentinel` is read from `history.state` when the event happens. */
internal sealed interface SentinelEvent {
    /** The bridge was added to the dispatcher (page load or reload). */
    data class Started(val onSentinel: Boolean) : SentinelEvent

    /** The bridge was removed from the dispatcher. */
    data object Stopped : SentinelEvent

    /** The dispatcher reports whether any back handler is enabled; it only reports changes. */
    data class HandlersChanged(val enabled: Boolean) : SentinelEvent

    /** The browser fired `popstate` (back or forward inside the app's document); the current entry already changed. */
    data class PopState(val onSentinel: Boolean) : SentinelEvent
}

/** What the bridge must do, in order. */
internal enum class HistoryAction {
    /** `history.pushState(marker, "")`: a sentinel on top of the current entry, no URL. */
    PUSH_SENTINEL,

    /** `history.replaceState(null, "")`: the current entry stops being a sentinel. */
    UNMARK_CURRENT,

    /** `history.back()`: asynchronous, a `popstate` follows. */
    GO_BACK,

    /** One "back completed" through the navigationevent dispatcher. */
    DISPATCH_BACK
}

internal data class SentinelTransition(
    val state: SentinelState,
    val actions: List<HistoryAction> = emptyList()
)

/**
 * Keeps the browser's back button in step with the app's back handlers (D10, option B): while any handler is enabled
 * there is exactly one sentinel entry on top of the app's entry; the browser's back pops it and that pop is one "back
 * completed"; when no handler is left the sentinel is retired, so the next back leaves the app. Forward never reopens
 * anything. Pure: the web input (BrowserBackBridge.kt, wasmJsMain) feeds it events and carries out the actions.
 */
internal fun reduceSentinel(state: SentinelState, event: SentinelEvent): SentinelTransition = SentinelTransition(state)
```

- [x] **22a.2 (Sonnet) Tests que fallan:**

```kotlin
// shared/src/commonTest/kotlin/com/example/gasolineras/core/navigation/BackSentinelTest.kt
package com.example.gasolineras.core.navigation

import com.example.gasolineras.core.navigation.HistoryAction.DISPATCH_BACK
import com.example.gasolineras.core.navigation.HistoryAction.GO_BACK
import com.example.gasolineras.core.navigation.HistoryAction.PUSH_SENTINEL
import com.example.gasolineras.core.navigation.HistoryAction.UNMARK_CURRENT
import com.example.gasolineras.core.navigation.SentinelPhase.ARMED
import com.example.gasolineras.core.navigation.SentinelPhase.IDLE
import com.example.gasolineras.core.navigation.SentinelPhase.RETIRING
import kotlin.test.Test
import kotlin.test.assertEquals

class BackSentinelTest {

    @Test
    fun `given a plain entry and nothing open when the bridge starts then the history is left alone`() {
        // GIVEN
        val state = SentinelState()

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.Started(onSentinel = false))

        // THEN
        assertEquals(SentinelTransition(running(IDLE, handlersEnabled = false)), result)
    }

    @Test
    fun `given a reload on a sentinel when the bridge starts then the entry is unmarked without going back`() {
        // GIVEN: the entry below belongs to the previous document; going back to it would load the app again
        val state = SentinelState()

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.Started(onSentinel = true))

        // THEN
        assertEquals(SentinelTransition(running(IDLE, handlersEnabled = false), listOf(UNMARK_CURRENT)), result)
    }

    @Test
    fun `given nothing open when a back handler is enabled then one sentinel is pushed`() {
        // GIVEN
        val state = running(IDLE, handlersEnabled = false)

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.HandlersChanged(enabled = true))

        // THEN
        assertEquals(SentinelTransition(running(ARMED, handlersEnabled = true), listOf(PUSH_SENTINEL)), result)
    }

    @Test
    fun `given an armed sentinel when the handlers are reported enabled again then no other sentinel is pushed`() {
        // GIVEN
        val state = running(ARMED, handlersEnabled = true)

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.HandlersChanged(enabled = true))

        // THEN
        assertEquals(SentinelTransition(state), result)
    }

    @Test
    fun `given steps left when the user pops the sentinel then a new one is pushed and one step is dispatched`() {
        // GIVEN: the UI has not recomposed yet, so the dispatcher still reports enabled handlers
        val state = running(ARMED, handlersEnabled = true)

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.PopState(onSentinel = false))

        // THEN: pushed first, so a handler that turns off while dispatching retires a sentinel that exists
        assertEquals(
            SentinelTransition(running(ARMED, handlersEnabled = true), listOf(PUSH_SENTINEL, DISPATCH_BACK)),
            result
        )
    }

    @Test
    fun `given an armed sentinel when the last handler turns off then the sentinel is retired`() {
        // GIVEN: back or Escape closed the last step and the UI recomposed
        val state = running(ARMED, handlersEnabled = true)

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.HandlersChanged(enabled = false))

        // THEN
        assertEquals(SentinelTransition(running(RETIRING, handlersEnabled = false), listOf(GO_BACK)), result)
    }

    @Test
    fun `given the sentinel is retiring when its popstate arrives then nothing is dispatched`() {
        // GIVEN
        val state = running(RETIRING, handlersEnabled = false)

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.PopState(onSentinel = false))

        // THEN
        assertEquals(SentinelTransition(running(IDLE, handlersEnabled = false)), result)
    }

    @Test
    fun `given the sentinel is retiring when a handler is enabled then nothing is pushed until its popstate`() {
        // GIVEN
        val state = running(RETIRING, handlersEnabled = false)

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.HandlersChanged(enabled = true))

        // THEN
        assertEquals(SentinelTransition(running(RETIRING, handlersEnabled = true)), result)
    }

    @Test
    fun `given a handler enabled while retiring when the popstate arrives then a new sentinel is pushed`() {
        // GIVEN
        val state = running(RETIRING, handlersEnabled = true)

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.PopState(onSentinel = false))

        // THEN
        assertEquals(SentinelTransition(running(ARMED, handlersEnabled = true), listOf(PUSH_SENTINEL)), result)
    }

    @Test
    fun `given the sentinel was retired when the user goes forward onto it then it is retired again`() {
        // GIVEN: nothing open and the old sentinel is the forward entry
        val state = running(IDLE, handlersEnabled = false)

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.PopState(onSentinel = true))

        // THEN: forward reopens nothing
        assertEquals(SentinelTransition(running(RETIRING, handlersEnabled = false), listOf(GO_BACK)), result)
    }

    @Test
    fun `given no sentinel when a popstate arrives then nothing is dispatched`() {
        // GIVEN
        val state = running(IDLE, handlersEnabled = false)

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.PopState(onSentinel = false))

        // THEN
        assertEquals(SentinelTransition(state), result)
    }

    @Test
    fun `given the bridge is not attached when a handler is enabled then the history is left alone`() {
        // GIVEN
        val state = SentinelState()

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.HandlersChanged(enabled = true))

        // THEN
        assertEquals(SentinelTransition(SentinelState(handlersEnabled = true)), result)
    }

    @Test
    fun `given the editor over the garage when back is pressed twice then two steps close and the sentinel is retired`() {
        // GIVEN: Explore, then My car, then the profile editor; the dispatcher reports handlers once they are composed
        val events = listOf(
            SentinelEvent.Started(onSentinel = false),
            SentinelEvent.HandlersChanged(enabled = true),
            // back (editor to My car; handlers stay enabled, no report), back (My car to Explore)
            SentinelEvent.PopState(onSentinel = false),
            SentinelEvent.PopState(onSentinel = false),
            // Explore with nothing open: the last handler turns off and the retirement's popstate arrives
            SentinelEvent.HandlersChanged(enabled = false),
            SentinelEvent.PopState(onSentinel = false)
        )

        // WHEN
        val result = events.fold(SentinelTransition(SentinelState())) { acc, event ->
            val next = reduceSentinel(acc.state, event)
            SentinelTransition(next.state, acc.actions + next.actions)
        }

        // THEN: two steps, no sentinel left, so a third back leaves the app
        assertEquals(
            SentinelTransition(
                running(IDLE, handlersEnabled = false),
                listOf(PUSH_SENTINEL, PUSH_SENTINEL, DISPATCH_BACK, PUSH_SENTINEL, DISPATCH_BACK, GO_BACK)
            ),
            result
        )
    }

    private fun running(phase: SentinelPhase, handlersEnabled: Boolean) =
        SentinelState(phase = phase, handlersEnabled = handlersEnabled, started = true)
}
```

- [x] **22a.3 (Sonnet) Rojo** (con candado): `./gradlew :shared:testAndroidHostTest --tests "com.example.gasolineras.core.navigation.BackSentinelTest"`. Esperado: 11 de 13 fallan por aserción. Pasan los dos que esperan que no cambie nada: «…enabled again then no other sentinel is pushed» y «given no sentinel when a popstate arrives…». Si alguno falla por compilación, se corrige el test o el esqueleto, nunca la aserción.
- [x] **22a.4 (Sonnet) Implementación.** Se sustituye `reduceSentinel` y se añaden dos funciones privadas al final del fichero:

```kotlin
internal fun reduceSentinel(state: SentinelState, event: SentinelEvent): SentinelTransition = when (event) {
    is SentinelEvent.Started -> settle(
        SentinelState(handlersEnabled = state.handlersEnabled, started = true),
        before = if (event.onSentinel) listOf(HistoryAction.UNMARK_CURRENT) else emptyList()
    )
    SentinelEvent.Stopped -> SentinelTransition(SentinelState())
    is SentinelEvent.HandlersChanged -> settle(state.copy(handlersEnabled = event.enabled))
    is SentinelEvent.PopState -> popState(state, event.onSentinel)
}

private fun popState(state: SentinelState, onSentinel: Boolean): SentinelTransition = when {
    !state.started -> SentinelTransition(state)
    // Forward onto a sentinel this tab left behind: it is ours again (settle retires it if nothing is open).
    onSentinel -> settle(state.copy(phase = SentinelPhase.ARMED))
    // The user's back popped the armed sentinel: a new one goes on top at once, then one step back.
    state.phase == SentinelPhase.ARMED ->
        settle(state.copy(phase = SentinelPhase.IDLE), after = listOf(HistoryAction.DISPATCH_BACK))
    // The sentinel's own retirement, or a pop the bridge did not arm: nothing to dispatch.
    else -> settle(state.copy(phase = SentinelPhase.IDLE))
}

/** Puts the history where [state] says: one sentinel while a handler is enabled, none otherwise. */
private fun settle(
    state: SentinelState,
    before: List<HistoryAction> = emptyList(),
    after: List<HistoryAction> = emptyList()
): SentinelTransition {
    val (settled, moves) = when {
        !state.started -> state to emptyList<HistoryAction>()
        state.handlersEnabled && state.phase == SentinelPhase.IDLE ->
            state.copy(phase = SentinelPhase.ARMED) to listOf(HistoryAction.PUSH_SENTINEL)
        !state.handlersEnabled && state.phase == SentinelPhase.ARMED ->
            state.copy(phase = SentinelPhase.RETIRING) to listOf(HistoryAction.GO_BACK)
        else -> state to emptyList<HistoryAction>()
    }
    return SentinelTransition(settled, before + moves + after)
}
```

- [x] **22a.5 (Sonnet) Verde** (con candado, cada una en su invocación): `BackSentinelTest`, `--tests "com.example.gasolineras.ArchitectureTest"` y `./gradlew :shared:detekt`, todo en verde. Si detekt marca `CyclomaticComplexMethod` o similar en `settle`/`popState`, se parte la función; no se toca la línea base.
- [x] **22a.6 (Sonnet) Commit:** `git add` de los dos ficheros y `git commit -m "feat: lógica pura del centinela de «atrás» en web (D10)"`.

#### Tarea 22b (anexo): puente con el navegador y comprobación (Sonnet; Opus si CA4 falla dos veces)

**Files:** Create `shared/src/wasmJsMain/kotlin/com/example/gasolineras/core/navigation/BrowserBackBridge.kt`; Modify `shared/src/wasmJsMain/kotlin/com/example/gasolineras/Main.kt` y `docs/refactor/spikes/r7-atras.md` (sección nueva al final); Create las capturas `docs/refactor/spikes/r7-atras-*.png`.

*Sin test de unidad: es una cáscara de `js()` y `kotlinx.browser` sin lógica (la lógica está en 22a). Se comprueba en Chromium.*

- [x] **22b.1 (Sonnet)** Crear `BrowserBackBridge.kt`:

```kotlin
package com.example.gasolineras.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.browser.window
import org.w3c.dom.events.Event

/**
 * Connects the browser's back and forward buttons to the navigationevent dispatcher that Navigation 3 and HandleBack
 * share (D10, option B; docs/refactor/spikes/r7-atras.md). Called once in Main.kt, inside ComposeViewport, before App.
 */
@Composable
fun BrowserBackBridge() {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    DisposableEffect(dispatcher) {
        val input = BrowserBackInput()
        dispatcher?.addInput(input)
        onDispose { dispatcher?.removeInput(input) }
    }
}

/** The dispatcher's input for the browser: feeds [reduceSentinel] and carries out its actions. No URLs. */
private class BrowserBackInput : NavigationEventInput() {
    private var state = SentinelState()
    private val onPopState: (Event) -> Unit = { handle(SentinelEvent.PopState(onSentinel = currentEntryIsSentinel())) }

    override fun onAdded(dispatcher: NavigationEventDispatcher) {
        window.addEventListener("popstate", onPopState)
        handle(SentinelEvent.Started(onSentinel = currentEntryIsSentinel()))
    }

    override fun onRemoved() {
        window.removeEventListener("popstate", onPopState)
        handle(SentinelEvent.Stopped)
    }

    override fun onHasEnabledHandlersChanged(hasEnabledHandlers: Boolean) {
        handle(SentinelEvent.HandlersChanged(hasEnabledHandlers))
    }

    // The state is stored before acting: if an action makes the dispatcher call back, it finds the new state.
    private fun handle(event: SentinelEvent) {
        val transition = reduceSentinel(state, event)
        state = transition.state
        transition.actions.forEach(::perform)
    }

    private fun perform(action: HistoryAction) {
        when (action) {
            HistoryAction.PUSH_SENTINEL -> pushSentinelEntry()
            HistoryAction.UNMARK_CURRENT -> unmarkCurrentEntry()
            HistoryAction.GO_BACK -> window.history.back()
            HistoryAction.DISPATCH_BACK -> dispatchOnBackCompleted()
        }
    }
}

// The marker in history.state tells this app's sentinel entries apart, also after a reload.
@OptIn(ExperimentalWasmJsInterop::class)
private fun currentEntryIsSentinel(): Boolean =
    js("window.history.state != null && window.history.state.gasolinerasBack === true")

@OptIn(ExperimentalWasmJsInterop::class)
private fun pushSentinelEntry(): Unit = js("window.history.pushState({ gasolinerasBack: true }, '')")

@OptIn(ExperimentalWasmJsInterop::class)
private fun unmarkCurrentEntry(): Unit = js("window.history.replaceState(null, '')")
```

  Si el compilador pide `@OptIn(ExperimentalWasmJsInterop::class)` en la clase por `window` o `addEventListener` (el spike lo puso en su `BrowserBackInput`), se añade y nada más. **No se añade ningún `delay`, temporizador ni corrutina**: si algo no cuadra en el navegador, se para y se escala (22b.10).
- [x] **22b.2 (Sonnet)** `Main.kt`: solo cambia el bloque de `ComposeViewport`, más el import `com.example.gasolineras.core.navigation.BrowserBackBridge`:

```kotlin
    ComposeViewport {
        // The browser's back and forward buttons go through the same dispatcher as Escape and Navigation 3 (D10).
        BrowserBackBridge()
        App()
    }
```

- [x] **22b.3 (Sonnet)** Con candado, cada una en su invocación: `:shared:compileKotlinWasmJs`, `:shared:detekt` y `--tests "com.example.gasolineras.ArchitectureTest"` → verde. Después, `:shared:wasmJsBrowserDistribution` (sola) y el servidor (§3).
- [x] **22b.4 (Sonnet) Preparación en Chromium** (Playwright):
  - Por cada ancho, `browser_navigate` a `about:blank` y después a `http://127.0.0.1:8770/`, y esperar a la lista con `browser_wait_for`. Así «salir de la app» se ve como `about:blank`.
  - Herramientas:
    - Inspeccionar el historial: `browser_evaluate` con `() => [history.length, JSON.stringify(history.state), location.href]`.
    - Atrás: `browser_navigate_back`.
    - **Esperar a que se retire el centinela** (la retirada es asíncrona: nunca una lectura única ni una espera fija): `browser_run_code_unsafe` con `async (page) => { await page.waitForFunction(() => history.state === null, null, { timeout: 5000 }); }`. En adelante, «`history.state` pasa a `null`» significa esta espera.
    - Adelante: ver 22b.8.
  - **Invariante sin recargas:** justo al cargar la lista se anota `L0 = history.length`. Las entradas de recorridos anteriores se quedan detrás, así que el valor absoluto no sirve. Desde ahí, `history.length` nunca pasa de `L0 + 1` (un solo centinela) y, con nada abierto, `history.state` pasa a `null`.
  - Se apuntan los valores de cada paso para el informe (22b.11).
- [x] **22b.5 (Sonnet) CA1 y CA4 a 412×915.** Explorar → Mi coche → Editar coche, sin cambios.
  - Al abrir Mi coche, `history.state` es `{"gasolinerasBack":true}`. Al abrir el editor, `history.length` **no** sube (un solo centinela).
  - Atrás → Mi coche (**no** Explorar: CA4). Atrás → Explorar, y `history.state` pasa a `null` (la espera de 22b.4). Atrás → `about:blank`.
  - Exactamente **3** «atrás». Captura `r7-atras-editor-412.png`, en Mi coche tras el primer «atrás».
- [x] **22b.6 (Sonnet) CA2 a 412×915 y a 1440×900.** Cada caso empieza en Explorar con nada abierto:
  - (a) Panel de sugerencias («Mad» escrito): atrás lo cierra, el texto se queda y `history.state` vuelve a `null`.
  - (b) Menú de herramientas: atrás lo cierra; `null`.
  - (c) Ficha abierta desde la lista (a 412 px en el sitio de la lista; a 1440 px en el panel derecho): atrás la cierra y quita la selección; `null`.
  - Al final de cada ancho, un atrás más sale a `about:blank`: **ninguna entrada muerta**.
  - Capturas `r7-atras-ficha-412.png` y `r7-atras-ficha-1440.png`, en la lista tras cerrar la ficha con «atrás».
  - Escape, ya probado en 21.3, ahora también retira el centinela: con la ficha abierta, Escape la cierra, `history.state` pasa a `null` y un solo atrás sale.
- [x] **22b.7 (Sonnet) CA5 a 412×915.** En el editor, con un cambio: atrás muestra «¿Descartar cambios?» y `history.state` sigue marcado. Pulsar «Descartar» lleva a Mi coche. Atrás lleva a Explorar y otro atrás sale. Captura `r7-atras-editor-descartar-412.png` con el diálogo.
- [x] **22b.8 (Sonnet) «Adelante».** Tras cerrar la ficha con atrás (y con `history.state` ya en `null`), ir adelante contando los `popstate`. Esperar solo a `history.state === null` no prueba nada, porque ya era `null` antes de que llegue la navegación:

  ```js
  async (page) => {
    await page.evaluate(() => { window.__pops = 0; addEventListener('popstate', () => window.__pops++); history.forward(); });
    await page.waitForFunction(() => window.__pops >= 2 && history.state === null, null, { timeout: 5000 });
  }
  ```

  Son dos `popstate`: el de llegar al centinela y el de su retirada.
  - La ficha **no** se reabre y `history.state` vuelve a `null`.
  - Un atrás sale a `about:blank`, sin entradas muertas.
- [x] **22b.9 (Sonnet) CA6, recarga a 412×915.**
  - Abrir la ficha (`history.state` marcado) y recargar con `browser_run_code_unsafe`: `async (page) => { await page.reload(); }`. Esperar a la lista.
  - Se ve Explorar sin la ficha, la URL no cambia y `history.state` es `null` (se le quitó la marca).
  - Abrir otra vez la ficha y pulsar atrás: **la ficha se cierra sin recargar la página** (es la comprobación clave de que el diseño 4 no reutiliza el centinela). Captura `r7-atras-recarga-412.png`.
  - Comprobar el SUPUESTO del diseño 4:
    - `browser_evaluate` con `() => { window.__r7 = 1; }`, atrás, esperar a la lista y leer `window.__r7`.
    - Si vale `undefined`, la entrada del documento anterior recargó la app (lo esperado). Si vale `1`, fue un `popstate` del mismo documento.
    - Se anota cuántos «atrás» hacen falta hasta `about:blank` (esperado: 1 de más).
- [x] **22b.10 (Sonnet) Consola y fallos.**
  - `browser_console_messages` no muestra excepciones nuevas (por ejemplo, «This input is not added to any dispatcher»). El aviso de una segunda pestaña de Playwright no cuenta (informe §8).
  - Si falla un CA, **no** se prueban retrasos ni parches a ciegas: se anota lo observado y se para. Si es CA4 (doble paso o paso perdido) por segunda vez, se escala a Opus (high), con la alternativa de los dos `withFrameNanos` del diseño 1 como primera hipótesis.
- [x] **22b.11 (Sonnet) Informe.** Añadir al final de `docs/refactor/spikes/r7-atras.md` la sección `## 9. Resultado en PR4 (P1 = B, sin retraso fijo)`:
  - Una tabla CA1–CA6, más «Escape retira el centinela» y «Adelante», con lo observado a 412 y 1440 px y la etiqueta VERIFICADO.
  - Los valores de `history.length` y `history.state`.
  - El resultado del SUPUESTO de 22b.9.
  - Lo que queda sin verificar: el botón real del navegador (23.1), Firefox y Safari (PR5) y el gesto de «atrás» en móviles.
- [x] **22b.12 (Sonnet) Commit:** `git add shared/src/wasmJsMain/kotlin/com/example/gasolineras/core/navigation/BrowserBackBridge.kt shared/src/wasmJsMain/kotlin/com/example/gasolineras/Main.kt docs/refactor/spikes/r7-atras.md docs/refactor/spikes/r7-atras-editor-412.png docs/refactor/spikes/r7-atras-ficha-412.png docs/refactor/spikes/r7-atras-ficha-1440.png docs/refactor/spikes/r7-atras-editor-descartar-412.png docs/refactor/spikes/r7-atras-recarga-412.png` y `git commit -m "feat: el «atrás» del navegador recorre la app (D10)"`. Parar el servidor.

#### Tarea 23 (anexo): cierre de PR4 (sesión principal; pasos mecánicos en Haiku)

- [ ] **23.1 (sesión principal) Botón real del navegador: lo comprueba el usuario.** **Riesgo SUPUESTO:** Chrome se salta, con su botón de «atrás», las entradas que una página añade sin activación del usuario, y el centinela rearmado en `popstate` no la tiene. `page.goBack()` de Playwright probablemente no aplica esa regla, así que 22b no la cubre.
  - Con el servidor en marcha, se pide al usuario que, en su Chrome, abra una pestaña con cualquier página y después `http://127.0.0.1:8770/`. Luego hace dos pruebas, **sin hacer clic entre un «atrás» y el siguiente**, con el botón «atrás», con Alt+← y, si tiene, con el botón lateral del ratón:
    - (a) Ficha abierta: atrás la cierra; otro atrás sale.
    - (b) Mi coche → Editar coche: atrás ×3 lleva a Mi coche, luego a Explorar y luego fuera.
  - **Si sale de la app antes de tiempo, es una PARADA:** se escala a Opus (high) y se pregunta al usuario con opciones. Candidatas: rearmar en la siguiente activación del usuario (`pointerdown`/`keydown`), a cambio de que un segundo «atrás» sin tocar la página salga; o `CloseWatcher` donde exista. No se integra el PR sin esa respuesta.
  - El resultado se anota en `r7-atras.md` §9.
- [x] **23.2 (Haiku) Puerta completa de §3, sin ×3**: la lógica es pura y la cáscara no tiene corrutinas.
  - Esperado en host: **553 + 13 = 566** tests (la línea base de PR3 más `BackSentinelTest`). En el navegador: **497 + 13 = 510**. Si la suma no cuadra, se explica la diferencia en el traspaso.
  - CA7: `:androidApp:assembleDebug` y `:shared:testAndroidHostTest` en verde, y Android sin cambios (no se ha tocado `androidMain`).
- [x] **23.3 (Haiku) `AGENTS.md` §6, «Navegación»** (línea 120). Al final del punto, tras «…sustituyen al panel dividido hecho a mano.», añadir: « En web, Escape y el «atrás» del navegador pasan por el despachador de `navigationevent` (D10, opción B): el `actual` web de `HandleBack` usa `NavigationBackHandler`, y `BrowserBackBridge` (`wasmJsMain/…/core/navigation/`) mantiene una sola entrada centinela, marcada en `history.state`, mientras haya algún manejador activo (lógica pura `reduceSentinel` en `commonMain`, probada en `commonTest`); sin URLs profundas; «adelante» no reabre nada.» En §2, la línea base de tests pasa a la cifra medida en 23.2.
- [x] **23.4 (Haiku) Brain:** `mobiai brain save decision --title "R7: «atrás» del navegador con puente propio (P1 = B)" --platform kmp --area web --status active --body "2026-10-25. P1 = B: sin dependencia nueva; navigationevent 1.1.1 transitiva de navigation3-ui. HandleBack web = NavigationBackHandler (Escape). BrowserBackBridge: un centinela marcado en history.state mientras haya manejadores; rearmado inmediato tras popstate y retirada al aviso de false del despachador (sin retraso fijo); al arrancar sobre un centinela se desmarca (replaceState), no se reutiliza. Adelante no reabre nada. Reabrir A (BrowserInput 1.2.x) cuando salga de experimental. Resultado del botón real de Chrome: <23.1>."`
- [ ] **23.5 (sesión principal) Rama del spike:** se pregunta al usuario si se borra `spike/web-atras` (`git branch -D spike/web-atras`). Es local y no se integra, pero el código del spike solo vive ahí; el informe cita `c787ea3`. Si prefiere conservarla, no se borra.
- [x] **23.6 (Haiku) Casillas, traspaso y commit.**
  - Casillas: marcar las de este anexo y, arriba, 20.1 («no aplica (P1 = B)»), 21.1, las dos 22.1 (la de A como «no aplica»), 22.2 y 23.1, cada una con «(ver Anexo P1)», y 4.7 (P1 respondida).
  - Traspaso `docs/handoff/<AAAA-MM-DD>-web-r7-pr4.md`, con la fecha del cierre y el formato de `/handoff`: estado, commits por hash, cifras de tests, resultado de 23.1, SUPUESTO de 22b.9, problemas abiertos (gesto de «atrás» en móviles; Firefox y Safari en PR5) y siguiente paso (PR5, `feat/web-pagina`, con P5).
  - `git add` de `docs/plans/2026-10-24-web-primera-version.md`, `AGENTS.md`, `.mobiai/brain/memories/decisions.md` y el traspaso; `git commit -m "docs: R7 PR4 hecho"`.
- [x] **23.7 (sesión principal)** Proponer al usuario el PR de `feat/web-atras`. Sin `push` ni PR sin su orden (`mobiai-create-pr` y `mobiai-mobile-finishing-branch`).

---

### PR5 · `feat/web-pagina` — página de entrada, accesibilidad y otros navegadores

#### Tarea 24: `index.html` e icono (Haiku)

**Files:** Modify `shared/src/wasmJsMain/resources/index.html`; Create `shared/src/wasmJsMain/resources/favicon.svg`.

- [x] **24.1** `favicon.svg` (surtidor de Material del icono de Android, `#B5F4F6` sobre `#00696D`):

```svg
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24">
  <rect width="24" height="24" rx="5" fill="#00696D"/>
  <path fill="#B5F4F6" transform="translate(2.4 2.4) scale(0.8)" d="M19.77,7.23l0.01,-0.01 -3.72,-3.72L15,4.56l2.11,2.11c-0.94,0.36 -1.61,1.26 -1.61,2.33 0,1.38 1.12,2.5 2.5,2.5 0.36,0 0.69,-0.08 1,-0.21v7.21c0,0.55 -0.45,1 -1,1s-1,-0.45 -1,-1V14c0,-1.1 -0.9,-2 -2,-2h-1V5c0,-1.1 -0.9,-2 -2,-2H6c-1.1,0 -2,0.9 -2,2v16h10v-7.5h1.5v5c0,1.38 1.12,2.5 2.5,2.5s2.5,-1.12 2.5,-2.5V9c0,-0.69 -0.28,-1.32 -0.73,-1.77zM12,10H6V5h6v5zM18,10c-0.55,0 -1,-0.45 -1,-1s0.45,-1 1,-1 1,0.45 1,1 -0.45,1 -1,1z"/>
</svg>
```

- [x] **24.2** `index.html` entero:

```html
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Gasolineras</title>
    <meta name="description" content="Precios de las gasolineras de España con los datos del Ministerio: la más barata cerca de ti, favoritas, coches, repostajes y rutas.">
    <link rel="icon" href="favicon.svg" type="image/svg+xml">
    <!-- Browser UI colour: the page background of each system theme (the same two colours as below). -->
    <meta name="theme-color" content="#f9f9fc" media="(prefers-color-scheme: light)">
    <meta name="theme-color" content="#111416" media="(prefers-color-scheme: dark)">
    <style>
        /* The first frame starts with the default settings (system theme): until Compose paints, the page shows the
           theme's surface colour so there is no white flash in dark mode. Both colours were sampled from the running
           app (light #f9f9fc, dark #111416); change them if the theme's surfaces change. */
        :root { color-scheme: light dark; }
        html, body { margin: 0; height: 100%; overflow: hidden; background: #f9f9fc; }
        /* Shown while the ~18 MB of the first load arrive (informe 19 §5); Main.kt removes it on the first frame. */
        #splash { position: fixed; inset: 0; display: flex; align-items: center; justify-content: center;
                  font: 16px system-ui, sans-serif; color: #44474e; }
        @media (prefers-color-scheme: dark) {
            html, body { background: #111416; }
            #splash { color: #c4c6d0; }
        }
    </style>
</head>
<body>
<div id="splash" role="status" aria-live="polite">Cargando gasolineras…</div>
<noscript>Gasolineras necesita JavaScript activado.</noscript>
<!-- At the end of the body: the viewport attaches to document.body, which must already exist. -->
<script type="application/javascript" src="shared.js"></script>
</body>
</html>
```

  (Los dos colores del texto del aviso son SUPUESTOS: comprobar en la captura que se leen sobre los dos fondos; si no, ajustarlos.)
- [x] **24.3 Commit:** `git add` de los dos ficheros; `git commit -m "feat: icono, descripción, theme-color y aviso de carga en la página web"`.

#### Tarea 25: Quitar el aviso de carga en el primer fotograma (Haiku)

**Files:** Modify `shared/src/wasmJsMain/kotlin/com/example/gasolineras/Main.kt`.

- [x] **25.1** Dentro de `ComposeViewport { … }`, antes de `App()` (y después de `BrowserBackBridge()` si PR4 lo puso ahí): `LaunchedEffect(Unit) { document.getElementById("splash")?.remove() }` (imports `androidx.compose.runtime.LaunchedEffect`, `kotlinx.browser.document`).
- [x] **25.2** `:shared:compileKotlinWasmJs` y distribución (con candado, sola); en Chromium con la CPU ralentizada ×4 (`browser_run_code_unsafe` con una sesión CDP: `Emulation.setCPUThrottlingRate { rate: 4 }`) se ve «Cargando gasolineras…» y desaparece al pintar la app; sin destello blanco en oscuro. Captura `r7-carga-*`.
- [x] **25.3 Commit:** `git add` de `Main.kt`; `git commit -m "feat: la web quita el aviso de carga al pintar"`.

#### Tarea 26: Accesibilidad básica comprobada (Sonnet)

**Files:** Create `docs/refactor/spikes/r7-accesibilidad.md`.

*Solo se anota lo comprobado con Playwright (árbol de accesibilidad y teclado); ningún lector de pantalla real: no se promete más.*

- [x] **26.1** `browser_snapshot` en Explorar, ficha, Mi Coche, Editar coche, Repostajes, Favoritas y Ruta: botones con nombre, encabezados, el buscador con nombre (Tarea 6), los campos de Ruta y del editor con nombre. Lista de los que no lo tengan.
- [x] **26.2** Teclado: Tab recorre la lista con foco visible; Enter abre la ficha; Escape la cierra (PR4); Tab llega a «Cómo llegar», «Compartir» y «Favorita»; se escribe en los campos.
- [x] **26.3** Reproducir el fallo de la hoja de Ajustes (informe 19 §8: tras cerrarla con Escape quedan 8 nodos en el árbol) con CMP 1.12.2: si sigue, se anota; **no** se busca un rodeo propio (informe 19 §11.2).
- [x] **26.4** Informe con lo comprobado, lo que falla y lo no comprobable (lector real, táctil). Los fallos nuevos con nombre accesible que salgan de 26.1 se arreglan aquí **solo** si son de un recurso de texto como la Tarea 6 (uno por commit, `fix: nombre accesible de …`); el resto pasa a R8 o R11 en la hoja de ruta.
- [x] **26.5 Commit:** `git add docs/refactor/spikes/r7-accesibilidad.md` (y los arreglos, si los hay, en sus commits); `git commit -m "docs: accesibilidad de la web comprobada en Chromium"`.

#### Tarea 27: Firefox y WebKit (Sonnet) — **parada P5**

- [x] **27.1** Preguntar P5 (§1.2). Con A y el permiso del usuario: `npx playwright install firefox webkit` (fuera del repositorio; sin tocar `package.json`).
- [x] **27.2 Lista de comprobación** en cada navegador (412 y 1440 px): carga y lista; ficha; favorita que persiste al recargar (OPFS); tema oscuro que persiste (`localStorage`); segunda pestaña con aviso (Web Locks); ubicación concedida y denegada; «Cómo llegar» abre pestaña; «Compartir» (hoja o «Copiado»); Escape y «atrás»; ruta calculada. Resultado en `docs/refactor/spikes/r7-navegadores.md` (tabla navegador × punto, con VERIFICADO o el fallo).
- [x] **27.3** Fallos: si un navegador no arranca la app (Kotlin/Wasm), anotarlo y no seguir con él; los fallos concretos pasan a bloques nuevos en la hoja de ruta (no se arreglan en este PR salvo que sean de una línea y con test).
- [x] **27.4 Commit:** `git add docs/refactor/spikes/r7-navegadores.md`; `git commit -m "docs: la web en Firefox y WebKit"`.

#### Tarea 28: Verificación completa de PR5 (sesión principal)

- [x] **28.1** Puerta completa de §3 con `testAndroidHostTest` ×3 `--rerun-tasks`.
- [x] **28.2** Tamaño de la distribución de producción frente a R3 (`r3-mediciones.md` §1): `du -cb shared/build/dist/wasmJs/productionExecutable/* | tail -1` y, sin `.map`, `find shared/build/dist/wasmJs/productionExecutable -type f ! -name "*.map" -exec cat {} + | wc -c`; gzip y brotli como R3 si las herramientas están (`gzip -6 -c <f> | wc -c`). Anotar en el traspaso.
- [x] **28.3 Recorrido de R7** en Chromium (412 y 1440 px): lista, ficha, favoritas, coches (crear, editar, borrar), repostajes (añadir y borrar), ruta; todo persiste al recargar.

#### Tarea 29: Paradas P6 (D9) y P7 (D11) (sesión principal)

- [x] **29.1** Preguntar P6 con los datos de 28.2 y el informe 19 §5. Anotar la respuesta en la hoja de ruta (R7) y en el brain.
- [x] **29.2** Preguntar P7 (proveedor y qué cuenta como «hecho»). Anotar la respuesta.
- [x] **29.3** Traspaso `docs/handoff/2026-10-24-web-r7-pr5.md` (con P6 y P7). Commit `docs: R7 PR5 hecho`. Proponer el PR.

---

### PR6 · `feat/web-cache-opfs` — caché de precios en OPFS *(solo si P6 = B)*

#### Tarea 30a: `PriceCache` pasa a `suspend` (Sonnet; mecánica con tests en verde)

**Files:** Modify `commonMain/…/core/data/PriceCache.kt`, `core/data/StationCache.kt`, `core/data/StationRepositoryImpl.kt:68-90`, `commonTest/…/testing/FakePriceCache.kt`, `androidHostTest/…/core/data/StationCacheTest.kt` (si llama a `read`/`save` fuera de `runTest`).

*Excepción de TDD (`AGENTS.md` §7): cambio de firma sin comportamiento nuevo; se verifica con los tests existentes.*

- [ ] **30a.1** `read` y `save` pasan a `suspend fun` en `PriceCache`, `NoPriceCache`, `StationCache` (cuerpos iguales) y `FakePriceCache`; `expired` no cambia. `StationRepositoryImpl` ya los llama dentro de `withContext(Dispatchers.Default)` en un `flow`: compila sin más. Los tests que los llamen fuera de una corrutina pasan a `runTest`.
- [ ] **30a.2** `testAndroidHostTest` entero, puerta de iOS y `compileKotlinWasmJs` (con candado) → verde, misma cifra de tests.
- [ ] **30a.3 Commit:** `refactor: la caché de precios es suspend (prepara OPFS)`.

#### Tarea 30b: Formato de texto de una entrada (Sonnet, TDD)

**Files:** Create `commonMain/…/core/data/PriceCacheText.kt`; Create test `commonTest/…/core/data/PriceCacheTextTest.kt`.

En OPFS se guarda texto (una línea con la marca de tiempo y otra con los bytes en Base64 de la biblioteca estándar) para que por la interoperabilidad solo pasen `String`.

- [ ] **30b.1 Esqueleto:**

```kotlin
package com.example.gasolineras.core.data

import kotlin.io.encoding.Base64

/** One cache entry as text: the save time (ms) on the first line and the bytes in Base64 on the second. */
internal object PriceCacheText {
    fun encode(savedAtMs: Long, bytes: ByteArray): String = ""

    /** null if the text is not a complete entry (the cache is disposable: a damaged entry is just a miss). */
    fun decode(text: String): CacheEntry? = null
}
```

- [ ] **30b.2 Tests que fallan:**

```kotlin
package com.example.gasolineras.core.data

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PriceCacheTextTest {

    @Test
    fun `given an entry when it is encoded and decoded then the bytes and the time come back`() {
        // GIVEN
        val bytes = byteArrayOf(0, 1, -1, 127, -128, 42)

        // WHEN
        val entry = assertNotNull(PriceCacheText.decode(PriceCacheText.encode(1_700_000_000_000, bytes)))

        // THEN
        assertEquals(1_700_000_000_000, entry.savedAtMs)
        assertContentEquals(bytes, entry.data)
    }

    @Test
    fun `given a text cut before the bytes when it is decoded then it is a miss`() {
        assertNull(PriceCacheText.decode("1700000000000"))
    }

    @Test
    fun `given a text with a broken time or broken bytes when it is decoded then it is a miss`() {
        assertNull(PriceCacheText.decode("yesterday\nAAEC"))
        assertNull(PriceCacheText.decode("1700000000000\n%%%"))
    }
}
```

- [ ] **30b.3 Rojo** (con candado, `--tests "com.example.gasolineras.core.data.PriceCacheTextTest"`): falla por aserción el primero (`decode` da `null`); pasan los otros dos.
- [ ] **30b.4 Implementación:**

```kotlin
    fun encode(savedAtMs: Long, bytes: ByteArray): String = "$savedAtMs\n${Base64.encode(bytes)}"

    fun decode(text: String): CacheEntry? {
        val time = text.substringBefore('\n', missingDelimiterValue = "").toLongOrNull() ?: return null
        val bytes = try {
            Base64.decode(text.substringAfter('\n'))
        } catch (_: IllegalArgumentException) {
            return null
        }
        return CacheEntry(bytes, time)
    }
```

  (si `Base64` pide `@OptIn(ExperimentalEncodingApi::class)` en Kotlin 2.4.21, añadirlo).
- [ ] **30b.5 Verde.** **Commit:** `feat: formato de texto de la caché de precios`.

#### Tarea 30c: `OpfsPriceCache` (Sonnet)

**Files:** Create `wasmJsMain/…/core/data/OpfsPriceCache.kt`; Modify `Modules.wasmJs.kt`; Modify `PriceCache.kt` (KDoc: «OPFS on web»).

- [ ] **30c.1** Implementación con la misma clave, versión y TTL que `StationCache` (`"$key-v3.txt"`, `StationCache.TTL_MS`) y el reloj inyectado (`get<Clock>()`):

```kotlin
package com.example.gasolineras.core.data

import kotlinx.coroutines.await
import kotlin.js.Promise
import kotlin.time.Clock

/** Web: each listing is a text file in the Origin Private File System (needs HTTPS, like the database). */
class OpfsPriceCache(private val clock: Clock) : PriceCache {
    private fun file(key: String) = "$key-v3.txt"

    override suspend fun read(key: String): CacheEntry? =
        opfsRead(file(key)).await<JsString?>()?.toString()?.let(PriceCacheText::decode)

    override suspend fun save(key: String, bytes: ByteArray) {
        opfsWrite(file(key), PriceCacheText.encode(clock.now().toEpochMilliseconds(), bytes)).await<JsAny?>()
    }

    override fun expired(entry: CacheEntry): Boolean =
        clock.now().toEpochMilliseconds() - entry.savedAtMs > StationCache.TTL_MS
}

// The parameters are read by the JavaScript bodies. A missing file or a refused OPFS answers null (a miss).
@Suppress("UnusedParameter")
@OptIn(ExperimentalWasmJsInterop::class)
private fun opfsRead(name: String): Promise<JsString?> = js(
    """(async () => {
    try {
        const dir = await navigator.storage.getDirectory();
        const file = await (await dir.getFileHandle(name)).getFile();
        return await file.text();
    } catch (e) { return null; }
})()"""
)

@Suppress("UnusedParameter")
@OptIn(ExperimentalWasmJsInterop::class)
private fun opfsWrite(name: String, text: String): Promise<JsAny?> = js(
    """(async () => {
    try {
        const dir = await navigator.storage.getDirectory();
        const writable = await (await dir.getFileHandle(name, { create: true })).createWritable();
        await writable.write(text);
        await writable.close();
    } catch (e) { }
    return null;
})()"""
)
```

  Los tipos de interoperabilidad (`JsString`, `Promise.await`) son los de Kotlin/Wasm en 2.4.21: si el compilador pide otros (`toJsString`, `kotlin.js.JsString`), ajustarlos sin cambiar el diseño; escalar a Opus si el mismo error sale dos veces.
- [ ] **30c.2** `Modules.wasmJs.kt`: `single<PriceCache> { OpfsPriceCache(get()) }` (en lugar de `NoPriceCache`).
- [ ] **30c.3 Navegador:** primera carga descarga el listado (≈12 MB en la pestaña de red); recargar antes de 30 min **no** vuelve a pedir `EstacionesTerrestres` a la vez que pinta (o lo pide en segundo plano después de pintar, según el *stale-while-revalidate* de `StationRepositoryImpl.stations`); medir el tiempo hasta la lista en las dos cargas (como `r3-mediciones.md` §2) y anotarlo. Segunda pestaña: la caché no rompe nada (dos pestañas pueden escribir el mismo fichero: SUPUESTO que `createWritable` lo admita; anotarlo).
- [ ] **30c.4** Puerta completa de §3 con ×3. `AGENTS.md` §5 «Caché de precios»: «En web, `OpfsPriceCache` (texto con Base64 en OPFS, D9-B)». Brain. Traspaso `docs/handoff/2026-10-24-web-r7-pr6.md`. Commits `feat: caché de precios en OPFS para la web (D9)` y `docs: R7 PR6 hecho`.

---

### Cierre de R7

#### Tarea 31: Alojamiento y casilla de R7 (sesión principal; el despliegue es del usuario)

- [ ] **31.1 Si P7 = A:** el usuario crea la cuenta y publica la distribución de producción en el proveedor elegido (el agente no publica). Después, con la dirección que dé el usuario en `BASE` y desde la carpeta de trabajo:

```bash
BASE="https://<dirección que da el usuario>"
DIST=shared/build/dist/wasmJs/productionExecutable
curl -sI "http://${BASE#https://}/" | tr -d '\r' | grep -iE '^(HTTP|location):'          # 301/308 hacia https
curl -sI "$BASE/" | tr -d '\r' | grep -iE '^(HTTP|content-type|cache-control):'           # 200, text/html, no-cache
for f in $(cd "$DIST" && ls *.wasm *.js); do
  echo "== $f"
  curl -sI -H 'Accept-Encoding: br, gzip' "$BASE/$f" | tr -d '\r' | grep -iE '^(HTTP|content-type|content-encoding|cache-control):'
done
```

  **Esperado:** HTTP redirige a HTTPS; `index.html` y `shared.js` con `cache-control: no-cache`; cada `.wasm` con `content-type: application/wasm` y `content-encoding: br` (o `gzip`); los ficheros con hash en el nombre (los tres `.wasm` y el `.js` con hash, informe 19 §6) con `cache-control` que incluya `immutable`. Cualquier fallo: configurar el proveedor (sus ficheros `_headers` o equivalentes van en un commit aparte, con la ayuda oficial del proveedor citada) o volver a P7.
- [ ] **31.2 Móvil real** (del usuario): abrir la URL en su móvil (Chrome Android y, si hay, Safari iOS 18.2+): lista, ficha, favorita que persiste, ubicación, «Cómo llegar». Anotar el resultado que diga el usuario.
- [ ] **31.3 «Hecho cuando» de R7:** lista, ficha, favoritas, coches, repostajes y ruta funcionan en Chromium (y en Firefox/WebKit según P5) a 412, 820 y 1440 px; ubicación, segunda pestaña, compartir y abrir, «atrás» y Escape comprobados; `index.html` con icono y aviso de carga; puerta completa en verde; P6 y P7 respondidas (PR6 hecho si P6 = B); y, si P7 = A, 31.1 en verde y 31.2 hecho por el usuario.
- [ ] **31.4** Marcar R7 (`- [x]`) en `docs/hoja-de-ruta.md` con su «Resultado» (PRs, decisiones P1–P7, cifras de tests, lo no verificado) en la rama del último PR. Brain. Traspaso final `docs/handoff/2026-10-24-web-r7-cierre.md`. Commit `docs: R7 hecho`.

---

## 5. Fuera de alcance (y por qué)

| Qué | Por qué | Dónde va |
|---|---|---|
| Mapa web | R5-D2: sin mapa en la primera versión | Final de R10 (repetir la comprobación de MapLibre Compose con `wasm-js`, `maplibre-gl` o Leaflet) |
| Alertas y notificaciones | Una página no consulta precios en segundo plano (informe 19 §2) | No hay bloque web |
| Widget | No existe en web | — |
| Anuncios | R12f, condicional (y D8 de la revisión de anuncios) | R12f |
| Caché en OPFS | Hasta que el usuario responda D9 (P6) | PR6 si P6 = B |
| Alojamiento, compresión y dominio | Hasta D11 (P7); el dominio depende de R12a | Tarea 31 y R12a |
| URLs profundas, enlaces a una estación | D4: la pila se pierde al recargar; nadie lo ha pedido | Bloque nuevo si se pide |
| PWA, modo sin conexión, *service worker* | El informe 19 no lo pide; el Ministerio no deja cachear | — |
| Target `js` | D7 | — |
| Varias pestañas útiles a la vez | D8-C descartada (worker más complejo, sin probar) | — |
| Traducción | R9 | R9 |
| Rediseño, ancho máximo en escritorio, snackbar sobre el FAB en la lista sin mapa | R8 rehace esas pantallas | R8 |
| Tests de UI y capturas automáticas | R11 | R11 |
| `TRUNCATE`, `Long` → `Double` del controlador | Sin error ni ventaja medida; hoy no afecta (informe 19 §4.1) | Reabrir con un error |
| `wasmJsBrowserTest` en CI | Necesita Chrome sin cabeza y alarga el run | Decisión aparte si se quiere |

## 6. Riesgos sin verificar

1. **Kotlin/Wasm y Compose web son Beta**: una subida rompe web sin tocar Android ni iOS (lo mitiga la Tarea 3).
2. **Activación del usuario a través del canvas**: `window.open`, `navigator.share` y `navigator.clipboard.writeText` exigen un gesto del usuario; que llegue a través del despacho de eventos de Compose en el canvas está **sin probar**, y puede variar por navegador (Safari el más estricto: SUPUESTO).
3. **Dos grupos de `navigationevent`** (`androidx.*` y `org.jetbrains.androidx.*`): subir uno puede dejar clases duplicadas (Tarea 4.1).
4. **`BrowserInput` experimental** y sin comprobar con Navigation 3 de JetBrains 1.2.0-rc01.
5. **Web Locks**: soporte en los mínimos de Kotlin/Wasm (Tarea 17.1) y carrera entre dos pestañas que arrancan a la vez (la del candado podría no ser la que consigue OPFS: SUPUESTO que sea raro).
6. **Geolocalización**: que el `timeout` no empiece a contar hasta conceder el permiso, el comportamiento con `maximumAge` y la respuesta en HTTP sin TLS (código 1).
7. **Lambdas de Kotlin como parámetros de `js()`** (Tareas 15, 17, 18): SUPUESTO que Kotlin/Wasm 2.4.21 las admita; lo dice el compilador.
8. **`contentDescription` en el `TextField`** puede cambiar cómo lo lee TalkBack en Android (Tarea 6.4).
9. **sqlite-wasm 3.54.1-build1** es de hace cinco días al escribir esto (2026-10-19).
10. **Photon y OSRM** nunca se han llamado desde el navegador (Tarea 13.2).
11. **Peso y rendimiento**: 17,9 MB en la primera carga y ~19 s hasta la lista con CPU ×4; **no medido en un móvil real** (Tarea 31.2).
12. **Firefox y Safari** sin probar (P5); Safari anterior a 18.2 no ejecuta Kotlin/Wasm.
13. **Accesibilidad**: los nodos que quedan tras cerrar Ajustes con Escape (informe 19 §8); sin lector de pantalla real.
14. **CI con wasm** sin probar hasta el primer `push` (Tarea 3.2).
15. **`fallbackToDestructiveMigration` en web** con un cambio real de esquema, sin probar (informe 19 §4.1).
16. **`HttpTimeout` de 90 s** con el motor Js, sin provocar (informe 19 §4.3).
17. **Recarga automática de la segunda pestaña** (P3·A): se pierde lo que se estuviera escribiendo.
18. **OPFS para la caché** (PR6): cuota del navegador para ~12 MB en Base64, dos pestañas escribiendo el mismo fichero (SUPUESTO) y `createWritable()` desde el hilo principal, que en Safari es más reciente que el resto de lo que usa PR6 (comprobar en MDN antes de la Tarea 30c y, si los mínimos de Kotlin/Wasm no lo tienen, decidir con el usuario si en Safari se queda sin caché).
19. **Destello de tema** cuando el tema guardado no es el del sistema (D2, informe 19 §4.2).

## 7. Autorrevisión

- **Cobertura del encargo:** (1) paso 0: Tarea 1, y `AGENTS.md` en las Tareas 7, 13, 19, 23, 30c, 31; (2) lo barato del informe 19 §11.1.3: buscador (Tarea 6), «atrás» y Escape con la ficha en la hoja y en dos paneles (Tarea 4, PR4), `TRUNCATE` (§1.3 y Tarea 5.7); (3) sin mapa: P2 y Tareas 8–13 (las decisiones de plataforma solo en `AppNavigation`/`ExploreHost`); (4) ubicación (14–15, TDD del mapeo), segunda pestaña (16–17, TDD del estado), portapapeles (18), `rememberBrowser`/`rememberShare` en el navegador (19); (5) spike D10 con P1 (4, 20–22) y D12 (5); (6) `index.html` y accesibilidad (24–26); (7) verificación (§3, 28, 31; Firefox/WebKit con P5; móvil real del usuario en 31.2; candado y tareas de web solas en §3 y en las reglas); (8) fuera de alcance (§5) y riesgos (§6).
- **Tipos y nombres:** `PlatformFeatures(stationMaps)`, `showMap`, `sheetEnabled`, `sheetForBack`, `followSheet`, `ExploreListPanel`, `ExploreSheetBody`; `geolocationFailure`, `GEOLOCATION_*`; `StorageOwnership.heldElsewhere`, `SoleStorageOwner`, `WebStorageOwnership`, `FakeStorageOwnership.takenByAnotherTab`, `AppError.StorageInOtherTab`, `error_storage_other_tab`, `StorageBannerUiState.canRetry`; `rememberShare(onCopied)`, `detail_share_copied`, `onShareCopied`; `PriceCacheText`, `OpfsPriceCache`. Los mismos en tests, producción y UI.
- **Sin marcadores:** lo único que no se puede escribir antes del spike (código exacto de PR4) está delegado de forma explícita a un anexo de Opus con el informe `r7-atras.md`, y la API de `ClipEntry` en web tiene sus dos ramas escritas (18.4-A y 18.4-B).
- **Riesgos del plan:** si `--tests` no filtra en `testAndroidHostTest`, ejecutar la tarea entera; si la carpeta de la distribución de desarrollo o la de resultados de `wasmJsBrowserTest` tienen otro nombre, `ls` antes de usarla.
- **No verificado al redactar** (lo comprueban las tareas): grupo, versión y API de `navigationevent`/`BrowserInput` (4.1–4.2); `LocalClipboard`/`ClipEntry` en web (18.1); nombre de la tarea del lock de yarn (5.2); lambdas como parámetros de `js()` (15.2); que `contentDescription` dé nombre al `textbox` en web (6.3).

## 8. Resumen

1. **Cinco PRs en serie** (PR1 `feat/web` → PR2 sin mapa → PR3 plataforma → PR4 «atrás» → PR5 página), más **PR6** (caché en OPFS) solo si D9 = B, y un cierre.
2. **PR1:** paso 0 (fuera la prohibición 14), servidor local y línea base medida, CI que compila web, **spike de D10**, sqlite-wasm 3.54.1 (D12) y nombre accesible del buscador (con prueba de TalkBack en Android).
3. **PR2:** `PlatformFeatures` en `platformModule`, leído solo en `AppNavigation`; Explorar, ficha y ruta sin mapa; primera prueba de Photon y OSRM en el navegador.
4. **PR3:** ubicación con `navigator.geolocation` (TDD del mapeo de errores), aviso de segunda pestaña con Web Locks (TDD del estado del banner) y compartir con portapapeles.
5. **PR4:** «atrás» del navegador y Escape (ficha en la hoja y en dos paneles) según P1. **PR5:** `index.html`, icono, aviso de carga, accesibilidad comprobada, Firefox/WebKit y verificación completa.
6. **Paradas para el usuario:** P1 (subir `navigationevent`, tras el spike), P2 (Explorar sin mapa), P3 (segunda pestaña al cerrar la primera), P4 (aviso de «copiado»), P5 (descargar Firefox/WebKit), P6 (= D9, caché) y P7 (= D11, proveedor, dominio y qué cuenta como «hecho»).
7. **Del usuario, además:** `push` y PR de cada rama, cuenta y publicación en el proveedor, y la prueba en un móvil real antes de publicar.
8. **Mayores riesgos:** la activación del usuario a través del canvas (`window.open`, compartir, portapapeles), los dos grupos de `navigationevent` y `BrowserInput` experimental, y Kotlin/Wasm en Beta.
9. **También:** Safari y Firefox sin probar, 17,9 MB de primera carga sin medir en un móvil, Web Locks y geolocalización sin comprobar en los mínimos de Kotlin/Wasm.
10. **Fuera:** mapa (final de R10), alertas, widget, anuncios (R12f), URLs profundas, PWA, `js`, rediseño (R8), inglés (R9) y tests de UI (R11).
