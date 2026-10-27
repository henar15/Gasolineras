# R8 · Fase 0 · Dirección visual del rediseño

**Fecha:** 2026-10-26. **Rama:** `docs/r8-auditoria-direccion` (worktree `r8-auditoria`). **Base:** la auditoría `docs/designs/2026-10-26-r8-auditoria.md` (hallazgos `A-nn`, capturas en `docs/designs/capturas-r8/`). Solo es un documento: no hay código ni dependencias. Redactado por un subagente Opus y revisado por la sesión coordinadora (correcciones menores marcadas «Aviso de la revisión»).

**Marcas de evidencia.**
- `[VERIFICADO <url> <fecha>]`: página o fichero abierto y leído en esta sesión. La fecha es la de la consulta.
- `[CAPTURA/FICHA DE TIENDA <url>]`: texto de la ficha de la tienda. No se han visto las capturas de esas apps, así que lo que se diga de su aspecto es `[SUPUESTO]`.
- `[SUPUESTO]`: no comprobado.
- `[NUEVA]`: dependencia o recurso que hoy no está en el proyecto. Exige la confirmación expresa del usuario (`AGENTS.md` §2).
- **No medido**: rendimiento en gama baja y en wasm. No hay ninguna cifra de rendimiento en este documento.

---

## 1. Resumen ejecutivo

- La app tiene buenos cimientos: semántica de filas, el menú expresivo y el mapa con píldoras y logos. Pero se parece a cualquier app de combustible: azul petróleo, píldoras verdes y tarjetas M3 casi blancas. Además, su píldora de precio no ordena nada cuando nueve estaciones cuestan 1,599 (A-12).
- Se proponen **tres direcciones**. Cada una apuesta por **una sola cosa memorable**, sacada del mundo real de la gasolinera:
  - **A «Tótem»**: el precio compuesto como en el panel de la estación (tipografía).
  - **B «Etiqueta»**: la geometría del etiquetado europeo de combustibles, con círculo, cuadrado y rombo (forma).
  - **C «Tramo»**: la lista como una carretera dividida en tramos de precio (estructura).
- **Recomendación (§6):** la paleta y la tipografía de **A**, la geometría de **B** limitada a combustibles, y los tramos de **C** como forma de agrupar los empates y como pantalla de Ruta. Se adopta en ese orden. Antes, y sin esperar a D1, va una rama de arreglos que valen con cualquier dirección (`fix/r8-arreglos-base`: A-01, A-02, A-04, A-05, A-07, A-09, A-11, A-13, A-14, A-15 y A-21; §10).
- **Uso del documento:** §2–§3 son el porqué, §4 las tres direcciones con tokens, bocetos y riesgos, §5 la prueba de lo genérico, y §6 la comparativa y la recomendación. §7–§10 tratan el GLP, Adaptive de Navigation 3, el motion y el orden de las ramas. **§11 son las decisiones que le tocan al usuario** y §12 el anexo de tokens.

---

## 2. Lectura de las referencias

### 2.1 El etiquetado europeo de combustibles (la semilla de forma)

- La etiqueta es un **círculo** para los combustibles de tipo gasolina («E» y el porcentaje de biocomponente: E5, E10, E85), un **cuadrado** para los de tipo gasóleo (B7, B10, XTL) y un **rombo** para los gaseosos (H2, CNG, LPG, LNG). Va en surtidores y boquereles de toda estación de acceso público, junto al tapón de los vehículos nuevos y en los manuales, desde el 12 de octubre de 2018, en aplicación de la Directiva 2014/94/UE. `[VERIFICADO https://industria.gob.es/es-es/Novedades/Documents/etiquetado-carburantes-vehiculos/Informacion-para-consumidores.pdf 2026-10-26]` (folleto de ACEA, FuelsEurope y otros, traducido por ANFAC, AOP y otros, publicado por el Ministerio de Industria). Se descargó con `curl` porque `WebFetch` devolvía 403. **EUR-Lex devolvió la página vacía**, así que no se ha leído el artículo de la Directiva, y **la norma EN 16942 tampoco**: el diseño exacto (grosor de trazo, radios, tipografía) es `[SUPUESTO]`.
- **Hecho que importa para el diseño:** las etiquetas son **monocromas** (trazo negro sobre blanco en el folleto). La forma codifica la **familia** de combustible, no el precio ni la marca. Los códigos van **en inglés** también en España (LPG, CNG; el folleto muestra «LPG» dentro del rombo), lo que choca con «GLP» en la UI. Es la decisión D7.
- **Qué copiar:** la forma como marca de familia, en chips, en la cabecera de la ficha, en el widget y en la leyenda del mapa. Es un lenguaje que el conductor ya ve en el boquerel.
- **Qué no copiar:** usar la forma para el nivel de precio, o meter el código dentro de cada píldora de la lista (son 8 caracteres más por fila a 412 dp).

### 2.2 Google Maps

- En EE. UU., buscar «gas» o pulsar el botón de gasolineras lista las estaciones cercanas con el precio de la gasolina normal. Al tocar una se ven los demás combustibles, un precio posiblemente antiguo lleva un asterisco y «as of 24+ hours ago», y algunas estaciones no tienen precio. `[VERIFICADO https://www.androidauthority.com/google-maps-cheap-gas-prices-trick-3650537/ 2026-10-26]` (artículo del 2026-03-22). Hay filtros de horario y accesibilidad, y la lista está abajo, con desplazamiento hacia arriba para comparar. `[VERIFICADO https://9to5google.com/how-to-find-gas-prices-with-google-maps/ 2026-10-26]` (artículo del 2026-03-24). Ninguno de los dos describe cómo es el pin.
- En España mostraría SP95 por defecto en el mapa y en la lista, sin poder cambiar el combustible de la lista, y los demás combustibles en la ficha. `[SUPUESTO]`: es prensa de 2021 (Diario Motor y Xataka), vista solo en el resumen de la búsqueda y posiblemente desfasada.
- Que la hoja de Google Maps sea «de cristal» (desenfoque) es `[SUPUESTO]`: no se ha comprobado.
- **Qué copiar:**
  - el **aviso de antigüedad** del precio, aunque aquí el dato del Ministerio trae fecha y es casi siempre del día;
  - la jerarquía «un combustible en el listado, todos en la ficha», que ya tiene la app;
  - la hoja que se ajusta a la tarjeta seleccionada, ya decidida en `2026-10-16-auditoria-grill-ui.md`.
- **Qué no copiar:** el aspecto genérico del sistema (blanco, azul de Google, tarjetas). Es justo lo que la app ya parece.

### 2.3 GasAll (España)

`[CAPTURA/FICHA DE TIENDA https://apps.apple.com/es/app/gasall-gasolineras-espa%C3%B1a/id296739784]` (versión 5.9.3 del 7 de octubre, unas 26 000 valoraciones con 4,7):
- mapa con precios que se agrupan en puntos al alejar;
- lista por distancia o precio;
- filtros por combustible, por abiertas y por redes preferidas con sus descuentos;
- histórico, widget de favoritas, rutas y CarPlay/Apple Watch;
- datos del Ministerio y fecha de la última comprobación;
- sin alertas de precio, pero los usuarios marcan precios erróneos.

**Copiar:** el widget de favoritas (la app ya tiene uno de «la más barata») y la fecha del dato visible en la ficha. **No copiar:** los informes de los usuarios, porque el dato del Ministerio no se corrige desde la app y añadirían moderación. **Su aspecto no se ha visto**.

### 2.4 Gasofapp

`[CAPTURA/FICHA DE TIENDA https://apps.apple.com/us/app/id1671452622]` (versión 2026.10.2 del 10 de octubre: «nuevo diseño también en modo oscuro, ficha renovada, gráficos rediseñados y listado más compacto»):
- mapa o lista por distancia o precio;
- descuentos propios aplicados al precio («5 céntimos menos por litro en X marca») para enseñar «exactamente lo que vas a pagar»;
- rutas, históricos por semana, mes y año, servicios, reseñas y favoritas.

**Copiar:** el **precio efectivo con el descuento del usuario**, que se apunta como idea para después de R8 (cambia el dominio). **No copiar:** las reseñas. La auditoría de 2026-10-16 ya tomó de Gasofapp el coste del depósito por fila («Llenar 80 €»).

### 2.5 Spritpreise (Austria)

- La referencia oficial es el *Spritpreisrechner* de E-Control. Que exista una app oficial **no está verificado**: la búsqueda solo devolvió prensa y la app de un tercero.
- La app «Spritpreise Österreich» `[CAPTURA/FICHA DE TIENDA https://apps.apple.com/at/app/spritpreise-at-clever-tanken/id1613791034]` ofrece:
  - lista por precio, distancia o favoritas;
  - tendencias por horas, días o hasta 31 días;
  - alertas con un precio objetivo;
  - descuentos de tarjeta;
  - rutas transfronterizas y CarPlay.
- **Copiar:** el precio objetivo, que la app ya tiene como «umbral de alerta». **No copiar:** las notificaciones diarias de subidas y bajadas. Generan ruido. Además, que España no tenga una regla como la austriaca del mediodía es `[SUPUESTO]`.

### 2.6 PetrolPrices (Reino Unido)

`[CAPTURA/FICHA DE TIENDA https://apps.apple.com/gb/app/petrolprices-com/id1103318574]` (versión 122.0.55): mapa o lista, filtros por distancia, marca y combustible, búsqueda por código postal o ciudad, correcciones de los usuarios, «Garage» con datos del vehículo y recordatorios de ITV (MOT), y ofertas de socios. **Copiar:** nada nuevo. «Garaje» ya existe y la ITV queda fuera de alcance (R6a, «No prometer»). **No copiar:** las ofertas de socios. Encajan con publicidad, que está aparcada.

### 2.7 Lo que aporta la inspiración que pidió el usuario

- **Material 3 Expressive.** `MaterialShapes` tiene 35 formas, entre ellas `Circle`, `Square`, `Diamond`, `PuffyDiamond`, `Pill`, `Cookie*`, `Sunny` y `Burst`. `[VERIFICADO https://developer.android.com/reference/kotlin/androidx/compose/material3/MaterialShapes 2026-10-26]`. Además, en las fuentes de `org.jetbrains.compose.material3:material3:1.12.0-alpha03` de la caché de Gradle del equipo, `MaterialShapes.kt` declara `Circle` (l. 184), `Square` (l. 188) y `Diamond` (l. 224), y `RoundedPolygon.toShape` (l. 85), todo con `@ExperimentalMaterial3ExpressiveApi` `[VERIFICADO fichero de fuentes en caché 2026-10-26]`. **Que compile y funcione igual en los cuatro destinos es `[SUPUESTO]`** hasta compilar. Lo que da: **las tres formas del etiquetado europeo existen como formas oficiales de M3E**, así que el morph círculo, cuadrado y rombo no exige geometría propia.
- **Widgets coloridos, flat, glass y degradados.** Sirve para la pantalla de inicio (widget) y para **un** objeto por pantalla, no para todo. Glance no tiene desenfoque ni shaders: los degradados y las formas van como drawables XML (§4).
- **Animaciones con y sin shaders.** El valor está en lo que comunica un cambio de estado: el precio que cambia al cambiar de combustible, la forma que cambia de familia, la selección que se desplaza. Los shaders AGSL solo existen en API 33+ y en web su coste no está medido. Por eso **ninguna dirección depende de un shader** (§9).
- **Formas procedurales con morph.** `Morph` y `toShape` encajan con el cambio de familia de combustible (B) y con `LoadingIndicator` en las cargas. No encajan con los pines del mapa: son *bitmaps* de osmdroid o MapKit y no se animan como formas de Compose.
- **Motion design.** `MaterialTheme.motionScheme` (hoy `MotionScheme.standard()`) da los tiempos. Que se use `expressive()` solo localmente ya está decidido (auditoría del 2026-10-16, decisión 7).

