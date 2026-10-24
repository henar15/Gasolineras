# Arreglos pequeños del GLP (R6e) — plan

> **Para quien ejecute:** `mobiai-mobile-executing-plans-with-subagents` (un subagente por tarea; la sesión principal coordina y revisa). Pasos con casillas `- [ ]`; se marcan al terminar cada uno.

> **Reglas duras:** worktree propio `C:\Users\Tidop\AppData\Roaming\warp\Warp\data\worktrees\GasolinerasKMP\glp-flecos` (Git Bash: `/c/Users/Tidop/AppData/Roaming/warp/Warp/data/worktrees/GasolinerasKMP/glp-flecos`; **todo comando empieza por `cd <esa ruta> &&`**; la carpeta compartida `...\worktrees\GasolinerasKMP\refactor-arquitectura` no se usa). Rama `fix/glp-flecos`, cortada de `origin/master` (`654d69a`, con R6b, R6c, R6f y R6d integrados). Gradle siempre con el candado del PC: `L="$(cygpath -u "$TEMP")/gasolineras-gradle.lock"; until mkdir "$L" 2>/dev/null; do sleep 20; done; ./gradlew <tareas> --console=plain -q 2>&1 | tail -30; rmdir "$L"` (en adelante, **«con candado»**). Sin dependencias nuevas. Textos de usuario solo en `shared/src/commonMain/composeResources/values/strings.xml`; código, KDoc y nombres de tests en inglés. Solo `git add` de ficheros concretos; un commit local por tarea con prefijo de tipo, **sin** `Co-Authored-By` ni firma (la línea del plan de R6b que lo pedía está derogada, `AGENTS.md` §8); sin `push`, PR ni merge.

**Objetivo:** cerrar los flecos del GLP que dejaron R6a–R6d: deslizador de precio máximo por combustible, textos que mandan a sitios que no existen o dicen cosas falsas, rango del consumo con GLP, motivo de la autonomía desconocida y limpieza de código sin uso.

**Arquitectura:** la lógica nueva es pura y vive en el dominio (`core/domain/MaxPriceScale.kt`, `RangeReport`, `LpgConsumptions`, `GarageSummary`); la UI solo elige texto con un `when` sobre lo que le da el dominio. Los cambios de texto van a `strings.xml`.

**Pila:** Kotlin 2.4, Compose Multiplatform, kotlin.test, Turbine/`runTest`. **Plataforma:** KMP (Android + iOS; la web no se toca).

Fuentes: bloque R6e de `docs/hoja-de-ruta.md` (y las notas «Para R6c–R6f» de R6b y «Para R6e» de R6d), `docs/handoff/2026-10-24-glp-r6c-r6f-r6d.md`, `docs/designs/2026-10-22-glp-evaluacion.md` (§4 filas 10, 12, 15 y 17; §8 E4 y E6).

---

## 0. Qué se comprobó en el código (2026-10-24) y qué se descarta

Rutas desde `shared/src/commonMain/kotlin/com/example/gasolineras/` salvo que se diga otra cosa.

| Punto del encargo | Estado real | Qué se hace |
|---|---|---|
| (a) deslizador de precio máximo | `features/explore/ui/FiltersSheet.kt:57` `MAX_PRICE_CAP = 2.5f`, `:138` `valueRange = 1.0f..MAX_PRICE_CAP`, `:139` `steps = 29`. **La unidad de la etiqueta ya está hecha** (R6b): `:123-128` pasa `filters.fuel.priceUnit.symbol` a `filters_max_price_value`. Además, `ExploreViewModel.kt:346` (`FuelSelected`) copia solo el combustible: un máximo de 1,20 que pasa al hidrógeno vacía la lista sin avisar | Tarea 1 (escala por combustible y `Filters.withFuel`) y Tarea 2 (UI) |
| (b) «Ajustes» para editar el coche | `strings.xml:222` `route_range_unknown` («…en Ajustes…») sale también para GNC/GNL/hidrógeno (`RangeSection.kt:126-127`); `strings.xml:190` `lpg_origin_settings` («de Ajustes»). El editor se abre desde **Mi Coche** (`garage_title`) con el título **«Editar coche»** (`editor_title_edit`); Ajustes (`settings_title`) no lleva al editor | Tareas 3 y 4 |
| (c) `lpg_limit_bad` | **Ya arreglado por R6f**: `strings.xml:187` dice «…revisa los datos del coche», sin gasóleo | **Descartado** |
| (c) `lpg_no_stations_text` | `features/lpg/ui/LpgScreen.kt:165-174`: el título ya distingue `lpgMissing`, pero el cuerpo es el mismo para los dos casos y dice «sin una gasolinera de GLP a mano, toca %1$s» también cuando lo que falta es la gasolina | Tarea 6 |
| (d) promesa de conversión | `strings.xml:65` `garage_lpg_convert` («…según tus kilómetros anuales y consumo») en `LpgPromoCard.kt:72-77` | Tarea 7 |
| (e) rótulo del consumo real de un bifuel | `features/garage/domain/GarageSummary.kt:27`: en un bifuel mide el **combustible base**, que en un coche que va casi siempre con GLP es la gasolina del arranque (0,6 L/100 km en `LpgAnalysisTest:74-87`), y `RefuelsSummaryCard.kt:127-131` lo rotula «Consumo real» sin más. **Discrepancia con el encargo**: el encargo dice que el rótulo «no debe decir modo mixto»; la hoja de ruta (R6e e) y el diseño (§4 fila 10, «sin aclarar que es el del modo mixto») piden lo contrario: **aclarar** que esa cifra es la gasolina gastada en uso con GLP. Se sigue a los documentos fuente (D3) y se evita la expresión «modo mixto», que el usuario no entiende | Tarea 5 |
| (e) «de tus repostajes» | `features/lpg/ui/components/LpgConsumptionsCard.kt:89-101`: un único origen para toda la nota, pero con `fromRefuels = true` el consumo «solo con gasolina» **siempre** sale del coche (`LpgAnalysis.kt:85`) y el de GLP sale del coche si no hay repostajes de GLP (`:86`). Con solo repostajes de gasolina la nota dice «de tus repostajes» y ninguna de las dos cifras que enseña sale de ellos | Tarea 4 |
| (f) capacidad nominal | `features/garage/ui/components/BifuelSection.kt:59-66`: el deslizador «Depósito de GLP» no aclara que es la capacidad nominal | Tarea 7 |
| (g) rango del consumo con GLP | `core/domain/Vehicle.kt:69` `4.0..16.0`; 12 L/100 km × 1,35 = 16,2 no cabe. Sin test hoy. `BifuelSection.kt:79-88` recalcula `steps` solo | Tarea 8 |
| (h) emoji | `features/garage/ui/components/LpgPromoCard.kt:55` `Text("💡", …)`. `ArchitectureTest` no lo detecta (no «parece texto»): `KNOWN_LITERALS` no cambia. TalkBack lo lee («bombilla») aunque es decorativo | Tarea 7 |
| (i) `Vehicle.litersPerKmRoundTrip` | `Vehicle.kt:22-23`. Sin usos en `shared/src` (main ni tests), `androidApp/` ni `iosApp/` (búsqueda del 2026-10-24) | Tarea 8 |
| (j) `RangeReport.isLpg` y `Infinity` | `features/route/domain/RangeReport.kt:12,52`: `isLpg` sin lectores. `:46` `tankLiters / consumptionL100 * 100.0` da `Infinity` con consumo 0 (y un bifuel con `lpgConsumptionL100 = 0` da `totalRangeKm = Infinity`). **No se usa `totalRangeKm`** para arreglarlo: rompería la decisión de R6d de que el combustible base de un bifuel usa el depósito base; se hace pública `Vehicle.primaryRangeKm`, que ya devuelve 0 con consumo 0, y una autonomía 0 o infinita pasa a «desconocida» (si no, todos los tramos serían peligrosos «con unos 0 km») | Tarea 3 |
| (k) `detail_average_*` sin unidad | `features/stationdetail/ui/StationDetailContent.kt:443-447` con `formatDecimal(±diff, 2)` y «%1$s € menos que la media» | Tarea 6 |
| (l) `typicalLiters` con combustible de kilo | `ExploreViewModel.kt:212-216` lo calcula siempre; `Exploration.kt:114-120` ya no lo usa si `!f.fuel.isSoldByLiter` | **Se anota, no se arregla** (D4) |
| (m) otros flecos | `strings.xml:127` `editor_bifuel_description` dice «la autonomía con GLP en las rutas», pero desde R6d la ruta da la autonomía total. Búsqueda de «Ajustes», «de tus repostajes», «diésel» y «gasóleo» en `strings.xml`: nada más que contradiga R6c, R6d o R6f. La nota de R6b sobre `Bifuel.kt:23` y `LpgAnalysis` (multiplican por litros) no aplica: el GLP siempre es por litro | `editor_bifuel_description` en la Tarea 7 |

