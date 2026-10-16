# Fase 1 — Arreglos de mapa, sheet y FAB: Implementation Plan

> **For agentic workers:** Use `mobiai-mobile-executing-plans-with-subagents` (recommended) or `mobiai-mobile-executing-plans` to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Corregir los fallos P0/P1 de la pantalla principal (ficha duplicada, FAB tapado, insets, cabecera del sheet, mapa que salta) y aplicar las decisiones del grill: ficha dentro del sheet, arranque en HALF, "Buscar en esta zona", FAB M3 con GLP y movimiento `standard()`.

**Architecture:** Todo ocurre en la pantalla Explorar (`GasolinerasScreen`) y sus componentes. El sheet de 3 anclajes conserva su API, pero se corrige el alto y se le da un peek dinámico. El FAB y el botón de recentrar se pintan **encima** del sheet y siguen su offset (leído en fase de layout). El ViewModel gana una `zona` opcional que sustituye a la ubicación como centro de búsqueda. El mapa Android avisa cuando el usuario mueve la cámara y encuadra respetando el hueco visible.

**Tech Stack:** Kotlin 2.4.21, Compose Multiplatform 1.12.1, material3 1.12.0-alpha03 (Expressive), osmdroid 6.1.20 (Android), MapKit (iOS), kotlin.test.

**Platform:** KMP (Android + iOS). La lógica nueva va en `commonMain`. Solo el mapa tiene trabajo por plataforma: Android completo; iOS acepta los parámetros nuevos sin implementarlos (su mapa ya era "versión básica").

**Fuera de alcance (planes siguientes):** tarjeta nueva, logos y pines con logo (Fase 2); buscador de lugares (Fase 3).

---

## Mapa de archivos

| Archivo | Cambio |
|---|---|
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/theme/Tema.kt` | `MotionScheme.standard()` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/BottomSheet3Anclajes.kt` | Alto corregido y helper `desplazamientoVisual` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/MenuFabExpressive.kt` | Reescrito sobre `FloatingActionButtonMenu`, con GLP, y `ScrimMenu` aparte |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/Reloj.kt` | **Nuevo**: `rememberMinutoActual()` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/format/Formatos.kt` | `resumenResultados()` + `AmbitoResumen` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/Zona.kt` | **Nuevo**: `centroEfectivo()`, `esZonaNueva()` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/Filtros.kt` | `GasolinerasUiState.zona` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasViewModel.kt` | Flujo `zona`, `onBuscarEnZona`, `onVolverAMiUbicacion` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt` | Ficha única, peek dinámico, insets, cabecera, FAB encima, pill de zona, recentrar |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt` | Pasar `fichaEnSheet` y `onGlp` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/platform/Plataforma.kt` | `expect MapaGasolineras`: `onCamaraMovidaPorUsuario`, `peticionCentrarUsuario` |
| `composeApp/src/androidMain/kotlin/com/example/gasolineras/platform/MapaGasolineras.android.kt` | Listener de cámara, encuadre con hueco, sin re-encuadre por GPS |
| `composeApp/src/iosMain/kotlin/com/example/gasolineras/platform/Extras.ios.kt` | Firma nueva (sin implementar) |
| Tests: `commonTest/.../ui/componentes/BottomSheetAnclajesTest.kt`, `commonTest/.../ui/format/FormatosTest.kt`, `commonTest/.../ui/list/ZonaTest.kt` (nuevo) | — |

**Dependencias:** T1 → T2 → T3 → T4 → T5 → T6 → T7 → T8 → T9. Casi todas tocan `GasolinerasScreen.kt`, así que van **en serie** (no hay paralelismo sin colisiones). La única pieza paralelizable es T6 (ViewModel + `Zona.kt`), que puede ir a la vez que T7 Android si hiciera falta.

**Comandos** (convención del repo):
- Tests: `cmd.exe /c gradlew.bat :composeApp:testDebugUnitTest`
- Build: `cmd.exe /c gradlew.bat :composeApp:assembleDebug`

---

### Task 1: MotionScheme standard y specs del tema

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/theme/Tema.kt` (llamada a `DynamicMaterialExpressiveTheme`)
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt:164` y `:342-347`

- [ ] **Step 1: Cambiar el esquema global**

En `Tema.kt`:
```kotlin
        // Standard en el uso diario (sin rebote, <300 ms); expressive solo donde se pide expresamente.
        motionScheme = MotionScheme.standard(),
```

- [ ] **Step 2: El sheet usa el spec del tema en vez del spring a mano**

En `GasolinerasScreen.kt`, sustituir la creación del estado del sheet:
```kotlin
    val motion = MaterialTheme.motionScheme
    // Arranque en HALF: la lista de las más baratas responde a "¿dónde echo?" sin tocar nada.
    val sheetState = rememberBottomSheet3AnclajesState(
        initialValue = AnclajeSheet.HALF,
        animationSpec = motion.defaultSpatialSpec()
    )
```

- [ ] **Step 3: Crossfade lista ↔ ficha con effects**

En el `AnimatedContent` del sheet:
```kotlin
                transitionSpec = {
                    fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                }
```
Quitar el import de `tween` si deja de usarse.

- [ ] **Step 4: Compilar**

Run: `cmd.exe /c gradlew.bat :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/theme/Tema.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt
git commit -m "feat(motion): MotionScheme standard global y sheet arrancando en HALF"
```

---

### Task 2: Una sola ficha (dentro del sheet)

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt:131-147` (firma), `:369-405` (callbacks)
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt` (`Lista`, `DosPaneles`, `Navegacion`)

- [ ] **Step 1: Parámetro `fichaEnSheet`**

En la firma de `GasolinerasScreen`, después de `onGasolineraClick`:
```kotlin
    /** true (móvil): la ficha se abre dentro del sheet. false (dos paneles): se delega en [onGasolineraClick]. */
    fichaEnSheet: Boolean = true,
