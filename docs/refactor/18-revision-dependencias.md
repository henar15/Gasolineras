# Revisión de las dependencias nuevas y su soporte web (R2, 2026-10-22)

> Bloque R2 de `docs/hoja-de-ruta.md`. Plan: `docs/plans/2026-10-22-revisar-dependencias.md`. **No se ha cambiado ninguna versión ni dependencia**: las subidas recomendadas (§2) esperan la aprobación del usuario y se aplican en el bloque R2b. Datos tomados el 2026-10-22 de los índices de Maven Central y Google Maven, de los ficheros `.module` de Gradle y de la documentación oficial; no son de memoria.

## 0. Resumen

- **Casi todo está en la última estable.** Solo dos dependencias tienen estable nueva que sustituye a la RC en uso: **DataStore 1.3.0** (publicada el 2026-10-21; hoy `1.3.0-rc01`) y **kotlinx-serialization 1.12.0** (2026-10-19; hoy `1.12.0-RC`). Lo demás o ya es la última estable, o solo tiene alfa/beta por delante, o (Navigation 3 de JetBrains, detekt) no tiene estable todavía.
- **Para R3 no hace falta subir nada.** Todas las dependencias directas de `commonMain` **publican `wasm-js`** en las versiones actuales, incluidas Room 3.0.3 y DataStore 1.3.0-rc01, **salvo `sqlite-bundled`** (que hay que sacar del común). Solo se han comprobado las directas: las transitivas se confirman al añadir el target en R3. La parte que se queda fuera es la de Android puro (osmdroid, Play Services, WorkManager, Glance), que no tiene web por naturaleza y es asunto de R5.
- **Lo que hoy rompería o fallaría en web no son las bibliotecas sino nuestro código** (§4): `sqlite-bundled` (no publica web) está en `commonMain`; `Dispatchers.IO`, `runBlocking`, `SystemFileSystem` (caché) y `FileSystem.SYSTEM` (DataStore sobre Okio) no existen o fallan en el navegador; el arranque con lectura bloqueante de ajustes no tiene equivalente en web.
- **Estado de la plataforma:** Compose Multiplatform para web y Kotlin/Wasm están en **Beta**; navegadores mínimos Chrome/Edge 119, Firefox 120, Safari 18.2.
- Dos textos de la hoja de ruta (R3) han quedado anticuados: Room **sí** confirma web en 3.0.0 (3.0.3 lo mantiene) y DataStore trae web **estable** en 1.3.0, no solo en alfa (§5).

## 1. Cómo se ha comprobado (y qué significa cada columna)

- **«Publica web» (verificado)**: el `.module` de la versión en uso lista variantes `js` y/o `wasm` con `wasm.target = js` (nuestro `wasmJs`). Prueba que **existe el artefacto**, no que todo su código funcione en el navegador.
- **«En el navegador»**: lo que dicen las notas de versión y la documentación oficiales. Se marca **Documentado**, **Supuesto** (deducido sin fuente directa) o **Sin verificar** (no se encontró). Nada se ha ejecutado: añadir el target es R3.
- **Nota sobre «última estable»**: se toma de `maven-metadata.xml` el último número sin sufijo (`alpha`, `beta`, `rc`, `RC`) por orden de publicación. La etiqueta `<release>` de Google Maven **no** sirve para esto porque incluye alfas. Para Navigation 3 de JetBrains y Material3 de Compose la «estable» que sale del índice es de una línea antigua (1.1.2; 1.9.0) y no es comparable.

## 2. Versiones

