# Subir DataStore y kotlinx-serialization a sus estables (R2b) Plan de implementación

> **Para agentes:** usar `mobiai-mobile-executing-plans-with-subagents` (un subagente por tarea; revisión de especificación y luego de calidad; las tareas con Gradle, en serie y con el candado). Las casillas `- [ ]` se marcan al cerrar cada tarea. Rama `chore/subir-estables`, desde `origin/master`, sin upstream. **Sin `push`, PR, merge, rebase, reset ni stash** (`AGENTS.md` §9).

**Objetivo:** en `gradle/libs.versions.toml`, `datastore` `1.3.0-rc01` → `1.3.0` y `kotlinx-serialization` `1.12.0-RC` → `1.12.0`, con la suite, detekt, la puerta de iOS y el APK en verde. **Nada más**: ninguna otra versión ni dependencia (`AGENTS.md` §2; la confirmación expresa del usuario cubre solo estas dos subidas, decisión D1 del informe 18).

**Arquitectura:** cambio de dos números en el catálogo de versiones. No se toca código de producción si la verificación sale en verde. Como red de seguridad se añade antes de subir un test de caracterización del formato ProtoBuf de la caché, que hoy solo tiene un test de ida y vuelta (que no detectaría un cambio simétrico de codificación).

**Tecnologías:** Gradle (catálogo de versiones), kotlinx-serialization (JSON y ProtoBuf), AndroidX DataStore Preferences (`datastore-core`, `-preferences-core`; el `-core-okio` llega transitivo).

**Plataforma:** KMP (Android + iOS).

---

## Análisis previo (hecho antes de este plan)

**Existencia de las versiones (verificado hoy, 2026-10-22, en los índices):**
- Google Maven: `datastore-core`, `datastore-preferences-core` y `datastore-core-okio` listan `1.3.0` (`<release>` = `1.3.0`) tras `1.3.0-rc01`. El `.module` de `datastore-core-1.3.0` responde 200.
- Maven Central: `kotlinx-serialization-json` y `-protobuf` listan `1.12.0` (`<release>` = `1.12.0`) tras `1.12.0-RC`. El `.module` de json 1.12.0 responde 200.

**DataStore 1.3.0 frente a 1.3.0-rc01 (notas oficiales de AndroidX, verificado):**
- Las notas de la 1.3.0 son un resumen acumulado desde la 1.2.0, no una diferencia respecto a la RC: web (`WebLocalStorage`, `WebSessionStorage`, `WebOpfsStorage`), `datastore-tink`, trazas, `DataStore.Builder` (alternativa a `DataStoreFactory` con `CoroutineContext`), perfiles base; `DataStore.Builder`, `ReThrowCorruptionHandler` e `InterProcessCoordinator` pasan a públicos; los mensajes de `CorruptionException` incluyen la ruta del fichero. **Sin deprecaciones ni cambios de comportamiento listados.**
- La RC01 solo trajo un cambio de lint/edge-to-edge y una subida de `lifecycle-runtime` (no afecta a `commonMain`).
- **No documentado** (supuesto): qué commits hay exactamente entre la rc01 (`4d07474`) y la estable (`de4cda5`); la página no los desglosa. Se cubre con la suite.
- Afecta a nuestro código solo en: `PreferencesDataStore.kt` (`DataStore.Builder(storage, context)` + `ReplaceFileCorruptionHandler` + `OkioStorage`) y `UserPreferencesRepositoryImpl`. **`DataStore.Builder` es justo lo que la estable declara público/estable**: ya lo usamos desde la RC; no hay cambio de firma documentado.

