# La sección de GLP frente a la realidad: evaluación y propuesta

> Rama `docs/glp-evaluacion`, cortada de `feat/glp-modelo` (R6); **depende de que R6 esté en `master`**. Plan: `docs/plans/2026-10-22-glp-evaluacion.md`. 2026-10-22.
> Sesión **sin el usuario presente**: cada decisión que le toca está en §8 con opciones, pros y contras y la recomendada **aplicada y marcada «pendiente de confirmar»**. Todas son fáciles de revertir: este documento y la hoja de ruta no cambian código.
> No repite el diseño de R6 (`docs/designs/2026-10-22-glp-modelo-design.md`): cómo funciona un bifuel, consumos, relleno al 80 %, Dacia Hybrid-G, fórmulas. Aquí se juzga **la sección de la app**.

## Marcas de evidencia

- **[VERIFICADA]**: fuente primaria leída (BOE, DGT, servicio del Ministerio, ficha del fabricante) o el código del repositorio, comprobado en esta sesión.
- **[CALCULADA]**: cálculo propio sobre la descarga del servicio del Ministerio del 2026-10-22 (11.398 estaciones, peticiones de solo lectura sin datos personales).
- **[PRENSA]**: medios, blogs, foros, webs comerciales.
- **[SUPUESTA]**: deducción propia; se dice cuál.
- Las lecturas del BOE y de la DGT las hicieron subagentes de investigación y **no las he vuelto a abrir yo**: se da la URL y se dice que las leyeron ellos. Las citas del código (`fichero:línea`) sí las comprobó el inventario y yo he vuelto a mirar las que sostienen los bloques de la hoja de ruta.
- **No se da «el precio medio de España»**: mi media simple de gasolina 95 (1,752 €/L) y la de la prensa (1,935 el 29-09) no concilian y no se ha resuelto. Para decidir se usa el **cociente en la misma estación**, que cancela el efecto de la zona.

---

## 1. Conclusiones

1. **La pantalla «¿Me conviene el GLP?» responde a una pregunta que, para quien ya tiene un bifuel, casi siempre tiene la misma respuesta.** En las 970 estaciones que venden GLP y gasolina 95, el GLP cuesta entre el 48 % y el 73 % de la gasolina (media 0,617) **[CALCULADA]**; el umbral de equilibrio con +20 % de litros es 0,83 y con +32 % es 0,76. El veredicto de la tarjeta principal sale «GLP» en todas. Lo que cambia de un día a otro, y de una persona a otra, es **dónde repostar** (el GLP va de 0,78 a 1,29 €/L; ~7 € de diferencia en una carga de 40 L entre la mediana y el p10 de Madrid) y **si llegará a un surtidor** (991 estaciones, el 8,7 % de la red; huecos de 115–162 km en la A-2 y la A-3).
2. **El resto de la app ignora que el coche es bifuel.** «Mejor», «Llenar X €» y la comparación de la ficha usan el consumo y el depósito de la gasolina aunque el combustible sea GLP; Garaje enseña la autonomía de la gasolina; la ruta da por peligroso un tramo con la autonomía del GLP solo, aunque el coche seguiría con gasolina; `Vehicle.totalRangeKm` y «terminar con gasolina» (`tripCostFallingBack`) existen en el dominio y **no los usa ninguna pantalla**. El valor está en que esas pantallas lo sepan, no en una pantalla más.
3. **Hay promesas sin soporte**: la tarjeta de Garaje dice «Calcula si te compensa adaptar tu vehículo a GLP según tus kilómetros anuales» y no hay kilómetros anuales, coste de conversión ni amortización detrás; varios textos mandan al usuario a «Ajustes» para editar el coche, que se edita en el editor del coche.
4. **Un fallo comprobado con datos reales**: el deslizador de precio máximo de Explorar tiene un suelo de 1,00 €/L (`FiltersSheet.kt:132`) y 197 de las 991 estaciones con GLP están por debajo de 1 € **[CALCULADA]**: con GLP no se puede fijar un máximo razonable.
5. **Gas natural (GNC/GNL)**: no modelar un coche de gas natural. Hay 97 estaciones con GNC y 52 con GNL, el 34 % del GNC está en Madrid y SEAT retiró los turismos de GNC en 2023. Solo hace falta la unidad (R6b) y que la ruta no aplique la autonomía de la gasolina a un combustible que el coche no tiene.
6. **Diésel dual-fuel**: aplicado el criterio del usuario (retirarlo si no hay mercado real de turismos). La investigación **no es concluyente** (hay kits a la venta en 2026 pero ningún caso con ficha anotada ni respaldo normativo), así que queda **retirado, pendiente de confirmar**, con condición de reapertura (§8, E2).
7. **Recomendación de estructura** (§6): integrar el GLP en el coche, Explorar, ficha y ruta; no mantener una pantalla de «comparativa» como centro. Es una decisión de R8 y está **pendiente de confirmar**; lo que no depende de ella (los arreglos de R6c–R6f) se puede hacer ya.

---

## 2. Qué tiene hoy la app (inventario comprobado en el código)

