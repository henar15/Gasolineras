# Persistencia en KMP — Investigación (2026-10-19)

> Decisión D7 del grill-me. Estado: investigación completa, decisión pendiente del usuario.
> Corrige dos afirmaciones erróneas del primer planteamiento de D7: **(1)** Room KMP no está en alpha: Room 3 es estable desde 3.0.0 (2026-07-01); el "3.1.0-alpha01" que vi era solo la versión de ejemplo de una página de la doc. **(2)** DataStore sí tiene soporte web, aunque en la línea 1.3 (hoy RC), no en la 1.2.

## 1. Qué hay que persistir en esta app

| Dato | Tamaño | Patrón de acceso | Hoy |
|---|---|---|---|
| Ajustes (tema, contraste) | 2 valores | Lectura **síncrona** al arrancar (evita parpadeo de tema) | `ajustes.txt` clave=valor |
| Perfiles de coche | pocos | Documento entero, escritura atómica, migración v1→v2 | `perfiles.json` |
| Favoritas (con umbral de alerta) | decenas | Lista; la lee también el worker de Android | `favoritas.json` |
| Repostajes | decenas–cientos, crece | Lista ordenada por fecha; se calculan medias | `repostajes.json` |
| Caché de precios | hasta ~2 MB por trozo | Descartable, TTL 30 min, versionada (`-v3`) | ProtoBuf en `cacheDir` |

Conclusión: son documentos pequeños, no un modelo relacional. La única pieza que crece y podría pedir consultas (agregados por mes, rangos) es *Repostajes*.

## 2. Opciones y estado verificado

| Opción | Versión / estado | Targets | Encaja con |
|---|---|---|---|
| **Room 3** (`androidx.room3`) | **3.0.3 estable** (2026-09-09); 3.0.0 el 2026-07-01; 3.1.0-alpha01 | Android, iOS, JVM, **JS y WasmJS** | Datos relacionales / historial |
| **DataStore** | 1.2.1 estable (2026-03-11); **1.3.0-rc01** (2026-10-12) | Android, iOS, JVM; web (localStorage, sessionStorage y OPFS) desde la línea 1.3 | Preferencias clave-valor |
| **SQLDelight** | **2.4.1** (2026-10-06), 6,9 k★, activo | Android, iOS, JVM, JS, WasmJS (driver con web worker desde 2.1.0) | SQL-first, esquema propio |
| **Multiplatform Settings** | 1.3.0; último push **2025-09-07** (~13 meses) | Todos, incluida web (localStorage) | Preferencias; mantenimiento bajo |
| **KStore** | Beta, 675 ★, push 2026-10-05, badge Kotlin 2.4.0 | Android, iOS, desktop, JS y Wasm (módulo `kstore-storage`) | Objetos `@Serializable` en fichero: **el mismo modelo que tienes hoy** |
| **Ficheros con kotlinx-io** (actual) | — | Android, iOS; **no** web (`SystemFileSystem`) | Lo que hay |
| Realm | Descartada: Atlas Device SDK/Realm descatalogado por MongoDB (dato de mi conocimiento, **no verificado hoy**) | — | — |

### Room 3
- Reescritura KMP-first: paquete nuevo `androidx.room3`, conviven con Room 2.x. **Solo KSP**, genera solo Kotlin, DAOs `suspend` o `Flow`, basado en `SQLiteDriver` (se elimina SupportSQLite). `BundledSQLiteDriver` recomendado (misma versión de SQLite en todas las plataformas).
- Cambios de API: `@TypeConverter` → `@ColumnTypeConverter`; `InvalidationTracker.createFlow(...)`; transacciones con `useWriterConnection`/`useReaderConnection`.
- Web: `androidx.sqlite:sqlite-web` con `WebWorkerSQLiteDriver` y OPFS; **no incluye worker por defecto** (hay que aportar uno). No es "llave en mano".
- Room 2.x entra en modo mantenimiento.
- **Riesgo de build en este proyecto:** necesita KSP con el plugin `com.android.kotlin.multiplatform.library` (AGP 9). El issue google/ksp#2476 sigue abierto, pero un usuario reporta que con KSP ≥ 2.3.6 compila sin el workaround; KSP actual es 2.3.12. Hay un proyecto público con AGP 9.4.1 + Kotlin 2.4.21 + KSP 2.3.12 + Room 2.8.5 (no es Room 3). **Hace falta un spike** antes de comprometerse.
- Migrar desde ficheros JSON exige un importador de una vez (leer los ficheros antiguos → insertar en una transacción → conservar el fichero como respaldo).

