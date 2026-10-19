# Fase 3 — Spikes (2026-10-19)

> Todos los spikes se hicieron en este repositorio, con Kotlin 2.4.21, AGP 9.4.1, Gradle 9.8.1 y el plugin de librería `com.android.kotlin.multiplatform.library`. El código de prueba **no se conserva**: la configuración exacta que funcionó está en [`spikes/fase3-spikes.patch`](spikes/fase3-spikes.patch) (reaplicable de referencia; los ficheros de build seguirán cambiando) y resumida aquí. Cada pieza se activa en la fase que la necesita.

## Resultados

| Spike | Resultado | Evidencia |
|---|---|---|
| **A. KSP + Room 3** | ✅ Funciona; sin plan B | `kspAndroidMain`, `kspAndroidHostTest`, `kspKotlinIosSimulatorArm64` y `kspKotlinIosArm64` se ejecutan; un test de host con SQLite de escritorio (extraída de `sqlite-bundled-jvm`) inserta y lee en Room 3 en Windows; el esquema se exporta a `shared/schemas/<clase>/1.json` |
| **B. Koin 4.2.2 y `verify()`** | ✅ Funciona | `koin-core` y `koin-compose-viewmodel` compilan en los dos destinos de iOS; `koin-android` resuelve; `module.verify()` (de `koin-test`, solo JVM) pasa con el grafo bueno y falla con una dependencia ausente |
| **B2. Plugin de compilador de Koin 1.2.1** | ✅ Funciona con avisos | Con Kotlin 2.4.21 avisa de que usa el adaptador de 2.4.20 y compila. **Sin punto de entrada `startKoin` en la misma compilación omite la validación.** Con un `startKoin` en `commonMain` y una dependencia ausente, el **build falla con `KOIN-D001`** tanto en Android como en iOS |
| **C. DataStore 1.3.0-rc01** | ✅ Funciona | `PreferenceDataStoreFactory.createWithPath` con `okio.Path.toPath()` en `commonMain` compila en Android y en los dos destinos de iOS; el test de host escribe y lee una preferencia |
| **D. Navigation 3 1.2.0-rc01** | ✅ Compila; ⏳ comportamiento en iOS sin comprobar | `NavDisplay`, `rememberNavBackStack(SavedStateConfiguration)`, registro polimórfico de rutas `@Serializable : NavKey` y los dos decoradores (`rememberSaveableStateHolderNavEntryDecorator`, `rememberViewModelStoreNavEntryDecorator`) compilan en Android e iOS. La **cascada de atrás en iOS (CMP-9338)** solo se puede probar con el `.ipa` en un dispositivo: pasa a la Fase 8 |
| **E. detekt 2.0.0-alpha.6 + compose-rules 0.6.8** | ✅ Funciona | Corre con Kotlin 2.4.21 + AGP 9.4.1 + plugin de librería; una tarea agregada `detekt` y una por conjunto de fuentes (`androidMain`, `appleMain`, `androidHostTest`…) |

## Hallazgos que cambian el plan

1. **Se mantiene Kotlin 2.4.21.** No hace falta el plan B (fijar 2.4.20).
2. **Corrección a una afirmación anterior:** el compile de iOS **sí** detecta errores del grafo de Koin, a condición de que el punto de entrada (`startKoin` / `initKoin`) esté en el **mismo módulo compilado con el plugin** (`:shared`, `commonMain`). Queda confirmado el diseño de `AGENTS.md` §5 y se añade la regla: **el plugin de compilador de Koin se adopta en la Fase 6** (con `initKoin` en `commonMain`), además del `verify()` en el test de host.
3. **detekt se activa en la Fase 4**, no en la 10 (el spike salió bien, así que se aplica la decisión D12). Con la configuración por defecto encuentra **499 hallazgos** en el código actual: `MagicNumber` 171, `FunctionNaming` 107 (los `@Composable` en PascalCase: hay que excluirlos por anotación), `MaxLineLength` 86, **`LongMethod` 35**, **`CyclomaticComplexMethod` 16**, `ModifierMissing` 11, `ComposableParamOrder` 11, **`ViewModelForwarding` 9** (compose-rules: pasar un ViewModel a un composable hijo, justo la regla de D8), `TooManyFunctions` 5. La Fase 4 genera una línea base (*baseline*) y el análisis falla solo ante hallazgos nuevos.
4. `verify()` de Koin está marcado `@KoinExperimentalAPI`: los tests lo usarán con `@OptIn`.
5. `-Xexpect-actual-classes` es necesario para `expect object …Constructor` de Room.

## Configuración que funcionó (resumen)

- **Catálogo:** `ksp = "2.3.12"`, `room3 = "3.0.3"`, `sqlite = "2.7.1"`, `koin = "4.2.2"` (+ plugin `io.insert-koin.compiler.plugin` 1.2.1), `datastore = "1.3.0-rc01"`, `navigation3 = "1.2.0-rc01"`, `adaptive-navigation3 = "1.3.0"`, `lifecycle-viewmodel-navigation3` con la versión de lifecycle de JetBrains (2.11.0), plugin `dev.detekt` 2.0.0-alpha.6 y `io.nlopez.compose.rules:detekt:0.6.8`.
- **Plugins de `:shared`:** `ksp`, `androidx.room3`, `io.insert-koin.compiler.plugin`, `dev.detekt` (todos también declarados `apply false` en la raíz).
- **Room:** `add("kspAndroid" | "kspIosArm64" | "kspIosSimulatorArm64", room3-compiler)`; `room3 { schemaDirectory("$projectDir/schemas") }`; `freeCompilerArgs.add("-Xexpect-actual-classes")`.
- **Tests de Room en JVM:** configuración `sqliteHostNatives` + tarea `extractSqliteHostNative` (Sync) + `jvmArgumentProviders` con `-Dandroidx.sqlite.driver.bundled.path/.name` en `tasks.withType<Test>()`, tomada de `IoTInventoryApp`.
- **detekt:** `detekt { buildUponDefaultConfig = true; source.setFrom("src/commonMain/kotlin", "src/androidMain/kotlin", "src/iosMain/kotlin") }` y `detektPlugins("io.nlopez.compose.rules:detekt:0.6.8")`.

## Sin comprobar

- Cascada de atrás y animaciones compartidas de Navigation 3 en iOS (necesita el `.ipa` en un dispositivo).
- Room y DataStore en un dispositivo iOS (solo compilación y tests de host en Windows).
- Konsist: no se prueba; el `ArchitectureTest` por *imports* de `IoTInventoryApp` es la herramienta elegida (D14).