Rutas desde `shared/src/commonMain/kotlin/com/example/gasolineras/`. El inventario completo lo hizo un subagente leyendo el código; aquí solo lo que sostiene el juicio.

| Área | Qué hay | Evidencia |
|---|---|---|
| Entradas a la pantalla del GLP | **Dos**: acción `menu_lpg` del FAB de Explorar (**siempre visible**, aunque el coche no tenga GLP) y la tarjeta `LpgPromoCard` de Garaje. No hay acceso desde la ficha, la ruta ni la lista | `AppNavigation.kt:105,218`; `ExploreScreenContent.kt:558`; `LpgPromoCard.kt:33-82` |
| Un coche sin GLP | Solo ve «Configura tu coche con GLP» y un botón; ningún cálculo | `LpgScreen.kt:111-114` |
| Un bifuel (con ubicación) | Veredicto «Hoy te conviene», dos tarjetas (mejor estación de cada combustible), trayecto con paradas extra de GLP, límite de precio y consumos. Entradas: radio (10/25/50), km del trayecto, «usar consumo real». Sin ubicación no hay nada (no se puede escribir un lugar) | `LpgScreen.kt:85-237`; `LpgViewModel.kt` |
| Modelo | `Vehicle` bifuel de gasolina y dual-fuel diésel; `FuelType.LPG` es **chip principal**; GNC/GNL en «Otros»; el coche **no tiene modelo de gas natural** | `Vehicle.kt`; `Station.kt:9-40`; `FuelRow.kt:30-78` |
| Garaje / editor | Interruptor bifuel, combustible principal (gasolinas y diésel), depósito de GLP (20–100 L), consumo solo con GLP (4–16 L/100). **No hay campo de gasolina gastada en modo GLP, ni autonomía total, ni se aclara que los litros son nominales** | `BifuelSection.kt:36-122` |
| Repostajes | Un bifuel admite `[GLP, combustible base]`; consumo real lleno-a-lleno por combustible. GNC/GNL no se pueden registrar | `RefuelDraft.kt:46-47`; `Consumption.kt:29-56` |
| Ficha | GLP/GNC/GNL como cualquier combustible; «cuesta X menos (Y € en N L)» con **el depósito base** del perfil; no lee el coche (ni coste por 100 km ni «mi otro combustible»); abierta desde la pantalla del GLP no recibe el combustible (`Route.Detail(stationId)`) | `StationDetailContent.kt:382-440`; `StationDetailViewModel.kt:221-223`; `Route.kt:15` |
| Explorar | Filtrar por GLP = elegir el chip: lista y mapa solo con estaciones con GLP. «Mejor» usa `consumptionL100` base; «Llenar X €» usa el depósito base; `typicalLiters` mezcla litros de todos los combustibles | `Exploration.kt:113`; `StationCard.kt:89`; `RealCost.kt:14-15` |
| Ruta | `stationsOnRoute` por combustible y `legsWithoutStation`; `rangeReport` usa `lpgRangeKm` si el combustible es GLP y **la autonomía del depósito base para todo lo demás** (GNC/GNL incluidos) | `RangeReport.kt:37-39` |
| Favoritas/alertas | Por combustible, incluido GLP/GNC/GNL; Android sí, iOS pendiente | `AlertsDialog.kt:61`; `Alerts.android.kt:94-120`; `Extras.ios.kt:108` |
| Sin consumidor en producción | `Vehicle.totalRangeKm`, `primaryRangeKm`, `litersPerKmRoundTrip`, `tripCostFallingBack`, `tripSavingsFallingBack` | búsqueda en `shared/src/commonMain` (solo definición y tests) |
| Unidades | «€/L» fijo en lista, ficha, widget, notificaciones, filtros y la frase «cuesta X €/L menos» | `Formats.kt:21,26`; `Price.kt:72,86`; `StationDetailContent.kt:364`; `GasolinerasWidget.kt:80` |
| Perfil | `vehicle.baseFuel` y `search.fuel` son independientes: activar bifuel **no** pone Explorar en GLP | `ProfileEditorViewModel.kt:164-171` |
| Desvío | `fillUpCost` (pantalla GLP) sin factor de carretera; `realCost` (Explorar) con `ROAD_FACTOR = 1,3` | `Bifuel.kt:22-23`; `RealCost.kt:19` |
| Tests | Buenos del dominio del GLP y de `rangeReport` con GLP; **ninguno** de GLP/GNC en «Mejor», ficha, favoritas, alertas ni `rangeReport` con gas natural | búsqueda de `LPG\|CNG\|LNG` en `commonTest` y `androidHostTest` |

Lo que ve y puede hacer hoy un usuario con gasolina+GLP: configura el coche una vez, abre la pantalla del GLP desde el FAB, concede la ubicación, y ve un veredicto, las mejores estaciones de cada combustible, el coste de un trayecto y cuántas paradas de GLP necesita. Puede registrar repostajes de GLP y de gasolina y activar que la comparativa use el consumo real. **No puede**: ver su autonomía total, ver el coste de terminar el viaje con gasolina, que Explorar o la ficha cuenten con su GLP, escribir un lugar sin GPS, ni registrar gas natural.

