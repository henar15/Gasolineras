# Orden "Mejor opción": Implementation Plan

> **For agentic workers:** Use `mobiai-mobile-executing-plans-with-subagents` (recommended) or `mobiai-mobile-executing-plans` to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Sustituir "Barata / Cercana / Equilibrada" por "Mejor · Barata · Cerca":
- "Mejor" es el orden por defecto y ordena por coste real (repostaje típico + desvío).
- Cada tarjeta muestra el ahorro frente a la gasolinera abierta más cercana.
- Las cerradas van al final.

**Architecture:**
- Lógica pura en `domain/util/CosteReal.kt`.
- `construirUiState` calcula coste, referencia, ahorro y apertura, y ordena. El ViewModel recibe los litros típicos y el minuto actual.
- Migración del orden en `PerfilesRepositorio` con versión de esquema.
- UI: grupo de botones conectados con morph y texto de ahorro en la tarjeta.

**Tech Stack:** Kotlin 2.4.21, Compose Multiplatform 1.12.1, material3 1.12.0-alpha03, kotlinx.serialization 1.11 (`@JsonNames`), kotlinx-datetime, kotlin.test.

**Platform:** KMP (commonMain).

**Spec:** `docs/designs/2026-10-17-orden-mejor-opcion-design.md`

**Rama:** `monolith-cottontail`. Se acumulan commits y NO se mergea. Nunca se meten datos personales del usuario en peticiones ni commits.

**Comandos** (raíz, herramienta PowerShell): `cmd.exe /c .\gradlew.bat :composeApp:testDebugUnitTest :composeApp:assembleDebug --console=plain`

**Principios de UI:**
- Colores del tema (HCT).
- `MotionScheme.standard()` global; expressive en morphs; todo interrumpible y sin `delay()`.
- Con "Quitar animaciones" el estado se sigue leyendo.
- Háptica con `rememberHaptica()`.
- Skill de referencia: `anthropic-skills:compose-ui-feel`.

**Dependencias:**
- T1 → T2 → T3 → T4 → T5, en serie.
- T2 y T3 tocan los dos `Filtros.kt`.
- T3 y T4 tocan `GasolinerasScreen.kt`.

---

### Task 1: Coste real (lógica pura)

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/util/CosteReal.kt`
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/domain/util/CosteRealTest.kt`

