# Fase 2 — Tarjeta, logos y pines: Implementation Plan

> **For agentic workers:** Use `mobiai-mobile-executing-plans-with-subagents` (recommended) or `mobiai-mobile-executing-plans` to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Tarjeta de gasolinera compacta y decidible en menos de 2 segundos: logo de marca, precio por litro grande, "Llenar X €", apertura en vivo y ahorro en texto. Pines del mapa como píldora de color con el logo pequeño.

**Architecture:**
- Un registro común de logos (`LogosMarca.kt`) describe cada marca con trazos SVG en una caja de 24×24 y sus colores.
- Ese mismo dato se pinta de dos formas:
  - Como `ImageVector` en Compose (tarjetas de Explorar, Favoritas y Ruta).
  - Como `Bitmap` en el Canvas de osmdroid (pines Android, en una capa nueva `CapaPildoras` por encima de la de puntos).
- La lógica pura (coste de llenado, ahorro visible, texto corto de apertura, marca) va en `commonMain` con tests.

**Tech Stack:** Kotlin 2.4.21, Compose Multiplatform 1.12.1, material3 1.12.0-alpha03, osmdroid 6.1.20, kotlin.test.

**Platform:** KMP. Lo común se hace una vez. La capa de píldoras es solo Android; iOS sigue con sus anotaciones básicas (pendiente, igual que en la Fase 1).

**Rama:** `monolith-cottontail`. Se acumulan commits. **No se mergea** hasta que el usuario lo revise en la app.

**Decisión de logos:** se prueban aproximaciones vectoriales propias. Si al verlas no convencen, el siguiente paso es buscar los logos oficiales (kits de prensa) y sustituir los trazos del registro, sin tocar el resto del código.

---

## Mapa de archivos

| Archivo | Cambio |
|---|---|
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/util/Marcas.kt` | Añadir PLENOIL a las marcas conocidas |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/util/Llenado.kt` | **Nuevo**: `costeLlenado()`, `ahorroVisible()` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/format/Formatos.kt` | `textoAperturaCorto()`, `formatearEuros()` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/theme/LogosMarca.kt` | **Nuevo**: registro de logos, `logoDe(marca)`, `imageVectorDe(logo)` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/LogoMarca.kt` | **Nuevo**: composable `LogoMarca(rotulo, size)` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt` | `GasolineraCard` rediseñada; `PuntoMapa(marca = …)` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/ListaPaginada.kt` | Pasar `litrosDeposito` a la tarjeta |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/favoritas/FavoritasScreen.kt` | Avatar → `LogoMarca` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/ruta/RutaScreen.kt` | Avatar → `LogoMarca`; `PuntoMapa(marca = …)` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/platform/Plataforma.kt` | `PuntoMapa.marca` |
| `composeApp/src/androidMain/kotlin/com/example/gasolineras/platform/CapaPildoras.kt` | **Nuevo**: overlay osmdroid de píldoras con logo |
| `composeApp/src/androidMain/kotlin/com/example/gasolineras/platform/MapaGasolineras.android.kt` | Usar `CapaPildoras` a partir de `ZOOM_ETIQUETAS` |
| Tests: `commonTest/.../domain/util/LlenadoTest.kt`, `commonTest/.../domain/util/MarcasTest.kt`, `commonTest/.../ui/format/FormatosTest.kt`, `commonTest/.../ui/theme/LogosMarcaTest.kt` | — |

**Dependencias:**
- T1 (lógica) y T2 (logos) son independientes entre sí.
- T3 (tarjeta) depende de T1 y T2.
- T4 (Favoritas y Ruta) depende de T2.
- T5 (pines) depende de T2 y toca GasolinerasScreen.kt y RutaScreen.kt, que también tocan T3 y T4.
- Por eso todo va **en serie**: T1 → T2 → T3 → T4 → T5 → T6.

**Comandos** (desde la raíz, con la herramienta PowerShell):
- Tests: `cmd.exe /c .\gradlew.bat :composeApp:testDebugUnitTest`
- Build: `cmd.exe /c .\gradlew.bat :composeApp:assembleDebug`

---

### Task 1: Lógica de la tarjeta (llenado, ahorro, apertura corta, marca)

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/util/Llenado.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/util/Marcas.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/format/Formatos.kt`
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/domain/util/LlenadoTest.kt`, `composeApp/src/commonTest/kotlin/com/example/gasolineras/domain/util/MarcasTest.kt`, `composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/format/FormatosTest.kt`

