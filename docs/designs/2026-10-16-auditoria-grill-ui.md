# Auditoría UI + decisiones (grill) — GasolinerasKMP

**Fecha:** 2026-10-16
**Base:** rama `monolith-cottontail` @ 3c843fc (modelo Google Maps)
**Método:** lectura de código (no verificado en dispositivo: el emulador tenía una build del 13/10 con otra firma).
**Referencias:** GasofApp (coste de depósito por fila, logos, popup con todos los combustibles), GasBuddy (precio en pin, lista por precio), Google Maps (un combustible en el pin, aviso de precio antiguo, sheet que se ajusta a la tarjeta).

---

## 1. Fallos detectados

| Prio | Antes | Después | Por qué |
|---|---|---|---|
| P0 | `onVerFicha` / `onGasolineraClick` abren la ficha en el sheet **y** navegan a `detalle/{id}` (`GasolinerasScreen.kt:373-401`, `App.kt` `abrirFicha`). En `DosPaneles`, ficha duplicada izquierda/derecha | La ficha vive solo en el sheet (móvil). `DetalleScreen` se queda para tablet y deeplink | Doble apertura, doble mapa nativo, atrás incoherente |
| P0 | FAB compuesto antes que el sheet y a 16 dp del borde: queda tapado por el peek (110 dp). Scrim por debajo del sheet | FAB por encima del sheet, siguiendo su offset (`offset { }` leyendo `requireOffset()`) | Herramientas inaccesibles |
| P0 | Sin `navigationBarsPadding` en sheet/FAB/snackbar con edge-to-edge | Insets de navegación en peek, FAB y snackbar | Peek bajo la barra de 3 botones |
| P0 | Cabecera del sheet: título + 3 chips de orden + filtros en una `Row` | Un único chip de orden desplegable ("Barata ▾"); filtros solo en el buscador | Título aplastado a 360 dp |
| P1 | Tocar pin no sube el sheet; tarjeta+botones (~140 dp) recortados en peek | Sheet sube al alto de la tarjeta seleccionada | Selección ilegible |
| P1 | `claveEncuadre = filtros…` (incluye `busqueda`, `orden`, `vehiculo`) | Encuadre automático solo al abrir; luego píldora "Buscar en esta zona" | El mapa salta con cada letra |
| P1 | Encuadre de selección con `zoomToBoundingBox(box, true, 0, …)` ignorando `contentPadding` | Usar alto real de cabecera + sheet visible | Estación tapada |
| P1 | Sin botón de mi ubicación (`Iconos.MyLocation` sin uso) | FAB pequeño de recentrar sobre el sheet | Básico en un mapa |
| P1 | En la mitad (HALF) el contenido mide `altoTotal`: el final de la lista queda fuera de pantalla | Alto del contenido = alto visible, o padding inferior dinámico | Últimos ítems inalcanzables |
| P2 | `minutoActual` en `remember` sin tick | Tick por minuto a nivel de pantalla | Apertura desfasada |
| P2 | `MotionScheme.expressive()` global (`Tema.kt`) | `standard()` global; expressive local en FAB menú, vacíos y éxito | Rebote en todo, contradice la spec |
| P2 | FAB hecho a mano con `tween` + delays | `FloatingActionButtonMenu` + `ToggleFloatingActionButton` | Forma, semántica e interrupción gratis |
| P2 | GLP inalcanzable desde el FAB; `DestinoNav` RUTA/COCHE/FAVORITAS sin barra | GLP en el menú; limpiar destinos muertos | Navegación incoherente |
| P2 | Chip arcoíris de provincia en cada tarjeta | Fuera (solo en búsquedas "Toda España") | Ruido |
| P2 | Error muestra la excepción cruda `(${state.error})` | Texto humano + Reintentar | — |

## 2. Decisiones

1. **Ficha:** dentro del sheet. Pin/tarjeta → sheet a HALF con la ficha; atrás → lista.
2. **Herramientas:** se arregla y se prueba el **FAB menú** (encima del sheet, con GLP, `FloatingActionButtonMenu`). El sheet y los insets se diseñan con un `bottomInset` parametrizable para poder pasar luego a **barra inferior** (Explorar · Ruta · Mi coche · Favoritas) sin rehacer el sheet.
3. **Mapa:** nunca salta solo. Encuadre inicial; tras mover el mapa, píldora "Buscar en esta zona".
4. **Arranque:** sheet en **HALF** con la lista de las más baratas cerca.
5. **Tarjeta** (primera versión, a revisar al verla):
   - Izquierda: logo de marca, nombre, `0,8 km · ● Cierra 22:00` (apertura viva).
   - Derecha: píldora `1,389 €/L` grande + `Llenar 52 €` pequeño debajo (litros del coche; sin coche, se omite).
   - Ahorro vs media provincial como texto verde solo si ≥ 0,03 €/L (no chip).
   - Sin chip de provincia.
