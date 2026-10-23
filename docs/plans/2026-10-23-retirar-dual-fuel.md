# Retirar el diésel dual-fuel (R6f) — plan

> **Para quien ejecute:** `mobiai-mobile-executing-plans-with-subagents`. Rama `refactor/retirar-dual-fuel`, cortada de la punta de `fix/glp-coche-en-listas` (R6c). Bloque R6f de `docs/hoja-de-ruta.md`; lista exacta de qué tocar en `docs/designs/2026-10-22-glp-evaluacion.md`, Anexo A.

**Objetivo:** el coche diésel con GLP deja de existir en el modelo, en Room y en la UI; el bifuel solo admite gasolinas.

**Arquitectura:** simplificación del dominio (`Vehicle`), esquema de Room a la versión 4 (sin migración: no hay usuarios, `fallbackToDestructiveMigration` vigente), y limpieza de pantallas, textos y tests. **Decisión del usuario ya tomada** (retirar; no se le pregunta por el diésel); condición de reapertura documentada en la hoja de ruta.

**Pila:** Kotlin, Room 3 (KSP), Compose Multiplatform. **Plataforma:** KMP.

---

## Decisiones

Ninguna nueva para el usuario. Tomadas (sin preguntar):
1. `Vehicle.baseInLpgModeL100` y `Bifuel.primaryInLpgMode` **se conservan** (los usa el bifuel de gasolina; hoy vale 0 para la gasolina por defecto). `baseInLpgModeL100` pasa a devolver `0.0` fijo. Se revierte recuperando la rama diésel del historial de git.
2. No se retiran valores de `FuelType` (la caché serializa por `ordinal`); `isDiesel` y `shortName` se conservan.
3. Perfil cuyo `baseFuel` fuera diésel con bifuel: no hay datos reales; el esquema nuevo se recrea (`dropAllTables`). `Vehicle.withBaseFuel` queda sin la rama diésel; un `baseFuel` diésel con `bifuelLpg = true` no se puede construir desde la UI.

4. **Un bifuel no puede quedar con base diésel.** Hoy un coche diésel sin GLP (válido, se conserva) puede activar el bifuel conservando `baseFuel` diésel (interruptor del editor y `startBifuel` de `ProfileEditorViewModel.kt:166`). Se añade una función pura `Vehicle.withBifuel(enabled)` que, al activar con `baseFuel.isDiesel`, pone `GASOLINE_95_E5` (con test); la usan el interruptor y `startBifuel`. Se revierte quitando la función.
5. **Propuesta de consumo con GLP al cambiar de combustible base**: la rama de `withBaseFuel` que la calculaba solo corría al pasar de diésel a gasolina, así que se elimina y esa propuesta deja de existir (no se mueve al interruptor del bifuel: sería un cambio de comportamiento fuera de alcance).
6. **Confirmación del usuario de E2**: registrada en la hoja de ruta («Te toca»: confirmada la retirada).

## Estructura de ficheros (rutas desde `shared/src/commonMain/kotlin/com/example/gasolineras/`)

- `core/domain/Vehicle.kt`: quitar `dieselSubstitution`, `isDualFuelDiesel`, `SUBSTITUTION_RANGE`, `DEFAULT_SUBSTITUTION`, `LPG_LITERS_PER_DIESEL_LITER`, `DIESEL_*` de `BASE_LPG_FUELS`; `lpgL100 = lpgConsumptionL100`; `baseInLpgModeL100 = 0.0`; `totalRangeKm` sin la rama diésel; `withBaseFuel` sin la rama diésel; actualizar KDoc.
- `features/garage/data/ProfileEntity.kt`: columna y conversiones. `core/database/AppDatabase.kt`: `APP_DATABASE_VERSION` 3 → 4 y exportar `shared/schemas/…/4.json` (se genera al compilar con KSP; `3.json` se queda).
- `features/garage/ui/components/BifuelSection.kt`: `DieselSubstitution`, rama dual y nota `editor_lpg_range_dual`; selector de combustible principal con solo gasolinas.
- `features/lpg/domain/Bifuel.kt`, `LpgAnalysis.kt`: ramas dual; **conservar** `primaryInLpgMode`.
- `features/lpg/ui/LpgScreen.kt`, `LpgTripCard.kt`, `LpgConsumptionsCard.kt`, `LpgVerdict.kt`: parámetro `dual` y textos.
- `composeResources/values/strings.xml`: borrar `editor_substitution_title`, `editor_percent_value`, `editor_lpg_range_dual`, `lpg_card_mixed`, `lpg_card_consumption_dual`, `lpg_trip_with_mixed`, `lpg_mode_dual`, `lpg_disclaimer_dual`, `lpg_mixed_name`; reescribir `editor_bifuel_description`, `lpg_setup_text`, `lpg_limit_bad`, `garage_lpg_bifuel`, `garage_hero_bifuel`.
- `config/detekt/baseline.xml:179` (línea de `lpgL100`).
- Tests (ver Anexo A): `ConsumptionAndBifuelTest` (`:117,:129,:159,:170`; conservar `:179-188`), `LpgAnalysisTest` (`:19`, `:137-148`; conservar `:84`), `LpgViewModelTest:183`, `GarageSummaryTest:57-73`, `RefuelDraftTest:24-30`, `RefuelsViewModelTest:93-101`, `ProfilesRepositoryTest:80` (androidHostTest). Las líneas se re-localizan al ejecutar (R6c las habrá movido).
- `docs/hoja-de-ruta.md` y `.mobiai/brain`: marcar y registrar la condición de reapertura.