```

- [ ] **Step 2: Función única para abrir la ficha**

Justo después de `fun pedirUbicacion()`:
```kotlin
    fun abrirFicha(id: String) {
        seleccionMapa = id
        if (fichaEnSheet) {
            verDetalleCompleto = true
            coroutineScope.launch {
                if (sheetState.currentValue == AnclajeSheet.PEEK) sheetState.animateTo(AnclajeSheet.HALF)
            }
        } else {
            onGasolineraClick(id)
        }
    }
```

- [ ] **Step 3: Usarla en el sheet**

En la llamada a `ContenidoSheetGasolineras`, sustituir los dos lambdas largos por:
```kotlin
                        onVerFicha = ::abrirFicha,
                        onGasolineraClick = ::abrirFicha,
```
(Si el compilador no acepta la referencia a una función local, usar `onVerFicha = { abrirFicha(it) }`.)

- [ ] **Step 4: App.kt pasa el modo**

En `Lista(...)`, añadir el parámetro `fichaEnSheet: Boolean` y reenviarlo a `GasolinerasScreen(fichaEnSheet = fichaEnSheet, ...)`.
- En `DosPaneles`: `Lista(viewModel, deps, ajustes, ajustesViewModel, { seleccion = it }, onAbrirAjustes, onHerramienta, fichaEnSheet = false)`
- En la rama móvil de `Navegacion`: `Lista(viewModel, deps, ajustes, ajustesViewModel, abrirFicha, onAbrirAjustes, abrirHerramienta, fichaEnSheet = true)`

La ruta `detalle/{id}` se queda para Ruta, Favoritas y GLP (llegan desde otras pantallas).

- [ ] **Step 5: Compilar y comprobar a mano**

Run: `cmd.exe /c gradlew.bat :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL. En el emulador (Task 9): al tocar una tarjeta, la ficha sale en el sheet y **no** se abre una pantalla nueva; atrás vuelve a la lista.

- [ ] **Step 6: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt
git commit -m "fix(ficha): abrir la ficha solo en el sheet en movil y solo en el panel derecho en tablet"
```

---

### Task 3: Sheet con el alto correcto, peek dinámico e insets

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/BottomSheet3Anclajes.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt`
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/componentes/BottomSheetAnclajesTest.kt`

- [ ] **Step 1: Test que falla**

Añadir a `BottomSheetAnclajesTest`:
```kotlin
    @Test
    fun desplazamientoVisualRestaLaZonaDeLaCabecera() {
        // El sheet mide (altoTotal - yExpanded): en EXPANDED su borde superior queda en yExpanded.
        assertEquals(0, desplazamientoVisual(offsetAnclaje = 150f, yExpanded = 150f))
        assertEquals(350, desplazamientoVisual(offsetAnclaje = 500f, yExpanded = 150f))
        assertEquals(0, desplazamientoVisual(offsetAnclaje = 100f, yExpanded = 150f))
    }
```

- [ ] **Step 2: Ejecutar y ver que falla**

Run: `cmd.exe /c gradlew.bat :composeApp:testDebugUnitTest --tests "com.example.gasolineras.ui.componentes.BottomSheetAnclajesTest"`
Expected: FAIL (`Unresolved reference: desplazamientoVisual`)

- [ ] **Step 3: Helper y alto corregido**

En `BottomSheet3Anclajes.kt`, debajo de `calcularAnclajesSheet`:
```kotlin
/**
 * El sheet mide (altoTotal - yExpanded) y se coloca pegado abajo; el offset de los anclajes se mide
 * desde arriba de la pantalla, así que el desplazamiento visual es la diferencia.
 */
internal fun desplazamientoVisual(offsetAnclaje: Float, yExpanded: Float): Int =
    (offsetAnclaje - yExpanded).roundToInt().coerceAtLeast(0)
```
Dentro de `BottomSheet3Anclajes`, sustituir el `LaunchedEffect` y el modificador de la `Surface`:
```kotlin
    val anclajes = remember(totalPx, peekPx, topBarPx) { calcularAnclajesSheet(totalPx, peekPx, topBarPx) }
    val yExpanded = anclajes.positionOf(AnclajeSheet.EXPANDED)
    LaunchedEffect(anclajes) { estado.updateAnchors(anclajes) }
```
```kotlin
        modifier = modifier
            .fillMaxWidth()
            // Antes medía altoTotal: en EXPANDED los últimos yExpanded px quedaban fuera de pantalla.
            .height(with(density) { (totalPx - yExpanded).toDp() })
            .offset {
                val y = if (estado.anchors.size > 0) estado.requireOffset() else totalPx - peekPx
                IntOffset(0, desplazamientoVisual(y, yExpanded))
            }
            .anchoredDraggable(estado, Orientation.Vertical)
            .nestedScroll(nestedScrollConnection)
```

- [ ] **Step 4: El test pasa**

Run: `cmd.exe /c gradlew.bat :composeApp:testDebugUnitTest --tests "com.example.gasolineras.ui.componentes.BottomSheetAnclajesTest"`
Expected: PASS (3 tests)

- [ ] **Step 5: Peek dinámico + insets en GasolinerasScreen**

Constantes al principio del archivo (debajo de `enum class Herramienta`):
```kotlin
/** Asa del sheet: 10 dp + 4 dp + 10 dp. */
private val ALTO_ASA = 24.dp
/** Fila de resumen ("23 gasolineras cerca · Más barata …"). */
private val ALTO_RESUMEN = 72.dp
```
Estado nuevo, junto a `altoCabecera`:
```kotlin
    var altoTarjetaSeleccion by remember { mutableStateOf(0.dp) }
