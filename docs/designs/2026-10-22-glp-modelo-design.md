# GLP: cómo funciona y qué modelo necesita la app (R6)

> Bloque R6 de `docs/hoja-de-ruta.md`, rama `feat/glp-modelo`, 2026-10-22. Plan: `docs/plans/2026-10-22-glp-modelo.md`. Sesión sin el usuario presente: cada decisión que le toca está en §5 con opciones, pros y contras, y la elegida (siempre fácil de revertir). **La pantalla «¿Me conviene el GLP?» no se toca; se rehace en R8.**

## 1. Resumen

1. El modelo ya cubría lo esencial (bifuel de gasolina, dual-fuel diésel, relleno al 80 %, consumo real por repostajes). Las fuentes lo respaldan en lo grueso: arranque en gasolina, consumo en litros entre un 10 % y un 29 % mayor con GLP, depósito de GLP al 80 %.
2. **«GLP híbrido» es un bifuel con motor eléctrico**, no un tipo nuevo de coche para el modelo: el caso real es el Dacia Hybrid-G 150 (gasolina + GLP + 48 V + motor eléctrico trasero). Para la comparación de costes solo cambian los datos que mete el usuario (consumos y depósitos), no las fórmulas. No se añade un tipo (§5, D2).
3. **Tres fallos reales del modelo**, corregidos con tests:
   - El consumo medido de la **gasolina de un bifuel** (casi siempre en GLP) se usaba como consumo «solo con gasolina»: sale minúsculo y daba veredictos falsos a favor de la gasolina (§4.1).
   - **No había autonomía total** (GLP + depósito base) ni se contemplaba que al acabarse el GLP el coche **sigue con la gasolina**: el coste del trayecto suponía todo el viaje en GLP (§4.2, §4.3).
   - Comentarios con cifras sin fuente («15–25 % más de litros») que no coincidían con lo que dicen las fuentes (§4.4).
4. **Datos del Ministerio**: GLP, GNC y GNL ya llegan al dominio (`FuelType.LPG/CNG/LNG`, campos del DTO); se verificó contra el servicio real y se añade un test con un fixture real recortado (§6). Las unidades del gas natural **no están documentadas** por el Ministerio; ver §6.

## 2. Cómo funciona un coche con GLP (hechos con fuente)

| Tema | Qué se sabe | Fuente |
|---|---|---|
| Arranque y cambio | Un bifuel arranca siempre en gasolina y en unos segundos pasa solo a GLP, cuando el motor/regulador alcanza temperatura; con frío tarda más y en trayectos cortos se gasta proporcionalmente más gasolina. El conductor puede forzar gasolina con un pulsador. Si se acaba el GLP, el coche sigue con gasolina. | Repsol [1]; material docente Xunta [2]; Autofácil [3] |
| Umbral de temperatura | Lo calibra el taller o el fabricante en la centralita; **no hay un valor oficial** (un foro habla de ~25 °C: no sirve como fuente). | [2], foro (descartado) |
| Consumo | En litros, entre un **10 % y un 20 %** más con GLP que con gasolina (ej.: 7 L/100 km → 7,7–8,4). Autofácil cita un 20 % en un Subaru XV. **Dacia declara 5,5 L/100 km con gasolina y 7,1 con GLP en el Hybrid-G 150: un 29 % más.** | Repsol [1]; Autofácil [3]; Diario Motor [4] |
| Relleno del depósito | El depósito de GLP se llena como máximo al **80 %** (válvula limitadora; UNECE R67: «80 per cent stop valve», corte al 80 % con tolerancia +0/−5 %, es decir, entre el 75 % y el 80 %). Mapfre habla de «85 %»: es el valor atípico. | UNECE R67 [5]; Repsol [1]; Mapfre [6] |
| Tamaños | Depósito de GLP de 30 a 80 L (nominales; ej.: 60 L → 48 L útiles); gasolina de 30 a 50 L; autonomía total por encima de 1.200 km. El Hybrid-G 150 monta **50 L de gasolina + 50 L de GLP** y declara 1.500 km WLTP (Duster) y 1.600 km (Bigster). | Repsol [1]; Diario Motor [4]; Motorpasión [7] |
| Dos combustibles | El conductor cambia de uno a otro en marcha con un botón; el depósito de GLP suele ocupar el hueco de la rueda de repuesto. | Autofácil / BBVA [3][8] |
| Consumo real | Un Dacia Jogger GLP: 7,7 L/100 km homologados (WLTP) y 6,8 L/100 km en una prueba de 360 km. | Motor1 [9] |

