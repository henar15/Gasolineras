# Borrador del PR: refactor de arquitectura (`refactor/arquitectura-kmp` → `master`)

> Borrador para pegar al abrir el PR. **No se ha hecho `push` ni se ha abierto el PR**: hace falta orden expresa (`AGENTS.md` §9). La rama está 86 commits por delante de `origin/master` y 0 por detrás (se puede integrar sin conflictos).

**Título:** `refactor: arquitectura por capas y vertical slices, Room 3, Navigation 3 y textos en recursos`

## Resumen

- **Qué es:** refactor integral de la app (Android + iOS, Compose Multiplatform) en 10 fases, sin cambiar el comportamiento visible: módulos `:androidApp` + `:shared`, `core/` + `features/<f>/{data,domain,ui}`, ViewModels con `onEvent` y un único `uiState`, motores puros en el dominio, sistema de errores (`AppError`), inyección con Koin validada en compilación, persistencia en Room 3 (datos del usuario) y DataStore (ajustes), navegación con Navigation 3, textos en recursos y análisis estático.
- **Por qué:** la lógica estaba en un ViewModel de 600 líneas y una pantalla de 1.700; la persistencia en JSON con `runCatching` que tragaba errores; iOS no compilaba; la navegación y las dependencias se pasaban «a mano». El código debía quedar preparado para la web.
- **Fuera de alcance:** la web, el mapa multiplataforma, alertas y anuncios en iOS, la traducción al inglés y los tests de UI (ver `AGENTS.md` §11).

## Qué cambia (por fase)

| Fase | Resultado | Verificación |
|---|---|---|
| 1-2 | Módulos AGP 9, iOS compila, proyecto Xcode y workflows manuales | `docs/refactor/07`, `08` |
| 3-4 | Spikes (Room, Koin, DataStore, Navigation 3, detekt) y red de seguridad de tests | `09`, `10` |
| 5-6 | Nombres en inglés, `core/` + `features/`, errores, Koin, DataStore, `ArchitectureTest` | `11`, `12` |
| 7-8 | Una funcionalidad tras otra con el patrón MVVM + `onEvent`; Explorar y ficha divididos; Navigation 3 | `13`, `14` |
| 9 | Perfiles, favoritas y repostajes en Room 3 con escrituras `suspend` y errores en el estado | `15` |
| 10 | Textos a recursos (test anti-literales), `allWarningsAsErrors`, README/AGENTS al día | `16` |

## Dependencias nuevas (aprobadas en el plan; revisar)

`androidx.room3` 3.0.3 (runtime y compilador), KSP 2.3.12, `androidx.sqlite:sqlite-bundled` 2.7.1 (+ `sqlite-bundled-jvm` solo para tests), Navigation 3 (`navigation3-ui` 1.2.0-rc01, `lifecycle-viewmodel-navigation3` 2.11.0), DataStore 1.3.0-rc01, Koin 4.2.2 + plugin de compilador 1.2.1, Kermit, `ktor-client-mock` (tests), detekt 2.0.0-alpha.6 + compose-rules. Sale `navigation-compose`.

## Verificación

- `./gradlew :shared:testAndroidHostTest`: **341 tests, 0 fallos** (tres pasadas con `--rerun-tasks`).
- `:shared:detekt` (línea base de 196 hallazgos heredados; solo fallan los nuevos), `:androidApp:assembleDebug` y la puerta de iOS (`compileKotlinIosArm64`, `compileKotlinIosSimulatorArm64`, `compileIosMainKotlinMetadata`, `compileTestKotlinIosSimulatorArm64`), con `allWarningsAsErrors`.
- Emulador (Pixel 9a) en cada fase que tocó la interfaz o los datos.

## Riesgos y lo que NO está verificado

- **iOS en ejecución**: solo compila. La cascada de «atrás» de Navigation 3 (CMP-9338), Room y las transiciones se prueban con el `.ipa` (`.github/workflows/ios.yml`, sin ejecutar). Plan B: mantener `navigation-compose` en iOS.
- **Datos antiguos**: `profiles.json`, `favorites.json` y `refuels.json` se abandonan sin importar (no hay usuarios).
- **Antes de una release**: quitar `fallbackToDestructiveMigration`, escribir migraciones de Room y cambiar `applicationId`.
- **Sin ejecutar en emulador**: notificación de bajada de precio y `AlertsWorker`, widget y banner de anuncios.
- La hoja del mapa liquida ahora con `flingBehavior` (sin *decay*): revisar en tableta/plegable.
- **Cambios de comportamiento conocidos**: la comparación de la ficha usa las estaciones conocidas del mismo combustible (no la lista filtrada); el borrador del editor no sobrevive a que el sistema mate el proceso.

## Lista de comprobación

- [x] Tests, detekt, iOS y APK en verde
- [x] Sin secretos en el diff (`keystore.properties`, `admob.properties`, `local.properties` fuera de git)
- [x] `AGENTS.md`, README y `docs/refactor/` al día
- [ ] Prueba en un iPhone (`.ipa`)
- [ ] Revisión de las dependencias nuevas
