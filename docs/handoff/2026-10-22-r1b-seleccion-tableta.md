# Traspaso: selección y «atrás» en tableta (R1b)

Fecha: 2026-10-22. Rama: `fix/seleccion-tableta` (desde `origin/master` `4e49813`, **sin upstream y sin `push`**). Plan: `docs/plans/2026-10-22-seleccion-tableta.md` (todas las casillas marcadas, con la evidencia de antes y después). Decisión duradera guardada con `mobiai brain save` en `.mobiai/brain/memories/decisions.md`.

## Estado

- **R1b hecho y marcado** en `docs/hoja-de-ruta.md`.
- La selección de estación es **una sola** (`StationSelection(id, detailOpen)`, `features/explore/domain`) y vive en `ExploreViewModel` (`ExploreUiState.selection`, eventos `ExploreEvent.StationSelected / DetailOpened / DetailClosed / SelectionCleared`; cada perfil aplicado la vacía). `ExploreScreenState` y `TwoPanes` ya no guardan selección.
- La disposición solo la proyecta (`features/explore/ui/ExploreSelectionView.kt`, con el `detailInSheet` que baja `AppNavigation`): vertical → ficha en la hoja si `detailOpen`, si no tarjeta; dos paneles → el panel derecho muestra la estación seleccionada, la hoja izquierda conserva la lista (o la tarjeta de un pin).
- «Atrás» (`features/explore/ui/BackStep.kt`, función pura `backStep`): panel de búsqueda → menú → **ficha visible** → hoja EXPANDED→HALF → HALF→PEEK → marcador. La ficha se cierra con `DetailClosed` en la hoja (queda la tarjeta) y con `SelectionCleared` en el panel. El orden en móvil no ha cambiado.
- Verificación: 378 tests en verde ×3 con `--rerun-tasks` (línea base 341, +37), `:shared:detekt`, puerta de iOS (`compileKotlinIosSimulatorArm64`, `compileKotlinIosArm64`, `compileIosMainKotlinMetadata`, `compileTestKotlinIosSimulatorArm64`) y `:androidApp:assembleDebug`. Emulador de tableta: antes (`r1b-01` a `r1b-06`) y después (`r1b-11` a `r1b-20`) en `docs/verificacion/capturas/`.
- Commits locales (todos sobre `origin/master`): `git log --oneline origin/master..HEAD`.

## Decisiones tomadas sin el usuario (revertibles; detalle en el plan)

1. La selección vive en el ViewModel (no un `rememberSaveable` subido a `AppNavigation` ni una ruta por estación). No sobrevive a la muerte del proceso, como antes (el contador de reinicios ya cerraba la ficha restaurada).
2. En dos paneles el panel derecho muestra la ficha de **cualquier** estación seleccionada: un toque en un pin la abre además de poner la tarjeta en la hoja (antes solo la tarjeta). Alternativa (B): que el panel solo muestre la ficha tras «Ver ficha»; deja el síntoma «Elige una gasolinera» tras rotar con una estación en vista previa. Revertir es cambiar `paneDetailId` (`ExploreSelectionView.kt`) a `if (detailInSheet || !detailOpen) null else id` y ajustar sus tests.

## Problemas abiertos

- **Los cambios de código solo existen en esta rama.** `docs/hoja-de-ruta.md` también lo editan otras ramas en paralelo (R1c, R1d, R1e, R6): habrá conflictos de texto al integrar, en las casillas.
- iOS: `HandleBack` es un no-op (`Extras.ios.kt`), así que en iOS el panel derecho no se cierra con «atrás» ni hay otro gesto o botón. Lo cubre R8 (rediseño) o un botón de cierre en el panel; no se ha probado la rotación en iOS con la selección nueva (el cambio de tamaño en iOS no recrea la actividad; la selección vive en el ViewModel, así que no debería depender de ello). Pendiente de comprobar con el `.ipa`.
- La captura `r1b-03` y `r1b-18` reproducen la observación 5 de R1 («cuesta 0,000 €/L menos» cuando dos estaciones tienen el mismo precio): evidencia para R4.
- Texto fijo «Elige una gasolinera de la lista para ver su ficha.» en `ExploreHost.kt` (`core/navigation`): `ArchitectureTest` no lo vigila ahí, pero va contra `AGENTS.md` §6; pasarlo a recursos al tocar el fichero en R8.
- Un test de `ExploreViewModelCharacterizationTest` falló una vez con `UncaughtExceptionsBeforeTest` en la primera pasada (no se repitió en 5 pasadas completas más); si reaparece, mirar si alguna corrutina de un test anterior sobrevive a su `tearDown`.
- Observaciones 1, 3 y 4 de R1 (hueco con la hoja a media altura, favoritas sin ancho máximo, lista sin resaltar la seleccionada) siguen abiertas (R8). Con la selección única, resaltar la fila de `selection.id` en la lista ya es fácil.

## Siguiente paso exacto

1. Revisar la rama con `git log --oneline origin/master..HEAD` y, solo con orden del usuario, integrarla con `mobiai-create-pr`.
2. Siguiente bloque sin marcar de `docs/hoja-de-ruta.md` cuyas dependencias estén en `master` (R1c, R1d, R1e, R2, R4, R6 van en paralelo), en rama nueva desde `origin/master`.

## Skills sugeridas

- `mobiai-mobile-verification` y `mobiai-mobile-finishing-branch` (cierre), `mobiai-create-pr` (solo con orden del usuario), `adaptive` y `navigation-3` si se rehace la zona en R8, `mobiai-ios-device` para comprobar la rotación con la selección en iOS.
- Recordatorio duradero (en `.mobiai/brain/memories/testing.md`): los nombres de test con coma compilan en JVM pero rompen `compileTestKotlinIosSimulatorArm64`; pasar la puerta de iOS tras escribir tests.

## Entorno local

- Emulador `Tablet_Test` apagado (`adb emu kill`). `local.properties` copiado de la raíz al worktree (ignorado por git).