| Dependencia | En uso | Última estable | Pre-release más reciente | Acción |
|---|---|---|---|---|
| AGP | 9.4.1 | 9.4.1 | 9.5.0-rc01 | Mantener |
| Kotlin | 2.4.21 | 2.4.21 | 2.5.0-Beta2 | Mantener (una Beta no es RC) |
| Compose Multiplatform | 1.12.2 | 1.12.2 | 1.13.0-alpha02 | Mantener |
| Material3 (CMP) | 1.12.0-alpha03 | — (sin 1.12 estable) | 1.13.0-alpha02 | Mantener (acompaña a CMP 1.12, trae Expressive) |
| material-icons-core | 1.7.3 | 1.7.3 | — | Mantener |
| Lifecycle (JetBrains) | 2.11.0 | 2.11.0 | — | Mantener |
| **Navigation 3 (JetBrains)** | 1.2.0-rc01 | — (JetBrains: 1.1.2) | 1.2.0-rc01 (6 oct) | Mantener: no hay estable multiplatform de la 1.2; CMP 1.12.2 depende de esta RC |
| Koin / plugin de compilador | 4.2.2 / 1.2.1 | 4.2.2 / 1.2.1 | — | Mantener |
| KSP | 2.3.12 | 2.3.12 | — | Mantener |
| Room 3 | 3.0.3 | 3.0.3 | 3.1.0-alpha03 (21 oct) | Mantener |
| sqlite (`sqlite-bundled`) | 2.7.1 | 2.7.1 | 2.8.0-alpha03 | Mantener |
| **DataStore** | 1.3.0-rc01 | **1.3.0 (21 oct)** | — | **Subir** (R2b) |
| Ktor | 3.6.0 | 3.6.0 | — | Mantener |
| kotlinx-coroutines | 1.11.0 | 1.11.0 | — | Mantener |
| **kotlinx-serialization** | 1.12.0-RC | **1.12.0 (19 oct)** | — | **Subir** (R2b) |
| kotlinx-io / kotlinx-datetime | 0.9.1 / 0.8.0 | 0.9.1 / 0.8.0 | — | Mantener |
| Kermit | 2.2.0 | 2.2.0 | — | Mantener |
| Haze / MaterialKolor | 2.0.1 / 5.0.1 | 2.0.1 / 5.0.1 | — | Mantener |
| detekt / compose-rules | 2.0.0-alpha.6 / 0.6.8 | **ninguna estable de detekt 2.0** / 0.6.8 | — | Mantener (alfa.6 es la última) |
| activity-compose | 1.13.0 | 1.13.0 | 1.14.0-alpha03 | Mantener |
| WorkManager / Glance | 2.12.0 / 1.2.0 | 2.12.0 / 1.2.0 | — / 1.3.0-alpha02 | Mantener |
| play-services-location / ads / UMP | 21.4.0 / 25.5.0 / 4.0.0 | iguales | — | Mantener |
| osmdroid | 6.1.20 | 6.1.20 (agosto de 2024) | — | Mantener; sin publicaciones desde 2024, dato para R5 (mapa) |

### Subidas recomendadas (requieren confirmación; las aplicaría R2b)

**DataStore 1.3.0-rc01 → 1.3.0.** La estable es de ayer. Notas oficiales: la 1.3.0 estabiliza `WebLocalStorage`, `WebSessionStorage`, `WebOpfsStorage` y `DataStore.Builder`.
- A favor: es la RC que ya usamos, ahora estable; evita quedarnos en un candidato y trae el camino a la web.
- En contra: ninguno conocido; el cambio es de RC a estable de la misma línea. Hay que correr tests ×3, detekt y la puerta de iOS como en cualquier subida.
- **Recomendada: sí.**

**kotlinx-serialization 1.12.0-RC → 1.12.0.** Según las notas de la versión, la estable contiene todo lo de la RC (incluido el cambio a `JsonException`) y añade la estabilización de los serializadores de `Uuid` e `Instant` y un arreglo de reglas ProGuard. Está basada en Kotlin 2.4.10 (la RC también).
- A favor: sustituye una RC por estable sin cambio de comportamiento respecto a la RC.
- En contra: ninguno conocido; los tests de repositorio ya cubren el manejo de excepciones.
- **Recomendada: sí.**

**Navigation 3**: se queda en `1.2.0-rc01`. La versión de AndroidX ya es estable (1.2.0, 23 de septiembre), pero los artefactos `org.jetbrains.androidx.navigation3` solo llegan a la `1.2.0-rc01` (índice de Maven Central) y es la que declara CMP 1.12.2.

