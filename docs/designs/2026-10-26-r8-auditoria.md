# R8 · Fase 0 · Auditoría de la UI actual

**Fecha:** 2026-10-26. **Base:** `master` `68e96ef` (R1–R7 integrados). **Rama:** `docs/r8-auditoria-direccion`. Solo se han tocado documentos y capturas; ningún código de producción.
**Formato:** el de `compose-ui-feel/references/auditoria-y-accesibilidad.md` (cinco dimensiones de 0 a 4, total sobre 20; hallazgos P0–P3 con ubicación y arreglo, máximo tres P3 por pantalla).

## 0. Cómo se ha medido (y qué no)

| Fuente | Qué es | Qué cubre |
|---|---|---|
| **Web** | Distribución de producción ya compilada (`shared/build/dist/wasmJs/productionExecutable` del worktree `refactor-arquitectura`, generada el 2026-10-26 15:20; **no se recompiló**). `git diff master HEAD -- shared androidApp` vacío y el único commit posterior en `shared`/`androidApp` es `3f24b44` (`_headers`), así que el código es el de `master`. Servida con `tools/serve-web.py` en `127.0.0.1:8770`; Chromium 1217 de Playwright, **412 × 900, 820 × 1180 y 1440 × 900 px, claro y oscuro**, con la ubicación concedida (Madrid, 40,4168 −3,7038) y, aparte, denegada. | Todo lo que sale en las capturas `capturas-r8/*_<ancho>-<tema>.jpg` y su árbol de accesibilidad (volcado con `ariaSnapshot`, citado abajo). |
| **Android** | APK debug de 2026-10-26 14:49 (anterior a los commits web de OPFS, que no afectan a Android) en el emulador `Pixel_9a` (API 36), ubicación Madrid simulada. | Ver §0.1. |
| **Comportamiento** | Guion de Playwright propio (`capturas-r8/scripts/behaviors.mjs` y `behaviors2.mjs`, resultados en §4). Los guiones (`lib.mjs`, `capture.mjs`, `adbx.py`) se guardan junto a las capturas para repetirlas; tienen rutas de esta máquina y usan el Playwright de la caché de `npx` y el Chromium 1217 ya instalado (no son código del proyecto). | FAB sobre «Favorita», Escape con foco en el buscador, «atrás» desde Editar coche. |
| **Árbol de accesibilidad** | Volcados `ariaSnapshot` de cada captura web en `capturas-r8/aria/<flujo>_<ancho>-<tema>.txt` (los números de línea que se citan son de esos ficheros). | A-04, A-05, A-12, A-18. |
| **Código** | Lectura de los ficheros citados (`archivo:línea`). | Todo lo de **rendimiento**: **no se ha medido nada** (ni fotogramas, ni memoria, ni tiempos en gama baja o en wasm). Las puntuaciones de rendimiento son de lectura de código y se dicen como tales. |
| **Capturas de R1** | `docs/verificacion/capturas/` (Android, móvil y tableta, 2026-10-22) para la hoja del mapa a media altura, que en la web no existe. | Observaciones 1–4 y 8 de `docs/verificacion/2026-10-22-android.md`. |

**Honestidad:** la web no tiene mapa (R5-D2), así que la composición real de Explorar —mapa, hoja de tres anclas, FAB sobre la hoja, ficha dentro de la hoja— solo se ve en Android; ver §0.1. Con el TalkBack, Safari real y lectores de pantalla no se ha probado nada (igual que en R7).

### 0.1 Android en esta pasada

Emulador `Pixel_9a` (1080 × 2424, API 36, Windows), APK debug de `androidApp/build/outputs/apk/debug` (14:49), ubicación Madrid (`adb emu geo fix`), IDs de anuncios de prueba. Capturas `a01`–`a14` (`*_pixel9a-claro|oscuro`, algunas con fuente al 130 %). Se capturaron: Explorar con mapa y hoja a media altura y baja, ficha en la hoja (media y expandida, claro y oscuro, fuente 130 %), menú de herramientas, tras «atrás» desde la ficha, Garaje y Ruta. **No se capturaron** en Android: Favoritas con datos, Repostajes, editor, GLP ni Ajustes (misma pantalla que en la web, ya cubierta), TalkBack, alto contraste, tableta (R1: `docs/verificacion/capturas/19–26`), rendimiento ni hápticos. El *native ad validator* de AdMob (ventana blanca arriba en las capturas) es ruido del modo prueba, no de la app.

