# Perfiles de coche: Implementation Plan

> **For agentic workers:** Use `mobiai-mobile-executing-plans-with-subagents` (recommended) or `mobiai-mobile-executing-plans` to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Varios coches con nombre como perfiles (coche + preferencias de búsqueda). El perfil activo es el punto de partida de Explorar; al volver tras más de 5 minutos fuera, todo regresa a él. Si cambias algo, puedes restaurarlo o guardarlo en un perfil (el actual, otro o uno nuevo).

**Architecture:**
- Modelo y lógica pura en `domain/model/Perfil.kt`, con tests.
- Persistencia en `PerfilesRepositorio` (JSON con kotlinx.serialization, escritura atómica, migración desde `Ajustes.vehiculo`).
- `GasolinerasViewModel` aplica el perfil. `App.kt` lo cablea y observa el ciclo de vida para volver al perfil.
- UI: chip en el buscador, barra de cambios, selector de perfil, editor (pantalla nueva) y Mi coche con la lista.

**Tech Stack:** Kotlin 2.4.21, Compose Multiplatform 1.12.1, material3 1.12.0-alpha03, kotlinx.serialization 1.11, kotlinx-io 0.9.1, androidx lifecycle 2.11 (runtime-compose), kotlin.test.

**Platform:** KMP (todo en commonMain).

**Spec:** `docs/designs/2026-10-17-perfiles-coche-design.md`

**Rama:** `monolith-cottontail`. Se acumulan commits y NO se mergea. Nunca se meten datos personales del usuario en peticiones ni commits.

**Comandos** (desde la raíz, con la herramienta PowerShell):
- `cmd.exe /c .\gradlew.bat :composeApp:testDebugUnitTest --console=plain`
- `cmd.exe /c .\gradlew.bat :composeApp:assembleDebug --console=plain`

**Principios de UI** (los de siempre):
- Colores del tema (HCT).
- `MotionScheme.standard()` global y expressive solo en morphs. Todo interrumpible, sin `delay()` para secuenciar.
- "Quitar animaciones" deja el estado legible.
- Háptica con `rememberHaptica()` en el frame causal.
- Vidrio sobre el mapa con `vidrioFlotante`.
- Chips con `ChipCombustible`.
- Skill de referencia: `anthropic-skills:compose-ui-feel`.

---

## Mapa de archivos

| Archivo | Cambio |
|---|---|
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/model/Perfil.kt` | **Nuevo**: `TipoVehiculo`, `PreferenciasBusqueda`, `PerfilCoche`, `Perfiles`, `estaModificado`, `preferenciasDe`, `perfilInicial`, `debeVolverAlPerfil` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/model/Vehiculo.kt` | `@Serializable` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/data/local/PerfilesRepositorio.kt` | **Nuevo** |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasViewModel.kt` | `aplicarPerfil` |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt` | Dependencia `perfiles`, aplicar el perfil al arrancar y al cambiar, vuelta al perfil por ciclo de vida, vehículo del perfil en todas las pantallas, ruta del editor |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/ajustes/AjustesViewModel.kt` | Quitar `onVehiculoChange` (pasa a perfiles) |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/ajustes/AjustesSheet.kt` | Sin la sección "Tu coche" (se mueve al editor) |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/perfil/EditorPerfilScreen.kt` | **Nuevo**: editor (nombre, tipo, combustible, depósito, consumo, GLP, orden y radio por defecto, borrar) |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/perfil/SelectorPerfilSheet.kt` | **Nuevo**: lista para elegir, editar y añadir |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/perfil/BarraCambiosPerfil.kt` | **Nuevo**: "Cambios sin guardar · Restaurar · Guardar" y menú de guardar |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt` | Chip de perfil en el buscador y barra de cambios |
| `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/coche/MiCocheScreen.kt` | Sección "Mis coches" |
| Tests: `commonTest/.../domain/model/PerfilTest.kt`, `commonTest/.../data/local/PerfilesRepositorioTest.kt` | — |

**Dependencias:**
- T1 → T2 → T3 → T4 → T5 → T6, en serie.
- T4 y T5 tocan GasolinerasScreen.kt y App.kt, así que tampoco pueden ir en paralelo.

---

### Task 1: Modelo y lógica pura

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/model/Perfil.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/model/Vehiculo.kt` (añadir `@Serializable`)
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/domain/model/PerfilTest.kt`

- [ ] **Step 1: Test que falla**
```kotlin
package com.example.gasolineras.domain.model

