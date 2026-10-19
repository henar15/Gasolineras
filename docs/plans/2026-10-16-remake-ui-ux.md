# Remake UI/UX GasolinerasKMP Implementation Plan

> **For agentic workers:** Use `mobiai-mobile-executing-plans-with-subagents` (recommended) or `mobiai-mobile-executing-plans` to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Reestructurar la interfaz y experiencia de usuario de GasolinerasKMP con un shell de 4 destinos (Explorar, Ruta, Mi Coche, Favoritas), tarjeta expresiva con apertura y ahorro en tiempo real, píldora flotante inferior para alternar lista/mapa, dashboard del vehículo con alta ergonómica de repostajes por importe ("eché 50 €"), y transiciones espaciales fluidas bajo las directrices de `compose-ui-feel` (Material 3 Expressive + Emil Kowalski).

**Architecture:** M3 Expressive `MotionScheme.standard()` como base con `fastSpatialSpec` (~140 ms) para acciones frecuentes. Navegación en `App.kt` con barra inferior persistente (`saveState`/`restoreState`), carril adaptativo (`NavigationRail`) para tablets, y `AjustesSheet` centralizado en el nivel raíz. Pre-cálculo de medias provinciales en `GasolinerasViewModel` para evitar trabajo en composición de tarjetas.

**Tech Stack:** Kotlin Multiplatform, Compose Multiplatform 1.12.1, Material 3 1.12.0-alpha03, MaterialKolor 5.0.1, Haze 2.0.1.

**Platform:** Android & iOS (KMP).

---

### Task 1: Iconografía de Coche y Medias Provinciales en ViewModel

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/theme/Iconos.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasViewModel.kt`
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/list/ConstruirUiStateTest.kt`

- [ ] **Step 1: Escribir test para pre-cálculo de medias provinciales en el UiState**

Añadir test en `ConstruirUiStateTest.kt`:
```kotlin
@Test
fun `uiState incluye mapa de medias provinciales para el combustible seleccionado`() {
    val g1 = testGasolinera(id = "1", idProvincia = "28", precioGasolina95 = 1.40)
    val g2 = testGasolinera(id = "2", idProvincia = "28", precioGasolina95 = 1.60)
    val state = construirUiState(
        gasolineras = listOf(g1, g2),
        filtros = Filtros(combustible = Combustible.GASOLINA_95),
        ubicacion = EstadoUbicacion.Desconocida
    )
    val media28 = state.mediasProvinciales["28"]
    assertNotNull(media28)
    assertEquals(1.50, media28.media, 0.001)
}
```

- [ ] **Step 2: Ejecutar test para verificar fallo**

Run: `./gradlew :composeApp:testDebugUnitTest --tests "com.example.gasolineras.ui.list.ConstruirUiStateTest"`
Expected: FAIL (`mediasProvinciales` no existe en `GasolinerasUiState`).

- [ ] **Step 3: Implementar vector `DirectionsCar` y campo `mediasProvinciales`**

1. En `Iconos.kt`, añadir el vector Material `DirectionsCar`:
```kotlin
val DirectionsCar: ImageVector = icono(
    "DirectionsCar",
    "M18.92,6.01C18.72,5.42 18.16,5 17.5,5h-11c-0.66,0 -1.22,0.42 -1.42,1.01L3,12v8c0,0.55 0.45,1 1,1" +
        "h1c0.55,0 1,-0.45 1,-1v-1h12v1c0,0.55 0.45,1 1,1h1c0.55,0 1,-0.45 1,-1v-8l-2.08,-5.99z" +
        "M6.5,16c-0.83,0 -1.5,-0.67 -1.5,-1.5S5.67,13 6.5,13s1.5,0.67 1.5,1.5S7.33,16 6.5,16z" +
        "M17.5,16c-0.83,0 -1.5,-0.67 -1.5,-1.5s0.67,-1.5 1.5,-1.5 1.5,0.67 1.5,1.5 -0.67,1.5 -1.5,1.5z" +
        "M5,11l1.5,-4.5h11L19,11H5z"
)
```

2. En `GasolinerasViewModel.kt`, añadir `val mediasProvinciales: Map<String, MediaProvincial> = emptyMap()` al `GasolinerasUiState`, y rellenarlo en `construirUiState()` agrupando las gasolineras por `idProvincia` con su precio válido para el combustible actual.

- [ ] **Step 4: Ejecutar test para verificar paso**