**detekt** se queda en `2.0.0-alpha.6` (la última publicada; no hay 2.0 estable).

## 3. Soporte por plataforma

Leyenda de la columna «En el navegador»: **D** documentado, **S** supuesto, **?** sin verificar. «ios» = `iosArm64` e `iosSimulatorArm64`; todas las multiplataforma de la tabla los publican.

### 3.1 Multiplataforma que usa `commonMain`

| Dependencia (versión en uso) | Publica web (`.module`) | En el navegador | Notas para R3 |
|---|---|---|---|
| Compose runtime, foundation, ui, components-resources, Material3, material-icons-core, ui-tooling-preview | js + wasm-js | **D**: Compose para web (Wasm) es **Beta** | Navegadores: Chrome/Edge ≥119, Firefox ≥120, Safari ≥18.2 (WasmGC). CMP 1.13.0-alpha02 anota un error «memory access out of bounds» (CMP-10732, alfa) |
| Lifecycle: viewmodel, viewmodel-compose, runtime-compose, viewmodel-navigation3 (2.11.0) | js + wasm-js | S | |
| **Navigation 3** `navigation3-ui` (1.2.0-rc01) | js + wasm-js | **D**: CMP ≥1.10 la admite en web. **Sin historial del navegador** (CMP-8924 pendiente; hay una biblioteca comunitaria de prueba de concepto) | Ya usamos `SavedStateConfiguration` + `subclassesOfSealed<Route>()`, que es lo que exige no-JVM. Aviso de JS: `contentKey` por defecto usa el nombre simple de la clase; los `data object` con el mismo nombre pueden chocar (documentado para `js`; para `wasmJs` **?**). Nuestras ocho rutas (`core/navigation/Route.kt`) tienen nombres simples distintos, así que hoy no chocan |
| **Room 3** `room3-runtime` (3.0.3) | js + wasm-js | **D**: web oficial desde la 3.0.0 (1 de julio); la 3.0.3 corrige un fallo de web al cancelar en una transacción. Web exige **API asíncrona** | Necesita el controlador de web (`sqlite-web`, §4). Compilador `room3-compiler` es solo JVM (KSP) |
| `sqlite` (2.7.1) | js + wasm-js | D | |
| **`sqlite-bundled`** (2.7.1) | **No: solo android, jvm e ios** | — | Hoy está en `commonMain.dependencies`: **romperá la resolución de `wasmJs`**. Moverla a `androidMain`/`iosMain` |
| `sqlite-web` (`WebWorkerSQLiteDriver`, 2.7.1) | js + wasm-js | **D**: guarda la base en OPFS vía un *Web Worker*; **no incluye worker por defecto** | **Artefacto nuevo** (necesita aprobación) más un worker que hay que aportar (paquete npm local según las notas de Room) |
| `sqlite-async` (2.7.1) | todos | D | Para código común a web y no web |
| **DataStore** `datastore-core`, `-preferences-core`, `-core-okio` (1.3.0-rc01) | js + wasm-js (las tres) | **D**: `WebLocalStorage`, `WebSessionStorage`, `WebOpfsStorage` en 1.3.0 | Hoy `PreferencesDataStore.kt` usa `OkioStorage` con `FileSystem.SYSTEM` (solo existe en Android/iOS): en web hay que construir el `DataStore` con `DataStore.Builder` + almacenamiento web, tras un `expect`/interfaz |
| Okio (3.18.2, transitiva) | js + wasm-js | **S/?**: en el navegador no hay sistema de ficheros real (solo en memoria; el de disco es de Node). Fuente: hilos de la comunidad, **no** documentación oficial | Basta con no usar `FileSystem.SYSTEM` en común (hoy solo se usa en `androidMain` e `iosMain`) |
| Ktor `ktor-client-core`, `-mock` (3.6.0) | js + wasm-js | D | |
| **Ktor `ktor-client-js`** (3.6.0) | js + wasm-js | **D**: motor Fetch. **Solo respeta el tiempo de espera total** de `HttpTimeout`; el de conexión y el de socket no se admiten | Nuestro `createHttpClient` fija los tres: en web se ignoran/no valen. Comprobar con el listado de 12 MB |
| kotlinx-coroutines (1.11.0), `-test` | js + wasm-js (+ wasi) | D: ver `Dispatchers.IO` y `runBlocking` en §4 | |
| kotlinx-serialization json y protobuf (1.12.0-RC) | js + wasm-js | S | |
| kotlinx-datetime (0.8.0) | js + wasm-js | **D** con límite: en JS/Wasm por defecto solo hay la zona `SYSTEM` **con desplazamiento fijo**; las zonas completas piden `@js-joda/timezone` (paquete npm) | Solo usamos `TimeZone.currentSystemDefault()` (no hay `TimeZone.of`). Riesgo (supuesto): fechas pasadas de la otra estación del año; ver D5 |
| kotlinx-io (0.9.1) | js + wasm-js | **D**: `SystemFileSystem` en JS **solo en Node.js; en navegador lanza una excepción en ejecución** (para `wasmJs` la documentación habla de `js`: **?**) | Rompe `StationCache` (`core/data`); cómo se resuelve es decisión (§6, D3) |
| Koin core, compose-viewmodel, test (4.2.2) | js + wasm-js | S | `koin-test` `verify()` sigue siendo solo JVM |
| Plugin de compilador de Koin (1.2.1) | Plugin de compilador (solo JVM); aplica a cualquier target | **D** (README): JS/WASM soportados; **la API por anotaciones en WASM/JS requiere Kotlin ≥2.4.0**; con DSL funciona en todo el rango. Verificado hasta Kotlin 2.4.20 | Usamos DSL (`viewModelOf`), no anotaciones. 2.4.21 ya avisa como `info` |
| Kermit (2.2.0) | js + wasm-js | S | |
| Haze y MaterialKolor | js + wasm-js | Haze: **D** («Wasm / JS» entre las plataformas compatibles; sin límites documentados para el desenfoque). MaterialKolor: S | |
| `kotlin-test`, Turbine (1.2.1) | js + wasm-js | S | |