Lo que el mapa de Android enseña y la web no:
- **El mapa es lo mejor de la app hoy**: pines en forma de píldora con el logo de la marca y el precio, coloreados por nivel de precio (`a04`, `a11`), y puntos a zoom lejano (`a01`). Es el material de partida de cualquier dirección visual.
- **La hoja a media altura deja un hueco en blanco tras «atrás» desde la ficha** (la tarjeta de vista previa arriba y ~50 % de la hoja vacío): `a07`. Es la observación 1 de R1, **reproducida en esta pasada** (A-24).
- **El banner de AdMob sigue dentro de la ficha**, justo encima de la barra de acciones (`a06`: «Anuncio / AdMob Adaptive Banner / OPEN» a ~20 dp de «Cómo llegar»): es el patrón que la política desaconseja y que D3=B decidió quitar en R12c, aún no hecho (A-26).
- Con la hoja expandida con la ficha, el FAB se oculta y **«Favorita» se ve** (`a05`/`a06`). Con la hoja **a media altura** la ficha (`a04`) no enseña la barra de acciones, así que **no se ha comprobado en Android si el FAB tapa «Favorita» a media altura**; lo medido es de la web sin mapa (ficha a pantalla completa).
- Fuente al 130 %: la ficha en la hoja y la tarjeta de vista previa aguantan, pero «Ahorras 4,99 €» se trunca a «Ahor…» y la dirección a «Camino Pozo del Tio R…» (`a13`, `a14`).

## 1. Resumen

- **Nada se rompe del todo**: la app arranca, lista, filtra, abre ficha, edita coches y planifica rutas en las tres anchuras y en los dos temas, sin errores en consola salvo el aviso de `wasmExports.memory` (conocido de Kotlin/Wasm).
- **Un hallazgo P0**: a 412 px y a 820 px el FAB «+» de herramientas **tapa «Favorita»**, la tercera acción de la barra de la ficha. En dos paneles (1440 px) no ocurre porque el FAB queda en el panel de la lista.
- **Lo más repetido (P1)**: el título de las pantallas de herramienta no es `heading` (un solo componente, `ToolScreen.kt:33`), los deslizadores no exponen rol `slider`, la lista y los cuadros de Garaje, Favoritas y Ruta **no tienen ancho máximo** en pantalla ancha, y a 820 px la ficha va a pantalla completa estirada (el umbral de dos paneles es 840 dp).
- **En Android (con mapa)** se reproduce el hueco en blanco de la hoja a media altura tras «atrás» (A-24) y el banner de prueba sigue encima de la barra de la ficha (A-26); el mapa con pines-píldora con logo es lo más cuidado de la app.
- **Recuento**: 27 hallazgos: **1 P0** (A-01), **11 P1** (A-02 a A-11 y A-24), **12 P2** (A-12 a A-20, A-25 a A-27) y **3 P3** (A-21 a A-23).
- **Lo que no es un fallo pero pesa en el rediseño**: el aspecto es el de una app de combustible cualquiera (azul petróleo, píldoras verdes, tarjetas M3 redondeadas con superficies casi blancas); los precios de las nueve primeras estaciones son idénticos (1,599 €/L) y la píldora verde con flecha no ordena nada; la pantalla del GLP, para un coche sin GLP, es una tarjeta sola sobre una pantalla vacía.

### 1.1 Puntuaciones (0–4; total /20)

| Pantalla | Accesibilidad | Rendimiento* | Tema | Plataforma | Adaptabilidad | **Total** |
|---|:-:|:-:|:-:|:-:|:-:|:-:|
| Explorar (lista, filtros, popup y chip de «sin ubicación») | 3 | 3 | 3 | 3 | 2 | **14** |
| Ficha de estación | 2 | 3 | 3 | 2 | 2 | **12** |
| Favoritas y alertas (solo estado vacío; con datos: capturas de R1) | 3 | 3 | 3 | 3 | 2 | **14** |
| Garaje («Mi coche») | 2 | 3 | 2 | 3 | 2 | **12** |
| Editor de coche | 1 | 3 | 3 | 2 | 3 | **12** |
| Repostajes (vacío) | 2 | 3 | 2 | 3 | 2 | **12** |
| Ruta | 2 | 3 | 3 | 3 | 2 | **13** |
| GLP («¿GLP o gasolina?», coche sin GLP) | 2 | 4 | 2 | 3 | 2 | **13** |
| Ajustes (hoja) | 3 | 4 | 3 | 3 | 3 | **16** |

