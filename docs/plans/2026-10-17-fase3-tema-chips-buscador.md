# Fase 3 — Tema profesional, chips con morph, tarjeta más compacta y buscador: Implementation Plan

> **For agentic workers:** Use `mobiai-mobile-executing-plans-with-subagents` (recommended) or `mobiai-mobile-executing-plans` to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** La app pasa a verse sobria y profesional, con superficies neutras, acento azul y controles flotantes en vidrio. El chip de combustible seleccionado se transforma de forma (morph). La tarjeta gana densidad (€/L en la misma línea que el precio). Un buscador encuentra lugares (Photon), gasolineras y marcas.

**Architecture:**
- Tema: se sigue usando MaterialKolor, ahora con semilla azul y `PaletteStyle.TonalSpot`. Los roles de superficie se sustituyen por tonos de una paleta neutra (croma ≈ 4) para que no tengan tinte.
- "Vidrio" en los controles que flotan sobre el mapa: translúcido, filo claro y sombra (el mapa es nativo y no se puede desenfocar).
- Chips de combustible: `ToggleButton` de M3 Expressive, que ya hace el morph de forma al marcarse.
- Buscador: sugerencias en el ViewModel. Las locales son puras y testables. Las de lugar usan `RutasApi.buscarLugares`, inyectada como lambda.
- El mapa gana una petición de cámara genérica (centrar en el usuario o en un punto).

**Tech Stack:** Kotlin 2.4.21, Compose Multiplatform 1.12.1, material3 1.12.0-alpha03 (Expressive), MaterialKolor 5.0.1, Ktor (Photon), osmdroid 6.1.20.

**Platform:** KMP. Lo común se hace una vez; la cámara del mapa solo en Android (iOS acepta la firma).

**Principios transversales** (en todas las tareas):
- **HCT para la legibilidad.** Todos los colores nuevos salen de tonos HCT: superficies y precios con MaterialKolor/Hct, nunca hex sueltos. El contraste se comprueba con un test (texto ≥ 4,5:1 y elementos gráficos ≥ 3:1), en claro, en oscuro y sobre el vidrio.
- **Expressive con criterio** (skill compose-ui-feel). `MotionScheme.standard()` en lo frecuente (scroll, sheet, listas); `MotionScheme.expressive()` en los cambios de estado que se quieren subrayar (morph del chip, apertura del panel de sugerencias, FAB menú). Ninguna animación frecuente pasa de unos 300 ms y todas son interrumpibles (`animate*AsState` / `Animatable`, nunca `delay()`).
- **Háptica en cada interacción nueva**, siempre con `rememberHaptica()` (Haptica.kt), en el mismo frame que el cambio visual y una sola vez por acción:
  - Chip de combustible elegido: `seleccion()` (SegmentTick); ya está en `onChange`, no se duplica.
  - Abrir el panel de sugerencias: nada (lo provoca el teclado).
  - Elegir una sugerencia (marca, gasolinera o lugar): `seleccion()`.
  - Buscar con el teclado y que haya resultados: `confirmar()`; sin resultados, `error()` y un snackbar "Sin resultados para «X»".
  - Error al pedir lugares a Photon: nada de háptica (no lo provoca directamente el usuario), solo la sección vacía.

**Rama:** `monolith-cottontail`. Se acumulan commits y **no se mergea** hasta que el usuario lo revise en la app.

---

## Mapa de archivos

