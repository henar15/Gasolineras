# Hoja de ruta tras el refactor

Orden acordado el 2026-10-22 para lo pendiente después del refactor de arquitectura (PR #3). Cada bloque es **una rama desde `origin/master` y un PR**, pensado para una sesión de Claude que empieza sin contexto y termina con el PR listo.

## Cómo se usa en cada sesión

1. **Al empezar**: leer `AGENTS.md` y este fichero. Coger el **primer bloque sin marcar cuyas dependencias estén integradas en `master`**. Si en «Te toca» hay una decisión, preguntarla antes de tocar código (una pregunta cada vez, con pros y contras y la recomendada, `AGENTS.md` §1).
2. **Rama**: `git switch -c <rama> origin/master` y `git branch --unset-upstream` (para que un `push` no vaya a `master`).
3. **Durante**: un commit por paso. Si sale trabajo nuevo que no cabe en el bloque, se añade aquí como bloque nuevo en el sitio que le toque, no se mete en el PR.
4. **Al terminar**: en la misma rama, marcar la casilla del bloque (`- [x]`) y anotar en una línea el resultado o lo que cambia para los siguientes. Verificación según `AGENTS.md` §7, PR con `mobiai-create-pr` cuando el usuario lo pida, y proponer seguir en una sesión nueva.
5. Los bloques grandes (R7, R8, R10) empiezan con un plan en `docs/plans/` que los divide en varios PRs; ese plan se ejecuta con subagentes (`AGENTS.md` §1).

**Bloques pequeños agrupados** (acordado el 2026-10-22): R1c, R1d y R1e van en **una sola rama y un solo PR**, `fix/ios-giro-red-release`, con un commit por bloque y cada casilla marcada en ese mismo PR. Los tres se prueban con el mismo `.ipa` (un solo push y un solo run de macOS). Sigue siendo un bloque por commit: si uno crece, se separa a su propia rama.

**En paralelo** (no tocan los mismos ficheros): R1b, el grupo iOS (R1c, R1d y R1e), R2, R2b y R4 pueden ir a la vez (R1b y R1c, mejor antes de R8); R6 en cualquier momento.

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

### - [ ] R2b · Aplicar las subidas aprobadas (D1 aprobada el 2026-10-22) — `chore/subir-estables`

- **Qué**: con el visto bueno del usuario (decisión D1 del informe de R2), en `gradle/libs.versions.toml`: DataStore `1.3.0-rc01` → `1.3.0` y kotlinx-serialization `1.12.0-RC` → `1.12.0`. El resto se queda (Navigation 3 de JetBrains y detekt no tienen estable; ver el informe).
- **Hecho cuando**: tests ×3 con `--rerun-tasks`, detekt, `assembleDebug` y puerta de iOS en verde; casilla pendiente «Revisión de las dependencias nuevas» de `docs/refactor/17-descripcion-pr.md` marcada.
- **Depende de**: R2 y la aprobación del usuario. No bloquea a R3.
- **Skills**: `mobiai-kmp`, `mobiai-android-build`, `mobiai-mobile-verification`.

### - [ ] R3 · Spike web — `spike/web`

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

### - [ ] R4b · Aviso visible cuando falla una lectura de Room — `fix/aviso-lectura-room`

Sale de R4 (decisión D2 del plan `2026-10-22-flecos-refactor.md`): hoy una lectura fallida degrada en silencio (log + lista vacía o coche por defecto sin guardar).

- **Qué**: que el usuario lo sepa. Opciones: (A) un `AppError.StorageFailure` en el `UiState` de cada pantalla que lee (Explorar, Garage, Editor, Repostajes, GLP, Ruta, Favoritas, Ficha) con el snackbar que ya existe; (B) un aviso único en la raíz de navegación alimentado por el repositorio (menos código, pero un estado global nuevo).
- **Hecho cuando**: con la base ilegible, la app arranca y muestra un aviso una sola vez; test por pantalla (A) o por la raíz (B).
- **Depende de**: nada. Mejor antes de R8.
- **Te toca**: elegir A o B (recomendada A si R8 rehace las pantallas igualmente; B si se quiere cerrar ya).
- **Skills**: `mobiai-mobile-tdd`.

### - [ ] R5 · Evaluación `expect/actual` frente a biblioteca — `docs/evaluacion-plataforma`

- **Qué**: para cada pieza de plataforma (mapa, notificaciones y alertas, anuncios, widget, ubicación, compartir/abrir enlaces, ficheros), interfaz con implementación por plataforma (`AGENTS.md` §3, regla 5) o biblioteca multiplataforma, **en Android, iOS y web**, con pros y contras y recomendación.
- **Hecho cuando**: documento en `docs/designs/` con la decisión de cada pieza; las decisiones duraderas, a `mobiai brain save`. Solo documento, sin código.
- **Depende de**: R3 (y el resultado de iOS de R1).
- **Te toca**: aprobar cada biblioteca que se proponga.
- **Skills**: `mobiai-kmp`, `mobiai-brain`.

### - [x] R6 · GLP: investigación y modelo — `feat/glp-modelo`

- **Qué**: documentarse en fuentes fiables sobre bifuel GLP y GLP híbrido (cuándo gasta cada combustible, consumo real, depósito y autonomía) y corregir el modelo: `core/domain/Vehicle.kt`, `Consumption.kt`, `features/lpg/domain/Bifuel.kt`, `LpgAnalysis.kt`. La pantalla «¿Me conviene el GLP?» (`features/lpg/ui/`) se rehace en R8.
- **Hecho cuando**: investigación con fuentes en `docs/designs/`, modelo y motores con tests.
- **Depende de**: nada.
- **Skills**: `mobiai-mobile-brainstorming`, `mobiai-mobile-tdd`.
- **Resultado (2026-10-22)**: investigación y decisiones en `docs/designs/2026-10-22-glp-modelo-design.md`; se corrigió el consumo real de un bifuel de gasolina (veredictos falsos), y se añadieron `Vehicle.totalRangeKm` y `LpgAnalysis.Ready.tripCostFallingBack` con tests (353 en verde). «GLP híbrido» no necesita tipo propio. **Para R8**: mostrar la autonomía total y el combustible base gastado en modo GLP, ofrecer «terminar con gasolina» (repostar GLP no es obligatorio), revisar `RangeReport`, y decidir si se retira el dual-fuel diésel (sin fuente actual de que exista en España); detalle en §7 del diseño y en `docs/handoff/2026-10-22-r6-glp.md`.

### - [ ] R6b · Unidad del gas natural (GNC/GNL) — `fix/unidad-gas-natural`

Sale de R6 (diseño `docs/designs/2026-10-22-glp-modelo-design.md`, §6).

- **Qué**: los precios de GNC y GNL del Ministerio (1,8–2,2 en Madrid) parecen €/kg, pero el servicio no documenta unidades y la app los muestra como «€/L» (`Formats.kt` `formatPrice`, `core/ui/components/Price.kt`, `StationDetailContent.kt`, y los textos «cuesta X €/L menos (… € en 50 L)» de la ficha). Confirmar la unidad con una fuente oficial (Ministerio para la Transición Ecológica o una estación) y mostrar «€/kg» para GNC/GNL; decidir qué hace la comparación de la ficha con litros en estos combustibles.
- **Hecho cuando**: unidad confirmada con fuente, un test por combustible (la unidad sale del tipo de combustible, no de la UI), tests ×3, detekt y puerta de iOS en verde.
- **Depende de**: nada. Mejor antes de R8 y R9 (los textos pasan a recursos).
- **Te toca**: confirmar la unidad si no hay fuente oficial.
- **Skills**: `mobiai-mobile-tdd`.

### - [ ] R7 · Primera versión web — `feat/web` (varios PRs)

- **Qué**: lista, ficha, favoritas, coches, repostajes y ruta en el navegador; sin alertas, widget ni anuncios. Mapa según R5. Al empezar se quita la prohibición 14 de `AGENTS.md`.
- **Hecho cuando**: lo define su plan en `docs/plans/`.
- **Depende de**: R3 y R5.
- **Skills**: `mobiai-mobile-planning`, `mobiai-mobile-executing-plans-with-subagents`, `mobiai-kmp`.

### - [ ] R8 · Rediseño de la UI — varias ramas según su plan

- **Qué**: reunir apps de referencia, listar lo que hay que mejorar y rediseñar. Incluye la pantalla del GLP, el hueco en blanco de la hoja del mapa a media altura, Favoritas y alertas sin ancho máximo en tableta y resaltar en la lista la estación seleccionada (observaciones 1, 3 y 4 de `docs/verificacion/2026-10-22-android.md`) y decidir si se adopta Adaptive de Navigation 3 (`ListDetailSceneStrategy`; hoy `TwoPanes` dentro de `ExploreHost`). Tiene en cuenta la pantalla ancha del navegador.
- **Hecho cuando**: lo define su plan.
- **Depende de**: R6 y R7.
- **Te toca**: las apps o interfaces de referencia (bloquea el inicio).
- **Skills**: `mobiai-mobile-brainstorming`, `compose-ui-feel`, `adaptive`, `navigation-3`.

### - [ ] R9 · Traducción al inglés — `feat/ingles`

- **Qué**: `values-en`, las ayudas de presentación de `core/utils/Formats.kt` y las etiquetas de los enumerados (`FuelType.label`, `SortOrder.label`) a recursos (`AGENTS.md` §6).
- **Depende de**: R8 (el rediseño reescribe textos).

### - [ ] R10 · Piezas de plataforma — una rama por pieza según R5

- **Qué**: mapa multiplataforma (osmdroid / MapKit básico detrás de `StationMap`) y mapa web; alertas y anuncios en iOS.
- **Depende de**: R5, R1d (iOS ya descarga datos) y R7.
- **Te toca**: aprobar las bibliotecas.

### - [ ] R11 · Tests de UI y capturas — `test/ui-capturas`

- **Depende de**: R8 (si no, se rehacen).
- **Skills**: `testing-setup`, `mobiai-write-tests`.

---

## Aparcado hasta una release

- Quitar `fallbackToDestructiveMigration` y escribir las migraciones de Room (`core/database/AppDatabase.kt`).
- Cambiar el paquete raíz y el `applicationId` (`com.example.gasolineras`).