6. **Buscador:** lugares + gasolineras. Geocoding **nativo** (`android.location.Geocoder` / `CLGeocoder`, expect/actual): un lugar mueve el mapa; un texto de marca filtra. Sugerencias desplegables.
7. **Movimiento:** `MotionScheme.standard()` global; expressive solo en FAB menú, estados vacíos y éxito de repostaje.
8. **Pines:** píldora coloreada por nivel de precio con **logo pequeño** de la marca; puntos de color a zoom lejano; la seleccionada crece y se eleva.
9. **Logos:** ~15 marcas como `ImageVector` propios simplificados con color corporativo; fallback monograma con color hash.

## 3. Orden propuesto

1. P0 (ficha única, FAB sobre sheet, insets, cabecera del sheet).
2. P1 (sheet a la tarjeta, mapa sin saltos + "Buscar en esta zona", recentrar, alto de lista).
3. Tema `standard()` + `FloatingActionButtonMenu`.
4. Tarjeta nueva + logos + pines con logo.
5. Buscador con geocoding nativo.
6. Verificar en emulador: 360 dp, fuente 200 %, oscuro, 3 botones, sin ubicación, lista vacía.

## 4. Verificación fase 1 (emulador Pixel_9a, 2026-10-16)

Build `5ac03f9` instalada limpia (se desinstaló la del 13/10). Consentimiento de anuncios rechazado.

| # | Comprobación | Resultado |
|---|---|---|
| 1 | Arranque | OK: sheet en HALF con la lista; FAB y recentrar sobre el borde del sheet |
| 2 | Tocar tarjeta | OK: ficha en el sheet, sin pantalla nueva. Atrás → tarjeta → lista |
| 3 | Tocar pin | OK: el peek crece hasta la tarjeta completa (Ver ficha / Cómo llegar / ×) |
| 4 | FAB | OK: scrim sobre sheet y cabecera, + → ×, 5 acciones con GLP |
| 5 | EXPANDED | OK: sheet bajo los chips (barra de estado contada), FAB oculto |
| 6 | Buscar texto / cambiar combustible | OK: el mapa no se mueve |
| 7 | Arrastrar mapa | OK: pill "Buscar en esta zona" → "198 gasolineras en esta zona" |
| 8 | Recentrar | OK: vuelve a "cerca", centra al usuario en el hueco, quita la pill |
| 9-11 | 3 botones + 360 dp + fuente 200 % + oscuro | OK tras arreglos (peek medido, "Desde X €/L") |

`setMapCenterOffset`: el signo `(sup - inf) / 2` es correcto (verificado en fuentes y a ojo). El salto del peek al cambiar de alto no se aprecia.

Arreglado durante la verificación (`5ac03f9`):
- "Más barata" mostraba el percentil 25, no el mínimo.
- El peek fijo no cabía con fuente grande.
- La búsqueda por texto decía "cerca".
- La estación quedaba detrás del FAB.
- La pill tapaba la atribución.

Pendiente:
- Sin aviso cuando ningún resultado queda a la vista (p. ej. "repsol" + E10 → 2 en España, fuera del mapa). Decisión de producto: chip "Ver resultados" que reencuadre bajo demanda.
- iOS: recentrar y "Buscar en esta zona" sin implementar en su mapa.
- Accesibilidad: TalkBack recorre lo que hay detrás del scrim; sin acciones semánticas para expandir el sheet.

## 5. Verificación fase 2 (emulador Pixel_9a, 2026-10-16)

| # | Comprobación | Resultado |
|---|---|---|
| 1 | Lista en HALF | OK: unas 3,5 tarjetas (antes 2,5). Logo, precio grande, "Llenar 83 €", "4,9 km · ● 24 h" y ahorro en verde |
| 2 | Marcas sin logo | OK: monograma (SU, PL…) |
| 4 | Zoom ≥ 12 | OK: píldoras con logo y sin solapes; las baratas tienen prioridad |
| 5 | Tocar píldora | OK: selecciona, enseña la tarjeta y encuadra al usuario y la estación; no sale la pill de zona |
| 6 | Seleccionada | OK: más grande y con sombra |
| 3, 7, 8 | Fuente al 200 %, oscuro, Favoritas/Ruta | No verificado en esta pasada |

Pulido durante la verificación:
- Las píldoras usan colores de contenedor; antes salían en marrón y oliva.
- Los chips de combustible tienen fondo opaco sobre el mapa.
- Velo bajo la barra de estado.

