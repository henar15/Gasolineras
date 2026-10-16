# Google Maps View Architecture Implementation Plan

> **For agentic workers:** Use `mobiai-mobile-executing-plans-with-subagents` (recommended) or `mobiai-mobile-executing-plans` to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Transformar la vista principal de GasolinerasKMP en una experiencia tipo Google Maps con mapa continuo a pantalla completa, controles flotantes superiores, BottomSheet interactivo de 3 anclajes (`AnchoredDraggableState`), detalle integrado con encuadre comparativo entre la posición del usuario y la estación seleccionada, y FAB Menú Expressive expandible para herramientas y ajustes.

**Architecture:** Lienzo de mapa nativo (`MapaGasolineras`) a pantalla completa como fondo vivo permanente. Hoja inferior interactiva de 3 anclajes (Peek ~96 dp, Mitad 50% y Expandido 100%) gestionada con `AnchoredDraggableState` y `nestedScroll`. Ficha de estación extraída en `ContenidoDetalleGasolinera` para reutilización entre el sheet del mapa, `DetalleScreen` y tablets. FAB Menú Expressive para herramientas secundarias (*Mi Coche*, *En mi ruta*, *Favoritas*, *Ajustes*).

**Tech Stack:** Kotlin Multiplatform, Compose Multiplatform 1.12.1, Material 3 1.12.0-alpha03, MaterialKolor 5.0.1, OSMDroid (Android) / MapKit (iOS).

**Platform:** Android & iOS (KMP).

---

### Task 1: Extracción del Composable Compartido `ContenidoDetalleGasolinera`

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/detail/ContenidoDetalleGasolinera.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/detail/DetalleScreen.kt`

- [ ] **Step 1: Crear `ContenidoDetalleGasolinera.kt`**

Extraer la UI completa de la ficha de detalle (selector de combustibles, tabla de precios, gráfica histórica de 30 días, horario, botón de navegación a mapas externos, compartir y favorita) en un composable puro:
```kotlin
@Composable
fun ContenidoDetalleGasolinera(
    gasolinera: Gasolinera,
    state: GasolinerasUiState,
    historico: HistoricoRepository,
    favoritas: FavoritasRepositorio,
    onBack: (() -> Unit)?,
    onGasolineraClick: (String) -> Unit,
    modifier: Modifier = Modifier
)
```

- [ ] **Step 2: Refactorizar `DetalleScreen.kt` para delegar en `ContenidoDetalleGasolinera`**

En `DetalleScreen.kt`, sustituir el cuerpo del detalle por una invocación a `ContenidoDetalleGasolinera`, conservando el mapa de cabecera y `sharedBounds` para cuando se invoque como pantalla independiente.

- [ ] **Step 3: Verificar compilación y tests**

Run: `cmd.exe /c gradlew.bat :composeApp:testDebugUnitTest`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/detail/
git commit -m "refactor: extraer ContenidoDetalleGasolinera para su reutilizacion en el BottomSheet"
```

---

### Task 2: Encuadre Comparativo de Cámara en `MapaGasolineras` (Usuario + Estación Seleccionada)

**Files:**
- Modify: `composeApp/src/androidMain/kotlin/com/example/gasolineras/platform/MapaGasolineras.android.kt`
- Modify: `composeApp/src/iosMain/kotlin/com/example/gasolineras/platform/Mapa.ios.kt`

- [ ] **Step 1: Implementar encuadre de bounding box en Android (`MapaGasolineras.android.kt`)**

Cuando `seleccionado != null`:
- Si `usuario != null`: calcular la `BoundingBox` que contiene las coordenadas del usuario y de la estación seleccionada, añadiendo márgenes (padding superior e inferior para buscador y sheet) y llamar a `mapView.zoomToBoundingBox(box, true)`.
- Si `usuario == null`: animar suavemente el centro de la cámara a la coordenada de la estación seleccionada (`mapView.controller.animateTo(geoPoint)`).

- [ ] **Step 2: Implementar encuadre de bounding box en iOS (`Mapa.ios.kt`)**