- [ ] **Step 1: Test que falla**
```kotlin
package com.example.gasolineras.domain.util

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Repostaje
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CosteRealTest {
    private fun rep(litros: Double) = Repostaje(id = litros.toLong(), fechaMs = 0, combustible = Combustible.GASOLINA_95_E5, litros = litros, precioLitro = 1.7)

    @Test
    fun litrosTipicosSinRepostajesSuficientesUsaElSetentaPorCiento() {
        assertEquals(35.0, litrosTipicos(emptyList(), deposito = 50), 1e-9)
        assertEquals(35.0, litrosTipicos(listOf(rep(20.0)), deposito = 50), 1e-9)
    }

    @Test
    fun litrosTipicosConDosOMasEsLaMedia() {
        assertEquals(30.0, litrosTipicos(listOf(rep(20.0), rep(40.0)), deposito = 50), 1e-9)
    }

    @Test
    fun costeRealSumaRepostajeYDesvioPorCarretera() {
        // 1,70 × 35 + 1,70 × 6/100 × 2 km × 2 × 1,3 = 59,5 + 0,5304
        assertEquals(60.0304, costeReal(precio = 1.70, distanciaKm = 2.0, litros = 35.0, consumoL100 = 6.0), 1e-4)
    }

    @Test
    fun ahorroSoloSiSuperaDiezCentimos() {
        assertNull(ahorroFrente(referencia = 60.00, coste = 59.95))
        assertEquals(2.10, ahorroFrente(referencia = 60.00, coste = 57.90)!!, 1e-9)
        assertEquals(-0.80, ahorroFrente(referencia = 60.00, coste = 60.80)!!, 1e-9)
    }

    @Test
    fun lejanaPorUnCentimoNoCompensa() {
        val cercana = costeReal(1.700, 0.5, 35.0, 6.0)
        val lejana = costeReal(1.690, 9.8, 35.0, 6.0)
        assertTrue(lejana > cercana, "a 9,8 km por 1 céntimo debe salir más cara")
    }
}
```
- [ ] **Step 2: Rojo** → FAIL (referencias sin resolver)
- [ ] **Step 3: Implementar**
```kotlin
package com.example.gasolineras.domain.util

import com.example.gasolineras.domain.model.Repostaje
import kotlin.math.abs

/** La distancia en línea recta se queda corta frente a la de carretera (un 25-40 % en ciudad). */
const val FACTOR_CARRETERA = 1.3
/** Sin historial, se supone que se echa algo menos que el depósito entero. */
const val FRACCION_DEPOSITO_TIPICA = 0.7
/** Por debajo de esto la diferencia es ruido y no se muestra. */
const val UMBRAL_AHORRO_VISIBLE_EUR = 0.10

/** Media de litros de los repostajes registrados (2 o más); si no hay suficientes, el 70 % del depósito. */
fun litrosTipicos(repostajes: List<Repostaje>, deposito: Int): Double =
    if (repostajes.size >= 2) repostajes.map { it.litros }.average() else deposito * FRACCION_DEPOSITO_TIPICA

/** Lo que cuesta repostar [litros] allí, incluido el combustible gastado en ir y volver por carretera. */
fun costeReal(precio: Double, distanciaKm: Double, litros: Double, consumoL100: Double): Double =
    precio * litros + precio * consumoL100 / 100.0 * distanciaKm * 2 * FACTOR_CARRETERA

/** Ahorro (positivo) o sobrecoste (negativo) frente a [referencia]; null si no llega a 10 céntimos. */
fun ahorroFrente(referencia: Double, coste: Double): Double? =
    (referencia - coste).takeIf { abs(it) >= UMBRAL_AHORRO_VISIBLE_EUR - 1e-9 }
```
- [ ] **Step 4: Verde**
- [ ] **Step 5: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/util/CosteReal.kt composeApp/src/commonTest/kotlin/com/example/gasolineras/domain/util/CosteRealTest.kt
git commit -m "feat(orden): coste real con repostaje tipico y desvio por carretera"
```

---

### Task 2: Enum de orden y migración de perfiles

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/Filtros.kt` (`enum class Orden` y el valor por defecto de `Filtros.orden`)
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/model/Perfil.kt` (`PreferenciasBusqueda.orden` por defecto, `Perfiles.version`)
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/data/local/PerfilesRepositorio.kt` (migración v1 → v2)
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasViewModel.kt` (rama `EQUILIBRADA` → `MEJOR`, de momento con la fórmula antigua; la Task 3 la sustituye)
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/data/local/PerfilesRepositorioTest.kt`, más los tests que referencien `EQUILIBRADA`

- [ ] **Step 1: Tests que fallan.** Añade a `PerfilesRepositorioTest` (usa los helpers `dirNuevo`/`escribir` del propio test). Escribe un `perfiles.json` de la versión 1 a mano, copiando la forma real de uno guardado (lee cómo se serializa `Perfiles` hoy y fíjate en que `encodeDefaults = true`), con tres perfiles: orden `"EQUILIBRADA"`, `"PRECIO"` y `"DISTANCIA"`, y sin campo `version`.
```kotlin
    @Test
    fun migraOrdenesDeLaVersionUno() {
        val dir = dirNuevo()
        escribir(dir, "perfiles.json", jsonVersionUnoConTresOrdenes)   // literal construido arriba
        val p = PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "x" }).perfiles.value
        assertEquals(listOf(Orden.MEJOR, Orden.MEJOR, Orden.DISTANCIA), p.lista.map { it.busqueda.orden })
        assertEquals(2, p.version)
    }

    @Test
    fun laMigracionSeGuardaYNoSeRepite() {
        val dir = dirNuevo()
        escribir(dir, "perfiles.json", jsonVersionUnoConTresOrdenes)
        val repo = PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "x" })
        // El usuario elige Barata a propósito tras la migración: no debe volver a MEJOR al releer.
        val primero = repo.perfiles.value.lista.first()
        repo.actualizar(primero.copy(busqueda = primero.busqueda.copy(orden = Orden.PRECIO)))
        val releido = PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "x" }).perfiles.value
        assertEquals(Orden.PRECIO, releido.lista.first().busqueda.orden)
    }
```
- [ ] **Step 2: Rojo**
- [ ] **Step 3: Implementar**
  - `Filtros.kt`:
```kotlin
@Serializable
enum class Orden(val etiqueta: String) {
    /** Coste real: repostaje típico + desvío. Antes "Equilibrada", con otra fórmula. */
    @JsonNames("EQUILIBRADA")
    MEJOR("Mejor"),
    PRECIO("Barata"),
    DISTANCIA("Cerca")
}
```
    Comprueba que `@JsonNames` sobre una constante de enum funciona en kotlinx.serialization 1.11; requiere `@OptIn(ExperimentalSerializationApi::class)`. Si no funciona, decodifica el JSON de perfiles con un paso previo que sustituya `"EQUILIBRADA"` por `"MEJOR"` en el `JsonElement`. `Filtros.orden` y `PreferenciasBusqueda.orden` pasan a tener `Orden.MEJOR` por defecto.
  - `Perfiles`: añade `val version: Int = 1` (los ficheros antiguos no lo tienen y se leen como 1).
  - `PerfilesRepositorio`, en `leerOMigrar`: tras decodificar, si `version < 2`, mapea `orden == PRECIO → MEJOR` en cada perfil, pon `version = 2` y guarda. Los perfiles creados de cero llevan `version = 2` desde el principio (`Perfiles(..., version = 2)`).
  - `GasolinerasViewModel.construirUiState`: cambia la rama `Orden.EQUILIBRADA` por `Orden.MEJOR` (la fórmula se cambia en la Task 3).
  - Arregla cualquier referencia a `EQUILIBRADA` en tests o UI (grep), incluido el editor de perfil y `SelectorOrden`.
- [ ] **Step 4: Verde + build**
- [ ] **Step 5: Commit** `feat(orden): orden Mejor por defecto y migracion de perfiles a version 2`

---

### Task 3: Ordenar por coste real, referencia, ahorro y cerradas

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/Filtros.kt` (`ItemGasolinera`)
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasViewModel.kt` (`construirUiState`, flujos de litros y minuto)
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt` (pasar repostajes y minuto)
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/ui/list/ConstruirUiStateTest.kt`

- [ ] **Step 1: Tests que fallan**, en `ConstruirUiStateTest` (con los helpers de `DatosDePrueba.kt`). Usa horarios que `estadoApertura` entienda: `"L-D: 24H"` para abierta y uno que esté cerrado a la hora de prueba (mira `HorarioTest.kt` para ver el formato).
```kotlin
    @Test
    fun mejorPrefiereLaCercanaAUnaLejanaPorUnCentimo() {
        // A: 1,700 a 0,5 km; B: 1,690 a 9,8 km. Barata pone B primero; Mejor pone A.
        val s = construir(orden = Orden.MEJOR, estaciones = listOf(est("A", 1.700, 0.5), est("B", 1.690, 9.8)))
        assertEquals(listOf("A", "B"), s.resultados.map { it.gasolinera.id })
    }

    @Test
    fun lasCerradasVanAlFinalEnLosTresOrdenes() {
        Orden.entries.forEach { o ->
            val s = construir(orden = o, estaciones = listOf(est("C", 1.50, 0.2, cerrada = true), est("A", 1.70, 1.0), est("B", 1.80, 2.0)))
            assertEquals("C", s.resultados.last().gasolinera.id, "orden $o")
        }
    }

    @Test
    fun laReferenciaEsLaAbiertaMasCercanaYTieneAhorroNulo() {
        val s = construir(orden = Orden.MEJOR, estaciones = listOf(est("C", 1.50, 0.2, cerrada = true), est("A", 1.70, 1.0), est("B", 1.60, 2.0)))
        val a = s.resultados.first { it.gasolinera.id == "A" }
        assertTrue(a.esReferencia); assertNull(a.ahorro)
        assertTrue((s.resultados.first { it.gasolinera.id == "B" }.ahorro ?: 0.0) > 0.0)
    }

    @Test
    fun sinUbicacionSeOrdenaPorPrecioYSinAhorro() {
        val s = construirSinUbicacion(orden = Orden.MEJOR, estaciones = listOf(est("A", 1.80, null), est("B", 1.60, null)))
        assertEquals(listOf("B", "A"), s.resultados.map { it.gasolinera.id })
        assertTrue(s.resultados.all { it.ahorro == null && !it.esReferencia })
    }
```
  Escribe los helpers `construir`, `construirSinUbicacion` y `est(id, precio, km, cerrada)` en el test. Para controlar la distancia, sitúa las estaciones a la latitud adecuada respecto a la posición, o pasa unas `Distancias` construidas a mano (es un parámetro de `construirUiState`). Lo más simple es pasar `Distancias` a mano.