- [ ] **Step 1: Tests que fallan**

`LlenadoTest.kt`:
```kotlin
package com.example.gasolineras.domain.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LlenadoTest {
    @Test
    fun costeLlenadoMultiplicaPrecioPorLitros() {
        assertEquals(82.95, costeLlenado(precio = 1.659, litros = 50)!!, 0.001)
    }

    @Test
    fun sinDepositoNoHayCoste() {
        assertNull(costeLlenado(precio = 1.659, litros = 0))
    }

    @Test
    fun elAhorroSoloSeMuestraDesdeTresCentimos() {
        assertNull(ahorroVisible(precio = 1.70, media = 1.72, muestras = 10))      // 0,02
        assertEquals(0.08, ahorroVisible(precio = 1.70, media = 1.78, muestras = 10)!!, 1e-9)
        assertNull(ahorroVisible(precio = 1.70, media = 1.78, muestras = 2))       // media poco fiable
        assertNull(ahorroVisible(precio = 1.80, media = 1.78, muestras = 10))      // más cara
    }
}
```
`MarcasTest.kt`:
```kotlin
package com.example.gasolineras.domain.util

import kotlin.test.Test
import kotlin.test.assertEquals

class MarcasTest {
    @Test
    fun reconocePlenoilYMarcasCompuestas() {
        assertEquals("PLENOIL", marcaDe("PLENOIL ALCORCON"))
        assertEquals("REPSOL", marcaDe("E.S. REPSOL - LA ELIPA"))
        assertEquals(MARCA_OTRAS, marcaDe("GASOLINERA PACO"))
    }
}
```
Añadir a `FormatosTest`:
```kotlin
    @Test
    fun aperturaCortaCabeEnLaTarjeta() {
        assertEquals("24 h", textoAperturaCorto(EstadoApertura.Abierta24h))
        assertEquals("Cierra 22:00", textoAperturaCorto(EstadoApertura.Abierta(cierraMin = 22 * 60)))
        assertEquals("Cierra 0:00", textoAperturaCorto(EstadoApertura.Abierta(cierraMin = 24 * 60)))
        assertEquals("Abre 6:30", textoAperturaCorto(EstadoApertura.Cerrada(abreDia = null, abreMin = 6 * 60 + 30)))
        assertEquals("Abre lun 6:00", textoAperturaCorto(EstadoApertura.Cerrada(abreDia = DayOfWeek.MONDAY, abreMin = 6 * 60)))
    }

    @Test
    fun eurosSinDecimalesSiSonMasDeDiez() {
        assertEquals("83 €", formatearEuros(82.95))
        assertEquals("9,50 €", formatearEuros(9.5))
    }
```
(Imports: `com.example.gasolineras.domain.util.EstadoApertura` y `kotlinx.datetime.DayOfWeek`.)

- [ ] **Step 2: Ejecutar y ver que fallan**

Run: `cmd.exe /c .\gradlew.bat :composeApp:testDebugUnitTest`
Expected: FAIL (referencias sin resolver)

- [ ] **Step 3: Implementar**

`Llenado.kt`:
```kotlin
package com.example.gasolineras.domain.util

/** Lo que cuesta llenar un depósito de [litros] vacío; null si no hay depósito configurado. */
fun costeLlenado(precio: Double, litros: Int): Double? = if (litros <= 0) null else precio * litros

/** Umbral para que el ahorro frente a la media se note (por debajo es ruido de redondeo). */
const val AHORRO_MINIMO_VISIBLE = 0.03

/** €/L más barata que la media de la provincia, solo si es fiable (≥ 3 muestras) y se nota. */
fun ahorroVisible(precio: Double, media: Double, muestras: Int): Double? {
    if (muestras < 3) return null
    val ahorro = media - precio
    return ahorro.takeIf { it >= AHORRO_MINIMO_VISIBLE - 1e-9 }
}
```
`Marcas.kt`: añadir `"PLENOIL"` a `MARCAS_CONOCIDAS`.