---

## 3. La realidad del usuario de GLP en España

### 3.1 Qué decisiones toma de verdad

| Decisión | Qué dicen los datos | Marca |
|---|---|---|
| ¿Compensa el GLP? | El cociente GLP/gasolina 95 en la misma estación va de 0,48 a 0,73 (media 0,617). Equilibrio: 1/k con k = litros con GLP / litros con gasolina: 0,91 (k=1,10), 0,83 (1,20), 0,775 (1,29), 0,76 (1,32). **Hoy compensa en todas las estaciones** y el ahorro es de ~2,3 a 3,8 € por 100 km (7 L/100 km de gasolina). El GLP era 0,932 €/L hace un año y hoy 1,100 (+18 %) | [CALCULADA] |
| Dónde repostar | Dispersión grande (GLP 0,78–1,29; Madrid 0,80–1,20; 197 estaciones por debajo de 1 €). En zonas con pocas estaciones no hay elección | [CALCULADA] |
| ¿Hay surtidor en mi ruta? | 991 estaciones con precio de GLP (8,7 %); ninguna en Ceuta y Melilla; 3 en Huesca y 3 en Ávila. Hueco máximo entre surtidores, con polilíneas aproximadas: A-2 162 km, A-3 115, A-6 89, A-5 82, A-4 76, A-1 72, AP-7 Barcelona–Valencia 51; con 24 h obligatorio, A-2 202 km. El GNC no cubre las rutas entre ciudades (huecos de 127 a 513 km) | [CALCULADA] (coordenadas de ciudades de memoria, error de unos km) |
| Autonomía combinada | Suma de los dos depósitos; el Hybrid-G 150 declara 1.500 km y el cálculo da 1.472. Con el Sandero la suma no cuadra con lo declarado (1.325 km calculados frente a 1.590): **no calibrar contra lo declarado** | [PRENSA] + [SUPUESTA] |
| Cuánta gasolina gasta | De <1 % a ~40 % de los km en registros de usuarios (Spritmonitor); ~0,5 L/100 km en una prueba de 2012 | [PRENSA] (autodeclarado) |
| Mantenimiento | Dacia: revisión «cada año o 20.000 km» (ampliable a 2 años o 30.000), con filtros de la fase líquida y gaseosa y estanqueidad; Renault: filtros cada 30.000 km; Dacia pide no dejar vacíos los depósitos y mantener al menos un cuarto de gasolina. Sin cifra fiable de coste anual | [VERIFICADA] (fabricantes, leídas por un subagente) |
| Etiqueta ECO | La da el propio GLP o GNC (Euro 4 o superior) según la Orden PCI/810/2018 (BOE 31-07-2018) y la web de la DGT; el BOE **no llama «híbrido»** al GLP. La reforma de las etiquetas está «en pausa» solo según prensa: el ECO del GLP debe ser un dato, no una regla fija | [VERIFICADA] (BOE, leído por un subagente) / [PRENSA] |
| Ventajas locales | IVTM: la ley deja bonificar hasta el 75 % según el carburante, cada ayuntamiento decide (ejemplo real: 25 % en Casarrubuelos). ZBE y descuentos de aparcamiento: dependen del ayuntamiento y **no están verificados** | [VERIFICADA] (art. 95.6 de la Ley de Haciendas Locales) / [PRENSA] |
| Impuesto | El GLP carburante paga 57,47 €/t; las rebajas del último trimestre de 2026 tocan solo gasolina y gasóleo; el tipo de la gasolina sube de octubre a diciembre, así que el ahorro relativo **cambia durante el trimestre** (razón para que la app calcule con el precio del día y no codifique ningún umbral) | [VERIFICADA] (RDL 25/2026, leído por un subagente; pendiente de convalidación) |
| Conversión | Kit + instalación 1.500–3.000 €, amortización ~50.000–100.000 km. En 2025 se matricularon 59.225 turismos de GLP (+77 %), el 57 % Sandero: la mayoría llega **de fábrica**, no convierte | [PRENSA] (GASIB es una empresa del sector) y [SUPUESTA] (el cálculo de km) |
| Conectores | España: Euroconector, a veces bayoneta; ACME y Dish fuera. Salen de la web de un fabricante de adaptadores, sin norma | [PRENSA]: la app no debe afirmar el adaptador por ruta |

### 3.2 Qué datos tiene a mano y cuáles no

- **Tiene**: litros e importe de cada repostaje, odómetro, consumo medio del ordenador de a bordo (depende del combustible activo y de cuándo lo puso a cero), la capacidad nominal de la ficha.
- **No tiene**: los km hechos en cada combustible (salvo que los apunte), los litros útiles reales del depósito de GLP (corta al 80 % con tolerancia +0/−5 %), su consumo «solo con gasolina» (un bifuel casi no lo mide).
- **El Ministerio no da** (comprobado en las 11.398 filas y en `help`): conector, si el surtidor funciona, horario del gas, presión del GNC, antigüedad del precio de cada estación (`Fecha` es la hora de la petición), unidad de los precios. **La app no puede prometer «precio actualizado hace X» ni «surtidor operativo»**. El conjunto de estaciones con GLP es estable (±1 % al día); el 3,9 % de los precios cambia de un día a otro.

