# Hoja de ruta tras el refactor

Orden acordado el 2026-10-22 para lo pendiente después del refactor de arquitectura (PR #3). Cada bloque es **una rama desde `origin/master` y un PR**, pensado para una sesión de Claude que empieza sin contexto y termina con el PR listo.

## Cómo se usa en cada sesión

1. **Al empezar**: leer `AGENTS.md` y este fichero. Coger el **primer bloque sin marcar cuyas dependencias estén integradas en `master`**. Si en «Te toca» hay una decisión, preguntarla antes de tocar código (una pregunta cada vez, con pros y contras y la recomendada, `AGENTS.md` §1).
2. **Rama**: `git switch -c <rama> origin/master` y `git branch --unset-upstream` (para que un `push` no vaya a `master`).
3. **Durante**: un commit por paso. Si sale trabajo nuevo que no cabe en el bloque, se añade aquí como bloque nuevo en el sitio que le toque, no se mete en el PR.
4. **Al terminar**: en la misma rama, marcar la casilla del bloque (`- [x]`) y anotar en una línea el resultado o lo que cambia para los siguientes. Verificación según `AGENTS.md` §7, PR con `mobiai-create-pr` cuando el usuario lo pida, y proponer seguir en una sesión nueva.
5. Los bloques grandes (R7, R8, R10) empiezan con un plan en `docs/plans/` que los divide en varios PRs; ese plan se ejecuta con subagentes (`AGENTS.md` §1).

**En paralelo** (no tocan los mismos ficheros): R1, R1b, R2 y R4 pueden ir a la vez (R1b mejor antes de R8); R6 en cualquier momento.

---

## Bloques

### - [ ] R1 · Verificación en dispositivos — `test/verificacion-dispositivos`

- **Qué**: probar en el emulador la notificación de bajada de precio y `AlertsWorker`, el widget, el banner de anuncios y la hoja del mapa en tableta (nada de esto se ha ejecutado tras el refactor). Generar el `.ipa` con `.github/workflows/ios.yml` e instalarlo: cascada de «atrás» de Navigation 3 (CMP-9338), Room y transiciones.
- **Hecho cuando**: resultado documentado en `docs/verificacion/` con capturas. Los fallos pequeños se arreglan aquí (con test); los grandes pasan a bloques nuevos. Si la navegación falla en iOS, el plan B (mantener `navigation-compose` solo allí) es un bloque propio, `fix/navegacion-ios`, justo después de este.
- **Depende de**: nada.
- **Te toca**: lanzar el workflow de iOS (gasta minutos de macOS) e instalar el `.ipa` con Sideloadly.
- **Skills**: `mobiai-android-device`, `mobiai-mobile-verification`.

### - [ ] R1b · Selección y «atrás» en tableta — `fix/seleccion-tableta`

Sale de R1 (observaciones 2 y 8 de `docs/verificacion/2026-10-22-android.md`).

- **Qué**: (a) la estación elegida no se traslada al rotar o cambiar de tamaño de ventana: hay una selección en vertical y otra en horizontal, y al volver aparece la anterior; (b) en horizontal con la ficha abierta, «atrás» no la cierra: la tercera pulsación sale de la app con la ficha aún abierta. Probable causa común: el estado de selección vive por escena en `ExploreHost` / `TwoPanes` y no en el estado de la pantalla. Las decisiones por tamaño de ventana siguen solo en la capa de navegación/escenas (`AGENTS.md` §6).
- **Hecho cuando**: una sola selección que sobrevive a la rotación, «atrás» cierra primero la ficha y después la hoja, con tests de caracterización antes del arreglo y un test por comportamiento; tests ×3 con `--rerun-tasks`, detekt y puerta de iOS en verde.
- **Depende de**: nada. Mejor antes de R8, que rediseña esa misma zona.
- **Te toca**: decidir qué cierra «atrás» en dos paneles (la ficha antes que la hoja de la lista, o salir) si no es obvio al reproducirlo.
- **Skills**: `mobiai-mobile-debugging`, `mobiai-mobile-tdd`, `navigation-3`, `adaptive`.

### - [ ] R2 · Revisar las dependencias nuevas — `chore/revisar-dependencias`

- **Qué**: las que entraron con el refactor (lista en `docs/refactor/17-descripcion-pr.md`, «Dependencias nuevas»). Navigation 3 y DataStore van en rc y detekt en alfa: comprobar en la fuente oficial si hay estable y subir si procede. Anotar **qué targets publica cada una** (en especial web: `wasmJs`/`js`), que lo necesita R3.
- **Hecho cuando**: versiones al día en `gradle/libs.versions.toml`, tests, detekt y puerta de iOS en verde, tabla de soporte por plataforma en el PR. Cierra la casilla pendiente del PR #3.
- **Depende de**: nada.
- **Te toca**: aprobar cada cambio de versión mayor.
- **Skills**: `mobiai-kmp`, `mobiai-android-build`.

### - [ ] R3 · Spike web — `spike/web`

- **Qué**: añadir el target `wasmJs` a `:shared` y ver qué no compila: Room 3 (Google anunció soporte web en 3.0; no confirmado en 3.0.3), DataStore (OPFS en las alfa de 1.3.0), Navigation 3, Koin y su plugin de compilador, el motor de Ktor para web, la caché en ficheros (`AppDirectories`). Las APIs remotas (Ministerio, Photon, OSRM, teselas del IGN) ya responden con `Access-Control-Allow-Origin: *`.
- **Hecho cuando**: informe en `docs/refactor/` (o `docs/spikes/`) con qué funciona, qué falta y la propuesta para cada pieza. El target se queda en el PR solo si compila sin ensuciar el resto; si no, el PR es solo el informe.
- **Depende de**: R2.
- **Te toca**: aprobar los artefactos nuevos que hagan falta (§2).
- **Skills**: `mobiai-kmp`.

### - [ ] R4 · Flecos del refactor — `fix/flecos-refactor`

Tres arreglos pequeños e independientes, un commit con test cada uno:

- **Lecturas de Room que fallen** (base corrupta, disco lleno): hoy no se capturan y la app se cae.
- **Borrador del editor de coche**: no sobrevive a que el sistema mate el proceso.
- **Comparación de la ficha**: usa las estaciones del mismo combustible, no la lista filtrada. En R1 se vio en tableta el texto «cuesta 0,000 €/L menos (0,00 € en 50 L)» en la ficha (observación 5, sin captura): reproducirlo y capturarlo antes de arreglar.
- **Hecho cuando**: los tres con su test, tests ×3 con `--rerun-tasks` y puerta de iOS en verde.
- **Depende de**: nada.
- **Te toca**: decidir qué se muestra si falla una lectura (estado de error o seguir con lo último) y qué conjunto compara la ficha.
- **Skills**: `mobiai-mobile-tdd`.

### - [ ] R5 · Evaluación `expect/actual` frente a biblioteca — `docs/evaluacion-plataforma`

- **Qué**: para cada pieza de plataforma (mapa, notificaciones y alertas, anuncios, widget, ubicación, compartir/abrir enlaces, ficheros), interfaz con implementación por plataforma (`AGENTS.md` §3, regla 5) o biblioteca multiplataforma, **en Android, iOS y web**, con pros y contras y recomendación.
- **Hecho cuando**: documento en `docs/designs/` con la decisión de cada pieza; las decisiones duraderas, a `mobiai brain save`. Solo documento, sin código.
- **Depende de**: R3 (y el resultado de iOS de R1).
- **Te toca**: aprobar cada biblioteca que se proponga.
- **Skills**: `mobiai-kmp`, `mobiai-brain`.

### - [ ] R6 · GLP: investigación y modelo — `feat/glp-modelo`

- **Qué**: documentarse en fuentes fiables sobre bifuel GLP y GLP híbrido (cuándo gasta cada combustible, consumo real, depósito y autonomía) y corregir el modelo: `core/domain/Vehicle.kt`, `Consumption.kt`, `features/lpg/domain/Bifuel.kt`, `LpgAnalysis.kt`. La pantalla «¿Me conviene el GLP?» (`features/lpg/ui/`) se rehace en R8.
- **Hecho cuando**: investigación con fuentes en `docs/designs/`, modelo y motores con tests.
- **Depende de**: nada.
- **Skills**: `mobiai-mobile-brainstorming`, `mobiai-mobile-tdd`.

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
- **Depende de**: R5, R1 (iOS en marcha) y R7.
- **Te toca**: aprobar las bibliotecas.

### - [ ] R11 · Tests de UI y capturas — `test/ui-capturas`

- **Depende de**: R8 (si no, se rehacen).
- **Skills**: `testing-setup`, `mobiai-write-tests`.

---

## Aparcado hasta una release

- Quitar `fallbackToDestructiveMigration` y escribir las migraciones de Room (`core/database/AppDatabase.kt`).
- Cambiar el paquete raíz y el `applicationId` (`com.example.gasolineras`).
