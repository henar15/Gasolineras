# R7: accesibilidad de la web comprobada en Chromium

Fecha: 2026-10-26. Rama `feat/web-pagina`, distribución de producción servida con `tools/serve-web.py` en el puerto 8770, Chromium de Playwright a 412 px de ancho, CMP 1.12.2. Solo se anota lo comprobado con el árbol de accesibilidad (`browser_snapshot`) y el teclado. **No** se ha probado con un lector de pantalla real ni con el táctil.

## 1. Resultado por pantalla

| Pantalla | Botones con nombre | Encabezados | Campos con nombre | Teclado |
|---|---|---|---|---|
| Explorar | VERIFICADO (chips, filtros, perfil, filas con descripción completa) | fallo: ninguno; el contador «208 gasolineras…» no es encabezado | VERIFICADO (buscador, Tarea 6) | VERIFICADO: Tab con foco visible por chips, ordenación y lista; Enter abre la ficha |
| Ficha (móvil) | VERIFICADO («Cerrar ficha», «Cómo llegar», «Compartir», «Favorita», filas de precios) | VERIFICADO (nombre de la estación, «Todos los precios», «Últimos 30 días», «¿Qué día es más barato?») | n/a | VERIFICADO: Escape cierra la ficha; Tab llega a «Cómo llegar» y «Compartir»; fallo de diseño: «Favorita» queda tapado (véase 2.1) |
| Mi Coche | VERIFICADO (editar, añadir, accesos) | fallo: «Mi Coche» y «Mis coches» son texto, no encabezados | n/a | no probado el recorrido completo |
| Editar coche | VERIFICADO (tipo, combustible, órdenes, «Borrar este coche») | fallo: ídem | VERIFICADO tras `43d4bc2` («Nombre»; antes sin nombre); se escribe con el teclado; fallo: los controles «Depósito» y «Consumo» aparecen como texto sin rol de deslizador ni valor | VERIFICADO: escribir en el nombre |
| Repostajes | VERIFICADO tras `b7447e8` («Añadir»; antes `button` sin nombre) | fallo: «Mis repostajes» no es encabezado | n/a | no probado |
| Favoritas | VERIFICADO (filas y «Quitar X de favoritas») | fallo: título no es encabezado | n/a | no probado |
| Ruta | VERIFICADO (chips, «1 km»…«10 km», «Borrar Hasta») | fallo: «Planifica tu ruta» y el título no son encabezados | VERIFICADO tras `35639a8` («Desde», «Hasta»; antes dos `textbox` sin nombre); se escribe con el teclado y salen sugerencias | VERIFICADO: escribir en «Hasta» |
| Selector «¿Dónde buscas…?» | VERIFICADO («Ahora no», radios 5/10/25/50/Todas) | fallo: el título es texto | VERIFICADO tras `35639a8` (antes `textbox` sin nombre) | ver 2.3 |
| Hoja de Ajustes | VERIFICADO | fallo: «Ajustes» es texto | n/a | VERIFICADO: Escape la cierra a la vista (nodos obsoletos, ver 2.2) |

## 2. Lo que falla

### 2.1 «Favorita» tapado por el botón de herramientas (UI, para R8)

En la ficha en móvil, el botón «Favorita» (caja 340,832 · 56×56) y el FAB «Herramientas» (340,828 · 56×56) ocupan el mismo sitio; a la vista solo se ve el «+». Con teclado se llega a los dos. No es un recurso de texto: se pasa a R8 (rediseño). VERIFICADO con las cajas del árbol y capturas.

### 2.2 Árbol obsoleto tras cerrar una hoja o un diálogo (framework, no se rodea)

Tras cerrar una hoja modal o un diálogo, el árbol de accesibilidad sigue con los controles de lo cerrado (y los de la pantalla de debajo no aparecen) hasta recargar. Reproducido con CMP 1.12.2 en:

- **Hoja de Ajustes**, cerrada con Escape: se quedan «Cerrar hoja», «Controlador de arrastre», «Sistema/Claro/Oscuro»…
- **Diálogo «¿Descartar cambios?»** (editor del coche), cerrado con «Descartar» (clic): se queda el diálogo con «Descartar» y «Seguir editando»; la vista real ya es Mi Coche.
- **Selector «¿Dónde buscas gasolineras?»**, cerrado con Escape: se quedan el título, el `textbox`, los radios y «Ahora no». Cerrado con el clic en «Ahora no» el árbol quedó **vacío** (sin nodos), no obsoleto; es el mismo fallo de sincronización con otro síntoma.

Sigue sin arreglar con CMP 1.12.2 (informe 19 §8). **No se busca un rodeo propio** (informe 19 §11.2). Reproducir con la siguiente versión de CMP.

### 2.3 Diagnóstico del selector de sitio (petición del coordinador)

`PlacePickerDialog.kt` usa un `AlertDialog` estándar de Material 3 sin ningún código propio de ventana, foco o semántica. El árbol obsoleto es el mismo fallo de CMP con diálogos y hojas, y no algo del selector; no hay un cambio pequeño y seguro del lado de la app. Anotado, sin arreglo. Aparte, Escape solo cerró el diálogo cuando antes se había hecho un clic dentro (el foco empieza fuera del lienzo): VERIFICADO, sin investigar la causa.

### 2.4 Encabezados que faltan

Los títulos de pantalla («Mi Coche», «Editar coche», «Mis repostajes», «Favoritas y alertas», «Gasolineras en mi ruta», «Ajustes», «Planifica tu ruta») salen como texto, no como `heading`. Solo la ficha tiene encabezados. Es un cambio de semántica en `ToolScreen` y los títulos de sección, no de un recurso de texto: pasa a R8/R11.

### 2.5 Deslizadores sin rol

«Depósito» y «Consumo» del editor se exponen como texto más un nodo con nombre, sin rol `slider` ni valor. Pasa a R11 (revisión con lector real).

## 3. Arreglos hechos aquí (nombres accesibles, un commit por cada uno)

- `35639a8` `fix: nombre accesible de los campos de lugar (ruta y selector de sitio)`: `PlaceField` da su etiqueta como `contentDescription`.
- `43d4bc2` `fix: nombre accesible del campo del nombre del coche`.
- `b7447e8` `fix: nombre accesible del botón de añadir repostaje` (el botón extendido salía sin nombre; ahora «Añadir»).

Comprobados en la distribución reconstruida: `getByRole('textbox', {name: 'Desde'|'Hasta'|'Nombre'})` y el botón «Añadir» existen. Los tres usan el mismo patrón que el buscador (`semantics { contentDescription = … }`) y recursos existentes.

## 4. Lo no comprobado

- Lector de pantalla real (NVDA, VoiceOver, TalkBack): no se ha usado ninguno; el árbol puede estar bien y sonar mal.
- Táctil y gestos.
- Teclado completo en Mi Coche, Repostajes, Favoritas y Ruta (solo se escribió en los campos).
- Firefox y WebKit (Tarea 27).
- Dos paneles (1440 px): no se repitió el árbol.