- [ ] **Step 2: Rojo**
- [ ] **Step 3: Implementar**
  - `ItemGasolinera` gana `val cerrada: Boolean = false`, `val costeReal: Double? = null`, `val ahorro: Double? = null` y `val esReferencia: Boolean = false`.
  - `construirUiState(d, f, u, dist, litrosTipicos: Double, ahora: LocalDateTime)`:
    - Por cada estación, `cerrada = estadoApertura(g.horario, ahora) is EstadoApertura.Cerrada`. Comprueba la firma real en `domain/util/Horario.kt`.
    - Si hay distancia, `costeReal = costeReal(precio, km, litrosTipicos, f.vehiculo.consumoL100)`.
    - Referencia: entre las no cerradas con `costeReal`, la de menor distancia. A ella `esReferencia = true`; a las demás, `ahorro = ahorroFrente(ref.costeReal, it.costeReal)`.
    - Orden:
      - `MEJOR` por `costeReal` y después distancia.
      - `PRECIO` por precio y después distancia.
      - `DISTANCIA` por distancia y después precio.
      - Sin ubicación se fuerza PRECIO (ya existe).
      - Al final, partición estable: `resultados.sortedBy { it.cerrada }`, que es estable en Kotlin.
    - `precioMinimo` y los cuartiles no cambian.
  - En el ViewModel:
    - `private val litros = MutableStateFlow(35.0)` y `fun onRepostajes(lista: List<Repostaje>)`, que recalcula con `litrosTipicos(lista, filtros.value.vehiculo.litrosDeposito)`. Recalcula también al cambiar de vehículo: guarda la última lista y vuelve a calcular en `onVehiculoChange`.
    - `private val minuto = MutableStateFlow(ahoraLocal())` y `fun onMinuto(ahora: LocalDateTime)`.
    - `combine` acepta como mucho 5 flujos con lambda tipada. Agrupa en un `data class Contexto(val litros: Double, val ahora: LocalDateTime)`, combinado aparte, y pásalo como quinto flujo, juntando `distancias` y contexto si hace falta. Mantén el `flowOn(Dispatchers.Default)`.
  - En `App.kt`:
    - `LaunchedEffect(repostajes) { viewModel.onRepostajes(repostajes) }`, con `deps.repostajes.items`.
    - `val minuto = rememberMinutoActual(); LaunchedEffect(minuto) { viewModel.onMinuto(minuto) }`.
- [ ] **Step 4: Verde + build**
- [ ] **Step 5: Commit** `feat(orden): mejor opcion por coste real, ahorro frente a la mas cercana y cerradas al final`

---

### Task 4: UI — botones conectados, texto de ahorro y cerradas

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/componentes/BotonesConectados.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt` (cabecera del sheet: `SelectorOrden` → grupo conectado; `GasolineraCard`)
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/perfil/EditorPerfilScreen.kt` ("Al abrir la app")

- [ ] **Step 1: Componente `BotonesConectados`**
```kotlin
@Composable
internal fun <T> BotonesConectados(
    opciones: List<T>,
    seleccionada: T,
    etiqueta: (T) -> String,
    onSeleccion: (T) -> Unit,
    habilitada: (T) -> Boolean = { true },
    descripcionDeshabilitada: String? = null,
    modifier: Modifier = Modifier
)
```
- Una fila a todo el ancho, con botones de igual peso, 40 dp de alto y 2 dp de separación.
- Forma de cada botón, con radios animados:
  - Extremos exteriores: radio 20 dp (píldora).
  - Uniones interiores: 6 dp.
  - Seleccionado: las uniones interiores pasan a 20 dp, con spring `MotionScheme.expressive().fastSpatialSpec()` interpolado en dp, igual que `ChipCombustible`.
- Color:
  - Seleccionado: `primaryContainer` / `onPrimaryContainer`, con check de 18 dp que entra como en el chip.
  - No seleccionado: `surfaceContainerHigh` / `onSurface`.
  - Deshabilitado: alfa 0,38.
  - Animado con `fastEffectsSpec`.