### 3.2 Solo Android (sin web por naturaleza)

`osmdroid`, `play-services-location`, `play-services-ads`, `user-messaging-platform`, `androidx.work`, `glance-*`, `koin-android`, `activity-compose`, `ktor-client-okhttp`, `ui-tooling` (esta tiene variante JVM, no web). Sus equivalentes en web (mapa, ubicación, anuncios, avisos, widget) se evalúan en **R5**; aquí solo se anota que no hay artefacto web de ninguna.

### 3.3 Solo iOS

`ktor-client-darwin` (iOS/macOS/tvOS/watchOS). Nada que hacer en web; el motor web es `ktor-client-js`.

## 4. Lo que de nuestro código bloquea o rompe web (entrada para R3)

Comprobado leyendo `shared/src/commonMain` y contrastado con la documentación citada.

| Punto | Dónde | Problema en web | Origen |
|---|---|---|---|
| `sqlite-bundled` en `commonMain` y `BundledSQLiteDriver()` | `shared/build.gradle.kts`; `core/database/AppDatabase.kt` | No hay artefacto web: falla la resolución y la compilación | `.module` |
| `Dispatchers.IO` como valor por defecto | `core/database/AppDatabase.kt` | Solo definido en JVM y nativo (`concurrent`/`native`); no existe en js/wasm | API de coroutines |
| `runBlockingAtStartup` (`expect`) | `core/utils/Blocking.kt`, `UserPreferencesRepositoryImpl.kt` | `runBlocking` no existe en js/wasm; el arranque con lectura bloqueante de `AGENTS.md` §5 no tiene equivalente | API de coroutines |
| `SystemFileSystem` | `core/data/StationCache.kt` | Excepción en ejecución en navegador | kotlinx-io |
| `OkioStorage` + `FileSystem.SYSTEM` | `core/settings/PreferencesDataStore.kt`; `Modules.android.kt`, `Modules.ios.kt` | `SYSTEM` no existe en navegador | Okio (**S**) |
| `HttpTimeout` con tres tiempos | `core/network/HttpClientFactory.kt` | Solo vale el total | Ktor |
| Rutas `@Serializable` de Navigation 3 | `core/navigation/Route.kt` | `contentKey` por nombre simple en JS; hoy sin choques (ocho nombres distintos) | Nav 3 |
| `TimeZone.currentSystemDefault()` | `core/utils/Time.kt`, `core/domain/Consumption.kt`, `RefuelRow.kt` y otros | Desplazamiento fijo (ver D5) | kotlinx-datetime |