---

## 1. Decisiones

Las dos de producto (E4 y E6) figuran como «aplicada» en el diseño pero la hoja de ruta dice «Te toca confirmar». **Se aplica la recomendada y queda pendiente de confirmar por el usuario** (se anota así en el «Resultado» de R6e).

**E4 · Promesa de la calculadora de conversión en Garaje (`garage_lpg_convert`).**
- **A (recomendada, aplicada): quitar la promesa** y que la tarjeta diga lo que hace la pantalla para un coche sin GLP. *Pros*: deja de prometer algo que no existe; una línea de texto. *Contras*: quien piensa en convertir su coche no tiene ayuda.
- B: construir la calculadora (km al año, 1.500–3.000 € de kit, amortización) en R8. *Pros*: útil para quien convierte. *Contras*: la mayoría de los coches de GLP vienen de fábrica; los datos de coste son de prensa; mientras tanto el texto sigue mintiendo.
- C: dejar el texto. *Contras*: promesa sin soporte (fila 12 del diseño, «mal planteado»).
- *Razón*: A no cierra B; si el usuario quiere la calculadora, se añade en R8 con su texto.

**E6 · Rango del deslizador de precio máximo.**
- A: bajar el suelo fijo a 0,50. *Pros*: una línea. *Contras*: pierde resolución en la gasolina; sigue sin servir para el hidrógeno (9,90–25 €/kg) ni para el GNC por encima de 2,50.
- **B (recomendada, aplicada): escala por combustible, función pura del dominio.** *Pros*: resolución en cada caso; probado con tests; la UI no decide nada. *Contras*: una tabla que mantener.
- C: dos escalas, una por unidad (€/L y €/kg). *Pros*: menos casos. *Contras*: el GLP (€/L) sigue con suelo 1,00 o la gasolina pierde resolución; el hidrógeno no cabe en la de €/kg del GNC.
- *Razón*: es el único que arregla el fallo comprobado (197 de 991 estaciones de GLP por debajo de 1 €) y el del hidrógeno.

**D1 · Valores de la escala (sin preguntar, ajustables).** Mínimo, máximo (el máximo es «sin límite») y paso:

| Combustibles | Escala | Pasos | Base |
|---|---|---|---|
| Por defecto (gasolinas, gasóleos, bioetanol, metanol, amoníaco…) | 1,00–2,50 €/L, paso 0,05 | 29 (los de hoy) | escala actual |
| GLP | 0,50–1,50 €/L, paso 0,05 | 19 | GLP de 0,78 a 1,29 €/L (diseño §3, [CALCULADA]) |
| AdBlue | 0,50–1,50 €/L, paso 0,05 | 19 | **[SUPUESTA]**: AdBlue en surtidor por debajo de 1 €/L; sin dato en los documentos |
| GNC, GNL, biogás comprimido y licuado | 1,00–3,00 €/kg, paso 0,05 | 39 | GNC media 1,954 y GNL 1,826 €/kg (diseño §3.3); biogás **[SUPUESTA]** como el gas natural |
| Hidrógeno | 5,00–30,00 €/kg, paso 0,50 | 49 | dos estaciones, 9,90 y 25,00 €/kg (hoja de ruta, R6b) |

- Alternativa B: escala calculada con los precios cargados (mínimo y máximo de las estaciones). *Pros*: siempre encaja. *Contras*: depende de los datos y del radio, el deslizador cambia bajo el dedo, y con dos estaciones de hidrógeno no da una escala útil. *Razón de la tabla*: estable y probada.

**D2 · Qué pasa con el precio máximo al cambiar de combustible.**
- **A (recomendada, aplicada): se conserva solo si los dos combustibles comparten escala** (gasolinas y gasóleos entre sí, GNC ↔ GNL, GLP ↔ AdBlue); al cambiar de grupo, se quita. *Pros*: gasolina 95 → 98 a 1,60 sigue teniendo sentido; gasolina → GNC no conserva 1,60 «€/L» como si fuera €/kg (la media del GNC es 1,83–1,95: vaciaría casi toda la lista), ni gasolina → GLP filtra el GLP con un umbral de gasolina, ni gasolina → hidrógeno vacía la lista. *Contras*: de gasolina a gasóleo se conserva un máximo pensado para otro precio (mismo orden de magnitud y misma unidad).
- B: conservarlo si cabe en la escala nueva (mínimo ≤ precio < máximo). *Contras*: gasolina 1,60 → GNC lo conserva con otra unidad; gasolina 1,40 → GLP también: el fallo que se quiere evitar.
- C: quitarlo siempre al cambiar de combustible. *Pros*: más simple. *Contras*: molesta al cambiar entre gasolinas.
- D: dejarlo como hoy. *Contras*: lista vacía sin explicación y deslizador que no enseña el filtro que se aplica (el `Slider` recorta el valor a su rango).

