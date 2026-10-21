# Verificación de la Fase 4 — Red de seguridad (2026-10-19)

> Rama `refactor/arquitectura-kmp`. Objetivo: poder dividir `GasolinerasViewModel` y renombrar todo (Fase 5) sin cambiar el comportamiento sin darse cuenta.

## Qué se ha añadido

| Pieza | Detalle |
|---|---|
| `testing/MainDispatcherHelper` | Un único planificador de pruebas para `Dispatchers.Main` y para lo que se inyecte (adaptado de `IoTInventoryApp`) |
| `testing/SeededRepository` | Un `GasolineraRepository` real con la caché ya sembrada y fresca bajo todas las claves posibles (`todas`, `prov-01`…`prov-52`): **no se hace ninguna petición HTTP** |
| **Costura de pruebas en `GasolinerasViewModel`** (único cambio de producción) | Dos parámetros con valor por defecto idéntico al de hoy: `calculo: CoroutineDispatcher = Dispatchers.Default` (antes un `flowOn(Dispatchers.Default)` fijo, en 3 sitios) y `ahoraInicial: LocalDateTime = ahoraLocal()`. Se escribió el test primero (rojo: «No parameter with name 'calculo'») y luego la costura |
| `GasolinerasViewModelCharacterizationTest` | **18 tests** del ViewModel, deterministas (hora fija, todas las estaciones 24 h, dispatcher compartido) |
| `ArchitectureTest` (`androidHostTest`) | 4 tests por lectura de *imports* con las reglas del diseño actual |

### Qué caracterizan los 18 tests del ViewModel
Lista dentro del radio por defecto; orden «Mejor» por coste real con una referencia; orden por precio; orden por distancia; sin límite de radio; cambio de combustible; precio máximo y contador de filtros activos; filtro de marca; búsqueda por texto (ignora el radio y recarga todo el país); ubicación aún desconocida (no carga nada); ubicación denegada (carga todo el país, orden por precio, sin distancias); limpiar filtros (conserva combustible y orden); búsqueda de una estación por id; media provincial con 2 y con 3 muestras; primera sincronización de perfil; cambio solo del vehículo (conserva la exploración); cambio de perfil (reinicia y sube el contador).

Hallazgos de comportamiento (suposiciones mías que el ViewModel real desmintió y que ahora quedan fijadas): **mientras la ubicación es desconocida no se carga nada**; el `ambito` pasa a «toda España» solo cuando termina la recarga; la media provincial se calcula a partir de **3** muestras.

### Reglas del `ArchitectureTest` (diseño actual)
`domain` no importa `ui`, `data` ni `platform`; `data` no importa `ui` ni `platform`; `commonMain` no importa APIs de Android ni de Apple. Lista de excepciones **exacta** (5 infracciones: `Perfil.kt` importa `ui.list.Filtros`, `Orden` y `RADIO_POR_DEFECTO_KM`; `PerfilesRepositorio` importa `ui.list.Orden` y `platform.moverReemplazando`): una infracción nueva falla, y una entrada de la lista que ya no existe también falla, así que solo puede encoger.

## Puertas

| Puerta | Resultado |
|---|---|
| `./gradlew :shared:testAndroidHostTest` | **139 tests, 0 fallos** (117 de la línea base + 18 + 4) |
| Estabilidad | 3 ejecuciones con `--rerun`: 132/132 en cada una (antes de añadir los 3 tests de perfiles y los 4 de arquitectura; la suma final se ejecutó una vez más en verde) |
| `:shared:compileTestKotlinIosSimulatorArm64` y `:shared:compileKotlinIosSimulatorArm64` | `BUILD SUCCESSFUL` |
| `:androidApp:assembleDebug` | `BUILD SUCCESSFUL` |

## Comprobación de que los tests detectan cambios (mutaciones)

Cada mutación se aplicó al código de producción, se ejecutó la suite y se restauró (comprobado con `diff` contra una copia).

| Mutación | Tests que se pusieron rojos |
|---|---|
| Invertir el orden por precio (`-it.precio`) | «orden por precio» y «ubicación denegada…» |
| Ignorar el radio (`distancia > radio * 100`) | «lista dentro del radio», «orden por distancia», «precio máximo», «orden por precio» |
| La búsqueda por texto ya no pide todo el país | «búsqueda por texto…» |
| El cambio solo de vehículo reinicia la exploración | «cambio solo del vehículo (conserva la exploración)» |
| Añadir un `import` de `ui` en `domain/util/Geo.kt` | `ArchitectureTest` de la capa `domain` |
| Añadir a la lista una excepción que ya no existe | `ArchitectureTest` de la capa `domain` |

Una primera mutación no compilaba (error mío al reescribir la comparación): no cuenta como detección y se rehízo con otra.

## Límites y decisiones

- **No se ha añadido `ktor-client-mock`** (no está en la lista de dependencias aprobadas): los tests no cubren los caminos de error de red ni las descargas parciales por provincia. Pendiente de la decisión del usuario (ver más abajo).
- **detekt no se activa en esta fase**: su línea base quedaría obsoleta con el renombrado de la Fase 5. Se activa al final de la Fase 5.
- No se han creado `FakeClock` ni utilidades que nada consuma todavía: llegan con la Fase 6 (inyección de `Clock`).
- La regla «solo `onEvent` es público en un ViewModel» no se activa hasta las Fases 7–8.
- Quedan sin caracterizar: sugerencias del buscador (Photon), estado de «cerradas al final» a nivel de ViewModel (cubierto por los tests de funciones puras de `construirUiState`) y el reinicio por volver a la app tras un rato fuera (vive en `App.kt`).

## Pendiente de decisión del usuario

**`ktor-client-mock` 3.6.0 (solo tests).** A) Añadirla: permite caracterizar errores de red y descargas parciales por provincia. B) No añadirla: la cobertura de los caminos de error queda para la Fase 6, cuando existan interfaces de repositorio y se puedan usar *fakes* sin motor HTTP simulado.