---

## 3. Principios

1. **El precio se lee en un golpe de vista, y el empate se ve.** Cuando nueve estaciones cuestan 1,599, la UI lo dice: las agrupa y señala la diferencia en milésimas. No pinta nueve píldoras verdes iguales (A-12).
2. **Una mano, el pulgar abajo.** Las acciones de la ficha y de la lista están en el tercio inferior. Nada flotante tapa una acción: el FAB nunca está encima de «Favorita» (A-01) ni de la última fila (A-09).
3. **Al sol, contraste de verdad.** El texto llega a 4,5:1 y lo no textual a 3:1, calculado y no estimado (A-13). Ningún precio va sobre cristal, y «alto contraste» vuelve sólida cualquier superficie translúcida (ya lo hace `GlassSurface`).
4. **Una sola cosa memorable por pantalla.** El resto es M3 disciplinado, con tokens de `MaterialTheme`, sin `fontWeight` ni `.sp` sueltos (A-19).
5. **Lo mismo con mapa y sin mapa.** Explorar tiene que funcionar igual de bien en la web sin mapa (R5-D2) y en 412, 840 y 1440 dp (A-02, A-03, A-17).
6. **Nada depende solo del color ni del movimiento.** El nivel de precio lleva posición o palabra. La familia de combustible lleva forma. Con «reducir movimiento», todo se entiende sin animación (A-27).

---

## 4. Tres direcciones

Primera pasada (plan compacto de tokens, tipografía, layout y principios) y segunda pasada contra el encargo. Lo que cambió en la revisión está al final de cada dirección («Cambié X por Y porque…»).

Una nota de método que vale para las tres:
- **MaterialKolor no produce estos hex.** Genera paletas tonales a partir de una semilla y un estilo. Por eso cada token es una de dos cosas:
  - una **semilla** (genera `primary` y su familia);
  - una **sustitución posterior** con `.copy()` sobre el esquema generado, como ya hace `neutralSurfaces` en `Theme.kt:104-123`.
- Los hex son **objetivos**. `ThemeTest` comprueba los contrastes con la función `contrast()` que ya existe (`Theme.kt:174`).
- `Contrast.High` solo separa los roles que genera MaterialKolor; **no toca las sustituciones**. Por eso cada sustitución lleva su propio valor de alto contraste o se comprueba que ya pasa.
- Las cuentas de contraste usan la luminancia relativa de WCAG 2.x. Se hicieron con un script propio en Python, el mismo cálculo que `contrast()`.

Reglas comunes a las tres direcciones:
- **«Zona» es la población de los resultados cargados cerca** (las «208 gasolineras cerca» de la cabecera). La regla de zona, «la más barata» y los grupos de empate se calculan sobre ella, para que la lista y la ficha digan lo mismo. La comparación provincial que ya hace la ficha (`66.ª de 856`, R4-D1) se conserva como línea secundaria con su ámbito escrito («en la provincia»). Hoy la ficha mezcla los dos ámbitos sin decir cuál es cuál.
- **Nativo de la lista** (aparcado, solo se reserva el sitio): un hueco de **altura fija**, sin animar, que **solo va entre dos grupos de empate o tramos**. Nunca va dentro de un grupo plegado ni junto a su control «ver». Si `FIRST_AD_POSITION = 5` cae dentro de un grupo, el hueco se mueve al final de ese grupo. Así se cumplen las reglas de AdMob de no emparedar y no colocar junto a controles (`2026-10-23-anuncios-revision.md`).
- **A-24, la hoja a media altura tras «atrás»:** con una estación seleccionada, la hoja se ancla **a la altura de la tarjeta de vista previa**, no a media pantalla. Al cerrar la vista previa (X o «atrás»), la hoja vuelve a la lista a media altura. Razones:
  - es el comportamiento ya decidido («la hoja se ajusta a la tarjeta», auditoría del 2026-10-16, P1);
  - libera mapa alrededor del pin elegido;
  - rellenar el hueco con la lista mezclaría selección y lista en la misma hoja: dos objetivos de toque compitiendo bajo el pulgar (captura `a07`: la tarjeta arriba y ~50 % de hoja vacía).

### 4.A «Tótem»: el precio como en el panel de la estación

**Idea:** el número es el protagonista. El precio se compone como en el tótem de la entrada de la gasolinera: cifras tabulares sobre un panel oscuro, con la milésima en superíndice y la palabra de la posición en la zona debajo. **Lo único memorable** es ese objeto «panel de precio». Todo lo demás es M3 claro y sobrio.

**Por qué sale de las gasolineras:** el tótem es lo primero que ve el conductor desde la carretera, antes que la marca. Que los paneles españoles usen cifras LED ámbar o blancas, y la milésima más pequeña, es `[SUPUESTO]` (no se ha encontrado fuente; el Ministerio da tres decimales).

**Tokens (claro y oscuro).**

| Nombre | Rol | Claro | Oscuro | Cómo se expresa |
|---|---|---|---|---|
| Panel | fondo del objeto precio | `#16181C` | `#24272C`, con borde de 1 dp `#6B7079` | sustitución: `PriceColors.panel` (campo nuevo) |
| LED ámbar | cifras del precio | `#FFB238` | `#FFB238` | sustitución: `PriceColors.onPanel` |
| LED verde | marca «la más barata» dentro del panel | `#7BE0A0` | `#7BE0A0` | sustitución: `PriceColors.panelCheap` |
| Superficie | fondo de la app | `#F5F6F7` | `#121316` | como hoy: `neutralSurfaces`, croma 4 y tono de la semilla nueva |
| Tinta | texto | `#1A1C1E` | `#E6E6E8` | como hoy: `textOnSurface` |
| Primario | acciones, selección | `#7A5300` (objetivo) | `#F5BD5C` (objetivo) | **semilla** ámbar `#FFB238` con `PaletteStyle.TonalSpot`. El hex exacto lo da MaterialKolor |

**Pares semánticos (WCAG; luminancia relativa L).**

| Par | Cuenta | Razón | Umbral |
|---|---|---|---|
| LED ámbar sobre panel (claro) | (0,5339 + 0,05) / (0,0091 + 0,05) | **9,88:1** | texto ≥4,5 ✔ |
| LED ámbar sobre panel (oscuro) | (0,5339 + 0,05) / (0,0201 + 0,05) | **8,33:1** | ✔ |
| LED verde sobre panel (claro / oscuro) | (0,6006 + 0,05) / (0,0091 + 0,05); / (0,0201 + 0,05) | **11,01 / 9,28:1** | ✔ |
| Texto secundario en panel `#C4C7CC` / `#9AA0A6` | (0,5694 + 0,05) / (0,0091 + 0,05); (0,3476 + 0,05) / (0,0201 + 0,05) | **10,49 / 5,67:1** | ✔ |
| Panel sobre superficie (claro, no textual) | (0,9204 + 0,05) / (0,0091 + 0,05) | **16,43:1** | ≥3 ✔ |
| Panel sobre superficie (oscuro) | `#24272C` / `#121316`: (0,0201 + 0,05) / (0,0065 + 0,05) | **1,24:1** | ✘ **rechazado como borde**. Lo delimita el contorno |
| Contorno del panel sobre superficie (oscuro) | `#6B7079` / `#121316`: (0,1609 + 0,05) / (0,0065 + 0,05) | **3,73:1** | ≥3 ✔ |
| Tinta sobre superficie (claro / oscuro) | (0,9204 + 0,05) / (0,0114 + 0,05); (0,7924 + 0,05) / (0,0065 + 0,05) | **15,79 / 14,90:1** | ✔ |
| Primario y blanco (claro) | (1 + 0,05) / (0,1032 + 0,05) | **6,85:1** | ✔ |
| Primario sobre superficie (oscuro) / `onPrimary` `#3D2A00` sobre primario | (0,5658 + 0,05) / (0,0065 + 0,05); (0,5658 + 0,05) / (0,0265 + 0,05) | **10,89 / 8,05:1** | ✔ |

Primera opción, también rechazada: el panel oscuro a `#0B0C0E` sobre `#121316`, con **1,05:1**. No se distinguía en oscuro.

**Tipografía.**
- Familia de los textos: la del sistema, como hoy (Roboto en Android). Cambian **solo los roles de precio**, que van en un objeto `PriceTypography` de `core/theme` con:
  - `panelLarge` (ficha), `panelMedium` (fila) y `panelSmall` (pin y widget);
  - las cifras con `fontFeatureSettings = "tnum"` (cifras tabulares, para que 1,599 y 1,619 ocupen lo mismo);
  - la milésima con `SpanStyle(baselineShift = BaselineShift.Superscript, fontSize = <token en em>)`;
  - el tamaño y el desplazamiento de la milésima como tokens de `core/theme`, nunca con `.sp` en un composable.
- Que `tnum` funcione en wasm con la fuente por defecto es `[SUPUESTO]`.
- Opción `[NUEVA]` (recurso de fuente, D6): **Barlow Semi Condensed** (OFL 1.1, inspirada en la señalética pública de California) **solo para las cifras**, con 2 o 3 pesos en `composeResources/font`. `[VERIFICADO https://github.com/jpt/barlow 2026-10-26]` confirma la licencia y la inspiración. Que tenga cifras tabulares es `[SUPUESTO]`: se mira en el fichero de fuente antes de adoptarla.
- **Aviso honesto:** la milésima en superíndice **resta** peso justo al dígito que desempata (A-12). Por eso A nunca la usa sola: siempre va con el desempate explícito («+0,003 que la más barata») y con la agrupación de empates de §4.C.

**Formas y radios.** Los mismos tokens de hoy (8, 12, 20, 28 y 36). El panel usa `shapes.small` (12 dp) en la fila y `shapes.large` (28 dp) en la ficha. Las filas de la lista pasan a una **lista segmentada de M3 Expressive**: elementos con 4 dp de separación, radio grande en los extremos del grupo y pequeño en el interior. Desaparecen las tarjetas sueltas idénticas.

**Materiales.**

| Material | Sí | No |
|---|---|---|
| **Flat** | lista, ficha, herramientas | |
| **Glass** | cabecera de Explorar y hoja sobre el mapa (Android/iOS), **solo translúcido** (`floatingGlass`), porque el mapa nativo no se puede desenfocar (`Glass.kt:63-64`); desenfoque real con Haze **solo** donde lo de detrás es Compose: la cabecera sobre la lista (web, y Android/iOS con la hoja expandida), en API 31+ (por debajo, tinte translúcido) | ningún precio sobre cristal; nada de cristal dentro de filas |
| **Degradado** | un único **halo radial** detrás de las cifras del panel de la ficha (`Brush.radialGradient` del LED al panel con alfa bajo); es el «brillo» del LED | en la lista no |

**Movimiento.**
- Al cambiar de combustible o de perfil, las cifras del panel **ruedan** (cada dígito con `AnimatedContent` y un desplazamiento vertical corto). Solo cambian los dígitos distintos.
- El panel de la fila se transforma en el de la ficha con el `sharedBounds` que ya existe (`sharedLimits("precio-…")`).

**Hápticos:** `Confirm` al marcar como favorita y al guardar una alerta. Nada en el desplazamiento ni al tocar una fila (como la especificación de 2026-10-16).

**Widget (Glance).**
- El panel es un drawable XML `<shape>` con fondo `#16181C` y esquinas redondeadas (el `cornerRadius` de Glance solo existe en API 31+; el drawable sirve en todas).
- Las cifras ámbar con `ColorProvider`.
- La milésima: **Glance no tiene `baselineShift` ni *spans***, así que son dos `Text` en una `Row` con alineación superior: «1,59» y «9» más pequeño.
- El halo, como un drawable `<gradient android:type="radial">`.
- Sin desenfoque ni AGSL.

**Boceto de Explorar (412 dp, Android con mapa, hoja a media altura).**