### 2.1 «Híbrido» significa dos cosas

- **En la regulación española**, según la prensa especializada, un coche con GLP o GNC entra en la categoría de «híbrido» por tener dos depósitos y dos combustibles [3]. No es un híbrido eléctrico. Esto es un dato de prensa, **no verificado contra el texto del Reglamento General de Vehículos**.
- **En el mercado**, «GLP híbrido» es un **híbrido eléctrico ligero (48 V, 0,84 kWh) con motor de gasolina que además funciona con GLP**: Dacia Duster/Bigster Hybrid-G 150 4x4, con motor eléctrico trasero extraíble [4][7]. Hay discrepancias entre medios en la potencia (154/155 CV) y la del motor eléctrico (16 o 31 CV), irrelevantes para el modelo. **Ninguna fuente encontrada explica cuándo el Hybrid-G arranca o cambia de combustible**.
- Renault contrapone híbrido y GLP como opciones distintas (híbrido para ciudad, GLP para largas distancias) y no da cifras [10].

### 2.2 Diésel + GLP (dual-fuel)

La única fuente encontrada es un artículo de 2012 sobre un sistema polaco: mezcla del 80 % gasóleo y 20 % GLP (sin decir si en volumen o energía), ahorro de coste de uso declarado por el fabricante del 15–17 %, el GLP entra **antes del turbo como combustible adicional, no sustitutivo**, y tiene homologación europea pero **no estaba homologado en España para turismos** [11]. Un trabajo académico apunta a que el rendimiento solo mejora con fracciones pequeñas de gas [12]. **No he encontrado una fuente actual** de que la conversión sea legal en España hoy (§5, D3).

## 3. Verificado y supuesto

| Afirmación del modelo | Estado | Evidencia o hueco |
|---|---|---|
| Relleno del GLP al 80 % (`USABLE_LPG_FILL = 0.8`) | **Verificado** | UNECE R67 y Repsol. La tolerancia (+0/−5 %) hace que el 80 % sea el máximo: el útil real está entre el 75 % y el 80 %. |
| Un bifuel arranca en gasolina y cambia solo a GLP | **Verificado** | [1][2][3] |
| Consumo en litros con GLP = ×1,2 el de gasolina (`withBaseFuel`) | **Dentro del rango de las fuentes** (×1,10 a ×1,29) | Repsol ×1,10–1,20; Autofácil ×1,20; Dacia Hybrid-G ×1,29. El 1,2 es razonable como propuesta inicial; el usuario lo corrige. |
| 1 L de diésel ≈ 1,4 L de GLP en energía (`LPG_LITERS_PER_DIESEL_LITER`) | **Supuesto con base** | Diésel ≈ 36 MJ/L y gasolina ≈ 32 MJ/L [13]; el GLP automoción se da en 46 MJ/kg [13]. El poder calorífico **por litro** del GLP depende de la mezcla propano/butano (densidad estacional); con ~0,51–0,56 kg/L sale ≈ 23,5–25,8 MJ/L, es decir 1,4–1,5 L por litro de diésel. **La densidad no la he verificado en una fuente oficial.** |
| Sustitución de diésel por GLP del 30 % (`DEFAULT_SUBSTITUTION`) | **No verificado** | La única fuente habla de una mezcla del 20 % y de ahorro del 15–17 % [11]. Es un valor por defecto editable (rango 10–60 %). |
| Un bifuel de gasolina no gasta nada de gasolina en modo GLP (`baseInLpgModeL100 = 0`) | **Falso en la práctica** | Arranca con gasolina siempre [1][2]. **No hay una cifra fiable** de cuánta; por eso el valor por defecto sigue en 0 y se corrige con los repostajes reales (§4.1). |
| Temperatura de cambio a GLP | **Sin dato oficial** | Depende de la instalación. |
| Autonomía total del Hybrid-G 150 | **Contraste correcto** | 50 L / 5,5 L/100 km = 909 km con gasolina; 50 L × 80 % / 7,1 L/100 km = 563 km con GLP; suma 1.472 km frente a los 1.500 km WLTP declarados (la suma con depósito al 100 %, 1.613 km, no cuadra con lo declarado). Es un indicio de que el depósito de GLP de 50 L es nominal y de que el 80 % se aplica, **no una prueba**. |

## 4. Fallos del modelo y corrección

### 4.1 Consumo real del bifuel de gasolina (`lpgConsumptions`)

