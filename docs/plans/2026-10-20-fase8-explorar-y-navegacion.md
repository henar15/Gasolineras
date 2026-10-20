# Fase 8 — Explorar, ficha de estación y Navigation 3 · Plan detallado

> Desarrolla la Fase 8 del plan maestro (`2026-10-19-refactor-arquitectura.md`). Mismas reglas: TDD (los movimientos mecánicos se verifican con los tests existentes), un commit por tanda, puertas completas al cerrar cada tanda (`:shared:detekt :shared:testAndroidHostTest`, iOS ×4, `:androidApp:assembleDebug`) y revisión en el emulador cuando cambie la interfaz.

**Punto de partida (medido):** `ExploreViewModel` 609 líneas con 25 funciones públicas, estado repartido en cuatro flujos (`uiState`, `search`, `suggestions`, `resets`) y trabajo asíncrono en `init`; `ExploreScreen` 1.659 líneas con un composable de ~700 (mapa, hoja de tres anclas, cabecera, pastilla de área, menú, filtros, perfiles); `App.kt` coordina perfiles, repostajes, minuto y retorno al perfil «desde fuera»; la ficha (`DetailScreen`, `StationDetailContent` 734 líneas) depende de `ExploreViewModel` y de `ExploreUiState`; 22 excepciones en `ArchitectureTest` (12 de ellas son de esta fase).

**Objetivo:** Explorar y la ficha con el mismo patrón que el resto (ViewModel con `onEvent` + `uiState`, motores puros, contenedor + contenido + componentes, textos en recursos), la ubicación y la exploración compartidas por contrato (no por un ViewModel compartido), y navegación con Navigation 3. Sin cambiar el comportamiento visible.

## Decisiones de diseño (ya tomadas en el plan maestro; aquí se concretan)

| Tema | Decisión |
|---|---|
| Modelos compartidos | `LocationState`, `StationItem` y `ProvincialAverage` pasan a `core/domain` (los usan Explorar, ficha y mapa). `Suggestions` se queda en Explorar |
| Motores puros | `features/explore/domain`: filtrar/ordenar/coste real/ahorro (`explore(...)`), carga de área (`loadArea`, descripción como valor, no como texto), centro de búsqueda, sincronización de perfil (`profileChange`), marcas, medias provinciales, sugerencias |
| Ubicación | `LocationRepository` (interfaz en `core/domain`, implementación en memoria en `core/data`, `single` de Koin): estado `StateFlow<LocationState>`, `onRequested()`, `onResult(...)`. Explorar, ruta, GLP y ficha la leen; ya no viaja por parámetros |
| Ficha | `StationDetailViewModel(stationId)`: la estación sale de `StationRepository.knownStation`; «a mi alrededor» y la media provincial se calculan con las estaciones conocidas del mismo combustible; combustible inicial y coche, de la navegación y del perfil activo. Deja de leer `ExploreUiState` |
| Explorar y el exterior | El ViewModel de Explorar lee `ProfilesRepository` y `RefuelsRepository` (adiós a `LaunchedEffect`s de `App.kt`); recibe `MinuteChanged` y `ReturnedToApp` de la pantalla. Nada de trabajo en `init`: `ScreenOpened` arranca los colectores una sola vez |
| Mapa | `StationsMap` ya es el contrato (puntos, usuario, ruta, selección, cámara). Se documenta y se deja como está; el cambio de biblioteca de mapa queda fuera |
| Navegación | Navigation 3 (`navigation3` 1.2.0-rc01, `adaptive-navigation3` 1.3.0, `lifecycle-viewmodel-navigation3`), ya aprobada y probada en el spike de la Fase 3. Se hace **al final**, con la puerta de iOS; plan B si la cascada de atrás falla en el `.ipa`: mantener `navigation-compose` en iOS |

## Tandas

| # | Tanda | Contenido | Verificación |
|---|---|---|---|
| 8.1 | Modelos y motores puros | Mover los tres modelos a `core/domain`; crear `explore/domain` con los motores y mover sus tests (`BuildUiStateTest`, `LoadAreaTest`, `AreaTest`, `ProfileChangeTest`, `SearchTest`); `describeLoadArea` devuelve un valor (`AreaDescription`) y la interfaz lo formatea con recursos | Tests existentes en verde, puertas |
| 8.2 | `LocationRepository` y `ExploreViewModel` | Tests de `LocationRepository` y `ExploreViewModel` con `onEvent`; un único `uiState` (texto, sugerencias y `resetCount` dentro); perfiles, repostajes y minuto leídos por el ViewModel; `ScreenOpened` sustituye al `init`; caracterización de Explorar intacta | Caracterización + tests nuevos; emulador: lista, filtros, búsqueda, perfil |
| 8.3 | `ExploreScreen` en piezas | Contenedor + `ExploreScreenContent`; estado de la pantalla en un *state holder* (`ExploreScreenState`: selección, hoja, cámara, área pendiente, `rememberSaveable`); componentes: `SearchHeader`, `SuggestionsPanel`, `SearchAreaPill`, `StationsSheetContent`, `StationCard`, `ExploreFabMenu`, `FiltersSheet`; textos a recursos | Emulador (mapa, hoja, FAB, filtros, búsqueda, pastilla de área) |
| 8.4 | Ficha | `StationDetailViewModel` con motor de comparación (`around`, `cheapest`, `average`); `StationDetailContent` partido (cabecera, comparación, evolución, resto de combustibles, referencia); textos a recursos; quita las excepciones `stationdetail → explore` y `explore → stationdetail` | Tests del motor y del ViewModel; emulador (ficha en hoja y a pantalla completa, favorita, ruta, GLP) |
| 8.5 | Navigation 3 | Rutas `@Serializable : NavKey`, `NavDisplay` con los dos decoradores, escenas adaptativas (lista-ficha) en lugar de `TwoPanes`, `AppDependencies` desaparece, `App.kt` solo compone; se quita `navigation-compose` | Tests, puertas, emulador (atrás, rotación, tableta); iOS: solo compila — la cascada de atrás se prueba en el `.ipa` |
| 8.6 | Cierre | Verificación en `docs/refactor/14-verificacion-fase8.md`, plan maestro, `ArchitectureTest` sin excepciones de esta fase, `AGENTS.md` | Tres pasadas con `--rerun-tasks`, puertas |

## Riesgos

| Riesgo | Mitigación |
|---|---|
| `ExploreScreen` no tiene tests de interfaz: un movimiento puede romper animaciones de la hoja | Mover sin reescribir lógica; el *state holder* conserva las mismas variables y orden de efectos; emulador tras cada pieza |
| Cambios de comportamiento al pasar la sincronización de perfil al ViewModel | La caracterización (`ExploreViewModelCharacterizationTest`) y `ProfileChangeTest` se ejecutan antes y después; se añaden casos de retorno a la app |
| Cascada de atrás de Navigation 3 en iOS | Última tanda; plan B documentado |
| Detalle que antes veía los resultados filtrados de Explorar | La comparación pasa a usar las estaciones conocidas del mismo combustible; se anota la diferencia (ya no depende de los filtros de la lista) |

## Fuera de esta fase

Migración del mapa a una biblioteca multiplataforma, alertas y anuncios en iOS, traducción al inglés, tests de interfaz y capturas.