```
+--------------------------------------------+
| [Golf]  Buscar calle o gasolinera   [filt] |  cabecera translúcida sobre el mapa
| (Gasolina 95 E5) (95 E10) (Diésel A) (GLP) |
|                                            |
|     mapa: píldoras con logo y precio       |
|     (la seleccionada crece)                |
|                                       [+]  |  FAB sobre la hoja; se oculta con ficha
+--------------------------------------------+
| 208 gasolineras cerca. Desde 1,59⁹ €/L      |  hoja translúcida (sin desenfoque)
| [ Mejor ][ Barata ][ Cerca ]               |
| Empatadas a 1,599: 9 gasolineras            |  cabecera de grupo (empate, A-12)
| +----------------------------------------+ |
| | (logo) BALLENOIL         +--------+    | |
| |        6,7 km, abierta 24 h | 1,59⁹  |  | |  panel oscuro, cifras ámbar
| |        Llenar 80 €          +--------+  | |
| +----------------------------------------+ |
| | (logo) PLENERGY  7,0 km  ...  | 1,59⁹ | | |  segmentos contiguos del grupo
| +----------------------------------------+ |
| +----------------------------------------+ |
| | Anuncio (hueco fijo, sin animar)       | |  nativo: solo entre grupos (aparcado)
| +----------------------------------------+ |
| 1,619: 3 gasolineras (+0,020)               |  siguiente grupo
+--------------------------------------------+
```

**Boceto de la ficha (412 dp).**

```
+--------------------------------------------+
| (logo) BALLENOIL                       [x] |
| Camino Pozo del Tío Raimundo, 6, Madrid    |
| Abierta 24 h   6,7 km   Margen derecho     |
| +----------------------------------------+ |
| |  Gasolina 95 E5                        | |  panel grande (shapes.large)
| |  1,59⁹ €/L                             | |  halo radial detrás de las cifras
| |  (o) Empatada con 8 más como la más    | |  punto verde + palabra, nunca solo color
| |      barata de las 208 cercanas        | |
| |  [|-----------------------------]      | |  regla de zona (208 cercanas): mín a máx
| |  Puesto 66 de 856 en la provincia      | |  ámbito escrito (línea secundaria)
| +----------------------------------------+ |
| Todos los precios                          |
|  Diésel A ............ 1,74⁹                |
| Últimos 30 días (gráfico)                  |
+--------------------------------------------+
| [   Cómo llegar   ] [Compartir] [Favorita] |  barra; sin FAB encima (A-01)
+--------------------------------------------+
```

**840 y 1440 dp, y web.**
- **840 dp:** dos paneles; la lista con ancho máximo (A-03) y la ficha a la derecha con el panel grande arriba.
- **1440 dp:** lista de 480 dp como máximo, ficha centrada a 720 dp, y las herramientas con `widthIn(max = 640.dp)` (A-02).
- **Web sin mapa:** la cabecera es flat (no hay nada detrás que desenfocar), la lista ocupa el sitio del mapa y el panel funciona igual. **El objeto memorable no depende del mapa.**

**Qué se anima y cómo.**

| Qué | Propiedad | Spec | Duración aprox. | Interrumpible | Reducir movimiento |
|---|---|---|---|---|---|
| Dígitos del panel al cambiar de combustible | desplazamiento vertical + alfa por dígito | `fastSpatialSpec` + `fastEffectsSpec` | ≈150–200 ms `[SUPUESTO valor del esquema]` | sí (`AnimatedContent`) | cambio directo |
| Fila a ficha | límites (`sharedBounds`) | `fastSpatialSpec` (como hoy) | ≈150 ms | sí | corte directo |
| Cabecera que se retira con la ficha abierta (A-16) | desplazamiento | `defaultSpatialSpec` | ≈300 ms | sí | sin desplazamiento, solo alfa |
| Halo del panel | — | estático | — | — | — |

- **Shader:** opcional y descartado como prioridad (§9). Un «bloom» del LED en AGSL, solo en API 33+ y solo en el panel de la ficha, con el `Brush.radialGradient` como reserva en todas las plataformas. En iOS y web haría falta un `expect/actual` con SkSL. Valor bajo para su coste.
- **Reducir movimiento:** en Android y iOS se lee del sistema. En web hay que escribir `rememberReduceMotion` a mano (CMP no lo gestiona en web).

**Dependencias nuevas:** ninguna obligatoria. Barlow Semi Condensed `[NUEVA]` (recurso de fuente; opcional, D6).

**Rendimiento (no medido).**
- Las cifras con `AnimatedContent` por dígito son 5 composables por precio y **solo en el panel visible** (ficha y fila seleccionada). En la lista no se anima nada al desplazar.
- El halo es un `Brush`, sin coste de desenfoque.
- En Android 24–30, la cabecera es translúcida sin desenfoque, como hoy.
- En wasm, la carga de ~12 MB y el pintado en `canvas` mandan. Nada de esta dirección se ha medido allí.

**Accesibilidad.**
- El panel da contraste de sobra (8–16:1).
- El nivel no depende del color: palabra («La más barata», «En la media», «Más cara que la media») y **posición en la regla de zona**.
- La semántica de la fila conserva la frase de hoy y lee «1,599» entero, no «1,59 y 9».
- Objetivos táctiles de 48 dp.
- «Alto contraste»: el panel se mantiene (ya es sólido), la hoja y la cabecera pasan a sólidas y el halo se quita.
- Daltonismo: el LED verde y el ámbar no se distinguen bien en rojo-verde. Por eso «la más barata» lleva siempre la palabra y la posición, nunca solo el punto.

**Riesgos.**
1. Un panel casi negro con cifras ámbar es la traza **«negro con acento ácido»** si se extiende. Se limita a **un objeto**, el precio: la interfaz sigue clara y el ámbar no se usa en texto sobre superficie.
2. En oscuro el panel se funde con el fondo. Se resuelve con el contorno de 3,73:1.
3. El ámbar recuerda a marcas con naranja (Repsol, Galp) `[SUPUESTO sobre sus colores]`. Pero aparece en cifras, no en superficies.
4. La milésima pequeña se lee peor con la fuente al 200 %. Se prueba en esa escala.

**Hallazgos que resuelve:**
- A-12: agrupación, desempate y regla de zona.
- A-22: el chip del gráfico pasa a una frase con unidad.
- A-23: la tarjeta héroe usa el panel, no `primaryContainer`.
- A-19: tipografía por roles.
- A-01 y A-16: con la ficha abierta, el FAB se oculta y la cabecera se retira.
- A-17: la fila seleccionada lleva el panel en «seleccionado» y `semantics { selected = true }`.

**No resuelve:** A-06 (CMP), A-24 (regla común de §4), A-04, A-05 y A-09 (rama de arreglos), A-27 (se resuelve en el mapa con tamaño y halo, en cualquier dirección).

**Esfuerzo relativo:** **medio**. Tokens y `PriceTypography` en `core/theme` (común). El componente `PriceTag`/panel sustituye a `PricePill` en `core/ui/components` (común). La agrupación de empates es una función pura del dominio, con tests. **Código de plataforma:** solo el widget (Glance, Android) y `rememberReduceMotion` en web. El resto es `commonMain`.

**Segunda pasada:**
- Cambié «píldora verde con flecha» por «panel oscuro con cifras ámbar y palabra de posición» porque la píldora verde es el gesto de cualquier app de combustible y no ordena nada cuando todas empatan.
- Cambié «panel oscuro como fondo de toda la cabecera» por «panel solo en el objeto precio» porque la primera versión caía en negro con acento.
- Cambié «hoja de cristal desenfocada sobre el mapa» por «translúcida sobre el mapa; desenfoque solo sobre Compose» porque el mapa nativo no se puede desenfocar (`Glass.kt`).

### 4.B «Etiqueta»: la geometría del boquerel

**Idea:** la familia de combustible se ve en su forma. El conductor ya sabe en el surtidor que el suyo es el círculo o el cuadrado, y la app lo usa así:
- en el chip de combustible;
- en el perfil del coche;
- en la cabecera de la ficha;
- en el widget;
- en la leyenda del mapa.

Al cambiar de familia (de gasolina a GLP, por ejemplo), la forma **se transforma** (morph). **Lo único memorable** es esa geometría. Todo lo demás es tinta sobre papel, **sin color de tono**.

**Por qué sale de las gasolineras:** la etiqueta europea está en cada boquerel desde 2018 (§2.1, verificado) y es monocroma. Esta dirección es la que **rompe de verdad con azul, verde y tarjeta**:
- **paleta:** sin tono;
- **forma:** el contorno de la etiqueta en lugar de la tarjeta rellena;
- **tipografía:** la del sistema, con peso por roles y la cifra en negativo para la más barata.

**Correspondencia de cada `FuelType` (todos los del enumerado).**

| Forma | `FuelType` |
|---|---|
| **Círculo** (tipo gasolina) | `GASOLINE_95_E5`, `GASOLINE_95_E10`, `GASOLINE_95_E5_PREMIUM`, `GASOLINE_95_E25`, `GASOLINE_95_E85`, `GASOLINE_98_E5`, `GASOLINE_98_E10`, `RENEWABLE_GASOLINE`; `BIOETHANOL` `[SUPUESTO: el folleto pone E85 en el círculo; que el bioetanol del Ministerio sea un E85 no está comprobado]` |
| **Cuadrado** (tipo gasóleo) | `DIESEL_A`, `DIESEL_PREMIUM`, `DIESEL_B`, `RENEWABLE_DIESEL` (el folleto: XTL es diésel sintético), `BIODIESEL` |
| **Rombo** (gaseosos) | `LPG`, `CNG`, `LNG`, `BIOGAS_CNG`, `BIOGAS_LNG`, `HYDROGEN` |
| **Sin forma** (no es combustible de la etiqueta o no se sabe) | `ADBLUE`, `METHANOL`, `AMMONIA` |

**El morph solo ocurre entre familias.** De Gasolina 95 E5 a 98 E5 es de círculo a círculo: solo cambia el texto (fundido). Que nadie espere ver una forma nueva en cada cambio.

**Tokens.**

| Nombre | Rol | Claro | Oscuro | Cómo se expresa |
|---|---|---|---|---|
| Papel | fondo y superficies | `#F8F9FA` | `#141518` | `PaletteStyle.Monochrome` + sustitución de superficies |
| Tinta | texto, contorno de la etiqueta, selección | `#17191C` | `#ECEDEF` | `primary` = tinta (sustitución) |
| Rótulo | texto secundario | `#4A4F55` | `#B4B8BD` | `onSurfaceVariant` |
| Contorno | trazo de la etiqueta de 2 dp | `#5E636A` | `#8B9097` | `outline` |
| Aviso | cerrada, error | `#B3261E` | `#F2B8B5` | `error` de M3 (lo genera MaterialKolor) |

`PaletteStyle.Monochrome` existe en MaterialKolor 5.0.1 `[VERIFICADO fuentes material-kolor-5.0.1-sources.jar en la caché de Gradle 2026-10-26, PaletteStyle.kt]`. El aspecto exacto del esquema que genera es `[SUPUESTO]`.

**Pares.**

| Par | Cuenta | Razón |
|---|---|---|
| Tinta sobre papel (claro / oscuro) | (0,9461 + 0,05) / (0,0096 + 0,05); (0,8463 + 0,05) / (0,0075 + 0,05) | **16,71 / 15,59:1** ✔ |
| Negativo: papel sobre tinta (la más barata, la selección) | los mismos dos colores invertidos: misma cuenta | **16,71 / 15,59:1** ✔ |
| Rótulo sobre papel | (0,9461 + 0,05) / (0,0770 + 0,05); (0,4766 + 0,05) / (0,0075 + 0,05) | **7,84 / 9,16:1** ✔ |
| Contorno de 2 dp (no textual) | (0,9461 + 0,05) / (0,1234 + 0,05); (0,2767 + 0,05) / (0,0075 + 0,05) | **5,74 / 5,68:1** ≥3 ✔ |
| Aviso sobre papel | (0,9461 + 0,05) / (0,1106 + 0,05); (0,5649 + 0,05) / (0,0075 + 0,05) | **6,20 / 10,69:1** ✔ |