**Fallo.** Con repostajes, el consumo «solo con gasolina» (`primary`) salía de los repostajes de gasolina. Pero un bifuel va casi siempre en GLP: los litros de gasolina entre dos llenados son los del arranque en frío, repartidos por **todos** los km (con el GLP incluido). Ejemplo: 12 L en 2.000 km = 0,6 L/100 km, que se comparaba como si fuera lo que el coche gasta con gasolina; el veredicto «gasolina sale más barata» era falso. El caso del dual-fuel diésel ya estaba bien resuelto (lo medido es el modo mixto).

**Corrección.** Para los dos tipos de coche, lo que miden los repostajes es **el modo GLP promediado sobre todos los km**: litros de GLP /100 km (`lpg`) y litros de combustible base /100 km (`primaryInLpgMode`). El consumo «solo con base» (`primary`) sale **siempre de los datos del coche**, porque un coche que va en GLP no lo mide. Con eso el coste del modo GLP por 100 km es coherente (GLP + resto de gasolina) y el límite de precio `lpgPriceLimit` también.

**Efecto en la UI actual** (no se toca): la nota de consumos de un bifuel de gasolina sigue mostrando solo los litros de GLP; el coste ya incluye la gasolina medida. R8 debe mostrar `primaryInLpgMode` cuando sea mayor que 0 en cualquier tipo de coche, no solo en dual-fuel.

### 4.2 Autonomía total (`Vehicle.primaryRangeKm`, `Vehicle.totalRangeKm`)

Antes solo existía `lpgRangeKm`. La autonomía que le importa al usuario en viaje es la **suma**: el GLP hasta que se acaba (gastando a la vez la parte de combustible base del modo mixto, en el dual-fuel) y luego el combustible base que queda. En un bifuel de gasolina es la suma de los dos depósitos; en un dual-fuel no, porque el diésel se gasta también con el GLP. Y si el diésel se acaba antes que el GLP, el coche no puede seguir solo con GLP.

### 4.3 Trayecto que sigue con gasolina al acabarse el GLP (`LpgAnalysis.Ready.tripCostFallingBack`)

`extraLpgStops` y `comparison.lpgTripCost` suponían todo el trayecto en modo GLP, es decir, **obligaban** a repostar GLP «por el camino, y en ruta escasea». Un bifuel no está obligado: cuando se acaba el GLP el coche continúa con gasolina. Se añade el coste «hasta que dure el GLP y el resto con el combustible base», sin quitar lo anterior (la UI sigue usando los campos de antes). R8 decide si ofrece las dos estrategias.

### 4.4 Cifras y comentarios con fuente

- `Vehicle.lpgConsumptionL100`: el comentario decía «15–25 % más litros»; las fuentes dan 10–20 % (Repsol), 20 % (Autofácil) y 29 % (Dacia). Constante `LPG_TO_GASOLINE_CONSUMPTION_RATIO = 1.2` con ese rango documentado; **el valor no cambia**.
- `USABLE_LPG_FILL = 0.8`: documentada la tolerancia de R67 y la duda de si el litraje que escribe el usuario es nominal o útil (§5, D5).
- `LPG_LITERS_PER_DIESEL_LITER = 1.4`: documentado el origen y que el valor depende de la densidad.

## 5. Decisiones que le tocan al usuario (aplicada la recomendada)

**D1 · Qué mide el consumo real de un bifuel de gasolina.**
- A (aplicada): lo medido es el modo GLP completo (GLP + gasolina residual sobre todos los km); el consumo «solo gasolina» viene del coche. *Pros*: coherente con el dual-fuel, el coste del modo GLP sale bien, no hace falta campo nuevo. *Contras*: el usuario que use solo gasolina un tiempo no verá su consumo medido en la comparación.
- B: medir solo los trayectos en gasolina (pedir al usuario un marcador «solo gasolina»). *Pros*: más exacto. *Contras*: cambia la UI de repostajes y el esquema de Room.
- C: dejarlo como estaba. *Contras*: veredictos falsos.

**D2 · «GLP híbrido» como tipo de coche.**
- A (aplicada): no añadir tipo; es un bifuel con consumos propios. *Pros*: sin campo nuevo (un campo en `Vehicle` sería una columna de Room), sin UI; las fórmulas son las mismas. *Contras*: no se puede mostrar «híbrido» como etiqueta ni proponer consumos por defecto de híbrido.
- B: añadir `drivetrain: Conventional | MildHybrid | FullHybrid`. *Pros*: etiquetas y valores por defecto. *Contras*: ninguna fórmula lo usa (YAGNI), cambio de esquema, y no hay fuente sobre cómo cambia de combustible el Hybrid-G.
- Reversible: se puede añadir en R8 si el rediseño lo pide.

