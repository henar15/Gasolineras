# Autonomía total en la ruta y en Garaje (R6d) — plan

> **Para quien ejecute:** `mobiai-mobile-executing-plans-with-subagents`. Rama `fix/glp-autonomia-total`, cortada de la punta de `refactor/retirar-dual-fuel` (R6f). Bloque R6d de `docs/hoja-de-ruta.md`; diagnóstico en `docs/designs/2026-10-22-glp-evaluacion.md` §4 filas 5, 6 y 9.

**Objetivo:** en un bifuel, el límite de peligro de la ruta es la autonomía total (GLP + gasolina), Garaje y el editor enseñan esa autonomía, y el gas natural no usa la autonomía de la gasolina.

**Arquitectura:** `rangeReport` (dominio) decide el rango según el combustible y el coche; `GarageSummary` y `BifuelSection` leen `Vehicle.totalRangeKm`; textos nuevos en recursos. Tras R6f `totalRangeKm` ya no tiene rama diésel.

**Pila:** Kotlin, Compose Multiplatform. **Plataforma:** KMP.

---

## Decisión que le toca al usuario

**D1 · Para un bifuel con el chip GLP, ¿qué marca el peligro en la ruta?**
- **A: solo la autonomía total** como límite. *Pros*: es verdad (con la gasolina de reserva se llega); sin avisos falsos. *Contras*: el usuario no ve cuánto llega solo con GLP (lo que importa para el coste).
- **B (recomendada): límite = autonomía total y una línea informativa «Solo con GLP, hasta N km»** en `RangeSection`. *Pros*: sin avisos falsos y el dato del GLP sigue visible; una línea y un texto. *Contras*: una cadena más para traducir en R9.
- **C: mantener el límite del GLP.** *Contras*: avisa de peligro en tramos que el coche cubre con gasolina (fallo reconocido por la evaluación).

*Razón de B*: el límite duro tiene que ser el cierto, y el dato del GLP es lo que el usuario consulta para decidir dónde repostar gas.

**Decisiones menores tomadas (sin preguntar):** (1) con el combustible **base** (gasolina) seleccionado en un bifuel se mantiene la autonomía del depósito base (la lista que se mira es de gasolineras de gasolina; conservador). (2) GNC/GNL/hidrógeno y demás combustibles de kilo: `known = false` (el coche no tiene ese depósito), igual que hoy el GLP sin bifuel. (3) `Vehicle.primaryRangeKm` se retira solo si tras los cambios queda sin consumidor fuera de `totalRangeKm`; si lo usa `totalRangeKm`, pasa a `private`.

## Estructura de ficheros (rutas desde `shared/src/commonMain/kotlin/com/example/gasolineras/`)

- `features/route/domain/RangeReport.kt:37-39`: nuevo cálculo; añadir `lpgOnlyRangeKm: Double?` (solo con GLP en un bifuel) al informe.
- `features/route/ui/…RangeSection` y `composeResources/values/strings.xml`: `route_range_lpg_title` ajustado y línea nueva `route_range_lpg_only` (D1·B).
- `features/garage/domain/GarageSummary.kt:30`: `drivingRangeKm` con `vehicle.totalRangeKm` (redondeado como `estimatedRangeKm`).
- `features/garage/ui/components/VehicleHeroCard.kt` y `BifuelSection.kt:111`: autonomía total del bifuel en la nota y el rótulo del héroe.
- `core/domain/Vehicle.kt`: `primaryRangeKm` según (3).
- Tests: `features/route/domain/RangeReportTest`, `features/garage/domain/GarageSummaryTest`, `core/domain/ConsumptionAndBifuelTest` (`totalRangeKm`).

---

## Tareas (en serie)

### Task 1: Tests que fallan (sonnet)
- [x] `RangeReportTest`: bifuel (depósito 50 L, 6 L/100 → 833 km; GLP 40 L nominal, 7,5 L/100 → 32/7,5×100 = 426,7 km; total = 426,7 + 833,3 = 1 260 km): tramo de 600 km con `fuel = LPG` → **no** peligroso (hoy sí, límite 0,8 × 426,7 = 341); tramo de 1 100 km → peligroso (> 0,8 × 1 260 = 1 008); `lpgOnlyRangeKm ≈ 426,7`; `fuel = GASOLINE_95_E5` en el bifuel → rango del depósito base (833); `fuel = CNG` con y sin bifuel → `known = false`, `dangerous` vacío; `fuel = LPG` sin bifuel → `known = false` (sigue igual).
- [x] `GarageSummaryTest`: bifuel → `drivingRangeKm == 1 260`; coche sin GLP → `833` (sin cambios).
- [x] `ConsumptionAndBifuelTest`: `totalRangeKm` bifuel de gasolina (ya cubierto; confirmar un caso con depósito de gasolina que no se agota).
- [x] Ejecutar las tres clases: fallan por aserción.

### Task 2: Dominio (sonnet)
- [x] Implementar `rangeReport`: `isLpg` y `bifuelLpg` → `drivingRange = vehicle.totalRangeKm`, `lpgOnlyRangeKm = vehicle.lpgRangeKm`; `fuel.isSoldByLiter` falso (kilo) → `known = false`; resto → `tankLiters / consumptionL100 × 100`. Quitar el `known` anterior.
- [x] `GarageSummary` con `totalRangeKm`.
- [x] Verde en las tres clases; commit `fix: la ruta y Garaje usan la autonomía total del bifuel`.

### Task 3: UI y textos (sonnet; haiku para los textos)
- [x] `RangeSection`: línea «Solo con GLP, hasta N km» si `lpgOnlyRangeKm != null`; rótulo `route_range_lpg_title` («Autonomía con GLP» → «Autonomía total») y gas natural muestra el texto de autonomía desconocida existente.
- [x] `VehicleHeroCard` y la nota de `BifuelSection` con la autonomía total (`garage_hero_*`, `editor_lpg_range_note`: redactar en `strings.xml` con `%1$d km`).
- [x] Comprobar `primaryRangeKm` según (3).
- [x] Compilar Android e iOS; commit `fix: textos de autonomía total en la ruta, Garaje y el editor`.

### Task 4: Verificación completa y cierre
- [x] `:shared:testAndroidHostTest --rerun-tasks` ×3, `:shared:detekt`, puerta iOS, `:androidApp:assembleDebug` (con candado).
- [x] Marcar R6d en la hoja de ruta con «Resultado» (D1 aplicada y pendiente de confirmar), `mobiai brain save`; commit `docs: R6d hecho`.
- [x] **No verificado**: la ruta y Garaje en el emulador; sin tests de UI hasta R11.

## Autorrevisión

Cobertura: (a) Tasks 1–2, (b) Tasks 1–2, (c) Task 3, (d) Task 3, (e) Task 3. Las cifras de la Task 1 salen de `Vehicle` por defecto (50 L, 6,0; GLP 40 L, 7,5): el implementador debe recalcularlas con los valores reales del test antes de fijarlas. R6e queda fuera (textos «Ajustes», `lpg_limit_bad`, etc.).
