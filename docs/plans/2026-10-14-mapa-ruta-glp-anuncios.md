# Mapa por combustible, ruta, calculadora GLP, repostajes, favoritas y anuncios — Plan

**Goal:** (1) anuncios de AdMob discretos, (2) ver en un mapa las gasolineras del combustible elegido,
cerca o a lo largo de una ruta, (3) apartado para coches bifuel GLP: qué conviene hoy y en un trayecto,
más (4) autonomía GLP en ruta, (5) registro de repostajes con consumo real, (6) favoritas con alerta de
precio y (7) mejor día de la semana para repostar.

**Platform:** KMP (Android + iOS). Anuncios, alertas en segundo plano y mapa con colores: Android.
En iOS los anuncios y las alertas son no-op y el mapa múltiple usa anotaciones de MapKit sin color.

---

## Decisiones

- **Anuncios (AdMob):** tarjeta nativa con el estilo de las gasolineras cada 15 resultados y banner
  adaptable al pie de la ficha. Siempre con la etiqueta «Anuncio» (camuflarlos incumple la política de
  AdMob). Consentimiento RGPD con UMP antes de pedir anuncios y entrada «Privacidad de anuncios» en
  Ajustes cuando el formulario lo exija. IDs reales en `admob.properties` (fuera de git, como
  `keystore.properties`); sin ese fichero se usan los IDs de prueba de Google. Los anuncios nativos se
  guardan por hueco durante la sesión: hacer scroll arriba y abajo no pide anuncios nuevos.
- **Mapa:** botón Lista/Mapa en la barra inferior. Pinta los resultados actuales (combustible, radio y
  filtros) con `SimpleFastPointOverlay` de osmdroid (aguanta miles de puntos), coloreados por cuartil de
  precio. Tocar un punto muestra una tarjeta con precio, distancia y «Ver ficha».
- **Ruta:** destino con Photon (komoot) y ruta con OSRM, ambos públicos y sin clave, aislados en
  `RutasApi` para poder cambiarlos. Se descargan solo las provincias que toca la ruta. Una gasolinera
  está «en ruta» si está a menos de N km (1–10, por defecto 2) de la polilínea; se ordena por el km de la
  ruta en el que queda.
- **Autonomía GLP:** con depósito de GLP (llenado útil 80 %) y consumo GLP, autonomía = litros·0,8 /
  consumo·100. Se calculan los tramos sin GLP (salida → 1ª, entre estaciones, última → destino) y se
  avisa de los que superan la autonomía.
- **Calculadora GLP vs gasolina:** coche bifuel en Ajustes (gasolina que usa, consumo de cada uno,
  depósito de GLP). Para cada combustible se elige la mejor opción cerca con el mismo criterio que el
  orden «Equilibrada» (precio + desvío ida y vuelta). Resultado: €/100 km de cada uno, ahorro en un
  trayecto de X km y precio del GLP a partir del cual deja de compensar. Si hay consumo real del registro
  de repostajes, se ofrece usarlo.
- **Repostajes:** JSON en la carpeta de ajustes. Consumo real por combustible con el método lleno a
  lleno; gasto por mes y €/100 km global.
- **Favoritas y alertas:** estrella en la ficha; pantalla de favoritas con el precio actual y un umbral
  opcional. WorkManager cada 6 h descarga solo las provincias de las favoritas y notifica cuando una
  baja del umbral (una vez por bajada).
- **Mejor día:** bajo demanda en la ficha: 28 días de histórico diario del municipio; diferencia media de
  cada día de la semana respecto a la media de su semana.
- **Navegación:** un solo NavHost: `principal` (lista o dos paneles), `detalle/{id}` y las herramientas.
  El repositorio recuerda las últimas gasolineras cargadas por id, así la ficha abre también estaciones de
  la ruta o de favoritas que no están en la lista actual.

## Tareas

1. Dominio puro + tests: polilínea, estaciones en ruta, tramos sin GLP, cálculo bifuel, consumo de
   repostajes, mejor día.
2. Datos: `RutasApi`, repositorios de repostajes y favoritas, histórico diario, registro de gasolineras.
3. Vehículo bifuel en Ajustes.
4. Mapa múltiple (expect/actual) y modo mapa en la lista.
5. Pantallas: Ruta, GLP, Repostajes, Favoritas; menú de herramientas en la cabecera; NavHost único.
6. Ficha: favorita, mejor día, banner.
7. AdMob + UMP; nativo en la lista.
8. Alertas: WorkManager + notificación + permiso.
9. Verificación: tests, build, prueba en dispositivo/emulador.

---

## Ejecucion (2026-10-14)

- Tests: 38/38 (14 nuevos: polilinea, proyeccion en ruta, tramos, provincias en ruta, consumo lleno a
  lleno, coste/100 km, gasto por mes, mejor dia, comparativa bifuel). `assembleDebug` OK.
- Emulador (Pixel, Android 17): lista, modo mapa (puntos por cuartil), menu de herramientas, busqueda de
  destino (Photon), ruta Avila -> Burgos (262 km, 112 gasolineras, tramos) y Ajustes bifuel, OK.
- UMP: en el EEE el formulario es obligatorio; si no carga (red lenta) no se piden anuncios hasta el
  siguiente arranque. No se llego a ver un anuncio de prueba en el emulador.
- Arreglado en la prueba: el MapView pintaba fuera de su hueco (falta de clipToBounds).
- Sin verificar: comparativa GLP con datos reales, favoritas/alertas, repostajes y mejor dia en
  dispositivo (el emulador se quedo sin memoria); iOS no se puede compilar en Windows.