- Semántica: `selectableGroup` en la fila y `selectable(role = RadioButton, enabled = habilitada)` en cada botón. Si no está habilitado y hay `descripcionDeshabilitada`, va en `stateDescription`.
- Háptica: la pone el llamador (`haptica.seleccion()` en `onSeleccion`).
- Con "Quitar animaciones" salta al estado final.
- [ ] **Step 2: Cabecera del sheet**
  - Línea 1: `resumenResultados(...)` + `" · desde ${formatearPrecio(precioMinimo)}"`, en una línea con elipsis.
  - Línea 2: `BotonesConectados(Orden.entries, state.filtros.orden, { it.etiqueta }, …)`.
  - Sin ubicación: `habilitada = { it == Orden.PRECIO }` y `descripcionDeshabilitada = "Activa la ubicación"`.
  - Quita `SelectorOrden` si queda sin uso.
  - La medida del peek (`altoResumen` con `onSizeChanged`) sigue funcionando con la cabecera más alta: compruébalo.
- [ ] **Step 3: Tarjeta**
  - Sustituye el texto de ahorro frente a la media por:
    - `esReferencia` → "La más cercana" (`onSurfaceVariant`).
    - `ahorro > 0` → "Ahorras ${formatearDecimal(ahorro, 2)} €" (`coloresPrecio.barato`).
    - `ahorro < 0` → "+${formatearDecimal(-ahorro, 2)} €" (`onSurfaceVariant`).
    - `null` → nada.
  - Va en la misma fila que distancia · apertura, con el mismo truncado: se corta el ahorro antes que la apertura.
  - Cerrada: el contenido de la tarjeta con `Modifier.alpha(0.6f)` (no la píldora de precio, para que el precio se siga leyendo) y el punto de apertura en `caro`.
  - TalkBack: sustituye la frase del ahorro por "ahorras X euros frente a la más cercana", "X euros más que la más cercana" o "es la más cercana", y añade "cerrada ahora" si lo está.
- [ ] **Step 4: Editor de perfil.** "Al abrir la app" usa `BotonesConectados(Orden.entries, …)` (el componente ya usa superficie opaca; aquí no hay mapa debajo).
- [ ] **Step 5: Build + tests.** Instala en el emulador con `install -r` y captura:
  - Cabecera con los tres botones.
  - Cambio a Barata (morph y lista).
  - Tarjetas con "La más cercana", "Ahorras" y "+X €".
  - Una cerrada al final.
  - El editor de perfil.
- [ ] **Step 6: Commit** `feat(orden): botones conectados Mejor-Barata-Cerca y ahorro frente a la mas cercana en la tarjeta`

---

### Task 5: Verificación

| # | Comprobación | Esperado |
|---|---|---|
| 1 | Abrir la app | "Mejor" seleccionado (el perfil migrado pasa de Barata a Mejor) |
| 2 | Primera tarjeta en Mejor | No es una lejana por pocos céntimos; las tarjetas muestran ahorro frente a la más cercana |
| 3 | Pulsar "Barata" | Morph, tick háptico y la lista por precio |
| 4 | Pulsar "Cerca" | La primera es "La más cercana" (si está abierta) |
| 5 | Cerradas | Al final y atenuadas |
| 6 | Sin permiso de ubicación (`adb shell pm revoke … ACCESS_FINE_LOCATION` + reinicio) | Solo "Barata" activa; sin ahorro |
| 7 | Escala de animación 0 | Estado legible |
| 8 | Perfil con "Cerca" guardado | Sigue en Cerca tras la migración |

Vuelve a conceder el permiso de ubicación al terminar. Anota los resultados en la spec (sección "Verificación") y haz commit.

---

## Cobertura de la spec

| Requisito | Task |
|---|---|
| Litros típicos, coste real, umbral | T1 |
| Enum Mejor/Barata/Cerca, por defecto Mejor, migración (EQUILIBRADA y PRECIO v1 → MEJOR) | T2 |
| Orden por coste, referencia abierta más cercana, ahorro, cerradas al final, sin ubicación → PRECIO | T3 |
| Botones conectados con morph y háptica, desactivados sin ubicación | T4 |
| Tarjeta con ahorro, "La más cercana" y cerradas atenuadas | T4 |
| Editor de perfil con las tres opciones | T4 |