import com.example.gasolineras.ui.list.Filtros
import com.example.gasolineras.ui.list.Orden
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PerfilTest {
    private val golf = PerfilCoche(
        id = "a", nombre = "Golf", vehiculo = Vehiculo(litrosDeposito = 50),
        busqueda = PreferenciasBusqueda(Combustible.DIESEL_A, Orden.PRECIO, 10, emptySet())
    )
    private val filtrosDelGolf = Filtros(combustible = Combustible.DIESEL_A, orden = Orden.PRECIO, radioKm = 10)

    @Test
    fun filtrosIgualesAlPerfilNoEstanModificados() {
        assertFalse(estaModificado(golf, filtrosDelGolf))
    }

    @Test
    fun combustibleOrdenRadioYMarcasCuentanComoCambio() {
        assertTrue(estaModificado(golf, filtrosDelGolf.copy(combustible = Combustible.GASOLINA_95_E5)))
        assertTrue(estaModificado(golf, filtrosDelGolf.copy(orden = Orden.DISTANCIA)))
        assertTrue(estaModificado(golf, filtrosDelGolf.copy(radioKm = null)))
        assertTrue(estaModificado(golf, filtrosDelGolf.copy(marcas = setOf("REPSOL"))))
    }

    @Test
    fun textoPrecioMaximoY24hNoCuentan() {
        assertFalse(estaModificado(golf, filtrosDelGolf.copy(busqueda = "toledo", precioMax = 1.7, solo24h = true)))
    }

    @Test
    fun preferenciasDeLosFiltrosActuales() {
        assertEquals(
            PreferenciasBusqueda(Combustible.GLP, Orden.DISTANCIA, null, setOf("REPSOL")),
            preferenciasDe(Filtros(combustible = Combustible.GLP, orden = Orden.DISTANCIA, radioKm = null, marcas = setOf("REPSOL")))
        )
    }

    @Test
    fun perfilInicialUsaElCocheGuardadoYSuCombustible() {
        val v = Vehiculo(litrosDeposito = 60, combustibleBase = Combustible.DIESEL_A)
        val p = perfilInicial(v, id = "x")
        assertEquals("Mi coche", p.nombre)
        assertEquals(v, p.vehiculo)
        assertEquals(Combustible.DIESEL_A, p.busqueda.combustible)
    }

    @Test
    fun vueltaAlPerfilSoloTrasCincoMinutos() {
        assertFalse(debeVolverAlPerfil(salidaMs = 0, ahoraMs = 4 * 60_000))
        assertTrue(debeVolverAlPerfil(salidaMs = 0, ahoraMs = 5 * 60_000))
        assertFalse(debeVolverAlPerfil(salidaMs = null, ahoraMs = 99 * 60_000)) // nunca salió
    }
}
```
Comprueba los nombres reales de `Combustible` (`DIESEL_A`, `GLP`, `GASOLINA_95_E5`) en `domain/model/Gasolinera.kt` y ajusta el test si difieren. Comprueba también que `Filtros` tiene `busqueda`, `combustible`, `orden`, `radioKm`, `precioMax`, `solo24h` y `marcas` (en `ui/list/Filtros.kt`).

- [ ] **Step 2: Rojo**

Run: tests → FAIL (referencias sin resolver)

- [ ] **Step 3: Implementar `Perfil.kt`**
```kotlin
package com.example.gasolineras.domain.model

import com.example.gasolineras.ui.list.Filtros
import com.example.gasolineras.ui.list.Orden
import com.example.gasolineras.ui.list.RADIO_POR_DEFECTO_KM
import kotlinx.serialization.Serializable

@Serializable
enum class TipoVehiculo { COCHE, MOTO, FURGONETA }

/** Con lo que arranca Explorar al cargar el perfil. */
@Serializable
data class PreferenciasBusqueda(
    val combustible: Combustible,
    val orden: Orden = Orden.PRECIO,
    val radioKm: Int? = RADIO_POR_DEFECTO_KM,
    /** Vacío = todas las marcas. */
    val marcas: Set<String> = emptySet()
)