**Nivel de precio sin color:**
- la más barata del grupo o de la zona va en **negativo** (etiqueta rellena de tinta con cifras de papel);
- en la media, contorno;
- más cara que la media, contorno discontinuo con «+0,0xx».

Las tres se distinguen en escala de grises, con daltonismo y en una impresión.

**Tipografía:** la del sistema, sin fuente nueva. Precio en `titleLarge` con `tnum` y la milésima a tamaño completo (en B se lee entera: es la dirección «etiqueta», no «panel»). Los nombres de estación en `titleSmall`, con el peso que traiga el rol y no `fontWeight` (A-19).

**Formas:**
- etiquetas con el contorno de 2 dp y radio pequeño (8 dp);
- las formas de familia con `MaterialShapes.Circle`, `Square` y `Diamond` mediante `toShape()`, a 20 dp en el chip y a 40 dp en la cabecera de la ficha;
- **sin tarjetas rellenas**: la fila es papel, el precio es la etiqueta y las filas se separan con 8 dp de espacio.

**Prohibido el filete fino entre filas:** con tinta sobre papel y filetes, esto sería la traza «periódico». Lo que lo separa de un periódico es la forma (etiquetas con contorno grueso y redondeado) y la tipografía de sistema sin serifa.

**Materiales:** **solo flat**. Sin cristal ni degradados, también sobre el mapa: cabecera y hoja opacas (papel al 100 %). Es coherente con la etiqueta y es lo más barato en gama baja y en wasm.

**Movimiento.**
- Morph de la forma al cambiar de familia (`Morph(from, to)` con `toPath(progress)`, el progreso con `defaultSpatialSpec`).
- El negativo de «la más barata» pasa de una fila a otra con `fastEffectsSpec` (color de fondo).
- `LoadingIndicator`, que ya transforma formas de M3E, en las cargas largas (los ~12 MB de la web).

**Hápticos:** `Confirm` al cambiar de familia en el perfil del coche. Es un cambio raro y con consecuencias: cambia todo el listado.

**Widget (Glance):**
- fondo de papel con un drawable `<shape>` con `<stroke android:width="2dp">` de tinta;
- la forma de familia como vector drawable (círculo, cuadrado o rombo) vía `ImageProvider`;
- la cifra entera en tinta.

Es el widget más legible en cualquier fondo de pantalla.

**Boceto de Explorar (412 dp, web o Android en lista).**

```
+--------------------------------------------+
| [Golf (o)]  Buscar calle o gasolinera [fil]|  opaca
| (o) Gasolina 95 E5   (o) 95 E10   [] Diésel A   <> GLP |
| 208 gasolineras cerca                      |
| [ Mejor ][ Barata ][ Cerca ]               |
|                                            |
| BALLENOIL                  #############   |
| 6,7 km, abierta 24 h       # 1,599 €/L #   |  negativo: la más barata
| Llenar 80 €                #############   |
|                                            |
| PLENERGY                   +-----------+   |
| 7,0 km, abierta 24 h       | 1,599 €/L |   |  contorno: empate
|                            +-----------+   |
| ... 7 más a 1,599 (ver)                     |  empate plegado
|                                            |
| PETROPRIX                  +- - - - - -+   |
| 7,6 km                     | 1,619 €/L |   |  +0,020: discontinuo
+--------------------------------------------+
  (o) círculo, [] cuadrado, <> rombo: formas de MaterialShapes, no texto
```

**Boceto de la ficha (412 dp).**

```
+--------------------------------------------+
|  ( o )  BALLENOIL                      [x] |  la forma grande de la familia (40 dp)
|         Camino Pozo del Tío Raimundo, 6    |
|  Gasolina 95 E5                            |
|  #################################         |
|  #   1,599 €/L                   #         |  etiqueta en negativo
|  #   Empatada con 8 más: la más  #         |
|  #   barata de las 208 cercanas  #         |
|  #################################         |
|  Todos los precios                         |
|  ( o ) Gasolina 95 E5         1,599        |
|  [   ] Diésel A               1,749        |  cada combustible con su forma
|  < > GLP                      0,899        |
+--------------------------------------------+
| [   Cómo llegar   ] [Compartir] [Favorita] |
+--------------------------------------------+
```

**840 y 1440 dp, y web sin mapa.** Esta es la dirección que **mejor funciona sin mapa**: es lista-primero de origen. En 840 y 1440 dp, dos paneles con el mismo lenguaje. En Android con mapa, el mapa se queda como está hoy: **los pines no cambian de forma**. Son *bitmaps* de osmdroid o MapKit y la forma de familia en el pin chocaría con su significado (precio). El mapa solo lleva la forma en la leyenda del chip.

**Qué se anima y cómo.**

| Qué | Propiedad | Spec | Duración aprox. | Interrumpible | Reducir movimiento |
|---|---|---|---|---|---|
| Forma de familia | progreso del `Morph` (geometría) | `defaultSpatialSpec` | ≈300 ms `[SUPUESTO]` | sí (`Animatable`) | cambio directo de forma |
| Negativo de «la más barata» | color del contenedor | `fastEffectsSpec` | ≈150 ms | sí | cambio directo |
| Carga | `LoadingIndicator` | el suyo | — | — | indicador lineal estático `[SUPUESTO: comprobar si respeta la escala de animación]` |

- **Shader:** ninguno, por principio (flat).

**Dependencias nuevas:** ninguna. `graphics-shapes` llega con `material3` como dependencia de API. Que no haga falta declararla es `[SUPUESTO]` hasta compilar.

**Rendimiento (no medido):** es la más barata de las tres. Sin desenfoque, sin degradados y sin animación en la lista. El morph es un `Path` por chip y solo al cambiar de familia.

**Accesibilidad:**
- contrastes de 5,7 a 16,7:1;
- el nivel de precio por relleno y trazo, sin color;
- la forma es decorativa para el lector de pantalla (`contentDescription = null`), porque el nombre del combustible ya va en texto;
- «Alto contraste» apenas cambia nada: ya es sólida;
- objetivos de 48 dp.

**Riesgos:**
1. Es **la más alejada de lo que pidió el usuario** (widgets coloridos, cristal y degradados): podría parecerle triste.
2. Sin un acento de color, la acción principal («Cómo llegar») depende del negativo de tinta. Hay que comprobar que se reconoce como botón.
3. Los códigos de la norma están en inglés (D7).
4. Las formas son API experimental de M3E.

**Hallazgos que resuelve:**
- A-12: negativo, contorno, discontinuo y empate plegado.
- A-13: los botones dejan de ser tonales grises; son tinta y papel.
- A-15: icono vectorial.
- A-22.
- A-23: la tarjeta héroe con la forma de la familia del coche.
- A-27: en la leyenda; el mapa necesita además tamaño o halo.
- A-17: la fila seleccionada con contorno de 2 dp de tinta y `selected`.

**No resuelve:** A-24, A-06 ni la composición del mapa.

**Esfuerzo relativo:** **medio-bajo**. Tokens, la correspondencia `FuelType` y forma (pura, en `core/domain`, sin Compose) y un `FuelShape` en `core/theme/components` (común). Plataforma: el widget (vectores XML) y `rememberReduceMotion` en web.

**Segunda pasada:**
- Cambié «un acento amarillo de marcador» por «sin tono; el negativo es el acento» porque el amarillo con tinta en oscuro era otra vez negro con acento ácido, y además es el color de Shell `[SUPUESTO]`.
- Cambié «la forma en los pines» por «la forma solo en la leyenda» porque los pines son *bitmaps* y la forma ya significa familia, no precio.
- Cambié «código dentro de la forma en cada fila» por «forma sola y nombre en texto» porque a 412 dp no cabe y el código en inglés confunde.

### 4.C «Tramo»: la lista como carretera

**Idea:** la lista de Explorar y la de Ruta se dibujan como una carretera vertical: una cinta de asfalto a la izquierda, con líneas viales blancas, partida en **tramos**.
- En **Barata** y **Mejor**, cada tramo es un precio, de modo que **los empates comparten tramo**: «Tramo a 1,599: 9 gasolineras». El paso al siguiente tramo dice cuánto sube: «+0,020».
- En **Cerca** y en **Ruta**, los tramos son de distancia («de 5 a 10 km», «km 40–80 de tu ruta») y la cinta marca los huecos sin estaciones (`legsWithoutStation`).

**Lo único memorable** es esa cinta. Lo demás es M3 sobrio.

**Por qué sale de las gasolineras:** el conductor piensa en tramos («la próxima está a 30 km») y la app ya calcula tramos sin estación en la ruta (R6d). La cinta resuelve el empate sin inventar un orden.

**Tokens.**

| Nombre | Rol | Claro | Oscuro | Cómo se expresa |
|---|---|---|---|---|
| Hormigón | superficie | `#EEEFEC` | `#18191B` | sustitución de `neutralSurfaces` (tono 94 / 10) |
| Asfalto | cinta, cabecera de tramo | `#2B2D30` | `#26282B` | sustitución: `surfaceInverse`-like, campo `RoadColors.asphalt` |
| Blanco vial | líneas, texto sobre asfalto | `#F2F2EE` | `#F2F2EE` | `RoadColors.marking` |
| Azul servicio | acción principal | `#1E50A2` | `#A9C4FF` | **semilla** `#1E50A2` (TonalSpot); en oscuro, tono 80 objetivo |
| Azul servicio sobre asfalto | acento dentro de la cinta | `#8FB0FF` | `#8FB0FF` | `RoadColors.accentOnAsphalt` |
| Tinta | texto | `#1C1D1F` | `#E4E4E0` | `textOnSurface` |

El azul de las señales de servicio de carretera (el pictograma blanco del surtidor sobre fondo azul) es la referencia. El número de la señal y su color normativo son `[SUPUESTO: comprobar en el catálogo de señales de la DGT]`.

**Pares.**

| Par | Cuenta | Razón |
|---|---|---|
| Blanco vial sobre asfalto (claro / oscuro) | (0,8855 + 0,05) / (0,0260 + 0,05); / (0,0210 + 0,05) | **12,30 / 13,17:1** ✔ |
| Texto secundario `#C9CCD1` sobre asfalto | (0,6021 + 0,05) / (0,0260 + 0,05) | **8,58:1** ✔ |
| Asfalto sobre hormigón (no textual, claro) | (0,8597 + 0,05) / (0,0260 + 0,05) | **11,96:1** ✔ |
| Asfalto sobre superficie (oscuro) | `#26282B` / `#18191B`: (0,0210 + 0,05) / (0,0097 + 0,05) | **1,19:1** ✘ **rechazado como borde**: la cinta se delimita con las líneas blancas (blanco vial sobre la superficie, **15,67:1**) |
| Azul servicio `#1E50A2` sobre asfalto | (0,0862 + 0,05) / (0,0260 + 0,05) | **1,79:1** ✘ **rechazado** |
| Sustituto `#8FB0FF` sobre asfalto (claro / oscuro) | (0,4411 + 0,05) / (0,0260 + 0,05) | **6,46 / 6,91:1** ✔ |
| Blanco sobre azul servicio (botón) | (1 + 0,05) / (0,0862 + 0,05) | **7,71:1** ✔ |
| Azul servicio sobre hormigón / `#A9C4FF` sobre superficie oscura | (0,8597 + 0,05) / (0,0862 + 0,05); (0,5513 + 0,05) / (0,0097 + 0,05) | **6,68 / 10,08:1** ✔ |
| Tinta sobre hormigón (claro / oscuro) | (0,8597 + 0,05) / (0,0122 + 0,05); (0,7736 + 0,05) / (0,0097 + 0,05) | **14,61 / 13,80:1** ✔ |