`Formatos.kt` (junto a `textoApertura`):
```kotlin
private val DIA_CORTO = listOf("lun", "mar", "mié", "jue", "vie", "sáb", "dom")

/** Versión para la tarjeta: "24 h", "Cierra 22:00", "Abre lun 6:00". */
fun textoAperturaCorto(estado: EstadoApertura): String = when (estado) {
    EstadoApertura.Abierta24h -> "24 h"
    is EstadoApertura.Abierta -> "Cierra ${hora(estado.cierraMin)}"
    is EstadoApertura.Cerrada -> {
        val dia = estado.abreDia?.let { "${DIA_CORTO[it.ordinal]} " }.orEmpty()
        "Abre $dia${hora(estado.abreMin)}"
    }
}

/** "83 €" para importes de depósito; "9,50 €" para importes pequeños. */
fun formatearEuros(importe: Double): String =
    if (importe >= 10) "${importe.roundToInt()} €" else formatearDecimal(importe, 2) + " €"
```
Usa el estilo de escapes unicode del archivo para las tildes (`mié`, `sáb`).

- [ ] **Step 4: Tests en verde**

Run: `cmd.exe /c .\gradlew.bat :composeApp:testDebugUnitTest`
Expected: PASS

- [ ] **Step 5: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/util/Llenado.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/util/Marcas.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/format/Formatos.kt composeApp/src/commonTest/kotlin/com/example/gasolineras/domain/util/LlenadoTest.kt composeApp/src/commonTest/kotlin/com/example/gasolineras/domain/util/MarcasTest.kt composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/format/FormatosTest.kt
git commit -m "feat(tarjeta): coste de llenado, ahorro visible, apertura corta y PLENOIL"
```

---

### Task 2: Registro de logos y composable `LogoMarca`

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/theme/LogosMarca.kt`
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/LogoMarca.kt`
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/theme/LogosMarcaTest.kt`

- [ ] **Step 1: Test que falla**
```kotlin
package com.example.gasolineras.ui.theme

import androidx.compose.ui.graphics.vector.PathParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LogosMarcaTest {
    @Test
    fun lasMarcasPrincipalesTienenLogo() {
        listOf("REPSOL", "CEPSA", "MOEVE", "BP", "SHELL", "GALP", "PLENOIL", "BALLENOIL",
            "PETRONOR", "CAMPSA", "CARREFOUR", "ALCAMPO", "PETROPRIX", "Q8", "AVIA", "DISA")
            .forEach { assertNotNull(logoDe(it), "falta logo de $it") }
    }

    @Test
    fun marcaDesconocidaNoTieneLogo() {
        assertNull(logoDe("OTRAS"))
    }

    @Test
    fun todosLosTrazosSonSvgValidoDentroDe24() {
        LOGOS.values.forEach { logo ->
            assertTrue(logo.trazos.isNotEmpty(), "${logo.marca} sin trazos")
            logo.trazos.forEach { t ->
                val nodos = PathParser().parsePathString(t.path).toNodes()
                assertTrue(nodos.isNotEmpty(), "${logo.marca}: path vacío")
            }
        }
    }

    @Test
    fun cepsaYMoeveCompartenLogo() {
        assertEquals(logoDe("CEPSA"), logoDe("MOEVE"))
    }
}
```

- [ ] **Step 2: Ejecutar y ver que falla**

Run: `cmd.exe /c .\gradlew.bat :composeApp:testDebugUnitTest --tests "com.example.gasolineras.ui.theme.LogosMarcaTest"`
Expected: FAIL (referencias sin resolver)

- [ ] **Step 3: `LogosMarca.kt`**

Estructura obligatoria:
```kotlin
package com.example.gasolineras.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Un trazo SVG (caja 24×24) con su color de relleno ARGB. */
data class TrazoLogo(val path: String, val color: Long)

/**
 * Aproximación propia y simplificada de la identidad de una marca (NO es el logo oficial):
 * fondo de color corporativo y unos pocos trazos. Si se consiguen los SVG oficiales, basta con
 * cambiar [trazos] y [fondo] aquí; tarjetas y pines lo leen de este registro.
 */
data class LogoMarca(val marca: String, val fondo: Long, val trazos: List<TrazoLogo>)

internal val LOGOS: Map<String, LogoMarca> = listOf(
    // … una entrada por marca (tabla de abajo)
).associateBy { it.marca }

/** Alias: marcas que comparten identidad. */
private val ALIAS = mapOf("MOEVE" to "CEPSA")

fun logoDe(marca: String): LogoMarca? = LOGOS[ALIAS[marca] ?: marca]

/** El mismo logo como ImageVector de 24×24 (el fondo lo pone el contenedor). */
fun LogoMarca.imageVector(): ImageVector =
    ImageVector.Builder(name = marca, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .apply { trazos.forEach { addPath(PathParser().parsePathString(it.path).toNodes(), fill = SolidColor(Color(it.color))) } }
        .build()
```
Diseño de cada aproximación. Son formas geométricas simples, rellenas y sin texto salvo donde se indica. Escribe los paths a mano dentro del viewBox 0–24, con un margen interior de 3 a 4 unidades para que respiren dentro del badge:

| Marca | Fondo | Trazos |
|---|---|---|
| REPSOL | `0xFFFFFFFF` | Tres bandas diagonales paralelas (paralelogramos) de abajo-izquierda a arriba-derecha: naranja `0xFFFF8200`, rojo `0xFFE4002B` y amarillo `0xFFFFC72C` |
| CEPSA (MOEVE) | `0xFFFFFFFF` | Dos semicírculos enfrentados que forman un círculo partido en diagonal: rojo `0xFFDA291C` arriba-izquierda y azul `0xFF003DA5` abajo-derecha |
| BP | `0xFF007F00` | Flor tipo helios: círculo central amarillo `0xFFFFE600`, anillo blanco y 8 pétalos verde claro `0xFF99CC00` alrededor |
| SHELL | `0xFFDD1D21` | Concha amarilla `0xFFFFD500`: abanico de 5 gajos sobre una base, semicírculo festoneado |
| GALP | `0xFFFFFFFF` | Círculo naranja `0xFFFF6A13` con una G blanca (arco de 300° grueso con una barra) |
| PLENOIL | `0xFF0055A5` | Gota blanca centrada, con una franja verde lima `0xFFB5D334` horizontal a media altura dentro de la gota |
| BALLENOIL | `0xFF00A0DF` | Silueta de ballena blanca: elipse de cuerpo, cola en V a la derecha y chorro de dos gotas arriba |
| PETRONOR | `0xFF00843D` | Rombo blanco con un rombo naranja `0xFFFF8200` más pequeño dentro |
| CAMPSA | `0xFFFFFFFF` | Escudo rojo `0xFFC8102E` con una franja amarilla `0xFFFFCD00` horizontal |
| CARREFOUR | `0xFFFFFFFF` | Dos puntas de flecha enfrentadas formando una "C" implícita: roja `0xFFE30613` a la izquierda y azul `0xFF004E9F` a la derecha |
| ALCAMPO | `0xFFFFFFFF` | Pájaro estilizado: dos arcos (alas) en rojo `0xFFE2001A` y verde `0xFF009B3A` |
| PETROPRIX | `0xFFFFD100` | Surtidor estilizado negro `0xFF1D1D1B` (rectángulo con manguera en gancho) |
| Q8 | `0xFF1F3F87` | Dos velas latinas (triángulos) en naranja `0xFFFF7F00` |
| AVIA | `0xFFE30613` | Chevron blanco (V invertida gruesa) |
| DISA | `0xFF003B7A` | Tres ondas horizontales blancas apiladas |
| ESCLATOIL | `0xFF6CB33F` | Gota blanca |
| EROSKI | `0xFFE2001A` | Círculo blanco con una "e" roja (arco de 300° + barra horizontal) |
| VALCARCE | `0xFF0069B4` | Triángulo blanco hacia arriba |
| TAMOIL | `0xFFED1C24` | Elipse blanca con un óvalo verde `0xFF009245` dentro |
| AGLA | `0xFF00A859` | Hoja blanca (dos arcos que se juntan en punta) |

Las marcas conocidas sin entrada (PLENERGY) y las desconocidas (OTRAS) caen al monograma.

- [ ] **Step 4: `LogoMarca.kt` (composable)**
```kotlin
package com.example.gasolineras.ui.componentes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.gasolineras.domain.util.marcaDe
import com.example.gasolineras.domain.util.monogramaMarca
import com.example.gasolineras.ui.theme.imageVector
import com.example.gasolineras.ui.theme.logoDe

/** Logo de la marca del [rotulo] o, si no hay aproximación, su monograma sobre primaryContainer. */
@Composable
fun LogoMarca(rotulo: String, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val logo = remember(rotulo) { logoDe(marcaDe(rotulo)) }
    val vector = remember(logo) { logo?.imageVector() }
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(size * 0.28f),
        color = logo?.let { Color(it.fondo) } ?: MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        // Fondos blancos: sin borde se pierden sobre la superficie clara.
        border = if (logo?.fondo == 0xFFFFFFFF) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (vector != null) {
                // tint = Unspecified: los trazos llevan su propio color.
                Icon(vector, contentDescription = null, tint = Color.Unspecified, modifier = Modifier.padding(size * 0.12f))
            } else {
                Text(monogramaMarca(rotulo), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}
```
Pon el `BorderStroke` con import normal; aquí se escribe completo solo para que se lea.