| Archivo | Cambio |
|---|---|
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/theme/Tema.kt` | Semilla azul, TonalSpot, superficies neutras, precios sobrios |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/theme/Glass.kt` | `Modifier.vidrioFlotante(shape)` y `coloresVidrio()` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/Precio.kt` | `PildoraPrecio(enLinea = true)` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt` | Vidrio en la cromería, chips con ToggleButton, tarjeta más densa, panel de sugerencias |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/Busqueda.kt` | **Nuevo**: `Sugerencias`, `sugerenciasLocales()` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasViewModel.kt` | Flujo de sugerencias, `onSugerenciaLugar`, `onSugerenciaMarca` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt` | Pasar `deps.rutas::buscarLugares` al ViewModel |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/platform/Plataforma.kt` | `PeticionCamara` sustituye a `peticionCentrarUsuario` |
| `composeApp/src/androidMain/kotlin/com/example/gasolineras/platform/MapaGasolineras.android.kt` | Atender `PeticionCamara` |
| `composeApp/src/iosMain/kotlin/com/example/gasolineras/platform/Extras.ios.kt` | Firma nueva |
| Tests: `commonTest/.../ui/theme/TemaTest.kt` (nuevo), `commonTest/.../ui/list/BusquedaTest.kt` (nuevo) | — |

**Dependencias:**
- T1 (tema) es la base visual de todo.
- T2 (vidrio) usa los colores de T1.
- T3 (chips), T4 (tarjeta) y T5 (buscador) tocan `GasolinerasScreen.kt`.
- Orden en serie: T1 → T2 → T3 → T4 → T5 → T6.

**Comandos** (desde la raíz, con la herramienta PowerShell):
- `cmd.exe /c .\gradlew.bat :composeApp:testDebugUnitTest --console=plain`
- `cmd.exe /c .\gradlew.bat :composeApp:assembleDebug --console=plain`

---

### Task 1: Tema neutro + azul

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/theme/Tema.kt`
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/theme/TemaTest.kt`

**Valores objetivo** (claro / oscuro):
- Semilla `0xFF1F5F8B` (azul petróleo).
- `PaletteStyle.TonalSpot`.
- Superficies a partir de `Hct.from(hueSemilla, 4.0, tono)`:
  - Claro: surface T98, surfaceContainerLowest T100, surfaceContainerLow T96, surfaceContainer T94, surfaceContainerHigh T92, surfaceContainerHighest T90, surfaceBright T98, surfaceDim T87, background T98, surfaceVariant T90.
  - Oscuro: surface T6, Lowest T4, Low T10, Container T12, High T17, Highest T22, surfaceBright T24, surfaceDim T6, background T6, surfaceVariant T30.
- `outlineVariant` claro T86 y oscuro T30, con el mismo croma 4.
- Precios: croma limitado a 24–36 (ahora 36–60), así el verde y el rojo quedan más sobrios.

- [ ] **Step 1: Test que falla**
```kotlin
package com.example.gasolineras.ui.theme

import com.materialkolor.ktx.toHct
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TemaTest {
    @Test
    fun superficiesSinTinte() {
        listOf(false, true).forEach { oscuro ->
            superficiesNeutras(SEMILLA_HUE, oscuro).values.forEach { c ->
                assertTrue(c.toHct().chroma <= 6.0, "superficie con tinte (oscuro=$oscuro): ${c.toHct().chroma}")
            }
        }
    }

    @Test
    fun contrasteWcagEnClaroYOscuro() {
        listOf(false, true).forEach { oscuro ->
            val sup = superficiesNeutras(SEMILLA_HUE, oscuro)
            val texto = textoSobreSuperficie(SEMILLA_HUE, oscuro) // onSurface / onSurfaceVariant
            sup.values.forEach { fondo ->
                assertTrue(contraste(texto.first, fondo) >= 4.5, "onSurface sobre superficie (oscuro=$oscuro)")
                assertTrue(contraste(texto.second, fondo) >= 4.5, "onSurfaceVariant sobre superficie (oscuro=$oscuro)")
            }
            val p = coloresPrecioPara(SEMILLA_HUE, oscuro)
            assertTrue(contraste(p.onBaratoContainer, p.baratoContainer) >= 4.5)
            assertTrue(contraste(p.onCaroContainer, p.caroContainer) >= 4.5)
            assertTrue(contraste(p.barato, sup.getValue("surfaceContainerLow")) >= 4.5, "ahorro en verde sobre la tarjeta")
        }
    }

    @Test
    fun superficieClaraCasiBlancaYOscuraGrafito() {
        assertEquals(98.0, superficiesNeutras(SEMILLA_HUE, false).getValue("surface").toHct().tone, 1.0)
        assertEquals(6.0, superficiesNeutras(SEMILLA_HUE, true).getValue("surface").toHct().tone, 1.0)
    }
}
```