**Tipografía.** La del sistema con `tnum`. Opción `[NUEVA]` (D6): **Overpass** (OFL 1.1 / LGPL 2.1, «inspirada en Highway Gothic») `[VERIFICADO https://github.com/RedHatOfficial/Overpass 2026-10-26]`. **Ojo:** Highway Gothic es la señalética de EE. UU., no la española. Las tipografías de las señales españolas (familias «Carretera» y «Autopista» de la norma) no tienen licencia libre conocida `[SUPUESTO]`. Que Overpass tenga cifras tabulares es `[SUPUESTO]`. Cambian `titleSmall` de las cabeceras de tramo y los roles del precio.

**Formas:**
- la cinta es un rectángulo de 24 dp sin radio, con un trazo blanco discontinuo de 2 dp (en `Canvas`, con `PathEffect.dashPathEffect`);
- las filas tienen radio medio (20 dp), como hoy, pero **cuelgan de la cinta**: un marcador circular de 12 dp sobre la línea, como un hito;
- la cabecera del tramo es una placa de asfalto con `shapes.extraSmall`.

**Materiales:**
- **flat**;
- **glass** solo sobre el mapa (translúcido, como hoy) y con desenfoque Haze en la cabecera sobre la lista (API 31+);
- **degradado**: ninguno en la UI; uno en el widget (asfalto, de `#2B2D30` a `#1F2124`, vertical).

**Movimiento:**
- La cabecera del tramo es fija (*sticky*) mientras se desplaza ese tramo.
- La selección: el marcador de la fila elegida crece de 12 a 20 dp y la cinta se aclara en ese punto. Usa `fastSpatialSpec` y `fastEffectsSpec`.
- En Ruta, el marcador «estás aquí» (cuando hay ubicación) baja por la cinta.
- Nada se anima solo.

**Hápticos:** un `SegmentTick` (o `TextHandleMove` si no existe en CMP, `[SUPUESTO]`) al cruzar una cabecera de tramo mientras se arrastra el pulgar en la barra de desplazamiento rápido. Si no hay barra de desplazamiento rápido, ninguno.

**Widget (Glance):** fondo asfalto (drawable `<shape>` con `<gradient>` vertical), un trazo blanco discontinuo (drawable con `<stroke android:dashWidth>`), cifras en blanco vial y el nombre de la estación debajo. La milésima en superíndice no se usa: la cifra va entera.

**Boceto de Explorar (412 dp, orden «Barata»; vale con y sin mapa).**

```
+--------------------------------------------+
| [Golf]  Buscar calle o gasolinera   [filt] |
| (Gasolina 95 E5) (95 E10) (Diésel A) (GLP) |
| [ Mejor ][ Barata ][ Cerca ]               |
|##| Tramo a 1,599 €/L: 9 gasolineras        |  placa de asfalto (sticky)
|##|                                         |
|#o|- BALLENOIL   6,7 km   1,599   Llenar 80 |  o = hito sobre la línea
|# |                                         |
|#o|- PLENERGY    7,0 km   1,599             |
|# |  ... 7 más en este tramo                |
|##| Sube 0,020: tramo a 1,619 (3)           |  el salto se dice con verbo
|#o|- PETROPRIX   7,6 km   1,619             |
+--------------------------------------------+
  ## = cinta de asfalto con la línea discontinua blanca
```

En «Cerca», las placas cambian a «Hasta 5 km», «De 5 a 10 km»… En **Ruta**, a «Km 0–40 de tu ruta» y «Sin gasolineras de GLP durante 162 km», que es el hueco real de la A-2 según R6a.

**Boceto de la ficha (412 dp).**

```
+--------------------------------------------+
| (logo) BALLENOIL                       [x] |
| Camino Pozo del Tío Raimundo, 6, Madrid    |
| +---------------------+  1,599 €/L         |
| |##  tú  o-----o  ##  |  En el tramo más   |
| |##  6,7 km, 9 min ## |  barato (9 iguales)|
| +---------------------+                    |
| Todos los precios / 30 días / mejor día    |
+--------------------------------------------+
| [   Cómo llegar   ] [Compartir] [Favorita] |
+--------------------------------------------+
```

**840 y 1440 dp, y web.**
- La cinta va en el panel de la lista; la ficha, a la derecha.
- En **1440 dp, Ruta** usa dos paneles: la cinta de la ruta a la izquierda y la ficha a la derecha. Es la ruta a 1440 sin dos paneles que anotó R7.
- **Sin mapa** funciona igual. En Ruta la cinta **sustituye** al mapa de la ruta en la web.

**Qué se anima y cómo.**

| Qué | Propiedad | Spec | Duración aprox. | Interrumpible | Reducir movimiento |
|---|---|---|---|---|---|
| Hito seleccionado | tamaño y color | `fastSpatialSpec` / `fastEffectsSpec` | ≈150 ms | sí | cambio directo |
| Placa de tramo | posición (sticky) | la de la lista | — | — | — |
| «Estás aquí» en Ruta | desplazamiento en Y | `defaultSpatialSpec` | ≈300 ms | sí | salta |

- **Shader:** opcional y descartado (§9). Un grano de asfalto en AGSL (API 33+) en la cinta, con el color plano como reserva. Valor decorativo y coste en todas las filas visibles: **va contra la regla de no poner shaders en elementos de lista**.

**Dependencias nuevas:** ninguna obligatoria; Overpass `[NUEVA]`, opcional (D6).

**Rendimiento (no medido):**
- La cinta es un `Canvas` por fila (dos rectángulos y una línea discontinua). Barato, pero se dibuja en cada fila visible.
- Las cabeceras *sticky* de `LazyColumn` (`stickyHeader`) tienen un coste conocido en listas largas `[SUPUESTO]`.
- En wasm no se ha medido nada.

**Accesibilidad:**
- La cinta es decorativa (`clearAndSetSemantics {}`).
- La cabecera del tramo es `heading` («Tramo a 1,599 euros por litro: 9 gasolineras»), así que TalkBack puede saltar de tramo en tramo, cosa que hoy no se puede.
- Contrastes de 6,5 a 15,7:1.
- «Alto contraste»: la cinta pasa a tinta sólida y las líneas siguen blancas.

**Riesgos:**
1. Es la dirección más **cara en estructura**: cambia `PagedList`, `StationsSheetContent`, Ruta y Favoritas.
2. En «Mejor» (puntuación combinada) los tramos por precio no siguen el orden. Se decide en D9: tramos solo en «Barata» y «Cerca».
3. La cinta resta unos 32 dp de ancho a 360 dp.
4. Se puede leer como un «adorno de carretera» si los tramos no aportan información.

**Hallazgos que resuelve:**
- A-12, de la mejor manera: el empate es un tramo.
- El hueco de GLP en la ruta (entrada de R8 desde R6a): es un tramo con su texto.
- La ruta a 1440 sin dos paneles (entrada de R7) y A-02 en Ruta.
- A-17: el hito seleccionado.

**No resuelve:** A-23, A-13 ni A-22 por sí sola. A-10 y A-14 tampoco: A-10 desaparece con E1-B (§7) y A-14 es el estado vacío de Repostajes (rama de arreglos).

**Esfuerzo relativo:** **alto**. Agrupar en tramos es una función pura del dominio (precio o distancia en tramos, con tests). La cinta es un `Canvas` común. Plataforma: el widget.

**Segunda pasada:**
- Cambié «cinta de distancia siempre» por «tramos de precio en Barata, de distancia en Cerca y en Ruta» porque una cinta de kilómetros con la lista ordenada por precio no significa nada.
- Cambié «hitos kilométricos con capuchón rojo» por «hitos neutros» porque el rojo ya significa «cara» o «cerrada».
- Cambié «azul de señal sobre asfalto» por un azul claro sustituto porque daba 1,79:1.

---

## 5. Prueba de lo genérico

**La app «de cualquier gasolinera»** tendría: semilla azul o verde, píldora de precio verde o roja con flecha, tarjetas M3 rellenas iguales con la misma sombra, una hoja blanca sobre el mapa y un FAB con menú. **Es la app de hoy** (capturas `01-explorar-lista_412-claro`, `07-garaje_412-claro`, `a01`).

| Dirección | Lo que elegiría «cualquiera» | Qué cambié y por qué |
|---|---|---|
| A «Tótem» | Píldora verde, tarjeta, precio en `titleMedium` negro | Cambié la píldora por un **panel oscuro con cifras tabulares ámbar y la milésima en superíndice**, y la tarjeta suelta por una **lista segmentada con grupos de empate**, porque el objeto de la gasolinera es el tótem, no un chip. El acento de color pasa de azul a **ámbar** (semilla nueva), y el verde se queda en un punto con palabra. Rompe con el azul y el verde; conserva la estructura M3. |
| B «Etiqueta» | Iconos de surtidor genéricos y chips con check | Cambié los chips de texto por **formas de familia** (círculo, cuadrado y rombo de la norma), la paleta por **tinta y papel sin tono**, el relleno de las tarjetas por **contorno de etiqueta** y el «verde = barata» por **negativo = la más barata**. **Es la que rompe de verdad con verde, azul y tarjeta en paleta, forma y tipografía (peso y negativo).** |
| C «Tramo» | Lista plana ordenada con separadores | Cambié los separadores y las tarjetas sueltas por una **cinta de asfalto partida en tramos**. El empate deja de ser nueve filas iguales y pasa a ser un tramo. El azul se queda, pero como **azul de señal de servicio** sobre asfalto y hormigón, no como semilla «tech». |

**Trazas de diseño generado, revisadas:**
- **Crema con serifa y terracota:** ninguna dirección. El papel de B es blanco frío `#F8F9FA`, sin serifa.
- **Negro con acento ácido:** el riesgo está en A. Se limita el panel al objeto precio, y en B se quitó el amarillo.
- **Periódico con filetes finos:** el riesgo está en B. Se prohíben los filetes.
- **Kit SaaS de tarjetas iguales con la misma sombra:** es lo de hoy. A lo sustituye por la lista segmentada, B por las etiquetas y C por la cinta.
- **Versalitas con puntos medios y flechas de texto:** no se usan en bocetos ni en textos. «Ver», «Sube 0,020» y «Cómo llegar» son verbos.

---

## 6. Comparativa y recomendación

| | A «Tótem» | B «Etiqueta» | C «Tramo» |
|---|---|---|---|
| **Identidad** (lo memorable) | Tipografía del precio: panel, cifras, milésima | Forma de familia y morph | Estructura: cinta y tramos |
| **Rompe con verde, azul y tarjeta** | Color sí (ámbar); forma a medias | **Sí, en todo** | A medias (azul de señal) |
| **Coste** | Medio | Medio-bajo | Alto |
| **Riesgo en gama baja (API 24–30)** | Bajo: sin desenfoque, el halo es un `Brush` | Mínimo | Bajo-medio: `Canvas` por fila y *sticky* |
| **Riesgo en wasm (no medido)** | Bajo-medio: `AnimatedContent` por dígito en la ficha | Mínimo | Medio: estructura de lista más pesada |
| **Dependencias nuevas** | Opcional: Barlow Semi Condensed `[NUEVA]` | Ninguna | Opcional: Overpass `[NUEVA]` |
| **412 / 840 / 1440** | Bien / bien (con ancho máximo) / bien | Bien / bien / bien | Justo a 360 (cinta) / bien / **muy bien en Ruta** |
| **Web sin mapa** | Funciona; el panel no depende del mapa | **La mejor**: nace lista-primero | Funciona; en Ruta sustituye al mapa |
| **Encaja con lo que pidió el usuario** (expressive, color, glass, degradado) | **Sí**: halo, translucidez, color cálido | Poco: flat y sin color | Medio |
| **Hallazgos** | A-12, A-16, A-17, A-22, A-23 | A-12, A-13, A-15, A-17, A-22, A-23 | A-12 (mejor), A-17, hueco de GLP en ruta y Ruta a 1440 |