Lo que **sí** está limpio: ningún DAO tiene funciones bloqueantes (todas `suspend` o `Flow`, incluidas las `@Transaction`), que es lo que exige Room 3 en web; no hay `java.*`, `System.` ni `String.format` en `commonMain`.

**`expect` que necesitarán un `actual` en `wasmJs`** (15 escritos a mano; el 16.º, `AppDatabaseConstructor`, lo genera Room con KSP): `platformModule`, `platformEngine`, `adsAvailable`, `BannerAd`, `NativeAdSlot`, `rememberAdsPrivacy`, `rememberAlertsControl`, `rememberLocationService`, `SingleStationMap`, `StationsMap`, `rememberBrowser`, `ApplySystemBars`, `HandleBack`, `rememberShare`, `runBlockingAtStartup`. Es la lista que R5 evalúa pieza a pieza.

## 5. Cambios que R2 introduce en R3 y R5

**R3 (spike web)**
- Puede empezar ya con las versiones actuales; las dos subidas no lo bloquean.
- Texto anticuado en la hoja de ruta: «Room 3 (…no confirmado en 3.0.3)» → **confirmado**: web oficial desde la 3.0.0 (notas de versión de Room 3), con `WebWorkerSQLiteDriver` y OPFS. «DataStore (OPFS en las alfa de 1.3.0)» → **estable en 1.3.0**.
- Lista de trabajo de entrada: mover `sqlite-bundled` fuera de `commonMain`; quitar `Dispatchers.IO` del común; resolver `runBlockingAtStartup`, `StationCache` y el almacenamiento de DataStore para web (§6); añadir `kspWasmJs` para el compilador de Room (**no verificado**: la documentación de KSP no lo cita, la de Room tampoco; las notas de Room 3 dicen que genera para wasmJs); incluir `src/webMain` (o `wasmJsMain`) en `detekt.source`; vigilar `allWarningsAsErrors` en el nuevo target.
- Decidir si el target es solo `wasmJs` o también `js` (Safari anterior a 18.2 no ejecuta Wasm GC). Recomendada: solo `wasmJs`, porque el spike es de viabilidad y `js` duplica la superficie.
- Artefactos nuevos que probablemente pida el spike y que el usuario debe aprobar: `androidx.sqlite:sqlite-web`, el worker (paquete npm), `ktor-client-js`, y quizá `androidx.sqlite:sqlite-async`.

**R5 (evaluación `expect/actual` o biblioteca)**
- Las 15 piezas `expect` de §4 son la lista de partida.
- Ninguna biblioteca Android de §3.2 tiene web: mapa (osmdroid, sin publicaciones desde 2024), ubicación, anuncios, avisos y widget necesitan otra solución en web o quedar fuera de la primera versión (la hoja de ruta ya excluye alertas, widget y anuncios).
- Para «ficheros» (caché de precios): `kotlinx-io` y Okio no sirven en el navegador; DataStore sí trae almacenamiento web.

## 6. Decisiones del usuario (con opciones, pros, contras y recomendada)

**D1. Subir DataStore y kotlinx-serialization a sus estables (R2b).**
- A) Subir las dos. A favor: RC → estable, sin cambio de comportamiento conocido. En contra: pequeño coste de verificación. 
- B) Dejarlas. A favor: cero trabajo. En contra: nos quedamos en candidatos cuando ya hay estable.
- **Recomendada: A**, en una rama `chore/subir-estables` con tests ×3, detekt y puerta de iOS.