- [ ] **Step 2: Rojo**

Run: `cmd.exe /c .\gradlew.bat :composeApp:testDebugUnitTest --console=plain` → FAIL (referencias sin resolver)

- [ ] **Step 3: Implementar en Tema.kt**
- `private val SEMILLA = Color(0xFF1F5F8B)` y `internal val SEMILLA_HUE = SEMILLA.toHct().hue`.
- `internal fun superficiesNeutras(hue: Double, oscuro: Boolean): Map<String, Color>` devuelve los roles y tonos de arriba con `Hct.from(hue, 4.0, tono).toColor()`.
- En `TemaGasolineras`:
  - `style = PaletteStyle.TonalSpot`.
  - Dentro del `DynamicMaterialExpressiveTheme`, envuelve el contenido en un `MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(surface = …, surfaceContainerLowest = …, …, outlineVariant = …), motionScheme = MaterialTheme.motionScheme, shapes = MaterialTheme.shapes, typography = MaterialTheme.typography)` con los valores de `superficiesNeutras`. Memoízalo con `remember(oscuro, MaterialTheme.colorScheme)`.
  - Si esa sobrecarga de `MaterialTheme` con `motionScheme` exige opt-in, añade `@OptIn(ExperimentalMaterial3ExpressiveApi::class)`.
  - Con `altoContraste`, usa los mismos tonos de superficie (el contraste ya lo sube MaterialKolor en los "on").
- En `coloresPrecio`: `croma = primary.toHct().chroma.coerceIn(24.0, 36.0)`. Expón `internal fun coloresPrecioPara(hue: Double, oscuro: Boolean): ColoresPrecio`, que construye el primario con `Hct.from(hue, 48.0, if (oscuro) 80.0 else 40.0)` y llama a la lógica existente, para poder testearlo sin Compose.
- `internal fun textoSobreSuperficie(hue: Double, oscuro: Boolean): Pair<Color, Color>`: onSurface T10/T90 y onSurfaceVariant T30/T80, con croma 4. Aplícalos también al `copy(...)` del esquema (`onSurface`, `onSurfaceVariant`, `onBackground`).
- `internal fun contraste(a: Color, b: Color): Double`: razón WCAG con `luminance()` de Compose (`(L1 + 0.05) / (L2 + 0.05)`).
- Si algún caso del test no llega a 4,5, sube o baja el tono HCT del "on" (no cambies el fondo) hasta que cumpla, y anota el tono final.
- Actualiza el KDoc: "semilla azul petróleo; superficies neutras para un aspecto sobrio".

- [ ] **Step 4: Verde + build**

Run: tests y `assembleDebug` → BUILD SUCCESSFUL

- [ ] **Step 5: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/theme/Tema.kt composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/theme/TemaTest.kt
git commit -m "feat(tema): esquema neutro con acento azul y precios sobrios"
```

---

### Task 2: Vidrio en los controles flotantes

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/theme/Glass.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt`

- [ ] **Step 1: Helper en Glass.kt**
```kotlin
/**
 * "Vidrio" para la cromería que flota sobre el mapa nativo (que no se puede desenfocar):
 * superficie translúcida, filo claro arriba y sombra suave. Con alto contraste, opaco.
 */
@Composable
fun Modifier.vidrioFlotante(shape: Shape, elevacion: Dp = 6.dp): Modifier {
    val alto = LocalAltoContraste.current
    val oscuro = LocalTemaOscuro.current
    val fondo = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = if (alto) 1f else if (oscuro) 0.78f else 0.86f)
    val filo = if (alto) MaterialTheme.colorScheme.outline else Color.White.copy(alpha = if (oscuro) 0.10f else 0.65f)
    return this
        .shadow(elevacion, shape, ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.18f))
        .clip(shape)
        .background(fondo)
        .border(1.dp, filo, shape)
}
```
(Imports: `shadow`, `Dp`, `Color`.)

