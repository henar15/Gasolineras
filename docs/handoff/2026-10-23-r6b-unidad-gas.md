# Traspaso: unidad del gas natural (R6b)

Fecha: 2026-10-23. Rama: `fix/unidad-gas-natural` (desde `origin/master` `6cd2c3e`, **sin upstream y sin `push`**). Plan: `docs/plans/2026-10-23-glp-unidad-gas.md`. Decisión duradera en `.mobiai/brain/memories/decisions.md`.

## Estado

- **R6b hecho y marcado** en `docs/hoja-de-ruta.md`. Commits locales: `d64e589` (dominio), `bf0e59e` (formato), `5ba1d2c` (renombrado a `PriceUnit.kt` por detekt), `6efa935` («Mejor»/«Llenar» sin litros), `ff3a14e` (UI y guarda de `ArchitectureTest`), `fc401df` (widget), `efa1bde` (retoques de la revisión), `88e48b9` (detekt y nombre de test de iOS) y el commit de documentación.
- **Unidad confirmada con fuente oficial**: anexo I de la Orden ITC/2308/2007 (MITECO): GNC, GNL e hidrógeno en €/kg, el resto en €/L. Texto extraído del PDF guardado en la carpeta de notas compartida (`r6b-anexo-orden-itc2308-2007.txt`).
- **Código**: `core/domain/PriceUnit.kt` (`FuelType.priceUnit`, `isSoldByLiter`, `FuelType.fillLiters`, `Vehicle.fillLitersFor`); `formatPrice(price, fuel)` y `PriceUnit.symbol/measure` en `Formats.kt`; sin coste real/«Ahorras»/«Llenar X €»/«(Y € en N L)» para combustibles de kilo y «Mejor» ordena por precio; widget con la unidad y la voz («euros por kilo»); la guarda de `ArchitectureTest` impide reintroducir «€/L» o «€/kg» fuera de `Formats.kt` y de `refuels_*`.
- **Verificación tras el último cambio de código** (`88e48b9`): `:shared:testAndroidHostTest --rerun-tasks` ×3 con 438 tests, 0 fallos (línea base anterior: 416); `:shared:detekt` sin hallazgos nuevos; puerta de iOS (4 tareas) y `:androidApp:assembleDebug` en verde. La primera pasada falló en detekt (`PagedList`, 61 líneas) y en `compileTestKotlinIosSimulatorArm64` (una coma en el nombre de un test); corregido y repetido entero.

## Problemas abiertos

- **Decisiones D1–D3 del plan, aplicadas y pendientes de confirmar con el usuario**: D1 biogás en €/kg y metanol/amoníaco en €/L (el anexo no los nombra, **[SUPUESTA]**); D2 «Mejor» ordena por precio con combustibles de kilo; D3 se ocultan «Llenar X €» y el tramo en litros de la ficha. Cada una se revierte con una línea (`priceUnit`, `Exploration.kt`, `cheaperText`).
- **No verificado**: el aspecto en el emulador con GNC/GNL (no hay tests de UI hasta R11 y no se ha ejecutado la app); iOS enlazado y ejecutado (necesita Mac); el widget y la notificación solo compilan (`:androidApp` no tiene tests de unidad); que el Ministerio publique biogás, metanol y amoníaco con esa unidad.
- **Para R6c–R6f**: R6c añade el depósito útil del GLP a `fillLitersFor`; R6e: deslizador de precio máximo 1,0–2,5 inútil para hidrógeno y GNC, `detail_average_*` sin unidad, `typicalLiters` calculado sin necesidad con combustibles de kilo; R6d: `RangeReport` con gas natural. `Bifuel.kt:23` y `LpgAnalysis` multiplican por litros: no es válido si el combustible base fuese de kilo (hoy no puede).
- Solapes al integrar: R4b (`fix/aviso-lectura-room`) nombra `App.kt`, `AppErrorExt.kt` y `StorageErrors.kt`, ninguno tocado aquí; `FavoriteRow`/`AlertsDialog` cambian una línea cada uno.

## Siguiente paso exacto

1. Integrar la rama en serie (la coordinadora): sin `push` hasta orden expresa (`mobiai-create-pr`).
2. Después, R6c (coche con GLP en Explorar y ficha), que toca `StationDetailContent.kt` y `Exploration.kt:113` encima de estos cambios.

## Skills sugeridas

- `mobiai-mobile-tdd`, `mobiai-kmp`, `mobiai-mobile-verification`; `mobiai-create-pr` y `mobiai-mobile-finishing-branch` solo con orden del usuario.
