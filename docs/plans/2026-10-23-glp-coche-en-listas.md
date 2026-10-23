# El coche con GLP en Explorar, «Llenar» y la ficha (R6c) — plan

> **Para quien ejecute:** `mobiai-mobile-executing-plans-with-subagents`. Los pasos usan casillas. Rama `fix/glp-coche-en-listas`, cortada de `origin/master` (`e3b3ca0`). Bloque R6c de `docs/hoja-de-ruta.md`; diagnóstico en `docs/designs/2026-10-22-glp-evaluacion.md` §4 filas 2–4 y 11.

**Objetivo:** con el combustible GLP y un perfil bifuel, «Mejor», «Llenar X €», la comparación de la ficha y los litros típicos usan el consumo y el depósito **útil** del GLP, con un único cálculo del desvío, y una ficha abierta desde la lista del GLP se abre en GLP.

**Arquitectura:** funciones puras en `core/domain` (`Vehicle.consumptionFor(fuel)`, `Vehicle.fillLitersFor(fuel)` ampliada, `typicalLiters` por combustible); `ExplorationSnapshot` lleva el `Vehicle` en vez de `tankLiters`, para que la ficha calcule los litros con **su** combustible (hoy usa el depósito base aunque el usuario cambie de chip en la ficha); `Route.Detail` lleva el combustible opcional. Sin lógica en la UI.

**Pila:** Kotlin, Compose Multiplatform, Navigation 3, Koin. **Plataforma:** KMP (solo `commonMain`/`commonTest`).

---

## Decisión que le toca al usuario

**D1 · Desvío: ¿un solo cálculo con factor de carretera?** Hoy Explorar usa `realCost` (ida y vuelta × `ROAD_FACTOR` 1,3) y la pantalla del GLP usa `fillUpCost` (ida y vuelta sin factor).
- **A (recomendada): `fillUpCost` delega en `realCost`** (factor 1,3 en las dos). `compareBifuel.cost100` (el desvío repartido por km de autonomía, `Bifuel.kt:66`) **también** recibe el factor, para que la pantalla del GLP no tenga dos desvíos distintos. *Pros*: una sola fórmula, las cifras de «Mejor» y de la pantalla del GLP coinciden; la distancia en línea recta se queda corta de verdad (25–40 % en ciudad). *Contras*: cambian ligeramente las cifras de la pantalla del GLP (el desvío cuenta un 30 % más) y hay que ajustar los tests de `LpgAnalysisTest` que fijan valores.
- **B: quitar el factor en Explorar.** *Pros*: no toca la pantalla del GLP. *Contras*: subestima el desvío en las dos; contradice la decisión ya tomada para `realCost`.
- **C: dejarlo como está.** *Contras*: dos cifras distintas para lo mismo.

*Razón de A*: el desvío es un hecho físico, no una opción de cada pantalla.

**E7 (ya decidida en la evaluación, pendiente de confirmar):** «Mejor» con GLP cuenta solo el consumo de GLP; la gasolina residual no se suma (no hay cifra fiable, D6 de R6). Se revierte cambiando `consumptionFor` para que devuelva `lpgL100 + baseInLpgModeL100 × precio relativo` (no implementado).

**D2 · `typicalLiters`: ¿qué repostajes cuentan?** (decidida; se revierte en una función)
- A: solo los del mismo `FuelType`. *Contras*: quien registra E5 y mira el chip E10 pierde todo el historial (regresión).
- **B (aplicada): los del mismo depósito**: con el chip GLP de un bifuel, los repostajes de GLP; con cualquier otro combustible, los que no son de GLP. *Pros*: no mezcla litros de GLP con los de gasolina (el objetivo de la hoja de ruta) y no pierde historial entre gasolinas. *Contras*: mezcla E5/E10/98 (mismo depósito, litros comparables).
- C: media de todos (hoy). *Contras*: mezcla depósitos de 32 y 50 L.

**Decisiones menores tomadas (sin preguntar):** (1) un coche **sin** bifuel con el chip GLP sigue usando su depósito y consumo base (hoy igual; no tiene GLP). (2) `Vehicle.usableLpgLiters: Double = lpgTankLiters × USABLE_LPG_FILL` (lo usan `lpgRangeKm` y `lpgAnalysis`, sin redondear: el resultado actual no cambia con capacidades como 43 L); solo `fillLitersFor` redondea a `Int` (40 → 32; 43 → 34), para mostrar y para el coste de «Llenar». (3) `typicalLiters(refuels, fuel, vehicle)`: media de los repostajes del mismo depósito (D2·B) si hay 2 o más; si no, el 70 % de `fillLitersFor(fuel)`.

