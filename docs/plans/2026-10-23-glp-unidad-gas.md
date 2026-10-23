# R6b · Unidad del gas natural (GNC/GNL) y del hidrógeno — Plan

> Rama `fix/unidad-gas-natural` (desde `origin/master`, `6cd2c3e`). Bloque R6b de `docs/hoja-de-ruta.md`. Estado: **aprobado por el usuario con D1–D3 como están y ejecutado el 2026-10-23** (438 tests en verde ×3, detekt, iOS y `assembleDebug`). Se ejecuta con `mobiai-mobile-executing-plans-with-subagents` (un subagente por tarea, en serie). Fecha: 2026-10-23.

## 1. Qué he encontrado

### 1.1 La unidad ya tiene fuente oficial (se cierra el «Te toca» del bloque)

El **Anexo I de la Orden ITC/2308/2007** (la que obliga a las estaciones a mandar sus precios al Ministerio; versión modificada, publicada por el MITECO, 51 páginas) dice, en la sección de suministro a vehículos:

> «Todos los precios se darán en euros por litro, salvo PVPGNC, PVPGNL y PVPH2, que se darán en €/kg.»

y define `PVPGNC` («euros por kg de gas natural»), `PVPGNL` («euros por kg de gas natural licuado») y `PVPH2` («euros por kg de hidrógeno»). Texto extraído y guardado en `side-session-notes/…/r6b-anexo-orden-itc2308-2007.txt`.
URL: <https://www.miteco.gob.es/content/dam/miteco/es/energia/files-1/risp/normativa/Documents/anexo_1_%20orden_ITC2308200.pdf>. Lo leí yo (texto extraído con `pdftotext`; la cabecera del PDF solo dice «Anexo I»: que sea la versión modificada lo dice el título del enlace, no el documento).

| Combustible del servicio | Unidad | Marca |
|---|---|---|
| GNC, GNL, hidrógeno | **€/kg** | **[VERIFICADA]** (Orden ITC/2308/2007, anexo I) |
| Gasolinas, gasóleos, GLP, bioetanol, biodiésel, renovables, AdBlue… | €/L | **[VERIFICADA]** para «todos salvo» los tres anteriores |
| Biogás comprimido y licuado | €/kg | **[SUPUESTA]**: el anexo no los nombra; son el mismo gas vendido como GNC/GNL. Ver decisión D1 |
| Metanol, amoníaco | €/L | **[SUPUESTA]** por defecto (regla «todos salvo») |

Esto sustituye al «supuesto bien apoyado» (Motor.es) de R6 y R6a: la hoja de ruta y el diseño se actualizan.

### 1.2 Estado real del código (comprobado)

- **El modelo del coche no tiene que cambiar.** `Vehicle`, `Consumption` y `LpgAnalysis` solo conocen gasolina, diésel y GLP (litros). No existe coche de gas natural (E3: no modelarlo) y **no se pueden registrar repostajes de GNC/GNL**: `refuelFuelOptions` ofrece solo los chips primarios (gasolinas, diésel, GLP) o `[GLP, base]`. Por tanto el coste por 100 km, la autonomía y la comparación del GLP **no se ven afectados** por la unidad; el encargo suponía que sí, y no es así. Un test lo fija (T4).
- **El problema está en la presentación y en tres cálculos que multiplican un precio por litros**:
  1. «€/L» fijo en: `Formats.kt` (`formatPrice`, `formatDifference` —esta última sin ningún uso—), `Price.kt` (dos veces), `StationDetailContent.kt:364`, widget (`GasolinerasWidget.kt:80` y la descripción accesible «euros por litro»), notificación de alertas (`Alerts.android.kt:152,158`), y los textos `favorites_dialog_threshold`, `filters_max_price_value`, `detail_cheaper_*`, `price_spoken` (TalkBack), `bestday_summary` («cént./L»). `refuels_*` es siempre en litros y se queda.
  2. **«Llenar X €»** (`StationCard.kt:89`, `tankCost`) y **«cuesta X €/L menos (Y € en N L)»** de la ficha (`StationDetailContent.kt:382-410`) multiplican un precio por kg por los litros del depósito de la gasolina: cifra sin sentido.
  3. **«Mejor»** (`Exploration.kt:113`, `realCost`): precio en €/kg × litros típicos de repostaje + precio × L/100 km del coche de gasolina × distancia: otra mezcla. Con ella, «Ahorras X €» de las tarjetas también es falso.