**kotlinx-serialization 1.12.0 frente a 1.12.0-RC (notas oficiales del GitHub de kotlinx.serialization, verificado):**
- La estable «contiene todo lo de la RC» y está basada en Kotlin 2.4.10 (la RC también). Lo único propio de la estable: arreglo de espacios iniciales en reglas ProGuard (#3270) y estabilización de los serializadores de `kotlin.time.Instant` (#3261) y `kotlin.uuid.Uuid` (#3263) (se les quitan las anotaciones experimentales). No usamos ninguno de los dos.
- El cambio de comportamiento relevante **ya está en la RC que usamos**: toda excepción durante la deserialización se envuelve en `JsonException` (`JsonDecodingException`, con ruta y entrada). `JsonException` es una subclase sellada de `SerializationException` (documentación oficial de la API, verificado), así que `Throwable.toNetworkError()` (`core/network/NetworkErrors.kt`, rama `is SerializationException` → `AppError.InvalidResponse`) sigue cubriendo todo, y `StationRepositoryTest` («given a malformed body when loading then it throws InvalidResponse») lo prueba.
- Límite de profundidad de anidado, parser ASCII más rápido y `ProtoUnknownFieldHolder` (campos desconocidos de ProtoBuf): ya en la RC. Nuestros `@Serializable` no usan estos extras. Deprecado: `ChunkedDecoder` (no lo usamos) y los setters de `JsonConfiguration` (ocultos; solo usamos el *builder* `Json { ignoreUnknownKeys = true }`).
- **No documentado** (supuesto): que la codificación ProtoBuf de los números de campo, `@ProtoPacked` y `Double` no varíe de la RC a la estable. Las notas no listan ningún cambio de formato en ProtoBuf salvo `oneof` e *inlined value classes* (no los usamos); lo comprueba el test de caracterización de T2.

**Qué toca cada pieza que pedía la tarea:**

| Pieza | Dónde | ¿Afectada? | Cómo se comprueba |
|---|---|---|---|
| Preferencias | `UserPreferencesRepositoryImpl`, `UserPreferencesRepositoryTest` | No hay cambio de API documentado | Suite (incluye «corrupt file → defaults») |
| Creación del DataStore | `createPreferencesDataStore` (`PreferencesDataStore.kt`), `Modules.android.kt`, `Modules.ios.kt` | No (`DataStore.Builder` ya se usa) | Suite + puerta de iOS + `verify()` de Koin |
| `Json` del servicio de datos | `StationRepositoryImpl`, `HistoryRepositoryImpl`, `RoutesApi`, `EditorDraftStore`, `ProfileEntity` | Solo el envoltorio `JsonException` (ya en la RC) | `StationRepositoryTest` e historial |
| Códec ProtoBuf de la caché | `CacheCodec.kt` | No documentado cambio | **T2: test de formato fijo** + `StationCacheTest` |
| DTO `@Serializable` | varios | No | Compilación Android + iOS |
| Rutas `NavKey` (`@Serializable`) | `core/navigation/Route.kt` | No | Compilación + `ArchitectureTest` |

## Estructura de ficheros

- Modificar: `gradle/libs.versions.toml:15` y `:18` (solo los dos números).
- Crear: `shared/src/commonTest/kotlin/com/example/gasolineras/core/data/CacheCodecTest.kt`.
- Docs: `docs/hoja-de-ruta.md` (casilla R2b), `docs/refactor/17-descripcion-pr.md:149`, `docs/refactor/18-revision-dependencias.md` (nota de aplicación), `docs/handoff/2026-10-23-r2b-estables.md` (nuevo).

## Orden y dependencias

T1 → T2 → T3 → T4 → T5, todo en serie: T2 y T4 usan Gradle (nunca dos a la vez, con el candado), T3 depende del resultado de T2 y T5 documenta el de T4. No hay tareas paralelizables.

**Aislamiento de los subagentes (obligatorio en cada prompt):** la sesión principal arranca en la carpeta compartida `refactor-arquitectura` (rama `docs/glp-evaluacion`), y el intérprete de órdenes vuelve a ella tras cada llamada. Cada subagente trabaja **solo** en `C:/Users/Tidop/Desktop/GasolinerasKMP/.claude/worktrees/subir-estables` y cada orden de git o Gradle empieza con `cd` a esa ruta. Se usan subagentes generales con esa ruta, **no** `gasolineras-worker` con `isolation: worktree` (crearía un tercer worktree desde una base equivocada). Cada subagente comprueba al empezar `git branch --show-current` = `chore/subir-estables`.

Comando de Gradle con candado (para T2 y T4; `<tareas>` cambia):

```bash
L="$(cygpath -u "$TEMP")/gasolineras-gradle.lock"; until mkdir "$L" 2>/dev/null; do sleep 20; done; ./gradlew <tareas> --console=plain -q 2>&1 | tail -30; rmdir "$L"
```

## Tareas

### T1 · Plan

- [x] Commit local de este plan: `docs: plan de la subida a estables (R2b)`.

### T2 · Qué versión resuelve Gradle hoy y test de caracterización del formato de la caché

**Archivos:** crear `shared/src/commonTest/kotlin/com/example/gasolineras/core/data/CacheCodecTest.kt`.

- [x] **Paso 0 · Qué se resuelve de verdad (antes de nada). Hecho en solo lectura al preparar el plan: hoy se resuelven las RC.** `kotlinx-serialization-json`, `-protobuf` y `-core` resuelven `1.12.0-RC` (Ktor 3.6.0 pide `core` 1.11.0, lifecycle y navigation3 1.7.3: ninguna pide ≥1.12.0, así que el catálogo manda) y `datastore-core`, `-preferences-core` y `-core-okio` resuelven `1.3.0-rc01` (en `androidHostTestRuntimeClasspath` y en `metadataIosMainCompileClasspath`; `play-services-ads` pide `datastore:1.0.0` y pierde por resolución de conflictos). La premisa de T2 se sostiene. Descripción del paso: Gradle ordena `1.12.0-RC` por debajo de `1.12.0`: si alguna dependencia transitiva (Ktor, Koin, Navigation 3, CMP, kotlinx-datetime) ya pide la 1.12.0, hoy ya se resuelve la estable y la «prueba con la versión vieja» no sería tal. Ejecutar `:shared:dependencyInsight --dependency kotlinx-serialization-json`, lo mismo con `kotlinx-serialization-protobuf`, `datastore-preferences-core`, `datastore-core` y `datastore-core-okio` (esta última es transitiva y no está en el catálogo), sobre la ruta de clases de ejecución de los tests de host de Android y sobre la de una compilación de iOS (nombres de configuración sacados de `:shared:dependencies`, no inventados). Guardar el resultado «antes» en el informe 18. Si la estable ya se resuelve hoy, se dice y la subida solo alinea el catálogo; la «pata vieja» del test de T2 no es posible tal como está descrita y se avisa al usuario.
- [x] **Paso 0b · Línea base.** Ejecutar una vez `:shared:testAndroidHostTest` completo con las versiones actuales: demuestra que `master` está en verde antes de tocar nada (y da el número real de tests; el «341» de `AGENTS.md` es anterior a R4, R1b y R6).

Es un test de caracterización: nace verde con la versión vieja y debe seguir verde con la nueva. Fija los **bytes** que `toCacheBytes()` produce para un listado pequeño y comprueba que esos mismos bytes se decodifican al listado original. Así un cambio de codificación (o de lectura) entre la RC y la estable rompe el test en vez de pasar desapercibido en una ida y vuelta simétrica.

- [x] **Paso 1 · Escribir el test.** Un listado de una estación con campos no vacíos, un precio `null` omitido, coordenadas válidas y dos combustibles (para ejercitar `@ProtoPacked` de `Int` y `Double`). Los bytes esperados se escriben como cadena hexadecimal en una constante (en `commonTest`, que compila también para iOS: sin `String.format`; con `toHexString()` de la biblioteca estándar y su `@OptIn` si 2.4.21 todavía lo pide, o un ayudante de tres líneas). En este paso el valor esperado es provisional.
- [x] **Paso 2 · Capturar los bytes reales con la versión actual.** Ejecutar `:shared:testAndroidHostTest --tests "*CacheCodecTest*"`; el fallo de la aserción imprime los bytes que produce la RC. Pegarlos como constante. Comprobar a mano que son ProtoBuf coherente (etiqueta `0x0A` para el campo 1 de cadena, `0x12` para la lista de mensajes del campo 2, `0x51` para los `Double` fijos de los campos 10 y 11, y `0x62`/`0x6A` para los empaquetados 12 y 13; etiqueta = número × 8 + tipo de cable) para no congelar un valor roto.
- [x] **Paso 3 · Ver el test en verde** con `datastore 1.3.0-rc01` / `kotlinx-serialization 1.12.0-RC`:

```bash
# con el candado
./gradlew :shared:testAndroidHostTest --tests "*CacheCodecTest*" --tests "*StationCacheTest*" --console=plain -q 2>&1 | tail -30
```

Esperado: verde.
- [x] **Paso 4 · Commit:** `test: fijar el formato ProtoBuf de la caché antes de subir kotlinx-serialization`.

Si T2 detecta que el formato es dependiente de algo no determinista, se descarta el test y se anota (no se inventa otro). Los demás puntos de la tabla ya tienen red de seguridad en tests existentes.

### T3 · Subir las dos versiones

**Archivos:** `gradle/libs.versions.toml`.

- [x] **Paso 1.** `datastore = "1.3.0-rc01"` → `"1.3.0"` y `kotlinx-serialization = "1.12.0-RC"` → `"1.12.0"`. Nada más en el fichero.
- [x] **Paso 2 · Comprobar el diff:** `git diff --stat` muestra solo `gradle/libs.versions.toml` con dos líneas cambiadas.
- [x] **Paso 3 · Commit:** `chore: subir DataStore a 1.3.0 y kotlinx-serialization a 1.12.0`.

### T4 · Verificación completa (cada comando, con el candado, uno detrás de otro)

- [x] **Paso 0 · Qué se resuelve después.** Repetir los `dependencyInsight` del paso 0 de T2 y confirmar que `kotlinx-serialization-*` resuelve `1.12.0` y que `datastore-core`, `-preferences-core` y `-core-okio` resuelven `1.3.0` (también en la ruta de iOS). Guardar el «después» junto al «antes».
- [x] **Paso 1 · Tests ×3 con `--rerun-tasks`:** `:shared:testAndroidHostTest --rerun-tasks`, tres veces. Esperado: el número de tests de la línea base (paso 0b de T2) + los de T2, todos en verde, tres veces. Incluye `ArchitectureTest`, el `verify()` de Koin, las pruebas de Room y las de preferencias.
- [x] **Paso 2 · `:shared:detekt`.** Esperado: sin hallazgos nuevos.
- [x] **Paso 3 · Puerta de iOS:** `:shared:compileKotlinIosSimulatorArm64 :shared:compileKotlinIosArm64 :shared:compileIosMainKotlinMetadata :shared:compileTestKotlinIosSimulatorArm64`.
- [x] **Paso 4 · `:androidApp:assembleDebug`.**
- [x] **Paso 5 · Avisos.** `allWarningsAsErrors` está activo: un aviso nuevo (p. ej. API que pasa a obsoleta o una anotación experimental ya innecesaria) rompe el build. Si ocurre: parar, anotar la causa exacta y decidir con el usuario antes de tocar código. Si hay que tocar código: primero un test que falle y luego el arreglo mínimo.
- [x] **Paso 6.** Anotar en el informe 18 qué es verificado y qué supuesto. Context7 (documentación de kotlinx.serialization y notas de DataStore) confirma la API que usamos: `@ProtoNumber`/`@ProtoPacked` y `DataStore.Builder` con `setCorruptionHandler` y un `CoroutineContext` con `Job` de ámbito de aplicación (que es como ya lo construimos); no trae ninguna nota sobre la diferencia RC → estable, que sale de las notas oficiales citadas arriba.

Si algo falla por la subida: parar, informar al usuario con la salida del fallo y esperar su decisión. No se revierte ni se cambia ninguna otra versión por iniciativa propia (`reset` prohibido sin orden expresa, `AGENTS.md` §9).

### T5 · Cierre documental

**Archivos:** `docs/hoja-de-ruta.md`, `docs/refactor/17-descripcion-pr.md`, `docs/refactor/18-revision-dependencias.md`, `docs/handoff/2026-10-23-r2b-estables.md`.

- [x] Casilla R2b de la hoja de ruta marcada, con el resultado en una línea.
- [x] Casilla «Revisión de las dependencias nuevas» de `docs/refactor/17-descripcion-pr.md` (línea 149) marcada.
- [x] Nota al final del informe 18: subidas aplicadas en la rama `chore/subir-estables` (con la fecha real del día en que se escriba) y con qué verificación (incluido el antes/después de `dependencyInsight`), separando lo verificado en fuente oficial de lo supuesto.
- [x] Traspaso `docs/handoff/2026-10-23-r2b-estables.md` (estado, problemas abiertos, siguiente paso exacto, skills sugeridas).
- [x] Proponer `mobiai brain save` si hay algo duradero (candidato: «las RC de DataStore y kotlinx-serialization ya van en estable; el formato de la caché tiene un test de bytes fijos»). No se guarda sin pasarlo por el usuario.
- [x] Commit: `docs: cerrar R2b (subida a estables)`.

## Recomendación aparte (sin aplicar)

Ninguna otra versión conviene mover ahora (informe 18, §2). `datastore-tink` es un artefacto nuevo de la 1.3.0 que no necesitamos: **no se añade**.

## Lista de comprobación

- [x] Tests ×3, detekt, iOS y APK en verde; sin avisos nuevos
- [x] Diff de versiones: solo las dos líneas del catálogo
- [x] Sin secretos en el diff (`local.properties` fuera de git)
- [x] Sin `push`, PR ni merge: rama lista para push y PR cuando el usuario lo ordene