### 3.3 Gas natural (GNC/GNL)

- El GNC se vende por **kilogramo** y los precios del servicio (media 1,954 el GNC, 1,826 el GNL) son compatibles con €/kg **[PRENSA]** (Motor.es da 1,892 €/kg el 29-09) y no con €/L; el Ministerio **no documenta unidades** (revisados `help`, páginas de operaciones y listado de productos) **[VERIFICADA]**. La unidad sigue siendo un supuesto bien apoyado; R6b la cierra.
- Es un mercado casi residual en turismos: 5.476 turismos de GNC matriculados en 2019, 404 en 2022, retirada de SEAT en 2023 **[PRENSA]**. El GNL no es de turismos (la Orden PCI/810/2018 lo lista solo en los pesados) **[VERIFICADA]**.
- Un usuario de GNC decidiría por €/kg, autonomía en kg y si llega a una gasinera: el modelo en litros no sirve tal cual (D7 de R6).

### 3.4 Correcciones a la investigación de R6 (no se edita su diseño)

1. **«Híbrido» no es regulatorio.** El diseño de R6 (§2.1) recoge de la prensa que la regulación española mete el GLP en la categoría de híbrido: el BOE y la DGT clasifican el GLP y el GNC aparte de los híbridos **[VERIFICADA]**. El Hybrid-G 150 tendría ECO ya solo por ser GLP; no hay ficha de la DGT de esa versión **[SUPUESTA]**.
2. **Dual-fuel diésel (R6 §2.2 y [11])**: ya hay oferta comercial en 2026 (kits desde 2.450 €), pero R115 deja las «disposiciones para combustible dual por definir» y el R143 es de motores pesados; no se halló ningún caso con ficha anotada (§8, E2). Las cifras de 2012 (mezcla 80/20, ahorro del 15–17 %) quedan superadas por la publicidad actual (ahorro de gasóleo del 20–40 %), que tampoco es independiente.
3. **El factor del consumo (D4 de R6, 1,2)**: la prensa da 1,32 para el Sandero ECO-G 120 (5,6 → 7,4 L/100 km) y 1,25 para el Duster ECO-G 120 (6,0 → 7,5), por encima del 1,29 de R6 en el primer caso **[PRENSA]**. **No falta ninguna capacidad**: el consumo con GLP se escribe directamente (rango 4–16 L/100 km, `Vehicle.kt:80`) y no hay tope sobre la razón; solo cambia el valor propuesto al activar el bifuel, que puede seguir en 1,2. Un coche base de 12 L/100 km con k = 1,35 pide 16,2 y no cabe en el rango (caso marginal, R6e).
4. **Depósitos**: las cifras nominales difieren por fuente (Jogger 22,6 L frente a 40 L), lo que refuerza el aviso «capacidad nominal, no lo que cabe al repostar» de D5.
5. **Pendiente de R6 que sigue abierto**: poder calorífico del GLP en EUR-Lex (afecta solo al dual-fuel que se retira), el arranque del Hybrid-G, la gasolina del arranque en frío.

---

## 4. Contraste: lo que el usuario necesita frente a lo que ofrece la app

Veredictos: **correcto**, **incompleto**, **sobra**, **mal planteado**, **falta**.