```
Antes de `BoxWithConstraints`:
```kotlin
    val insetNav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val mostrandoTarjeta = seleccionMapa != null && !verDetalleCompleto
    // Con una estación seleccionada el peek crece hasta su tarjeta (como Google Maps): nada recortado.
    val altoPeek = ALTO_ASA + insetNav +
        if (mostrandoTarjeta && altoTarjetaSeleccion > 0.dp) altoTarjetaSeleccion else ALTO_RESUMEN
```
- `BottomSheet3Anclajes(altoPeek = altoPeek, …)`
- En `ContenidoSheetGasolineras` añadir el parámetro `onAltoTarjeta: (Dp) -> Unit` y, en la `Column` del modo seleccionado: `.onSizeChanged { onAltoTarjeta(with(density) { it.height.toDp() }) }` (con `val density = LocalDensity.current` dentro). Desde la pantalla: `onAltoTarjeta = { altoTarjetaSeleccion = it }`.
- En la `ListaPaginada` del sheet: `contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp + insetNav)`. Añadir el parámetro `insetNav: Dp` a `ContenidoSheetGasolineras`.
- Snackbar: `.padding(bottom = altoPeek + 8.dp)`.

Al tocar un pin, la tarjeta debe quedar visible: en `onPuntoClick`:
```kotlin
            onPuntoClick = { id ->
                seleccionMapa = id
                verDetalleCompleto = false
                haptica.seleccion()
                coroutineScope.launch { sheetState.animateTo(AnclajeSheet.PEEK) }
            },
```
Imports: `androidx.compose.foundation.layout.WindowInsets`, `navigationBars`, `asPaddingValues`.

> **Riesgo conocido:** `updateAnchors` salta (sin animar) al cambiar el alto del peek. Revisarlo en la Task 9; si molesta, animarlo en la Fase 2.

- [ ] **Step 6: Compilar**

Run: `cmd.exe /c gradlew.bat :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 7: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/BottomSheet3Anclajes.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/componentes/BottomSheetAnclajesTest.kt
git commit -m "fix(sheet): alto real en EXPANDED, peek que crece con la tarjeta e insets de navegacion"
```

---

### Task 4: Cabecera del sheet sin aplastar + plurales + error humano

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/format/Formatos.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt:519-579`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/Filtros.kt:48-66`
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/format/FormatosTest.kt`

- [ ] **Step 0: Campo `zona` en el UiState (lo usa la cabecera; la Task 6 lo rellena)**

En `GasolinerasUiState`:
```kotlin
    /** Centro elegido con "Buscar en esta zona"; null = alrededor del usuario. */
    val zona: PuntoGeo? = null,
```
Import `com.example.gasolineras.domain.util.PuntoGeo`.

- [ ] **Step 1: Test que falla**

Añadir a `FormatosTest`:
```kotlin
    @Test
    fun resumenResultadosConcuerdaEnNumeroYUsaMiles() {
        assertEquals("Sin gasolineras cerca", resumenResultados(0, AmbitoResumen.CERCA))
        assertEquals("1 gasolinera cerca", resumenResultados(1, AmbitoResumen.CERCA))
        assertEquals("23 gasolineras en esta zona", resumenResultados(23, AmbitoResumen.ZONA))
        assertEquals("12.034 gasolineras en España", resumenResultados(12034, AmbitoResumen.ESPANA))
    }
```

- [ ] **Step 2: Ejecutar y ver que falla**

Run: `cmd.exe /c gradlew.bat :composeApp:testDebugUnitTest --tests "com.example.gasolineras.ui.format.FormatosTest"`
Expected: FAIL (`Unresolved reference: resumenResultados`)

- [ ] **Step 3: Implementar en Formatos.kt**
```kotlin
enum class AmbitoResumen(val texto: String) {
    CERCA("cerca"),
    ZONA("en esta zona"),
    ESPANA("en España")
}

/** "1 gasolinera cerca", "12.034 gasolineras en España". */
fun resumenResultados(n: Int, ambito: AmbitoResumen): String = when (n) {
    0 -> "Sin gasolineras ${ambito.texto}"
    1 -> "1 gasolinera ${ambito.texto}"
    else -> "${conMiles(n)} gasolineras ${ambito.texto}"
}

private fun conMiles(n: Int): String = n.toString().reversed().chunked(3).joinToString(".").reversed()
```

- [ ] **Step 4: El test pasa**

Run: `cmd.exe /c gradlew.bat :composeApp:testDebugUnitTest --tests "com.example.gasolineras.ui.format.FormatosTest"`
Expected: PASS

- [ ] **Step 5: Nueva cabecera del sheet**

En `ContenidoSheetGasolineras`, quitar el parámetro `onAbrirFiltros` (los filtros ya están en el buscador) y sustituir la `Row` de cabecera por:
```kotlin
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    val ambito = when {
                        state.zona != null -> AmbitoResumen.ZONA
                        state.ubicacion is EstadoUbicacion.Disponible -> AmbitoResumen.CERCA
                        else -> AmbitoResumen.ESPANA
                    }
                    Text(
                        resumenResultados(state.resultados.size, ambito),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    state.precioBarato?.let {
                        Text(
                            "Más barata: ${formatearPrecio(it)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                SelectorOrden(orden = state.filtros.orden, onOrdenChange = onOrdenChange)
            }
```
Composable nuevo en el mismo archivo (sección `// --- orden`):
```kotlin
@Composable
private fun SelectorOrden(orden: Orden, onOrdenChange: (Orden) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = false,
            onClick = { abierto = true },
            label = { Text(orden.etiqueta) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null, Modifier.size(18.dp)) },
            shape = CircleShape,
            modifier = Modifier.semantics { contentDescription = "Ordenar: ${orden.etiqueta}" }
        )
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            Orden.entries.forEach { o ->
                DropdownMenuItem(
                    text = { Text(o.etiqueta) },
                    leadingIcon = { if (o == orden) Icon(Icons.Filled.Check, contentDescription = null) },
                    onClick = {
                        abierto = false
                        if (o != orden) onOrdenChange(o)
                    }
                )
            }
        }
    }
}
```
Quitar el `onAbrirFiltros = { mostrarFiltros = true }` de la llamada.