Run: `./gradlew :composeApp:testDebugUnitTest --tests "com.example.gasolineras.ui.list.ConstruirUiStateTest"`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/theme/Iconos.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasViewModel.kt composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/list/ConstruirUiStateTest.kt
git commit -m "feat: anadir icono de coche y precalculo de medias provinciales en uiState"
```

---

### Task 2: Rediseño de la Tarjeta Expresiva de Gasolinera (`GasolineraCard`)

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/util/Marcas.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt:780-868`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/ListaPaginada.kt`
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/format/FormatosTest.kt`

- [ ] **Step 1: Escribir helper de monograma de marca y su test**

Crear función pura para iniciales de marcas en `domain/util/Marcas.kt`:
```kotlin
fun monogramaMarca(rotulo: String): String {
    val limpio = rotulo.trim().uppercase()
    return when {
        limpio.startsWith("PLENOIL") -> "PL"
        limpio.startsWith("REPSOL") -> "RP"
        limpio.startsWith("CEPSA") || limpio.startsWith("MOEVE") -> "CE"
        limpio.startsWith("BALLENOIL") -> "BA"
        limpio.startsWith("BP") -> "BP"
        limpio.startsWith("SHELL") -> "SH"
        limpio.startsWith("GALP") -> "GA"
        limpio.startsWith("PETROPRIX") -> "PX"
        limpio.length >= 2 -> limpio.take(2)
        limpio.length == 1 -> limpio + "S"
        else -> "GS"
    }
}
```

Test en `FormatosTest.kt`:
```kotlin
@Test
fun `monogramaMarca extrae iniciales representativas de marca`() {
    assertEquals("PL", monogramaMarca("PLENOIL"))
    assertEquals("RP", monogramaMarca("REPSOL"))
    assertEquals("CE", monogramaMarca("CEPSA"))
    assertEquals("BA", monogramaMarca("BALLENOIL"))
    assertEquals("BP", monogramaMarca("BP"))
    assertEquals("SH", monogramaMarca("SHELL"))
    assertEquals("GA", monogramaMarca("GALP"))
}
```

- [ ] **Step 2: Ejecutar test y verificar fallo**

Run: `./gradlew :composeApp:testDebugUnitTest --tests "com.example.gasolineras.ui.format.FormatosTest"`
Expected: FAIL.

- [ ] **Step 3: Implementar `monogramaMarca` y actualizar `GasolineraCard`**

En `GasolinerasScreen.kt`, actualizar `GasolineraCard`:
- Avatar tonal de 34x34 dp con esquinas de 10 dp con el monograma.
- Punto de apertura semántico (`Horario.kt`) en vivo: verde para abierto / 24h, ámbar para cierra en <60 min, rojo para cerrado.
- Micro-badge de ahorro relativo (`"-0.08 €/L vs media"`) si el precio es más barato que `state.mediasProvinciales[g.idProvincia]?.media` en más de 0.01 €/L.
- Conservar `PildoraPrecio` y optimizar semántica para TalkBack.

- [ ] **Step 4: Ejecutar tests**

Run: `./gradlew :composeApp:testDebugUnitTest`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/util/Marcas.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/ composeApp/src/commonTest/kotlin/
git commit -m "feat: actualizar GasolineraCard con monograma, apertura viva y ahorro relativo"
```

---

### Task 3: Shell Global, Barra de 4 Destinos y Centralización de Ajustes en `App.kt`

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt`

- [ ] **Step 1: Centralizar `AjustesSheet` a nivel raíz en `App.kt`**

Declarar `var mostrarAjustes by rememberSaveable { mutableStateOf(false) }` en `App.kt` fuera del `NavHost`, de modo que esté disponible para todas las pantallas y no atrapado en `RUTA_GLP`:
```kotlin
if (mostrarAjustes) {
    AjustesSheet(
        ajustes = ajustes,
        onModoTemaChange = ajustesViewModel::onModoTemaChange,
        onAltoContrasteChange = ajustesViewModel::onAltoContrasteChange,
        onVehiculoChange = ajustesViewModel::onVehiculoChange,
        onCerrar = { mostrarAjustes = false }
    )
}
```

- [ ] **Step 2: Definir enum `DestinoNav` y componente `BarraNavegacionApp` con código explícito**