\* *Rendimiento: lectura de código, sin medir.* Criterio: 4 = sin trabajo evidente en la composición; 3 = listas perezosas y estado bien acotado, con cosas por medir; la web descarga ~12 MB de precios sin ubicación (`Descargando precios de toda España…`) y no se ha medido el tiempo en un móvil de gama baja.

**Justificación breve de los suspensos:** Editor (1 en accesibilidad: dos deslizadores sin rol ni nombre de control, A-05), Ficha (2: FAB sobre la acción principal en web, resumen del gráfico y de las barras de «mejor día» ausente del árbol web, cabecera de Explorar sobre la ficha), Garaje, Repostajes, Ruta y GLP (2: título sin `heading`, A-04; Garaje: el nombre «Mi coche» sale tres veces con significados distintos).

## 2. Hallazgos

Los identificadores `A-nn` los usan los demás documentos de R8. «Evidencia» = captura (`capturas-r8/…`), árbol de accesibilidad (`aria`), comportamiento o código.

### P0 — bloquea una acción principal

| ID | Hallazgo | Ubicación | Evidencia | Arreglo propuesto |
|---|---|---|---|---|
| A-01 | **El FAB «+» tapa «Favorita»** en la barra de acciones de la ficha a 412 y a 820 px (la barra reserva sitio para tres botones —«Cómo llegar», «Compartir», «Favorita»— y el FAB flota encima del tercero). R7 ya lo anotó a 412; a 820 también ocurre porque el umbral de dos paneles es 840 dp. | `ExploreScreenContent.kt:530` (`ExpressiveFabMenu`) sobre `StationDetailContent.kt:621` (`ActionBar`); `App.kt:52` (`TWO_PANE_WIDTH = 840.dp`) | `04-ficha_412-claro`, `04-ficha_412-oscuro`, `04-ficha_820-claro`; números en §4 | Con una ficha abierta el FAB se oculta o se funde con la barra (una sola barra de acciones con el menú de herramientas dentro), o la barra reserva el hueco del FAB. Recomendado: ocultar el FAB mientras la ficha está abierta (la ficha ya tiene «cerrar»), y probar que 360 dp también cabe. La idea 1 de §9 de `2026-10-26-r8-direccion-visual.md` lo completa fundiendo el menú de herramientas con la barra; ese es el arreglo final, este es el mínimo para la rama `fix/r8-arreglos-base`. |

### P1 — rompe un flujo o la accesibilidad, o falla en una anchura soportada