**D2. Arranque sin lectura bloqueante en web** (afecta a `AGENTS.md` §5, «una única lectura bloqueante al arrancar», que es la decisión D17 del usuario en `.mobiai/brain/memories/decisions.md`, opción B del 2026-10-19; las opciones de abajo la mantienen en Android e iOS y solo la cambian en web, salvo C).
- A) En web, el primer fotograma usa los ajustes por defecto y la lectura real llega de forma asíncrona. A favor: sencillo; Android e iOS no cambian. En contra: posible parpadeo de tema; hay que sustituir `runBlockingAtStartup` por un proveedor de valor inicial con `actual` distinto.
- B) Leer el tema de `localStorage` directamente de forma síncrona en web. A favor: sin parpadeo. En contra: segundo mecanismo de ajustes solo en web; podría pedir `kotlinx-browser` (artefacto aparte; **sin verificar** que ya venga con el Gradle plugin).
- C) Hacerlo asíncrono en todas las plataformas con una pantalla de arranque. A favor: un solo camino. En contra: cambia Android e iOS y contradice la regla actual de §5.
- **Recomendada: A.** Mínimo cambio y el parpadeo se evita fijando el fondo de la página HTML.

**D3. Dónde guardar datos en web** (perfiles, favoritas, repostajes y caché de precios).
- Datos de usuario. A) Room con `WebWorkerSQLiteDriver` + worker. A favor: mismo código de repositorios y esquema que hoy, transacciones incluidas. En contra: artefacto nuevo más un paquete npm de worker propio, mantenimiento del worker, sin worker por defecto. B) Repositorios web aparte sobre DataStore (OPFS/`localStorage`). A favor: sin SQLite en web; DataStore ya es dependencia. En contra: segunda implementación y se pierden las transacciones (`insertAndActivate`, `toggle`). C) Sin persistencia en la primera versión (memoria o `sessionStorage`). A favor: cero artefactos. En contra: el usuario pierde coches y favoritas al cerrar.
- **Recomendada: A**, comprobándolo en R3; si el worker no se deja empaquetar con nuestro Gradle, B.
- Caché de precios (`StationCache`).
  - A) Sin caché propia en web: memoria más la caché HTTP del navegador. A favor: ni código ni dependencias. En contra: sin uso sin conexión; si el Ministerio no manda cabeceras de caché (**no comprobado**), los ~12 MB se descargan en cada sesión.
  - B) Caché en DataStore con `WebOpfsStorage`. A favor: persistente y reutiliza una dependencia que ya tenemos. En contra: habría que adaptar el formato (hoy son ficheros ProtoBuf); `WebLocalStorage` probablemente no cabe (las cuotas de `localStorage` suelen ser de pocos MB, **supuesto**), así que solo valdría OPFS.
  - C) IndexedDB con una biblioteca nueva. A favor: pensada para blobs grandes. En contra: dependencia nueva y más superficie.
  - **Recomendada: A** para la primera versión; si el listado de 12 MB resulta lento, B.
- Contexto ya decidido: la decisión D7 del brain (`.mobiai/brain/memories/decisions.md`, 2026-10-19) dejó la persistencia detrás de interfaces de repositorio precisamente para poder cambiar la implementación en web; aquí no se contradice, se usa.

**D4. Historial del navegador en web (botón atrás y URL).** Navigation 3 multiplataforma no lo trae (CMP-8924).
- A) Esperar a CMP-8924. A favor: solución oficial, sin dependencias. En contra: sin fecha publicada.
- B) La biblioteca comunitaria de prueba de concepto. A favor: funciona hoy. En contra: es una prueba de concepto de la comunidad y una dependencia nueva.
- C) Sin URLs en la primera versión. A favor: ningún trabajo. En contra: el botón «atrás» del navegador probablemente saca al usuario de la app y recargar la página probablemente pierde la pila de navegación (**supuesto**, no probado).
- **Recomendada: C para el spike R3**, y decidir entre A y B antes de R7 según cómo vaya CMP-8924.

