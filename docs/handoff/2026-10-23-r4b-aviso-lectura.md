# Traspaso: aviso visible de lectura de Room (R4b)

Fecha: 2026-10-23. Rama: `fix/aviso-lectura-room` (desde `origin/master` `6cd2c3e`, **sin upstream y sin `push`**). Plan: `docs/plans/2026-10-23-aviso-lectura-room.md` (decisiones D1–D4 con pros y contras; aprobado por el usuario con las recomendadas). Decisión duradera guardada con `mobiai brain save` (`.mobiai/brain/memories/decisions.md`).

## Estado

Hecho. Cuatro commits de código, uno por tarea del plan, más `c1e3b1d` (retoques de la revisión final: banner sin `lastError`, KDoc de `StorageFailure` y `StorageReads`, aserción de limpieza del token y renombre de un test) y el de documentación:

| Commit | Qué |
|---|---|
| `61345c8` | `AppError.StorageReadFailure`, puerto `StorageReads`, `ReadFailureMonitor` y `reading(what, monitor, fallback)`: tras un fallo ya no termina, ofrece la reserva una sola vez y espera `retry()` para volver a leer |
| `5e18d18` | Los tres repositorios (favoritas, repostajes, coches) reciben el monitor; `StorageReadsModule` lo enlaza como `StorageReads`; KDoc de los contratos |
| `1e60b6a` | `StorageBannerViewModel` (`core/ui`, solo `onEvent`, estado `AppError?`) |
| `00bea19` | `StorageReadBanner` (sin estado) y `StorageBannerOverlay` en `App.kt`: tarjeta flotante abajo, con `motionScheme` |

- Tests de host: **442** en verde (416 de `master` + 26 nuevos), ×3 con `--rerun-tasks`; detekt, puerta de iOS y `assembleDebug` en verde.
- Nuevos tests: `ReadFailureTest` (11), `ReadFailureMonitorTest`, `RepositoryReadRecoveryTest` (reintento correcto, fallo repetido, dos repositorios con un monitor, siembra de coches repetida), `StorageBannerViewModelTest` (8, con integración sobre el monitor real) y `StorageReadsWiringTest`.
- **Turbine no está en el proyecto** (aunque `AGENTS.md` lo nombra): los tests recogen con `backgroundScope.launch(UnconfinedTestDispatcher(testScheduler))` en una lista. Añadirlo requiere confirmación expresa.

## Problemas abiertos

0. **Decisiones que le tocan al usuario (salidas de la revisión final, no aplicadas):**
   - **I1 (decidida el 2026-10-23: se deja como está y se resuelve en R8, anotado en su bloque de la hoja de ruta).** El banner tapa los snackbars de error de escritura.** Banner y `SnackbarHost` de las pantallas están abajo y centrados; con la base rota fallan a la vez la lectura (banner) y cualquier escritura (snackbar con `error_storage`), y el snackbar queda bajo la tarjeta opaca. Opciones: (A) publicar la altura del banner (`CompositionLocal` o `WindowInsets` extra) y sumarla al padding de los `SnackbarHost`; (B) mover el banner arriba (tapa el buscador de Explorar); (C) un «Ocultar» en el banner. Recomendada: A (no tapa nada y no pierde el aviso de escritura), a coste de tocar ~7 pantallas, que R8 va a rehacer, así que también es razonable esperar a R8.
   - **I2. El editor puede «guardar» en silencio sobre el coche de reserva.** Con la base rota el usuario abre el editor del coche de reserva (`unreadable`), pulsa «Reintentar» y funciona: llegan los coches reales con otros ids; al guardar, `ProfileDao.replace` no encuentra el id y no hace nada, y el editor se cierra como guardado (`ProfileEditorViewModel.kt:161`, `:196-199`, `ProfileDao.kt:69`). Antes de R4b la reserva duraba toda la sesión y la escritura fallaba con `StorageFailure`. Arreglo mínimo: que `refresh`/`refreshAndActivate` lancen `AppError.StorageFailure` si el id ya no existe (cambia el contrato «no hace nada si ya no existe»), o que el editor se cierre/avise cuando `profiles.profiles` deje de contener `original.id`. Caso raro (base rota que se arregla con el editor abierto).

1. **Sin verificar en dispositivo**: apariencia del banner, si tapa el FAB o la hoja del mapa de Explorar, y el teclado abierto. Posición abajo = decisión D4-A; si estorba, «Ocultar» o moverlo arriba es un cambio pequeño.
2. **Sin probar con una base corrupta real**: los tests simulan el fallo con DAO falsos. Prueba manual: sobrescribir `gasolineras.db` con basura, arrancar, comprobar banner → arreglar el fichero → «Reintentar».
3. **Sin indicador de «reintentando»**: si el fallo persiste, pulsar «Reintentar» no cambia nada visible.
4. Con la base ilegible el coche de reserva no se guarda: editarlo sigue fallando con el error de escritura (`error_storage`), como antes.
5. **Flake preexistente, no causado por R4b**: `ExploreViewModelCharacterizationTest` falló dos veces con `UncaughtExceptionsBeforeTest` en la primera ejecución sin `--rerun-tasks` (PC con carga); no se reprodujo en 12 iteraciones ni en `master`. Causa probable (por lectura): `SeededRepository` usa E/S real en `Dispatchers.Default` y el `tearDown` borra el directorio con trabajo en vuelo. Arreglo propuesto, aparte de R4b: inyectar un dispatcher de test en el repositorio sembrado y esperar el trabajo antes de borrar. Si vuelve a salir, guardar el XML de `shared/build/test-results/` antes de relanzar.
6. Higiene menor: `StorageBannerViewModelTest` no cancela `viewModelScope` en `tearDown` (el `stateIn` deja un temporizador de 5 s); inofensivo hoy.
7. Solapes al integrar: toca `App.kt` y `AppErrorExt.kt` (R3, R8) y `strings.xml`; no toca `Consumption.kt`, `LpgAnalysis.kt` ni los modelos de combustible (R6b).

## Siguiente paso exacto

1. Revisar el diff: `git diff origin/master...HEAD --stat`.
2. Probar los puntos 1 y 2 en el emulador si se quiere dejar evidencia.
3. La sesión coordinadora integra en serie (`mobiai-create-pr` / `mobiai-mobile-finishing-branch`); **no se ha hecho `push`**.
4. Siguiente bloque sin marcar según `docs/hoja-de-ruta.md`.

## Skills sugeridas

`mobiai-android-device` (puntos 1 y 2), `compose-ui-feel` (si se retoca el banner), `mobiai-create-pr` y `mobiai-mobile-finishing-branch` al integrar.