**D3 · Rótulo del consumo real de Garaje para un bifuel** (punto e; ver la discrepancia de §0).
- **A (recomendada, aplicada): mantener el cálculo** (combustible base) y que el dominio marque que, en un bifuel, esa cifra es la gasolina gastada **usando el GLP**; la UI lo rotula «Gasolina real (con GLP)». *Pros*: es lo que piden la hoja de ruta y el diseño; no cambia el comportamiento probado (`GarageSummaryTest:76-88`); un campo y un texto. *Contras*: el dato que más le importa a un bifuel (su consumo de GLP) sigue sin estar en Garaje.
- B: en un bifuel, enseñar el consumo real **de GLP** con el rótulo «Consumo real con GLP». *Pros*: más útil; un bifuel que solo apunta repostajes de GLP dejaría de ver «Faltan datos». *Contras*: cambia un comportamiento probado y se solapa con la tarjeta «Tu ahorro con GLP» de R8 (diseño §6.3, fila 6).
- C: las dos cifras. *Contras*: rediseño de la tarjeta (R8).
- *Razón*: R6e es de arreglos pequeños sin rediseño; B queda propuesto para R8.

**D4 · `typicalLiters` con combustibles de kilo (punto l).**
- **A (recomendada, aplicada): no tocarlo y anotarlo.** *Pros*: inocuo (`Exploration.kt:114-120` no lo usa con kilos); sin riesgo. *Contras*: un cálculo de más al elegir GNC o hidrógeno.
- B: devolver 0 o no combinar el flujo para combustibles de kilo. *Pros*: limpio. *Contras*: un test y una rama para un cálculo barato que no se ve.

**Decisiones menores (sin preguntar):** (1) el motivo de la autonomía desconocida es un `enum` en el dominio (`RangeUnknown`: coche sin GLP, combustible de kilo, consumo 0), no tres booleanos; (2) `LpgConsumptions.fromRefuels` pasa a `lpgFromRefuels` («el consumo en modo GLP que se enseña sale de los repostajes»), su único lector es la nota; el consumo «solo con gasolina» se rotula siempre «datos del coche»; (3) el emoji pasa a recurso (no hay iconos extendidos y añadir `material-icons-extended` sería una dependencia nueva) y se oculta a TalkBack con `clearAndSetSemantics {}`; (4) `detail_average_*` usa `formatPrice` (tres decimales y unidad, como el resto de precios de la ficha); (5) la diferencia de la media no cambia de umbral (`PRICE_TOLERANCE`).

---

## 2. Estructura de ficheros

Producción (`shared/src/commonMain/kotlin/com/example/gasolineras/`):
- Crear `core/domain/MaxPriceScale.kt` (`MaxPriceScale`, `FuelType.maxPriceScale`, `Filters.withFuel`).
- `features/explore/ui/FiltersSheet.kt`, `features/explore/ui/ExploreViewModel.kt:346`.
- `core/domain/Vehicle.kt` (`primaryRangeKm` pública, `LPG_CONSUMPTION_RANGE`, quitar `litersPerKmRoundTrip`).
- `features/route/domain/RangeReport.kt`, `features/route/ui/components/RangeSection.kt`.
- `features/lpg/domain/LpgAnalysis.kt` (`LpgConsumptions`), `features/lpg/ui/components/LpgConsumptionsCard.kt`, `features/lpg/ui/LpgScreen.kt`.
- `features/garage/domain/GarageSummary.kt`, `features/garage/ui/components/RefuelsSummaryCard.kt`, `LpgPromoCard.kt`, `BifuelSection.kt`.
- `features/stationdetail/ui/StationDetailContent.kt`.
- `shared/src/commonMain/composeResources/values/strings.xml`.

Tests (`shared/src/commonTest/kotlin/com/example/gasolineras/`):
- Crear `core/domain/MaxPriceScaleTest.kt` y `core/domain/VehicleTest.kt`.
- `features/explore/ui/ExploreViewModelCharacterizationTest.kt`, `features/route/domain/RangeReportTest.kt`, `features/lpg/domain/LpgAnalysisTest.kt`, `features/garage/domain/GarageSummaryTest.kt`.

**Orden y reparto:** las tareas van **en serie** en el orden del documento: casi todas tocan `strings.xml` y comparten el build; en paralelo chocarían. Modelo sugerido por tarea en su título (Sonnet si hay lógica o TDD; Haiku si es mecánica). Para que el rojo sea de comportamiento y no de compilación, las tareas con lógica empiezan por un **esqueleto** que reproduce el comportamiento actual y los tests fallan por aserción.

Comando de test de una clase (con candado): `./gradlew :shared:testAndroidHostTest --tests "<clase con paquete>"`.

---

## 3. Tareas

### Tarea 1: Escala del precio máximo por combustible y `Filters.withFuel` (Sonnet, TDD)

**Files:** Create `core/domain/MaxPriceScale.kt`; Create test `core/domain/MaxPriceScaleTest.kt`; Modify `features/explore/ui/ExploreViewModel.kt:346`; Test `features/explore/ui/ExploreViewModelCharacterizationTest.kt`.

- [ ] **1.1 Esqueleto** (comportamiento de hoy: una escala para todos y `withFuel` que solo copia el combustible). `shared/src/commonMain/kotlin/com/example/gasolineras/core/domain/MaxPriceScale.kt`:

```kotlin
package com.example.gasolineras.core.domain

import kotlin.math.roundToInt

/**
 * Scale of the maximum price slider for one fuel, in the unit of its price ([priceUnit]). The top of the scale
 * ([max]) means "no limit".
 */
data class MaxPriceScale(val min: Double, val max: Double, val step: Double) {
    /** Intermediate stops between [min] and [max], as a slider counts them. */
    val steps: Int get() = ((max - min) / step).roundToInt() - 1

    /** The limit for a slider position: null at the top of the scale, otherwise rounded to cents. */
    fun limitAt(position: Double): Double? =
        if (position >= max - step / 2) null else (position * 100).roundToInt() / 100.0
}

private val DEFAULT_SCALE = MaxPriceScale(min = 1.0, max = 2.5, step = 0.05)

/** Scale of the maximum price for this fuel. */
val FuelType.maxPriceScale: MaxPriceScale
    get() = DEFAULT_SCALE

/** Changes the fuel; the maximum price is kept only if [fresh] shares the scale (and so the unit) of the current one. */
fun Filters.withFuel(fresh: FuelType): Filters = copy(fuel = fresh)
```

- [ ] **1.2 Tests que fallan.** `shared/src/commonTest/kotlin/com/example/gasolineras/core/domain/MaxPriceScaleTest.kt`:

```kotlin
package com.example.gasolineras.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MaxPriceScaleTest {

    @Test
    fun `given a gasoline when asking its scale then it is today's 1,00 to 2,50 in 29 steps`() {
        // WHEN
        val scale = FuelType.GASOLINE_95_E5.maxPriceScale

        // THEN
        assertEquals(MaxPriceScale(min = 1.0, max = 2.5, step = 0.05), scale)
        assertEquals(29, scale.steps)
    }

    @Test
    fun `given LPG when asking its scale then it starts at 0,50 so the cheap stations fit`() {
        // WHEN
        val scale = FuelType.LPG.maxPriceScale

        // THEN: LPG goes from 0,78 to 1,29 EUR/L
        assertEquals(MaxPriceScale(min = 0.5, max = 1.5, step = 0.05), scale)
        assertEquals(19, scale.steps)
    }

    @Test
    fun `given AdBlue when asking its scale then it is the LPG one`() {
        assertEquals(FuelType.LPG.maxPriceScale, FuelType.ADBLUE.maxPriceScale)
    }

    @Test
    fun `given natural gas or biogas when asking its scale then it is 1,00 to 3,00 per kilo`() {
        // GIVEN
        val gases = listOf(FuelType.CNG, FuelType.LNG, FuelType.BIOGAS_CNG, FuelType.BIOGAS_LNG)

        // WHEN
        val scales = gases.map { it.maxPriceScale }.toSet()

        // THEN: CNG averages 1,954 and LNG 1,826 EUR/kg
        assertEquals(setOf(MaxPriceScale(min = 1.0, max = 3.0, step = 0.05)), scales)
        assertEquals(39, scales.single().steps)
    }

    @Test
    fun `given hydrogen when asking its scale then both known prices fit below the top`() {
        // WHEN
        val scale = FuelType.HYDROGEN.maxPriceScale

        // THEN: the two stations sell at 9,90 and 25,00 EUR/kg
        assertEquals(MaxPriceScale(min = 5.0, max = 30.0, step = 0.5), scale)
        assertEquals(49, scale.steps)
        assertEquals(9.9, scale.limitAt(9.9))
        assertEquals(25.0, scale.limitAt(25.0))
    }

    @Test
    fun `given a slider position when reading the limit then the top is no limit and the rest is rounded to cents`() {
        // GIVEN
        val scale = FuelType.GASOLINE_95_E5.maxPriceScale

        // WHEN / THEN
        assertNull(scale.limitAt(2.5))
        assertNull(scale.limitAt(2.4999))
        assertEquals(1.23, scale.limitAt(1.234))
        assertEquals(1.05, scale.limitAt(1.05f.toDouble()))
    }

    @Test
    fun `given a maximum price that does not fit the new fuel when changing fuel then it is dropped`() {
        // GIVEN
        val gasoline = Filters(fuel = FuelType.GASOLINE_95_E5, maxPrice = 1.2)
        val lpg = Filters(fuel = FuelType.LPG, maxPrice = 0.8)

        // WHEN
        val hydrogen = gasoline.withFuel(FuelType.HYDROGEN)
        val backToGasoline = lpg.withFuel(FuelType.GASOLINE_95_E5)

        // THEN
        assertEquals(Filters(fuel = FuelType.HYDROGEN, maxPrice = null), hydrogen)
        assertEquals(Filters(fuel = FuelType.GASOLINE_95_E5, maxPrice = null), backToGasoline)
    }

    @Test
    fun `given a gasoline maximum price when changing to natural gas then it is dropped although it fits the scale`() {
        // GIVEN: 1,60 EUR/L would be read as 1,60 EUR/kg
        val gasoline = Filters(fuel = FuelType.GASOLINE_95_E5, maxPrice = 1.6)

        // WHEN
        val cng = gasoline.withFuel(FuelType.CNG)

        // THEN
        assertEquals(Filters(fuel = FuelType.CNG, maxPrice = null), cng)
    }

    @Test
    fun `given a maximum price and a fuel with the same scale when changing fuel then it is kept`() {
        // GIVEN
        val e5 = Filters(fuel = FuelType.GASOLINE_95_E5, maxPrice = 1.6, only24h = true)

        // WHEN
        val e98 = e5.withFuel(FuelType.GASOLINE_98_E5)

        // THEN
        assertEquals(e5.copy(fuel = FuelType.GASOLINE_98_E5), e98)
    }

    @Test
    fun `given no maximum price when changing fuel then there is still none`() {
        assertEquals(Filters(fuel = FuelType.CNG), Filters().withFuel(FuelType.CNG))
    }
}
```

En `ExploreViewModelCharacterizationTest.kt` (junto al test de `FiltersCleared`, ~línea 271), mismo patrón que ese test:

```kotlin
    @Test
    fun `given a maximum price when selecting a fuel whose scale does not reach it then the maximum price is cleared`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = viewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            vm.onEvent(ExploreEvent.MaxPriceChanged(1.2))

            // WHEN
            vm.onEvent(ExploreEvent.FuelSelected(FuelType.HYDROGEN))
            advanceUntilIdle()

            // THEN
            assertNull(vm.settled().filters.maxPrice)
        }
```

- [ ] **1.3 Ejecutar y ver el rojo** (con candado): `--tests "com.example.gasolineras.core.domain.MaxPriceScaleTest"` y `--tests "com.example.gasolineras.features.explore.ui.ExploreViewModelCharacterizationTest"`. Esperado: fallan por aserción los de GLP, AdBlue, gas, hidrógeno, los dos «dropped» y el del ViewModel; pasan el de gasolina, `limitAt`, «kept» y «no maximum price» (caracterizan lo que no cambia).
- [ ] **1.4 Implementación mínima.** En `MaxPriceScale.kt`, sustituir el getter y `withFuel`:

```kotlin
private val DEFAULT_SCALE = MaxPriceScale(min = 1.0, max = 2.5, step = 0.05)
private val LOW_LITER_SCALE = MaxPriceScale(min = 0.5, max = 1.5, step = 0.05)
private val GAS_SCALE = MaxPriceScale(min = 1.0, max = 3.0, step = 0.05)
private val HYDROGEN_SCALE = MaxPriceScale(min = 5.0, max = 30.0, step = 0.5)

/**
 * Scale of the maximum price for this fuel. LPG goes from 0.78 to 1.29 EUR/L and natural gas averages 1.83-1.95 EUR/kg
 * (Ministry data of 2026-10-22, docs/designs/2026-10-22-glp-evaluacion.md); hydrogen is sold at 9.90 and 25.00 EUR/kg.
 * ASSUMPTION: AdBlue (below 1 EUR/L) and biogas (like natural gas) have no data.
 */
val FuelType.maxPriceScale: MaxPriceScale
    get() = when (this) {
        FuelType.LPG, FuelType.ADBLUE -> LOW_LITER_SCALE
        FuelType.CNG, FuelType.LNG, FuelType.BIOGAS_CNG, FuelType.BIOGAS_LNG -> GAS_SCALE
        FuelType.HYDROGEN -> HYDROGEN_SCALE
        else -> DEFAULT_SCALE
    }