**D3 · Diésel dual-fuel.**
- A (aplicada): mantenerlo tal cual, con la advertencia de que la fuente es de 2012 y que **no está confirmado que sea legal ni exista en España hoy**. *Pros*: no se pierde un caso real que el dueño usó en pruebas (diésel 1,792 / GLP 1,099). *Contras*: código y textos para un caso quizá inexistente.
- B: retirarlo del modelo. *Pros*: menos superficie. *Contras*: toca UI, esquema (`dieselSubstitution`) y tests; irreversible en la práctica.
- **Pregunta abierta**: ¿tienes un diésel dual-fuel real? Si no, B es razonable en R8.

**D4 · Factor GLP/gasolina por defecto (1,2).** Mantenido. *Alternativa*: 1,15 (centro del 10–20 % de Repsol). *Pro de mantener 1,2*: coincide con Autofácil y está por debajo del 1,29 del Hybrid-G; el usuario siempre puede corregirlo.

**D5 · Litros del depósito de GLP: ¿nominales o útiles?** El modelo aplica el 80 % sobre lo que escribe el usuario (nominal). Las fichas lo dan nominal (ej.: Repsol, 60 L → 48 L útiles) y el contraste con Dacia cuadra con nominal. Mantenido. *Riesgo*: si el usuario escribe los litros que le caben al repostar, se descuenta dos veces. R8 debería decir en el formulario «capacidad del depósito (no lo que cabe al repostar)».

**D6 · Gasolina residual por defecto en un bifuel.** Se deja en 0 (no hay cifra fiable). *Alternativa*: un valor del 5 % del consumo. *Contra*: inventado.

**D7 · Gas natural (GNC/GNL).** Fuera del modelo del vehículo: no hay coche de gas natural en los perfiles y sus precios (€/kg, ver §6) no encajan en un modelo en litros. Los precios ya se leen y se muestran como cualquier combustible.

## 6. Datos del Ministerio (verificado)

Peticiones de solo lectura a `https://sedeaplicaciones.minetur.gob.es/ServiciosRESTCarburantes/PreciosCarburantes/` el 2026-10-22, sin cabeceras ni datos personales.

- `Listados/ProductosPetroliferos/` confirma los identificadores que usa `FuelType.productId`: GLP 17, GNC 18, GNL 19, biogás comprimido 31, biogás licuado 32, hidrógeno 22, etc.
- `EstacionesTerrestres/FiltroProvincia/28` (Madrid, 893 estaciones): las claves de precio coinciden con el DTO (`Precio Gases licuados del petróleo`, `Precio Gas Natural Comprimido`, `Precio Gas Natural Licuado`…). En Madrid: **135** estaciones con GLP, **33** con GNC, **5** con GNL.
- Hay estaciones **solo de gas natural** (sin gasolina ni gasóleo): el mapeo ya admite estaciones sin esos precios.
- **Unidades**: la página `help` del servicio **no documenta unidades**. Los precios de GNC/GNL (1,8–2,2) son compatibles con €/kg, que es como se vende el gas natural en estaciones; **supuesto, sin fuente oficial**. Si es así, el «€/L» que la UI muestra para todo combustible (`formatPrice`, `Price.kt`, `StationDetailContent.kt` y los textos de comparación de la ficha) es incorrecto para GNC/GNL. No se corrige aquí: queda como bloque nuevo **R6b** en `docs/hoja-de-ruta.md`.
  - **Actualización (2026-10-23, R6b)**: unidad **verificada**. El anexo I de la Orden ITC/2308/2007 (MITECO) dice «Todos los precios se darán en euros por litro, salvo PVPGNC, PVPGNL y PVPH2, que se darán en €/kg» (gas natural comprimido, licuado e hidrógeno). Biogás comprimido/licuado, metanol y amoníaco no aparecen en el anexo (suposición: kg el biogás, litro los otros). Corregido en `core/domain/PriceUnit.kt`.
- Fixture y test: `shared/src/commonTest/.../testing/MinistryFixtures.kt` (4 estaciones reales de Madrid recortadas: con GLP, solo GNC, GNC+GNL y sin ninguno) y `StationGasPricesTest`.

## 7. Qué cambia para R8