- [ ] **Step 6: Error sin la excepción en crudo**

En la rama de error del `when`:
```kotlin
                state.error != null && state.fecha.isEmpty() -> Mensaje(
                    titulo = "No se pudo descargar el listado",
                    texto = "Comprueba tu conexión e inténtalo de nuevo.",
                    modifier = Modifier.padding(16.dp)
                ) {
                    Button(onClick = onReintentar) { Text("Reintentar") }
                }
```
Imports: `Icons.Filled.ArrowDropDown`, `Icons.Filled.Check`, `androidx.compose.ui.semantics.semantics`, `resumenResultados`, `AmbitoResumen`.

- [ ] **Step 7: Compilar**

Run: `cmd.exe /c gradlew.bat :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 8: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/format/Formatos.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/Filtros.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/format/FormatosTest.kt
git commit -m "fix(sheet): cabecera con selector de orden unico, plurales y error legible"
```


---

### Task 5: FAB M3 encima del sheet, con GLP, scrim y recentrar

**Files:**
- Modify (reescritura): `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/MenuFabExpressive.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt:321-332` y el final del `BoxWithConstraints`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt` (`Lista` → `onHerramienta(Herramienta.GLP)`)

- [ ] **Step 1: Reescribir MenuFabExpressive.kt**
```kotlin
package com.example.gasolineras.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.example.gasolineras.ui.theme.Iconos

private data class AccionMenu(val etiqueta: String, val icono: ImageVector, val onClick: () -> Unit)

/**
 * FAB de herramientas (M3 Expressive). La forma, el icono + → ×, el stagger y la semántica los pone
 * el componente. El atrás del sistema lo gestiona la pantalla (ManejarAtras en cascada).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MenuFabExpressive(
    expandido: Boolean,
    onExpandidoChange: (Boolean) -> Unit,
    onMiCoche: () -> Unit,
    onEnRuta: () -> Unit,
    onFavoritas: () -> Unit,
    onGlp: () -> Unit,
    onAjustes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptica = rememberHaptica()
    // De arriba abajo; lo más usado queda más cerca del FAB.
    val acciones = listOf(
        AccionMenu("Ajustes", Icons.Filled.Settings, onAjustes),
        AccionMenu("¿Me conviene el GLP?", Iconos.Surtidor, onGlp),
        AccionMenu("Mi coche", Iconos.DirectionsCar, onMiCoche),
        AccionMenu("En mi ruta", Iconos.Directions, onEnRuta),
        AccionMenu("Favoritas y alertas", Icons.Filled.Favorite, onFavoritas)
    )
    FloatingActionButtonMenu(
        expanded = expandido,
        modifier = modifier,
        button = {
            ToggleFloatingActionButton(
                checked = expandido,
                onCheckedChange = {
                    haptica.alternar(it)
                    onExpandidoChange(it)
                },
                modifier = Modifier.semantics {
                    contentDescription = "Herramientas"
                    stateDescription = if (expandido) "Abierto" else "Cerrado"
                }
            ) {
                val icono by remember {
                    derivedStateOf { if (checkedProgress > 0.5f) Icons.Filled.Close else Icons.Filled.Add }
                }
                Icon(
                    painter = rememberVectorPainter(icono),
                    contentDescription = null,
                    modifier = Modifier.animateIcon({ checkedProgress })
                )
            }
        }
    ) {
        acciones.forEach { accion ->
            FloatingActionButtonMenuItem(
                onClick = {
                    onExpandidoChange(false)
                    accion.onClick()
                },
                icon = { Icon(accion.icono, contentDescription = null) },
                text = { Text(accion.etiqueta) }
            )
        }
    }
}

/** Atenúa el mapa y el sheet con el menú abierto; tocar fuera lo cierra. */
@Composable
fun ScrimMenu(visible: Boolean, onCerrar: () -> Unit) {
    val motion = MaterialTheme.motionScheme
    val haptica = rememberHaptica()
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(motion.fastEffectsSpec()),
        exit = fadeOut(motion.fastEffectsSpec())
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.32f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    haptica.alternar(false)
                    onCerrar()
                }
                .semantics { contentDescription = "Cerrar herramientas" }
        )
    }
}
```
> Si `animateIcon` no resuelve con ese import en la alpha03, buscarlo con `Grep "fun Modifier.animateIcon"` en el jar de material3 y ajustar el import (en androidx es miembro de `ToggleFloatingActionButtonDefaults`).

- [ ] **Step 2: Mover FAB y scrim detrás del sheet en el orden de dibujo**

En `GasolinerasScreen`, **borrar** el bloque `// 3. FAB Menú …` que hay antes del sheet. Después del `BottomSheet3Anclajes` y antes del `SnackbarHost`, añadir:
```kotlin
        // 5. Scrim y controles flotantes: por ENCIMA del sheet y siguiendo su borde superior.
        ScrimMenu(visible = menuFabExpandido, onCerrar = { menuFabExpandido = false })

        val altoTotalPx = with(density) { altoTotal.toPx() }
        // Por encima de HALF los controles se esconden (como el botón de ubicación en Google Maps).
        val controlesVisibles by remember {
            derivedStateOf {
                val a = sheetState.anchors
                a.size > 0 && !sheetState.offset.isNaN() &&
                    sheetState.offset >= a.positionOf(AnclajeSheet.HALF) - 1f
            }
        }
        AnimatedVisibility(
            visible = controlesVisibles || menuFabExpandido,
            enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(initialScale = 0.92f, animationSpec = motion.fastSpatialSpec()),
            exit = fadeOut(motion.fastEffectsSpec()),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                // Se lee en fase de layout: seguir al sheet no recompone en cada frame.
                .offset {
                    val y = sheetState.offset
                    if (y.isNaN()) IntOffset.Zero else IntOffset(0, (y - altoTotalPx).roundToInt())
                }
                .padding(end = 16.dp, bottom = 16.dp)
        ) {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AnimatedVisibility(visible = !menuFabExpandido) {
                    SmallFloatingActionButton(
                        onClick = ::recentrar,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Icon(Iconos.MyLocation, contentDescription = "Centrar en mi ubicación")
                    }
                }
                MenuFabExpressive(
                    expandido = menuFabExpandido,
                    onExpandidoChange = { abrir ->
                        menuFabExpandido = abrir
                        // Con el sheet en HALF el menú no cabe hacia arriba: se baja el sheet antes.
                        if (abrir && sheetState.currentValue != AnclajeSheet.PEEK) {
                            coroutineScope.launch { sheetState.animateTo(AnclajeSheet.PEEK) }
                        }
                    },
                    onMiCoche = onMiCoche,
                    onEnRuta = onEnRuta,
                    onFavoritas = onFavoritas,
                    onGlp = { onHerramienta(Herramienta.GLP) },
                    onAjustes = { if (onAbrirAjustes != null) onAbrirAjustes() else mostrarAjustes = true }
                )
            }
        }
```
Función `recentrar` (junto a `abrirFicha`). Por ahora solo pide la ubicación; la Task 7 la completa:
```kotlin
    fun recentrar() {
        haptica.seleccion()
        if (state.ubicacion !is EstadoUbicacion.Disponible) pedirUbicacion()
    }
```
Imports: `SmallFloatingActionButton`, `scaleIn`, `derivedStateOf`, `IntOffset`, `offset`, `kotlin.math.roundToInt`, `ScrimMenu`.