- [ ] **Step 2: Aplicarlo**

En `GasolinerasScreen`:
- **Buscador:** el `Surface(shape = CircleShape, color = surfaceContainerHigh, shadowElevation = 4.dp)` pasa a `Box(Modifier.fillMaxWidth().vidrioFlotante(CircleShape))` con el mismo contenido. Usa `CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface)` si el texto pierde color.
- **Pill "Buscar en esta zona":** `FilledTonalButton` con `colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color.Transparent)` y `modifier = Modifier.vidrioFlotante(CircleShape, 3.dp)`.
- **SmallFloatingActionButton de recentrar:** `containerColor = Color.Transparent`, `elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)` y `modifier = Modifier.padding(end = 16.dp).vidrioFlotante(MaterialTheme.shapes.medium)`. Conserva la forma del SmallFAB: usa la misma `shape` en los dos sitios.
- El sheet sigue opaco (`surfaceContainerLow`): encima lleva precios.
- Legibilidad del vidrio (HCT): añade a TemaTest un caso que mezcle `surfaceContainerLowest` con alfa 0,86 (claro) o 0,78 (oscuro) sobre el peor fondo de mapa posible: negro `#000000` y blanco `#FFFFFF` en claro, y `#202020` y `#FFFFFF` en oscuro. Comprueba que `onSurface` mantiene ≥ 4,5:1. Si no llega, sube la opacidad del vidrio hasta que cumpla. La mezcla se calcula con `lerp(fondoMapa, vidrio, alfa)`.

- [ ] **Step 3: Build**

Run: `assembleDebug` → BUILD SUCCESSFUL

- [ ] **Step 4: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/theme/Glass.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt
git commit -m "feat(tema): vidrio en buscador, pill de zona y boton de recentrar"
```

---

### Task 3: Chips de combustible con morph

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt` (`FilaCombustibles` y `coloresChipSobreMapa`)

**Comportamiento:**
- Sin seleccionar, píldora redonda de vidrio.
- Al seleccionarse, el chip **cambia de forma** a cuadrado redondeado, con relleno de acento (`primaryContainer` / `onPrimaryContainer`) y un check que aparece a la izquierda.
- El cambio de forma usa un spring **expressive** (rebote leve) y el color usa effects (sin rebote).
- El chip que se deselecciona vuelve a píldora por el camino inverso.

- [ ] **Step 1: Implementar con `ToggleButton` de M3 Expressive**
```kotlin
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ChipCombustible(texto: String, seleccionado: Boolean, onClick: () -> Unit) {
    val expressive = MotionScheme.expressive()
    // Morph: el radio de las esquinas pasa de píldora (50 %) a cuadrado redondeado (28 %).
    val esquinas by animateIntAsState(if (seleccionado) 28 else 50, expressive.fastSpatialSpec())
    ToggleButton(
        checked = seleccionado,
        onCheckedChange = { onClick() },
        shapes = ToggleButtonShapes(
            shape = RoundedCornerShape(percent = esquinas),
            pressedShape = RoundedCornerShape(percent = 22),
            checkedShape = RoundedCornerShape(percent = esquinas)
        ),
        colors = ToggleButtonDefaults.toggleButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.86f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        modifier = Modifier.height(36.dp)
    ) {
        AnimatedVisibility(
            visible = seleccionado,
            enter = fadeIn(expressive.fastEffectsSpec()) + expandHorizontally(expressive.fastSpatialSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec())
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(18.dp))
        }
        Text(texto, style = MaterialTheme.typography.labelLarge)
    }
}
```
- Comprueba en las fuentes de material3 alpha03 la firma real de `ToggleButtonShapes` / `ToggleButtonDefaults.shapes()`.
  - Si `ToggleButton` ya hace el morph `shape → checkedShape` por sí solo, pásale `shape = CircleShape` y `checkedShape = RoundedCornerShape(percent = 28)` sin `animateIntAsState` propio.
  - Si su animación no es expressive, deja la tuya.