- `Vehicle.primaryRangeKm`, `Vehicle.totalRangeKm`: mostrar la autonomía total del bifuel (hoy la UI solo da la del GLP).
- `LpgConsumptions.primaryInLpgMode` ya es relevante para todos los tipos; hoy la UI solo lo muestra en dual-fuel. Con un bifuel de gasolina que solo tiene repostajes de gasolina, la nota de consumos dice «de tus repostajes» (`fromRefuels = true`), pero los dos números que enseña salen del coche; lo único medido (`primaryInLpgMode`) queda oculto. Corregir el rótulo de origen junto con mostrar ese valor.
- `LpgAnalysis.Ready.tripCostFallingBack` y `tripSavingsFallingBack`: ofrecer «terminar con gasolina» frente a «repostar GLP por el camino». El texto actual de `lpg_trip_stops_*` dice que hay que repostar; no es obligatorio.
- `RangeReport` (ruta) trata un tramo largo sin GLP como peligroso con la autonomía del GLP: en un bifuel el límite real de quedarse tirado es `totalRangeKm`; el GLP solo marca el coste. **No se ha tocado `RangeReport`** (no está en el alcance de R6); conviene revisarlo en R8.
- `GarageSummary` calcula el consumo real con los repostajes de gasolina de un bifuel: es el consumo del modo mixto, no «solo gasolina». Revisar el rótulo.
- D2, D3 y D5 de §5.

## 8. Fuentes

1. Repsol, «¿Cuánto consume un coche de GLP?» — https://www.repsol.es/particulares/asesoramiento-consumo/cuanto-consume-un-coche-de-glp/
2. Xunta de Galicia, material de aula sobre instalaciones GLP — https://edu.xunta.gal/centros/cafi/aulavirtual/mod/resource/view.php?id=32204
3. Autofácil, «Coche híbrido GLP: ¿lo compro?» y «¿Tienes híbridos GNC y GLP?» — https://www.autofacil.es/coche-hibrido-glp-compro/ ; https://www.autofacil.es/tienes-hibridos-gnc-glp/
4. Diario Motor, Dacia Hybrid-G 150 4x4 — https://www.diariomotor.com/noticia/dacia-hybrid-g-150-4x4/
5. UNECE, Reglamento n.º 67 (GLP), definición de la «80 per cent stop valve» y apartado 6.15.1.3 — https://www.unece.org/fileadmin/DAM/trans/main/wp29/wp29regs/R067r3e.pdf (revisión 3: comprobar la versión consolidada vigente)
6. Fundación Mapfre, documentación sobre vehículos de GLP — https://documentacion.fundacionmapfre.org/documentacion/media/group/1074365.do
7. Motorpasión, Dacia Duster y Bigster Hybrid-G 150 — https://www.motorpasion.com/suv/etiqueta-eco-partida-doble-dacia-le-ha-metido-motor-complejo-mercado-a-dacia-duster-bigster-hibridos-glp-motor-electrico-eje-trasero
8. BBVA, «¿Qué es el GLP?» — https://www.bbva.es/finanzas-vistazo/sostenibilidad/que-es-el-glp.html
9. Motor1, prueba de consumo del Dacia Jogger GLP — https://es.motor1.com/reviews/580764/dacia-jogger-glp-prueba-consumo/
10. Renault, «¿Qué diferencias hay entre un coche híbrido y otro GLP?» — https://www.renault.es/preguntas-frecuentes/vehiculos-hibridos/diferencias-hibrido-glp.html
11. Motorpasión, sistema Solaris Diesel (2012-12-09) — https://www.motorpasion.com/coches-hibridos-alternativos/solaris-diesel-un-sistema-glp-para-vehiculos-de-gasoleo/amp
12. Universidad Técnica Federico Santa María, tesis sobre diésel-gas — https://repositorio.usm.cl/entities/tesis/781268e8-deca-44ad-ab38-20e9fc69f866/full (solo se leyó el resumen del buscador)
13. Directiva (UE) 2018/2001, Anexo III (poder calorífico de los combustibles): **no se pudo abrir el texto oficial desde esta sesión** (EUR-Lex devuelve página vacía); las cifras de 36 MJ/L (diésel), 32 MJ/L (gasolina) y 46 MJ/kg (GLP) proceden de tablas derivadas citadas por el buscador (tabla alemana: 35,9 / 32,2 / 46,0). **Comprobar en EUR-Lex.**
14. Ministerio, servicio REST de precios — `Listados/ProductosPetroliferos/`, `EstacionesTerrestres/FiltroProvincia/28` y página `help` (consultadas el 2026-10-22).
