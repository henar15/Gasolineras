# Testing Patterns

<!--
Reusable testing patterns discovered for this project.
Append entries with: mobiai brain save testing (coming in Phase 2).
Include the problem, the pattern that solved it and a minimal example.
-->

## Linea base de tests antes del refactor

- id: linea-base-de-tests-antes-del-refactor-20261019-102553
- type: testing_pattern
- status: active
- platform: kmp
- area: testing
- date: 2026-10-19

2026-10-19: ./gradlew :composeApp:testDebugUnitTest en el worktree refactor-arquitectura -> BUILD SUCCESSFUL, 117 tests, 0 fallos (1 min con cache). Cubre dominio (coste real, horario, ruta, llenado, marcas), CacheEstaciones, PerfilesRepositorio, construirUiState y Zona/Busqueda. No cubre ViewModels ni UI. Desde Windows no se puede compilar ni probar iOS (necesita Mac).

### Files
- composeApp/src/commonTest

## Nombres de test en commonTest: sin comas (Kotlin/Native)

- id: nombres-de-test-en-commontest-sin-comas-kotlin-native-20261022-142447
- type: testing_pattern
- status: active
- platform: kmp
- date: 2026-10-22

Un nombre de test con coma (en los nombres entre acentos graves) compila en JVM pero rompe compileTestKotlinIosSimulatorArm64 con 'Name contains illegal characters'. Hay que pasar la puerta de iOS tras escribir tests nuevos, y evitar comas en los nombres.

## commonTest también se ejecuta en el navegador: sin ficheros reales

- id: commontest-tambi-n-se-ejecuta-en-el-navegador-sin-ficheros-r-20261023-130533
- type: testing_pattern
- status: active
- platform: kmp
- area: wasm
- date: 2026-10-23

### Problem
Con el target wasmJs, check/build/allTests ejecutan commonTest en Chrome sin cabeza (wasmJsBrowserTest). Los tests que crean un directorio temporal con kotlinx-io (SystemFileSystem, SystemTemporaryDirectory) fallan con «Module os cannot be imported in this environment»: el 2026-10-23, 29 de 382 (StationCacheTest, StationGasPricesTest, StationRepositoryTest, ExploreViewModelCharacterizationTest). testAndroidHostTest no lo detecta.

### Solution
En commonTest, la caché de precios con FakePriceCache; lo que pruebe ficheros reales (StationCache) va a androidHostTest. Comprobarlo con :shared:wasmJsBrowserTest.

### Files
- shared/src/commonTest/kotlin/com/example/gasolineras/core/data/StationCacheTest.kt
- shared/src/commonTest/kotlin/com/example/gasolineras/testing/FakePriceCache.kt
