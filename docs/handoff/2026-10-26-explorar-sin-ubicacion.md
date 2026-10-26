# Traspaso · Explorar sin ubicación (`feat/explorar-sin-ubicacion`)

Plan: `docs/plans/2026-10-26-explorar-sin-ubicacion.md` (escrito por Opus; paradas P1 = A, P2 = A, P3 = A, P4 = B, P5 = A, respondidas el 2026-10-26). Rama cortada de `origin/master` (`35f366a`). Sin `push`.

## Commits
`e242e02`, `890fae2` plan · `2708344` la barra «Cambios sin guardar» ya no tapa el orden sin mapa · `c9a6a72` un sitio elegido cuenta como posición y el orden mostrado es el aplicado · `28b1189` buscador de sitios y selector de radio reutilizables · `251c39c` estado del selector de sitio · `0032aee` popup, chip y botón de ubicación · `a33963b` capturas · este traspaso.

## Líneas base
Host **599** (×3 con `--rerun-tasks`, idénticos, 0 fallos) y navegador **543**, 0 fallos. detekt, puerta de iOS, `assembleDebug`, `compileKotlinWasmJs` y distribución en verde.

## Qué cambia
1. **Fallo de la barra** (causa raíz confirmada): sin mapa, `ExploreListPanel` empezaba a `headerBorder + 8.dp`, la misma altura que `ProfileChangesBar` (capa flotante pensada para el mapa); `listPanelTop` baja la lista lo que ocupan la barra y el indicador. La rama con mapa no cambia.
2. **Posición:** `hasSearchPosition` y `shownSortOrder` (precio sin posición, sin escribirlo en `filters`, que era lo que hacía salir la barra). Con un sitio elegido, «Mejor»/«Cerca» y el radio de Filtros se activan.
3. **Popup** «¿Dónde buscas gasolineras?» una vez por sesión (memoria del `ExploreViewModel`, sin persistir) con búsqueda de Photon propia (`placeQuery`, no filtra la lista) y selector de radio; si se cierra, chip fijo «Sin ubicación, elegir sitio» dentro de la cabecera de la lista. P4 = B: `applyProfile` solo borra la zona con ubicación propia («Restaurar» mantiene el sitio). Botón de ubicación: con mapa igual; sin mapa solo aparece con ubicación + sitio elegido, como «Buscar cerca de mí». Código común (vale también para Android e iOS).

## Verificado en Chromium (66 capturas `r7-sin-ubicacion-*`)
Con la ubicación **denegada** (`getCurrentPosition` = código 1) a 412, 820, 865 y 1440 px, claro y oscuro: popup una vez, Toledo con radio 25 → 48 gasolineras desde Toledo, «Mejor» y «Cerca» activas, barra sin tapar el selector, «Restaurar» mantiene Toledo, recargar vuelve a sacar el popup, chip que reabre el popup, atrás/Escape cierran el popup, sin botón de ubicación. Con la ubicación **concedida** (Madrid, 412 y 1440 claro): sin popup ni chip; con un sitio elegido sale «Buscar cerca de mí» y devuelve a Madrid.

## Sin verificar / hallazgos
- **Android sin emulador** (con mapa: no verificado que la barra quede tapada por la hoja en `EXPANDED`); iOS solo compila.
- Anomalía menor: el árbol de accesibilidad web queda obsoleto tras cerrar el popup (`browser_snapshot` seguía listando sus controles); no investigado (posible impacto en lectores de pantalla).
- Los botones flotantes (ubicación, «+») siguen tapando parte de la última fila visible en algunos anchos (preexistente, R8).
- Concedida solo en 412 y 1440 px; escape/atrás/chip en otros anchos solo a 412 oscuro.

## Siguiente paso
PR5 (`feat/web-pagina`, Tareas 24–30), cortada de `origin/master` cuando esta rama esté integrada.