| # | Necesidad real | Qué ofrece la app (evidencia) | Veredicto |
|---|---|---|---|
| 1 | Saber cuánto ahorra por litro y por 100 km con GLP y cuál es su umbral de equilibrio | `LpgVerdict` + `lpgPriceLimit`: veredicto binario que hoy siempre es «GLP»; el límite de precio existe pero queda en la tarjeta de consumos | **Mal planteado** (el dato útil es el umbral y el ahorro, no un ganador) |
| 2 | Encontrar la GLP más barata o cercana | `LpgFuelCard` (mejor y más cercana por combustible) y el chip GLP en Explorar (lista y mapa) | **Correcto** en lo básico; **incompleto**: desde la ficha no se mantiene el combustible (`Route.Detail`) |
| 3 | Que «Mejor» y «Llenar X €» cuenten con el GLP del coche | Usan consumo y depósito de la gasolina aunque el combustible sea GLP | **Mal planteado** (cifras incorrectas) |
| 4 | Comparar en la ficha con su depósito de GLP | «Cuesta X menos en N L» con el depósito base | **Mal planteado** |
| 5 | Ver la autonomía total (GLP + gasolina) | `totalRangeKm` existe y no lo usa nadie; Garaje enseña el depósito base y el editor el del GLP | **Falta** |
| 6 | Saber si llega en ruta y qué pasa si se acaba el GLP | `rangeReport` marca peligro con 0,8 × `lpgRangeKm`; un bifuel seguiría con gasolina | **Mal planteado** |
| 7 | Alternativa «terminar con gasolina» frente a «repostar GLP por el camino» | `tripCostFallingBack` calculado sin UI; el texto `lpg_trip_stops_*` dice que hay que repostar | **Falta** (y el texto engaña) |
| 8 | Huecos de GLP en la ruta | `stationsOnRoute` y `legsWithoutStation` por combustible: la ruta con el chip GLP los muestra | **Correcto**, **incompleto** (no recomienda dónde repostar para llegar) |
| 9 | GNC/GNL en ruta | Aplica la autonomía de la gasolina y `known = true` | **Mal planteado** |
| 10 | Datos del coche honestos | Editor sin gasolina en modo GLP, sin «capacidad nominal», ayudas sin fuente; rótulo del consumo real de un bifuel sin aclarar que es el del modo mixto | **Incompleto** |
| 11 | Repostajes de GLP y gasolina para medir su consumo | Admite `[GLP, base]`; consumo lleno-a-lleno por combustible (R6 lo corrigió); `typicalLiters` mezcla combustibles | **Correcto** (mezcla de litros: **incompleto**); GNC/GNL no se registran |
| 12 | ¿Me compensa convertir mi coche? | Promesa en Garaje sin km anuales, coste ni amortización | **Mal planteado** (promesa sin soporte; quien convierte es minoría: la mayoría llega de fábrica) |
| 13 | Que Explorar arranque en GLP si el coche es bifuel | `search.fuel` independiente; arranca en gasolina | **Incompleto** |
| 14 | Alertas de bajada de precio del GLP | Por combustible, también GLP; Android sí, iOS pendiente | **Correcto** (iOS en R10) |
| 15 | Filtrar por precio máximo con GLP | Suelo del deslizador a 1,00 €/L (`FiltersSheet.kt:132`) | **Mal planteado** (fallo comprobado) |
| 16 | Unidad correcta de GNC/GNL | «€/L» fijo | **Mal planteado** (R6b) |
| 17 | Textos que llevan a sitios que existen | «Ajustes» para editar el coche; `lpg_limit_bad` habla de gasóleo en un bifuel de gasolina; emoji literal | **Mal planteado** (menor) |
| 18 | Diésel dual-fuel | Campo, selector, textos, columna Room, tests | **Sobra** (sin mercado verificado) |
| 19 | Coche de gas natural (depósito en kg, consumo en kg/100 km) | No hay modelo | **Falta**, y se recomienda **no añadirlo** (97 estaciones, mercado residual) |
| 20 | Saber si el surtidor funciona o su antigüedad | El servicio no lo da | **No viable**: no prometerlo |
| 21 | Conector/adaptador | Sin dato | **No viable por ruta**; a lo sumo un aviso genérico fuera de España |
| 22 | Mantenimiento, ECO, ZBE | No hay (app de gasolineras) | **Fuera de alcance**: no añadir |
| 23 | Introducir un lugar sin GPS en la pantalla del GLP | Solo ubicación | **Incompleto** (menor) |

**Lectura global**: la mayoría de los «mal planteado» (filas 3, 4, 6, 9, 15, 16, 17) son errores de cifras, de unidades o de texto que se arreglan sin rediseñar; los «falta» de las filas 5 y 7 ya los calcula el dominio y solo les falta pantalla; el planteamiento de la pantalla (filas 1 y 12, y la estructura de §5) es una decisión de producto.

---

## 5. ¿Apartado propio o integrado?

La pantalla actual tiene tres usos: el veredicto «¿GLP o gasolina?», dos mejores estaciones y un coste de trayecto. Dos hechos mandan: (a) el veredicto es casi constante (§1.1) y lo que cambia con el trimestre (el impuesto de la gasolina sube de octubre a diciembre) es el umbral de equilibrio, no el ganador; (b) las decisiones reales (dónde, cuánto, si llego) viven en Explorar, la ficha y la ruta, que ignoran el GLP.

| Opción | Qué es | Pros | Contras |
|---|---|---|---|
| **A. Mantener la pantalla propia** y arreglarla | La actual con los arreglos de R6c–R6f y los huecos de la lista (autonomía total, «terminar con gasolina») | Cambio mínimo; lo que el dueño ya conoce; no depende de R8 | Sigue siendo una pantalla cuyo veredicto no cambia; el resto de la app tiene que aprender el GLP igualmente; un coche sin GLP solo ve un aviso (la entrada «siempre visible» del FAB sobra) |
| **B. Integrar el GLP en el coche, Explorar, ficha y ruta** (recomendada) | Sin pantalla de comparativa: el perfil bifuel hace que «Mejor», «Llenar», ficha y ruta cuenten con el GLP; un conmutador rápido GLP/combustible base en Explorar; en la ruta, autonomía total y «terminar con gasolina»; en Garaje, una tarjeta «Tu ahorro con GLP» (umbral de equilibrio, ahorro por 100 km, ahorro anual a partir de los repostajes) | Pone la información donde se decide; desaparece una entrada de menú; sirve igual en la web; una sola fuente de verdad sobre el coche | Es un rediseño (cabe en R8, no antes); más piezas que tocar; riesgo de que el dato se disperse si no hay una tarjeta de resumen |
| **C. Panel del GLP reconvertido** | Pantalla propia, pero como «cobertura y ahorro»: estaciones cercanas, ahorro, huecos de la ruta, con las otras pantallas arregladas | Un sitio único para el usuario de GLP; menos cambio que B | Duplica lo que ya hace Explorar con el chip GLP; hay que mantener dos |