/**
 * Changes the fuel; the maximum price is kept only if [fresh] shares the scale (and so the unit and the price range)
 * of the current fuel: 1.60 EUR/L of gasoline means nothing for natural gas (EUR/kg) or LPG.
 */
fun Filters.withFuel(fresh: FuelType): Filters =
    copy(fuel = fresh, maxPrice = maxPrice?.takeIf { fresh.maxPriceScale == fuel.maxPriceScale })
```

En `ExploreViewModel.kt:346`: `is ExploreEvent.FuelSelected -> filters.update { it.withFuel(event.fuel) }` (import `com.example.gasolineras.core.domain.withFuel`). Los otros sitios que fijan `Filters.fuel` (`applyProfile`, `:455-461`, y `clearFilters`, `:443`) ya crean `Filters` sin `maxPrice`: no cambian.

- [ ] **1.5 Verde** en las dos clases (con candado).
- [ ] **1.6 Commit:** `git add shared/src/commonMain/kotlin/com/example/gasolineras/core/domain/MaxPriceScale.kt shared/src/commonTest/kotlin/com/example/gasolineras/core/domain/MaxPriceScaleTest.kt shared/src/commonMain/kotlin/com/example/gasolineras/features/explore/ui/ExploreViewModel.kt shared/src/commonTest/kotlin/com/example/gasolineras/features/explore/ui/ExploreViewModelCharacterizationTest.kt` y `git commit -m "fix: escala del precio máximo según el combustible"`.

### Tarea 2: El deslizador usa la escala (Haiku, mecánica)

**Files:** Modify `features/explore/ui/FiltersSheet.kt:54-57,131-140`.

- [ ] **2.1** Borrar `private const val MAX_PRICE_CAP = 2.5f` (`:57`) y el import `kotlin.math.roundToInt` (`:54`, sin más usos en el fichero). Añadir `import com.example.gasolineras.core.domain.maxPriceScale`. Sustituir el `Slider` de `:131-140` por:

```kotlin
                val scale = filters.fuel.maxPriceScale
                Slider(
                    value = (filters.maxPrice ?: scale.max).toFloat(),
                    onValueChange = { v -> onMaxPriceChange(scale.limitAt(v.toDouble())) },
                    valueRange = scale.min.toFloat()..scale.max.toFloat(),
                    steps = scale.steps
                )
```

La etiqueta (`:123-128`) no cambia: ya usa `filters.fuel.priceUnit.symbol`.
- [ ] **2.2** Compilar (con candado): `./gradlew :androidApp:assembleDebug`. Esperado: sin errores ni avisos (`allWarningsAsErrors`).
- [ ] **2.3 Commit:** `git add shared/src/commonMain/kotlin/com/example/gasolineras/features/explore/ui/FiltersSheet.kt` y `git commit -m "fix: el deslizador de precio máximo usa la escala del combustible"`.

### Tarea 3: Motivo de la autonomía desconocida en la ruta, sin `Infinity` y sin `isLpg` (Sonnet, TDD)

**Files:** Modify `core/domain/Vehicle.kt:40-42`, `features/route/domain/RangeReport.kt`, `features/route/ui/components/RangeSection.kt:122-128`, `strings.xml:222`; Test `features/route/domain/RangeReportTest.kt`.

- [ ] **3.1 Esqueleto** (comportamiento de hoy). En `RangeReport.kt`, añadir el `enum` y sustituir `isLpg`/`known` del `data class` por `unknown` con `known` derivado:

```kotlin
/** Why the range cannot be checked. */
enum class RangeUnknown {
    /** LPG on a car that has no LPG tank. */
    NO_LPG_ON_CAR,
    /** Natural gas, biogas or hydrogen: the car has no tank of a fuel sold by the kilo. */
    SOLD_BY_KILO,
    /** The car data gives no range (consumption 0). */
    NO_CONSUMPTION
}
```

En el `data class RangeReport`: quitar `val isLpg: Boolean` y `val known: Boolean`; añadir `/** null when the range is known. */ val unknown: RangeUnknown?` y, en el cuerpo, `val known: Boolean get() = unknown == null`. En `rangeReport`, de momento: `unknown = if (known) null else RangeUnknown.NO_LPG_ON_CAR` (con el `known` local actual) y quitar `isLpg = isLpg` del constructor.
- [ ] **3.2 Tests que fallan** en `RangeReportTest.kt` (importar `kotlin.test.assertNull` ya está; añadir lo que falte):
  - En el test existente `given LPG on a car without LPG when reporting then the range is unknown and nothing is dangerous` (`:72`), añadir `assertEquals(RangeUnknown.NO_LPG_ON_CAR, report.unknown)`.
  - En `given a fuel sold by the kilo when reporting then the range is unknown with or without bifuel` (`:135`), dentro del bucle, añadir `assertEquals(RangeUnknown.SOLD_BY_KILO, report.unknown)`.
  - Nuevos:

```kotlin
    @Test
    fun `given a car with consumption 0 when reporting then the range is unknown and finite`() {
        // GIVEN
        val noConsumption = Vehicle(tankLiters = 50, consumptionL100 = 0.0)

        // WHEN
        val report = assertNotNull(rangeReport(legs(10.0, 400.0, totalKm = 450.0), FuelType.GASOLINE_95_E5, noConsumption))

        // THEN
        assertEquals(RangeUnknown.NO_CONSUMPTION, report.unknown)
        assertEquals(0.0, report.drivingRangeKm)
        assertEquals(emptyList(), report.dangerous)
    }

    @Test
    fun `given a bifuel with LPG consumption 0 when reporting LPG then the range is unknown`() {
        // GIVEN
        val bifuel = Vehicle(tankLiters = 50, consumptionL100 = 6.0, bifuelLpg = true, lpgConsumptionL100 = 0.0)

        // WHEN
        val report = assertNotNull(rangeReport(legs(10.0, 400.0, totalKm = 450.0), FuelType.LPG, bifuel))

        // THEN
        assertEquals(RangeUnknown.NO_CONSUMPTION, report.unknown)
        assertEquals(0.0, report.drivingRangeKm)
        assertNull(report.lpgOnlyRangeKm)
    }

    @Test
    fun `given a known range when reporting then there is no unknown reason`() {
        // WHEN
        val report = assertNotNull(rangeReport(legs(50.0, 120.0, totalKm = 400.0), FuelType.GASOLINE_95_E5, car))

        // THEN
        assertNull(report.unknown)
    }