---

## Tareas (en serie)

### Task 1: Inventario real y red de seguridad (haiku)
- [ ] Buscar `dieselSubstitution`, `isDualFuelDiesel`, `SUBSTITUTION_RANGE`, `DEFAULT_SUBSTITUTION`, `LPG_LITERS_PER_DIESEL_LITER` y cada texto exclusivo en `shared/src`, `androidApp`, `iosApp`; confirmar que coincide con el Anexo A (informe corto con lo que difiera).
- [ ] Ejecutar la línea base: `:shared:testAndroidHostTest` y anotar el número de tests.

### Task 2: Tests primero (sonnet)
- [ ] En `ConsumptionAndBifuelTest`: test que falla por aserción: `BASE_LPG_FUELS` solo contiene gasolinas (`assertTrue(Vehicle.BASE_LPG_FUELS.none { it.isDiesel })`); `Vehicle(bifuelLpg = true).lpgL100 == lpgConsumptionL100`; `withBaseFuel(FuelType.GASOLINE_95_E10)` sobre un bifuel de gasolina solo cambia `baseFuel` si el nuevo es también gasolina (el consumo de GLP no se recalcula; fija el comportamiento de la rama `fresh.isDiesel == baseFuel.isDiesel`).
- [ ] Test de `Vehicle.withBifuel`: un coche diésel que activa el bifuel pasa a `GASOLINE_95_E5`; uno de gasolina conserva la suya; desactivar no cambia `baseFuel`.
- [ ] Test de `AppDatabase`/`ProfilesRepositoryTest` (androidHostTest): un perfil guardado y leído conserva todos los campos del `Vehicle` sin `dieselSubstitution`.
- [ ] Ejecutar: fallan por aserción o de compilación esperada (la compilación fallará al borrar; para el primer test, por aserción).

### Task 3: Dominio y Room (sonnet)
- [ ] Editar `Vehicle.kt` y `ProfileEntity.kt`, subir la versión de `AppDatabase` y compilar para exportar `4.json`.
- [ ] Reescribir los tests del dominio, de `LpgAnalysis`, `GarageSummary`, `RefuelDraft`, `RefuelsViewModel`, `ProfilesRepository` que usaban el dual (sin debilitar aserciones del bifuel de gasolina).
- [ ] Verde en las clases afectadas; commit `refactor: retirar el diésel dual-fuel del modelo y de Room (esquema 4)`.

### Task 4: UI y textos (sonnet)
- [ ] Quitar la rama dual de `BifuelSection`, `LpgScreen`, `LpgTripCard`, `LpgConsumptionsCard`, `LpgVerdict`; borrar los nueve textos exclusivos y reescribir los cinco que lo mencionan (español, sin «diésel»).
- [ ] Quitar la línea de `baseline.xml`.
- [ ] Compilar Android e iOS (`compileKotlinIosSimulatorArm64`, `compileTestKotlinIosSimulatorArm64`); commit `refactor: retirar el diésel dual-fuel de la UI y de los textos`.

### Task 5: Verificación completa y cierre
- [ ] Búsqueda final de `dieselSubstitution`, `isDualFuelDiesel` y los textos exclusivos: sin resultados en `shared/src`, `androidApp`, `iosApp`.
- [ ] `:shared:testAndroidHostTest --rerun-tasks` ×3, `:shared:detekt`, puerta iOS, `:androidApp:assembleDebug` (con candado); confirmar `shared/schemas/…/4.json` versionado.
- [ ] Marcar R6f en la hoja de ruta, registrar en `.mobiai/brain` la decisión y la condición de reapertura; commit `docs: R6f hecho`.
- [ ] **No verificado**: el editor en el emulador (selector de gasolinas), no hay tests de UI hasta R11.

## Autorrevisión

Cobertura: todo el Anexo A. Riesgo: `allWarningsAsErrors` (parámetros sin uso al quitar la rama).