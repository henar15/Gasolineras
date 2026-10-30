# Hoja de ruta tras el refactor

Orden acordado el 2026-10-22 para lo pendiente después del refactor de arquitectura (PR #3). Cada bloque es **una rama desde `origin/master` y un PR**, pensado para una sesión de Claude que empieza sin contexto y termina con el PR listo.

## Cómo se usa en cada sesión

1. **Al empezar**: leer `AGENTS.md` y este fichero. Coger el **primer bloque sin marcar cuyas dependencias estén integradas en `master`**. Si en «Te toca» hay una decisión, preguntarla antes de tocar código (una pregunta cada vez, con pros y contras y la recomendada, `AGENTS.md` §1).
2. **Rama**: `git switch -c <rama> origin/master` y `git branch --unset-upstream` (para que un `push` no vaya a `master`).
3. **Durante**: un commit por paso. Si sale trabajo nuevo que no cabe en el bloque, se añade aquí como bloque nuevo en el sitio que le toque, no se mete en el PR.
4. **Al terminar**: en la misma rama, marcar la casilla del bloque (`- [x]`) y anotar en una línea el resultado o lo que cambia para los siguientes. Verificación según `AGENTS.md` §7, PR con `mobiai-create-pr` cuando el usuario lo pida, y proponer seguir en una sesión nueva.
5. Los bloques grandes (R7, R8, R10) empiezan con un plan en `docs/plans/` que los divide en varios PRs; ese plan se ejecuta con subagentes (`AGENTS.md` §1).

**Bloques pequeños agrupados** (acordado el 2026-10-22): R1c, R1d y R1e van en **una sola rama y un solo PR**, `fix/ios-giro-red-release`, con un commit por bloque y cada casilla marcada en ese mismo PR. Los tres se prueban con el mismo `.ipa` (un solo push y un solo run de macOS). Sigue siendo un bloque por commit: si uno crece, se separa a su propia rama.

**En paralelo** (no tocan los mismos ficheros): R1b, el grupo iOS (R1c, R1d y R1e), R2, R2b y R4 pueden ir a la vez (R1b y R1c, mejor antes de R8); R6 en cualquier momento. **Publicidad (R12)**: R12a (sitio y política, sin código de lógica) puede ir en paralelo con casi todo; R12b–R12c tocan `core/platform/Ads*`, `androidApp/build.gradle.kts` y, R12c, `StationDetailContent.kt`/`PagedList.kt` (solapan con R8; ver sus entradas). Los bloques del GLP (R6b–R6f) dependen de que R6 esté en `master` y tienen solapes entre sí: orden y solapes en `docs/designs/2026-10-22-glp-evaluacion.md` §7 (R6b antes que R6c; R6f antes que R6d; R6e el último).

---

## Bloques

### - [x] R1 · Verificación en dispositivos — `test/verificacion-dispositivos`

- **Qué**: probar en el emulador la notificación de bajada de precio y `AlertsWorker`, el widget, el banner de anuncios y la hoja del mapa en tableta (nada de esto se ha ejecutado tras el refactor). Generar el `.ipa` con `.github/workflows/ios.yml` e instalarlo: cascada de «atrás» de Navigation 3 (CMP-9338), Room y transiciones.
- **Hecho cuando**: resultado documentado en `docs/verificacion/` con capturas. Los fallos pequeños se arreglan aquí (con test); los grandes pasan a bloques nuevos. Si la navegación falla en iOS, el plan B (mantener `navigation-compose` solo allí) es un bloque propio, `fix/navegacion-ios`, justo después de este.
- **Depende de**: nada.
- **Te toca**: lanzar el workflow de iOS (gasta minutos de macOS) e instalar el `.ipa` con Sideloadly.
- **Skills**: `mobiai-android-device`, `mobiai-mobile-verification`.
- **Resultado (2026-10-22)**: Android (móvil y tableta) funciona: alerta y `AlertsWorker`, widget, banner de anuncios, hoja del mapa y «atrás» (`docs/verificacion/2026-10-22-android.md`; sus fallos pasan a R1b y R8, y la observación 5 a R4). iOS (`docs/verificacion/2026-10-22-ios.md`): **tres fallos**, que pasan a R1c, R1d y R1e. **Salvedad**: la cascada de «atrás» de Navigation 3 (CMP-9338), Room y las transiciones **no se pudieron probar en iOS** porque sin listado no hay fichas ni favoritas; se prueban al final de R1d. Si el atrás falla entonces, plan B `fix/navegacion-ios`.

### - [x] R1b · Selección y «atrás» en tableta — `fix/seleccion-tableta`

Sale de R1 (observaciones 2 y 8 de `docs/verificacion/2026-10-22-android.md`).

- **Qué**: (a) la estación elegida no se traslada al rotar o cambiar de tamaño de ventana: hay una selección en vertical y otra en horizontal, y al volver aparece la anterior; (b) en horizontal con la ficha abierta, «atrás» no la cierra: la tercera pulsación sale de la app con la ficha aún abierta. Probable causa común: el estado de selección vive por escena en `ExploreHost` / `TwoPanes` y no en el estado de la pantalla. Las decisiones por tamaño de ventana siguen solo en la capa de navegación/escenas (`AGENTS.md` §6).
- **Hecho cuando**: una sola selección que sobrevive a la rotación, «atrás» cierra primero la ficha y después la hoja, con tests de caracterización antes del arreglo y un test por comportamiento; tests ×3 con `--rerun-tasks`, detekt y puerta de iOS en verde.
- **Depende de**: nada. Mejor antes de R8, que rediseña esa misma zona.
- **Resultado (2026-10-22)**: una sola selección (`StationSelection`) en `ExploreViewModel`; vertical y dos paneles solo la proyectan, así que sobrevive a la rotación, y «atrás» cierra primero la ficha (también la del panel derecho) y después la hoja. Comprobado en el AVD `Tablet_Test` (`docs/plans/2026-10-22-seleccion-tableta.md`); en horizontal un toque en un pin abre además su ficha en el panel (decisión 2A del plan, revertible). No se ha probado en iOS.
- **Te toca**: decidir qué cierra «atrás» en dos paneles (la ficha antes que la hoja de la lista, o salir) si no es obvio al reproducirlo.
- **Skills**: `mobiai-mobile-debugging`, `mobiai-mobile-tdd`, `navigation-3`, `adaptive`.

### - [x] R1c · Crash al girar en iOS — `fix/ios-giro-red-release` (con R1d y R1e)

Sale de R1 (hallazgo 1 de `docs/verificacion/2026-10-22-ios.md`, verificado con 5 informes de fallo).

- **Qué**: al pasar de vertical a horizontal en iOS la app se cierra: `PaddingValues(top = …, bottom = layout.mapLower)` en `ExploreScreenContent.kt:195` lanza `IllegalArgumentException` porque `mapLower` sale negativo un fotograma (las anclas de la hoja se actualizan tras la composición, `BottomSheet3Anchors.kt:144`, y siguen siendo las de la altura anterior). Arreglo recomendado (A): recortar `mapLower` a 0 y tolerar `NaN`, con el cálculo extraído a una función pura. La opción B (anclas recalculadas en la misma composición) queda para R8. Incluye reproducir y decidir qué es lo que se ve al volver a vertical (la vista dividida no debería seguir; `App.kt:69-70`).
- **Hecho cuando**: un test reproduce el valor negativo con anclas de otra altura (falla antes, pasa después); tests ×3 con `--rerun-tasks`, detekt y puerta de iOS en verde; en el iPhone, vertical → horizontal → vertical → horizontal sin cierre.
- **Depende de**: nada. Mejor antes de R8, que rediseña esa zona.
- **Te toca**: probar el `.ipa` en el iPhone y confirmar si la vista dividida en vertical persiste.
- **Skills**: `mobiai-mobile-debugging`, `mobiai-mobile-tdd`, `adaptive`.
- **Resultado (2026-10-22)**: el cálculo de `mapLower` está ahora en la función pura `coveredHeightPx` (recorta a 0 y trata `NaN` como 0), con `ExploreLayoutTest`, que reproduce el −1100 y falló antes del arreglo; sin probar en el iPhone. Sobre la vista dividida en vertical, el código no muestra ningún estado que la retenga (`twoPanes` sale solo de las restricciones de `App.kt:68-70`): no se abre `R1f` hasta confirmar en el iPhone, con el build de esta rama, si de verdad hay dos paneles en vertical (ver «Aparte» en el hallazgo 1 de `docs/verificacion/2026-10-22-ios.md`).

### - [x] R1d · Sin listado en iOS (ATS) — `fix/ios-giro-red-release` (con R1c y R1e)

Sale de R1 (hallazgo 2 de `docs/verificacion/2026-10-22-ios.md`).

- **Qué**: el servidor del Ministerio (`sedeaplicaciones.minetur.gob.es`) solo habla TLS 1.2 y no acepta ninguna suite ECDHE (comprobado con `openssl`), así que App Transport Security de iOS lo bloquea y la app muestra «Sin conexión». Arreglo recomendado (A): excepción por dominio en `iosApp/iosApp/Info.plist` (`NSAppTransportSecurity` → `NSExceptionDomains` → ese host, `NSExceptionRequiresForwardSecrecy = false`). Además, conservar la causa original en el log cuando se traduce a `AppError.NetworkUnavailable` (`NetworkErrors.kt`), comprobando antes que no choque con `ArchitectureTest`.
- **Hecho cuando**: el listado y el histórico cargan en el iPhone y, si falla, el log muestra el `NSError`. Con datos se prueba por fin lo que R1 no pudo: cascada de «atrás» de Navigation 3 (CMP-9338), favoritas (Room) y transiciones. Si el atrás falla, plan B: bloque `fix/navegacion-ios`.
- **Depende de**: nada (el `.ipa` se genera con el workflow de iOS; en esta rama, R1e va antes para que el run salga en Release).
- **Te toca**: lanzar el workflow (necesita `push` de la rama y tu orden; gasta minutos de macOS) e instalar el `.ipa`. Si el error real fuera otro, se descarta esta causa.
- **Skills**: `mobiai-mobile-debugging`, `mobiai-ios-build`, `mobiai-mobile-verification`.
- **Resultado (2026-10-22)**: excepción ATS solo para `sedeaplicaciones.minetur.gob.es` en `Info.plist` y causa original conservada en `AppError.NetworkUnavailable.cause` y en el log (etiqueta `Network`), con test; sin probar en el iPhone: queda por verificar con el `.ipa`, y con datos la cascada de «atrás», favoritas y transiciones.

### - [x] R1e · Workflow de iOS con Debug o Release — `fix/ios-giro-red-release` (con R1c y R1d)

Sale de R1 (hallazgo 3 de `docs/verificacion/2026-10-22-ios.md`).

- **Qué**: `ios.yml` compila siempre `-configuration Debug`, y el binario de Kotlin sigue esa configuración, de ahí las animaciones entrecortadas. Añadir una entrada `configuration` (`Debug` o `Release`, por defecto Release) a `workflow_dispatch` y usarla en `-configuration` y en la ruta del `.app` (`Products/<configuración>-iphoneos`). Sigue sin firmar (`CODE_SIGNING_ALLOWED=NO`): lo firma Sideloadly con tu Apple ID, sin cuenta de desarrollador ni Mac. Debug se conserva para tener informes de fallo legibles.
- **Hecho cuando**: un run en Release termina y su `.ipa` se instala con Sideloadly; se anota si el stuttering desaparece.
- **Depende de**: nada.
- **Te toca**: lanzar el workflow (necesita `push` de la rama y tu orden) y probar el `.ipa`.
- **Skills**: `mobiai-ios-build`.
- **Resultado (2026-10-22)**: `ios.yml` ya acepta la entrada `configuration` (Release por defecto, Debug para informes de fallo legibles) y la usa en `-configuration` y en la ruta del `.app`; Kotlin elige el tipo de build a partir de `CONFIGURATION`, así que basta; YAML validado con parseo, sin ejecutar: falta el run en macOS y probar el `.ipa`.

### - [x] R2 · Revisar las dependencias nuevas — `chore/revisar-dependencias`

- **Resultado**: informe en `docs/refactor/18-revision-dependencias.md`: las dependencias directas publican `wasm-js` salvo `sqlite-bundled`; solo hay dos estables nuevas que subir (DataStore 1.3.0, kotlinx-serialization 1.12.0), que pasan a R2b porque hace falta tu visto bueno. **R3** puede empezar ya (Room y DataStore tienen web oficial; lo que rompe web es nuestro código, informe §4). **R5** parte de 15 `expect` y ninguna biblioteca Android tiene web.
- **Qué**: las que entraron con el refactor (lista en `docs/refactor/17-descripcion-pr.md`, «Dependencias nuevas»). Navigation 3 y DataStore van en rc y detekt en alfa: comprobar en la fuente oficial si hay estable y subir si procede. Anotar **qué targets publica cada una** (en especial web: `wasmJs`/`js`), que lo necesita R3.
- **Hecho cuando**: versiones al día en `gradle/libs.versions.toml`, tests, detekt y puerta de iOS en verde, tabla de soporte por plataforma en el PR. Cierra la casilla pendiente del PR #3. *(La parte de las versiones se separó en R2b: subir exige confirmación expresa, `AGENTS.md` §2.)*
- **Depende de**: nada.
- **Te toca**: aprobar cada cambio de versión mayor.
- **Skills**: `mobiai-kmp`, `mobiai-android-build`.

### - [x] R2b · Aplicar las subidas aprobadas (D1 aprobada el 2026-10-22) — `chore/subir-estables`

- **Resultado**: DataStore 1.3.0 y kotlinx-serialization 1.12.0 aplicadas (solo esas dos líneas del catálogo, sin cambios de código); 416 tests ×3 con `--rerun-tasks`, detekt, puerta de iOS y `assembleDebug` en verde, sin avisos nuevos; añadido `CacheCodecTest` (bytes ProtoBuf de la caché fijos, verde con la RC y con la estable). Detalle en `docs/refactor/18-revision-dependencias.md` («Subidas aplicadas»).
- **Qué**: con el visto bueno del usuario (decisión D1 del informe de R2), en `gradle/libs.versions.toml`: DataStore `1.3.0-rc01` → `1.3.0` y kotlinx-serialization `1.12.0-RC` → `1.12.0`. El resto se queda (Navigation 3 de JetBrains y detekt no tienen estable; ver el informe).
- **Hecho cuando**: tests ×3 con `--rerun-tasks`, detekt, `assembleDebug` y puerta de iOS en verde; casilla pendiente «Revisión de las dependencias nuevas» de `docs/refactor/17-descripcion-pr.md` marcada.
- **Depende de**: R2 y la aprobación del usuario. No bloquea a R3.
- **Skills**: `mobiai-kmp`, `mobiai-android-build`, `mobiai-mobile-verification`.

### - [x] R3 · Spike web — `spike/web`

- **Resultado (2026-10-23)**: informe en `docs/refactor/19-spike-web.md` (datos en `docs/refactor/spikes/r3-*`): `:shared` compila para `wasmJs` y la app arranca en Chromium con el mismo `App()` y la misma persistencia (Room sobre OPFS con un worker propio `opfs-sahpool`, DataStore sobre `localStorage`); D2 y D3 aplicadas; Android e iOS intactos (424 tests). Reservas: una sola pestaña con datos, 17,9 MB sin comprimir en la primera carga (6,1 MB gzip), lista a ~6 s en un PC potente, «atrás» del navegador fuera de la app (CMP-8924 se cerró sin arreglo: la vía es `navigationevent` ≥ 1.2.0), HTTPS obligatorio, solo Chromium probado, y `check`/`build` quedan en verde (los 29 tests de `commonTest` que usaban ficheros reales ya se arreglaron: 378 tests de `wasmJsBrowserTest`, 0 fallos; hace falta Chrome sin cabeza). **Te toca**: D6–D12 del §12 del informe (la primera, si el target entra en `master` y cómo).
- **Qué**: añadir el target `wasmJs` a `:shared` y ver qué no compila: Room 3 (web oficial desde la 3.0.0, también en la 3.0.3; pide `sqlite-web` y un worker propio, sin `sqlite-bundled`), DataStore (web estable en 1.3.0: `WebLocalStorage`/`WebOpfsStorage`), Navigation 3 (sin historial del navegador, CMP-8924), Koin y su plugin de compilador, el motor de Ktor para web, la caché en ficheros (`AppDirectories`). Las APIs remotas (Ministerio, Photon, OSRM, teselas del IGN) ya responden con `Access-Control-Allow-Origin: *`.
- **Hecho cuando**: informe en `docs/refactor/` (o `docs/spikes/`) con qué funciona, qué falta y la propuesta para cada pieza. El target se queda en el PR solo si compila sin ensuciar el resto; si no, el PR es solo el informe.
- **Depende de**: R2 (revisión hecha; **no** necesita R2b). Punto de partida: `docs/refactor/18-revision-dependencias.md` §4 y §6.
- **Te toca**: aprobar los artefactos nuevos que hagan falta (§2) y las decisiones D2–D5 del informe de R2.
- **Skills**: `mobiai-kmp`.

### - [x] R4 · Flecos del refactor — `fix/flecos-refactor`

Tres arreglos pequeños e independientes, un commit con test cada uno:

- **Lecturas de Room que fallen** (base corrupta, disco lleno): hoy no se capturan y la app se cae.
- **Borrador del editor de coche**: no sobrevive a que el sistema mate el proceso.
- **Comparación de la ficha**: usa las estaciones del mismo combustible, no la lista filtrada. En R1 se vio en tableta el texto «cuesta 0,000 €/L menos (0,00 € en 50 L)» en la ficha (observación 5, sin captura): reproducirlo y capturarlo antes de arreglar.
- **Hecho cuando**: los tres con su test, tests ×3 con `--rerun-tasks` y puerta de iOS en verde.
- **Depende de**: nada.
- **Te toca**: decidir qué se muestra si falla una lectura (estado de error o seguir con lo último) y qué conjunto compara la ficha.
- **Skills**: `mobiai-mobile-tdd`.
- **Resultado (2026-10-22)**: los tres hechos con tests (un commit por fleco; el del borrador del editor son dos, `6073a46` y `0e9527a`, porque detekt pidió sacar la persistencia a `EditorDraftStore`) (plan `docs/plans/2026-10-22-flecos-refactor.md`, traspaso `docs/handoff/2026-10-22-r4-flecos.md`). (1) La ficha compara con las estaciones cargadas de **su provincia** que venden el combustible (no la lista filtrada; el texto «0,000 € menos» salía de un **empate** al precio mínimo y ya no puede salir); decisión D1 de ese plan. (2) `reading()` en la frontera de datos: una lectura fallida de Room no cierra la app (valor de reserva si no había ninguno, último valor si lo había); decisión D2, sin aviso visible: ver R4b. (3) El borrador del editor va en `SavedStateHandle`; **falta comprobar en dispositivo** que sobrevive a `adb shell am kill`. Sin captura del texto «0,000»: los AVD existen (`Pixel_9a`, `Tablet_Test`) pero no se arrancaron, porque el PC estaba compartido y ya se había bloqueado por carga; se reproduce con test.

### - [x] R4b · Aviso visible cuando falla una lectura de Room — `fix/aviso-lectura-room` *(opción A aprobada el 2026-10-22: banner discreto con «Reintentar»)*

Sale de R4 (decisión D2 del plan `2026-10-22-flecos-refactor.md`): hoy una lectura fallida degrada en silencio (log + lista vacía o coche por defecto sin guardar).

- **Qué**: que el usuario lo sepa. Opciones: (A) un `AppError.StorageFailure` en el `UiState` de cada pantalla que lee (Explorar, Garage, Editor, Repostajes, GLP, Ruta, Favoritas, Ficha) con el snackbar que ya existe; (B) un aviso único en la raíz de navegación alimentado por el repositorio (menos código, pero un estado global nuevo).
- **Hecho cuando**: con la base ilegible, la app arranca y muestra un aviso una sola vez; test por pantalla (A) o por la raíz (B).
- **Depende de**: nada. Mejor antes de R8.
- **Te toca**: elegir A o B (recomendada A si R8 rehace las pantallas igualmente; B si se quiere cerrar ya).
- **Skills**: `mobiai-mobile-tdd`.
- **Resultado (2026-10-23)**: hecho con la opción aprobada (banner discreto con «Reintentar») y el estado compartido en la raíz, decisión D1 del plan (plan `docs/plans/2026-10-23-aviso-lectura-room.md`, aprobado con D1–D4 recomendadas; traspaso `docs/handoff/2026-10-23-r4b-aviso-lectura.md`). `reading()` ya no termina tras un fallo: avisa a un `ReadFailureMonitor` compartido (puerto `StorageReads`), ofrece el valor de reserva una sola vez y espera el reintento para volver a leer; `StorageBannerViewModel` (solo `onEvent`) expone `AppError.StorageReadFailure?` y `App.kt` dibuja `StorageReadBanner` flotando abajo. Cinco commits de código (`61345c8`, `5e18d18`, `1e60b6a`, `00bea19` y los retoques de la revisión final `c1e3b1d`). Revisión final sin críticos; quedan dos decisiones abiertas (I1 y I2 del traspaso). Verificado tras el último cambio de código: 442 tests ×3 con `--rerun-tasks` (26 nuevos), detekt, puerta de iOS y `assembleDebug` en verde. **Sin verificar en dispositivo**: apariencia, solape con el FAB o la hoja del mapa, y una base corrupta real (los tests la simulan con DAO falsos).

### - [x] R5 · Evaluación `expect/actual` frente a biblioteca — `docs/evaluacion-plataforma`

- **Qué**: para cada pieza de plataforma (mapa, notificaciones y alertas, anuncios, widget, ubicación, compartir/abrir enlaces, ficheros), interfaz con implementación por plataforma (`AGENTS.md` §3, regla 5) o biblioteca multiplataforma, **en Android, iOS y web**, con pros y contras y recomendación.
- **Hecho cuando**: documento en `docs/designs/` con la decisión de cada pieza; las decisiones duraderas, a `mobiai brain save`. Solo documento, sin código.
- **Depende de**: R3 (y el resultado de iOS de R1).
- **Resultado (2026-10-24)**: informe `docs/refactor/20-evaluacion-plataforma.md` (en `docs/refactor/`, junto al 18 y al 19, no en `docs/designs/`). Inventario: 13 `expect` + `AppDatabaseConstructor` (el «15» de R3 y «los cuatro `expect` de anuncios» están desfasados tras R12b: quedan dos). Casi todo se mantiene como interfaz o `expect` propio; MapLibre Compose **no publica `wasm-js`** (no sirve para el mapa web) y osmdroid está **archivado** desde 2024-11. Siete decisiones **R5-D1…R5-D7**, **todas respondidas** (2026-10-24 y 2026-10-26): D1 spike de MapLibre Compose en R10, D2 sin mapa web en R7, D3 ubicación web propia, D4 alertas en iOS con puente propio (spike que compara `kmpworkmanager`), D5 aparcada con los anuncios, D6 compartir con portapapeles (hecho en R7) y D7 sin ficheros ni widget nuevos (bloquean R7: D2 mapa web y D3 ubicación; bloquean R10: D1 mapa nativo y D4 alertas en iOS). Traspaso: `docs/handoff/2026-10-24-evaluacion-plataforma.md`. Sin dependencias nuevas ni código. **Pendiente**: `mobiai brain save` de las decisiones, cuando el usuario responda.
- **Añadido por R3**: punto de partida en `docs/refactor/19-spike-web.md` §2 (cada `actual` de web y qué le falta) y §11.3 (qué se resuelve con biblioteca y qué es propio de web); en web lo urgente es el mapa y la ubicación (`navigator.geolocation`).
- **Te toca**: aprobar cada biblioteca que se proponga.
- **Skills**: `mobiai-kmp`, `mobiai-brain`.

### - [x] R6 · GLP: investigación y modelo — `feat/glp-modelo`

- **Qué**: documentarse en fuentes fiables sobre bifuel GLP y GLP híbrido (cuándo gasta cada combustible, consumo real, depósito y autonomía) y corregir el modelo: `core/domain/Vehicle.kt`, `Consumption.kt`, `features/lpg/domain/Bifuel.kt`, `LpgAnalysis.kt`. La pantalla «¿Me conviene el GLP?» (`features/lpg/ui/`) se rehace en R8.
- **Hecho cuando**: investigación con fuentes en `docs/designs/`, modelo y motores con tests.
- **Depende de**: nada.
- **Skills**: `mobiai-mobile-brainstorming`, `mobiai-mobile-tdd`.
- **Resultado (2026-10-22)**: investigación y decisiones en `docs/designs/2026-10-22-glp-modelo-design.md`; se corrigió el consumo real de un bifuel de gasolina (veredictos falsos), y se añadieron `Vehicle.totalRangeKm` y `LpgAnalysis.Ready.tripCostFallingBack` con tests (353 en verde). «GLP híbrido» no necesita tipo propio. **Para R8**: mostrar la autonomía total y el combustible base gastado en modo GLP, ofrecer «terminar con gasolina» (repostar GLP no es obligatorio), revisar `RangeReport`, y decidir si se retira el dual-fuel diésel (sin fuente actual de que exista en España; **la evaluación de R6a lo propone retirar en R6f, pendiente de confirmar**); detalle en §7 del diseño y en `docs/handoff/2026-10-22-r6-glp.md`.

### - [x] R6a · Evaluación de la sección de GLP frente a la realidad — `docs/glp-evaluacion`

Sale de R6: la primera lectura de «modelo» fue el modelo de dominio; lo que se quería era juzgar la sección de GLP frente a cómo se usa un coche de gas.

- **Qué**: inventario del código, realidad del usuario de GLP/GNC en España, contraste y propuesta, en `docs/designs/2026-10-22-glp-evaluacion.md`; los bloques R6c–R6f y las notas de R8 salen de ahí.
- **Hecho cuando**: documento, bloques y traspaso (`docs/handoff/2026-10-22-glp-evaluacion.md`). Solo documentos.
- **Depende de**: R6 en `master` (la rama se corta de `feat/glp-modelo`).
- **Resultado (2026-10-22)**: la pantalla «¿Me conviene el GLP?» tiene un veredicto casi constante (el GLP cuesta el 48–73 % de la gasolina en la misma estación y el equilibrio está en 0,76–0,83) mientras Explorar, «Llenar», la ficha, Garaje y la ruta ignoran el GLP del coche; se proponen cuatro bloques de arreglos que no necesitan rediseño (R6c–R6f), integrar el GLP en el coche, Explorar, ficha y ruta (R8), no modelar un coche de gas natural y retirar el diésel dual-fuel. **Decisiones E1–E7 con la recomendada aplicada, pendientes de confirmar con el usuario** (§8 del documento).
- **Te toca**: confirmar o cambiar E1–E7 (sobre todo E2, el dual-fuel, y E1, la estructura).
- **Skills**: `mobiai-mobile-planning`, `mobiai-brain`.

### - [x] R6b · Unidad del gas natural (GNC/GNL) — `fix/unidad-gas-natural`

Sale de R6 (diseño `docs/designs/2026-10-22-glp-modelo-design.md`, §6).

- **Qué**: los precios de GNC y GNL del Ministerio (1,8–2,2 en Madrid) parecen €/kg, pero el servicio no documenta unidades y la app los muestra como «€/L» (`Formats.kt` `formatPrice`, `core/ui/components/Price.kt`, `StationDetailContent.kt`, y los textos «cuesta X €/L menos (… € en 50 L)» de la ficha). Confirmar la unidad con una fuente oficial (Ministerio para la Transición Ecológica o una estación) y mostrar «€/kg» para GNC/GNL; decidir qué hace la comparación de la ficha con litros en estos combustibles.
- **Hecho cuando**: unidad confirmada con fuente, un test por combustible (la unidad sale del tipo de combustible, no de la UI), tests ×3, detekt y puerta de iOS en verde.
- **Depende de**: R6 en `master`. Mejor antes de R8 y R9 (los textos pasan a recursos), y **antes de R6c** (los dos tocan `StationDetailContent.kt`).
- **Te toca**: confirmar la unidad si no hay fuente oficial.
- **Skills**: `mobiai-mobile-tdd`.
- **Resultado (2026-10-23)**: **unidad confirmada con fuente oficial**: el anexo I de la Orden ITC/2308/2007 dice «todos los precios se darán en euros por litro, salvo PVPGNC, PVPGNL y PVPH2, que se darán en €/kg» (GNC, GNL e hidrógeno, **[VERIFICADA]**; biogás comprimido y licuado en €/kg es **[SUPUESTA]**, metanol y amoníaco en €/L también). La unidad sale de `FuelType.priceUnit` (`core/domain/PriceUnit.kt`); `formatPrice(price, fuel)` y todos los textos la usan (lista, ficha, favoritas, alertas, filtros, TalkBack, widget, notificación). Con combustibles de kilo no hay «Llenar X €», ni «(Y € en N L)» en la ficha, ni coste real ni «Ahorras», y «Mejor» ordena por precio. `Vehicle`, `Consumption` y `LpgAnalysis` no cambian (no hay coche ni repostajes de gas natural). `ArchitectureTest` impide escribir «€/L» o «€/kg» fuera de `Formats.kt` y de los textos de repostajes. Plan: `docs/plans/2026-10-23-glp-unidad-gas.md`; decisiones D1–D3 en él, **aplicadas y pendientes de confirmar**.
- **Para R6c–R6f (anotado por la revisión de R6b)**: R6e: el deslizador de precio máximo (1,0–2,5) no sirve para el hidrógeno (9,90–25 €/kg) ni para el GNC; `detail_average_*` («X € menos que la media») no lleva unidad; `ExploreViewModel` calcula `typicalLiters` aunque el combustible sea de kilo (inocuo); `fillLitersFor(fuel)` ya existe en `PriceUnit.kt` y R6c le añade el depósito útil del GLP. El widget no tiene test (`:androidApp` no tiene tests de unidad).
- **Añadido por R6a**: (1) la unidad del Ministerio sigue sin documentar (revisados `help`, las páginas de operaciones y el listado de productos); la prensa da €/kg para el GNC (Motor.es: 1,892 €/kg el 2026-09-29, frente a 1,954 de la media del servicio), así que la unidad es un supuesto bien apoyado. (2) Los sitios con «€/L» fijo son más que los citados: `Formats.kt:21,26`, `Price.kt:72,86`, `StationDetailContent.kt:364`, widget (`GasolinerasWidget.kt:80`), notificación de alertas, `filters_max_price_value` y `detail_cheaper_*`; el hidrógeno (2 estaciones, 9,90 y 25,00) también iría en €/kg **[SUPUESTA]**, apoyada solo en esos dos precios. (3) La unidad sale del `FuelType`, no de la UI. (4) Qué hacen con GNC/GNL «Llenar X €» (`StationCard.kt:89`) y la comparación de la ficha, que multiplican un precio por kg por los litros del depósito de la gasolina: recomendado **ocultarlos** para los combustibles que no se miden en litros.

### - [x] R6c · El coche con GLP en Explorar, «Llenar» y la ficha — `fix/glp-coche-en-listas`

Sale de R6a (`docs/designs/2026-10-22-glp-evaluacion.md`, §4 filas 2–4 y 11).

- **Qué**: cuando el combustible es GLP y el perfil activo es bifuel, las cifras deben ser las del GLP y no las de la gasolina: (a) «Mejor» (`Exploration.kt:113`) con el consumo del GLP (`vehicle.lpgL100`); (b) «Llenar X €» (`StationCard.kt:89`) y la comparación de la ficha («cuesta X menos en N L», `StationDetailContent.kt:382-440`, `snapshot.tankLiters`) con el **depósito útil** del GLP (`lpgTankLiters × Vehicle.USABLE_LPG_FILL`, es decir 0,8 sobre la capacidad nominal); (c) `typicalLiters` (`RealCost.kt:14-15`, `ExploreViewModel.kt:195-198`) con los repostajes **del mismo combustible**, no la media de todos; (d) un único cálculo del desvío (`fillUpCost` sin factor de carretera, `Bifuel.kt:22-23`, frente a `realCost` con `ROAD_FACTOR = 1,3`, `RealCost.kt:19`); (e) `Route.Detail` (`Route.kt:15`) lleva el combustible para que una ficha abierta desde la lista del GLP se abra en GLP. Funciones puras en el dominio (por ejemplo `Vehicle.consumptionFor(fuel)` y `Vehicle.fillLitersFor(fuel)`), no lógica en la UI.
- **Hecho cuando**: **tests de caracterización primero** (hoy no hay ninguno de GLP en «Mejor», ficha ni `typicalLiters`) y un test por comportamiento; tests ×3 con `--rerun-tasks`, detekt y puerta de iOS en verde; en el emulador, con un perfil bifuel, «Llenar X €» con el chip GLP usa el depósito de GLP.
- **Depende de**: R6 y R6b en `master`. Coordinar con **R4** (comparación de la ficha: qué conjunto compara).
- **Te toca**: confirmar E7 (recomendada: «Mejor» con GLP cuenta solo el consumo de GLP; la gasolina gastada en el arranque no se suma por no haber cifra fiable, D6 de R6).
- **Resultado (2026-10-23)**: E7, D1 (un solo desvío con `ROAD_FACTOR`, también en `compareBifuel`) y D2 (litros típicos del mismo depósito: GLP frente a no-GLP) **confirmados por el usuario**. Plan: `docs/plans/2026-10-23-glp-coche-en-listas.md`. `Vehicle.consumptionFor`/`usableLpgLiters`, `fillLitersFor(LPG)` con el depósito útil (redondeado solo al mostrar), `typicalLiters(refuels, fuel, vehicle)`, `ExplorationSnapshot.vehicle`, ficha con `fillLiters` por combustible y `Route.Detail(stationId, fuel)`; cada tarjeta del GLP, la ruta y Favoritas abren la ficha en su combustible. 490 tests en verde ×3, detekt, puerta iOS y `assembleDebug`. No verificado: aspecto en emulador (sin tests de UI hasta R11).
- **Skills**: `mobiai-mobile-tdd`, `mobiai-kmp`.

### - [x] R6d · Autonomía total en la ruta y en Garaje; sin autonomía de gasolina para el gas natural — `fix/glp-autonomia-total`

Sale de R6a (§4 filas 5, 6 y 9) y de R6 §7.

- **Qué**: (a) `rangeReport` (`RangeReport.kt:37-39`): en un bifuel el límite de peligro es `Vehicle.totalRangeKm` (con la gasolina de reserva se llega); la autonomía del GLP solo marca el coste y puede salir como información («solo con GLP, hasta N km»); (b) con GNC/GNL, `known = false` en vez de aplicar la autonomía del depósito de gasolina o diésel; (c) Garaje (`GarageSummary.kt:30`, `VehicleHeroCard.kt`) y la nota del editor (`BifuelSection.kt:111`) enseñan la autonomía total del bifuel (GLP + gasolina) en vez de la del depósito base; (d) el rótulo «Autonomía con GLP» de la ruta (`route_range_lpg_title`) se ajusta a lo que ahora significa; (e) quitar `Vehicle.primaryRangeKm` si, tras lo anterior, sigue sin consumidor fuera de `totalRangeKm`.
- **Hecho cuando**: tests antes del arreglo (hoy `RangeReportTest` no tiene gas natural ni `totalRangeKm`); tests ×3 con `--rerun-tasks`, detekt y puerta de iOS en verde.
- **Depende de**: R6 y **R6f, o su cancelación si se rechaza E2** (comparten `Vehicle.kt`, `BifuelSection.kt` y los tests de `ConsumptionAndBifuelTest`; si R6f se cancela, R6d va con la rama dual de `totalRangeKm` intacta).
- **Resultado (2026-10-24)**: D1·B **confirmada por el usuario** (límite = autonomía total y línea «Solo con GLP, hasta N km»). Plan: `docs/plans/2026-10-23-glp-autonomia-total.md`. `rangeReport` usa `Vehicle.totalRangeKm` para el GLP de un bifuel y añade `lpgOnlyRangeKm`; los combustibles de kilo dan `known = false`; Garaje, héroe y editor muestran la autonomía total; `Vehicle.primaryRangeKm` es privada. 501 tests en verde ×3, detekt, puerta iOS y `assembleDebug`. **Para R6e**: `route_range_unknown` dice «Activa Coche bifuel (GLP) en Ajustes» también para gas natural e hidrógeno; `RangeReport.isLpg` sin lectores; consumo 0 sin bifuel da `Infinity`. No verificado: la ruta y Garaje en el emulador.
- **Te toca**: confirmar que, para un bifuel, el límite duro es la autonomía total (recomendada) y no la del GLP; si el usuario prefiere avisar también de «sin GLP, llegas hasta X», es una línea extra en `RangeSection`.
- **Skills**: `mobiai-mobile-tdd`.

### - [x] R6e · Arreglos pequeños del GLP — `fix/glp-flecos`

Sale de R6a (§4 filas 10, 12, 15, 17). Mejor al final: los textos los reescribe R8; si R8 empieza antes, se absorbe allí.

- **Qué**: (a) **deslizador de precio máximo** de Explorar (`FiltersSheet.kt:132`, suelo 1,00 €/L): el rango pasa a depender del combustible (función pura del dominio; el GLP baja a 0,50) — 197 de las 991 estaciones con GLP están por debajo de 1 € (datos del Ministerio del 2026-10-22); (b) los textos que mandan a «Ajustes» para editar el coche (`route_range_unknown`, `lpg_origin_settings`) dicen «Editar coche»; (c) `lpg_limit_bad` (habla de gasóleo) y `lpg_no_stations_text` (dice que falta GLP cuando puede faltar el combustible base); (d) la promesa de Garaje «según tus kilómetros anuales» (`garage_lpg_convert`): quitarla mientras no haya calculadora (E4); (e) el rótulo del consumo real de un bifuel (`garage_consumption_label`, `RefuelsSummaryCard.kt:127-155`) dice que es el del modo mixto, y la nota de consumos de la pantalla del GLP deja de decir «de tus repostajes» cuando los números salen del coche; (f) el editor aclara «capacidad nominal del depósito (no lo que cabe al repostar)» (D5 de R6); (g) el rango del consumo con GLP admite lo que escribe un coche de 12 L/100 km con +35 % (`Vehicle.LPG_CONSUMPTION_RANGE` 4,0..16,0 → hasta 20,0); (h) emoji literal de `LpgPromoCard.kt:55` a recurso; (i) quitar `Vehicle.litersPerKmRoundTrip` (sin uso).
- **Hecho cuando**: un test por cada cambio que tenga lógica (rango del deslizador, rango del consumo); los textos nuevos en `strings.xml`; tests ×3, detekt y puerta de iOS en verde.
- **Depende de**: R6 y R6d en `master`.
- **Te toca**: confirmar E4 (quitar la promesa de conversión) y E6 (rango del deslizador por combustible). **Confirmadas por el usuario el 2026-10-26**: E4·A, E6·B, D2·A y D3·A; D1 (los valores de la escala; los de AdBlue y biogás son supuestos) se queda como está y se ajusta si algún día hace falta.
- **Resultado (2026-10-24)**: plan `docs/plans/2026-10-24-glp-flecos.md`. (a) `FuelType.maxPriceScale` (gasolinas 1,00–2,50; GLP y AdBlue 0,50–1,50; GNC/GNL/biogás 1,00–3,00 €/kg; hidrógeno 5–30 €/kg) y `Filters.withFuel`, que solo conserva el máximo si los dos combustibles comparten escala; (b) `RangeUnknown` (sin GLP, combustible de kilo, consumo 0) con un texto por motivo, `RangeReport.isLpg` retirado y fin del `Infinity`; `lpg_origin_settings` → «datos del coche»; (c) `lpg_limit_bad` ya lo había arreglado R6f, `lpg_no_stations_text` se divide en dos; (d) promesa de conversión fuera (E4·A); (e) Garaje rotula «Gasolina real (con GLP)» en un bifuel (D3·A) y la nota del GLP dice de dónde sale cada cifra; (f) nota de capacidad nominal en el editor; (g) consumo con GLP 4,0..20,0; (h) emoji a recurso; (i) `litersPerKmRoundTrip` fuera; (k) `detail_average_*` con unidad; extra: `editor_bifuel_description`. (l) `typicalLiters` con combustibles de kilo se anota sin arreglar (D4). 541 tests en verde ×3, detekt, puerta iOS, `assembleDebug` y `compileKotlinWasmJs`. **Pendiente de confirmar por el usuario**: E4·A, E6·B, D1 (valores de la escala; AdBlue y biogás son [SUPUESTA]), D2, D3·A (frente a D3·B: mostrar el consumo real de GLP, propuesto para R8). No verificado: aspecto en emulador (deslizador con GLP e hidrógeno, nota de consumos, Garaje, ruta con GNC); iOS enlazado necesita Mac.
- **Skills**: `mobiai-mobile-tdd`.

### - [x] R6f · Retirar el diésel dual-fuel — `refactor/retirar-dual-fuel`

Sale de R6a (§8, E2). **Retirada pendiente de confirmar con el usuario**: decisión del usuario (retirar el dual-fuel desde R8 en adelante si no hay mercado real de turismos en España); la investigación resultó **no concluyente** —hay kits a la venta en 2026 pero ningún turismo con ficha anotada, R115 deja el combustible dual «por definir», el R143 es de motores pesados y no hay coche de fábrica—. Se aplica la retirada y se anota la condición para reabrirla.

- **Qué**: quitar del modelo y de la UI el coche diésel con GLP. Lista exacta de ficheros, textos y tests en `docs/designs/2026-10-22-glp-evaluacion.md`, **Anexo A**: `Vehicle.kt` (campo `dieselSubstitution`, ramas diésel de `lpgL100`/`baseInLpgModeL100`/`totalRangeKm`/`withBaseFuel`, constantes, `BASE_LPG_FUELS` solo con gasolinas), `ProfileEntity` y **esquema de Room a la versión 4 con `4.json` exportado** (el `fallbackToDestructiveMigration` sigue en desarrollo; no hay usuarios), `BifuelSection` y las pantallas del GLP, nueve textos exclusivos y cinco que lo mencionan, la línea del `baseline.xml` de detekt y los siete grupos de tests. **No se tocan**: `primaryInLpgMode`/`baseInLpgModeL100` (los usa el bifuel de gasolina), `FuelType.isDiesel`, `shortName`, el orden de `FuelType` (la caché lo serializa por `ordinal`), ni `ConsumptionAndBifuelTest:179-188` (coche diésel sin GLP).
- **Hecho cuando**: la búsqueda de `dieselSubstitution`, `isDualFuelDiesel` y de los textos exclusivos no devuelve nada; el selector de combustible principal del bifuel solo ofrece gasolinas; tests ×3 con `--rerun-tasks`, detekt y puerta de iOS en verde; `shared/schemas/…/4.json` exportado.
- **Reabrir si**: aparece un turismo diésel con ficha técnica anotada «incorpora sistema de alimentación de GLP» (o un fabricante lo vende de serie); entonces se vuelve a este bloque en el historial de git.
- **Depende de**: R6 en `master`. Antes de **R6d** y **R8** (el rediseño parte sin dual-fuel).
- **Resultado (2026-10-23)**: retirada **decidida por el usuario** (E2; se le indicó a la sesión que no volviera a preguntarla). Plan: `docs/plans/2026-10-23-retirar-dual-fuel.md`. Quitado de `Vehicle`, Room (esquema 4, `4.json` exportado), editor, pantallas del GLP, nueve textos exclusivos (cinco reescritos), línea del `baseline.xml` y los tests dual; añadido `Vehicle.withBifuel(enabled)` (un diésel que activa el bifuel pasa a gasolina 95 E5) y eliminada la constante `LPG_TO_GASOLINE_CONSUMPTION_RATIO` (la propuesta de consumo al cambiar de combustible base desaparece). 492 tests en verde ×3, detekt, puerta iOS y `assembleDebug`. No verificado: el editor en el emulador.
- **Te toca**: **confirmar la retirada (E2)** antes de empezar; si el usuario prefiere mantenerlo como nicho, el bloque se cancela y quedan solo los textos que dicen «diésel dual-fuel» con el aviso de la investigación.
- **Skills**: `mobiai-mobile-tdd`, `mobiai-kmp`.

### - [x] R7 · Primera versión web — `feat/web` (varios PRs)

- **Qué**: lista, ficha, favoritas, coches, repostajes y ruta en el navegador; sin alertas, widget ni anuncios (el `actual` de `wasmJs` de los dos `expect` de `core/platform/Ads.kt`, `BannerAd` y `NativeAdSlot`, no pinta nada; la publicidad web es R12f, condicional). **Mapa según R5 (informe 20): sin mapa en la primera versión** (R5-D2, decidida por el usuario el 2026-10-24: la lista sustituye al mapa, la ficha abre Google Maps y el mapa web va al final de R10), y ubicación con `navigator.geolocation` en el `actual` de web (R5-D3, decidida por el usuario el 2026-10-24: solo el `actual` de web; Android e iOS no cambian). Al empezar se quita la prohibición 14 de `AGENTS.md`.
- **Hecho cuando**: lo define su plan en `docs/plans/`.
- **Plan**: `docs/plans/2026-10-24-web-primera-version.md` (PR1–PR5 y PR6 si D9 = B; paradas P1–P7). Prohibición 14 de `AGENTS.md` retirada al empezar (PR1).
- **Resultado (2026-10-26)**: primera versión web hecha y verificada en Chromium (y en Firefox 157 y WebKit de Playwright). PR1 (base: sqlite-wasm 3.54.1, nombre accesible del buscador, CI con web), PR2 (sin mapa), PR3 (ubicación del navegador, aviso de segunda pestaña con Web Locks, compartir con portapapeles), PR4 («atrás» del navegador con puente propio, P1 = B), PR5 (`index.html`, icono, aviso de carga, accesibilidad, Firefox/WebKit) y PR6 (caché de precios en OPFS, P6 = B); además la rama de Explorar sin ubicación (barra de cambios, posición elegida, popup de sitio) y la de la ruta en Firefox y WebKit (`ClientIdentity` por plataforma y `kotlin.Error` de fetch traducido a red). Líneas base al cierre: **609 tests de host y 553 de navegador**. Decisiones: P1 = B, P2–P4 de Explorar y de la web como en sus traspasos (`docs/handoff/2026-10-24-web-r7-pr*.md`, `2026-10-26-*.md`), P5 = A, P6 = B, P7/D11 = un solo proveedor para la primera prueba (**Cloudflare Pages**, cambiable): guía `docs/web-despliegue.md` y `_headers` en `shared/src/wasmJsMain/resources/`. **Queda sin verificar:** Safari real en iPhone o Mac (el WebKit de Playwright no abre OPFS), TalkBack en Android (buscador y campos con `contentDescription`), Android e iOS en dispositivo con lo común tocado, la cuota de OPFS con el listado completo (~12 MB), las cabeceras reales (solo se pueden comprobar publicado) y la publicación real, que hace el usuario; el dominio propio, los anuncios y el trámite legal quedan para el final del desarrollo.
- **Pasa a R8 desde R7**: el banner de almacenamiento tapa la barra de acciones de la ficha y el FAB «+» tapa «Favorita» a 412 px; los títulos de pantalla no son `heading` y los deslizadores «Depósito» y «Consumo» no tienen rol `slider`; el árbol de accesibilidad queda obsoleto tras cerrar diálogos u hojas (fallo de Compose Multiplatform 1.12.2, no se busca rodeo); botones flotantes que tapan la última fila de la lista; ruta a 1440 px sin dos paneles; Explorar sin aviso de «permiso de ubicación denegado» propio (hoy lo cubre el popup de sitio); estado vacío de repostajes.
- **Depende de**: R3 y R5.
- **Añadido por R3**: orden de trabajo propuesto y arreglos detectados (aviso de segunda pestaña, «atrás» del navegador, nombre accesible del buscador, caché de precios en OPFS, alojamiento con HTTPS y compresión, subir `@sqlite.org/sqlite-wasm` a 3.54.1) en `docs/refactor/19-spike-web.md` §11–§12; mejor después de R4b.
- **Skills**: `mobiai-mobile-planning`, `mobiai-mobile-executing-plans-with-subagents`, `mobiai-kmp`.

### - [x] R8 · Rediseño de la UI — varias ramas según su plan

- **Qué**: reunir apps de referencia, listar lo que hay que mejorar y rediseñar. Incluye la pantalla del GLP, el hueco en blanco de la hoja del mapa a media altura, Favoritas y alertas sin ancho máximo en tableta y resaltar en la lista la estación seleccionada (observaciones 1, 3 y 4 de `docs/verificacion/2026-10-22-android.md`) y decidir si se adopta Adaptive de Navigation 3 (`ListDetailSceneStrategy`; hoy `TwoPanes` dentro de `ExploreHost`). Tiene en cuenta la pantalla ancha del navegador.
- **Hecho cuando**: lo define su plan.
- **Depende de**: R6 y R7; los bloques del GLP R6b–R6f (recomendado: antes, para que el rediseño parta sin cifras erróneas y **sin el diésel dual-fuel**: «desde R8 en adelante» no existe en el modelo ni en la UI, bloque R6f).
- **Te toca**: las apps o interfaces de referencia (bloquea el inicio).
- **Fase 0 hecha (2026-10-26/27)**: auditoría (`docs/designs/2026-10-26-r8-auditoria.md`, 27 hallazgos, capturas en `docs/designs/capturas-r8/`) y dirección visual (`docs/designs/2026-10-26-r8-direccion-visual.md`, tres direcciones y D1–D9), **todas respondidas por el usuario el 2026-10-27**: dirección **intermedia (pastel con degradados)**, GLP integrada **con asterisco y desmontable**, Adaptive por spike, las cinco ideas de motion, orden de ramas de §10, cifras con fuente del sistema, forma sola (la B queda de alternativa), dos paneles a ~720 dp y empates con cabecera de grupo. Prototipos en `docs/designs/prototipos-r8/`. **Siguiente**: la Ruta en la dirección elegida y el plan de las ramas (Opus), empezando por `fix/r8-arreglos-base`.
- **Rama 0 hecha (2026-10-28)**: A-01, A-02, A-04, A-05, A-07, A-11, A-13, A-14, A-15, A-21 y el texto de `NoStationSelected`; A-09 ya estaba (`4697df0`); A-05 en web sin nodo `slider` en el árbol (limitación de CMP 1.12.2, comprobada en Android). 623 tests en verde, guion web 19 PASS. Rama `fix/r8-arreglos-base`, pendiente de push/PR. Plan: `docs/plans/2026-10-27-r8-rediseno.md`.
- **Cerrado en código (2026-10-30)**: las doce ramas (0 a 11) están en `master`; el detalle de cada una, en su traspaso de `docs/handoff/*-r8-*.md`. **Pendiente tuyo, en dispositivo** (no bloquea R9; si algo falla se arregla en una rama aparte):
  - P4: `.ipa` (giro con la hoja a media altura, «atrás» desde la ficha) y mapa a zoom lejano en Android con simulador de daltonismo.
  - P5: «atrás» en Android, iOS (`.ipa`), web y tableta.
  - P7: la forma sola (D7-A) frente a la alternativa B, vista entera.
  - P10: el widget en claro y oscuro, en API 24 y 36.
  - Rama 10 (avisos): banner, snackbars y barra de la ficha en Android real (en web ya comprobado con Playwright).
- **Skills**: `mobiai-mobile-brainstorming`, `compose-ui-feel`, `adaptive`, `navigation-3`.
- **Entradas de la revisión de la publicidad (`docs/designs/2026-10-23-anuncios-revision.md`)**: reglas de colocación de la política de AdMob para la ficha y la lista (no junto a controles ni «emparedado» entre elementos; el nativo se distingue del contenido; reservar espacio fijo), decidir si vuelve un banner a la ficha (D3) y la paridad de la plantilla nativa con el nuevo tema. Si R12c no se ha hecho antes, se absorbe aquí.
- **Entrada de R4b (decisión del usuario, 2026-10-23)**: el banner de lectura de Room (`StorageReadBanner`, abajo, flotante) tapa los snackbars de error de escritura cuando coinciden (base rota). Se resuelve aquí, al rehacer las pantallas: publicar la altura del banner y sumarla al padding de los `SnackbarHost`, o integrarlo en el sistema de avisos del rediseño. Ver I1 en `docs/handoff/2026-10-23-r4b-aviso-lectura.md`.
- **Entradas de la evaluación del GLP (R6a, `docs/designs/2026-10-22-glp-evaluacion.md`)**:
  - **Estructura de la sección de GLP** (E1): recomendada integrarla en el coche, Explorar, ficha y ruta (opción B) en vez de una pantalla de comparativa; alternativas: mantenerla (A) o reconvertirla en un panel (C). La decisión se toma aquí con las referencias; los bloques R6c–R6f valen con cualquiera.
  - **Explorar**: conmutador rápido GLP / combustible base para un perfil bifuel; que un bifuel pueda abrir Explorar en GLP, como ajuste explícito y no forzado (E5).
  - **Garaje**: tarjeta «Tu ahorro con GLP» (umbral de equilibrio `lpgPriceLimit`, ahorro por 100 km, ahorro anual a partir de los repostajes), con la autonomía total (`Vehicle.totalRangeKm`) y el consumo con gasolina en modo GLP (`primaryInLpgMode`) cuando sea mayor que 0; el editor dice «capacidad nominal» (D5).
  - **Ruta y trayecto**: ofrecer «terminar con gasolina» frente a «repostar GLP por el camino» (`tripCostFallingBack`); recomendar dónde repostar para llegar; aviso de zonas con pocas estaciones de GLP (hueco máximo en la ruta; en la A-2 llega a 162 km).
  - **Quitar**: la entrada «¿Me conviene el GLP?» del FAB para coches sin GLP; la promesa de conversión salvo que el usuario quiera la calculadora (E4: km al año, 1.500–3.000 € de coste, amortización de ~50.000–100.000 km).
  - **No prometer**: disponibilidad o antigüedad del precio por estación, conector por ruta, etiqueta ECO/ZBE o mantenimiento: el Ministerio no da el dato o no es el objeto de la app.
  - **Gas natural**: sin coche de GNC/GNL en el modelo (E3); solo precio en €/kg (R6b).

### - [x] R9 · Traducción al inglés — `feat/ingles` (tres PR: R9-1 #60, R9-2 #61 y R9-3)

- **Qué**: `values-en`, las ayudas de presentación de `core/utils/Formats.kt` y las etiquetas de los enumerados (`FuelType.label`, `SortOrder.label`) a recursos (`AGENTS.md` §6).
- **Depende de**: R8 (el rediseño reescribe textos).
- **Hecho (2026-10-30)**: R9-1 saca el español del código a `FormatTexts` (nombres persistidos vacíos = valor por defecto del idioma); R9-2 añade `values-en` completo con el test de paridad `StringResourcesTest`; R9-3 cubre las plataformas (recursos y `localeConfig` de Android, `CFBundleLocalizations` e `InfoPlist.strings` de iOS, `lang` y descripción de la web). Traspasos `docs/handoff/2026-10-30-r9-*.md`. Números en formato europeo también en inglés; «Petrol».
- **Pendiente tuyo**: revisar las traducciones; ver Garaje, Repostajes, Ruta, Favoritas y Ajustes en inglés; Android real (ajuste de idioma por app, widget y alertas) e iOS real (`.ipa`: el aviso de ubicación). Si algo falla se arregla en una rama aparte.

### - [ ] R10 · Piezas de plataforma — una rama por pieza según R5

- **Qué**: mapa multiplataforma (osmdroid / MapKit básico detrás del contrato `SingleStationMap`/`StationsMap`) y mapa web; alertas en iOS. **Concretado por R5 (informe 20, recomendaciones pendientes de R5-D1, D2 y D4)**: (1) spike de MapLibre Compose en Android e iOS (WMTS del IGN, ~12.000 puntos con agrupación en un móvil real, píldoras con precio; osmdroid está archivado); (2) **al final del bloque**, mapa web (decidido el 2026-10-24: se repite la comprobación de bibliotecas y se elige entonces entre esperar a MapLibre Compose con `wasm-js`, `maplibre-gl` por npm o Leaflet; cualquier paquete npm se confirma), con un spike previo del montaje del mapa sobre el canvas; (3) alertas en iOS con `BGTaskScheduler` propio, comparando `kmpworkmanager`. **Los anuncios en iOS salen a su propio bloque R10-ios-anuncios** (abajo), a partir de la revisión `docs/designs/2026-10-23-anuncios-revision.md`.
- **Depende de**: R5, R1d (iOS ya descarga datos) y R7.
- **Te toca**: aprobar las bibliotecas.

### - [ ] R10-ios-anuncios · Anuncios en iOS — `feat/anuncios-ios` (3 PRs)

- **Qué**: puente Swift propio (D7-A): (1) contrato Kotlin `AdsBridge`/`AdsBridgeHolder`/`NoopAdsBridge` enlazado en `platformModule` y los `actual` de iOS de `BannerAd` y `NativeAdSlot` (`UIKitView`; `adsAvailable()` y `rememberAdsPrivacy()` ya son comunes desde R12b) sobre un fake, verificable en Windows con la puerta de compilación de iOS; (2) adaptador Swift con SPM (Google Mobile Ads 13.x y UMP 3.x), `Info.plist` (`GADApplicationIdentifier`, `SKAdNetworkItems`, ATS fusionado con la excepción de minetur, ATT si se decide), UMP (sin banner, D3-B) y el nativo; (3) pruebas en dispositivo con el `.ipa` de CI. Reservar altura sin animarla (CMP-10437) y vigilar el toque tras un fling (CMP-9250); no poner anuncios en diálogos.
- **Hecho cuando**: nativo y formulario europeo funcionan en un iPhone con IDs de prueba; la política y la ficha de privacidad de App Store cubren iOS.
- **Depende de**: R12b, R12e, D7, R1d y de la decisión de publicar en App Store (una app iOS sin publicar recibe servicio limitado de AdMob).
- **Te toca**: confirmar los dos paquetes SPM de Google; crear la app iOS en AdMob con su App ID y sus unidades; publicar su mensaje de consentimiento (y el IDFA si se decide).
- **Skills**: `mobiai-kmp`, `mobiai-mobile-tdd`, `mobiai-ios-build`, `mobiai-ios-device`.

### - [x] R11 · Tests de UI y capturas — `test/ui-capturas`

- **Depende de**: R8 (si no, se rehacen).
- **Skills**: `testing-setup`, `mobiai-write-tests`.
- **Hecho (2026-10-30)**: arnés `compose-ui-test` en `commonTest` (dependencia confirmada), 47 tests de UI en 10 pantallas que corren en el navegador (`wasmJsBrowserTest`, con job nuevo en CI) y en iOS, y fuera de Android host por una limitación documentada; un fallo real arreglado (snackbar de error vacío con el recurso sin cargar); y 42 capturas para revisión (`tools/web-checks/r11-capturas.mjs`, `docs/designs/capturas-r11/index.html`). Traspasos `docs/handoff/2026-10-30-r11-tests-ui.md`.
- **Pendiente tuyo**: ver que el job `web-tests` pasa en GitHub; correr los tests de UI en iOS (`iosSimulatorArm64Test`, Mac o CI de macOS); mirar las capturas.

### Publicidad (R12) — sale de la revisión `docs/designs/2026-10-23-anuncios-revision.md`

Veredicto de la revisión: lo que hay en Android es **incompleto, no mal planteado**; no se puede publicar tal cual (sin política de privacidad pública, consentimiento sin probar en el EEE, release que sale con IDs de prueba sin avisar, banner mal colocado). Las decisiones D1–D9 (alcance, alojamiento, banner, validador, capas, SDK, iOS, web, público objetivo) están en el §7 del documento y **se preguntan de una en una antes de empezar cada bloque**. **Respondidas el 2026-10-22: D1 = A (Android con anuncios reales), D2 = B (dominio propio), D3 = B (quitar el banner de la ficha)**; D4–D9 se preguntan al empezar su bloque. (Estas «D» son las del documento de anuncios, no las de R2.) Orden: R12a → R12b → R12c → R12d; R12e cuando exista la ficha de Play. Sin dependencias nuevas salvo R12d (confirmación expresa, `AGENTS.md` §2).

### - [ ] R12a · Sitio público y política de privacidad — `docs/privacidad-publica`

- **Qué**: una URL pública estable (raíz de un hostname; **dominio propio**, D2-B, con el sitio estático en un repositorio público nuevo que solo contiene el sitio) con la política corregida y un `app-ads.txt`; enlace a la política desde Ajustes. Corrige las carencias del documento §4.2 punto 1: responsable identificado, IP de los servicios de terceros (Photon, OSRM, IGN, Ministerio), base jurídica, conservación y derechos, umbral de menores (14 en España), consentimiento descrito según el mensaje real de AdMob, almacenamiento de UMP/AdMob, `AD_ID` y Topics. Una sola copia de la política (hoy hay dos idénticas: `docs/politica-privacidad.html` y `docs/web-privacidad/index.html`).
- **Hecho cuando**: la URL abre sin iniciar sesión; el enlace está en la app y en el `README`; el repositorio principal puede seguir privado.
  - [x] Política única y corregida, y plantilla del sitio (`docs/sitio-publico/`: portada, `privacidad/`, `app-ads.txt`, `LEEME.md`) en el repositorio.
  - [x] Enlace «Política de privacidad» en Ajustes (oculto mientras `PRIVACY_POLICY_URL` de `LegalLinks.kt` esté vacía) y enlace en el `README`.
  - [ ] **Aparcado por el usuario el 2026-10-26 hasta el final del desarrollo** (también R12c, R12d, R12e, R10-ios-anuncios y R12f: los anuncios y el trámite legal van los últimos; mientras tanto no se le pregunta por ellos, y al llegar se le explica todo lo necesario para monetizar y publicar). **Del usuario**: responsable (nombre, dirección, correo), dominio, repositorio público nuevo con Pages, revisión jurídica, rellenar los `[[…]]`, poner la URL en `LegalLinks.kt`. La casilla principal de R12a no se marca hasta que la URL abra sin iniciar sesión.
- **Depende de**: D2 (decidida: dominio propio; el usuario compra el dominio). Sin código de lógica; el enlace en Ajustes toca `SettingsSheet.kt` (UI mínima).
- **Te toca**: D2; decidir quién figura como responsable (nombre, correo, dirección) y revisar el texto (no es asesoramiento jurídico); crear el sitio o dominio.
- **Skills**: `mobiai-mobile-planning`, `engineering:documentation`.

### - [ ] R12b · Contrato de anuncios, consentimiento y configuración de release, con tests — `refactor/anuncios-contrato`

- **Qué**: una interfaz de consentimiento y configuración enlazada en `platformModule` (con fake en `commonTest`) en lugar del `object Ads` global y de `AndroidAppConfig` (D5); `Ads.start` una sola vez por proceso y sin capturar la Activity; `canRequestAds()` pasa a ser estado y gobierna `BannerAd` y `NativeAdSlot`; `appScope` en vez de `CoroutineScope(Dispatchers.IO)` suelto; `ConsentDebugSettings` + dispositivo de prueba + `reset()` **solo en debug**; el release **falla** si falta `admob.properties` o alguna de las tres claves (`appId`, `banner`, `nativo`), y el App ID real solo se aplica en release; corregir el comentario de `Ads.android.kt:95-96`; documentar en `AGENTS.md` §6 el mapa de anuncios.
- **Hecho cuando**: tests con fakes en verde (`./gradlew :shared:testAndroidHostTest`), `:shared:detekt` sin hallazgos nuevos, `./gradlew :androidApp:assembleDebug`, puerta de compilación de iOS, y una prueba en el emulador con un dispositivo de prueba que muestre el formulario de UMP y el botón «Privacidad de anuncios».
  - [x] Código y tests: `AdsController` + puerto `AdsSdk` con fake, `AdsConfig` desde el manifiesto, release que falla sin `admob.properties`; tests, `detekt`, `assembleDebug`, puerta de iOS y `wasmJs` en verde.
  - [ ] **Sin verificar**: la prueba en emulador (formulario de UMP y botón «Privacidad de anuncios»). No había emulador y, además, con el App ID de prueba y sin mensaje publicado en AdMob puede no salir formulario; queda para R12e. La casilla principal de R12b **no se marca** hasta verlo.
- **Depende de**: D5 (no necesita R2b: no toca `gradle/libs.versions.toml`). Solapa con R12c en `core/platform/Ads*.kt`, así que R12b va antes.
- **Te toca**: D5 del documento de anuncios (capas); tener un dispositivo o emulador para ver el formulario de UMP.
- **Skills**: `mobiai-mobile-tdd`, `mobiai-kmp`, `mobiai-write-tests`, `mobiai-mobile-verification`.

### - [ ] R12c · Banner y nativo conformes con la política — `fix/anuncios-formatos`

- **Qué**: **quitar el banner de la ficha** (D3-B, decidido) y con él `BannerAd` del contrato `Ads.kt`, de Android y de iOS (R8 decide si vuelve algún formato); nativos con caducidad de 1 hora (`Clock` inyectado), `applicationContext` en el `AdLoader`, marca de generación frente a `release()`, `onReset`/`onRelease` en el `AndroidView`; diferenciar visualmente el nativo de las fichas; diagnóstico del «native ad validator» (D4): pulsar «See Issues», corregir lo que marque y apagarlo solo en debug con un `manifestPlaceholder` (`NATIVE_AD_DEBUGGER_ENABLED`); averiguar por qué el popup aparece sobre el editor de coche.
- **Hecho cuando**: en móvil y tableta con anuncios de prueba, sin popup del validador en debug; sin avisos de «Not enough space» en logcat; LeakCanary sin fugas del `NativeAd`; el nativo no tapa la lista (observación 6 de `docs/verificacion/2026-10-22-android.md`).
- **Depende de**: R12b, D4. Si R8 llega antes, la parte de la ficha y de la plantilla se absorbe allí.
- **Nota de R12b**: al quitar el banner (D3-B), quitar también la clave `banner` de la comprobación del release (`checkReleaseAdmob` en `androidApp/build.gradle.kts`), del manifiesto y de `AdsConfig`; si no, el release seguirá exigiendo un ID inútil.
- **Te toca**: D4 (validador); D3 ya está decidida; pulsar «See Issues» una vez en un dispositivo y decir qué lista (el agente no ve el popup sin dispositivo).
- **Skills**: `mobiai-mobile-tdd`, `compose-ui-feel`, `mobiai-mobile-verification`.

### - [ ] R12d · Migración al SDK GMA Next-Gen — `chore/anuncios-next-gen`

- **Qué**: sustituir `play-services-ads` (en mantenimiento: **deprecado el 2027-06-30, retirado el 2028-06-30**) por `com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk`; el App ID pasa a configurarse por código, la inicialización es siempre en segundo plano y desaparece la recogida de consentimiento de respaldo de AdMob (UMP sigue valiendo). Solo cambia la implementación de Android si R12b dejó la capa aislada.
- **Hecho cuando**: mismos criterios que R12c con el SDK nuevo; **antes del 2027-06-30**.
- **Depende de**: R12b y R12c.
- **Te toca**: confirmar la dependencia nueva (`AGENTS.md` §2) y aceptar su versión.
- **Skills**: `mobiai-kmp`, `mobiai-android-build`.

### - [ ] R12e · Salida a producción de los anuncios en Android — sin rama de código (consolas)

- **Qué**: vincular la app a su ficha de Play en AdMob; publicar el mensaje «European regulations» con la URL de R12a (diseño de tres botones con «No consentir») y probarlo en el EEE con un dispositivo de prueba; IDs reales en `admob.properties`; registrar el dispositivo de desarrollo como de prueba (nunca pulsar anuncios reales propios); ficha de seguridad de datos de Play (ID de publicidad, IP/ubicación aproximada, interacciones y diagnósticos de AdMob, coordenadas de ruta a Photon/OSRM y zona de mapa al IGN); declaración del ID de publicidad; público objetivo 18+ (D9); comprobar el manifiesto fusionado; `app-ads.txt` con la línea de AdMob.
- **Hecho cuando**: una release firmada con IDs reales muestra anuncios en un dispositivo de prueba, el formulario europeo se ve y se puede revocar, y AdMob no marca la app como «no preparada».
- **Depende de**: R12a, R12b, R12c y que exista la ficha de Play. Si no llega a tiempo: lanzar con anuncios apagados (D1-B).
- **Te toca**: todo lo anterior. **Bloque del usuario, no lo coge ninguna sesión de agente** (son consolas de Google y tiendas); el agente solo puede preparar las cadenas de la ficha de datos y revisar el `admob.properties` en local. Sin Skills.

### - [ ] R12f · Publicidad web (AdSense) — `spike/anuncios-web` *(condicional; no se hace en R7)*

- **Qué**: decidir si la web lleva anuncios. Recomendado: **no** en la primera versión (`actual` de `wasmJs` como no-op). Reabrir solo si se cumplen todas: R7 y R8 hechos, dominio propio y tráfico medido, HTML indexable fuera del canvas, decidido dónde va el anuncio y qué pasa con hojas y diálogos, política web redactada y comprobado con la cuenta real que AdSense aprueba el sitio.
- **Hecho cuando**: hay un documento con la decisión (sí o no) y, si es sí, una prueba de aprobación de AdSense con el sitio real y el diseño de colocación y consentimiento web.
- **Depende de**: R7, R8, D8.
- **Te toca**: D8; dominio propio (D2-B) y la cuenta de AdSense.
- **Skills**: `mobiai-mobile-brainstorming`, `mobiai-kmp`.

---

## Aparcado hasta una release

- Quitar `fallbackToDestructiveMigration` y escribir las migraciones de Room (`core/database/AppDatabase.kt`).
- Cambiar el paquete raíz y el `applicationId` (`com.example.gasolineras`).