- [ ] **Step 3: Compilar**

Run: `cmd.exe /c gradlew.bat :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/MenuFabExpressive.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt
git commit -m "fix(fab): FloatingActionButtonMenu encima del sheet, con GLP, scrim y boton de recentrar"
```

---

### Task 6: ViewModel — zona de búsqueda

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/Zona.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasViewModel.kt:61-115`, añadir funciones públicas
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/list/ZonaTest.kt`

- [ ] **Step 1: Comprobar que `GasolinerasUiState.zona` existe** (lo añadió la Task 4, Step 0).

- [ ] **Step 2: Test que falla**

`ZonaTest.kt`:
```kotlin
package com.example.gasolineras.ui.list

import com.example.gasolineras.domain.util.PuntoGeo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ZonaTest {
    private val sol = EstadoUbicacion.Disponible(40.4168, -3.7038)

    @Test
    fun sinZonaElCentroEsElUsuario() {
        assertEquals(sol, centroEfectivo(sol, null))
        assertEquals(EstadoUbicacion.Denegada, centroEfectivo(EstadoUbicacion.Denegada, null))
    }

    @Test
    fun laZonaSustituyeAlUsuarioAunqueNoHayaPermiso() {
        val toledo = PuntoGeo(39.8628, -4.0273)
        assertEquals(EstadoUbicacion.Disponible(39.8628, -4.0273), centroEfectivo(EstadoUbicacion.Denegada, toledo))
    }

    @Test
    fun soloSeOfreceBuscarSiLaCamaraSeAlejaMasDelUmbral() {
        assertFalse(esZonaNueva(sol, PuntoGeo(40.42, -3.70)))      // ~0,4 km
        assertTrue(esZonaNueva(sol, PuntoGeo(39.8628, -4.0273)))   // Toledo, ~65 km
        assertTrue(esZonaNueva(EstadoUbicacion.Denegada, PuntoGeo(40.0, -3.0)))
    }
}
```

- [ ] **Step 3: Ejecutar y ver que falla**

Run: `cmd.exe /c gradlew.bat :composeApp:testDebugUnitTest --tests "com.example.gasolineras.ui.list.ZonaTest"`
Expected: FAIL (`Unresolved reference: centroEfectivo`)

- [ ] **Step 4: Zona.kt**
```kotlin
package com.example.gasolineras.ui.list

import com.example.gasolineras.domain.util.PuntoGeo
import com.example.gasolineras.domain.util.distanciaKm

/** A partir de esta distancia entre el centro actual y la cámara se ofrece "Buscar en esta zona". */
internal const val UMBRAL_ZONA_NUEVA_KM = 2.0

/** Centro de la búsqueda: la zona elegida en el mapa o, si no hay, la ubicación del usuario. */
internal fun centroEfectivo(u: EstadoUbicacion, zona: PuntoGeo?): EstadoUbicacion =
    zona?.let { EstadoUbicacion.Disponible(it.lat, it.lon) } ?: u

internal fun esZonaNueva(centroActual: EstadoUbicacion, camara: PuntoGeo): Boolean {
    val c = centroActual as? EstadoUbicacion.Disponible ?: return true
    return distanciaKm(c.latitud, c.longitud, camara.lat, camara.lon) > UMBRAL_ZONA_NUEVA_KM
}
```
(Comprobar con Grep el paquete de `distanciaKm`: el ViewModel ya la importa.)

- [ ] **Step 5: El test pasa**

Run: `cmd.exe /c gradlew.bat :composeApp:testDebugUnitTest --tests "com.example.gasolineras.ui.list.ZonaTest"`
Expected: PASS

- [ ] **Step 6: Cablear el ViewModel**