Cuando `seleccionado != null`:
- Si `usuario != null`: construir una `MKCoordinateRegion` que englobe ambas coordenadas y aplicarla con animación (`mapView.setRegion(region, animated = true)`).
- Si `usuario == null`: centrar en la estación con animación.

- [ ] **Step 3: Verificar compilación**

Run: `cmd.exe /c gradlew.bat :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```bash
git add composeApp/src/androidMain/kotlin/com/example/gasolineras/platform/MapaGasolineras.android.kt composeApp/src/iosMain/kotlin/com/example/gasolineras/platform/Mapa.ios.kt
git commit -m "feat(mapa): encuadrar caja delimitadora comparativa entre usuario y estacion seleccionada"
```

---

### Task 3: Contenedor `BottomSheet3Anclajes` con `AnchoredDraggableState`

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/BottomSheet3Anclajes.kt`
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/componentes/BottomSheetAnclajesTest.kt`

- [ ] **Step 1: Escribir test de anclajes de altura**

Test unitario verificando los offsets calculados para `PEEK`, `HALF` y `EXPANDED`:
```kotlin
@Test
fun `calculoDeOffsetsRespetaLimites`() {
    val alturaTotal = 1000f
    val altoPeek = 120f
    val altoTop = 150f
    val yPeek = alturaTotal - altoPeek
    val yHalf = alturaTotal * 0.5f
    val yExpanded = altoTop
    assertTrue(yExpanded < yHalf)
    assertTrue(yHalf < yPeek)
}
```

- [ ] **Step 2: Implementar `BottomSheet3Anclajes.kt`**

```kotlin
enum class AnclajeSheet { PEEK, HALF, EXPANDED }

@Composable
fun BottomSheet3Anclajes(
    estado: AnchoredDraggableState<AnclajeSheet>,
    altoTotal: Dp,
    altoPeek: Dp = 100.dp,
    altoTopBar: Dp = 140.dp,
    sheetContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
)
```
- Contenedor con esquinas redondeadas superiores (`RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)`), color `surfaceContainerLow` y elevación suave.
- Tirador de arrastre superior centrado (`DragHandle`).
- Conexión `Modifier.anchoredDraggable(estado, Orientation.Vertical)`.

- [ ] **Step 3: Ejecutar tests y compilar**

Run: `cmd.exe /c gradlew.bat :composeApp:testDebugUnitTest`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/BottomSheet3Anclajes.kt composeApp/src/commonTest/kotlin/
git commit -m "feat(ui): implementar BottomSheet3Anclajes interactivo con 3 posiciones explicitas"
```

---

### Task 4: FAB Menú Expressive Expandible (`MenuFabExpressive`)

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/MenuFabExpressive.kt`

- [ ] **Step 1: Implementar `MenuFabExpressive.kt`**

```kotlin
@Composable
fun MenuFabExpressive(
    expandido: Boolean,
    onExpandidoChange: (Boolean) -> Unit,
    onMiCoche: () -> Unit,
    onEnRuta: () -> Unit,
    onFavoritas: () -> Unit,
    onAjustes: () -> Unit,
    modifier: Modifier = Modifier
)
```
- Botón principal de acción flotante (FAB) con rotación continua de icono (`+` $\rightarrow$ `✕`) animado con `motionScheme.fastSpatialSpec()`.
- Abanico vertical con 4 mini-FABs con etiquetas tonales al lado izquierdo:
  1. *Mi Coche* (`Iconos.DirectionsCar`)
  2. *En mi ruta* (`Iconos.Directions`)
  3. *Favoritas* (`Icons.Filled.Favorite`)
  4. *Ajustes* (`Icons.Filled.Settings`)
- Animación de entrada de cada ítem en cascada (stagger de 25 ms, entrada con escala `0.92f` + `fadeIn`).
- Scrim de atenuación de fondo (`Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f))`) que cierra el menú al tocar fuera.

- [ ] **Step 2: Verificar compilación**

Run: `cmd.exe /c gradlew.bat :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/MenuFabExpressive.kt
git commit -m "feat(ui): crear componente MenuFabExpressive expandible con animacion stagger"
```

---

### Task 5: Refactorización de `GasolinerasScreen.kt` al Modelo Google Maps

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt`

