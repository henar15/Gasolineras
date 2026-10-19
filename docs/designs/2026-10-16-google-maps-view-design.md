# Remake UI/UX GasolinerasKMP — Especificación de Diseño (Modelo Google Maps)

**Fecha:** 2026-10-16  
**Plataformas:** Android & iOS (Kotlin Multiplatform / Compose Multiplatform 1.12.1)  
**Referencias:** Material 3 Expressive, directrices `compose-ui-feel` (M3 Expressive + Emil Kowalski)  
**Estado:** Aprobado para Planificación  

---

## 1. Resumen Ejecutivo y Filosofía

Esta especificación redefine la experiencia de GasolinerasKMP adoptando la arquitectura canónica de **Google Maps y Apple Maps**: un **mapa continuo como lienzo vivo a pantalla completa**, sobre el cual flotan los controles de búsqueda y filtros, un **BottomSheet interactivo de 3 anclajes** (Peek, Mitad y Expandido) para consultar y comparar precios, y un **FAB Menú Expressive expandible** (`FloatingActionButtonMenu`) para acceder a las herramientas y configuración del vehículo.

### Principios Clave (`compose-ui-feel`)
1. **Lienzo Infinito:** El mapa (`MapaGasolineras`) nunca se desmonta ni se recorta; permanece en el fondo de la pantalla principal, evitando relayouts o parpadeos de vistas nativas (`AndroidView`/`UIKitView`).
2. **Cero desenfoque sobre vistas nativas:** Los controles flotantes sobre el mapa se renderizan sobre superficies tonales opacas con elevación y sombra M3 (`surfaceContainerHigh`), evitando artefactos de GPU con `hazeBlur` sobre vistas nativas de mapa.
3. **Mecánica de Anclajes de 3 Posiciones:** Se implementa un contenedor deslizable mediante `androidx.compose.foundation.gestures.AnchoredDraggableState` con 3 anclajes explícitos (`PEEK`, `HALF`, `EXPANDED`) y conexión `nestedScroll` para coordinar el arrastre con el scroll de la lista.
4. **Ficha de Detalle Integrada:** Al tocar un pin o una tarjeta, la ficha completa de la gasolinera se visualiza dentro del propio BottomSheet sin sacar al usuario del mapa, reencuadrando la cámara sobre la estación y la posición del usuario.
5. **Ergonomía de Herramientas:** Las funciones satélite (*Mi Coche*, *En mi ruta*, *Favoritas*, *Ajustes*) se centralizan en un `FloatingActionButtonMenu` M3 en la esquina inferior derecha.

---

## 2. Arquitectura de la Pantalla Principal

```
+---------------------------------------------------------------+
|   [  🔍 Buscar por calle o gasolinera...     (X)  ]          | <- Buscador flotante
|   (G95) (Diésel) (GLP) (Otros...)                             | <- Chips translúcidos
|                                                               |
|                        [PIN 1.389€] (Destacado)               |
|                                                               |
|          (🔵 Tú)                                              | <- Lienzo Mapa
|                                                               |
|                                              [ (+) FAB Menú ] |
+===============================================================+
|                   === Drag Handle ===                         |
|  Plenoil · Av. Sur 12 · 0.8 km · Abierta 24h       1.389 €    | <- BottomSheet
|  [ Cómo llegar ]                   [ Ver ficha completa ]     | (Peek / 50% / 100%)
+---------------------------------------------------------------+
```

### 2.1 Controles Flotantes Superiores
- **Buscador flotante:** Cápsula con esquinas de 28 dp despegada 16 dp de los bordes laterales y situada bajo la barra de estado del sistema (`statusBarsPadding`). Superficie tonal `surfaceContainerHigh` con elevación M3 de 4 dp.
- **Fila de Combustibles:** Fila horizontal con desplazamiento libre que flota justo debajo del buscador, con `FilterChips` (`Gasolina 95`, `Diésel`, `GLP`, `Otros`). Conmutar de combustible actualiza instantáneamente los pines del mapa y las tarjetas del sheet.