```kotlin
private enum class DestinoNav(val ruta: String, val etiqueta: String, val icono: ImageVector) {
    EXPLORAR("explorar", "Explorar", Iconos.Surtidor),
    RUTA("ruta", "Ruta", Iconos.Directions),
    COCHE("coche", "Mi Coche", Iconos.DirectionsCar),
    FAVORITAS("favoritas", "Favoritas", Icons.Filled.Favorite)
}

@Composable
private fun BarraNavegacionApp(
    destinoActual: String,
    onNavegar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(
        containerColor = Color.Transparent,
        modifier = modifier.fillMaxWidth()
    ) {
        DestinoNav.entries.forEach { d ->
            NavigationBarItem(
                selected = destinoActual == d.ruta,
                onClick = { onNavegar(d.ruta) },
                icon = { Icon(d.icono, contentDescription = d.etiqueta) },
                label = { Text(d.etiqueta) }
            )
        }
    }
}
```

- [ ] **Step 3: Implementar `NavigationRail` adaptativo para pantallas anchas en `DosPaneles`**

```kotlin
@Composable
private fun RailNavegacionApp(
    destinoActual: String,
    onNavegar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        containerColor = Color.Transparent,
        modifier = modifier
    ) {
        DestinoNav.entries.forEach { d ->
            NavigationRailItem(
                selected = destinoActual == d.ruta,
                onClick = { onNavegar(d.ruta) },
                icon = { Icon(d.icono, contentDescription = d.etiqueta) },
                label = { Text(d.etiqueta) }
            )
        }
    }
}
```

- [ ] **Step 4: Conectar botón de Ajustes (⚙️) en la cabecera de `GasolinerasScreen`**

En `Cabecera` dentro de `GasolinerasScreen.kt`, sustituir el menú `⋮` por el botón directo de ajustes:
```kotlin
IconButton(onClick = onAbrirAjustes) {
    Icon(Icons.Filled.Settings, contentDescription = "Ajustes")
}
```

- [ ] **Step 5: Compilar y verificar**

Run: `./gradlew :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 6: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt
git commit -m "feat: implementar shell global con 4 destinos, NavigationRail adaptativo y ajustes centralizados"
```

---

### Task 4: Píldora Flotante Lista/Mapa con `nestedScroll` en Explorar

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt`

- [ ] **Step 1: Implementar `nestedScrollConnection` para retracción reactiva**

```kotlin
var visiblePildora by remember { mutableStateOf(true) }
val nestedScrollConnection = remember {
    object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y < -12f && visiblePildora) visiblePildora = false
            else if (available.y > 12f && !visiblePildora) visiblePildora = true
            return Offset.Zero
        }
    }
}
```

- [ ] **Step 2: Componente `PildoraAlternancia`**

Píldora cápsula centrada sobre la barra de navegación:
- Animación de offset vertical y escala con `MaterialTheme.motionScheme.fastSpatialSpec()`.
- Texto e icono: *"Ver Mapa 🗺️"* o *"Ver Lista 📋"*.
- Feedback háptico `HapticFeedbackType.Confirm` al pulsar.

- [ ] **Step 3: Integrar con el modo mapa y selección de tarjetas**

Al conmutar a mapa:
- Ocupa la pantalla completa.
- Al tocar un pin, se muestra la tarjeta flotante en la parte inferior.
- El botón de volver del sistema o tocar el fondo deselecciona el pin.

- [ ] **Step 4: Verificar compilación**

Run: `./gradlew :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt
git commit -m "feat: anadir pildora flotante inferior para alternar lista y mapa con scroll reactivo"
```

---

### Task 5: Pestaña "Mi Coche" (Dashboard del Vehículo y Autonomía Estimada)

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/coche/MiCocheScreen.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/util/Consumo.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt`
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/domain/util/ConsumoYBifuelTest.kt`

- [ ] **Step 1: Escribir test de autonomía estimada determinista**

En `ConsumoYBifuelTest.kt`:
```kotlin
@Test
fun `autonomiaEstimada calcula km teoricos con deposito y consumo`() {
    val v = Vehiculo(litrosDeposito = 50, consumoL100 = 6.5)
    val km = autonomiaEstimadaKm(v.litrosDeposito, v.consumoL100)
    assertEquals(769, km)
}
```

- [ ] **Step 2: Ejecutar test y verificar fallo**

Run: `./gradlew :composeApp:testDebugUnitTest --tests "com.example.gasolineras.domain.util.ConsumoYBifuelTest"`
Expected: FAIL.

- [ ] **Step 3: Implementar `autonomiaEstimadaKm` y `MiCocheScreen`**

1. En `Consumo.kt`:
```kotlin
fun autonomiaEstimadaKm(litros: Int, l100: Double): Int {
    if (l100 <= 0.0 || litros <= 0) return 0
    return ((litros * 100.0) / l100).roundToInt()
}
```
2. Crear `MiCocheScreen`:
   - **Tarjeta Héroe:** Motor, depósito, consumo configurado y autonomía estimada en grande con icono de coche (`Iconos.DirectionsCar`). Botón de edición rápida.
   - **Tarjeta 1 (Mis Repostajes):** Gasto del mes actual. Si no hay registros o faltan 2 llenados con cuentakilómetros, mostrar CTA amigable *"Registra 2 repostajes llenos con km para calcular tu consumo real L/100 y coste/km"*.
   - **Tarjeta 2 (Ahorro GLP):** Estimación de ahorro anual potencial según los km/año configurados.
3. Conectar en `App.kt` al destino `DESTINO_COCHE`.

- [ ] **Step 4: Ejecutar tests**

Run: `./gradlew :composeApp:testDebugUnitTest`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/coche/ composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/util/ composeApp/src/commonTest/kotlin/
git commit -m "feat: crear pantalla Mi Coche con dashboard de autonomia y resumen de gasto"
```