| ID | Hallazgo | Ubicación | Evidencia | Arreglo |
|---|---|---|---|---|
| A-02 | **Sin ancho máximo** en Garaje, Favoritas, Ruta, GLP, Ajustes y Repostajes en pantalla ancha: a 1440 px las tarjetas miden 1400 px y los botones «Registrar primer repostaje» y «Explorar gasolineras» se estiran. Es la observación 3 de la verificación de Android (tableta). | `ToolScreen.kt:30` (todas pasan por él) | `07-garaje_1440-claro`, `13-favoritas-vacio_1440-claro`, `11-ruta_1440-claro` | Un contenedor `widthIn(max = 640.dp)` centrado en `ToolScreen` (un solo cambio) o panel lateral en 1440. |
| A-03 | **A 820 px la lista y la ficha son de pantalla completa y se estiran** (filas de 790 px con el precio a 700 px del nombre; la ficha, igual). Dos paneles empieza en 840 dp (o 600 dp en horizontal). | `App.kt:52-53,87-88` | `01-explorar-lista_820-claro`, `04-ficha_820-claro` | Bajar el umbral a ~720 dp o limitar el ancho de la lista (`widthIn(max)`). Ver la decisión de Adaptive de Navigation 3 en el documento de dirección. |
| A-04 | **Los títulos de las pantallas de herramienta no son `heading`**: «Mi Coche», «Editar coche», «Mis repostajes», «Gasolineras en mi ruta», «¿GLP o gasolina?», «Favoritas y alertas» salen como `text:` en el árbol; en la ficha sí hay `heading`. Una sola causa. | `ToolScreen.kt:33` (`Text(title, fontWeight = FontWeight.Bold)` sin `semantics { heading() }`; además `fontWeight` suelto, contra `AGENTS.md` §6) | `aria/07-garaje_412-claro.txt:13`, `aria/12-glp_412-claro.txt:4` | `Modifier.semantics { heading() }` y el rol tipográfico de `TopAppBar` en vez de `fontWeight`. |
| A-05 | **«Depósito» y «Consumo» no tienen rol `slider`** (solo texto, `Se usa para calcular… Depósito 50 L Consumo 6,0 L/100 km`); R7 lo anotó. En el editor son lo único que no se puede configurar de otra manera. Mismo patrón en «Precio máximo» (Filtros) y en el trayecto del GLP. | `SliderRow.kt:32`, `FiltersSheet.kt:103`, `LpgTripCard.kt:71` | `aria/08-editor-coche_412-claro.txt` | `Slider` con `semantics { contentDescription; stateDescription }` y rol; o `SliderState` (1.5). Probar con teclado y con TalkBack. |
| A-06 | **El árbol de accesibilidad web queda obsoleto tras cerrar un diálogo u hoja** (después de Escape sobre «Ajustes», el botón «Herramientas» ya no está en el árbol); fallo de Compose Multiplatform 1.12.2 anotado en R7 y reproducido en mi guion. | (framework) | guion de captura: tras `Escape` sobre Ajustes, `getByRole('button', 'Herramientas')` no aparece | No se busca rodeo (R7). Reevaluar con CMP 1.13. Afecta al diseño: no depender de que un lector de pantalla re-lea el estado tras cerrar una hoja. |
| A-07 | **Escape con foco en el buscador no cierra el panel de sugerencias** (web). «Atrás» desde Editar coche, que R7 listaba, **no falla** (§4). | `SearchWithPanel.kt`, `HandleBack` | `b1-escape-antes_412-claro`, `b2-escape-despues_412-claro` | Escape debe cerrar primero el panel y quitar el foco (como el «atrás» de Android, que ya cierra teclado → panel). |
| A-08 | **El banner de lectura de almacenamiento** (`StorageReadBanner`, abajo, flotante) **se superpone a la barra de acciones de la ficha** y a los snackbars de error de escritura (entrada de R4b en la hoja de ruta). No reproducido aquí (necesita una base rota o una segunda pestaña); se deja como entrada de diseño: el sistema de avisos del rediseño. | `App.kt:119-133` (`StorageBannerOverlay`, `align(BottomCenter)`) | código; R7 | Un único sistema de avisos con reserva de altura publicada (ver R4b·I1). |
| A-09 | **Los botones flotantes tapan la última fila visible de la lista**: a 1440 px el FAB «+» cubre el precio de la fila de PETROPRIX; a 412 px, el de la fila inferior. | `ExploreScreenContent.kt:530`; `PagedList.kt` (sin `contentPadding` inferior para el FAB) | `04b-ficha-seleccionada-lista_1440-claro`, `01-explorar-lista_412-claro` | `contentPadding` inferior = alto del FAB + margen. |
| A-10 | **La pantalla del GLP no tiene contenido para un coche sin GLP**: una tarjeta («Configura tu coche con GLP») sobre un 80 % de pantalla vacía; y la entrada del FAB «¿Me conviene el GLP?» aparece siempre. Es la decisión E1 de `2026-10-22-glp-evaluacion.md`. | `LpgScreen.kt:84`; `ExpressiveFabMenu.kt:78` | `12-glp_412-claro`, `02-explorar-menu_412-claro` | Ver decisión E1 en el documento de dirección (recomendada: integrar en coche/Explorar/ficha/ruta). |
| A-11 | **Garaje: «Mi coche» significa tres cosas** (el título de la pantalla «Mi Coche» con C mayúscula, el nombre del perfil «Mi coche» —dos veces: tarjeta héroe y lista— y la entrada del FAB «Mi coche» que abre Garaje; la chip de perfil de Explorar también dice «Mi coche» y abre otra hoja, «Tus coches»). | `strings.xml` (`menu_garage`, `garage_title`); `core/domain` (nombre por defecto) | `07-garaje_412-claro`, `06-perfiles_412-claro` | Nombres de destino distintos del nombre por defecto del perfil («Garaje» / «Mi coche» ≠ perfil «Coche 1»); mismas mayúsculas. |
| A-24 | **Hueco en blanco con la hoja a media altura** (Android): tras «atrás» desde la ficha la hoja queda a media altura con la tarjeta de vista previa arriba y ~50 % vacío debajo. Observación 1 de R1, **reproducida**. | `ExploreSheet.kt`; `StationsSheetContent.kt:74-115`; `BottomSheet3Anchors.kt` | `a07-explorar-tras-atras_pixel9a-claro`; R1 `capturas/14`, `25` | La vista previa fija su ancla a su altura (o el contenido llena el hueco con la lista); decisión de diseño de la hoja en el rediseño. |