**D5. Zonas horarias en web.** Según el README de kotlinx-datetime, JS y Wasm/JS solo traen la zona `SYSTEM` con desplazamiento fijo. Ese desplazamiento es el de ahora, así que «ahora» sale bien; la exposición está en convertir instantes pasados de la otra estación del año (fechas de repostajes en `RefuelRow`, cubos mensuales de `spendByMonth`) con una hora de diferencia (**supuesto**: el README no detalla cómo se calcula el desplazamiento).
- A) Aceptar la zona `SYSTEM`. A favor: sin dependencias. En contra: posible desfase de 1 h en instantes de la otra estación (un repostaje de madrugada podría caer en el día o el mes contiguo).
- B) `@js-joda/timezone` (npm). A favor: zonas completas. En contra: paquete npm nuevo y su inicialización.
- **Recomendada: A** para el spike; reevaluar al implementar R7.

## 7. Qué no se ha podido verificar

- Que compile y arranque en `wasmJs`: es R3.
- `kspWasmJs` con el compilador de Room (la documentación de KSP no cita wasm).
- Que la cancelación y los tiempos de Ktor en el motor Js se comporten con nuestra respuesta de ~12 MB.
- `contentKey` de Navigation 3 en `wasmJs` (la nota oficial habla de `js`) y `SystemFileSystem` en `wasmJs` (la documentación habla de `js`).
- Okio sin sistema de ficheros en navegador (origen: comunidad, no oficial). Los 404 de la documentación de Okio impidieron citarlo.
- Que el plugin de Koin funcione con Kotlin 2.4.21 en web (verificado por README hasta 2.4.20; en Android e iOS funciona).
- El requisito mínimo de Kotlin para web de CMP **1.12.2**: la cifra «2.4.20» sale de las notas de la 1.13.0-alpha02.
- Compose Multiplatform «Beta» y los navegadores mínimos se han leído en la documentación de Kotlin; no hay prueba de ejecución.
- Solo se comprobaron las dependencias **directas** (más Okio, `sqlite-web` y `sqlite-async` a mano). Que **todas las transitivas** publiquen web solo se sabrá al añadir el target (R3).
- No se ha ejecutado Gradle en este bloque (no hacía falta; los datos salen de Maven y de la documentación). Las subidas de §2 no se han probado.

## 8. Fuentes

- Índices Maven: `repo1.maven.org/maven2/<grupo>/<artefacto>/maven-metadata.xml` y `dl.google.com/android/maven2/...`; metadatos de cada versión: `<artefacto>-<versión>.module`.
- Notas de versión de AndroidX: Room 3, SQLite, DataStore y Navigation 3 (`developer.android.com/jetpack/androidx/releases/...`); entrada de blog de Room 3.0.
- Documentación de Kotlin: plataformas admitidas (estado Beta de web), Kotlin/Wasm, navegadores mínimos, compatibilidad de Compose Multiplatform, Navigation 3 en CMP, KSP multiplataforma.
- API y repositorios: kotlinx.coroutines (`Dispatchers.IO`, `runBlocking`), kotlinx-io (`SystemFileSystem`), README de kotlinx-datetime y del plugin de compilador de Koin, Ktor (tiempos de espera por motor, motor Js), README de Haze, notas de kotlinx-serialization 1.12.0, notas de CMP.

## Decisiones del usuario (2026-10-22)

Respuestas a las decisiones del §6. Las versiones se han vuelto a comprobar el mismo día en los índices Maven: DataStore `1.3.0` (Google Maven) y kotlinx-serialization `1.12.0` (Maven Central) son **estables**; el proyecto tiene hoy `1.3.0-rc01` y `1.12.0-RC`.