- Añade borde fino `outlineVariant` en estado no marcado (por ejemplo, con `Modifier.border` y la misma forma).
- `FilaCombustibles` usa `ChipCombustible` para los principales y para "Otros". El `DropdownMenu` no cambia.
- La háptica `seleccion()` ya está en `onChange`; no la dupliques. Va en el mismo frame que `checked` cambia, no al terminar el morph.
- Interrumpible: si el usuario toca otro chip a mitad del morph, el spring cambia de rumbo desde donde está (`animateIntAsState` ya lo hace). No uses `delay`.
- Contraste HCT: `onPrimaryContainer` sobre `primaryContainer` ya cumple por MaterialKolor; el chip sin marcar usa `onSurface` sobre vidrio, igual que el buscador (verificado en T2).
- Borra `coloresChipSobreMapa` si queda sin uso.
- Semántica: `Modifier.semantics { role = Role.RadioButton; selected = seleccionado }`. Es una selección única.

- [ ] **Step 2: Build**

Run: `assembleDebug` → BUILD SUCCESSFUL

- [ ] **Step 3: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt
git commit -m "feat(chips): morph de forma expressive al seleccionar combustible"
```

---

### Task 4: Tarjeta más compacta (€/L en línea)

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/Precio.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt` (`GasolineraCard`)

- [ ] **Step 1: `PildoraPrecio(enLinea)`**

Añade `enLinea: Boolean = false`. Con `enLinea = true` el contenido es una sola `Row(verticalAlignment = Alignment.Bottom)`: flecha, precio y, a continuación, `"€/L"` en `labelSmall` con `Modifier.alignByBaseline()` (o `padding(bottom = 2.dp)` si el baseline no cuadra). Padding `horizontal = 10.dp, vertical = 4.dp`. Con `false` queda como hoy (la usan Favoritas, Ruta y la ficha).

- [ ] **Step 2: Densidad de la tarjeta**
- `PildoraPrecio(precio, nivel, enLinea = true)`.
- Padding de la `Row` de la tarjeta: `horizontal = 12.dp, vertical = 8.dp`.
- `LogoMarca(size = 36.dp)`.
- La línea de ahorro se une a la de distancia y apertura cuando cabe. Quedan tres líneas como máximo: nombre; dirección; `4,9 km · ● 24 h · −0,13 €`. El ahorro va en `coloresPrecio.barato` con `"−${formatearDecimal(ahorro, 2)} €"` al final de esa fila; usa un `Text` con `AnnotatedString` y `maxLines = 1`.
- La descripción de TalkBack no cambia.
- "Llenar X €" sigue bajo la píldora.
- `verticalArrangement` de la columna de texto: `spacedBy(1.dp)`.
- En `ListaPaginada`, `verticalArrangement = Arrangement.spacedBy(8.dp)` (antes 10).

- [ ] **Step 3: Build**

Run: `assembleDebug` → BUILD SUCCESSFUL

- [ ] **Step 4: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/Precio.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/ListaPaginada.kt
git commit -m "feat(tarjeta): precio y euros por litro en una linea y tarjeta mas densa"
```

---

### Task 5: Buscador de lugares, gasolineras y marcas

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/Busqueda.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasViewModel.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt:135`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/platform/Plataforma.kt`
- Modify: `composeApp/src/androidMain/kotlin/com/example/gasolineras/platform/MapaGasolineras.android.kt`
- Modify: `composeApp/src/iosMain/kotlin/com/example/gasolineras/platform/Extras.ios.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt`
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/list/BusquedaTest.kt`

**Comportamiento:**
- Al escribir (≥ 2 caracteres) aparece un panel de vidrio bajo el buscador, en lugar de los chips, con tres secciones:
  1. **Marcas:** coinciden por prefijo con `marcasDisponibles`; máximo 2. Fila "Solo Repsol" → aplica el filtro de marca y limpia el texto.
  2. **Gasolineras:** de las cargadas, por rótulo, dirección o localidad sin tildes; máximo 4, ordenadas por distancia y después por precio. Fila con LogoMarca, nombre, localidad y precio → abre la ficha.
  3. **Lugares (Photon, ≥ 3 caracteres, espera de 350 ms):** máximo 5. Fila con icono de lugar → `onBuscarEnZona(punto)`, cámara a ese punto, limpia el texto y cierra el teclado.