### P2 — afea o confunde sin impedir

| ID | Hallazgo | Ubicación | Evidencia | Arreglo |
|---|---|---|---|---|
| A-12 | **La píldora de precio no ordena nada**: las nueve primeras estaciones cuestan 1,599 €/L (todas «de las más baratas»), con la misma píldora verde y una flecha ⌄ ambigua (¿baja?, ¿abre un menú?); «Ahorras 4,99 €» no dice frente a qué (el nombre accesible sí: «frente a la más cercana»). Los datos mandan, pero el diseño debe diferenciar milésimas (superíndice en el tercer decimal, escala relativa a la zona, desempate visible). | `StationCard.kt` (píldora y «Ahorras»); `PriceLevel` | `01-explorar-lista_412-claro`, `aria/01-explorar-lista_412-claro.txt` | Rediseño de la tarjeta (documento de dirección). |
| A-13 | **Los botones tonales parecen deshabilitados** en claro y oscuro: «Registrar primer repostaje» (botón tonal sobre `surfaceContainerHigh`) y «Explorar gasolineras» (Favoritas vacío) tienen texto y relleno de bajo contraste (≈3:1 por estimación visual, **no medido**). Son la única acción de su tarjeta o pantalla. | `RefuelsSummaryCard.kt:98` (`FilledTonalButton`); `FavoritesScreen.kt` | `07-garaje_412-claro`, `07-garaje_412-oscuro`, `13-favoritas-vacio_1440-claro` | `Button` relleno o contraste verificado ≥ 4,5:1. |
| A-14 | **El estado vacío de Repostajes es un párrafo** y un FAB «Añadir» a 600 px de distancia; no hay icono, ni acción dentro del contenido (R7 lo anotó). | `RefuelsScreen.kt:44` | `10-repostajes-pantalla_412-claro` | Estado vacío con la acción dentro (patrón del de Favoritas). |
| A-15 | **El emoji 💡 es el icono de «¿Me conviene el GLP?»** (`garage_lpg_icon`); se pinta como emoji de color en web y distinto en Android e iOS. | `strings.xml:68` | `07-garaje_412-claro` | Icono vectorial de `AppIcons`. |
| A-16 | **Cabecera de Explorar sobre la ficha**: con la ficha abierta a 412 px el buscador y los chips de combustible siguen fijos arriba y la ficha se desliza por debajo (el texto queda cortado: «de la provincia.»). | `ExploreScreenContent.kt` (capa del cabecero) | `05-ficha-abajo_412-claro` | Cabecero que se retira (o se funde) con la ficha abierta. |
| A-17 | **La lista no marca la estación seleccionada** en dos paneles (observación 4 de Android; sigue sin hacerse): `StationCard` no recibe ningún estado «seleccionada» (`rg selected` en `StationCard.kt`: nada; `StationsSheetContent.kt:59` solo lo usa para la tarjeta del mapa). El gris más oscuro de PLENERGY en la captura es el *hover* del puntero, no una selección. | `StationCard.kt`; `PagedList.kt` | `04b-ficha-seleccionada-lista_1440-claro` | Parámetro `selected` en la fila con `secondaryContainer` y una marca lateral, y `semantics { selected = true }`. |
| A-18 | **El gráfico de 30 días y las barras de «¿Qué día es más barato?» no exponen su resumen en el árbol web**: el código sí lo declara (`PriceChart.kt:73` `clearAndSetSemantics { contentDescription = summary }`; `BestDay.kt:207` `spoken`), pero el volcado `ariaSnapshot` de la ficha solo contiene los títulos y el texto de la sugerencia («Suele estar más barata el sábado…»), sin el resumen del gráfico. Hipótesis (sin verificar con lector de pantalla): la capa web de accesibilidad de CMP no emite nodos sin rol; probar con `role = Role.Image`. | `PriceChart.kt:73`, `BestDay.kt:207` | `aria/05-ficha-abajo_412-claro.txt:24-27` | Añadir `Role.Image` y comprobar con NVDA/VoiceOver. |
| A-19 | **`fontWeight` y `.sp` sueltos** (19 usos fuera de `core/theme`) y un único `Color(0x…)` fuera de la semilla: la regla de `AGENTS.md` §6/§10-5 no se cumple del todo (p. ej. `ToolScreen.kt:33`). | `rg "fontWeight|\.sp\b" shared/src/commonMain` | código | Roles de `MaterialTheme.typography`; el detekt de compose-rules ya los vigila en lo nuevo. |
| A-20 | **Aviso de carga sobre el popup de «sin ubicación»**: en una captura del panel del navegador (412 oscuro, ~3 s) «Descargando precios de toda España…» aparece **dibujado encima** del título del popup «¿Dónde buscas gasolineras?». El guion no lo reproduce a los 2,5 s (la tarjeta queda detrás del velo). Puede ser un fotograma de transición. | `ExploreMessages.kt`; popup de sitio | `15c-sin-ubicacion-solape-carga_412-oscuro-panel`, `15a-sin-ubicacion-2s_412-claro` | Reproducir con la CPU limitada; el aviso de carga debe ceder al popup (z-order) o no mostrarse con él abierto. |
| A-25 | **Texto truncado con la fuente al 130 %** en la tarjeta de vista previa de la hoja («Ahor…» en lugar de «Ahorras 4,99 €») y en la dirección de la ficha. | `StationCard.kt`; `StationsSheetContent.kt` | `a14-explorar_pixel9a-claro-fuente130`, `a13-ficha-en-hoja_pixel9a-claro-fuente130` | Fila de datos que envuelve (flow) en vez de `maxLines = 1` con elipsis; probar a 200 %. |
| A-26 | **El banner de AdMob de la ficha** (Android) queda a ~20 dp de «Cómo llegar» y «Favorita». Es la decisión D3=B de `2026-10-23-anuncios-revision.md` (quitarlo, R12c, aún no hecho). El rediseño **no debe diseñar sitio para el banner**; solo reservar espacio fijo para el nativo de la lista, sin animarlo. | `StationDetailContent.kt` (`BannerAd`) | `a06-ficha-abajo_pixel9a-claro` | R12c (o se absorbe en R8 si llega antes). |
| A-27 | **A zoom lejano los puntos del mapa distinguen el precio solo por color** (rojo, verde, gris; `a01`): un daltónico rojo-verde no los separa. A zoom cercano la píldora lleva el precio escrito (no hay problema). | `StationMap` (Android) | `a01-explorar-hoja-media_pixel9a-claro` | Forma o tamaño además del color (p. ej., el pictograma de nivel) o un halo. |