@Serializable
data class PerfilCoche(
    val id: String,
    val nombre: String,
    val tipo: TipoVehiculo = TipoVehiculo.COCHE,
    val vehiculo: Vehiculo,
    val busqueda: PreferenciasBusqueda
)

/** Siempre al menos un perfil; [activoId] existe en [lista] (lo garantiza el repositorio). */
@Serializable
data class Perfiles(val lista: List<PerfilCoche>, val activoId: String) {
    val activo: PerfilCoche get() = lista.firstOrNull { it.id == activoId } ?: lista.first()
}

const val NOMBRE_PERFIL_INICIAL = "Mi coche"
const val LONGITUD_MAX_NOMBRE_PERFIL = 24

/** Tiempo fuera de la app a partir del cual se vuelve al perfil (un cambio de app rápido no cuenta). */
const val UMBRAL_VUELTA_PERFIL_MS = 5 * 60_000L

/** Lo que cuenta como "cambio respecto al perfil": combustible, orden, radio y marcas. Texto, precio máximo y 24 h son exploración temporal. */
fun estaModificado(perfil: PerfilCoche, filtros: Filtros): Boolean = preferenciasDe(filtros) != perfil.busqueda

fun preferenciasDe(filtros: Filtros): PreferenciasBusqueda =
    PreferenciasBusqueda(filtros.combustible, filtros.orden, filtros.radioKm, filtros.marcas)

fun perfilInicial(vehiculo: Vehiculo, id: String): PerfilCoche =
    PerfilCoche(id, NOMBRE_PERFIL_INICIAL, TipoVehiculo.COCHE, vehiculo, PreferenciasBusqueda(vehiculo.combustibleBase))

fun debeVolverAlPerfil(salidaMs: Long?, ahoraMs: Long): Boolean =
    salidaMs != null && ahoraMs - salidaMs >= UMBRAL_VUELTA_PERFIL_MS
```
- Añade `@Serializable` a `data class Vehiculo` (import `kotlinx.serialization.Serializable`). Sus propiedades calculadas (`get()`) no se serializan.
- `Orden` (enum en Filtros.kt) y `Combustible` (enum) se serializan por nombre sin anotación. Si el compilador pide `@Serializable`, añádelo.
- Si `domain` no debe importar `ui.list` (mira si ya pasa en el proyecto), mueve `Orden` y `RADIO_POR_DEFECTO_KM` a `domain/model/Busqueda.kt` y ajusta los imports en ui. Si ya hay imports de `ui` desde `domain`, déjalo como está.

- [ ] **Step 4: Verde**

Run: tests → PASS

- [ ] **Step 5: Commit**
```bash
git add composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/model composeApp/src/commonTest/kotlin/com/example/gasolineras/domain/model/PerfilTest.kt
git commit -m "feat(perfiles): modelo de perfil de coche y reglas de cambio y vuelta"
```

---

### Task 2: PerfilesRepositorio

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/data/local/PerfilesRepositorio.kt`
- Test: `composeApp/src/commonTest/kotlin/com/example/gasolineras/data/local/PerfilesRepositorioTest.kt`