- Pulsar "buscar" en el teclado mantiene el filtro de texto actual (toda España) y, además, **encuadra los resultados** una vez: es una búsqueda intencionada, así que aquí sí se mueve el mapa.
- Con el texto vacío o el foco fuera, el panel se cierra y vuelven los chips.
- Atrás con el panel abierto lo cierra (primer escalón de la cascada).

- [ ] **Step 1: Test que falla**
```kotlin
package com.example.gasolineras.ui.list

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BusquedaTest {
    private fun item(id: String, rotulo: String, localidad: String, precio: Double, km: Double?) =
        ItemGasolinera(gasolineraDePrueba(id = id, rotulo = rotulo, localidad = localidad), precio, km)

    @Test
    fun marcasPorPrefijoSinTildesYMaximoDos() {
        val r = sugerenciasLocales("rep", emptyList(), listOf("REPSOL", "CEPSA", "REPSOL BUTANO", "BP"))
        assertEquals(listOf("REPSOL", "REPSOL BUTANO"), r.marcas)
    }

    @Test
    fun gasolinerasPorNombreOLocalidadOrdenadasPorDistancia() {
        val items = listOf(
            item("1", "BALLENOIL", "MADRID", 1.70, 5.0),
            item("2", "BALLENOIL", "GETAFE", 1.69, 2.0),
            item("3", "REPSOL", "ÁVILA", 1.80, 1.0)
        )
        assertEquals(listOf("2", "1"), sugerenciasLocales("ballen", items, emptyList()).gasolineras.map { it.gasolinera.id })
        assertEquals(listOf("3"), sugerenciasLocales("avila", items, emptyList()).gasolineras.map { it.gasolinera.id })
    }

    @Test
    fun textoCortoNoSugiereNada() {
        assertTrue(sugerenciasLocales("r", emptyList(), listOf("REPSOL")).vacia)
    }
}
```
`gasolineraDePrueba(...)`: si ya existe un helper de construcción en `ConstruirUiStateTest`, extráelo a `commonTest/.../ui/list/Datos.kt` y reutilízalo; si no, créalo ahí con valores por defecto para todos los campos de `Gasolinera`.

- [ ] **Step 2: Rojo**

Run: tests → FAIL

- [ ] **Step 3: Busqueda.kt**
```kotlin
package com.example.gasolineras.ui.list

import com.example.gasolineras.data.remote.Lugar

/** Lo que se ofrece mientras se escribe en el buscador. */
data class Sugerencias(
    val marcas: List<String> = emptyList(),
    val gasolineras: List<ItemGasolinera> = emptyList(),
    val lugares: List<Lugar> = emptyList(),
    val buscandoLugares: Boolean = false
) {
    val vacia: Boolean get() = marcas.isEmpty() && gasolineras.isEmpty() && lugares.isEmpty() && !buscandoLugares
}

internal const val MIN_CARACTERES_SUGERENCIA = 2

/** Marcas por prefijo y gasolineras por rótulo, dirección o localidad (sin tildes ni mayúsculas). */
internal fun sugerenciasLocales(texto: String, items: List<ItemGasolinera>, marcas: List<String>): Sugerencias {
    val q = normalizar(texto)
    if (q.length < MIN_CARACTERES_SUGERENCIA) return Sugerencias()
    val m = marcas.filter { normalizar(it).startsWith(q) }.take(2)
    val g = items.asSequence()
        .filter { val x = it.gasolinera; normalizar(x.rotulo).contains(q) || normalizar(x.localidad).contains(q) || normalizar(x.direccion).contains(q) }
        .sortedWith(compareBy<ItemGasolinera>({ it.distanciaKm ?: Double.MAX_VALUE }, { it.precio }))
        .take(4)
        .toList()
    return Sugerencias(marcas = m, gasolineras = g)
}
```
`normalizar`: minúsculas sin tildes. Si `Gasolinera.coincide()` o `ContenidoDetalleGasolinera.sinTildes` ya lo resuelven, reutiliza eso (muévelo a `ui/format` como `internal fun sinTildes`) en vez de duplicarlo.