### P3 (máximo tres)

| ID | Hallazgo | Ubicación | Evidencia |
|---|---|---|---|
| A-21 | La dirección repite el prefijo: «Calle Calle de Ladera de los Almendros». La app no antepone nada (`StationCard.kt:80` solo recorta y pone en título), así que el duplicado viene del dato del Ministerio («CALLE CALLE DE LADERA…», SUPUESTO: no se miró el JSON); una limpieza en `titleFormat()`/mapeador lo quitaría. | `StationCard.kt:80`; mapeador de datos | `04-ficha_820-claro` |
| A-22 | El chip verde «0,230 €» del gráfico de 30 días no dice qué mide (¿bajada en 30 días?) y repite la flecha ⌄ de la píldora de precio. | `PriceChart.kt` | `05-ficha-abajo_412-claro` |
| A-23 | La tarjeta héroe del coche usa un `primaryContainer` muy saturado (azul `#AAD4FF`) que no vuelve a aparecer en la app; en 1440 px ocupa 1400 px de ancho. | `VehicleHeroCard.kt` | `07-garaje_1440-claro` |

## 3. Qué funciona y debe conservarse

- Semántica de filas de lista muy completa: «BALLENOIL, 1,599 euros por litro, de las más baratas, a 6,7 kilómetros, Madrid, Abierta 24 h, ahorras 4,99 euros frente a la más cercana, llenar el depósito, 80 euros» (una frase, un elemento).
- Buscador con nombre accesible, filtros en hoja, perfil como chip, popup de sitio y chip de «sin ubicación» (R7).
- Menú de herramientas con `FloatingActionButtonMenu` expresivo y velo (`MenuScrim`) que atenúa lista y cabecera.
- Dos paneles a 1440 px con la lista de Explorar a la izquierda y la ficha a la derecha, con «Favorita» visible (sin FAB encima).
- Tema oscuro correcto en las nueve pantallas (sin texto ilegible a simple vista).
- Los deslizadores expresivos (ondulados con marcas) y el selector de perfil son la parte más reconocible de Material 3 Expressive en la app hoy.

