# Verificación de la Fase 8 — Explorar, ficha de estación y Navigation 3 (2026-10-20)

> Rama `refactor/arquitectura-kmp`. Objetivo: Explorar y la ficha con el mismo patrón que el resto (ViewModel con `onEvent` + `uiState`, motores puros, contenedor + contenido + componentes), ubicación y exploración compartidas por contrato y navegación con Navigation 3. Plan detallado: `docs/plans/2026-10-20-fase8-explorar-y-navegacion.md`.

## Qué se ha hecho (un commit por tanda)

| Tanda | Commit | Detalle |
|---|---|---|
| 8.1 Modelos y motores puros | `84ac2a3`, `5066a9a` | `LocationState`, `StationItem`, `ProvincialAverage`, `PriceLevel` y `Favorite` pasan a `core/domain`. Motores en `features/explore/domain` (filtrar/ordenar/coste real/ahorro, carga de área con descripción como valor, centro de búsqueda, sincronización de perfil, marcas, medias provinciales, sugerencias) |
| 8.2 `ExploreViewModel` | `c8b7641` | Un único `uiState`; solo `onEvent` (`ScreenOpened`, `AppStopped`, `AppStarted`, `LocationRequested`…); sin trabajo en `init`; lee perfiles, repostajes y el reloj por sí mismo. `LocationRepository` compartido (interfaz en `core/domain`, implementación en `core/data`) |
| 8.3 Componentes | `ff73e9d`, `43349ab` | `ExploreScreen` = contenedor; `ExploreScreenContent` sin estado; `ExploreScreenState` (selección, hoja, cámara, área pendiente) y `ExploreActions`; componentes `SearchHeader`, `SuggestionsPanel`, `SearchAreaPill`, `StationsSheetContent`, `StationCard`, `ExploreFabMenu`, `FiltersSheet`… en ficheros propios |
| 8.4 Ficha | `4b542eb` | `StationDetailViewModel(stationId)` con motor de comparación; `ExplorationRepository` (instantánea publicada por Explorar y leída por la ficha) |
| 8.5 Navigation 3 | `eb211d1` | `Route` (`@Serializable sealed interface : NavKey`), `AppNavigation` (`NavDisplay` con los decoradores de estado guardado y de `ViewModelStore` por entrada) y `ExploreHost` (lista + dos paneles). `App.kt` pasa de 448 a 115 líneas: tema, ajustes, sesión de Explorar y `AppNavigation` (la navegación está en `core/navigation`). Desaparece `AppDependencies`. Se quita `navigation-compose` |

## Decisiones de la fase

- **Exploración compartida por contrato, no por un ViewModel compartido**: `ExplorationRepository.snapshot` lo publica `ExploreViewModel` y lo lee `StationDetailViewModel`. La ficha ya no conoce `ExploreUiState`.
- **`LocationRepository`** sustituye a los parámetros de ubicación: Explorar, ruta, GLP y ficha leen del mismo `StateFlow<LocationState>`.
- **Ranura de la ficha** (`StationDetailSlot`): Explorar no importa la ficha; la raíz de navegación le pasa un composable. Elimina las dos excepciones cruzadas `explore ↔ stationdetail`.
- **Un `StationDetailViewModel` por estación** (`koinViewModel(key = id) { parametersOf(id) }`), tanto en la hoja como en la ruta `Detail` y en dos paneles.
- **`ExploreViewModel` único de la actividad**: `AppNavigation` lo resuelve fuera del `NavDisplay` (si se pidiera dentro de la entrada, el decorador crearía otro por entrada).
- **`core/navigation` es raíz de composición**, igual que `core/di`: puede importar de las funcionalidades (regla §3.4 de `AGENTS.md`; `ArchitectureTest` lo permite).
- **Rutas**: `Explore`, `Detail(stationId)`, `RoutePlanner(fuel)`, `Garage`, `Refuels`, `Lpg`, `Favorites`, `ProfileEditor(profileId, startBifuel)`. La ruta antigua «ruta» (`NavTarget.ROUTE`) era inalcanzable y se elimina.
- **Notificación de bajada de precio → Favoritas**: `showOnlyOverExplore(Favorites)` (vuelve al inicio de la pila y apila Favoritas).
- **Transición de la ficha**: fundido de 150 ms por metadatos de la entrada (`NavDisplay.transitionSpec`); `LocalNavAnimatedVisibilityScope` se publica con un decorador de entrada.

## Diferencias de comportamiento conocidas

| Cambio | Detalle |
|---|---|
| Comparación de la ficha | Usa las estaciones conocidas del mismo combustible, no la lista filtrada de Explorar |
| Borrador del editor de coche | Sobrevive a la rotación pero no a que el sistema mate el proceso (la pila de navegación sí es serializable) |
| Proceso muerto con una ficha abierta | Si la estación ya no está en la caché, la ficha muestra «no disponible» y vuelve a la lista |
| Dos paneles | Siguen siendo `TwoPanes` a mano dentro de `ExploreHost`; **las escenas adaptativas de Navigation 3 no se han adoptado** (ver pendientes) |

## Puertas

| Puerta | Resultado |
|---|---|
| `./gradlew :shared:testAndroidHostTest` | **310 tests, 0 fallos** (tres pasadas con `--rerun-tasks`, ver abajo) |
| `:shared:detekt` | OK; línea base en **213** hallazgos (era 298) |
| `:shared:compileKotlinIosSimulatorArm64 :shared:compileKotlinIosArm64 :shared:compileIosMainKotlinMetadata :shared:compileTestKotlinIosSimulatorArm64` | OK con Navigation 3 |
| `:androidApp:assembleDebug` | OK |
| Emulador (Pixel 9a) | Lista + mapa, tarjeta de selección, «Ver ficha» en hoja, atrás desde la hoja, menú de herramientas, Mi coche → editor de coche, rotación con el editor abierto (se conserva), atrás → Mi coche → Explorar con la selección intacta. Sin fallos de la app en `logcat` (solo uno del proceso del sistema de Bluetooth, ajeno) |

## `ArchitectureTest`

Quedan **9 entradas** (de 22 al empezar la fase): 7 `runCatching` de lectura de ficheros (`PersistentList`, `StationCache`, `ProfilesRepositoryImpl`, desaparecen con Room en la Fase 9), `core → features` (`RoutesApi → decodePolyline`) y `data → platform` (`moveReplacing`). Todas las de esta fase están resueltas.

## Sin verificar / pendiente

- **iOS en ejecución**: solo compila. La cascada de atrás de Navigation 3 (CMP-9338) y las transiciones se tienen que probar en el `.ipa` (workflow manual de macOS). Plan B si falla: mantener `navigation-compose` en iOS.
- **Escenas adaptativas** (`adaptive-navigation3` / `ListDetailSceneStrategy`): no adoptadas; se mantiene `TwoPanes`. Cambiarlo es una tarea aparte (no aporta comportamiento nuevo) y la dependencia adaptativa no se ha añadido.
- **Notificación → Favoritas, widget, banner de anuncios y worker de alertas**: no se han ejercitado en el emulador (la ruta de Favoritas se prueba por el menú, no por la notificación).
- **Textos fijos en español** aún en `explore`, `stationdetail` y `core/ui` (se pasan a recursos en la Fase 10).
- **Dependencia nueva** (aprobada en el plan, a confirmar al revisar): `org.jetbrains.androidx.navigation3:navigation3-ui` 1.2.0-rc01 y `lifecycle-viewmodel-navigation3` 2.11.0; sale `navigation-compose`.