**Recomendada (pendiente de confirmar): B**, con A como paso previo seguro: los bloques R6c–R6f son válidos con cualquiera de las tres y no cierran la decisión, que se toma en R8 con las apps de referencia. Si en R8 se descarta B, queda A.

---

## 6. Propuesta

### 6.1 Mantener

- El modelo de R6: bifuel de gasolina, relleno al 80 % sobre capacidad nominal, consumo real del modo GLP, autonomía total, `tripCostFallingBack`.
- Chip GLP como principal en `FuelRow`; filtro por combustible; favoritas y alertas por combustible; `stationsOnRoute`/`legsWithoutStation` por combustible; repostajes `[GLP, base]`.
- `lpgPriceLimit` como **umbral de equilibrio**: es el dato que sobrevive al cambio de impuestos.

### 6.2 Quitar

- **Diésel dual-fuel** (R6f).
- La promesa de Garaje «según tus kilómetros anuales» (R6e), mientras no haya calculadora.
- La entrada «¿Me conviene el GLP?» del FAB para coches sin GLP (en R8, si se adopta B o C).
- `Vehicle.litersPerKmRoundTrip` (sin uso) y el emoji literal.

### 6.3 Añadir (ordenado por valor para el usuario y por coste)

| Pri. | Qué | Valor | Coste | Bloque |
|---|---|---|---|---|
| 1 | Explorar, «Llenar X €» y ficha con el consumo y el depósito **útil** del GLP cuando el combustible es GLP; desvío unificado; la ficha recibe el combustible | Alto: hoy las cifras son erróneas | Bajo-medio (dominio + VM, con tests) | R6c |
| 2 | Autonomía total en Garaje, editor y ruta; el límite de peligro de un bifuel es la autonomía total; GNC/GNL no usan la autonomía de la gasolina | Alto: evita avisos falsos y deja ver el dato que más pregunta el usuario | Medio | R6d |
| 3 | Arreglos pequeños: deslizador de precio máximo, textos «Ajustes», promesa de conversión, rótulo del consumo de un bifuel, «capacidad nominal», rango del consumo | Medio: fallos reales y baratos | Bajo | R6e |
| 4 | Unidad €/kg del gas natural | Medio (hoy está mal) | Bajo-medio | R6b (ya existe) |
| 5 | Retirar el dual-fuel | Medio (menos superficie y menos mentiras) | Medio (esquema Room v4, 8 ficheros y 7 de tests) | R6f |
| 6 | Estructura integrada (B): conmutador GLP/base en Explorar, tarjeta «Tu ahorro con GLP», «terminar con gasolina» en la ruta, Explorar en GLP para un bifuel | Alto | Alto (rediseño) | R8 |
| 7 | Aviso de «pocas estaciones» por zona y «hueco máximo» en la ruta | Medio | Medio | R8 |
| 8 | Calculadora de conversión (km al año, coste, amortización) | Bajo (minoría) | Medio | R8, **solo si el usuario la quiere** |

### 6.4 No hacer

- **Coche de gas natural** (depósito en kg, consumo en kg/100 km, autonomía): mercado residual y red de 97 estaciones; gasta tiempo que el GLP necesita más. Reabrir si el usuario tiene uno.
- Prometer disponibilidad, antigüedad del precio, conector por ruta, etiqueta ECO/ZBE o recordatorios de mantenimiento: no hay dato fiable ni es una app de eso.

---

## 7. Hoja de ruta que sale de esto

Detalle en `docs/hoja-de-ruta.md` (bloques **R6a** a **R6f** y notas en R8). Orden recomendado y solapes de ficheros:

1. **R6b** (unidad del gas natural) y **R6c** (el coche con GLP en Explorar y ficha) tocan `StationDetailContent.kt`: en serie (R6b primero).
2. **R6f** (retirar el dual-fuel) antes que **R6d** (autonomía total): comparten `Vehicle.kt`, `BifuelSection.kt` y las pruebas de `ConsumptionAndBifuelTest`.
3. **R6e** (arreglos pequeños) el último: tocan textos que R8 reescribe; si R8 empieza antes, se absorben allí.
4. Todos dependen de que **R6** esté en `master`. R4 (comparación de la ficha) y R6c tocan la misma comparación: coordinar.

---

## 8. Decisiones que le tocan al usuario (aplicada la recomendada, pendiente de confirmar)

