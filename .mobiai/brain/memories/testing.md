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
