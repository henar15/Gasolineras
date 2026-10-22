# Revisar las dependencias nuevas (R2) Plan de implementación

> **Para agentes:** bloque R2 de `docs/hoja-de-ruta.md`. Es investigación: sin cambios de código ni de versiones. Rama `chore/revisar-dependencias`, desde `origin/master`, sin upstream. **Sin `push`, PR ni merge** (`AGENTS.md` §9).

**Objetivo:** comprobar en la fuente oficial qué versión estable hay de cada dependencia del refactor y qué targets publica (en especial web: `wasmJs`/`js`), para que R3 (spike web) y R5 (evaluación de plataforma) sepan qué funciona, qué falta y qué hay que decidir. Distinguir lo verificado de lo supuesto.

## Conflicto con el texto del bloque (se documenta, no se oculta)

El bloque R2 pide «versiones al día en `gradle/libs.versions.toml`, tests, detekt y puerta de iOS en verde». La orden de esta sesión (y `AGENTS.md` §2: «añadir una dependencia requiere confirmación expresa») prohíbe subir versiones sin el visto bueno del usuario. Elección: **este PR entrega la revisión y la recomendación; las subidas se aplican en un bloque aparte (R2b) cuando el usuario las apruebe.** R2 se marca por la parte de revisión y R2b queda abierto.

## Método

1. Versiones: `maven-metadata.xml` de Maven Central y Google Maven (índices, no memoria). «Estable» = versión sin sufijo (`alpha`, `beta`, `rc`, `RC`); se toma la última de esa lista por orden de publicación.
2. Targets: el fichero de metadatos Gradle (`.module`) de la versión en uso; atributo `org.jetbrains.kotlin.platform.type` (`js`, `wasm` con `wasm.target = js`, `native`, `jvm`). Esto prueba que **se publica** el artefacto para web, no que **funcione** en el navegador.
3. Funcionamiento en el navegador: notas de versión y documentación oficiales (DataStore, Room 3, SQLite, Navigation 3, Ktor, kotlinx-io, kotlinx.coroutines, Kotlin/Wasm, README de Koin). Lo que no se pudo confirmar se marca «sin verificar».
4. Código propio: los puntos de `commonMain` que no compilarían o fallarían en web (para R3).

## Tareas

- [x] T1 Escribir este plan y confirmarlo con un commit.
- [x] T2 Tabla de versiones: en uso, última estable, pre-release, recomendación.
- [x] T3 Tabla de soporte por plataforma con dos columnas: «publica web» (verificado en `.module`) y «funciona en el navegador» (documentado, supuesto o sin verificar).
- [x] T4 Puntos de `commonMain` que bloquean web (lista de `expect` y usos no disponibles en js/wasm).
- [x] T5 Decisiones para el usuario con opciones, pros, contras y recomendada.
- [x] T6 Informe en `docs/refactor/18-revision-dependencias.md`.
- [x] T7 Casilla R2 (revisión) y bloque nuevo R2b en `docs/hoja-de-ruta.md`; ajustar el texto de R3 que ha quedado anticuado.
- [x] T8 Traspaso en `docs/handoff/2026-10-22-r2-dependencias.md`.

## Fuera de alcance

Subir versiones, añadir o quitar dependencias, añadir el target `wasmJs` (es R3), tocar `IoTInventoryApp` o la web.