**E1 · Estructura de la sección de GLP.**
- A: mantener la pantalla. *Pros*: sin rediseño. *Contras*: veredicto casi constante, duplica información. 
- B: integrar en coche, Explorar, ficha y ruta (**aplicada como línea de R8**, sin código). *Pros*: la información donde se decide; también sirve para la web. *Contras*: rediseño.
- C: panel reconvertido. *Pros*: un sitio único. *Contras*: duplica Explorar.
- *Razón de la recomendada*: §5. Se decide en R8 con las apps de referencia; hasta entonces R6c–R6f son válidos con cualquiera.

**E2 · Diésel dual-fuel.**
- A: retirarlo del modelo y de la UI (**aplicada**). *Pros*: ningún turismo con ficha anotada encontrado, R115 lo deja «por definir», R143 es de motores pesados, no hay coche de fábrica; menos código y menos textos que dicen algo que no se puede sostener. *Contras*: la investigación **no es concluyente** (hay kits a la venta en 2026) y el dueño lo usó en pruebas (diésel 1,792 / GLP 1,099 en el diseño de R6); esquema Room v4, irreversible en la práctica.
- B: mantenerlo como nicho con aviso (la opinión del subagente de investigación). *Pros*: conserva un caso posible. *Contras*: mantiene ~8 ficheros y 7 tests para un caso sin un solo testimonio verificable.
- *Condición de reapertura*: aparece un turismo diésel con ficha técnica anotada «incorpora sistema de alimentación de GLP». El criterio del usuario era «sin mercado real de turismos»; **«no concluyente» no es «hay mercado»**.

**E3 · Gas natural.**
- A: no modelar un coche de GNC/GNL, solo unidad (R6b) y no aplicar la autonomía de la gasolina (**aplicada**). *Pros*: coste mínimo. *Contras*: quien tenga un GNC no tiene comparativa.
- B: modelar un coche de gas natural (kg, kg/100 km). *Pros*: cubre el nicho. *Contras*: 97 estaciones, mercado residual, esquema nuevo.

**E4 · Calculadora de conversión («¿me compensa convertir?»).**
- A: quitar la promesa del texto de Garaje ahora (R6e) (**aplicada**). *Pros*: deja de prometer lo que no existe. *Contras*: el usuario que se plantea convertir se queda sin ayuda.
- B: construirla en R8 (km al año, 1.500–3.000 €, amortización de 50.000–100.000 km). *Pros*: útil al que convierte. *Contras*: la mayoría llega de fábrica; los datos de conversión son de prensa.

**E5 · ¿Debe Explorar arrancar en GLP para un bifuel?**
- A: no tocar (`search.fuel` independiente) (**aplicada en R6c–R6f**). *Pros*: sin sorpresas. *Contras*: el bifuel ve primero las gasolinas.
- B: al activar el bifuel, ofrecer «buscar con GLP por defecto» (**propuesta para R8**). *Pros*: explícito. *Contras*: un ajuste más.
- C: forzarlo. *Contras*: quita al usuario el control.

**E6 · Deslizador de precio máximo.**
- A: bajar el suelo fijo a 0,50 €/L. *Pros*: un cambio de una línea. *Contras*: pierde resolución para la gasolina.
- B: rango según el combustible (función pura del dominio) (**aplicada en R6e**). *Pros*: resolución en cada caso. *Contras*: algo más de código.

**E7 · «Mejor» con GLP: ¿cuenta también la gasolina gastada en modo GLP?**
- A: solo el consumo de GLP (**aplicada en R6c**). *Pros*: simple y coherente con el precio que se muestra. *Contras*: ignora ~0,5 L/100 km de gasolina [PRENSA, 2012].
- B: sumar la gasolina residual. *Pros*: exacto en teoría. *Contras*: exige el precio de la gasolina de la estación y su cifra es un supuesto (D6 de R6).

---

## Anexo A · Qué hay que tocar para retirar el diésel dual-fuel (R6f)

Del inventario (rutas desde `shared/src/commonMain/kotlin/com/example/gasolineras/`, salvo indicación):