**Recomendación: una combinación explícita con una sola paleta.**
1. **Paleta y tipografía de A**: semilla ámbar, superficies neutras, panel oscuro solo en el objeto precio. Es la única que cumple a la vez «rompe con azul y verde» y «colorido y expressive», que es lo que pidió el usuario.
2. **Geometría de B, solo como marca de familia**: en el chip de combustible, en el perfil del coche, en la cabecera de la ficha y en el widget, dibujada **con la tinta y el contorno de A** (sin la paleta monocroma de B). La paleta de B se descarta en la combinación: dos paletas chocan.
3. **Los tramos de C, solo como forma de agrupar**:
   - los empates en Barata, como cabecera de grupo;
   - la pantalla de **Ruta** completa con la cinta.
   Explorar no lleva cinta (ahorra el riesgo de los 360 dp y el coste estructural).

**Orden de adopción:**
1. Rama de arreglos sin dirección.
2. Tokens de A.
3. Panel de precio y agrupación de empates.
4. Ficha.
5. Formas de B.
6. Ruta con tramos.
7. Widget.

Así lo primero que se ve cambiar es el precio, que es lo que más falla (A-12). El detalle está en §10.

**Lo que se pierde con la combinación:** la pureza de B (sin color) y la cinta en Explorar de C. Si el usuario prefiere romper del todo, **B sola** es la alternativa coherente y más barata.

**Aviso de la revisión (coordinación):** ninguna de las tres direcciones es «colorida» en el sentido de los *widgets* expressive con degradados y cristal que citó el usuario: la recomendada concentra el color en un solo objeto (el panel ámbar) y deja el cristal solo translúcido sobre el mapa. Si el usuario quiere más color, la palanca barata es dar a cada familia de combustible un contenedor tonal propio generado con MaterialKolor (sin hex nuevos) en el chip y la cabecera de la ficha, y un degradado en el widget; se deja anotado en D1 para que lo decida.

---

## 7. Estructura de la sección de GLP (E1) vista desde la dirección elegida

Las opciones son las de `2026-10-22-glp-evaluacion.md` §5. R6b–R6f están hechos, así que el modelo ya cuenta el GLP del coche en «Mejor», «Llenar», ficha y ruta.

**A. Mantener la pantalla.** Con la dirección elegida, la pantalla «¿GLP o gasolina?» lleva dos paneles de precio lado a lado (GLP en rombo, gasolina en círculo) y el umbral de equilibrio. Para un coche sin GLP no se muestra en el menú. Sigue siendo una pantalla con un veredicto casi constante.

```
| < > GLP            ( o ) Gasolina 95 E5   |
| [ 0,89⁹ ]          [ 1,59⁹ ]              |
| Te compensa mientras el GLP cueste menos  |
| de 1,21 €/L (hoy, 0,31 € por debajo)      |
```

**B. Integrar en coche, Explorar, ficha y ruta (recomendada, como en R6a).**
- **Explorar:** con un perfil bifuel, el chip de combustible muestra dos formas (rombo y círculo) y un toque cambia entre GLP y el combustible base. La forma hace el morph de rombo a círculo, que es el único sitio donde el morph de familia **ocurre de verdad cada día**.
- **Ficha:** el panel del combustible del coche más una línea «Con tu GLP: 0,31 €/L menos que la gasolina aquí».
- **Garaje:** la tarjeta héroe «Tu ahorro con GLP» con el umbral, el ahorro por 100 km y la autonomía total (`totalRangeKm`).
- **Ruta:** el tramo «Sin GLP durante 162 km» y la alternativa «Terminar con gasolina» (`tripCostFallingBack`).

```
Explorar:  [Golf < > / ( o )]  GLP  |  Gasolina 95 E5
Garaje:    +--------------------------------------+
           | Tu ahorro con GLP                    |
           | 4,10 € cada 100 km. Compensa hasta   |
           | que el GLP cueste 1,21 €/L.          |
           | Autonomía total: 1.150 km            |
           +--------------------------------------+
Ruta:      |##| Sin GLP durante 162 km             |
           |##| Puedes terminar con gasolina: +6 € |
```

(Las cifras de los bocetos son de ejemplo, no medidas).

**C. Panel reconvertido.** Una pantalla «Cobertura del GLP»: estaciones de GLP cercanas en tramos (C), el ahorro y los huecos de la ruta. Duplica Explorar con el chip GLP.

```
| Cobertura del GLP                         |
| [ 0,89⁹ ] la más barata a 4,2 km          |
| Hasta 10 km: 3 estaciones con GLP         |
| De 10 a 50 km: 7                          |
| En tu ruta guardada: sin GLP durante 162 km|
| Ahorras 4,10 € cada 100 km con GLP        |
```

**E4 (calculadora de conversión):** fuera de R8, salvo que el usuario la quiera (era la recomendada en R6a). **E5 (Explorar en GLP para un bifuel):** opción B, ofrecerlo al activar el bifuel en el editor («Buscar con GLP por defecto»). Encaja con el conmutador de dos formas.

---

## 8. Adopción de Adaptive de Navigation 3

**Hoy:**
- la selección vive en `ExploreViewModel` (`paneDetailId`);
- `TwoPanes` (`ExploreHost.kt:85-112`) pinta la ficha fuera de la pila de «atrás» (observación 8 de `docs/verificacion/2026-10-22-android.md`);
- el umbral es 840 dp, o 600 dp en horizontal (`App.kt:52-53`), y a 820 px la ficha va a pantalla completa estirada (A-03).

**Además:** `NoStationSelected` tiene un texto en línea («Elige una gasolinera de la lista para ver su ficha.», `ExploreHost.kt:123`), que incumple `AGENTS.md` §6. Se arregla en la rama que toque ese fichero.

| Opción | Qué es | Pros | Contras |
|---|---|---|---|
| **A. Mantener `TwoPanes`** | Ajustar el umbral y el ancho máximo, sin tocar la navegación | Sin riesgo ni dependencia; lo de R1b ya funciona | La ficha sigue fuera de la pila: «atrás» y el atrás predictivo en dos paneles no son los de una entrada; la ficha de Favoritas y Ruta no se beneficia; cada pantalla nueva con detalle repite el patrón |
| **B. `ListDetailSceneStrategy`** de `org.jetbrains.compose.material3.adaptive:adaptive-navigation3` `[NUEVA]` | La ficha es una entrada de la pila con metadatos de lista y detalle; la estrategia decide uno o dos paneles | El patrón mantenido por Google/JetBrains, con el atrás de cada entrada; sirve igual para Favoritas y Ruta. La 1.3.0 existe con artefactos android, iosarm64, iossimulatorarm64, js y wasm-js y exige `navigation3-ui` ≥1.1.0; el proyecto tiene 1.2.0-rc01 `[VERIFICADO https://repo1.maven.org/maven2/org/jetbrains/compose/material3/adaptive/adaptive-navigation3/1.3.0/adaptive-navigation3-1.3.0.module 2026-10-26]`. La 1.3.0 **ya está en la caché de Gradle del equipo** (otro proyecto la descargó, `[SUPUESTO]` que sea `IoTInventoryApp`) | Dependencia nueva; que funcione con CMP 1.12.2 y `material3` 1.12.0-alpha03 es `[SUPUESTO]` y exige un spike; los umbrales los fija la biblioteca (sus clases de tamaño); hay que sacar la selección del ViewModel a la pila (cambio de arquitectura en Explorar), y en Android el mapa vive en el panel de la lista |
| **C. `SceneStrategy` propia** con la receta de lista y detalle de Navigation 3 | Lo mismo que B, escrito en `core/navigation` | Sin dependencia; umbral a medida (A-03: ~720 dp); se prueba con tests de la lógica pura (como `reduceSentinel`) | Código propio que mantener (más que en B); hay que reimplementar lo que B da hecho (animaciones entre paneles, *placeholder*) |

**Recomendada: B, condicionada a un spike de medio día a un día** (`spike/r8-adaptive`). El spike pasa si:
- compila en los cuatro destinos con la puerta de iOS y `compileKotlinWasmJs`;
- el atrás del navegador funciona (`BrowserBackBridge`);
- el atrás predictivo funciona en Android;
- a 820 px salen dos paneles o, si no, se puede configurar.

**Si el spike falla, C.**

**Razón:** el fallo de fondo (la ficha fuera de la pila) se arregla igual con B que con C, y B es el camino que mantiene el ecosistema. La dependencia necesita la confirmación del usuario (D3).

---

## 9. Las cinco ideas de motion y glass de mejor impacto por coste

Los días son relativos (un día = una rama pequeña con tests y capturas), no estimaciones medidas.

| # | Qué es | Dónde | Coste | `[NUEVA]` | Riesgo en gama baja / wasm | Dirección |
|---|---|---|---|---|---|---|
| 1 | **El FAB se funde con la barra de la ficha** (se oculta con escala y alfa al abrir la ficha, y el menú de herramientas pasa a la barra) y **la cabecera de Explorar se retira** con la ficha abierta | Explorar y ficha (A-01, A-16, A-09) | 1,5 d | No | Bajo / bajo | Todas |
| 2 | **Cifras que ruedan** al cambiar de combustible o de perfil, solo los dígitos que cambian | Panel de la ficha y fila seleccionada | 1 d | No | Bajo / bajo-medio (no medido) | A |
| 3 | **Morph de familia** de combustible (círculo, cuadrado y rombo) en el chip y en el conmutador del bifuel | Chips, perfil, ficha | 1 d | No (API experimental) | Bajo / bajo | B |
| 4 | **La selección se desplaza** en la lista de dos paneles (indicador lateral con `fastSpatialSpec`) y `selected` en la semántica | Lista a 840 y 1440 (A-17) | 0,5 d | No | Mínimo | Todas |
| 5 | **Desenfoque real de la cabecera sobre la lista** (Haze, API 31+, iOS y web; tinte por debajo) y **translúcida sobre el mapa** | Cabecera de Explorar, hoja expandida | 0,5–1 d | No (Haze ya está) | **Medio en wasm (no medido)**; en API 24–30 cae a tinte | A |

**Descartado y por qué:**
- **Desenfocar el mapa** bajo la hoja o la cabecera: el mapa es una vista nativa (osmdroid o MapKit) y Haze solo desenfoca contenido de Compose (`Glass.kt:63-64`).
- **Shaders en filas de lista** (grano de asfalto, LED): coste multiplicado por fila y contra la regla del encargo.
- **«Bloom» AGSL del LED en la ficha:** API 33+, `expect/actual` con SkSL en iOS y web, para un efecto que el `Brush` radial ya da casi igual.
- **`io.github.kyant0:backdrop`** (cristal líquido) `[NUEVA]` y **`haze-glass` / `haze-glass-material3`** `[NUEVA]`: otra dependencia para un efecto que no aporta información; y el cristal sobre el mapa no es posible igualmente.
- **Compottie (Lottie)** `[NUEVA]`: no hay ninguna animación ilustrada que lo justifique.
- **Huecos de anuncio animados:** prohibido (CMP-10437, D3=B); solo espacio fijo para el nativo de la lista.
- **Morph de la forma en los pines del mapa:** son *bitmaps*.
- **Parallax del mapa** al desplazar la hoja: coste en gama baja sin información nueva.

---

## 10. Orden propuesto de las ramas de R8

**Estado de partida** (`docs/hoja-de-ruta.md`, comprobado el 2026-10-26):
- R1b, R1c, R1d, R1e, R4b, R6b, R6c, R6d, R6e, R6f y R7 están **hechos**; el rediseño parte sin el diésel dual-fuel.
- R12c (quitar el banner de la ficha) **no está hecho y está aparcado** con los anuncios. R8 **no diseña sitio para el banner** (A-26) y deja la retirada a R12c.
- Si R8 tiene que tocar `StationDetailContent.kt` y R12c no ha llegado, el banner se queda donde está, y la nueva barra de la ficha no cuenta con él.