---

### Task 6: Modal Ergonómico de Alta de Repostaje ("Eché 50 €")

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/repostajes/NuevoRepostajeSheet.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/repostajes/RepostajesScreen.kt`
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/format/FormatosTest.kt`

- [ ] **Step 1: Escribir test de deducción bi-direccional de litros e importe**

```kotlin
@Test
fun `calcularLitros deduce volumen exacto con importe y precio`() {
    val litros = deducirLitros(importe = 50.0, precioLitro = 1.389)
    assertEquals(36.00, litros, 0.01)
}
```

- [ ] **Step 2: Ejecutar test y verificar fallo**

Run: `./gradlew :composeApp:testDebugUnitTest --tests "com.example.gasolineras.ui.format.FormatosTest"`
Expected: FAIL.

- [ ] **Step 3: Implementar `NuevoRepostajeSheet`**

1. Función pura `deducirLitros(importe: Double, precioLitro: Double): Double = if (precioLitro > 0.0) importe / precioLitro else 0.0`.
2. Crear `NuevoRepostajeSheet` con `ModalBottomSheet`:
   - Selector de combustible con chips.
   - Gasolinera vinculada para precarga automática del precio por litro de hoy.
   - Chips rápidos de importe: `[ 20 € ]`, `[ 30 € ]`, `[ 50 € ]`, `[ 70 € ]`.
   - Campo de importe en € reactivo que recalcula los litros ($Litros = Importe \div Precio$).
   - Campo de litros editable para corrección manual con el ticket.
   - Switch independiente "Depósito lleno".
   - Campo de odómetro con indicación de km del repostaje anterior.
   - Botón Guardar emitiendo `HapticFeedbackType.Confirm`.

- [ ] **Step 4: Ejecutar tests**

Run: `./gradlew :composeApp:testDebugUnitTest`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/repostajes/ composeApp/src/commonTest/kotlin/
git commit -m "feat: implementar NuevoRepostajeSheet ergonomico con calculo bi-direccional por importe"
```

---

### Task 7: Adaptación de `RutaScreen` al Nuevo Sistema Visual

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/ruta/RutaScreen.kt`

- [ ] **Step 1: Mantener los 4 chips discretos de desvío**

Verificar y fijar en la cabecera de `RutaScreen` los chips `DESVIOS_KM = listOf(1, 2, 5, 10)` en lugar de sliders libres.

- [ ] **Step 2: Tarjeta de ruta orientada al kilómetro de trayecto**

Actualizar el ítem de gasolinera en la ruta:
- Dato principal posicional: kilómetro del trayecto (`"km 124"`).
- Micro-badge de desvío: `"+1.2 km de desvío"` con color de superficie tonal.
- Identificador de marca con el monograma (`monogramaMarca()`).
- Conservar los avisos de `tramosSinEstacion`.

- [ ] **Step 3: Compilar y verificar**

Run: `./gradlew :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/ruta/RutaScreen.kt
git commit -m "feat: adaptar RutaScreen con chips de desvio discretos y tarjeta orientada a km de ruta"
```

---