- [ ] **Step 1: Test que falla.** Usa un directorio temporal único, con el mismo patrón que `CacheEstacionesTest` (léelo).
```kotlin
class PerfilesRepositorioTest {
    private fun dirNuevo(): String = /* mismo patrón que CacheEstacionesTest para un directorio temporal único */

    @Test
    fun sinFicheroMigraElCocheDeAjustes() {
        val dir = dirNuevo()
        val repo = PerfilesRepositorio(dir, cocheHeredado = Vehiculo(litrosDeposito = 60), nuevoId = { "id1" })
        val p = repo.perfiles.value
        assertEquals(1, p.lista.size)
        assertEquals("Mi coche", p.activo.nombre)
        assertEquals(60, p.activo.vehiculo.litrosDeposito)
    }

    @Test
    fun crearActivarActualizarYReleer() {
        val dir = dirNuevo()
        var n = 0
        val repo = PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "id${n++}" })
        val furgo = repo.crear("Furgo", TipoVehiculo.FURGONETA, Vehiculo(litrosDeposito = 80), PreferenciasBusqueda(Combustible.DIESEL_A))
        repo.activar(furgo)
        repo.actualizar(repo.perfiles.value.activo.copy(nombre = "Furgo curro"))
        val releido = PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "zz" }).perfiles.value
        assertEquals(2, releido.lista.size)
        assertEquals(furgo, releido.activoId)
        assertEquals("Furgo curro", releido.activo.nombre)
    }

    @Test
    fun noSePuedeBorrarElUltimo() {
        val repo = PerfilesRepositorio(dirNuevo(), Vehiculo(), nuevoId = { "solo" })
        assertFalse(repo.borrar("solo"))
        assertEquals(1, repo.perfiles.value.lista.size)
    }

    @Test
    fun borrarElActivoActivaElPrimero() {
        var n = 0
        val repo = PerfilesRepositorio(dirNuevo(), Vehiculo(), nuevoId = { "p${n++}" })
        val otro = repo.crear("Otro", TipoVehiculo.COCHE, Vehiculo(), PreferenciasBusqueda(Combustible.GASOLINA_95_E5))
        repo.activar(otro)
        assertTrue(repo.borrar(otro))
        assertEquals("p0", repo.perfiles.value.activoId)
    }

    @Test
    fun jsonCorruptoSeApartaYSeEmpiezaDeCero() {
        val dir = dirNuevo()
        escribir(dir, "perfiles.json", "{esto no es json")   // helper con SystemFileSystem
        val repo = PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "n" })
        assertEquals(1, repo.perfiles.value.lista.size)
        assertTrue(existe(dir, "perfiles.json.corrupto"))
    }

    @Test
    fun nombreSeRecortaYLimita() {
        var n = 0
        val repo = PerfilesRepositorio(dirNuevo(), Vehiculo(), nuevoId = { "q${n++}" })
        val id = repo.crear("   " + "x".repeat(40) + "  ", TipoVehiculo.COCHE, Vehiculo(), PreferenciasBusqueda(Combustible.GLP))
        assertEquals(24, repo.perfiles.value.lista.first { it.id == id }.nombre.length)
    }
}
```
Escribe los helpers `dirNuevo`, `escribir` y `existe` en el propio test con `kotlinx.io.files.SystemFileSystem`.

- [ ] **Step 2: Rojo**

- [ ] **Step 3: Implementar**
```kotlin
/**
 * Perfiles de coche en perfiles.json (carpeta de ajustes: sobrevive a "borrar caché").
 * La primera vez migra el coche que había en Ajustes. Escritura atómica (tmp + atomicMove).
 */
class PerfilesRepositorio(
    directorio: String,
    cocheHeredado: Vehiculo,
    private val nuevoId: () -> String = { Random.nextLong().toULong().toString(36) }
) {
    private val fichero = Path(directorio, "perfiles.json")
    private val temporal = Path(directorio, "perfiles.json.tmp")
    private val _perfiles = MutableStateFlow(leerOMigrar(cocheHeredado))
    val perfiles: StateFlow<Perfiles> = _perfiles.asStateFlow()

    fun activar(id: String) = cambiar { if (it.lista.any { p -> p.id == id }) it.copy(activoId = id) else it }

    fun crear(nombre: String, tipo: TipoVehiculo, vehiculo: Vehiculo, busqueda: PreferenciasBusqueda): String {
        val id = nuevoId()
        cambiar { it.copy(lista = it.lista + PerfilCoche(id, limpiar(nombre), tipo, vehiculo, busqueda)) }
        return id
    }

    fun actualizar(perfil: PerfilCoche) = cambiar { ps ->
        ps.copy(lista = ps.lista.map { if (it.id == perfil.id) perfil.copy(nombre = limpiar(perfil.nombre)) else it })
    }

    /** false si es el último (siempre tiene que quedar uno). */
    fun borrar(id: String): Boolean {
        val ps = _perfiles.value
        if (ps.lista.size <= 1 || ps.lista.none { it.id == id }) return false
        cambiar {
            val resto = it.lista.filterNot { p -> p.id == id }
            it.copy(lista = resto, activoId = if (it.activoId == id) resto.first().id else it.activoId)
        }
        return true
    }

    private fun limpiar(nombre: String) =
        nombre.trim().take(LONGITUD_MAX_NOMBRE_PERFIL).ifBlank { NOMBRE_PERFIL_INICIAL }

    private fun cambiar(cambio: (Perfiles) -> Perfiles) {
        _perfiles.update(cambio)
        guardar(_perfiles.value)
    }

    private fun leerOMigrar(heredado: Vehiculo): Perfiles {
        if (SystemFileSystem.exists(fichero)) {
            val leido = runCatching {
                json.decodeFromString(Perfiles.serializer(), SystemFileSystem.source(fichero).buffered().use { it.readString() })
            }.getOrNull()
            if (leido != null && leido.lista.isNotEmpty()) {
                return if (leido.lista.any { it.id == leido.activoId }) leido else leido.copy(activoId = leido.lista.first().id)
            }
            // Corrupto o vacío: se aparta (no se pierde en silencio) y se empieza de cero.
            runCatching { SystemFileSystem.atomicMove(fichero, Path(fichero.parent!!, "perfiles.json.corrupto")) }
        }
        val inicial = perfilInicial(heredado, nuevoId())
        return Perfiles(listOf(inicial), inicial.id).also { guardar(it) }
    }

    private fun guardar(valor: Perfiles) {
        runCatching {
            SystemFileSystem.sink(temporal).buffered().use { it.writeString(json.encodeToString(Perfiles.serializer(), valor)) }
            SystemFileSystem.atomicMove(temporal, fichero)
        }
    }

    private companion object { val json = Json { ignoreUnknownKeys = true } }
}
```
Si `atomicMove` no sobrescribe un destino existente en alguna plataforma (compruébalo en kotlinx-io 0.9.1), haz `delete(fichero, mustExist = false)` antes, y documenta el riesgo.