| # | Rama | Qué | Depende de | Ficheros que solapan | Paralelo con | Verificación |
|---|---|---|---|---|---|---|
| 0 | `fix/r8-arreglos-base` | **Sin esperar a D1:** A-01 (FAB oculto con ficha), A-02 (`widthIn` en `ToolScreen`), A-04 (`heading` y rol tipográfico), A-05 (rol `slider`), A-07 (Escape en el buscador), A-09 (`contentPadding` inferior), A-11 (nombres), A-13 (botón relleno), A-14 (estado vacío de Repostajes con la acción dentro), A-15 (icono), A-21 (prefijo repetido de la dirección, en el mapeador), texto de `NoStationSelected` | — | `ExploreScreenContent.kt`, `ToolScreen.kt`, `SliderRow.kt`, `FiltersSheet.kt`, `RefuelsScreen.kt`, `strings.xml` | 1 (otro módulo) | tests, detekt, puerta iOS, `compileKotlinWasmJs`, `assembleDebug`; capturas 360/412/820/1440 |
| 1 | `spike/r8-adaptive` | Spike de §8 (B) | D3 | — (rama de usar y tirar) | 0 | compila en 4 destinos; atrás en web y Android |
| 2 | `feat/r8-tokens` | Semilla, `PriceColors.panel*`, `PriceTypography` (tnum, milésima), fuente si D6; `ThemeTest` con los pares de §12 | D1, D6 | `Theme.kt`, `ThemeTest` | 1 | ThemeTest (contrastes), capturas claro, oscuro y alto contraste |
| 3 | `feat/r8-precio` | `PriceTag` (panel) en lugar de `PricePill`; agrupación de empates (función pura del dominio con tests) y regla de zona (A-12); fila segmentada que envuelve en vez de cortar (A-25); selección (A-17); hueco del nativo solo entre grupos | 2 | `Price.kt`, `StationCard.kt`, `PagedList.kt`, `StationsSheetContent.kt` | 4 si no comparten `StationsSheetContent` | tests de dominio ×3 (`--rerun-tasks`), capturas 412 con empates, fuente al 200 % (A-25) |
| 4 | `fix/r8-hoja-mapa` | A-24 (la hoja se ancla a la altura de la vista previa, regla común de §4), anclas recalculadas en la misma composición (la opción B que dejó R1c) y A-27 (puntos del mapa a zoom lejano con tamaño y halo según el nivel, además del color) | 0 | `BottomSheet3Anchors.kt`, `ExploreSheet.kt`, `StationsSheetContent.kt`, `StationMap` (Android e iOS) | 2 | Android e iOS (`.ipa`), giro, simulador de daltonismo; sin efecto en la web |
| 5 | `feat/r8-adaptive` | §8 según el spike: B o C; A-03 | 1, 0 | `AppNavigation.kt`, `ExploreHost.kt`, `App.kt`, `ExploreViewModel` | 3 con cuidado (`ExploreHost`) | atrás en Android, iOS y web; 600/720/840/1440 dp |
| 6 | `feat/r8-ficha` | Panel grande con los dos ámbitos escritos, barra de acciones, cabecera que se retira (A-16), A-18 (`Role.Image`), A-22 (el chip del gráfico pasa a una frase con unidad) | 3, 5 | `StationDetailContent.kt` (733 líneas: se divide), `ExploreScreenContent.kt` | 7 | capturas, NVDA o VoiceOver si es posible |
| 7 | `feat/r8-formas` | Formas de familia (B) y su morph; conmutador del bifuel (E1-B, E5) | 2 | chips de combustible, perfil, `FuelRow` | 6 | `reduce motion` en web, Android con animaciones desactivadas |
| 8 | `feat/r8-glp` | E1 (B): Garaje «Tu ahorro con GLP», ficha y ruta; quitar la pantalla y la entrada del FAB (A-10); tarjeta héroe del coche con el panel y la forma (A-23) | 6, 7 | `features/lpg/ui/*`, `VehicleHeroCard.kt`, `ExpressiveFabMenu.kt` | 9 | tests de VM, capturas con coche bifuel |
| 9 | `feat/r8-ruta` | Ruta con tramos (C), dos paneles a 1440 | 3, 5 | `features/route/ui/*` | 8 | capturas con ruta real y con hueco de GLP |
| 10 | `feat/r8-avisos` | A-08 y la entrada de R4b: un sistema de avisos con altura publicada (banner de almacenamiento y snackbars); A-20 (el aviso de carga cede al popup de «sin ubicación»: orden en Z) | 0 | `App.kt` | 3, 4, 7 | test del cálculo de alturas; capturas forzando el error |
| 11 | `feat/r8-widget` | Widget Glance con el panel (drawables XML) | 2 | `androidApp/…/widget` | todo lo demás | emulador API 24 y 36 |

**Trazabilidad de los 27 hallazgos.**

| Rama | Hallazgos |
|---|---|
| 0 `fix/r8-arreglos-base` | A-01, A-02, A-04, A-05, A-07, A-09, A-11, A-13, A-14, A-15, A-21 |
| 2 `feat/r8-tokens` | A-19 (roles de tipografía en `core/theme`; cada rama posterior quita los `fontWeight` y `.sp` de los ficheros que toca, y detekt vigila lo nuevo) |
| 3 `feat/r8-precio` | A-12, A-17, A-25 |
| 4 `fix/r8-hoja-mapa` | A-24, A-27 |
| 5 `feat/r8-adaptive` | A-03 |
| 6 `feat/r8-ficha` | A-16, A-18, A-22 |
| 8 `feat/r8-glp` | A-10, A-23 |
| 10 `feat/r8-avisos` | A-08, A-20 |
| **Fuera de R8** | A-06 (fallo de CMP 1.12.2; se reevalúa con CMP 1.13, sin rodeo, como decidió R7) y A-26 (el banner de la ficha lo quita R12c, aparcado con los anuncios; R8 no le reserva sitio) |

**Solapes que obligan a ir en serie:**
- `ExploreScreenContent.kt` (0, 6);
- `StationsSheetContent.kt` (3, 4);
- `ExploreHost.kt` y `App.kt` (5, 10);
- `StationDetailContent.kt` (6, 8, y R12c cuando llegue).

---

## 11. Decisiones para el usuario

> **RESPONDIDAS por el usuario el 2026-10-27** (el texto de cada decisión, más abajo, queda como razonamiento):
>
> | Decisión | Respuesta |
> |---|---|
> | **D1** dirección visual | **Intermedia: pastel con degradados** (prototipos `Mix-*` en `docs/designs/prototipos-r8/`). Base crema, acción en lila, familias en melocotón (gasolinas), cielo (gasóleos) y menta (gases), degradados en panel, chips, botones y widget; panel de precio colorido con cifras oscuras (tono 10). **Ninguna paleta está fijada**: la semilla es provisional y los roles salen de HCT por tono, que asegura el contraste (`ThemeTest` con los pares). Pendiente: la pantalla de Ruta en esta dirección. |
> | **D2** GLP | **E1-B integrar, con un asterisco**: se integra en el coche, Explorar, ficha y ruta, pero **marcada como provisional**, por si se quita hasta poder revisarla; hay que construirla **desmontable** (un único punto de entrada y de retirada, sin que el resto dependa de ella). **E4-A** sin calculadora (ya aplicada en R6e). **E5-B** ajuste «Abrir Explorar en GLP» en el editor del coche, apagado por defecto. |
> | **D3** Adaptive de Navigation 3 | **B tras un spike** (`ListDetailSceneStrategy`, dependencia nueva: se confirma tras el spike; la salida es C, estrategia propia). |
> | **D4** motion y glass | **A: las cinco ideas de §9** (fundido del botón con la barra de la ficha, cifras que ruedan, morph de familia, selección que se desplaza en dos paneles y cabecera con desenfoque de Haze). Los degradados forman parte de los tokens de D1. |
> | **D5** orden de las ramas | **A**: el de §10. |
> | **D6** tipografía | **A**: fuente del sistema con cifras tabulares; Barlow Semi Condensed u Overpass se pueden añadir después por roles (comparación en `Tipo.dc.html`). |
> | **D7** texto en la forma | **A**: forma sola y el nombre al lado. **La B (código de la norma dentro) se guarda como alternativa** por si al verlo entero no convence (comparación en `Forma.dc.html`). |
> | **D8** umbral de dos paneles | **B**: unos 720 dp (lo que permita la biblioteca si D3 = B). |
> | **D9** empates | **A**: cabecera de grupo «Empatadas a 1,599 · 9 gasolineras». |
>
> Prototipos (lienzo de Claude): https://claude.ai/artifact/LSKWR5D97cHSbgAxMXhsSR; fuentes en `docs/designs/prototipos-r8/` (ficheros `.dc.html`, necesitan el visor del lienzo).


**D1 · Dirección visual.**
- **A «Tótem».**
  - *Pros*: identidad clara en el objeto que más se mira; colorida y cálida; coste medio; funciona sin mapa.
  - *Contras*: riesgo de «negro con acento» si se extiende; la milésima pequeña resta peso al desempate.
- **B «Etiqueta».**
  - *Pros*: la ruptura más completa; la más barata y la mejor en web y gama baja; sin color de por medio.
  - *Contras*: lejos de lo «colorido y expressive» pedido; la acción principal sin acento de color.
- **C «Tramo».**
  - *Pros*: resuelve el empate de forma estructural; lo mejor en Ruta.
  - *Contras*: la más cara; ajustada a 360 dp; en «Mejor» no ordena.
- **Combinación (recomendada):** la paleta y la tipografía de A, las formas de B solo para la familia y los tramos de C para los empates y la Ruta.
  - *Pros*: cada pieza resuelve un hallazgo concreto, con una sola paleta.
  - *Contras*: tres ideas que coordinar; hay que vigilar que no compitan en la misma pantalla (regla: la ficha lleva el panel, el chip lleva la forma y la Ruta lleva la cinta).
- **Variante «más color»** (añadible a cualquiera de las anteriores, sin coste de dependencias): un contenedor tonal por familia de combustible (círculo, cuadrado, rombo) generado con MaterialKolor, y un degradado vertical en el *widget*. *Pros*: acerca la app a los *widgets* expressive que pidió el usuario. *Contras*: reintroduce color por categoría y puede competir con el panel; no se ha diseñado en detalle.
- *Razón*: es la única opción que rompe con el azul, el verde y la tarjeta y a la vez da el color y el movimiento que pidió el usuario (con la salvedad del aviso de §6: el color está concentrado en un solo objeto). Ataca primero el fallo de fondo (A-12) sin pagar el coste estructural de C en Explorar.
- *Bloquea*: las ramas 2, 3, 6, 7, 9 y 11.

**D2 · GLP (E1, E4, E5).**
- **E1:**
  - A, mantener la pantalla. *Pros*: sin rediseño. *Contras*: veredicto constante.
  - **B, integrar (recomendada).** *Pros*: la información donde se decide; el morph tiene un uso diario. *Contras*: más piezas.
  - C, panel reconvertido. *Pros*: un sitio único. *Contras*: duplica Explorar.
- **E4:**
  - **A, sin calculadora (recomendada).** *Pros*: no se promete lo que no hay. *Contras*: quien piensa convertir se queda sin ayuda.
  - B, calculadora en R8. *Pros*: útil a una minoría. *Contras*: datos de prensa y coste medio.
- **E5:**
  - A, no tocar. *Pros*: sin sorpresas. *Contras*: el bifuel ve primero la gasolina.
  - **B, ofrecerlo en el editor (recomendada).** *Pros*: explícito. *Contras*: un ajuste más.
  - C, forzarlo. *Contras*: quita el control al usuario.
