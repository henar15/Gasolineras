# Remake UI/UX GasolinerasKMP Implementation Plan

> **For agentic workers:** Use `mobiai-mobile-executing-plans-with-subagents` (recommended) or `mobiai-mobile-executing-plans` to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Reestructurar la interfaz y experiencia de usuario de GasolinerasKMP con un shell de 4 destinos (Explorar, Ruta, Mi Coche, Favoritas), tarjeta expresiva con apertura y ahorro en tiempo real, píldora flotante inferior para alternar lista/mapa, dashboard del vehículo con alta ergonómica de repostajes por importe ("eché 50 €"), y transiciones espaciales fluidas bajo las directrices de `compose-ui-feel` (Material 3 Expressive + Emil Kowalski).

**Architecture:** M3 Expressive `MotionScheme.standard()` como base con `fastSpatialSpec` (~140 ms) para acciones frecuentes. Navegación en `App.kt` con barra inferior persistente (`saveState`/`restoreState`) y carril adaptativo (`NavigationRail`). Pre-cálculo de medias provinciales en `GasolinerasViewModel` para evitar trabajo en composición de tarjetas.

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

2. En `GasolinerasViewModel.kt`, añadir `val mediasProvinciales: Map<String, MediaProvincial> = emptyMap()` al `GasolinerasUiState`, y rellenarlo en `construirUiState()` una sola vez agrupando por `idProvincia`.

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
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt:780-868`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/ListaPaginada.kt`
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/format/FormatosTest.kt`

- [ ] **Step 1: Escribir helper de monograma de marca y su test**

Crear función pura para iniciales de marcas conocidas en `domain/util/Marcas.kt` (o `ui/format/Formatos.kt`):
```kotlin
fun monogramaMarca(rotulo: String): String
```
Test:
```kotlin
@Test
fun `monogramaMarca extrae iniciales representativas de marca`() {
    assertEquals("PL", monogramaMarca("PLENOIL"))
    assertEquals("RP", monogramaMarca("REPSOL"))
    assertEquals("CE", monogramaMarca("CEPSA"))
    assertEquals("BA", monogramaMarca("BALLENOIL"))
    assertEquals("BP", monogramaMarca("BP"))
    assertEquals("SH", monogramaMarca("SHELL"))
    assertEquals("GA", monogramaMarca("GASOLINERA"))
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
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/ composeApp/src/commonTest/kotlin/
git commit -m "feat: actualizar GasolineraCard con monograma, apertura viva y ahorro relativo"
```

---

### Task 3: Shell Global y Navegación de 4 Destinos en `App.kt`

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt`

- [ ] **Step 1: Definir rutas de los 4 destinos en `App.kt`**

```kotlin
private const val DESTINO_EXPLORAR = "explorar"
private const val DESTINO_RUTA = "ruta"
private const val DESTINO_COCHE = "coche"
private const val DESTINO_FAVORITAS = "favoritas"
```

- [ ] **Step 2: Implementar barra de navegación inferior translúcida con `SuperficieGlass`**

En `App.kt`, sustituir el `NavHost` flotante por un `Scaffold` que aloje la `NavigationBar`:
```kotlin
NavigationBar(
    containerColor = Color.Transparent,
    modifier = Modifier.fillMaxWidth()
) {
    Destino.entries.forEach { destino ->
        NavigationBarItem(
            selected = destinoActual == destino.ruta,
            onClick = {
                navController.navigate(destino.ruta) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            },
            icon = { Icon(destino.icono, contentDescription = destino.etiqueta) },
            label = { Text(destino.etiqueta) }
        )
    }
}
```

- [ ] **Step 3: Añadir botón de Ajustes (⚙️) en la cabecera de `GasolinerasScreen`**

Ubicar el `IconButton(onClick = onAbrirAjustes)` con `Icons.Filled.Settings` en el extremo derecho del buscador superior de `Explorar`.

- [ ] **Step 4: Adaptabilidad a tablets y pantallas anchas**

En `App.kt`, si `dosPaneles == true`, utilizar `NavigationRail` en el lateral izquierdo en lugar de la barra inferior.

- [ ] **Step 5: Compilar y verificar**

Run: `./gradlew :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 6: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt
git commit -m "feat: implementar shell global de 4 destinos con barra inferior glass y navegacion persistente"
```

---

### Task 4: Píldora Flotante Lista/Mapa con `nestedScroll` en Explorar

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt`

- [ ] **Step 1: Implementar `nestedScrollConnection` para ocultación reactiva**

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

Píldora cápsula centrada sobre la `NavigationBar`:
- Animación de offset vertical y escala con `MaterialTheme.motionScheme.fastSpatialSpec()`.
- Texto e icono: *"Ver Mapa 🗺️"* o *"Ver Lista 📋"*.
- Feedback háptico `HapticFeedbackType.Confirm` o `SegmentTick` al pulsar.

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

1. Función pura: `fun autonomiaEstimadaKm(litros: Int, l100: Double): Int = ((litros * 100) / l100).roundToInt()`.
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

1. Función pura `deducirLitros(importe: Double, precioLitro: Double): Double`.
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

### Task 7: Container Transform y Transición `sharedBounds` al Detalle

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/detail/DetalleScreen.kt`

- [ ] **Step 1: Envolver la navegación en `SharedTransitionLayout`**

En `App.kt`:
```kotlin
SharedTransitionLayout {
    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
        NavHost(...) { ... }
    }
}
```

- [ ] **Step 2: Aplicar `sharedBounds` a la tarjeta de gasolinera**

En `GasolineraCard`:
```kotlin
Modifier.sharedBounds(
    rememberSharedContentState(key = "card-${item.gasolinera.id}"),
    animatedVisibilityScope = LocalAnimatedVisibilityScope.current,
    boundsTransform = { _, _ -> MaterialTheme.motionScheme.fastSpatialSpec() }
)
```

- [ ] **Step 3: Conectar la ficha en `DetalleScreen`**

Aplicar el `sharedBounds` coincidente sobre el contenedor principal del detalle para morphing espacial fluido (~140 ms, sin rebote) al abrir y cerrar.

- [ ] **Step 4: Verificar compilación y ausencia de regresiones**

Run: `./gradlew :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/detail/DetalleScreen.kt
git commit -m "feat: implementar transicion continua sharedBounds entre tarjeta y detalle"
```

---

### Task 8: Verificación Completa, Accesibilidad y Suite de Tests

**Files:**
- All modified files

- [ ] **Step 1: Ejecutar la suite completa de tests unitarios**

Run: `./gradlew testDebugUnitTest`
Expected: ALL TESTS PASS.

- [ ] **Step 2: Verificar compilación completa de la aplicación**

Run: `./gradlew :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Verificación manual de accesibilidad y peores casos**

Verificar en emulador/dispositivo:
1. Nombres largos de gasolineras y escalado de fuentes al 200%.
2. Funcionamiento en modo alto contraste (`LocalAltoContraste` activo: sin transparencias Haze).
3. Persistencia de scroll al alternar entre las 4 pestañas de navegación.

- [ ] **Step 4: Commit final de integración**

```bash
git commit --allow-empty -m "chore: verificacion integral de remake ui/ux completada"
```