- [ ] **Step 4: Verde.** Run: tests → PASS
- [ ] **Step 5: Commit** `feat(perfiles): repositorio JSON con migracion y escritura atomica`

---

### Task 3: Cablear perfiles en ViewModel y App

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasViewModel.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/ajustes/AjustesViewModel.kt`

- [ ] **Step 1: `aplicarPerfil` en el ViewModel**
```kotlin
    /** Vuelve al perfil: filtros por defecto con su combustible, orden, radio, marcas y coche; sin texto ni zona. */
    fun aplicarPerfil(perfil: PerfilCoche) {
        _busqueda.value = ""
        zona.value = null
        filtros.value = Filtros(
            combustible = perfil.busqueda.combustible,
            orden = perfil.busqueda.orden,
            radioKm = perfil.busqueda.radioKm,
            marcas = perfil.busqueda.marcas,
            vehiculo = perfil.vehiculo
        )
    }
```
Exponer los filtros: `uiState.filtros` ya los lleva (con el texto con debounce). Para `estaModificado` basta con eso.

- [ ] **Step 2: App.kt**
- En `Dependencias`, `val perfiles = PerfilesRepositorio(ajustesDir, cocheHeredado = AjustesRepositorio(ajustesDir).leer().vehiculo)`. El `AjustesRepositorio` ya existe en `App()`; pásalo a `Dependencias` si hace falta para no leer dos veces.
- `val perfiles by deps.perfiles.perfiles.collectAsStateWithLifecycle()` y `val perfilActivo = perfiles.activo`.
- Sustituye `LaunchedEffect(ajustes.vehiculo) { viewModel.onVehiculoChange(ajustes.vehiculo) }` por `LaunchedEffect(perfiles.activoId) { viewModel.aplicarPerfil(perfilActivo) }`. Así se aplica al arrancar y al cambiar de perfil.
- Edición del activo:
  - Si cambia `perfilActivo.vehiculo` (y no el `activoId`), `viewModel.onVehiculoChange(perfilActivo.vehiculo)`, sin resetear los filtros.
  - Si cambia `perfilActivo.busqueda` (el usuario editó sus preferencias), `aplicarPerfil`.
  - Implementación: `LaunchedEffect(perfilActivo.vehiculo) { viewModel.onVehiculoChange(...) }` y `LaunchedEffect(perfilActivo.busqueda) { viewModel.aplicarPerfil(perfilActivo) }`.
- **Vuelta al perfil por ciclo de vida:**
```kotlin
var salidaMs by remember { mutableStateOf<Long?>(null) }
LifecycleEventEffect(Lifecycle.Event.ON_STOP) { salidaMs = Clock.System.now().toEpochMilliseconds() }
LifecycleEventEffect(Lifecycle.Event.ON_START) {
    if (debeVolverAlPerfil(salidaMs, Clock.System.now().toEpochMilliseconds())) {
        viewModel.aplicarPerfil(deps.perfiles.perfiles.value.activo)
        peticionVolverAlPerfil++   // la pantalla cierra ficha, selección y panel al verlo cambiar
    }
    salidaMs = null
}
```
  `LifecycleEventEffect` está en `androidx.lifecycle.compose`, ya en dependencias. Comprueba que existe en 2.11 para KMP; si no, usa `LocalLifecycleOwner` + `DisposableEffect` con `LifecycleEventObserver`. Pasa `peticionVolverAlPerfil: Int` a `GasolinerasScreen`, que con un `LaunchedEffect(peticionVolverAlPerfil)` (si > 0) pone `verDetalleCompleto = false`, `seleccionMapa = null`, `zonaPendiente = null` y limpia el foco.
- Todas las pantallas que usaban `ajustes.vehiculo` (RutaScreen, MiCocheScreen, GlpScreen, onActivarBifuel) pasan a `perfilActivo.vehiculo`. `onActivarBifuel` hace `deps.perfiles.actualizar(perfilActivo.copy(vehiculo = perfilActivo.vehiculo.copy(bifuelGlp = true)))` y navega al editor del perfil activo (Task 5). Mientras no exista el editor, que abra Mi coche.
- En `AjustesViewModel`, quita `onVehiculoChange`. `Ajustes.vehiculo` sigue en el modelo y en `leer()` (la migración lo usa), pero `guardar()` deja de escribir sus líneas. Comenta que es legado.

- [ ] **Step 3: Build + tests en verde** (las pantallas siguen funcionando con el perfil "Mi coche" migrado).
- [ ] **Step 4: Commit** `feat(perfiles): explorar arranca y vuelve al perfil activo`

---

### Task 4: Chip de perfil, barra de cambios y selector

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/perfil/SelectorPerfilSheet.kt`
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/perfil/BarraCambiosPerfil.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/list/GasolinerasScreen.kt` (`BuscadorConPanel` y la cabecera)
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt` (callbacks)