```

- [ ] **3.3 Rojo** (con candado, `--tests "com.example.gasolineras.features.route.domain.RangeReportTest"`): fallan por aserción `SOLD_BY_KILO` y los dos de consumo 0 (`Infinity`, `null` frente a `NO_CONSUMPTION`).
- [ ] **3.4 Implementación.** En `Vehicle.kt:40-42` quitar `private` de `primaryRangeKm` (KDoc: `/** Km the base tank gives on the base fuel alone (0 without consumption). */`). En `rangeReport`:

```kotlin
fun rangeReport(legs: List<LegWithoutStation>, fuel: FuelType, vehicle: Vehicle): RangeReport? {
    val firstLeg = legs.firstOrNull() ?: return null
    val isLpg = fuel == FuelType.LPG
    val lpgOnBifuel = isLpg && vehicle.bifuelLpg
    val rawRange = if (lpgOnBifuel) vehicle.totalRangeKm else vehicle.primaryRangeKm
    val drivingRange = rawRange.takeIf { it.isFinite() } ?: 0.0
    val unknown = when {
        !fuel.isSoldByLiter -> RangeUnknown.SOLD_BY_KILO
        isLpg && !vehicle.bifuelLpg -> RangeUnknown.NO_LPG_ON_CAR
        drivingRange <= 0.0 -> RangeUnknown.NO_CONSUMPTION
        else -> null
    }
    val inner = legs.filter { it.from != null && it.until != null }
    val longest = (inner.ifEmpty { legs }).maxBy { it.km }
    return RangeReport(
        drivingRangeKm = drivingRange,
        lpgOnlyRangeKm = if (lpgOnBifuel && unknown == null) vehicle.lpgRangeKm else null,
        unknown = unknown,
        noStationAtAll = legs.size == 1 && firstLeg.from == null && firstLeg.until == null,
        longest = longest,
        dangerous = if (unknown == null) inner.filter { it.km > drivingRange * SAFE_RANGE_SHARE } else emptyList(),
        firstLeg = firstLeg,
        lastLeg = legs.last()
    )
}
```

Actualizar la KDoc de `rangeReport` y del campo (`/** The range is known: ... */` desaparece con `known`). Un bifuel con consumo base 0 y GLP sigue con `totalRangeKm = lpgKm` (finito): conocido, como hoy.
- [ ] **3.5 Verde** en `RangeReportTest` (con candado).
- [ ] **3.6 UI y textos.** `strings.xml:222`, sustituir y añadir:

```xml
    <string name="route_range_unknown">Activa «Coche bifuel (GLP)» en Mi Coche › Editar coche para comprobar si te llega la autonomía.</string>
    <string name="route_range_sold_by_kilo">La autonomía no se calcula con gas natural, biogás ni hidrógeno: la app no guarda un depósito de esos combustibles.</string>
    <string name="route_range_no_consumption">Indica el consumo del coche en Mi Coche › Editar coche para comprobar si te llega la autonomía.</string>
```

En `RangeSection.kt` `RangeVerdict` (`:122-128`), añadir `val unknown = report.unknown` antes del `when` y sustituir solo su primera rama (`!report.known -> Text(stringResource(Res.string.route_range_unknown), …)`) por esta; las ramas `report.dangerous.isEmpty() ->` y `else ->` se quedan como están:

```kotlin
        unknown != null ->
            Text(stringResource(unknownText(unknown)), style = MaterialTheme.typography.bodySmall)
```

y añadir al final del fichero:

```kotlin
private fun unknownText(reason: RangeUnknown): StringResource = when (reason) {
    RangeUnknown.NO_LPG_ON_CAR -> Res.string.route_range_unknown
    RangeUnknown.SOLD_BY_KILO -> Res.string.route_range_sold_by_kilo
    RangeUnknown.NO_CONSUMPTION -> Res.string.route_range_no_consumption
}
```

(imports: `org.jetbrains.compose.resources.StringResource`, `com.example.gasolineras.features.route.domain.RangeUnknown`, y los dos recursos nuevos).
- [ ] **3.7** Comprobar que nadie más lee `isLpg` ni construye `RangeReport` (`Grep "isLpg|RangeReport\(" shared/src androidApp iosApp`): solo `RangeReport.kt`.
- [ ] **3.8 Commit:** `git add` de `Vehicle.kt`, `RangeReport.kt`, `RangeSection.kt`, `strings.xml`, `RangeReportTest.kt`; `git commit -m "fix: la ruta explica por qué no conoce la autonomía y no da Infinity"`.

### Tarea 4: Nota de consumos del GLP con el origen de cada cifra (Sonnet, TDD)

**Files:** Modify `features/lpg/domain/LpgAnalysis.kt:53-91`, `features/lpg/ui/components/LpgConsumptionsCard.kt:89-101`, `strings.xml:188-190`; Test `features/lpg/domain/LpgAnalysisTest.kt`.

- [ ] **4.1 Esqueleto.** En `LpgConsumptions`, sustituir `fromRefuels` por:

```kotlin
    /** The LPG mode consumption that is shown ([lpg]) was measured from the refuels instead of taken from the car data. */
    val lpgFromRefuels: Boolean,
```

y en `lpgConsumptions`, de momento, `lpgFromRefuels = real` (lo de hoy). En `LpgConsumptionsCard.kt:93` leer `consumptions.lpgFromRefuels`. En `LpgAnalysisTest.kt` cambiar los cuatro `result.fromRefuels` (`:69, :85, :118, :131`) por `result.lpgFromRefuels`.
- [ ] **4.2 Test que falla.** En `given sparse gasoline refuels of a bifuel when choosing the consumptions then they measure the gasoline burned in LPG mode` (`:74-87`), cambiar `assertTrue(result.fromRefuels)` por `assertFalse(result.lpgFromRefuels)` con el comentario `// the LPG figure shown is still the car data: only the gasoline in LPG mode was measured`. El de `:107` (repostajes de GLP) queda en `assertTrue(result.lpgFromRefuels)`.
- [ ] **4.3 Rojo** (con candado, `--tests "com.example.gasolineras.features.lpg.domain.LpgAnalysisTest"`): falla por aserción el de `:74`.
- [ ] **4.4 Implementación:** `lpgFromRefuels = real && lpg != null`. Actualizar la KDoc de `lpgConsumptions` si nombra `fromRefuels`.
- [ ] **4.5 Verde** en `LpgAnalysisTest`.
- [ ] **4.6 Textos y UI.** `strings.xml:188-190`:

```xml
    <string name="lpg_consumptions_note">Consumos: %1$s L/100 km solo con %2$s (datos del coche); en modo GLP, %3$s (%4$s).</string>
    <string name="lpg_origin_refuels">de tus repostajes</string>
    <string name="lpg_origin_car">datos del coche</string>
```

(se borra `lpg_origin_settings`). En `LpgConsumptionsCard.kt` `consumptionsNote`:

```kotlin
    val origin = stringResource(
        if (consumptions.lpgFromRefuels) Res.string.lpg_origin_refuels else Res.string.lpg_origin_car
    )
    return stringResource(
        Res.string.lpg_consumptions_note,
        formatDecimal(consumptions.primary, 1),
        primaryName,
        lpgMode,
        origin
    )
```

