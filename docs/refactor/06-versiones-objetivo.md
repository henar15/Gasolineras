# Versiones objetivo (2026-10-19)

> Criterio del usuario: **la última versión estable de todo; una RC o beta solo si aporta cambios significativos**. Datos obtenidos de los índices de Maven (Central y Google) y de GitHub el 2026-10-19; no son de memoria.

## 1. Tabla

| Componente | Hoy en el repo | Plantilla (IoT) | Última estable | Pre-release más reciente | **Objetivo** | Cuándo |
|---|---|---|---|---|---|---|
| Gradle | 9.6.0 | — | **9.8.1** | — | 9.8.1 | Fase 1 |
| AGP | 9.1.1 | 9.3.0 | **9.4.1** | 9.5.0-alpha10 | 9.4.1 (requiere Gradle ≥ 9.6.0 y JDK 17) | Fase 1 |
| Kotlin | 2.4.21 | 2.4.20 | **2.4.21** | 2.5.0-Beta1 | 2.4.21 (una Beta no es una RC; se revisa con la 2.5.0-RC) | — |
| KSP | — | 2.3.11 | **2.3.12** | — | 2.3.12 | Fase 3 |
| Compose Multiplatform | 1.12.1 | 1.12.0 | **1.12.2** | 1.13.0-alpha02 | 1.12.2 | Fase 1 |
| Material3 (CMP) | 1.12.0-alpha03 | 1.12.0-alpha03 | — (la línea 1.9.0 es antigua) | 1.13.0-alpha02 | 1.12.0-alpha03 (la que acompaña a CMP 1.12 y trae Expressive) | — |
| Navigation 3 (JetBrains) | — | 1.1.1 | 1.1.2 | **1.2.0-rc01** | **1.2.0-rc01** (RC) | Fase 8 |
| `adaptive-navigation3` | — | — | **1.3.0** | 1.3.0-rc01 | 1.3.0 (ya es estable) | Fase 8 |
| Lifecycle (JetBrains) | 2.11.0 | 2.11.0 | **2.11.0** | — | 2.11.0 | — |
| Koin | — | 4.2.2 | **4.2.2** | — | 4.2.2 | Fase 6 |
| Room 3 | — | 3.0.2 | **3.0.3** | 3.1.0-alpha01 | 3.0.3 | Fases 3 y 9 |
| `sqlite-bundled` | — | 2.7.0 | **2.7.1** | 2.8.0-alpha01 | 2.7.1 | Fases 3 y 9 |
| DataStore | — | 1.2.x | 1.2.1 | **1.3.0-rc01** (web) | **1.3.0-rc01** (RC pedida por el usuario: web con `localStorage`/OPFS, `DataStore.Builder`) | Fase 6 |
| Ktor | 3.6.0 | 3.5.2 | **3.6.0** | — | 3.6.0 | — |
| kotlinx-coroutines | 1.11.0 | 1.11.0 | **1.11.0** | — | 1.11.0 | — |
| kotlinx-serialization | 1.11.0 | 1.11.0 | 1.11.0 | **1.12.0-RC** | **1.12.0-RC** (RC) | Fase 1 |
| kotlinx-datetime | 0.7.1 | — | **0.8.0** | — | 0.8.0 | Fase 1 |
| kotlinx-io | 0.9.1 | — | **0.9.1** | — | 0.9.1 (se retira al dejar de usar ficheros) | — |
| Turbine | — | 1.2.1 | **1.2.1** | — | 1.2.1 | Fase 4 |
| Kermit | — | 2.1.0 | **2.2.0** | — | 2.2.0 | Fase 6 |
| activity-compose | 1.13.0 | 1.13.0 | **1.13.0** | 1.14.0-alpha03 | 1.13.0 | — |
| WorkManager | 2.12.0 | 2.11.2 | **2.12.0** | — | 2.12.0 | — |
| Glance | 1.2.0 | — | **1.2.0** | 1.3.0-alpha02 | 1.2.0 | — |
| play-services-location | 21.3.0 | 21.4.0 | **21.4.0** | — | 21.4.0 | Fase 1 |
| play-services-ads / UMP | 25.5.0 / 4.0.0 | — | 25.5.0 / 4.0.0 | — | igual | — |
| osmdroid | 6.1.20 | — | **6.1.20** | — | 6.1.20 | — |
| Haze / MaterialKolor | 2.0.1 / 5.0.1 | — | 2.0.1 / 5.0.1 | — | igual | — |
| detekt | — | — | — | **2.0.0-alpha.6** | 2.0.0-alpha.6 (spike) | Fase 3 |
| compose-rules (detekt) | — | — | **0.6.8** | — | 0.6.8 (spike) | Fase 3 |

