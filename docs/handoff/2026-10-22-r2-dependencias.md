# Traspaso: revisión de dependencias (R2)

Fecha: 2026-10-22. Rama: `chore/revisar-dependencias` (desde `origin/master` `4e49813`, **sin upstream y sin `push`**). Plan: `docs/plans/2026-10-22-revisar-dependencias.md` (todas las casillas marcadas). Informe: `docs/refactor/18-revision-dependencias.md`. Commits: `git log --oneline origin/master..HEAD` (solo documentos; ningún cambio de código ni de versiones).

## Estado

- **R2 hecho en su parte de revisión** y marcado en `docs/hoja-de-ruta.md` con el resultado en una línea. Cómo se comprobó: índices de Maven, ficheros `.module` (qué targets publica cada artefacto) y documentación oficial. No se ejecutó Gradle ni se probó nada en un navegador.
- **Conflicto del bloque, resuelto así**: R2 pedía versiones al día y tests en verde; la orden de la sesión y `AGENTS.md` §2 exigen confirmación para tocar dependencias. Se separó la parte de versiones en el bloque nuevo **R2b** (`chore/subir-estables`, sin marcar).
- **Hallazgos**: las dependencias multiplataforma **directas** publican `wasm-js` (Room 3.0.3, DataStore, Koin, Ktor `js`, Compose, Navigation 3, kotlinx-*, Kermit, Haze…) **salvo `sqlite-bundled`**, que está en `commonMain`; las transitivas no se comprobaron una a una (se sabrá en R3). Dos estables nuevas que sustituyen a RC: DataStore 1.3.0 (21 oct) y kotlinx-serialization 1.12.0 (19 oct). Navigation 3 de JetBrains (rc01) y detekt (alfa.6) no tienen estable. Lo que rompe web es código propio: `sqlite-bundled` en `commonMain`, `Dispatchers.IO`, `runBlockingAtStartup`, `SystemFileSystem` (caché), `OkioStorage`+`FileSystem.SYSTEM`. Compose para web y Kotlin/Wasm son Beta.

## Problemas abiertos

- **Decisiones del usuario** (informe §6): D1 subidas de DataStore y serialization; D2 arranque sin lectura bloqueante en web (toca `AGENTS.md` §5 y la decisión D17 del brain); D3 dónde guardar datos y caché en web (Room con `sqlite-web` + worker propio, o DataStore, o nada); D4 historial del navegador; D5 zonas horarias. Cada una con opciones, pros, contras y recomendada.
- **Artefactos nuevos pendientes de aprobar** para R3: `androidx.sqlite:sqlite-web` y un worker (paquete npm), `ktor-client-js`, quizá `sqlite-async`.
- **Sin verificar** (informe §7): `kspWasmJs` con el compilador de Room, tiempos de Ktor con la respuesta de ~12 MB, `contentKey` de Navigation 3 y `SystemFileSystem` en `wasmJs` (la documentación habla de `js`), Okio sin ficheros en navegador (fuente de comunidad), plugin de Koin con Kotlin 2.4.21 en web, requisito de Kotlin de CMP 1.12.2 para web.
- La casilla «Revisión de las dependencias nuevas» de `docs/refactor/17-descripcion-pr.md` sigue sin marcar: la cierra R2b.
- Esta rama, como las de R1, hay que integrarla (con `mobiai-create-pr`, solo con orden del usuario) para que las demás sesiones vean R2 y R2b en `master`.

## Siguiente paso exacto

1. Pedir al usuario que responda D1 (y lea D2–D5). Si aprueba D1: sesión nueva en `chore/subir-estables` (R2b): `git switch -c chore/subir-estables origin/master && git branch --unset-upstream`, editar solo `datastore` y `kotlinx-serialization` en `gradle/libs.versions.toml`, correr `./gradlew :shared:testAndroidHostTest` tres veces con `--rerun-tasks`, `:shared:detekt`, `:androidApp:assembleDebug` y la puerta de iOS (con el candado de Gradle del PC compartido), marcar R2b y la casilla del PR #3.
2. R3 (`spike/web`) puede empezar en paralelo: primero mover `sqlite-bundled` a `androidMain`/`iosMain`, luego añadir `wasmJs` y seguir la lista de §5 del informe.

## Skills sugeridas

- `mobiai-kmp` y `mobiai-android-build` (R2b), `mobiai-mobile-verification` (cierre de R2b), `mobiai-mobile-planning` y `mobiai-kmp` (R3), `mobiai-brain` (guardar con `mobiai brain save` lo duradero: Room y DataStore tienen web oficial; `sqlite-bundled` no; en navegador no hay `SystemFileSystem` ni `runBlocking`).
- Context7 / documentación oficial para Room 3 web (`WebWorkerSQLiteDriver`) y DataStore (`DataStore.Builder`, `WebOpfsStorage`) cuando se escriba el código de R3.