Logos: aproximaciones propias. Los más flojos son ALCAMPO, REPSOL a 16 px y CEPSA, que recuerda a Pepsi. Si no convencen, sustituirlos por los SVG oficiales en `LogosMarca.kt`.

## 6. Verificación fase 3 (emulador Pixel_9a, 2026-10-17)

| # | Comprobación | Resultado |
|---|---|---|
| 1 | Tema claro | OK: superficies casi blancas sin tinte, acento azul; buscador, pill y recentrar en vidrio. Contraste ≥ 4,5:1 comprobado por test (claro, oscuro y vidrio sobre el peor fondo) |
| 3 | Chip "Diésel A" | OK: de píldora a cuadrado redondeado con rebote leve, relleno azul y check; el anterior vuelve a píldora |
| 5 | Tarjeta | OK: "1,659 €/L" en una línea; unas 4,5 tarjetas en HALF; el ahorro "−0,12 €" en la fila de distancia |
| 6-7 | Buscar "toledo" | OK: panel con lugares (Photon) primero y gasolineras después; al elegir Toledo, el mapa va allí y la lista dice "24 gasolineras en esta zona", sin pill de zona |
| 2, 4, 8, 9 | Oscuro, sin animaciones, buscar con el teclado, atrás con el panel | No verificado en esta pasada |

Arreglado durante la verificación:
- El chip seleccionado quedaba cortado o fuera de la fila: ahora se trae a la vista y se sigue mientras crece.
- Las sugerencias ponían los lugares al final: ahora van primero.
- El panel de sugerencias dejaba ver demasiado el mapa: ahora usa una opacidad de 0,96.
- El zoom al elegir un lugar era 13,5 y se veían pocas estaciones: ahora es 12,5.

Ruido del entorno (no es de la app): el validador de anuncios nativos de AdMob en modo prueba aparece a veces sobre la cabecera.

## 7. Pulido: morphing, auditoría de pantallas y logos oficiales (2026-10-17)

Verificación pendiente de la fase 3: OK en tema oscuro, sin animaciones, buscar con el teclado (encuadra resultados; sin resultados muestra snackbar y vibra con error) y atrás (primero cierra el teclado, luego el panel).

Morphs (criterio compose-ui-feel §4):

| Antes | Después | Por qué |
|---|---|---|
| Buscador y panel eran dos piezas | El buscador se convierte en el panel (forma y alto con spring expressive; contenido con effects a mitad) | Mismo objeto cambiando de rol |
| Tarjeta → ficha con fundido | Container transform: tarjeta → cabecera de la ficha (logo y precio compartidos) | Continuidad espacial |
| "Buscar en esta zona" desaparecía al pulsarla | Se compacta en un LoadingIndicator (reglas de 300/500 ms) | Patrón de botón asíncrono |
| Recentrar no mostraba que esperaba al GPS | Icono → LoadingIndicator en el mismo botón | Feedback de estado |
| Favorita: solo cambiaba el icono | Círculo → cuadrado, relleno y háptica ToggleOn/Off | Toggle con feedback |
| Asa del sheet fija | Se ensancha y oscurece al arrastrar | Indica qué se manipula |
| La píldora seleccionada saltaba a 1,2× | Crece con overshoot de 220 ms y la anterior vuelve | Nada aparece de golpe |
| Menú FAB | Ya era el de M3 (stagger, + → ×, vuelve en orden inverso); verificado a 10× | — |

Auditoría de pantallas, aplicada:
- Ficha: X en lugar de "Volver a la lista", cabecera con logo y dirección limpia, todos los precios antes que la gráfica, mejor día automático y horario solo si no es 24 h.
- Ruta: chips con morph, "Tu ubicación" visible y estado vacío con icono.
- Favoritas: estado vacío con un botón para ir a Explorar.
- GLP: texto del botón más claro.
- Mi coche: sin cambios (correcta).

Logos: 17 de 22 oficiales (13 de Wikimedia Commons, 4 de las webs de las marcas), recortados al símbolo, con créditos en Ajustes. Siguen con la aproximación BP y Carrefour (sus webs bloquean bots), Campsa (el dominio no resuelve), Esclatoil (sin logo en su web) y Valcarce (dominio aparcado).

Pendiente:
- ~~Al abrir el menú FAB, el sheet baja y con él el FAB, justo bajo el dedo.~~ Resuelto: el sheet ya no se mueve y el menú crece hasta la barra de estado (con scroll interno en pantallas muy bajas).
- Probar con TalkBack.
- iOS no se ha compilado.
