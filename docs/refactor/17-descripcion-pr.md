## Resumen

Refactor de arquitectura de toda la app (Android + iOS, Compose Multiplatform) hecho en 10 fases con un commit por paso. **El comportamiento visible no cambia**; cambia cómo está organizado el código para que sea testeable, para que iOS compile y para dejar preparado el terreno de la web.

| Antes | Ahora |
|---|---|
| Un `GasolinerasViewModel` de ~600 líneas y una pantalla de ~1.700 | Un ViewModel por pantalla, con motores puros en el dominio y componentes pequeños |
| Favoritas, coches y repostajes en JSON; los fallos de escritura se tragaban (`runCatching`) | Room 3: lecturas con `Flow`, escrituras `suspend`, el fallo llega a la pantalla |
| Dependencias pasadas «a mano», `navigation-compose`, textos fijos en el código | Koin validado en compilación, Navigation 3, textos en recursos |
| iOS no compilaba; sin análisis estático | iOS compila; `ArchitectureTest`, detekt y advertencias como errores |

> **Cómo revisarlo (453 ficheros, +29k/−15k, la mayoría movimientos y renombrados):** lee primero `AGENTS.md` (las reglas) y `docs/refactor/14` a `16` (qué se hizo, por qué y qué falta). Cada commit es un paso del plan y deja el build en verde: se puede revisar commit a commit. Una funcionalidad completa y pequeña para leer de punta a punta: `features/garage/` (repostajes).

## Por qué (y cómo está organizado)

```
core/            código compartido: domain, data, database, network, platform, theme, ui, di, navigation…
features/<f>/    cada funcionalidad es una «rebanada vertical»:
  ├─ domain/     Kotlin puro: modelos, contratos de repositorio, motores (filtrar, ordenar, calcular)
  ├─ data/       implementaciones (Room, DataStore, Ktor) y mapeadores; las entidades no salen de aquí
  └─ ui/         ViewModel + pantalla con estado + contenido sin estado
```

La regla de fondo: **la UI y el dominio solo conocen interfaces**. Eso hace testeable cada capa con *fakes* (sin mocks) y es lo que deja la web preparada (el mismo contrato, otra implementación).

## Decisiones clave, con ejemplos

### 1. ViewModel con un solo estado y una sola entrada (`onEvent`)

Antes la UI llamaba a ~25 funciones públicas y el estado estaba repartido en cuatro flujos. Ahora cada pantalla expone **un** `uiState` y recibe **eventos** con nombre de lo que pasó en la UI:

```kotlin
sealed interface RefuelsEvent {
    data object NewRefuelSaved : RefuelsEvent
    data class RefuelDeleted(val id: String) : RefuelsEvent
    data object ErrorDismissed : RefuelsEvent
    // …
}

class RefuelsViewModel(…) : ViewModel() {
    val uiState: StateFlow<RefuelsUiState> =
        combine(refuels.items, profiles.profiles, draft, error) { … }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    fun onEvent(event: RefuelsEvent) = when (event) {   // la única función pública
        RefuelsEvent.NewRefuelSaved -> saveDraft()
        is RefuelsEvent.RefuelDeleted -> delete(event.id)
        RefuelsEvent.ErrorDismissed -> error.value = null
        // …
    }
}
```

Sin `Channel`/`SharedFlow` hacia la UI (el resultado de una acción es estado) y sin trabajo asíncrono en `init`. Beneficio: un test lee el estado y lanza eventos, sin tocar Compose.

### 2. Errores: lanzar en la capa de datos, mostrarlos como estado

`AppError` es una clase sellada; el texto que ve el usuario sale de recursos, nunca de `e.message`. Los fallos de Room se traducen en la frontera y el ViewModel los guarda en el estado:

```kotlin
// data: lo que lance Room se convierte en AppError.StorageFailure (el detalle va al log)
override suspend fun add(refuel: Refuel) = writing { dao.insert(refuel.toEntity()) }

// ViewModel: nunca runCatching sobre código suspend (se tragaría la cancelación)
viewModelScope.launch {
    runSuspendCatching { refuels.add(refuel) }.onFailure { error.value = it.toAppError() }
}

// UI: se muestra una vez y se descarta
ErrorSnackbarEffect(state.error, snackbar) { onEvent(RefuelsEvent.ErrorDismissed) }
```

### 3. Una operación = una transacción (el fallo que nos mordió)

Room emite en cada transacción confirmada. «Crear un coche y activarlo» eran dos escrituras, así que quien seguía el coche activo veía un estado intermedio (coche nuevo, no activo) y **reiniciaba la exploración del mapa**. El contrato ahora ofrece la operación entera:

```kotlin
// Antes: dos emisiones, la segunda borraba lo que estaba explorando el usuario
profiles.activate(profiles.create(name, type, vehicle, search))

// Ahora: una transacción (ProfileDao.insertAndActivate), una emisión
profiles.createAndActivate(name, type, vehicle, search)
```

Mismo criterio en `refreshAndActivate`, en el `toggle` de favoritas y en el borrado que mantiene siempre un coche activo.

