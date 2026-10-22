# Plan: selección y «atrás» en tableta (R1b)

Rama: `fix/seleccion-tableta` (desde `origin/master`, sin upstream). Origen: observaciones 2 y 8 de `docs/verificacion/2026-10-22-android.md`. **Cómo se ejecutó realmente**: en línea, por la sesión principal, sin subagentes y sin las skills `mobiai-*` salvo `mobiai-mobile-verification` al cierre (había `Agent` y `Skill`; no se usaron para no multiplicar contextos fríos sobre cuatro ficheros muy acoplados y un solo Gradle compartido). Mismo reparto de tareas, TDD y un commit por tarea.

## Causa (verificada en el código; la reproducción en el emulador va en la tarea 1)

La «estación elegida» vive en **tres sitios** que no se hablan:

1. `ExploreScreenState.mapSelection` + `viewFullDetail` (`rememberSaveable`, dentro de `ExploreScreen`): marcador/tarjeta y ficha en la hoja (vertical).
2. `selection` de `ExploreHost.TwoPanes()` (`rememberSaveable`): ficha del panel derecho (horizontal).
3. Cada `rememberSaveable` se guarda con la clave de su posición en la composición. `AppNavigation` cambia de rama (`TwoPanes` / `ListPane`) con `twoPanes`, así que cada disposición tiene **su propia** pareja de estados y al volver aparece la que quedó guardada (observación 2).

«Atrás» (observación 8): `ExploreActions.stepBack` solo conoce `screen.viewFullDetail`, que en horizontal nunca se pone a `true` (la ficha vive en `TwoPanes.selection`). `HandleBack.active` tampoco la cuenta, y `DetailScreen(onBack = null)` no tiene gesto propio: la ficha del panel derecho no se cierra con atrás.

## Diseño

**Una sola selección, en el estado de la pantalla (`ExploreViewModel`)**, que ya es único y compartido entre las dos disposiciones (el de la actividad: `App` y `AppNavigation` lo resuelven fuera del `NavDisplay`).

- `StationSelection(id: String?, detailOpen: Boolean)`, modelo puro en `features/explore/domain`. Invariante: `detailOpen` implica `id != null`. Transiciones puras: `selected(id)` (un pin: marca y cierra la ficha), `detailOpened(id)` (una fila o un enlace de la ficha: marca y abre la ficha), `detailClosed()` (conserva el marcador) y `cleared()`.
- `ExploreUiState.selection` y eventos sellados `ExploreEvent.Selection` **sin conocer la disposición**: `StationSelected`, `DetailOpened`, `DetailClosed`, `SelectionCleared`. Cada perfil aplicado la vacía (hoy lo hace la UI con `resetCount`).
- `ExploreScreenState` pierde `mapSelection` y `viewFullDetail`; `TwoPanes` pierde su `selection` y su manejo de `resetCount`.
- **La disposición solo proyecta** la selección (decisión de la capa de navegación, con el indicador `detailInSheet` que ya baja desde `AppNavigation`):
  - vertical: la ficha va en la hoja si `detailOpen`; si no, la tarjeta del marcador;
  - dos paneles: el panel derecho muestra la ficha de `id` siempre que no sea nulo; la hoja izquierda conserva la lista cuando `detailOpen` (una fila no la sustituye por la tarjeta) y muestra la tarjeta si solo hay marcador.
- «Atrás»: función pura `backStep(...)` en `features/explore/ui` (usa `SheetAnchor`): panel de búsqueda → menú → **ficha** → hoja EXPANDED→HALF → HALF→PEEK → marcador. «Ficha visible» es `detailOpen` en vertical e `id != null` en dos paneles; cerrarla es `DetailClosed` en vertical y `SelectionCleared` en dos paneles (si no, el panel nunca se vería cerrarse). El orden en móvil no cambia (verificado en R1).
- `ExploreScreen` / `ListPane` dejan de recibir `onStationClick`.

## Tareas (un commit por tarea)

- [x] 1. Reproducir en la tableta (APK de `master`) las observaciones 2 y 8 y guardar la evidencia (capturas JPEG en `docs/verificacion/capturas/`).
- [x] 2. Tests de caracterización antes de tocar nada: transiciones de `ExploreScreenState` (`openDetailOf`, `closeDetail`, `reset`) y extracción mecánica de `backStep` con los tests del orden actual en móvil (panel → menú → ficha → hoja → marcador).
- [x] 3. TDD: `StationSelection` (modelo puro) y sus tests, incluidos los viajes de ida y vuelta entre disposiciones (tarjeta vertical → horizontal, ficha vertical → horizontal, ficha horizontal → vertical).
- [x] 4. TDD: `ExploreViewModel` guarda la selección (eventos, vaciado al aplicar un perfil), un test por comportamiento.
- [x] 5. TDD: `backStep` y la proyección: en dos paneles «atrás» cierra la ficha del panel derecho antes de la hoja (observación 8).
- [x] 6. Conectar la UI (`ExploreScreenState`, `ExploreActions`, `ExploreScreenContent`, `ExploreHost`, `AppNavigation`) a la selección única; quitar el estado duplicado.
- [x] 7. Verificación: tests ×3 con `--rerun-tasks`, detekt, puerta de iOS, APK debug.
- [x] 8. Comprobar en el emulador de tableta (rotación con selección y «atrás» en horizontal), capturas; apagar el emulador.
- [x] 9. Cierre: casilla R1b en `docs/hoja-de-ruta.md`, traspaso en `docs/handoff/2026-10-22-r1b-seleccion-tableta.md`.