**Interfaz de GasolinerasScreen (parámetros nuevos):**
```kotlin
perfiles: Perfiles,
onActivarPerfil: (String) -> Unit,
onGuardarEnPerfil: (id: String, busqueda: PreferenciasBusqueda) -> Unit,
onGuardarComoNuevo: (nombre: String, tipo: TipoVehiculo, busqueda: PreferenciasBusqueda) -> Unit,
onEditarPerfil: (id: String?) -> Unit,   // null = nuevo
peticionVolverAlPerfil: Int,
```
En App.kt:
- `onActivarPerfil = deps.perfiles::activar`.
- `onGuardarEnPerfil = { id, b -> deps.perfiles.perfiles.value.lista.first { it.id == id }.let { deps.perfiles.actualizar(it.copy(busqueda = b)) }; deps.perfiles.activar(id) }`.
- `onGuardarComoNuevo = { n, t, b -> deps.perfiles.activar(deps.perfiles.crear(n, t, perfilActivo.vehiculo, b)) }`.
- `onEditarPerfil = { navController.navigate(if (it == null) "perfil/nuevo" else "perfil/$it") }` (ruta en la Task 5).

- [ ] **Step 1: Chip de perfil** en la fila del buscador de `BuscadorConPanel`, a la izquierda del icono de lupa.
  - Contenido:
    - Icono según `TipoVehiculo`: `Iconos.DirectionsCar` para coche. Para moto y furgoneta añade iconos a `Iconos.kt` con el path de Material Symbols "two_wheeler" y "local_shipping", o usa `DirectionsCar` para los tres si no compensa. Decide tú y documéntalo.
    - Nombre: `labelLarge`, `maxLines = 1`, `widthIn(max = 96.dp)` con elipsis.
    - Si está modificado, un punto de 6 dp en primary.
  - Forma `CircleShape`, fondo `secondaryContainer`, alto de 32 dp dentro de la fila. **El alto de la fila no puede cambiar**: mide antes y después.
  - Nombre animado al cambiar de perfil: `AnimatedContent(perfil.nombre)` con `slideInVertically { it / 2 } + fadeIn` / `slideOutVertically { -it / 2 } + fadeOut`, con `MotionScheme.expressive().fastSpatialSpec()` y effects.
  - Punto: `AnimatedVisibility(scaleIn(0.6f) + fadeIn)`.
  - Semántica: `contentDescription = "Perfil: ${nombre}${if (mod) ", con cambios sin guardar" else ""}"`, `role = Role.Button`.
  - Al tocarlo se abre `SelectorPerfilSheet`.