Debajo de `private val ubicacion`:
```kotlin
    private val zona = MutableStateFlow<PuntoGeo?>(null)

    /** Desde donde se filtra, se ordena y se descarga: la zona elegida o el usuario. */
    private val centro = combine(ubicacion, zona) { u, z -> centroEfectivo(u, z) }.distinctUntilChanged()
```
- `distancias`: `combine(datos, centro) { d, c -> calcularDistancias(d.gasolineras, c) }`
- `uiState`:
```kotlin
    val uiState: StateFlow<GasolinerasUiState> =
        combine(datos, filtros, busquedaDebounced, centro, distancias) { d, f, b, c, dist ->
            construirUiState(d, f.copy(busqueda = b), c, dist)
        }
            // La UI pinta al usuario en su posición real, no en el centro de la zona.
            .combine(combine(ubicacion, zona, ::Pair)) { s, (u, z) -> s.copy(ubicacion = u, zona = z) }
            .flowOn(Dispatchers.Default)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = GasolinerasUiState(cargando = true)
            )
```
- `alcance`: cambiar `ubicacion,` por `centro,` (primer argumento del `combine`).
- Funciones públicas (sección `// -------------------------------------------------------------- ubicacion`):
```kotlin
    fun onBuscarEnZona(punto: PuntoGeo) {
        zona.value = punto
    }

    fun onVolverAMiUbicacion() {
        zona.value = null
    }
```

- [ ] **Step 7: Todos los tests pasan (incluidos ConstruirUiStateTest y AlcanceTest)**

Run: `cmd.exe /c gradlew.bat :composeApp:testDebugUnitTest`
Expected: BUILD SUCCESSFUL, 0 fallos

- [ ] **Step 8: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/Zona.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasViewModel.kt composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/list/ZonaTest.kt
git commit -m "feat(zona): centro de busqueda elegible desde el mapa en el ViewModel"
```

---

### Task 7: Mapa sin saltos, "Buscar en esta zona" y encuadre con hueco

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/platform/Plataforma.kt:57-73`
- Modify: `composeApp/src/androidMain/kotlin/com/example/gasolineras/platform/MapaGasolineras.android.kt`
- Modify: `composeApp/src/iosMain/kotlin/com/example/gasolineras/platform/Extras.ios.kt:30-39`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt`

- [ ] **Step 1: Ampliar el `expect`**
```kotlin
/**
 * @param ruta vacia si no hay ruta que pintar.
 * @param claveEncuadre cuando cambia, el mapa encuadra todos los puntos (o la ruta). La pantalla
 *   solo la cambia al llegar los primeros datos; filtros y búsqueda NO reencuadran.
 * @param onCamaraMovidaPorUsuario centro de la cámara tras un gesto del usuario (no tras un encuadre).
 * @param peticionCentrarUsuario cada incremento centra la cámara en [usuario].
 */
@Composable
expect fun MapaGasolineras(
    puntos: List<PuntoMapa>,
    usuario: Pair<Double, Double>?,
    ruta: List<PuntoGeo>,
    seleccionado: String?,
    onPuntoClick: (String) -> Unit,
    claveEncuadre: Any?,
    /** Zona tapada por la interfaz de encima (la atribucion del mapa se coloca dentro). */
    contentPadding: PaddingValues = PaddingValues(),
    onCamaraMovidaPorUsuario: (PuntoGeo) -> Unit = {},
    peticionCentrarUsuario: Int = 0,
    modifier: Modifier = Modifier
)
```
`RutaScreen` no cambia (usa los valores por defecto).

- [ ] **Step 2: iOS acepta la firma**

En `Extras.ios.kt`, añadir los dos parámetros al `actual` (sin valores por defecto) y ampliar el KDoc existente: `Pendiente en iOS: onCamaraMovidaPorUsuario y peticionCentrarUsuario.` Sin más cambios.

- [ ] **Step 3: Android — saber si la cámara la movió el usuario**

En `MapaGasolineras.android.kt`, dentro del `actual fun`, después de crear `mapView`:
```kotlin
    /** Distingue gestos del usuario de los encuadres hechos por código (que también emiten scroll/zoom). */
    val control = remember { object { var ultimoToque = 0L; var ignorarHasta = 0L } }
    val onCamara by rememberUpdatedState(onCamaraMovidaPorUsuario)

    DisposableEffect(mapView) {
        @SuppressLint("ClickableViewAccessibility")
        val tactil = View.OnTouchListener { _, _ ->
            control.ultimoToque = SystemClock.uptimeMillis()
            false // no consume: osmdroid sigue gestionando el gesto
        }
        mapView.setOnTouchListener(tactil)
        val oyente = DelayedMapListener(object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean = avisar()
            override fun onZoom(event: ZoomEvent?): Boolean = avisar()
            private fun avisar(): Boolean {
                val ahora = SystemClock.uptimeMillis()
                if (ahora - control.ultimoToque < 3_000 && ahora > control.ignorarHasta) {
                    val c = mapView.mapCenter
                    onCamara(PuntoGeo(c.latitude, c.longitude))
                }
                return false
            }
        }, 400)
        mapView.addMapListener(oyente)
        onDispose {
            mapView.removeMapListener(oyente)
            mapView.setOnTouchListener(null)
        }
    }
```
Imports: `android.annotation.SuppressLint`, `android.os.SystemClock`, `android.view.View`, `org.osmdroid.events.DelayedMapListener`, `org.osmdroid.events.MapListener`, `org.osmdroid.events.ScrollEvent`, `org.osmdroid.events.ZoomEvent`, `androidx.compose.runtime.rememberUpdatedState`, `androidx.compose.runtime.DisposableEffect`.

- [ ] **Step 4: Android — hueco visible con `setMapCenterOffset`**

```kotlin
    val density = LocalDensity.current
    val supPx = with(density) { contentPadding.calculateTopPadding().roundToPx() }
    val infPx = with(density) { contentPadding.calculateBottomPadding().roundToPx() }
    // El "centro" del mapa pasa a ser el centro del hueco entre la cabecera y el sheet.
    LaunchedEffect(supPx, infPx) {
        mapView.setMapCenterOffset(0, (supPx - infPx) / 2)
        mapView.invalidate()
    }
    /** El encuadre debe caber en el hueco, no en toda la vista. */
    fun escalaHueco(): Float {
        val h = mapView.height.takeIf { it > 0 } ?: return 1f
        val hueco = (h - supPx - infPx).coerceAtLeast(h / 4)
        return (h.toFloat() / hueco).coerceIn(1f, 4f)
    }