- *Razón*:
  - E1-B porque el veredicto de la pantalla apenas cambia y las decisiones reales (dónde, cuánto, si llego) se toman en Explorar, la ficha y la ruta (R6a §5).
  - E4-A porque quien convierte es minoría y los datos son de prensa.
  - E5-B porque es explícito y reversible.
- *Bloquea*: la rama 8.

**D3 · Adaptive de Navigation 3.**
- A, mantener `TwoPanes`. *Pros*: sin riesgo. *Contras*: la ficha fuera de la pila.
- **B, `ListDetailSceneStrategy` `[NUEVA]` tras un spike (recomendada).** *Pros*: el patrón mantenido, con el atrás correcto. *Contras*: dependencia nueva y compatibilidad sin probar.
- C, estrategia propia. *Pros*: sin dependencia y umbral a medida. *Contras*: código propio.
- *Razón*: el problema de fondo (la ficha fuera de la pila de «atrás») se arregla igual con B que con C, y B es el camino mantenido. El spike limita el riesgo a medio día y deja C como salida (§8).
- *Bloquea*: las ramas 1 y 5. Si B, **confirmar la dependencia**.

**D4 · Ideas de motion y glass que entran.**
- **A, las 5 de §9 (recomendada).** *Pros*: todas resuelven un hallazgo o comunican un cambio. *Contras*: unos 5 días.
- B, solo 1, 4 y 5. *Pros*: lo mínimo, sin experimentales. *Contras*: se pierden las cifras y el morph, que son la identidad.
- C, las 5 más el «bloom» AGSL. *Pros*: más vistoso en Android 13+. *Contras*: `expect/actual` y un coste no medido para casi nada.
- *Razón*: ninguna de las cinco necesita dependencias nuevas ni shaders, todas tienen reserva en gama baja, y la primera arregla un P0 (A-01) y un P2 (A-16).
- *Bloquea*: las ramas 3, 6 y 7.

**D5 · Orden de las ramas.**
- **A, el de §10 (recomendada):** arreglos, tokens, precio, hoja, adaptive, ficha, formas, GLP, ruta, avisos y widget. *Pros*: lo que más falla va primero y los solapes en serie. *Contras*: el GLP llega tarde.
- B, GLP antes que la ficha. *Pros*: cierra E1 pronto. *Contras*: rehace la ficha dos veces.
- C, adaptive primero. *Pros*: la estructura antes que la piel. *Contras*: se retrasa la parte visible y depende del spike.
- *Razón*: la rama 0 no espera a ninguna decisión y quita el único P0. El precio es el fallo más visible (A-12). Los ficheros que solapan van en serie (§10), y así nada se rehace dos veces.
- *Bloquea*: el plan de R8.

**D6 · Tipografía propia.**
- **A, ninguna: sistema con `tnum` (recomendada para empezar).** *Pros*: sin recursos nuevos ni licencias; sin coste de descarga en web. *Contras*: menos carácter en las cifras; que `tnum` funcione en wasm es `[SUPUESTO]`.
- B, Barlow Semi Condensed solo para cifras `[NUEVA]`, OFL. *Pros*: cifras de señalética y más estrechas (caben mejor a 412). *Contras*: unos cientos de KB más en la web `[SUPUESTO]` y comprobar `tnum` en el fichero.
- C, Overpass `[NUEVA]`, OFL/LGPL. *Pros*: Highway Gothic. *Contras*: es la señalética de EE. UU., no la española.
- *Razón*: la identidad de A está en el panel y en las cifras tabulares, no en la familia tipográfica. Una fuente se puede añadir después por roles sin rehacer nada, y así no se paga ahora el peso en la web ni la comprobación de `tnum`.
- *Bloquea*: la rama 2 (se puede añadir después sin rehacer: va por roles).

**D7 · Texto dentro de la forma de familia.**
- **A, forma sola y el nombre en texto al lado (recomendada).** *Pros*: cabe; sin choque de idioma. *Contras*: se pierde el «E5» de la etiqueta real.
- B, el código de la norma (E5, B7, LPG). *Pros*: fiel al boquerel. *Contras*: «LPG» al lado de «GLP» confunde, y R9 (inglés) lo cruza.
- C, el código en español (GLP, GNC). *Pros*: legible. *Contras*: no es la etiqueta real.
- *Razón*: la forma ya dice la familia; el código añade un idioma ajeno (LPG frente a GLP) y no cabe a 412 dp.
- *Bloquea*: la rama 7.

**D8 · Umbral de dos paneles (A-03).**
- A, 840 dp, como hoy, con ancho máximo en la lista. *Pros*: el estándar de M3. *Contras*: a 820 px la ficha va a pantalla completa.
- **B, ~720 dp (recomendada si D3 = C; si D3 = B, lo que permita la biblioteca).** *Pros*: tabletas verticales y navegador a media pantalla con dos paneles. *Contras*: lista estrecha (unos 320 dp).
- C, 600 dp. *Pros*: más dos paneles. *Contras*: los dos paneles quedan apretados.
- *Razón*: A-03 muestra que a 820 px la ficha a pantalla completa se estira (filas de 790 px). Con 720 dp, la tableta vertical y el navegador a media pantalla pasan a dos paneles, y la lista sigue siendo legible.
- *Bloquea*: la rama 5.

**D9 · Empates en la lista.**
- **A, cabecera de grupo, «Empatadas a 1,599: 9 gasolineras», ordenadas dentro por distancia y plegables (recomendada).** *Pros*: dice la verdad del dato y resuelve A-12. *Contras*: una cabecera más en la lista.
- B, sin grupos, con la diferencia en milésimas («+0,020») en cada fila. *Pros*: sin cambios de estructura. *Contras*: nueve filas iguales siguen siendo nueve.
- C, tramos de C con cinta. *Pros*: lo más claro. *Contras*: el coste y los 360 dp.
- *Razón*: resuelve A-12 con el dato tal como es (nueve estaciones iguales son un grupo), sin el coste de la cinta, y deja un sitio limpio, entre grupos, para el hueco del nativo.
- *Bloquea*: la rama 3. Solo aplica a «Barata» y «Cerca»; en «Mejor» no se agrupa.

---

## 12. Anexo

### 12.1 Tokens por dirección, listos para `Theme.kt`

Para cada token: «semilla» va como `SEED`; «sustitución» va con `.copy()` tras `DynamicMaterialExpressiveTheme`; los campos nuevos van en `PriceColors` o en un `RoadColors`. **Objetivo** = valor que se comprueba en `ThemeTest`, no un hex impuesto a MaterialKolor.

| Dirección | Token | Claro | Oscuro | Tipo | Pares que comprueba `ThemeTest` |
|---|---|---|---|---|---|
| A | `SEED` | `#FFB238` | (igual) | semilla, `TonalSpot` | primario y blanco ≥4,5 (objetivo 6,85) |
| A | `primary` | `#7A5300` | `#F5BD5C` | objetivo de MaterialKolor | `onPrimary` ≥4,5 (6,85 / 8,05) |
| A | superficie | `#F5F6F7` | `#121316` | sustitución (`neutralSurfaces`) | tinta ≥4,5 (15,79 / 14,90) |
| A | `PriceColors.panel` | `#16181C` | `#24272C` | sustitución (campo nuevo) | `onPanel` ≥4,5 (9,88 / 8,33) |
| A | `PriceColors.panelOutline` | — | `#6B7079` | sustitución | sobre la superficie ≥3 (3,73) |
| A | `PriceColors.onPanel` | `#FFB238` | `#FFB238` | sustitución | — |
| A | `PriceColors.panelCheap` | `#7BE0A0` | `#7BE0A0` | sustitución | sobre el panel ≥4,5 (11,01 / 9,28) |
| A | `PriceColors.onPanelVariant` | `#C4C7CC` | `#9AA0A6` | sustitución | sobre el panel ≥4,5 (10,49 / 5,67) |
| A | `PriceTypography.milesima` | 0,6 em, `Superscript` `[SUPUESTO: ajustar en pantalla]` | (igual) | token de tipografía | — |
| B | `SEED` + estilo | cualquier gris, `PaletteStyle.Monochrome` | (igual) | semilla | — |
| B | superficie (papel) | `#F8F9FA` | `#141518` | sustitución | tinta ≥4,5 (16,71 / 15,59) |
| B | `primary` (tinta) | `#17191C` | `#ECEDEF` | sustitución | negativo ≥4,5 (16,71 / 15,59) |
| B | `onSurfaceVariant` | `#4A4F55` | `#B4B8BD` | sustitución | ≥4,5 (7,84 / 9,16) |
| B | `outline` | `#5E636A` | `#8B9097` | sustitución | ≥3 (5,74 / 5,68) |
| B | `error` | `#B3261E` | `#F2B8B5` | generado | ≥4,5 (6,20 / 10,69) |
| C | `SEED` | `#1E50A2` | (igual) | semilla, `TonalSpot` | blanco sobre primario ≥4,5 (7,71) |
| C | superficie | `#EEEFEC` | `#18191B` | sustitución | tinta ≥4,5 (14,61 / 13,80) |
| C | `RoadColors.asphalt` | `#2B2D30` | `#26282B` | campo nuevo | `marking` ≥4,5 (12,30 / 13,17) |
| C | `RoadColors.marking` | `#F2F2EE` | `#F2F2EE` | campo nuevo | sobre la superficie oscura ≥3 (15,67) |
| C | `RoadColors.accentOnAsphalt` | `#8FB0FF` | `#8FB0FF` | campo nuevo | sobre el asfalto ≥4,5 (6,46 / 6,91); **no** `#1E50A2` (1,79) |

**Alto contraste:**
- A: el panel ya pasa (se mantiene), se quita el halo y la cabecera y la hoja pasan a sólidas.
- B: ya es sólida.
- C: la cinta pasa a `onSurface` sólida.

En las tres, `Contrast.High` sigue aplicándose a los roles generados, y `ThemeTest` comprueba también los pares sustituidos con `highContrast = true`.

**Combinación recomendada:** las filas de A, más una forma de familia dibujada con `onSurface` y `outline`, más la cabecera de grupo de empate con `surfaceContainerHigh`.

### 12.2 `[NUEVA]` por dirección

| Dirección | Obligatorias | Opcionales |
|---|---|---|
| A «Tótem» | ninguna | Barlow Semi Condensed (fuente, OFL 1.1) |
| B «Etiqueta» | ninguna | ninguna |
| C «Tramo» | ninguna | Overpass (fuente, OFL 1.1 / LGPL 2.1) |
| Cualquiera (D3 = B) | `org.jetbrains.compose.material3.adaptive:adaptive-navigation3:1.3.0` | — |
| Descartadas (§9) | — | `haze-glass`, `haze-glass-material3`, `io.github.kyant0:backdrop`, Compottie, `graphics-shapes` declarado directamente |

### 12.3 `[SUPUESTO]` que más pesan

1. Que `MaterialShapes`, `toShape` y `Morph` compilen y se vean igual en Android, iOS y wasm con CMP 1.12.2. Las fuentes están en la caché; no se ha compilado.
2. Que `fontFeatureSettings = "tnum"` funcione en wasm e iOS con la fuente por defecto.
3. Que `adaptive-navigation3` 1.3.0 funcione con CMP 1.12.2 y `material3` 1.12.0-alpha03 (exige un spike).
4. Los valores en milisegundos del `MotionScheme`. Las duraciones de este documento son aproximadas.
5. El rendimiento de todo en API 24–30 y en el navegador de un móvil: **no medido**.
6. El aspecto de las apps de referencia: solo se leyeron sus fichas.
7. Que los tótems españoles usen cifras LED ámbar o milésima pequeña.
8. El bioetanol en el círculo y el AdBlue, el metanol y el amoníaco sin forma (la EN 16942 no se ha leído).