### DataStore
- La página oficial de KMP dice que **solo Preferences DataStore** está soportado en KMP; el DataStore tipado con serializer propio (`kotlinx.serialization`) parece posible por la API pública `Storage`/`FileStorage`/`OkioStorage`, pero **es una inferencia no confirmada**.
- Ofrece escritura atómica, `Flow`, `ReplaceFileCorruptionHandler` desde common (1.1.2) y `CorruptionHandler` público (1.2.0-beta01). Sustituiría tu `moverReemplazando` expect/actual.
- Lectura asíncrona: el tema sin parpadeo exigiría una carga inicial previa a pintar.
- Web: la página de setup ya muestra `WebLocalStorage`, pero las notas de versión lo sitúan en 1.3.0-alpha01…alpha08 (OPFS en alpha08). Hoy la 1.3 está en RC.

### SQLDelight
- Madura, SQL-first (esquema `.sq`), sin KSP, compatible con AGP 9 desde 2.3.2. Más ceremonia que Room y menos alineada con Jetpack; ventaja: control total del SQL y driver web con worker.

### KStore
- Encaja casi 1:1 con la arquitectura actual (documentos `@Serializable`, caché en memoria, mutex FIFO, `Flow` de actualizaciones, migraciones). Comunidad pequeña; marcada Beta.

## 3. Adopción: qué se usa más

No existe una estadística fiable de uso por librería: no encontré encuesta con cifras (JetBrains publica solo agregados), y las fuentes son artículos y hilos de Slack. Señales:
- Patrón dominante: **clave-valor (DataStore o Multiplatform Settings) + base de datos (Room o SQLDelight)**.
- SQLDelight: referencia histórica en KMP (6,9 k★). Room: ya estable en versión 3 con todos los targets, con artículos de migración *SQLDelight → Room*; Room 2.x en mantenimiento.
- Multiplatform Settings pierde tracción desde que DataStore es multiplataforma (su propio README ofrece un módulo `DataStoreSettings`).

## 4. Estrategias coherentes (no opciones sueltas)

| | Estrategia | Datos de usuario | Ajustes | Caché de precios | Coste | Riesgo |
|---|---|---|---|---|---|---|
| **A** | Interfaces de repositorio + ficheros actuales | JSON actual (o KStore) | `ajustes.txt` | ProtoBuf | Bajo | Bajo; la web exigirá implementar otro almacén |
| **B** | Interfaces + **Room 3** + DataStore Preferences | Room 3 (con importador) | DataStore Prefs | ficheros | Medio–alto | Medio: KSP + AGP 9 por verificar; migración de datos |
| **C** | Interfaces + **SQLDelight** + DataStore Prefs | SQLDelight (con importador) | DataStore Prefs | ficheros | Medio–alto | Medio: más ceremonia, esquema propio |
| **D** | Todo DataStore Preferences | listas serializadas como texto | DataStore | ficheros | Medio | Alto: abuso del formato, sin consultas |

Comunes a todas: las interfaces de repositorio en `domain` (devuelven `Flow` y `Outcome`) son la pieza que habilita la web y permite cambiar de almacén después sin tocar ViewModels.

## 5. Fuentes

- Android, [Room 3.0 (notas de versión)](https://developer.android.com/jetpack/androidx/releases/room3) y [anuncio](https://android-developers.googleblog.com/2026/03/room-30-modernizing-room.html); [Room para KMP](https://developer.android.com/kotlin/multiplatform/room)
- Android, [DataStore para KMP](https://developer.android.com/kotlin/multiplatform/datastore) y [notas de versión de DataStore](https://developer.android.com/jetpack/androidx/releases/datastore)
- Android, [Plugin de librería Android para KMP](https://developer.android.com/kotlin/multiplatform/plugin)
- [SQLDelight releases](https://github.com/sqldelight/sqldelight/releases), [KStore](https://github.com/xxfast/KStore), [multiplatform-settings](https://github.com/russhwolf/multiplatform-settings)
- [google/ksp#2476](https://github.com/google/ksp/issues/2476)
- Contexto de adopción (anecdótico): [InfoQ sobre Room 3.0](https://www.infoq.com/news/2026/04/room-3-kotlin-async-sqlite/), [SQLDelight → Room](https://medium.com/@santimattius/from-sqldelight-to-room-in-kotlin-multiplatform-projects-4eaced1620a7)