```
Verificación del signo (Task 9): con una estación seleccionada y el sheet en HALF, el pin debe quedar en la mitad visible de arriba. Si queda más abajo, cambiar a `(infPx - supPx) / 2`.

- [ ] **Step 5: Android — el encuadre de la selección ya no depende del GPS**

Sustituir el `LaunchedEffect(seleccionado, usuario, puntos.isNotEmpty())` por:
```kotlin
    val usuarioActual by rememberUpdatedState(usuario)
    LaunchedEffect(seleccionado, puntos.isNotEmpty(), infPx) {
        val indice = puntos.indexOfFirst { it.id == seleccionado }
        capas[1]?.setSelectedPoint(indice.takeIf { it >= 0 })
        if (indice < 0) { mapView.invalidate(); return@LaunchedEffect }
        val p = puntos[indice]
        val ptEstacion = GeoPoint(p.lat, p.lon)
        val encuadrar = {
            control.ignorarHasta = SystemClock.uptimeMillis() + 2_000
            val u = usuarioActual
            if (u != null) {
                val box = BoundingBox.fromGeoPoints(listOf(ptEstacion, GeoPoint(u.first, u.second)))
                    .increaseByScale(1.4f * escalaHueco())
                mapView.zoomToBoundingBox(box, true, 0, 16.0, null)
            } else {
                mapView.controller.animateTo(ptEstacion, 15.5, null)
            }
            mapView.invalidate()
        }
        if (mapView.width > 0) encuadrar() else mapView.addOnFirstLayoutListener { _, _, _, _, _ -> encuadrar() }
    }
```
En el `LaunchedEffect(claveEncuadre)`, al principio de `encuadrar`, añadir `control.ignorarHasta = SystemClock.uptimeMillis() + 2_000` y cambiar `increaseByScale(1.25f)` por `increaseByScale(1.25f * escalaHueco())`.

- [ ] **Step 6: Android — centrar en el usuario a petición**
```kotlin
    LaunchedEffect(peticionCentrarUsuario) {
        val u = usuarioActual ?: return@LaunchedEffect
        if (peticionCentrarUsuario == 0) return@LaunchedEffect
        control.ignorarHasta = SystemClock.uptimeMillis() + 2_000
        mapView.controller.animateTo(GeoPoint(u.first, u.second), 14.5, null)
    }
```

- [ ] **Step 7: Pantalla — clave de encuadre estable, hueco real, pill y recentrar**

En `GasolinerasScreen`:
```kotlin
    var peticionCentrar by rememberSaveable { mutableStateOf(0) }
    var zonaPendiente by remember { mutableStateOf<PuntoGeo?>(null) }
```
Dentro del `BoxWithConstraints`, antes del mapa:
```kotlin
        // Hueco que tapa el sheet en el anclaje al que va (cambia por anclaje, no por frame).
        val altoTotalPx = with(density) { altoTotal.toPx() }
        val inferiorMapa by remember(altoTotalPx, altoPeek) {
            derivedStateOf {
                val a = sheetState.anchors
                if (a.size == 0) altoPeek
                else with(density) { (altoTotalPx - a.positionOf(sheetState.targetValue)).toDp() }
            }
        }
```
(Esto sustituye al `val altoTotalPx` de la Task 5: dejar solo una declaración, aquí.)

Llamada al mapa:
```kotlin
            claveEncuadre = Pair(posicion != null, puntos.isNotEmpty()),
            contentPadding = PaddingValues(top = altoCabecera + 16.dp, bottom = inferiorMapa),
            onCamaraMovidaPorUsuario = { camara ->
                zonaPendiente = camara.takeIf { esZonaNueva(centroEfectivo(state.ubicacion, state.zona), it) }
            },
            peticionCentrarUsuario = peticionCentrar,
```
Pill flotante, **fuera** de la `Column` de cabecera (para no cambiar `altoCabecera` y mover el mapa), justo después de ella:
```kotlin
        AnimatedVisibility(
            visible = zonaPendiente != null,
            enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(initialScale = 0.92f, animationSpec = motion.fastSpatialSpec()),
            exit = fadeOut(motion.fastEffectsSpec()),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = altoCabecera + 8.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    zonaPendiente?.let(viewModel::onBuscarEnZona)
                    zonaPendiente = null
                    seleccionMapa = null
                    verDetalleCompleto = false
                },
                shape = CircleShape,
                elevation = ButtonDefaults.filledTonalButtonElevation(defaultElevation = 3.dp)
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Buscar en esta zona")
            }
        }
```
> `altoCabecera` incluye `statusBarsPadding` dentro de la Column medida, pero no el inset en sí. Si la pill queda bajo la barra de estado, envolverla en `.statusBarsPadding()` antes del `padding(top = …)`.

Completar `recentrar()`:
```kotlin
    fun recentrar() {
        haptica.seleccion()
        zonaPendiente = null
        if (state.zona != null) viewModel.onVolverAMiUbicacion()
        if (state.ubicacion is EstadoUbicacion.Disponible) peticionCentrar++ else pedirUbicacion()
    }
```
Imports: `PuntoGeo`, `esZonaNueva`, `centroEfectivo`, `ButtonDefaults`.

- [ ] **Step 8: Compilar y tests**

Run: `cmd.exe /c gradlew.bat :composeApp:testDebugUnitTest && cmd.exe /c gradlew.bat :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL en los dos