### 4. Las reglas de arquitectura se hacen cumplir con un test

`ArchitectureTest` lee los `import` de cada capa y falla si se rompen las reglas (el dominio es Kotlin puro, `data` no importa UI, una funcionalidad no depende de otra, `core` solo conoce las funcionalidades en sus raíces de composición…). Hoy su lista de excepciones está **vacía**. Otra regla del mismo test impide texto fijo en la interfaz:

```kotlin
Text("Cerrar ficha")                               // ✗ falla ArchitectureTest
Text(stringResource(Res.string.detail_close))      // ✓ strings.xml
```

### 5. Navegación tipada y serializable (Navigation 3)

```kotlin
@Serializable
sealed interface Route : NavKey {
    data object Explore : Route
    data class Detail(val stationId: String) : Route
    data class ProfileEditor(val profileId: String? = null, val startBifuel: Boolean = false) : Route
}
```

La pila sobrevive a que el sistema mate el proceso, y cada entrada tiene su ViewModel. `App.kt` pasó de 448 a 115 líneas.

### 6. Calidad como puerta, no como deseo

`allWarningsAsErrors` en `:shared` y `:androidApp` (se sustituyeron las APIs obsoletas, p. ej. `AnchoredDraggableState` con `flingBehavior` en la hoja del mapa), detekt con *baseline* (solo fallan hallazgos nuevos) y compose-rules.

## Qué incluye, por fase

| Fase | Resultado | Detalle |
|---|---|---|
| 1-2 | Módulos `:androidApp` + `:shared` (AGP 9); iOS compila; proyecto Xcode y workflows manuales | `docs/refactor/07`, `08` |
| 3-4 | Spikes (Room, Koin, DataStore, Navigation 3, detekt) y red de seguridad de tests | `09`, `10` |
| 5-6 | Todo el código en inglés; `core/` + `features/`; `AppError`; Koin; DataStore; `ArchitectureTest` | `11`, `12` |
| 7-8 | MVVM + `onEvent` por funcionalidad; Explorar y ficha divididos; Navigation 3 | `13`, `14` |
| 9 | Perfiles, favoritas y repostajes en Room 3 | `15` |
| 10 | Textos a recursos, advertencias a cero, README y `AGENTS.md` al día | `16` |

## Dependencias nuevas (aprobadas en el plan; conviene revisarlas)

Room 3 (`androidx.room3` 3.0.3), KSP 2.3.12, `sqlite-bundled` 2.7.1 (+ `sqlite-bundled-jvm` solo para tests), Navigation 3 (1.2.0-rc01), DataStore 1.3.0-rc01, Koin 4.2.2 + plugin de compilador, Kermit, `ktor-client-mock` (tests), detekt 2.0.0-alpha.6 + compose-rules. Sale `navigation-compose`.

## Verificación

- `./gradlew :shared:testAndroidHostTest`: **341 tests en verde** (tres pasadas con `--rerun-tasks`).
- `:shared:detekt`, `:androidApp:assembleDebug` y la puerta de iOS (`compileKotlinIosArm64`, `…SimulatorArm64`, `compileIosMainKotlinMetadata`, `compileTestKotlinIosSimulatorArm64`): en verde, sin advertencias.
- Emulador (Pixel 9a) en cada fase que tocó la interfaz o los datos: lista y mapa, hoja arrastrable, filtros, ficha, favoritas, coches, repostajes, rotación y persistencia tras reiniciar.

## Riesgos y lo que NO está verificado

- **iOS en ejecución:** solo compila. La cascada de «atrás» de Navigation 3 (CMP-9338), Room y las transiciones se prueban con el `.ipa` (`.github/workflows/ios.yml`, aún sin lanzar). Plan B: mantener `navigation-compose` solo en iOS.
- **Sin ejecutar en emulador:** la notificación de bajada de precio y su *worker*, el widget y el banner de anuncios.
- **Datos antiguos:** `profiles.json`, `favorites.json` y `refuels.json` se abandonan sin importar (no hay usuarios ni release).
- **Antes de publicar:** quitar `fallbackToDestructiveMigration`, escribir migraciones de Room y cambiar el `applicationId` (`AGENTS.md` §11).
- **Diferencias de comportamiento conocidas:** la comparación de la ficha usa las estaciones conocidas del mismo combustible (no la lista filtrada); el borrador del editor de coche no sobrevive a que el sistema mate el proceso; la hoja del mapa liquida con `flingBehavior` (sin *decay*) y falta revisarla en tableta.
- **Fuera de alcance, a propósito:** la web, el mapa multiplataforma, alertas y anuncios en iOS, la traducción al inglés y los tests de interfaz.

## Lista de comprobación

- [x] Tests, detekt, iOS y APK en verde; sin advertencias
- [x] Sin secretos en el diff (`keystore.properties`, `admob.properties`, `local.properties` fuera de git)
- [x] `AGENTS.md`, README y `docs/refactor/` al día
- [ ] Prueba en un iPhone (`.ipa`)
- [x] Revisión de las dependencias nuevas (R2, informe 18; subidas a estable en R2b)