- [ ] **Step 2: `SelectorPerfilSheet`** (ModalBottomSheet), parámetros `(perfiles, onElegir, onEditar, onAnadir, onCerrar)`.
  - Título "Tus coches".
  - Filas `selectable(role = RadioButton)`: icono del tipo, nombre (titleMedium), subtítulo "Diésel A · 50 L · 6,0 L/100" (con " · GLP" si es bifuel), RadioButton y un `IconButton(Edit)` a la derecha.
  - Al final, "Añadir coche" con icono `Add`.
  - Elegir: `haptica.seleccion()`, `onElegir(id)` y cierra.
- [ ] **Step 3: `BarraCambiosPerfil`**, visible si `estaModificado(perfiles.activo, state.filtros)`.
  - Overlay alineado TopCenter justo bajo los chips, que NO cambie `altoCabecera`, con el mismo patrón que la pill "Buscar en esta zona". Si coinciden, la barra va encima y la pill de zona baja su alto más 8 dp.
  - Píldora de vidrio con:
    - "Cambios sin guardar" (`labelLarge`).
    - `TextButton("Restaurar")`: `haptica.alternar(false)` y `onActivarPerfil(perfiles.activoId)`, más `viewModel.aplicarPerfil(perfiles.activo)`. Al reactivar el mismo id no se dispara el `LaunchedEffect`, así que llama a `aplicarPerfil` directo.
    - `FilledTonalButton("Guardar")`, que abre un `DropdownMenu` anclado al botón:
      1. "Actualizar «${activo.nombre}»" → `onGuardarEnPerfil(activoId, preferenciasDe(state.filtros))` y `haptica.confirmar()`.
      2. "Actualizar otro perfil…" (solo si hay más de 1) → submenú o diálogo con la lista de los demás → `onGuardarEnPerfil(id, …)`.
      3. "Guardar como perfil nuevo…" → `AlertDialog` con un campo de nombre (`OutlinedTextField`, máximo 24) y tres chips de tipo → `onGuardarComoNuevo(...)` y `haptica.confirmar()`.
  - Movimiento: entra con `slideInVertically { -it } + fadeIn` y sale por el mismo lado, más rápido. Spatial expressive al entrar y fast effects al salir. Al guardar con éxito la barra sale (deja de estar modificado).
  - Accesibilidad: `liveRegion = LiveRegionMode.Polite` en el texto.
- [ ] **Step 4: Build + tests**
- [ ] **Step 5: Commit** `feat(perfiles): chip de perfil en el buscador, barra de cambios y selector`

---

### Task 5: Editor de perfil, Mi coche y Ajustes

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/perfil/EditorPerfilScreen.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/ajustes/AjustesSheet.kt` (sacar `SeccionVehiculo` y `SeccionBifuel` al editor)
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/ui/coche/MiCocheScreen.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt` (rutas `perfil/{id}` y `perfil/nuevo`)

- [ ] **Step 1: `EditorPerfilScreen(perfil: PerfilCoche?, puedeBorrar: Boolean, onGuardar: (PerfilCoche) -> Unit, onBorrar: () -> Unit, onBack)`**, con `PantallaHerramienta` (título "Nuevo coche" / "Editar coche").
  - Estado local editable, inicializado con el perfil o con `perfilInicial(Vehiculo(), "")` con nombre vacío si es nuevo.
  - Campos:
    1. Nombre (`OutlinedTextField`, máximo 24, obligatorio).
    2. Tipo (3 `ChipCombustible` con `sobreMapa = false`).
    3. Combustible habitual (fila de `ChipCombustible` con los principales + "Otros", igual que `FilaCombustibles`) → `busqueda.combustible`.
    4. Depósito y consumo: mueve aquí `SeccionVehiculo` de AjustesSheet sin el título "Tu coche". Hazla `internal` en el paquete `ui/perfil` y que AjustesSheet deje de usarla.
    5. GLP: mueve igual `SeccionBifuel`.
    6. "Al abrir la app": orden (`SelectorOrden`, o tres `ChipCombustible`) y radio (chips 5/10/20/50 km/Todas, mirando qué valores usa `FiltrosSheet`).
    7. "Borrar este coche" (`TextButton` en color error), desactivado si `!puedeBorrar`, con `AlertDialog` de confirmación.
  - Guardar: botón de la barra superior o FAB extendido "Guardar", habilitado si el nombre no está vacío → `onGuardar` + `haptica.confirmar()` + volver.
  - Si hay cambios sin guardar y se pulsa atrás, `AlertDialog` "¿Descartar cambios?".