- [ ] **Step 9: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/platform/Plataforma.kt composeApp/src/androidMain/kotlin/com/example/gasolineras/platform/MapaGasolineras.android.kt composeApp/src/iosMain/kotlin/com/example/gasolineras/platform/Extras.ios.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt
git commit -m "feat(mapa): sin reencuadres por filtros, 'Buscar en esta zona', recentrar y encuadre en el hueco visible"
```

---

### Task 8: Reloj por minuto

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/Reloj.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt:165`

- [ ] **Step 1: Crear Reloj.kt**
```kotlin
package com.example.gasolineras.ui.componentes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private fun ahoraLocal(): LocalDateTime = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())

/** Hora local que cambia al empezar cada minuto: un solo tick por pantalla para "Abierta / Cierra pronto". */
@Composable
fun rememberMinutoActual(): LocalDateTime {
    val minuto by produceState(ahoraLocal()) {
        while (true) {
            val ms = Clock.System.now().toEpochMilliseconds()
            delay(60_000 - ms % 60_000)
            value = ahoraLocal()
        }
    }
    return minuto
}
```

- [ ] **Step 2: Usarlo**

En `GasolinerasScreen`: `val minutoActual = rememberMinutoActual()` (sustituye al `remember { Clock.System.now()… }`). Borrar los imports que se queden sin uso.

- [ ] **Step 3: Compilar**

Run: `cmd.exe /c gradlew.bat :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/Reloj.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt
git commit -m "fix(apertura): estado de apertura que se actualiza cada minuto"
```

---

### Task 9: Verificación en emulador (Pixel_9a)

> **Requiere OK del usuario:** el emulador tiene una build del 13/10 firmada con otra clave. Para instalar hay que hacer `adb uninstall com.example.gasolineras`, que **borra los datos de la app en el emulador** (favoritas, coche, repostajes).

- [ ] **Step 1: Instalar**
```bash
adb uninstall com.example.gasolineras
adb install composeApp/build/outputs/apk/debug/composeApp-debug.apk
adb shell pm grant com.example.gasolineras android.permission.ACCESS_FINE_LOCATION
adb emu geo fix -3.7038 40.4168
```

- [ ] **Step 2: Checklist (con una captura por punto)**

| # | Comprobación | Esperado |
|---|---|---|
| 1 | Abrir la app | Sheet en HALF con la lista; FAB y recentrar visibles sobre el borde del sheet |
| 2 | Tocar una tarjeta | Ficha en el sheet, **sin** pantalla nueva; atrás vuelve a la lista |
| 3 | Tocar un pin | El sheet baja a peek con la tarjeta completa (sin recortar); el pin queda en el hueco visible |
| 4 | Abrir el FAB desde HALF | El sheet baja a PEEK, el menú cabe, scrim encima del sheet, + → ×, 5 acciones incluida GLP |
| 5 | Arrastrar el sheet a EXPANDED | FAB oculto; el último ítem de la lista se alcanza |
| 6 | Escribir en el buscador / cambiar combustible / cambiar orden | El mapa **no** se mueve |
| 7 | Mover el mapa unos 5 km | Aparece "Buscar en esta zona" → la lista dice "N gasolineras en esta zona" |
| 8 | Pulsar recentrar | Vuelve a "cerca", la cámara va al usuario y desaparece la pill |
| 9 | Ajustes > Sistema > navegación con 3 botones | Peek, FAB y snackbar por encima de la barra |
| 10 | Pantalla de 360 dp (`adb shell wm size 1080x2400` + `wm density 480`) y fuente al 200 % | Cabecera del sheet en una línea con elipsis; la tarjeta seleccionada se ve entera |
| 11 | Tema oscuro | Scrim y controles legibles |
| 12 | Opciones de desarrollador > escala de animación 0 | Todo funciona sin animaciones |

Restaurar después: `adb shell wm size reset` y `adb shell wm density reset`.

- [ ] **Step 3: Anotar los riesgos observados**

Apuntar en `docs/designs/2026-10-16-auditoria-grill-ui.md` (sección nueva "Verificación fase 1") si el peek salta al cambiar de alto y qué signo de `setMapCenterOffset` ha funcionado.

- [ ] **Step 4: Commit**
```bash
git add docs/designs/2026-10-16-auditoria-grill-ui.md
git commit -m "docs: resultados de verificacion de la fase 1"
```

---

## Cobertura de la auditoría

| Hallazgo | Task |
|---|---|
| Ficha doble | T2 |
| FAB tapado y scrim debajo | T5 |
| Insets | T3 |
| Cabecera aplastada y filtros duplicados | T4 |
| Pin recortado en peek | T3 |
| El mapa salta con filtros y búsqueda | T7 |
| Encuadre ignora el padding | T7 |
| Sin botón de recentrar | T5 + T7 |
| Final de la lista inalcanzable en EXPANDED | T3 |
| `minutoActual` congelado | T8 |
| `expressive()` global | T1 |
| FAB hecho a mano | T5 |
| GLP inaccesible | T5 |
| Error en crudo | T4 |
| Chip de provincia, `DestinoNav` muerto | Fase 2 (tarjeta) y fase de barra inferior |

## Siguientes planes (se escriben al cerrar la Fase 1)

- **Fase 2 — Tarjeta, logos y pines:** jerarquía "precio/L grande + Llenar X €", apertura viva, ahorro como texto (≥ 0,03 €), `ImageVector` de unas 15 marcas con monograma de respaldo, pines con píldora coloreada y logo pequeño.
- **Fase 3 — Buscador de lugares + gasolineras:** proveedor de geocoding pendiente de confirmar (ver la pregunta abierta en el chat). Reutiliza `onBuscarEnZona` de la Task 6.