- [ ] **Step 1: Ensamblar lienzo continuo de mapa y controles flotantes**

- Fondo principal: `MapaGasolineras` a pantalla completa.
- Cabecera flotante: Buscador cápsula (`surfaceContainerHigh` con elevación M3) despegado de los bordes laterales y fila de `FilterChips` flotantes para combustibles.
- Esquina inferior derecha: `MenuFabExpressive`.

- [ ] **Step 2: Integrar `BottomSheet3Anclajes` con contenido dinámico**

- En `PEEK`: mostrar tarjeta horizontal resumen o `GasolineraCard` de la estación seleccionada con botón "Cómo llegar" y "Ver ficha".
- En `HALF`: mostrar `LazyColumn` de gasolineras con `GasolineraCard` expresiva.
- En `EXPANDED`: mostrar lista completa con barra de orden (Precio / Distancia / Ratio) y botón de filtros.
- Si se activa una estación: el contenido del sheet transmuta con `AnimatedContent` a `ContenidoDetalleGasolinera` con botón `← Volver`.

- [ ] **Step 3: Implementar `ManejarAtras` en cascada**

1. Si `menuFabAbierto` $\rightarrow$ cerrar menú.
2. Si `viendoFichaDetalle` $\rightarrow$ volver a lista en el sheet.
3. Si sheet en `EXPANDED` $\rightarrow$ contraer a `HALF`/`PEEK`.
4. Si `seleccionMapa != null` $\rightarrow$ deseleccionar pin.

- [ ] **Step 4: Verificar compilación y tests**

Run: `cmd.exe /c gradlew.bat :composeApp:testDebugUnitTest && cmd.exe /c gradlew.bat :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt
git commit -m "feat(ui): refactorizar GasolinerasScreen al modelo continuo estilo Google Maps"
```

---

### Task 6: Actualización de `App.kt` Shell y Navegación Secundaría

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt`

- [ ] **Step 1: Eliminar la barra de navegación inferior fija del Scaffold raíz**

La pantalla principal `DESTINO_EXPLORAR` ahora es la base estilo Google Maps con mapa continuo y FAB menú.

- [ ] **Step 2: Conectar las herramientas secundarias desde el FAB Menú**

- Al tocar *Mi Coche* en el FAB $\rightarrow$ navegar a `DestinoNav.COCHE.ruta` (`MiCocheScreen`).
- Al tocar *En mi ruta* en el FAB $\rightarrow$ navegar a `DestinoNav.RUTA.ruta` (`RutaScreen`).
- Al tocar *Favoritas* en el FAB $\rightarrow$ navegar a `DestinoNav.FAVORITAS.ruta` (`FavoritasScreen`).
- Al tocar *Ajustes* en el FAB $\rightarrow$ abrir `AjustesSheet`.

- [ ] **Step 3: Preservar adaptabilidad en tablets (`DosPaneles`)**

Para pantallas grandes (`maxWidth >= 840.dp`), conservar `DosPaneles` con lista a la izquierda y `ContenidoDetalleGasolinera` permanente a la derecha.

- [ ] **Step 4: Compilar y verificar**

Run: `cmd.exe /c gradlew.bat :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt
git commit -m "feat(nav): conectar herramientas secundarias desde el FAB menu y despejar shell de navegacion"
```

---

### Task 7: Verificación Completa, Accesibilidad y Suite de Tests

**Files:**
- All modified files

- [ ] **Step 1: Ejecutar la suite completa de tests unitarios**

Run: `cmd.exe /c gradlew.bat testDebugUnitTest`
Expected: ALL TESTS PASS.

- [ ] **Step 2: Verificar compilación completa de la aplicación**

Run: `cmd.exe /c gradlew.bat :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit final de integración**

```bash
git commit --allow-empty -m "chore: verificacion integral de modelo Google Maps completada"
```