---

## Estructura de ficheros (rutas desde `shared/src/commonMain/kotlin/com/example/gasolineras/`)

- `core/domain/Vehicle.kt`: añadir `fun consumptionFor(fuel)` y `val usableLpgLiters: Double` (usado por `lpgRangeKm`).
- `core/domain/PriceUnit.kt`: `Vehicle.fillLitersFor(fuel)` devuelve el depósito útil del GLP si `fuel == LPG && bifuelLpg`.
- `core/domain/RealCost.kt`: `typicalLiters(refuels, fuel, vehicle)`.
- `features/explore/domain/Exploration.kt:117`: `realCost(..., f.vehicle.consumptionFor(f.fuel))`.
- `features/explore/ui/ExploreViewModel.kt:213-216`: `liters` combina refuels + `filters.map { fuel, vehicle }`.
- `features/explore/ui/components/StationsSheetContent.kt:92,194`: ya llaman a `fillLitersFor(fuel)`: sin cambio de UI.
- `features/lpg/domain/Bifuel.kt:22` y `LpgAnalysis.kt:136-139`: `fillUpCost` delega en `realCost`; litros del GLP con `fillLitersFor(LPG)`.
- `core/domain/ExplorationRepository.kt`: `ExplorationSnapshot.vehicle: Vehicle` en lugar de `tankLiters`.
- `features/explore/ui/ExploreViewModel.kt:388`: `snapshotOf` publica `vehicle`.
- `features/stationdetail/ui/StationDetailViewModel.kt` (y `StationDetailUiState`): `fillLiters` calculado con el combustible de la ficha; parámetro `initialFuel: FuelType?`.
- `features/stationdetail/ui/StationDetailContent.kt:199,396-440`: usa `state.fillLiters`.
- `core/navigation/Route.kt:15`: `Detail(stationId, fuel: FuelType? = null)`; `AppNavigation.kt:164-170` pasa `parametersOf(route.stationId, route.fuel)`; la entrada `Route.Lpg` abre `Route.Detail(id, FuelType.LPG)` (el id debe ir con el combustible: `LpgScreen.onStationClick` pasa a `(String, FuelType)` y **cada tarjeta pasa su propio combustible**: la del combustible base abre la ficha en el base y la del GLP en GLP. La ruta (resultados) y Favoritas, que ya conocen el combustible por fila, también lo pasan; solo Explorar pasa `null`). La clave del `koinViewModel` incluye el combustible (`"${route.stationId}/${route.fuel}"`), para que la misma estación en dos combustibles no comparta ViewModel.
- `core/di/modules/StationDetailModule.kt:12`: nuevo parámetro `FuelType?`. **Criterio de hecho**: pasan el `verify()` de Koin de `androidHostTest` y la compilación con el plugin de Koin (también en iOS).
- Tests: `core/domain/VehicleTest` (o `ConsumptionAndBifuelTest`), `PriceUnitTest`, `RealCostTest`, `features/explore/domain/ExplorationTest`, `ExploreViewModelTest`, `StationDetailViewModelTest`, `LpgAnalysisTest`, `ArchitectureTest` (sin cambios esperados).

---

## Tareas (en serie; implementador `sonnet`, revisión de especificación y de calidad `sonnet`)

### Task 1: Caracterización de lo que existe (haiku/sonnet)
**Test:** `ExplorationTest` (casos con GLP y perfil bifuel que **fijen el comportamiento actual** para que los cambios posteriores se vean), `RealCostTest` (`typicalLiters` mezcla litros de todos los combustibles), `StationDetailViewModelTest` (`tankLiters` = depósito base con el chip GLP). Deben pasar en verde ahora.
- [ ] Escribir los tests, ejecutar `:shared:testAndroidHostTest --tests "*ExplorationTest" --tests "*RealCostTest" --tests "*StationDetailViewModelTest"` (con el candado de Gradle), confirmar verde.
- [ ] `git add` de los tres ficheros de test; `git commit -m "test: caracterizar Mejor, litros típicos y ficha con combustible GLP"`.

### Task 2: `consumptionFor` y depósito útil (TDD)
- [ ] Tests que fallan por aserción: bifuel con `lpgConsumptionL100 = 7.5`, `consumptionL100 = 6.0` → `consumptionFor(LPG) == 7.5`, `consumptionFor(GASOLINE_95_E5) == 6.0`; coche sin bifuel → `consumptionFor(LPG) == 6.0`; `fillLitersFor(LPG)` con `lpgTankLiters = 40` → 32; sin bifuel → `tankLiters`; GNC → 0 (ya existe, se mantiene).
- [ ] Implementar `consumptionFor` en `Vehicle` y el caso LPG en `fillLitersFor`. KDoc en inglés.
- [ ] Verde en `*VehicleTest`/`*ConsumptionAndBifuelTest`/`*PriceUnitTest`; commit `feat: consumo y depósito útil del coche según el combustible`.