- [ ] **Step 4: Verde**

Run: tests → PASS

- [ ] **Step 5: ViewModel**
- Constructor: `class GasolinerasViewModel(private val repository: GasolineraRepository, private val buscarLugares: suspend (String, PuntoGeo?) -> List<Lugar> = { _, _ -> emptyList() })`. En App.kt: `GasolinerasViewModel(deps.repository, deps.rutas::buscarLugares)`.
- `val sugerencias: StateFlow<Sugerencias>`:
  - La parte local, de `combine(_busqueda, uiState)` con `sugerenciasLocales(texto, uiState.resultados, uiState.marcasDisponibles)` en `Dispatchers.Default`.
  - Los lugares, de un `_busqueda.debounce(350).distinctUntilChanged().mapLatest { if (it.trim().length >= 3) runCatching { buscarLugares(it.trim(), centro actual) }.getOrDefault(emptyList()) else emptyList() }`, que se fusiona en el estado (`buscandoLugares` vale true mientras la petición está en curso).
  - `stateIn(viewModelScope, WhileSubscribed(5_000), Sugerencias())`.
- `fun onSugerenciaMarca(marca: String)`: `_busqueda.value = ""` y `filtros.update { it.copy(marcas = setOf(marca)) }`.
- `fun onSugerenciaLugar(lugar: Lugar)`: `_busqueda.value = ""` y `onBuscarEnZona(lugar.punto)`.

- [ ] **Step 6: Petición de cámara genérica**

En `Plataforma.kt`:
```kotlin
/** Pide mover la cámara: [punto] null = a la posición del usuario. Cada [id] distinto se atiende una vez. */
data class PeticionCamara(val id: Int, val punto: PuntoGeo? = null, val encuadrarPuntos: Boolean = false)
```
- En el `expect`, sustituye `peticionCentrarUsuario: Int = 0` por `peticionCamara: PeticionCamara? = null`, y actualiza el KDoc.
- `encuadrarPuntos = true` encuadra todos los puntos actuales: es el encuadre de los resultados de una búsqueda.
- Android: el `LaunchedEffect(peticionCamara?.id)` reutiliza la lógica de "último atendido" y `porUsuario = false`.
  - Sin punto: `animateTo(usuario, max(zoom, 14.5))`.
  - Con punto: `animateTo(punto, 13.5)`.
  - Con `encuadrarPuntos`: la misma lógica del encuadre general (`ampliada`, `escalaHueco` y `escalaControles`); extráela a una función local si hace falta.
- iOS: solo la firma.
- En la pantalla, `peticionCentrar: Int` pasa a `var peticionCamara by remember { mutableStateOf<PeticionCamara?>(null) }`, y `recentrar()` crea `PeticionCamara(id = (peticionCamara?.id ?: 0) + 1)`.

- [ ] **Step 7: UI del panel**
- `val sugerencias by viewModel.sugerencias.collectAsStateWithLifecycle()` y `var buscadorConFoco by remember { mutableStateOf(false) }` (con `onFocusChanged` en el `TextField`).
- `val panelAbierto = buscadorConFoco && busqueda.trim().length >= MIN_CARACTERES_SUGERENCIA`.
- En la cabecera, `AnimatedContent(panelAbierto)`: false → `FilaCombustibles`; true → `PanelSugerencias`.
  - `PanelSugerencias` es una `Column` con `vidrioFlotante(MaterialTheme.shapes.large)`, `heightIn(max = 360.dp)` y `verticalScroll`.
  - Filas: "Solo X" con icono de filtro (`Iconos.Tune`), gasolinera con `LogoMarca(size = 28.dp)` y precio a la derecha, lugar con `Icons.Filled.Place` y nombre y detalle. Indicador `LinearWavyProgressIndicator` mientras `buscandoLugares`.
  - Un `HorizontalDivider` fino entre secciones.
  - Transición del contenido: `fadeIn(defaultEffects) togetherWith fadeOut(fastEffects)` con `SizeTransform` y `defaultSpatialSpec`.