- [ ] **Step 5: Tests en verde y build**

Run: `cmd.exe /c .\gradlew.bat :composeApp:testDebugUnitTest :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/theme/LogosMarca.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/LogoMarca.kt composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/theme/LogosMarcaTest.kt
git commit -m "feat(marcas): registro de logos aproximados y componente LogoMarca"
```

---

### Task 3: GasolineraCard compacta

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt` (función `GasolineraCard` y llamada en el modo "estación seleccionada")
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/ListaPaginada.kt`

**Diseño:**
```
┌──────────────────────────────────────────────────────┐
│ [LOGO]  ALCAMPO                         ┌──────────┐ │
│  40dp   Calle José Paulete · Madrid     │ ↓ 1,659  │ │
│         4,9 km · ● 24 h                 │    €/L   │ │
│         0,13 € menos que la media       └──────────┘ │
│                                          Llenar 83 € │
└──────────────────────────────────────────────────────┘
```
- Sin chip de provincia ni chips de distancia o apertura: todo es texto en línea, y el punto de color lleva el estado de apertura.
- La línea de ahorro es texto `labelMedium` en `coloresPrecio.barato` y solo aparece si `ahorroVisible(...) != null`.
- "Llenar X €" en `labelSmall` `onSurfaceVariant`, alineado a la derecha bajo la píldora. Solo aparece si `costeLlenado(...) != null`.

- [ ] **Step 1: Firma**

Añade a `GasolineraCard` el parámetro `litrosDeposito: Int = 0`.
- En `ListaPaginada` pásale `litrosDeposito = litrosDeposito`, con un parámetro nuevo `litrosDeposito: Int` en `ListaPaginada`.
- Desde `ContenidoSheetGasolineras`, pasa `state.filtros.vehiculo.litrosDeposito`, tanto a `ListaPaginada` como a la tarjeta de la estación seleccionada.

- [ ] **Step 2: Cuerpo nuevo**

Sustituye el contenido del `Card` de `GasolineraCard` (conserva la semántica `clearAndSetSemantics` y el `sharedBounds`):
```kotlin
    val coste = costeLlenado(item.precio, litrosDeposito)
    val ahorro = mediaProvincial?.let { ahorroVisible(item.precio, it.media, it.muestras) }
    val apertura = estadoAperturaActual?.let { textoAperturaCorto(it) } ?: if (g.abre24h) "24 h" else null
```
```kotlin
        Row(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .clearAndSetSemantics { contentDescription = descripcion },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LogoMarca(rotulo = g.rotulo)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (localidad.isNotBlank()) "$direccion · $localidad" else direccion,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.distanciaKm?.let {
                        Text(formatearDistancia(it), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (item.distanciaKm != null && apertura != null) {
                        Text("·", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (apertura != null) {
                        if (dotColor != null) Box(Modifier.size(6.dp).background(dotColor, CircleShape))
                        Text(apertura, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
                if (ahorro != null) {
                    Text(
                        "${formatearDecimal(ahorro, 2)} € menos que la media",
                        style = MaterialTheme.typography.labelMedium,
                        color = coloresPrecio.barato,
                        maxLines = 1
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PildoraPrecio(precio = item.precio, nivel = nivel)
                if (coste != null) {
                    Text("Llenar ${formatearEuros(coste)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
```
Actualiza `descripcion` para TalkBack:
- Sustituye el texto de ahorro anterior por el de `ahorro` ("X euros por litro más barata que la media provincial").
- Añade `coste?.let { "llenar el depósito, ${formatearDecimal(it, 0)} euros" }`.
- Quita el uso de `coloresProvincia` y `provincia` si se quedan sin uso, y borra también la función privada `Etiqueta` si ya nada la usa.

- [ ] **Step 3: Build y tests**

Run: `cmd.exe /c .\gradlew.bat :composeApp:testDebugUnitTest :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/ListaPaginada.kt
git commit -m "feat(tarjeta): tarjeta compacta con logo, apertura viva, ahorro en texto y coste de llenado"
```