### Task 3: «Mejor» y litros típicos por combustible (TDD)
- [ ] Tests: `explore(...)` con `filters.fuel = LPG` y bifuel: el coste real usa 7,5 L/100 y no 6,0; `typicalLiters(refuels, LPG, vehicle)` con dos repostajes de GLP (30 y 34 L) y uno de gasolina (45 L) → 32,0; dos repostajes de E5 (40 y 44 L) con el chip E10 → 42,0; con menos de dos repostajes de GLP → `32 × 0,7 = 22,4`; con gasolina ignora los de GLP.
- [ ] Cambiar `typicalLiters` (nueva firma, y actualizar los 4 usos de `ExploreViewModel`), `Exploration.kt:117`; `ExploreViewModel.liters` recalcula al cambiar combustible o coche. Mantener «sin trabajo asíncrono en `init`».
- [ ] Verde; commit `fix: Mejor y litros típicos con el consumo y los repostajes del combustible activo`.

### Task 4: Desvío único (TDD) — según D1
- [ ] Test: `fillUpCost(option(price 1,0, 10 km), 40 L, 6 L/100) == realCost(...)` (con A); ajustar los valores esperados de `LpgAnalysisTest` que dependan del desvío, explicando en el commit cuáles y por qué.
- [ ] `fillUpCost` delega en `realCost`; `lpgAnalysis` usa `vehicle.fillLitersFor(FuelType.LPG).toDouble()` para el GLP (mismo número que hoy: 0,8 × nominal; sin cambio de resultado) y `fillLitersFor(baseFuel)` para el base.
- [ ] Verde en `*LpgAnalysisTest` y `*LpgViewModelTest`; commit `refactor: un único cálculo del desvío en Explorar y en la pantalla del GLP`.

### Task 5: La ficha con el combustible y el vehículo (TDD)
- [ ] Tests en `StationDetailViewModelTest`: snapshot con vehículo bifuel (depósito 50, GLP 40) y `fuel = LPG` → `state.fillLiters == 32`; tras elegir el chip GASOLINA en la ficha → 50; con `initialFuel = LPG` y snapshot en gasolina, la ficha arranca en GLP si la estación lo vende; si no lo vende, cae en el combustible del snapshot (comportamiento de `startingFuel`).
- [ ] Sustituir `tankLiters` por `vehicle` en `ExplorationSnapshot` (y todos sus usos y tests), añadir `fillLiters` al estado, `initialFuel` al VM, `Route.Detail.fuel`, DI y navegación (la pantalla del GLP pasa `FuelType.LPG`; el resto, `null`). El estado vacío mantiene `fillLiters = 0`.
- [ ] `StationDetailContent` usa `state.fillLiters` en lugar de `state.tankLiters`.
- [ ] Verde en `*StationDetailViewModelTest`, `*ExploreViewModelTest`; compilar iOS (`compileTestKotlinIosSimulatorArm64`) porque cambia `Route`; commit `fix: la ficha usa el depósito y el combustible del GLP`.

### Task 6: Verificación completa del bloque y cierre
- [ ] Tests ×3: `:shared:testAndroidHostTest --rerun-tasks` (tres veces); `:shared:detekt`; puerta iOS de `AGENTS.md` §2; `:androidApp:assembleDebug`. Todo con el candado.
- [ ] Marcar `- [x]` R6c en `docs/hoja-de-ruta.md` con «Resultado» (cifras, E7 y D1 aplicadas y pendientes de confirmar) y `mobiai brain save` de la decisión; commit `docs: R6c hecho`.
- [ ] **No verificado** (anotarlo): aspecto en el emulador («Llenar X €» con el chip GLP), no hay tests de UI hasta R11.

## Autorrevisión

Cobertura: (a) Task 3, (b) Tasks 2+5, (c) Task 3, (d) Task 4, (e) Task 5. Sin marcadores pendientes. Tipos coherentes: `consumptionFor(fuel): Double`, `fillLitersFor(fuel): Int`, `typicalLiters(refuels, fuel, vehicle): Double`, `ExplorationSnapshot.vehicle`, `StationDetailUiState.fillLiters`.