- La unidad **sale del tipo de combustible** (no existe hoy: el `enum FuelType` no la tiene) y la UI solo la pinta.

## 2. Diseño

- `core/domain/FuelUnit.kt` (nuevo, Kotlin puro): `enum class PriceUnit { PER_LITER, PER_KILOGRAM }`; `val FuelType.priceUnit`; `val FuelType.isSoldByLiter`; `fun FuelType.fillLiters(tankLiters: Int): Int` (= `tankLiters` para los de litro, `0` para los de kilo) y `fun Vehicle.fillLitersFor(fuel: FuelType): Int = fuel.fillLiters(tankLiters)`. **El nombre `fillLitersFor` es el que R6c ya prevé** (le añadirá el depósito útil del GLP); aquí solo hace la parte de la unidad. La función sobre el combustible existe porque la ficha solo recibe un `Int` (`state.tankLiters`) y no un `Vehicle`.
- `core/utils/Formats.kt`: `PriceUnit.symbol` («€/L», «€/kg») y `PriceUnit.measure` («L», «kg»); `formatPrice(price, fuel)` (la unidad sale del combustible; **sin valor por defecto**, para que el compilador señale cada llamada); se borra `formatDifference` (sin usos). Es la excepción documentada de `Formats.kt` en `AGENTS.md` §6: un símbolo de unidad no se traduce.
- UI: `PricePill(price, fuel, level, …)`, `PriceCard`, `spokenPrice(price, fuel)` y los textos con la unidad como parámetro `%s`; dos textos nuevos para TalkBack (`price_spoken_kg`) y las variantes de `detail_cheaper_*` sin el tramo «en N L». Todo en `strings.xml`.
- Comportamiento con combustibles de kilo:
  - `tankCost` / «Llenar X €»: se oculta (`fillLitersFor` = 0 → `tankCost` ya devuelve `null`). **Sin tocar ViewModels**: los composables que hoy pasan `vehicle.tankLiters` pasan `vehicle.fillLitersFor(fuel)`; la ficha, que solo tiene el `Int`, llama a `fuel.fillLiters(state.tankLiters)`.
  - Comparación de la ficha: sin el tramo «(Y € en N L)» cuando `tankLiters <= 0`.
  - «Mejor»: `realCost = null` (y por tanto sin «Ahorras»); con orden «Mejor» y un combustible de kilo se ordena por **precio** (después distancia), igual que ya hace la app sin ubicación. Ver decisión D2.
- **No se toca**: `Vehicle.kt`, `Consumption.kt`, `LpgAnalysis.kt`, `Bifuel.kt`, Room (`ProfileEntity`, esquemas), `StorageErrors.kt`, `ExploreViewModel`, `StationDetailViewModel` y las pantallas de lectura de Room (los edita R4b). Tampoco R6c–R6f: ni el depósito útil del GLP, ni la autonomía de la ruta con gas natural (`RangeReport`, R6d), ni el rango del deslizador de precio máximo (R6e: con hidrógeno, 9,90–25 €/kg, el deslizador de 1–2,5 no sirve, y lo recoge ese bloque), ni la selección «Mejor» con consumo de GLP (R6c). El único solape es de líneas sueltas: `Exploration.kt:113` y `StationDetailContent.kt` (el bloque ya prevé que R6b va antes).

### 2.1 Solape con R4b (comprobado)

La rama `fix/aviso-lectura-room` (R4b, solo tiene commits de plan; el worktree de ejecución está parado) nombra `App.kt`, `AppErrorExt.kt` y `StorageErrors.kt`; **ninguno está en mi lista**. No sé qué ViewModels tocará (su plan no los enumera): por eso no toco ninguno. Las únicas pantallas con lectura de Room que aparecen en mi lista son `FavoriteRow`, `AlertsDialog` y las de Garaje vía `formatPrice`: en ellas el cambio es de una línea (la llamada a `formatPrice(…, fuel)` y el texto de la unidad), y si R4b llega a editarlas, el conflicto se resuelve a mano. La coordinadora decide el orden de integración.

## 3. Decisiones que le tocan al usuario (aplicada la recomendada; todas se revierten cambiando una tabla o una línea)