(import `lpg_origin_car` en lugar de `lpg_origin_settings`).
- [ ] **4.7** `Grep "lpg_origin_settings|fromRefuels" shared/src`: sin resultados.
- [ ] **4.8 Commit:** `git add` de `LpgAnalysis.kt`, `LpgConsumptionsCard.kt`, `strings.xml`, `LpgAnalysisTest.kt`; `git commit -m "fix: la nota de consumos del GLP dice de dónde sale cada cifra"`.

### Tarea 5: Rótulo del consumo real de un bifuel en Garaje (Sonnet, TDD; D3·A)

**Files:** Modify `features/garage/domain/GarageSummary.kt`, `features/garage/ui/components/RefuelsSummaryCard.kt:127-131`, `strings.xml:57`; Test `features/garage/domain/GarageSummaryTest.kt`.

- [ ] **5.1 Esqueleto.** En `GarageSummary` añadir, tras `consumption`:

```kotlin
    /** On a bifuel the consumption is the base fuel burned while driving on LPG (mostly cold starts), not alone. */
    val consumptionWithLpg: Boolean,
```

y en `garageSummary`, de momento, `consumptionWithLpg = false`.
- [ ] **5.2 Tests que fallan** en `GarageSummaryTest.kt`:

```kotlin
    @Test
    fun `given a bifuel car with gasoline refuels when summarizing then the consumption is marked as burned with LPG`() {
        // GIVEN
        val bifuel = Vehicle(bifuelLpg = true, baseFuel = FuelType.GASOLINE_95_E5)
        val refuels = listOf(
            refuel(2, day = 10, FuelType.GASOLINE_95_E5, liters = 12.0, price = 1.6, km = 3000),
            refuel(1, day = 0, FuelType.GASOLINE_95_E5, liters = 40.0, price = 1.6, km = 1000)
        )

        // WHEN
        val summary = garageSummary(profile(bifuel), refuels)

        // THEN
        assertNotNull(summary.consumption)
        assertTrue(summary.consumptionWithLpg)
    }

    @Test
    fun `given a car without LPG when summarizing then the consumption is not marked as burned with LPG`() {
        // GIVEN
        val refuels = listOf(
            refuel(2, day = 10, FuelType.GASOLINE_95_E5, liters = 35.0, price = 1.7, km = 1500),
            refuel(1, day = 0, FuelType.GASOLINE_95_E5, liters = 40.0, price = 1.6, km = 1000)
        )

        // WHEN
        val summary = garageSummary(profile(), refuels)

        // THEN
        assertFalse(summary.consumptionWithLpg)
    }
```

(imports `kotlin.test.assertTrue`, `kotlin.test.assertFalse`).
- [ ] **5.3 Rojo** (con candado, `--tests "com.example.gasolineras.features.garage.domain.GarageSummaryTest"`): falla por aserción el del bifuel.
- [ ] **5.4 Implementación:** `consumptionWithLpg = vehicle.bifuelLpg`; añadir a la KDoc de `garageSummary` que en un bifuel la cifra es la gasolina gastada usando el GLP.
- [ ] **5.5 Verde.**
- [ ] **5.6 Texto y UI.** `strings.xml`, tras `garage_consumption_label` (`:57`):

```xml
    <string name="garage_consumption_label_lpg">Gasolina real (con GLP)</string>
```

`RefuelsSummaryCard.kt:128-129`:

```kotlin
                            text = stringResource(
                                if (summary.consumptionWithLpg) {
                                    Res.string.garage_consumption_label_lpg
                                } else {
                                    Res.string.garage_consumption_label
                                }
                            ),
```

(import `garage_consumption_label_lpg`). No se cambia qué se mide (D3·A); D3·B queda para R8.
- [ ] **5.7 Commit:** `git add` de `GarageSummary.kt`, `RefuelsSummaryCard.kt`, `strings.xml`, `GarageSummaryTest.kt`; `git commit -m "fix: Garaje aclara que el consumo real de un bifuel es la gasolina usada con GLP"`.

### Tarea 6: Textos de la pantalla del GLP sin estaciones y diferencia con la media con unidad (Haiku, sin lógica)

**Files:** Modify `features/lpg/ui/LpgScreen.kt:164-174`, `features/stationdetail/ui/StationDetailContent.kt:443-447`, `strings.xml:159,246-247`.

- [ ] **6.1 `lpg_no_stations_text`** (`strings.xml:159`): el cuerpo para «falta el GLP» deja de decir que hay gasolina a mano (puede no haberla: si faltan los dos, el dominio da `lpgMissing = true`), y se añade el de «falta el combustible base»:

```xml
    <string name="lpg_no_stations_text">Prueba con un radio mayor; mientras, tu coche sigue funcionando con %1$s.</string>
    <string name="lpg_no_base_text">Prueba con un radio mayor: sin una gasolinera de %1$s cerca no hay con qué comparar el GLP.</string>
```

`LpgScreen.kt` `NoStationsNotice`, el `text`:

```kotlin
        text = if (analysis.lpgMissing) {
            stringResource(Res.string.lpg_no_stations_text, primaryName)
        } else {
            stringResource(Res.string.lpg_no_base_text, primaryName)
        }
```

(import `lpg_no_base_text`).
- [ ] **6.2 `detail_average_*`** (`strings.xml:246-247`), con la unidad a través de `formatPrice` (`ArchitectureTest` prohíbe «€/L» y «€/kg» en `strings.xml`):

```xml
    <string name="detail_average_below">%1$s menos que la media de %2$s</string>
    <string name="detail_average_above">%1$s más que la media de %2$s</string>
```

`StationDetailContent.kt:445,447`: `formatDecimal(-diff, 2)` → `formatPrice(-diff, fuel)` y `formatDecimal(diff, 2)` → `formatPrice(diff, fuel)` (`formatPrice` ya está importado, `:451`). Si `formatDecimal` queda sin uso en el fichero, quitar su import.
- [ ] **6.3** Compilar Android (con candado) y `--tests "com.example.gasolineras.ArchitectureTest"`: en verde.
- [ ] **6.4 Commit:** `git add` de `LpgScreen.kt`, `StationDetailContent.kt`, `strings.xml`; `git commit -m "fix: textos sin estaciones de la pantalla del GLP y unidad en la diferencia con la media"`.

### Tarea 7: Garaje y editor: promesa de conversión, emoji, capacidad nominal y descripción del bifuel (Haiku, sin lógica)

**Files:** Modify `features/garage/ui/components/LpgPromoCard.kt:54-56`, `features/garage/ui/components/BifuelSection.kt:59-73`, `strings.xml:65,127,129`.

- [ ] **7.1 Textos** (`strings.xml`):

```xml
    <string name="garage_lpg_convert">¿Tu coche lleva GLP? Actívalo en Editar coche y compara lo que te cuesta cada combustible en tu zona.</string>
    <string name="garage_lpg_icon">💡</string>
    <string name="editor_bifuel_description">Activa la comparativa con GLP y la autonomía de los dos depósitos en las rutas.</string>
    <string name="editor_lpg_tank_note">Capacidad nominal, la de la ficha técnica: al repostar solo entra hasta el 80 %.</string>
```