### 2.2 FAB Menú Expressive Expandible (`FloatingActionButtonMenu`)
- **Ubicación:** Esquina inferior derecha sobre el mapa, situado por encima del sheet en estado Peek o Mitad.
- **Transición y Stagger:**
  - El botón principal gira con física de spring `fastSpatialSpec()` transformando su icono de `+` a `✕`.
  - Despliega verticalmente en abanico (con micro-stagger de 20 a 40 ms) 4 mini-FABs:
    1. **Mi Coche** (`Iconos.DirectionsCar`): Abre el dashboard de autonomía y repostajes.
    2. **En mi ruta** (`Iconos.Directions`): Abre el planificador de itinerarios.
    3. **Favoritas y alertas** (`Icons.Filled.Favorite`): Abre la monitorización de precios guardados.
    4. **Ajustes** (`Icons.Filled.Settings`): Abre la configuración global de la app.
  - Al expandirse, superpone un scrim oscuro suave (`Color.Black.copy(alpha = 0.35f)`); tocar fuera o pulsar Atrás cierra el menú.

---

## 3. BottomSheet de 3 Anclajes y Detalle Integrado

### 3.1 Mecánica del Sheet con `AnchoredDraggableState`
Para sortear la limitación de 2 estados de `BottomSheetScaffold` de M3 y garantizar 3 posiciones idénticas a Google Maps, el contenedor se construye con `AnchoredDraggableState` (de `androidx.compose.foundation.gestures`) junto con un `NestedScrollConnection` que coordina fluidamente el arrastre de la hoja con el scroll de la lista interior (`LazyColumn`) o del detalle:
- **Anclaje 1 — PEEK (~96 dp):**
  - Muestra el tirador de arrastre (`DragHandle`).
  - Si no hay selección: Tarjeta horizontal resumen de zona (*"28 gasolineras cerca · Más barata: Plenoil 1.389 €"*).
  - Si hay una gasolinera seleccionada en el mapa: Muestra la `GasolineraCard` de esa estación con botones rápidos de acción (*"Cómo llegar"* y *"Ver ficha"*).
  - El mapa queda descubierto en el 85% de la pantalla.
- **Anclaje 2 — HALF (50% de la altura de pantalla):**
  - Vista dividida: el mapa interactivo permanece en la mitad superior y la mitad inferior muestra la lista desplazable (`LazyColumn`).
- **Anclaje 3 — EXPANDED (100% de la altura de pantalla):**
  - La lista de resultados cubre la pantalla completa bajo el buscador para consulta intensiva, integrando la barra de ordenación (Precio / Distancia / Ratio) y el acceso a filtros avanzados.

### 3.2 Ficha de Detalle Integrada y Encuadre Comparativo en Mapa
Al tocar un pin del mapa o pulsar una tarjeta en la lista:
- El contenido del sheet transmuta fluidamente mediante `AnimatedContent` con `fastSpatialSpec()` hacia la ficha de la estación (`ContenidoDetalleGasolinera`).
- **Encuadre comparativo de cámara en el mapa:**
  - Si la ubicación del usuario está disponible (`ubicacionUsuario != null`), `MapaGasolineras` calcula la caja delimitadora (bounding box) que contiene **tanto la ubicación del usuario como la estación seleccionada**, aplicando padding superior (para el buscador flotante) e inferior (para la altura visible del sheet), de forma que el usuario ve claramente en pantalla su posición comparada frente a la gasolinera y la ruta de acceso.
  - Si no hay ubicación del usuario, centra suavemente la cámara sobre la estación con un offset vertical hacia la mitad superior visible del mapa.
- **Contenido de la Ficha:**
  - Selector y tabla de precios de todos los combustibles disponibles (verde/ámbar/rojo).
  - Gráfica histórica de 30 días y análisis del mejor día para repostar.
  - Horario completo y estado de apertura en tiempo real.
  - Botón primario de navegación (lanza Google Maps, Apple Maps o Waze), botón de compartir y botón toggle de favorita.
  - Cabecera con botón `← Volver a la lista`.
- **Reutilización:** Este composable `ContenidoDetalleGasolinera` se extrae para ser reutilizado de forma idéntica en `RutaScreen`, `FavoritasScreen` y la vista de tablets `DosPaneles`.
---