- Al elegir:
  - Marca: `viewModel.onSugerenciaMarca`.
  - Gasolinera: `abrirFicha(id)`.
  - Lugar: `viewModel.onSugerenciaLugar(l)` y `peticionCamara = PeticionCamara(id + 1, l.punto)`.
  - En los tres casos, `focusManager.clearFocus()` y háptica `seleccion()`.
- Teclado: `keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)`, y `keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus(); peticionCamara = PeticionCamara(id + 1, encuadrarPuntos = true) })`.
- `ManejarAtras`: añade `panelAbierto -> focusManager.clearFocus()` como primer escalón y suma `panelAbierto` a `activo`.
- Háptica (ver principios): `seleccion()` al elegir una sugerencia. Al buscar con el teclado, `confirmar()` si `state.resultados` no está vacío; si lo está, `error()` y snackbar "Sin resultados para «$texto»".
- Reactividad: las sugerencias locales se calculan fuera del hilo principal (`flowOn(Dispatchers.Default)`) y el panel no espera a Photon para pintarse. Las secciones locales salen al instante y la de lugares se añade cuando llega, con `animateContentSize(defaultSpatialSpec)` solo en ese panel (es corto).

- [ ] **Step 8: Tests + build**

Run: tests y `assembleDebug` → BUILD SUCCESSFUL

- [ ] **Step 9: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/Busqueda.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasViewModel.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/platform/Plataforma.kt composeApp/src/androidMain/kotlin/com/example/gasolineras/platform/MapaGasolineras.android.kt composeApp/src/iosMain/kotlin/com/example/gasolineras/platform/Extras.ios.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt composeApp/src/commonTest
git commit -m "feat(buscador): sugerencias de marcas, gasolineras y lugares con Photon"
```

---

### Task 6: Verificación en emulador

| # | Comprobación | Esperado |
|---|---|---|
| 1 | Pantalla principal en claro | Superficies casi blancas sin tinte; acento azul; buscador, pill y recentrar en vidrio |
| 2 | Tema oscuro | Grafito sin tinte; vidrio legible |
| 3 | Tocar "Diésel" | El chip pasa de píldora a cuadrado redondeado con rebote leve, se rellena de azul y sale un check; el anterior vuelve a píldora |
| 4 | Escala de animación 0 | El chip cambia de estado sin animación y el estado se ve igual |
| 5 | Tarjeta | "1,659 €/L" en una línea; unas 4,5 tarjetas en HALF |
| 6 | Escribir "rep" | "Solo Repsol" + gasolineras Repsol cercanas |
| 7 | Escribir "toledo" | Lugares de Photon; al elegir, el mapa va a Toledo y la lista dice "en esta zona" |
| 8 | Escribir "ballenoil" + buscar | El mapa encuadra los resultados |
| 9 | Atrás con el panel abierto | Cierra el panel, no el sheet |

Al terminar, anota los resultados en `docs/designs/2026-10-16-auditoria-grill-ui.md` (sección "Verificación fase 3") y haz commit.

---

## Cobertura

| Petición | Task |
|---|---|
| Esquema más profesional (neutro + azul) | T1 |
| Mantener el toque glass | T2 (vidrio simulado sobre el mapa nativo; blur real imposible sobre osmdroid) |
| Mantener Material Expressive | T3 (morph expressive), y FAB menú y shapes que ya estaban |
| Tarjeta más pequeña, €/L en la misma línea | T4 |
| Morph del chip seleccionado | T3 |
| Buscador de lugares con Photon y de gasolineras | T5 |
| Pendiente de la Fase 1: aviso si no hay resultados a la vista | T5 (encuadrar al buscar) |