(`garage_lpg_convert` y `editor_bifuel_description` se sustituyen en su sitio; `garage_lpg_icon` tras `garage_lpg_convert`; `editor_lpg_tank_note` tras `editor_lpg_tank_title`). E4·A.
- [ ] **7.2 Emoji** (`LpgPromoCard.kt:55`):

```kotlin
                        Text(
                            stringResource(Res.string.garage_lpg_icon),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.clearAndSetSemantics {}
                        )
```

(imports `androidx.compose.ui.semantics.clearAndSetSemantics` y `com.example.gasolineras.resources.garage_lpg_icon`; es decorativo, TalkBack no lo lee). `KNOWN_LITERALS` no cambia.
- [ ] **7.3 Capacidad nominal** (`BifuelSection.kt`, tras el `SliderRow` del depósito de GLP, `:66`, antes de `LpgConsumption(...)`):

```kotlin
        Text(
            text = stringResource(Res.string.editor_lpg_tank_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
```

(import `editor_lpg_tank_note`).
- [ ] **7.4** Compilar Android y `--tests "com.example.gasolineras.ArchitectureTest"` (con candado): en verde.
- [ ] **7.5 Commit:** `git add` de `LpgPromoCard.kt`, `BifuelSection.kt`, `strings.xml`; `git commit -m "fix: Garaje sin promesa de conversión, emoji a recurso y capacidad nominal del GLP"`.

### Tarea 8: Rango del consumo con GLP y `litersPerKmRoundTrip` (Haiku; un test)

**Files:** Modify `core/domain/Vehicle.kt:22-23,69`; Create test `core/domain/VehicleTest.kt`.

- [ ] **8.1 Test que falla.** `shared/src/commonTest/kotlin/com/example/gasolineras/core/domain/VehicleTest.kt`:

```kotlin
package com.example.gasolineras.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VehicleTest {

    @Test
    fun `given a 12 L per 100 km car that burns 35 percent more on LPG when checking the LPG range then it fits`() {
        // GIVEN
        val lpgConsumption = 12.0 * 1.35

        // WHEN
        val range = Vehicle.LPG_CONSUMPTION_RANGE

        // THEN
        assertTrue(lpgConsumption in range)
        assertEquals(4.0..20.0, range)
    }
}
```

- [ ] **8.2 Rojo** (con candado, `--tests "com.example.gasolineras.core.domain.VehicleTest"`): falla por aserción (16,2 fuera de 4,0..16,0).
- [ ] **8.3** `Vehicle.kt:69`: `val LPG_CONSUMPTION_RANGE = 4.0..20.0`. El deslizador del editor (`BifuelSection.kt:79-88`) recalcula los pasos (31) solo.
- [ ] **8.4 Verde.**
- [ ] **8.5 Quitar `litersPerKmRoundTrip`** (`Vehicle.kt:22-23`, propiedad y KDoc). Antes, `Grep "litersPerKmRoundTrip"` en `shared/`, `androidApp/` e `iosApp/` (o el agente `callsites`): solo la definición. Compilar Android (con candado).
- [ ] **8.6 Commit:** `git add` de `Vehicle.kt` y `VehicleTest.kt`; `git commit -m "fix: el consumo con GLP admite hasta 20 L/100 km y fuera litersPerKmRoundTrip"`.

### Tarea 9: Verificación completa y cierre (sesión principal)

- [ ] **9.1 Tests ×3** (con candado, una vez cada uno): `./gradlew :shared:testAndroidHostTest --rerun-tasks`. **Línea base actual: 524 tests en verde**; tras el plan, 524 + los nuevos (17: 10 de `MaxPriceScaleTest`, 1 del ViewModel, 3 de `RangeReportTest`, 2 de `GarageSummaryTest`, 1 de `VehicleTest`; esperado 541); anotar la cifra exacta.
- [ ] **9.2** `./gradlew :shared:detekt` (solo hallazgos nuevos; si sale `MagicNumber` en `MaxPriceScale.kt`, las constantes ya son `private val` con nombre).
- [ ] **9.3 Puerta de iOS:** `./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:compileKotlinIosArm64 :shared:compileIosMainKotlinMetadata :shared:compileTestKotlinIosSimulatorArm64`.
- [ ] **9.4** `./gradlew :androidApp:assembleDebug`.
- [ ] **9.5 Búsquedas finales** (sin resultados): `Grep "MAX_PRICE_CAP|litersPerKmRoundTrip|lpg_origin_settings|fromRefuels|isLpg =" shared/src`; `Grep "Ajustes" strings.xml` solo en `settings_title`.
- [ ] **9.6 Documentación:** marcar R6e en `docs/hoja-de-ruta.md` con «Resultado» (E4·A, E6·B y D1–D4 aplicadas y **pendientes de confirmar**; (c) `lpg_limit_bad` ya estaba arreglado por R6f; (l) anotado sin arreglar; D3·B propuesto para R8; cifra de tests); línea base de tests en `AGENTS.md` §2; `mobiai brain save` con D1–D3; traspaso `docs/handoff/2026-10-24-glp-r6e.md`. Commit `docs: R6e hecho`.
- [ ] **9.7 No verificado** (anotar en el traspaso): aspecto en el emulador del deslizador con GLP e hidrógeno, la nota de consumos, Garaje y la ruta con GNC; sin tests de UI hasta R11. iOS enlazado necesita Mac.

---

## 4. Autorrevisión

- **Cobertura:** (a) Tareas 1–2; (b) Tareas 3 (`route_range_unknown` y textos por motivo) y 4 (`lpg_origin_settings`); (c) Tarea 6 (`lpg_limit_bad` descartado, §0); (d) Tarea 7; (e) Tareas 5 y 4; (f) Tarea 7; (g) Tarea 8; (h) Tarea 7; (i) Tarea 8; (j) Tarea 3; (k) Tarea 6; (l) D4, sin tarea; (m) `editor_bifuel_description` en la Tarea 7.
- **Tipos:** `MaxPriceScale(min, max, step)`, `steps`, `limitAt`, `FuelType.maxPriceScale`, `Filters.withFuel`; `RangeUnknown` y `RangeReport.unknown`/`known`; `LpgConsumptions.lpgFromRefuels`; `GarageSummary.consumptionWithLpg`; `Vehicle.primaryRangeKm` pública. Los mismos nombres en tests, producción y UI.
- **Riesgos:** los pasos de 0,05 en `Float` (1,05f → 1,0499…) se redondean a céntimos en `limitAt` (test incluido); `assertEquals(4.0..20.0, range)` compara rangos de `Double` por valor; si `--tests` no filtra en `testAndroidHostTest`, ejecutar la tarea entera.