## 4. Comportamiento medido

Guion de Playwright propio (`behaviors.mjs`, Chromium, ubicación concedida, claro):

| Prueba | Resultado |
|---|---|
| **FAB «+» sobre «Favorita»** (ficha, coordenadas del árbol de accesibilidad) | 412 px: «Favorita» `{x 340, y 732, 56×56}`, FAB `{x 340, y 728, 56×56}` → **2912 de 3136 px² cubiertos (93 %)**; igual a 360 px (`x 288`). «Cómo llegar» ocupa `x 16–260` y «Compartir» `x 272–328`: el tercer hueco de la barra es justo el del FAB. |
| **Escape con foco en el buscador** (se escribe «mad») | **El panel de sugerencias sigue abierto** tras Escape (`b1`, `b2`): Escape no lo cierra mientras el campo tiene el foco; en el árbol el cuadro de texto sigue ahí. Confirma el hallazgo de R7 → A-07a. |
| **«Atrás» del navegador desde Editar coche** | Sin cambios: vuelve a Garaje (correcto). Con un cambio (tipo «Moto»): aparece «¿Descartar cambios? Lo que has cambiado en este coche no se guardará.» (`b5`). **Funciona**; el fallo de R7 no se reproduce. |
| **Árbol de accesibilidad tras cerrar la hoja de Ajustes con Escape** | La hoja se cierra a la vista (`b4`), pero el árbol sigue listando «Alto contraste» y «Cerrar hoja» y **no** lista «Herramientas» (que está en pantalla). Confirma A-06 (fallo de CMP 1.12.2). |

## 5. Lo que no se ha podido verificar

- **TalkBack, VoiceOver y Safari real**; rendimiento en gama baja y en wasm; **hápticos** (solo hardware); alto contraste (no se capturó); fuente al 130 % y 200 %.
- **Favoritas con datos, alertas, Repostajes con datos, ficha con GLP, Garaje con coche bifuel y Ruta con resultados** no se capturaron en la web (el guion no pulsaba «Favorita» por el hallazgo A-01); sus capturas están en `docs/verificacion/capturas/` (R1) y en los traspasos de R6 y R7.
- **iOS**: solo compila; el usuario prueba con `.ipa`.

## 6. Capturas

`docs/designs/capturas-r8/`: `NN-nombre_<ancho>-<claro|oscuro>.jpg` (412, 820, 1440). Numeración: 01 lista de Explorar · 02 menú de herramientas · 03 filtros · 04 ficha · 04b ficha seleccionada desde la lista (dos paneles a 1440) · 05 ficha desplazada · 06 selector de coche · 07 garaje · 08–09 editor de coche · 10 repostajes (pantalla) · 10b repostajes (tras «Registrar primer repostaje») · 11 ruta · 12 GLP · 13 favoritas (vacío) · 14 ajustes · 15a–15 popup de «sin ubicación» (2,5 s y 12 s) · 16 chip de «sin ubicación» · `b*` comportamiento · `a*` Android.
