# Errores: excepciones tipadas frente a errores como valores (2026-10-19)

> Decisión D16: `AppError` como excepción sellada con `runSuspendCatching` (estilo `IoTInventoryApp`) frente a un `Outcome<T, E>` propio (D5). Esta nota recoge qué dicen las fuentes oficiales y qué se usa hoy.

## 1. Fuentes oficiales

| Fuente | Qué dice |
|---|---|
| [Capa de datos de Android — "Expose errors"](https://developer.android.com/topic/architecture/data-layer) | **Excepciones por defecto**: los repositorios tienen éxito o lanzan; para coroutines y flows, `try/catch` y el operador `catch`. Se pueden exponer errores conocidos como **excepciones personalizadas** (`UserNotAuthenticatedException`). `Result<T>` se presenta como alternativa; la guía **no recomienda** una sobre otra y no muestra cómo mapear a estado de UI. |
| [Excepciones en Kotlin](https://kotlinlang.org/docs/exceptions.html) | Todas las excepciones son no comprobadas; las excepciones señalan fallos inesperados; para fallos habituales se prefieren las variantes que devuelven `null` (`toIntOrNull`). Sin guía sobre `Result`. |
| [KEEP-0441 (Rich Errors, motivación)](https://github.com/Kotlin/KEEP/blob/main/proposals/KEEP-0441-rich-errors-motivation.md) | Estado: **diseño en revisión** (no está en Kotlin 2.4). Reconoce que no existe un modelo de errores dedicado y que han surgido enfoques "orgánicos". Las excepciones siguen siendo adecuadas para **precondiciones** y para **errores que se gestionan de forma no local**. Los errores como valores (jerarquías selladas, `Result`/`Either`) aportan **composición, predictibilidad/localidad y refactorización segura** (como el `when` exhaustivo), a cambio de envoltorios y de obligar a tratar el error enseguida. La dirección del lenguaje es `T | NotFound`. |
| [Producción de estado de UI](https://developer.android.com/topic/architecture/ui-layer/state-production) | Ejemplo con `try/catch` que reenvía `CancellationException` y convierte el resto en estado (`userMessage`). |

## 2. Qué se usa hoy (conteos aproximados de la búsqueda de código de GitHub)

**Dependencias en `libs.versions.toml` (ficheros en toda la plataforma):**

| Librería | Ficheros |
|---|---|
| kotlin-result (michaelbull) | 229 |
| Arrow (cualquiera) / `arrow-core` | 824 / 764 |
| *Referencias:* Koin / Ktor client / Turbine | 10.688 / 13.760 / 6.424 |

Las librerías de errores tipados las usa **entre 13 y 60 veces menos** gente que Koin, Ktor o Turbine.

**Uso en el código de proyectos de referencia (ficheros `.kt` con coincidencia):**

| Proyecto | `runCatching` | `Result<` | `Either<` | `catch (` |
|---|---|---|---|---|
| nowinandroid | 1 | 2 | 0 | 5 |
| architecture-samples | 0 | 0 | 0 | 1 |
| kotlinconf-app | 2 | 1 | 0 | 13 |
| DroidconKotlin | 1 | 0 | 0 | 7 |
| bitwarden/android | 15 | 112 | 0 | 54 |
| pocket-casts-android | 89 | 45 | 0 | 218 |
| apps-android-wikipedia | 7 | 11 | 0 | 114 |

Nadie usa `Either`. Las muestras oficiales apenas manejan errores con `Result`: usan `try/catch`. Bitwarden usa mucho `Result<` y resultados sellados propios por dominio. Pocket Casts usa sobre todo `runCatching` de la biblioteca estándar.

## 3. Lectura

- **Lo más usado y lo oficial por defecto**: excepciones (con tipos propios para los errores conocidos) y `try/catch`/`runCatching`. Es el enfoque A.
- **La dirección del lenguaje**: errores como valores para los fallos recuperables (Rich Errors). El `Outcome` propio (B) y los resultados sellados de Bitwarden están en esa línea, pero son minoritarios y obligan a envoltorios.
- **Librerías de errores tipados** (Arrow, kotlin-result): minoritarias.
- **Riesgo conocido de la biblioteca estándar**: `runCatching` sobre código `suspend` se traga la cancelación. Se resuelve con un `runSuspendCatching` propio (como en `IoTInventoryApp`) y prohibiendo `runCatching` por test de arquitectura.
- **Coste de migrar después**: con A las firmas de los repositorios no mencionan errores; pasar a errores como valores cuando llegue Rich Errors implica cambiar firmas. Con B la firma ya los lleva.

## 4. Guardas si se elige A

- `AppError` sellada: cada error es una clase final (sin jerarquías intermedias), para facilitar un salto futuro a errores como valores.
- La UI traduce `AppError` con un `when` exhaustivo (nunca `e.message`).
- El `ArchitectureTest` prohíbe `runCatching` y `catch (Throwable)` en código `suspend`, y exige `runSuspendCatching`.
- Los repositorios traducen las excepciones de bajo nivel (red, E/S) a `AppError` en la frontera de datos.

## 5. Limitaciones

Los conteos de búsqueda de código de GitHub son aproximados (índice incompleto, algunas coincidencias en comentarios o tests). `firefox-android` devolvió ceros porque el código de producción vive en otro repositorio. No hay encuesta con cifras de uso reales.