### Task 8: Adaptación de `FavoritasScreen` con Tarjeta Expresiva y Campo Numérico

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/favoritas/FavoritasScreen.kt`

- [ ] **Step 1: Integrar `GasolineraCard` en el listado de favoritas**

Sustituir la tarjeta antigua por la nueva `GasolineraCard` con monograma, apertura en tiempo real y precio del día.

- [ ] **Step 2: Campo numérico de texto para el umbral de alerta**

En `DialogoAlerta`, mantener el `OutlinedTextField` con teclado numérico para escribir el precio exacto (ej. `1.349 €`), emitiendo `HapticFeedbackType.Confirm` al guardar o `Reject` si el formato numérico es inválido.

- [ ] **Step 3: Compilar y verificar tests**

Run: `./gradlew :composeApp:testDebugUnitTest`
Expected: PASS.

- [ ] **Step 4: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/favoritas/FavoritasScreen.kt
git commit -m "feat: actualizar FavoritasScreen con GasolineraCard y dialogo de alerta con texto numerico"
```

---

### Task 9: Container Transform y Transición `sharedBounds` al Detalle

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/detail/DetalleScreen.kt`

- [ ] **Step 1: Envolver la navegación en `SharedTransitionLayout` con código explícito**

En `Navegacion` dentro de `App.kt`:
```kotlin
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun Navegacion(
    navController: NavHostController,
    deps: Dependencias,
    viewModel: GasolinerasViewModel,
    ajustes: Ajustes,
    ajustesViewModel: AjustesViewModel,
    dosPaneles: Boolean
) {
    SharedTransitionLayout {
        NavHost(navController = navController, startDestination = DestinoNav.EXPLORAR.ruta) {
            composable(DestinoNav.EXPLORAR.ruta) {
                GasolinerasScreen(
                    viewModel = viewModel,
                    ajustes = ajustes,
                    onModoTemaChange = ajustesViewModel::onModoTemaChange,
                    onAltoContrasteChange = ajustesViewModel::onAltoContrasteChange,
                    onVehiculoChange = ajustesViewModel::onVehiculoChange,
                    onGasolineraClick = { id -> navController.navigate("detalle/$id") },
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable
                )
            }
            composable(
                route = "detalle/{id}",
                enterTransition = { fadeIn(animationSpec = tween(150)) },
                exitTransition = { fadeOut(animationSpec = tween(150)) }
            ) { entrada ->
                DetalleScreen(
                    viewModel = viewModel,
                    historico = deps.historico,
                    gasolineraId = entrada.arguments?.getString("id").orEmpty(),
                    favoritas = deps.favoritas,
                    onBack = { navController.popBackStack() },
                    onGasolineraClick = { id -> navController.navigate("detalle/$id") },
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable
                )
            }
            // Destinos secundarios: RUTA, COCHE, FAVORITAS
        }
    }
}
```

- [ ] **Step 2: Aplicar `sharedBounds` a la tarjeta de gasolinera**

En `GasolineraCard`:
```kotlin
Modifier.sharedBounds(
    rememberSharedContentState(key = "card-${item.gasolinera.id}"),
    animatedVisibilityScope = animatedVisibilityScope,
    boundsTransform = { _, _ -> MaterialTheme.motionScheme.fastSpatialSpec() }
)
```

- [ ] **Step 3: Aplicar `sharedBounds` en `DetalleScreen`**

En el contenedor raíz de `DetalleScreen`:
```kotlin
Modifier.sharedBounds(
    rememberSharedContentState(key = "card-$gasolineraId"),
    animatedVisibilityScope = animatedVisibilityScope,
    boundsTransform = { _, _ -> MaterialTheme.motionScheme.fastSpatialSpec() }
)
```

- [ ] **Step 4: Verificar compilación**

Run: `./gradlew :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/detail/DetalleScreen.kt
git commit -m "feat: implementar transicion continua sharedBounds entre tarjeta y detalle"
```

---

### Task 10: Verificación Completa, Accesibilidad y Suite de Tests

**Files:**
- All modified files

- [ ] **Step 1: Ejecutar la suite completa de tests unitarios**

Run: `./gradlew testDebugUnitTest`
Expected: ALL TESTS PASS.

- [ ] **Step 2: Verificar compilación completa de la aplicación**

Run: `./gradlew :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Verificación manual de accesibilidad y peores casos**

Verificar:
1. Rótulos largos de gasolineras con escalado de fuentes al 200%.
2. Funcionamiento en modo alto contraste (`LocalAltoContraste` activo: sin transparencias Haze).
3. Persistencia de scroll al alternar entre las 4 pestañas de navegación.

- [ ] **Step 4: Commit final de integración**

```bash
git commit --allow-empty -m "chore: verificacion integral de remake ui/ux completada"
```
