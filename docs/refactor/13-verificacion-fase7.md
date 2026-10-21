# Verificación de la Fase 7 — Funcionalidades una a una (2026-10-20)

> Rama `refactor/arquitectura-kmp`. Objetivo: cada funcionalidad con contenedor + contenido sin estado, ViewModel con `uiState` y solo `onEvent`, lógica en motores puros, componentes en su nivel, textos en recursos y tests de ViewModel con fakes. Orden: `settings` → `favorites` → `garage` (resumen, repostajes, editor de coche) → `lpg` → `route`.

## Qué se ha hecho (un commit por funcionalidad)

| Funcionalidad | Detalle |
|---|---|
| `settings`, `favorites`, `garage` (resumen) | Ver commits `2f8aac1`, `f773637`, `d38b5ba`: `SettingsViewModel`, `FavoritesViewModel`, `GarageViewModel` + `garageSummary` puro |
| `garage` · repostajes | `RefuelsViewModel` (`NewRefuelOpened`, `AmountChanged`, `PriceChanged`, `LitersChanged`, `NewRefuelSaved`, `RefuelDeleted`…). El formulario es `RefuelDraft` (puro: importe, precio y litros se calculan entre sí) y las estadísticas `refuelStats`. Componentes `RefuelRow`, `RefuelStatsSection`, `NewRefuelSheet`. `Refuel.id` pasa a `String` generado por `IdGenerator` (la regla prohíbe marcas de tiempo como id) |
| `garage` · editor de coche | `ProfileEditorViewModel(profileId, startBifuel)`: borrador, confirmaciones de descartar/borrar y `finished` como estado; la pantalla sale sola al terminar (sin el `once{}` anti doble toque: el ViewModel ignora eventos tras `finished`). Componentes `VehicleSection`, `BifuelSection`, `SliderRow`, `ProfileForm`, diálogos. Guardar/borrar/activar ya no están en `App.kt` |
| `lpg` | `LpgViewModel` (posición, radio, trayecto, consumo real). Motor puro `lpgOptions` / `lpgConsumptions` / `lpgAnalysis` (ganador, empate, ahorro del trayecto, paradas de GLP). Componentes `LpgVerdict`, `LpgFuelCard`, `LpgTripCard`, `LpgConsumptionsCard`, `LpgNotice` |
| `route` | `RouteViewModel` (`RouteEvent`, `uiState` con el coche activo). Motor puro `rangeReport` (tramos peligrosos, sin estaciones, autonomía) y `priceBands` (cuartiles, compartido en `core/domain`). Componentes `PlaceField`, `PlaceSuggestions`, `RouteSummary`, `RangeSection`, `RouteRow`, `RouteResultSection`, mensajes |

## Decisiones de la tanda

- `ProfilesRepository` y `RefuelsRepository` pasan a `core/domain`: los usan varias funcionalidades (garage, lpg, route, explore) igual que sus modelos.
- `FuelRow` (selector de combustible) y `RADII_KM` salen de `explore` a `core/ui/components` y `core/domain`.
- `SwitchRow.description` es opcional.
- El borrador del editor vive en el ViewModel: sobrevive a la rotación pero **no** a que el sistema mate el proceso (antes `rememberSaveable` con JSON). Se retoma con Navigation 3 y `SavedStateHandle` (Fase 8) si merece la pena.
- `LpgViewModel` guarda en caché las opciones por (descarga, posición, radio, combustible): arrastrar el deslizador de kilómetros no recalcula distancias.
- Textos con `%`: en recursos de Compose solo se sustituyen `%1$s`/`%1$d`; un `%` suelto sale tal cual (comprobado en el emulador: «36 % menos»).

## Puertas

| Puerta | Resultado |
|---|---|
| `./gradlew :shared:testAndroidHostTest` | **272 tests, 0 fallos**; tres ejecuciones completas seguidas con `--rerun-tasks` en verde |
| `:shared:detekt` (línea base sin ampliar con código nuevo), `:androidApp:assembleDebug`, compilación de iOS (4 tareas) | OK |
| `AppModuleGraphTest` | `verify()` con `Boolean` como parámetro de ejecución de `ProfileEditorViewModel` |
| Emulador (Pixel 9a, instalación limpia) | Mi coche, Mis repostajes (alta de un repostaje: 30 € a 1,50 €/L → 20,00 L, gasto del mes y aviso «Faltan dos llenados con km»), editor (diálogo de descartar, guardar con GLP y reflejo en Mi coche), comparativa GLP (veredicto, tarjetas, trayecto, consumos) y ruta Madrid → Toledo con mapa y lista: todo igual que antes |

## `ArchitectureTest`

Salen de la lista conocida: `garage → explore` (`FuelRow`, `RADII_KM`), `route → explore` (`FuelRow`, `LocationState`) y `lpg → explore` (`LocationState`). Quedan 22 entradas: 7 `runCatching` de lectura de ficheros (Room, Fase 9), `core → features` (rutas y alertas), `data → platform` y los cruces `explore ↔ stationdetail/favorites` (Fase 8).

## Pendiente y hallazgos

- `App.kt` aún pasa `deps.history/favorites/refuels/profiles` a Explore, la ficha y la barra de perfiles: desaparece con la Fase 8 (`AppDependencies`).
- `RouteRow` y las filas de Explore repiten la lógica del punto de apertura (verde/ámbar/rojo); se unifica al dividir Explore.
- `rememberModalBottomSheetState` (obsoleta) sigue en `NewRefuelSheet`; se corrige antes de `allWarningsAsErrors`.
- Quedan literales en español fuera de recursos en `explore`, `stationdetail`, `core/ui` y `core/theme` (`labelOf`, `SortOrder.label`, `FuelType.label`, `openingText`…).
- No probado: iOS en dispositivo, el workflow `ios.yml`, el widget y el banner, y el worker de alertas con una bajada de precio real.