---

### Task 4: Logos en Favoritas y Ruta

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/favoritas/FavoritasScreen.kt:~255-265`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/ruta/RutaScreen.kt:~478-488`

- [ ] **Step 1: Sustituir avatares**

En los dos archivos, el `Surface` que contiene `Text(monogramaMarca(...))` pasa a ser `LogoMarca(rotulo = f.nombre)` en Favoritas y `LogoMarca(rotulo = g.rotulo)` en Ruta, con el mismo tamaño que tenía el avatar (mira el `Modifier.size` actual). Quita los imports que se queden sin uso.

- [ ] **Step 2: Build**

Run: `cmd.exe /c .\gradlew.bat :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/favoritas/FavoritasScreen.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/ruta/RutaScreen.kt
git commit -m "feat(marcas): logos de marca en favoritas y ruta"
```

---

### Task 5: Pines como píldora con logo (Android)

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/platform/Plataforma.kt` (`PuntoMapa`)
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt` (construcción de `puntos`)
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/ruta/RutaScreen.kt:271`
- Create: `composeApp/src/androidMain/kotlin/com/example/gasolineras/platform/CapaPildoras.kt`
- Modify: `composeApp/src/androidMain/kotlin/com/example/gasolineras/platform/MapaGasolineras.android.kt`

**Comportamiento:**
- Zoom < `ZOOM_ETIQUETAS` (12): como ahora. Puntos de color y sin etiquetas.
- Zoom ≥ 12: la capa nueva dibuja una píldora por estación visible. El fondo es el color de nivel (barato, normal o caro) y lleva el logo en círculo (16 dp) a la izquierda y el precio en negrita a la derecha. Debajo, un piquito de 5 dp que apunta a la coordenada.
- Colisiones: se recorren las estaciones visibles **de más barata a más cara** y una píldora que se solaparía con otra ya dibujada se omite (su punto sigue visible debajo). Máximo 120 píldoras por frame.
- Seleccionada: se dibuja la última (encima de todo), 1,2× más grande y con sombra (`setShadowLayer`); el punto seleccionado de la capa base ya existe.
- Toque: la capa responde a `onSingleTapConfirmed` comprobando las píldoras dibujadas en el último frame (de arriba abajo). Si acierta, llama a `alClick(id)` y consume el toque; si no, lo deja pasar a la capa de puntos.
- Con la capa de píldoras activa, la capa base desactiva sus etiquetas: `setMinZoomShowLabels` a un valor muy alto. Así no hay precios duplicados.

- [ ] **Step 1: `PuntoMapa.marca`**

En `Plataforma.kt` añade al final de `PuntoMapa` `val marca: String = ""` ("Marca normalizada (marcaDe); vacío = sin logo") y `val precio: Double = 0.0` (para ordenar las píldoras de barata a cara). En `GasolinerasScreen` (construcción de `puntos`) pasa `marca = g.marca, precio = item.precio`, y en `RutaScreen.kt:271` pasa `marca = e.gasolinera.marca, precio = e.precio`.

- [ ] **Step 2: Bitmaps de logo (cache)**

En `CapaPildoras.kt`:
```kotlin
/** Pinta el logo común (24×24) en un bitmap circular de [ladoPx]; cacheado por marca. */
internal class CacheLogos(private val ladoPx: Int) {
    private val cache = HashMap<String, Bitmap?>()
    fun de(marca: String): Bitmap? = cache.getOrPut(marca) {
        val logo = logoDe(marca) ?: return@getOrPut null
        val bmp = Bitmap.createBitmap(ladoPx, ladoPx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val r = ladoPx / 2f
        c.drawCircle(r, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = logo.fondo.toInt() })
        val escala = ladoPx / 24f * 0.76f
        c.translate(ladoPx * 0.12f, ladoPx * 0.12f)
        c.scale(escala, escala)
        logo.trazos.forEach { t ->
            val path = PathParser().parsePathString(t.path).toPath().asAndroidPath()
            c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = t.color.toInt() })
        }
        bmp
    }
}
```
(Imports: `androidx.compose.ui.graphics.vector.PathParser` y `androidx.compose.ui.graphics.asAndroidPath`.)

- [ ] **Step 3: Overlay**

`class CapaPildoras(puntos: List<PuntoMapa>, colores: Map<NivelPrecio, Int>, colorTexto: Int, dp: Float, alClick: (String) -> Unit) : Overlay()`, con:
- `var seleccionado: String?`.
- `draw(canvas, mapView, shadow)`:
  - Si `shadow`, o si `mapView.zoomLevelDouble < ZOOM_ETIQUETAS`, sale sin dibujar.
  - Proyecta solo los puntos dentro de `mapView.boundingBox`, ordenados por `PuntoMapa.precio` ascendente (Step 1).
  - Mide la píldora: ancho = logo + 6 dp + ancho del texto + 2×8 dp; alto = 24 dp.
  - Rechaza las que colisionen (`RectF.intersects` contra la lista de dibujadas). Dibuja con `drawRoundRect(radio 12 dp)`, piquito con `Path` y el bitmap del logo (`CacheLogos(16 dp)`); si no hay logo, solo precio.
  - Guarda los `RectF` dibujados con su id para el toque.
- `onSingleTapConfirmed(e, mapView)`: recorre los rects en orden inverso y, si alguno contiene `(e.x, e.y)`, llama a `alClick(id)` y devuelve `true`.
- Reserva los objetos `Paint`/`RectF`/`Path` como campos (no los crees en `draw`) para no generar basura por frame. Revisa con la skill `jetpack-compose-performance`/`android-profiler` si se nota jank al hacer pan con 200 puntos.

- [ ] **Step 4: Integrarla en `MapaGasolineras.android.kt`**
- En el `LaunchedEffect(puntos, …)` crea `CapaPildoras` con las mismas pinturas por nivel y añádela justo **encima** de `capaPuntos` (debajo del marcador del usuario).
- Guárdala en `capas` ampliando el array a 3, o en una variable aparte con `remember`.
- En la capa base, cambia `setMinZoomShowLabels(ZOOM_ETIQUETAS)` por `setMinZoomShowLabels(99)`.
- En el `LaunchedEffect` de selección, añade `capaPildoras?.seleccionado = seleccionado` antes de `invalidate()`.

- [ ] **Step 5: Build y tests**

Run: `cmd.exe /c .\gradlew.bat :composeApp:testDebugUnitTest :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/platform/Plataforma.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/ruta/RutaScreen.kt composeApp/src/androidMain/kotlin/com/example/gasolineras/platform/CapaPildoras.kt composeApp/src/androidMain/kotlin/com/example/gasolineras/platform/MapaGasolineras.android.kt
git commit -m "feat(mapa): pines como pildora de color con logo y sin solapes"
```

---

### Task 6: Verificación en emulador

- [ ] **Step 1: Instalar** (sin desinstalar: la firma ya coincide)
```bash
adb install -r composeApp/build/outputs/apk/debug/composeApp-debug.apk
```
- [ ] **Step 2: Checklist con captura**

| # | Comprobación | Esperado |
|---|---|---|
| 1 | Lista en HALF | Caben unas 4 tarjetas (antes 3). Logo, precio grande y "Llenar X €" visibles |
| 2 | Marcas sin logo | Monograma legible sobre primaryContainer |
| 3 | Fuente al 200 % | Nombre y dirección con elipsis; la píldora no se deforma |
| 4 | Zoom 11 → 13 | A 11 solo puntos; a 13 píldoras con logo, sin solapes y las baratas priorizadas |
| 5 | Tocar una píldora | Selecciona la estación, igual que tocar el punto |
| 6 | Seleccionada | Píldora mayor, por encima y con sombra |
| 7 | Tema oscuro | Fondos blancos de logo con borde; contraste correcto del precio |
| 8 | Favoritas y Ruta | Avatares con logo |

- [ ] **Step 3:** Anotar en `docs/designs/2026-10-16-auditoria-grill-ui.md` (sección "Verificación fase 2") y commit `docs: verificacion de la fase 2`.

---

## Cobertura de las decisiones

| Decisión | Task |
|---|---|
| Precio/L grande + "Llenar X €" debajo | T1, T3 |
| Apertura en vivo | T1, T3 (el tick por minuto ya es de la Fase 1) |
| Ahorro vs media como texto, solo ≥ 0,03 €/L | T1, T3 |
| Sin chip de provincia | T3 |
| Logos como vectores propios (aproximación) | T2, T4 |
| Pines: píldora de color + logo pequeño; la seleccionada crece | T5 |

**Fuera de alcance:** pines con logo en iOS (MapKit), tarjeta de la ficha (Fase 2 no la toca) y buscador de lugares (Fase 3).