- **D1**: aprobada. Subir DataStore a 1.3.0 y kotlinx-serialization a 1.12.0 en R2b.
- **D2**: aprobada (recomendada A): valores por defecto en el primer fotograma y lectura asíncrona solo en web. Toca `AGENTS.md` §5 y la decisión D17 del brain: se actualizan al aplicarla en R3.
- **D3**: aprobada con condición: Room con `sqlite-web` y worker propio **si sigue siendo la práctica recomendada para Room 3 en web** al llegar a R3 (Room 3 tiene soporte web oficial desde la 3.0.0, informe §3); sin caché propia en la primera versión.
- **D4**: aprobada. Sin URLs en el spike; decidir antes de R7.
- **D5**: aprobada. Aceptar la zona `SYSTEM` por ahora.
- **Artefactos nuevos para R3** (`androidx.sqlite:sqlite-web`, paquete npm del worker, `ktor-client-js`, y `androidx.sqlite:sqlite-async` si hace falta): **autorizados**. Al final de R3/R5 se repasarán todos para ver si son las mejores alternativas posibles.

## Subidas aplicadas (R2b, 2026-10-22)

Rama `chore/subir-estables`, sin `push`. En `gradle/libs.versions.toml` cambian **solo** `datastore` (`1.3.0-rc01` → `1.3.0`) y `kotlinx-serialization` (`1.12.0-RC` → `1.12.0`); el código de producción no se toca.

**Existencia (verificado en los índices el 2026-10-22):** `1.3.0` en Google Maven (`datastore-core`, `-preferences-core`, `-core-okio`) y `1.12.0` en Maven Central (`kotlinx-serialization-json`, `-protobuf`).

**Qué cambia entre la RC y la estable**
- *Verificado en las notas oficiales:* DataStore 1.3.0 es un resumen acumulado desde la 1.2.0 (web, `datastore-tink`, `DataStore.Builder`, perfiles base) y **no lista deprecaciones ni cambios de comportamiento**. `DataStore.Builder`, que ya usamos, pasa a API pública. kotlinx-serialization 1.12.0 «contiene todo lo de la RC»; lo propio de la estable es un arreglo de espacios en reglas ProGuard y la estabilización de los serializadores de `Instant` y `Uuid` (no los usamos). El envoltorio `JsonException` ya estaba en la RC y es subclase de `SerializationException`, así que `toNetworkError()` sigue cubriéndolo (test «malformed body → InvalidResponse»).
- *Supuesto (las notas no lo detallan):* qué commits hay entre `1.3.0-rc01` y `1.3.0`, y que la codificación ProtoBuf no varía entre la RC y la estable. Lo segundo se cubre con `CacheCodecTest`.
- Context7 solo confirmó la API que usamos (`@ProtoNumber`, `@ProtoPacked`, `DataStore.Builder`, `setCorruptionHandler`); no trae la diferencia RC → estable.

**Red de seguridad añadida:** `CacheCodecTest` (commonTest) fija los bytes que produce `toCacheBytes()` para un listado de dos estaciones y comprueba que `toListing()` los restaura. Se escribió con la RC en uso (verde) y sigue verde con la estable.

**Versiones resueltas por Gradle** (`androidHostTestRuntimeClasspath` y `metadataIosMainCompileClasspath`): antes, `kotlinx-serialization-{core,json,protobuf}` en `1.12.0-RC` y `datastore-{core,preferences-core,core-okio}` en `1.3.0-rc01` (ninguna dependencia transitiva pedía la estable). Después, `1.12.0` y `1.3.0`, sin ninguna RC restante, también en las transitivas del mismo grupo.

**Verificación (todo con el candado de Gradle):** línea base de `master` antes de tocar nada, 414 tests en verde; tras la subida, `:shared:testAndroidHostTest --rerun-tasks` tres veces con 416 tests (414 + 2 de `CacheCodecTest`), 0 fallos, errores ni omitidos; `:shared:detekt` sin hallazgos nuevos; puerta de iOS (`compileKotlinIosSimulatorArm64`, `compileKotlinIosArm64`, `compileIosMainKotlinMetadata`, `compileTestKotlinIosSimulatorArm64`) en verde; `:androidApp:assembleDebug` en verde. Sin avisos nuevos con `allWarningsAsErrors`.

**No cubierto:** nada se ha ejecutado en un dispositivo ni en un `.ipa`. `CacheCodecTest` corre solo en JVM; el NaN canónico (`7ff8…`) que fija es el de JVM y no se ha comprobado en iOS.