- `core/domain/Vehicle.kt`: campo `dieselSubstitution`, `isDualFuelDiesel`, las ramas de `lpgL100`, `baseInLpgModeL100`, `totalRangeKm` y `withBaseFuel`, constantes `SUBSTITUTION_RANGE`, `DEFAULT_SUBSTITUTION`, `LPG_LITERS_PER_DIESEL_LITER`, y `DIESEL_A`/`DIESEL_PREMIUM` en `BASE_LPG_FUELS`. **`FuelType.isDiesel` y `shortName` se conservan** (los usan ruta y ficha).
- `features/garage/data/ProfileEntity.kt`: columna `dieselSubstitution` y sus conversiones. `core/database/AppDatabase.kt`: `APP_DATABASE_VERSION` de 3 a 4 y exportar `shared/schemas/…/4.json` (el `3.json` queda; `fallbackToDestructiveMigration(dropAllTables = true)` sigue vigente en desarrollo).
- `features/garage/ui/components/BifuelSection.kt`: `DieselSubstitution`, rama dual y nota `editor_lpg_range_dual`.
- `features/lpg/domain/Bifuel.kt` y `LpgAnalysis.kt`: **`primaryInLpgMode` y `baseInLpgModeL100` se conservan** (también los usa el bifuel de gasolina para la gasolina del arranque en frío); retirar solo las ramas dual.
- `features/lpg/ui/LpgScreen.kt`, `LpgTripCard.kt`, `LpgConsumptionsCard.kt`, `LpgVerdict.kt`: parámetro `dual`, `lpg_card_mixed`, `lpg_mixed_name`, `lpg_trip_with_mixed`, `lpg_mode_dual`, `lpg_disclaimer_dual`.
- Textos exclusivos (`composeResources/values/strings.xml`): `editor_substitution_title`, `editor_percent_value`, `editor_lpg_range_dual`, `lpg_card_mixed`, `lpg_card_consumption_dual`, `lpg_trip_with_mixed`, `lpg_mode_dual`, `lpg_disclaimer_dual`, `lpg_mixed_name`. **Textos que mencionan el dual sin ser exclusivos y hay que reescribir**: `editor_bifuel_description`, `lpg_setup_text`, `lpg_limit_bad`, `garage_lpg_bifuel`, `garage_hero_bifuel`.
- `config/detekt/baseline.xml:179` (línea de `lpgL100` ya inexistente).
- Tests a borrar o reescribir: `ConsumptionAndBifuelTest` (`:117`, `:129`, `:159`, `:170`; **conservar `:179-188`**, que es un coche diésel sin GLP), `LpgAnalysisTest` (`:19`, `:137-148`; el `primaryInLpgMode` de `:84` es del bifuel de gasolina y se conserva), `LpgViewModelTest:183`, `GarageSummaryTest:57-73`, `RefuelDraftTest:24-30`, `RefuelsViewModelTest:93-101`, `ProfilesRepositoryTest:80` (androidHostTest). Los tests que usan `DIESEL_A` como combustible de búsqueda no se tocan.
- La caché de precios serializa los combustibles por `ordinal`: **no retirar valores de `FuelType`** (solo se quita el uso de diésel en el bifuel).

## Anexo B · Fuentes

Fuentes de R6 (§8 del diseño) y, nuevas:

1. Ministerio, servicio REST de precios, descarga del 2026-10-22 (`EstacionesTerrestres/`, `FiltroProducto/{17,18,19}`, histórico, `help`) — https://sedeaplicaciones.minetur.gob.es/ServiciosRESTCarburantes/PreciosCarburantes/ **[VERIFICADA]**, cálculos **[CALCULADA]**.
2. Orden PCI/810/2018 (BOE-A-2018-10856, 31-07-2018), clasificación ambiental — https://www.boe.es/buscar/doc.php?id=BOE-A-2018-10856 (leída por un subagente).
3. DGT, etiqueta ECO (actualizada el 2022-02-10) — https://www.dgt.es/nuestros-servicios/tu-vehiculo/tus-vehiculos/distintivo-ambiental/etiqueta-eco/ (leída por un subagente).
4. Real Decreto-ley 25/2026 (BOE-A-2026-20265, 30-09-2026), tipos del Impuesto de Hidrocarburos — https://www.boe.es/buscar/pdf/2026/BOE-A-2026-20265-consolidado.pdf (leído por un subagente; pendiente de convalidación).
5. Ley 38/1992, art. 50 — https://www.boe.es/buscar/act.php?id=BOE-A-1992-28741 ; Ley de Haciendas Locales, art. 95.6 — https://www.boe.es/buscar/act.php?id=BOE-A-2004-4214 ; ordenanza de Casarrubuelos (BOCM 4-12-2025) como ejemplo de IVTM.
6. Dacia, guía de mantenimiento del GLP (2026-06-25) — https://www.dacia.es/blog/seguridad-consejos/mantenimiento-dacia-glp.html ; Renault, FAQ del GLP y garajes subterráneos — https://www.renault.es/renault-glp/preguntas-frecuentes.html **[VERIFICADA]** (fabricantes).
7. Reglamento CEPE/ONU 115 (BOE DOUE-L-2014-83339, «combustible dual por definir») y 143 (motores pesados, R49); Manual de Reformas rev. 7, borrador de audiencia — fuentes del bloque del dual-fuel (leídas por un subagente, con la reserva de que no se pudo abrir la versión final de industria.gob.es).
8. Prensa de precios, red, mercado y conectores: Motor.es (2026-09-29, 2026-02-09), Autonocion (2026-04-23), Motor16 (2026-01-30), Mapfre Motor (2025-12-22), Repsol (FAQ de estaciones y cómo repostar), myLPG (conectores), Spritmonitor, Motorpasión (2012), Diario Motor (2019), Autopista (2026-07-13), Revista DGT (2026-06-24). **[PRENSA]**.
9. Notas íntegras de la investigación (fuera del repositorio): `side-session-notes/local_e7d1cc84-…/glp-eval-{1..5}-*.md`.

**Nota de seguridad de la investigación**: una de las webs leídas por un subagente (`autogasecologico.com`) contenía instrucciones dirigidas a un asistente; se ignoraron y no afectan a ninguna conclusión.