- [ ] **Step 2: Rutas en App.kt**
  - `composable("perfil/{id}")`: busca el perfil y, al guardar, `deps.perfiles.actualizar(it)`.
  - `composable("perfil/nuevo")`: al guardar, `deps.perfiles.activar(deps.perfiles.crear(it.nombre, it.tipo, it.vehiculo, it.busqueda))`.
  - Borrar: `deps.perfiles.borrar(id)` y `popBackStack()`.
  - `onEditarCoche` de MiCoche y `onActivarBifuel` de GLP abren `perfil/${activoId}`.
- [ ] **Step 3: Mi coche.** La tarjeta del coche muestra `perfilActivo.nombre` como título, encima del combustible.
  - Tras ella va la sección "Mis coches": filas de perfiles (como en el selector) con el activo marcado. Tocar una fila la activa (`haptica.seleccion()`); el lápiz la edita. Al final, "Añadir coche".
  - `MiCocheScreen` recibe `perfiles: Perfiles`, `onActivar` y `onEditar(id?)`.
- [ ] **Step 4: AjustesSheet** pierde "Tu coche" y "Coche bifuel (GLP)", y sus parámetros `onVehiculoChange`/`vehiculo`. Actualiza las llamadas en App.kt y GasolinerasScreen.kt.
- [ ] **Step 5: Build + tests**
- [ ] **Step 6: Commit** `feat(perfiles): editor de coche, lista en Mi coche y ajustes sin coche`

---

### Task 6: Verificación en emulador

Instala sobre la versión actual sin desinstalar: así se prueba la migración del coche existente.

| # | Comprobación | Esperado |
|---|---|---|
| 1 | Primer arranque tras actualizar | Chip "Mi coche" con los datos de antes (depósito y consumo) |
| 2 | Cambiar el combustible a GLP | Punto en el chip y barra "Cambios sin guardar" |
| 3 | Restaurar | Vuelve el combustible del perfil y la barra sale |
| 4 | Guardar como nuevo "Furgo" (tipo furgoneta) | Chip "Furgo", la barra sale y en el selector hay 2 perfiles |
| 5 | Elegir "Mi coche" en el selector | El chip cambia con animación y el combustible vuelve |
| 6 | Cambiar el orden, enviar la app a segundo plano 6 min (o adelantar el reloj del emulador) y volver | Todo vuelve al perfil y la barra no está |
| 7 | Volver tras 1 min | Se mantiene lo que había |
| 8 | Editor: borrar "Furgo" | Queda 1 perfil y no se puede borrar el último |
| 9 | Ajustes | Ya no tiene "Tu coche" |
| 10 | Escala de animación 0 | Estados legibles |

Para el punto 6 puedes usar `adb shell input keyevent KEYCODE_HOME`. Si 6 min es mucho, baja `UMBRAL_VUELTA_PERFIL_MS` solo en local para probar y no lo commitees.

Anota los resultados en `docs/designs/2026-10-17-perfiles-coche-design.md` (sección "Verificación") y haz commit.

---

## Cobertura de la spec

| Requisito | Task |
|---|---|
| Modelo (perfil = coche + búsqueda; tipo y nombre) | T1 |
| JSON, migración, corrupto apartado, escritura atómica | T2 |
| Arranque y cambio de perfil aplican sus preferencias | T3 |
| Vuelta al perfil tras 5 min | T1 (regla) + T3 (ciclo de vida) |
| "Modificado" solo por combustible, orden, radio y marcas | T1 + T4 |
| Restaurar / actualizar actual / actualizar otro / nuevo | T4 |
| Chip en el buscador + selector | T4 |
| Editor, Mi coche con lista y Ajustes sin coche | T5 |
| Morph y háptica | T4, T5 |
| Pendiente "Barata / Cercana / Equilibrada" | Fuera de este plan (grill aparte) |