## 4. Navegación Secundaria y Herramientas Satélite

Desde el FAB Menú se accede a las herramientas secundarias completas mediante pantallas dedicadas con botón de retroceso (`←`) a la vista de mapa principal:

1. **Mi Coche (`MiCocheScreen`):**
   - Tarjeta héroe con el vehículo configurado y cálculo determinista de autonomía estimada ($\text{Autonomía} = \frac{\text{litrosDepósito} \times 100}{\text{consumoL100}}$) con icono `Iconos.DirectionsCar`.
   - Tarjeta interactiva de repostajes con métricas de gasto mensual, consumo real y coste medio/100 km, con estado vacío honesto (*"Registra 2 repostajes llenos con km para calcular tu consumo real"*).
   - Acceso al modal ergonómico `NuevoRepostajeSheet` (chips rápidos `[20€, 30€, 50€, 70€]`, precarga de precio/L de la gasolinera seleccionada, cálculo bi-direccional de litros editables y switch de lleno separado).
   - Tarjeta de simulación de ahorro GLP (`GlpScreen`).
2. **En mi ruta (`RutaScreen`):**
   - Itinerario origen-destino con atajo de ubicación actual.
   - 4 chips discretos de desvío máximo (`1, 2, 5, 10 km`).
   - Tarjetas orientadas al kilómetro del trayecto (`"km 124"`), badge de desvío (`"+1.2 km desvío"`), monograma de marca y avisos de tramos sin repostar.
3. **Favoritas y alertas (`FavoritasScreen`):**
   - Listado de gasolineras guardadas con la nueva tarjeta expresiva, badge de alerta activa (`"< 1.349 €/L"`) y diálogo de umbral con campo numérico de texto exacto.
4. **Ajustes (`AjustesSheet`):**
   - Modal centralizado de configuración de tema (claro/oscuro/sistema), modo de alto contraste y privacidad de anuncios.

---

## 5. Jerarquía y Gestión de Atrás en Cascada (`ManejarAtras`)

El botón o gesto de atrás del sistema se gestiona de forma determinista resolviendo un estado por toque:
1. **Si el FAB Menú está expandido:** Cierra el menú y retira el scrim.
2. **Si el BottomSheet está mostrando la ficha de detalle:** Regresa a la lista general de resultados en el sheet.
3. **Si el BottomSheet está en posición EXPANDED:** Lo contrae a HALF o PEEK.
4. **Si hay una estación seleccionada en el mapa:** Deselecciona la estación y reencuadra el mapa general.
5. **Si el sheet está en PEEK sin estación seleccionada:** Comportamiento estándar del sistema (minimizar o salir de la app).

---

## 6. Sistema de Diseño, Movimiento y Accesibilidad

### 6.1 Tokens de Movimiento (`compose-ui-feel`)
- **Acciones frecuentes:** `MotionScheme.standard().fastSpatialSpec()` (~140 ms, sin rebote) para transiciones del sheet, cambio de contenido en `AnimatedContent` y recentrado del mapa.
- **Opacidad y Alpha:** `MotionScheme.standard().fastEffectsSpec()` para transiciones de desvanecimiento sin rebote.
- **Acciones heroicas o de éxito:** `MotionScheme.expressive()` reservado para la primera bienvenida o confirmaciones de guardado.

### 6.2 Hápticos
- Sin háptico en desplazamientos del sheet ni taps ordinarios en tarjetas.
- `HapticFeedbackType.Confirm` causal al guardar un nuevo repostaje o activar una gasolinera como favorita.
- `HapticFeedbackType.Reject` al introducir importes numéricos inválidos.

### 6.3 Accesibilidad y Contraste
- Paleta semántica `ColoresPrecio` en HCT: `barato` (verde), `aviso` (ámbar, `hue = 70.0`) y `caro` (rojo), cumpliendo ratios de contraste WCAG AA en modos claro y oscuro.
- Con `LocalAltoContraste` activo, las superficies translúcidas se sustituyen por contenedores opacos `surfaceContainerHigh` con borde definido `outline`.