**Resumen:** el repo ya estaba casi al día. Cambios inmediatos (Fase 1): Gradle, AGP, CMP 1.12.2, play-services-location, kotlinx-serialization 1.12.0-RC y kotlinx-datetime 0.8.0.

## 2. Pre-releases adoptadas y por qué

- **Navigation 3 1.2.0-rc01** (JetBrains): es la que trae como dependencia propia CMP 1.12. Aporta un *Result API* entre entradas, enlaces profundos multiplataforma (`DeepLinkUri`, `UriDeepLinkMatcher`), manejo del gesto de atrás predictivo (`NavigationBackHandler`, `onBackCompleted`/`onBackCancelled`) y correcciones del gesto iniciado durante una transición. Los dos últimos son justo el riesgo conocido de iOS (CMP-9338). La versión de AndroidX ya es estable (1.2.0, 23 de septiembre de 2026); la de JetBrains para multiplataforma aún está en RC.
- **DataStore 1.3.0-rc01** (12 de octubre): añade soporte web (`WebLocalStorage`, `WebSessionStorage`, `WebOpfsStorage`) y `DataStore.Builder`, que requiere un `CoroutineContext` con `Job` de ámbito de aplicación (encaja con el `appScope` de `AGENTS.md`). Elegida por el usuario para tener ya el camino a la web; riesgo bajo porque solo guarda los ajustes.
- **kotlinx-serialization 1.12.0-RC** (4 de septiembre, basada en Kotlin 2.4.10): estabiliza buena parte de la API de `Json`, mejora el rendimiento (hasta un 30 % en cadenas grandes y decodificación más rápida desde fuentes de `kotlinx-io`; relevante para la respuesta de ~12 MB del Ministerio) y **cambia el manejo de excepciones**: toda excepción durante la deserialización se envuelve en `JsonException`, con ruta e información de entrada. Esto simplifica la traducción a `AppError` pero es un cambio de comportamiento: los tests de repositorio lo cubren.

## 3. Pre-releases descartadas

| Pre-release | Motivo |
|---|---|
| Kotlin 2.5.0-Beta1 | Es una Beta, no una RC; los plugins (KSP, Room, Koin) se verifican contra 2.4.x. |
| CMP 1.13.0-alpha02, Material3 1.13.0-alpha02 | Alpha. |
| AGP 9.5.0-alpha10 | Alpha. |
| Room 3.1.0-alpha01, `sqlite-bundled` 2.8.0-alpha01, Glance 1.3.0-alpha02, activity-compose 1.14.0-alpha03 | Alpha sin necesidad. |

## 4. Si algo falla

Plan B común: fijar Kotlin 2.4.20, la versión contra la que se verificó el plugin de Koin y que usa `IoTInventoryApp`.

## 5. Librerías sugeridas (ninguna se añade sin confirmación)

| Librería | Para qué | Estado |
|---|---|---|
| **Kermit** 2.2.0 | Registro de eventos común a Android e iOS | **Aprobada por el usuario** |
| `ktor-client-mock` 3.6.0 | `TestHttpClientFactory` (cliente simulado) en los tests | Sugerida (necesaria para los tests de red de D11) |
| `ktor-client-content-negotiation` + `ktor-serialization-kotlinx-json` 3.6.0 | Cuerpos tipados en lugar de `bodyAsText()` + `Json` manual | Sugerida (opcional, Fase 6) |
| Plugin `HttpRequestRetry` de Ktor (en `ktor-client-core`) | Reintentos ante fallos transitorios, que se traducen a `AppError` | Sugerida (opcional, Fase 6) |
| `androidx.profileinstaller` 1.4.1 + perfil de línea base | Arranque más rápido con las ~12.000 estaciones | Para la release |
| Informe de fallos (Sentry KMP o Crashlytics) | Errores en producción | Para la release |
| LeakCanary | — | **No recomendada**: la última estable es la 2.14 y la 3.0 sigue en alpha |
| `kotlinx-collections-immutable` | — | **No necesaria**: con Kotlin 2.4 el modo *strong skipping* de Compose ya cubre las listas |