## Evidencia de la causa (tarea 1, AVD `Tablet_Test`, APK debug de `master`)

Giro con `adb shell settings put system user_rotation 0|1` (la actividad se recrea); Madrid elegido en el buscador.

1. Horizontal: fila BALLENOIL → ficha de BALLENOIL en el panel derecho ([01](../verificacion/capturas/r1b-01-base-horizontal-ballenoil.jpg)).
2. Giro a vertical: ni tarjeta ni ficha de BALLENOIL, la lista sin selección ([02](../verificacion/capturas/r1b-02-base-vertical-tras-girar.jpg)).
3. Vertical: fila PLENERGY → ficha en la hoja ([03](../verificacion/capturas/r1b-03-base-vertical-plenergy.jpg)).
4. Giro a horizontal: el panel derecho vuelve a mostrar **BALLENOIL**, no PLENERGY ([04](../verificacion/capturas/r1b-04-base-horizontal-tras-girar.jpg)). Son dos selecciones independientes (observación 2 confirmada).
5. Atrás con la ficha abierta en horizontal: 1.ª pulsación, la hoja izquierda baja a «peek» ([05](../verificacion/capturas/r1b-05-base-atras-1.jpg)); 2.ª pulsación, la app sale al lanzador con la ficha aún abierta ([06](../verificacion/capturas/r1b-06-base-atras-2.jpg)). Observación 8 confirmada: ningún paso de «atrás» cierra la ficha del panel.

De paso, la captura 03 reproduce la observación 5 (R4): «BALLENOIL a 6,6 km cuesta 0,000 €/L menos (0,00 € en 50 L)» en la ficha de PLENERGY (mismo precio, 1,619).

## Evidencia del arreglo (tarea 8, mismo AVD, APK debug de la rama)

1. Horizontal: fila BALLENOIL → ficha en el panel y pin marcado ([11](../verificacion/capturas/r1b-11-fix-horizontal-ballenoil.jpg)).
2. Giro a vertical: la ficha de BALLENOIL pasa a la hoja ([12](../verificacion/capturas/r1b-12-fix-vertical-tras-girar.jpg)). «Atrás» la pliega a la tarjeta ([13](../verificacion/capturas/r1b-13-fix-vertical-atras-tarjeta.jpg), mismo orden que en móvil).
3. Giro a horizontal con solo la tarjeta: el panel derecho muestra esa estación, no «Elige una gasolinera» ([14](../verificacion/capturas/r1b-14-fix-horizontal-tarjeta-a-panel.jpg)).
4. «Atrás» en horizontal: la 1.ª pulsación cierra la ficha y la tarjeta (el panel vuelve a «Elige…», [15](../verificacion/capturas/r1b-15-fix-horizontal-atras-1.jpg)); la 2.ª baja la hoja a «peek» ([16](../verificacion/capturas/r1b-16-fix-horizontal-atras-2.jpg)).
5. Horizontal: fila PLENERGY → giro a vertical: la hoja muestra **PLENERGY** ([17](../verificacion/capturas/r1b-17-fix-vertical-plenergy-desde-horizontal.jpg)); vuelta a horizontal: el panel muestra PLENERGY ([18](../verificacion/capturas/r1b-18-fix-horizontal-plenergy-tras-girar.jpg)). Con la ficha abierta: 1.ª atrás cierra la ficha ([19](../verificacion/capturas/r1b-19-fix-horizontal-ficha-atras-1.jpg)), 2.ª baja la hoja, 3.ª sale de la app (comprobado con `dumpsys`).
6. Horizontal: un toque en un pin marca la estación, pone su tarjeta en la hoja y su ficha en el panel ([20](../verificacion/capturas/r1b-20-fix-horizontal-pin.jpg)).
Sin `FATAL EXCEPTION` en `logcat` durante la sesión.

## Decisiones tomadas sin el usuario (fáciles de revertir)

1. **Dónde vive la selección.** A) `ExploreViewModel` (elegida): único para las dos disposiciones y para Android e iOS, sin código de plataforma, probable con fakes, y los reinicios por perfil quedan en un solo sitio. Contra: no sobrevive a la muerte del proceso (hoy tampoco: el contador de reinicios no coincide y la ficha restaurada se cierra). B) Un estado `rememberSaveable` subido a `AppNavigation`: sobrevive a la muerte del proceso, pero es estado de UI sin test posible en `commonTest` (no hay pruebas de Compose) y hay que pasarlo por la navegación. C) Una ruta de Navigation 3 por estación: «atrás» sería natural, pero es una reescritura de la navegación (R8) y cada selección apilaría una entrada. Recomendada: A.
2. **Qué ve el panel derecho con una estación solo marcada** (tarjeta en vertical, sin ficha abierta). A) Su ficha (elegida): es el síntoma literal de la observación 2 («Elige una gasolinera» tras rotar con una estación en vista previa) y deja una sola selección. Contra: en horizontal, tocar un pin abre también la ficha en el panel (antes solo ponía la tarjeta en la hoja). B) Seguir vacío hasta pulsar «Ver ficha»: no cambia el toque en un pin, pero deja el síntoma. Recomendada: A.