**D1 · Biogás comprimido/licuado, metanol y amoníaco (el anexo no los nombra).**
- A (**aplicada**): biogás en €/kg (es el mismo gas vendido por kilo), metanol y amoníaco en €/L (regla «todos salvo»). *Pros*: coherente con GNC/GNL; el biogás se vende donde se vende el GNC. *Contras*: supuesto sin fuente para esos cuatro; si el Ministerio los publica por litro, se muestra mal.
- B: todo lo que no cita el anexo en €/L. *Pros*: solo afirmo lo verificado. *Contras*: el biogás saldría con la unidad del GNC equivocada.
- C: sin unidad (solo el número) para los no verificados. *Pros*: no afirma nada falso. *Contras*: una excepción más en cada pantalla; peor para el usuario.
- *Razón*: A. Hay pocas estaciones con esos precios y está marcado `[SUPUESTA]` en el KDoc; cambiarlo es una línea de la tabla.

**D2 · «Mejor» con un combustible de kilo (GNC, GNL, hidrógeno, biogás).**
- A (**aplicada**): sin coste real ni «Ahorras»; «Mejor» ordena por precio y después distancia. *Pros*: no inventa cifras; es lo que ya hace la app sin ubicación; sin código nuevo en la UI. *Contras*: «Mejor» deja de ponderar la distancia para estos combustibles (quien tenga una gasinera lejana verá antes la más barata).
- B: ordenar por distancia. *Pros*: a la gasinera más cercana. *Contras*: ignora el precio, que es lo que se mira en un combustible con 97 estaciones.
- C: calcular el coste con un consumo en kg/100 km. *Pros*: respuesta completa. *Contras*: requiere un coche de gas natural (E3 dice no modelarlo).
- *Razón*: A, y se revisa si el usuario decide modelar el coche de gas natural (E3).

**D3 · Qué hacer con «Llenar X €» y «N € en N L» para los combustibles de kilo.**
- A (**aplicada**, la recomendada por R6a): ocultarlos. *Pros*: ninguna cifra falsa. *Contras*: el usuario de GNC no ve cuánto cuesta llenar (no hay depósito en kg en el modelo).
- B: mostrarlos con un depósito en kg. *Contras*: necesita campo nuevo en `Vehicle`, o sea esquema de Room y E3.

**D4 · Hidrógeno (sin cambio de decisión, solo confirmación).** Entra en €/kg porque el anexo lo dice (`PVPH2`), ya no es `[SUPUESTA]`.

## 4. Tareas (TDD: cada tarea escribe el test, lo ve fallar y arregla)

> Reglas de la sesión: Gradle siempre con el candado (`L="$(cygpath -u "$TEMP")/gasolineras-gradle.lock"; until mkdir "$L" 2>/dev/null; do sleep 20; done; ./gradlew <tareas> --console=plain -q 2>&1 | tail -30; rmdir "$L"`); sin dependencias; textos en recursos; solo `git add` de ficheros concretos; un commit local por tarea con prefijo y `Co-Authored-By`; sin push, PR ni merge. Para que el rojo sea de comportamiento y no de compilación, cada tarea empieza por un **esqueleto** que devuelve el comportamiento actual (p. ej. `priceUnit` = litros para todos) y los tests fallan por aserción.

- [x] **1. Dominio de la unidad.** `core/domain/FuelUnit.kt` y `FuelUnitTest` (`commonTest/…/core/domain/`): **un caso por combustible** (los 23 de `FuelType.entries`, con una tabla esperada y una comprobación de que no falta ninguno) → `priceUnit`; `isSoldByLiter`; `FuelType.fillLiters(tankLiters)` y `Vehicle.fillLitersFor(fuel)` (gasolina → depósito, GNC → 0, GLP → depósito). Rojo: GNC/GNL/biogás/hidrógeno salen en litros con el esqueleto.
- [x] **2. Formato.** `FormatsTest`: `formatPrice(1.892, CNG)` = «1,892 €/kg»; GNL; hidrógeno «9,900 €/kg»; GLP «1,100 €/L»; gasolina «1,659 €/L». `PriceUnit.symbol/measure`. Se borra `formatDifference`. Se actualizan las llamadas existentes de `formatPrice` con su combustible (el compilador las lista; 22 sitios en ~12 ficheros más `Alerts.android.kt`).
- [x] **3. «Mejor» y «Llenar» sin litros para los combustibles de kilo.** Test del motor `explore` (en `commonTest/…/features/explore/`): con GNC y ubicación, `realCost == null` y `savings == null` en todos los resultados; con orden «Mejor» el resultado sale por precio y luego distancia; **caracterización**: con gasolina y con GLP, `realCost` no cambia (valor actual). `Exploration.kt:113` y `sortResults`. Test de `refuelFuelOptions`: ninguna opción (bifuel o no) es de kilo (el modelo `Refuel.pricePerLiter` sigue siendo cierto). Los composables que pasan `tankLiters` (`StationsSheetContent.kt:90,191`) pasan `vehicle.fillLitersFor(state.filters.fuel)`; `fillLitersFor` y `fillLiters` se prueban en T1.
- [x] **4. Presentación con la unidad del combustible.** `Price.kt` (`PricePill` recibe el combustible), `StationDetailContent.kt` (`PriceCard`, `PriceTable`, texto de compartir, `ComparisonLine` con su combustible y sin el tramo «en N L» cuando no hay litros; su `tankLiters` sale de `fuel.fillLiters(state.tankLiters)` en el punto donde se compone la pantalla, sin tocar el ViewModel), `FavoriteRow`, `AlertsDialog`, `RouteRow`, `RouteSummary`, `SuggestionsPanel`, `StationsSheetContent`, `LpgFuelCard`, `LpgConsumptionsCard` (aquí solo la llamada), `FiltersSheet`, `BestDay`/`PriceChart` (TalkBack y «cént./L»), `SpokenText.kt`. Textos: `favorites_dialog_threshold`, `filters_max_price_value`, `detail_cheaper_*` (+ dos variantes sin litros), `bestday_summary`, `price_spoken` (+ `price_spoken_kg`) pasan a recibir la unidad. No hay tests de UI (R11): la garantía es el compilador (el parámetro es obligatorio), el test T5 y el emulador.
- [x] **5. Plataforma.** Widget (`GasolinerasWidget.kt` guarda el combustible y pinta `formatPrice(price, fuel)`; la descripción accesible dice «por litro»/«por kilo» según el combustible) y notificación de alertas (`Alerts.android.kt`: `formatPrice(price, f.fuel)`). Sin test unitario (Android, sin entorno de prueba); se comprueba con `assembleDebug` y en el emulador.
- [x] **6. Guarda de arquitectura.** En `ArchitectureTest` (que solo recorre `commonMain`, `androidMain` e `iosMain` de `:shared`; **`androidApp` queda fuera de la guarda**, no se amplía el cargador, y el widget se cubre con `assembleDebug` y la revisión): ningún fichero de esos tres conjuntos contiene el literal `"€/L"` ni `"€/kg"` fuera de `Formats.kt` (la unidad sale del tipo de combustible, no de la UI), y `strings.xml` solo tiene «€/L» en los textos de repostajes (litros). Rojo: hoy hay cinco literales en el código de `:shared` (`Formats.kt` los conservará) y cinco textos de `strings.xml` con «€/L» que no son de repostajes; el del widget queda fuera de la guarda.
- [x] **7. Documentación y memoria.** `docs/hoja-de-ruta.md` (R6b marcada, con `Resultado` y la fuente; aviso en R6e del deslizador con hidrógeno), nota en `docs/designs/2026-10-22-glp-modelo-design.md` §6 (unidad verificada), `mobiai brain save` con la decisión y la fuente, línea base de tests en `AGENTS.md` §2, traspaso `docs/handoff/2026-10-23-r6b-unidad-gas.md`.
- [x] **8. Verificación completa tras el último cambio** (`mobiai-mobile-verification`): `:shared:testAndroidHostTest --rerun-tasks` **×3**, `:shared:detekt` (sin tocar la línea base), puerta de iOS (`compileKotlinIosSimulatorArm64`, `compileKotlinIosArm64`, `compileIosMainKotlinMetadata`, `compileTestKotlinIosSimulatorArm64`) y `:androidApp:assembleDebug`; revisión de código con el subagente `auditor` antes de dar nada por hecho.

## 5. Criterio de «hecho» (del encargo y del bloque)

Unidad correcta en presentación para todos los combustibles y sin cifras falsas de litros para los de kilo; tests nuevos que fallaban antes (T1–T3, T6); casilla de R6b marcada; verificación completa tras el último cambio; informe final con rama, commits, lo no verificado y decisiones tomadas.

## 6. Qué no se podrá verificar aquí

- El **aspecto** de las pantallas con GNC/GNL (no hay tests de UI hasta R11): se comprueba en el emulador si hay uno disponible; si no, queda anotado como no verificado.
- iOS enlazado y ejecutado (necesita Mac, `AGENTS.md` §2): solo la puerta de compilación.
- Widget y notificación: compilación y revisión; no se ejecuta la notificación.
- Que el Ministerio publique realmente biogás, metanol o amoníaco con esa unidad (D1, `[SUPUESTA]`).
