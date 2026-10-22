# Traspaso: subida a estables (R2b)

Fecha: 2026-10-22. Rama: `chore/subir-estables` (desde `origin/master` `9a48599`, **sin upstream y sin `push`**). Plan: `docs/plans/2026-10-23-subir-estables.md` (casillas marcadas). Informe: `docs/refactor/18-revision-dependencias.md`, sección «Subidas aplicadas». Commits: `git log --oneline origin/master..HEAD` (plan, test de caracterización, subida de versiones, cierre documental).

## Estado

- **R2b hecho.** `gradle/libs.versions.toml`: `datastore` `1.3.0-rc01` → `1.3.0` y `kotlinx-serialization` `1.12.0-RC` → `1.12.0`. Ninguna otra versión ni dependencia; el código de producción no cambia.
- **Verificación** (todo con el candado de Gradle): línea base de `master` 414 tests en verde; tras la subida, `:shared:testAndroidHostTest --rerun-tasks` ×3 con 416 tests (414 + 2 de `CacheCodecTest`), 0 fallos; `:shared:detekt` sin hallazgos nuevos; puerta de iOS y `:androidApp:assembleDebug` en verde; sin avisos nuevos. `dependencyInsight`/`dependencies` antes y después: las RC resolvían de verdad y ahora resuelve `1.12.0` y `1.3.0` sin ninguna RC restante.
- **Red de seguridad añadida:** `shared/src/commonTest/.../core/data/CacheCodecTest.kt` fija los bytes ProtoBuf de la caché (verde con la RC y con la estable).
- Casilla R2b de `docs/hoja-de-ruta.md` y casilla «Revisión de las dependencias nuevas» de `docs/refactor/17-descripcion-pr.md` marcadas.

## Problemas abiertos

- **La rama no está integrada:** sin `push`, PR ni merge (`AGENTS.md` §9). Hace falta la orden del usuario (skills `mobiai-create-pr` y `mobiai-mobile-finishing-branch`).
- **Supuestos sin verificar** (informe 18, «Subidas aplicadas»): qué commits hay entre `1.3.0-rc01` y `1.3.0` (las notas no los desglosan) y que el formato ProtoBuf no varía; esto último lo cubre `CacheCodecTest`, que solo corre en JVM (el NaN canónico `7ff8…` que fija no se ha comprobado en iOS).
- **Nada probado en dispositivo ni en `.ipa`.**
- **`AGENTS.md` dice «línea base: 341 en verde» (§2)**; hoy son 416. Está fuera del alcance de R2b (no se ha tocado); conviene actualizar la cifra en el siguiente bloque que toque `AGENTS.md`.
- Los workflows y ramas de otros bloques (R1c–R1e, R3…) no dependen de esta rama; R3 no necesita R2b.

## Siguiente paso exacto

1. Con la orden expresa del usuario: skill `mobiai-create-pr`, `git push -u origin chore/subir-estables` y abrir el PR a `master` (título tipo `chore: subir DataStore a 1.3.0 y kotlinx-serialization a 1.12.0`); el cuerpo cita el informe 18 y la verificación de arriba.
2. Tras el merge, R3 (`spike/web`) ya parte de las estables; DataStore 1.3.0 trae web estable (`WebLocalStorage`, `WebOpfsStorage`).

## Skills sugeridas

- `mobiai-create-pr` y `mobiai-mobile-finishing-branch` (integrar la rama, solo con orden del usuario).
- `mobiai-brain`: guardar con `mobiai brain save` lo duradero (propuesta abajo).
- `mobiai-kmp` para R3.

## Propuesta para `mobiai brain save` (no guardada: la decide el usuario)

«DataStore 1.3.0 y kotlinx-serialization 1.12.0 (estables) sustituyen a las RC desde R2b. El formato ProtoBuf de la caché de precios tiene un test de bytes fijos (`CacheCodecTest`): cualquier subida de kotlinx-serialization lo pasa antes de aceptarse. Gradle ordena `-RC` por debajo de la estable: antes de comparar «versión vieja contra nueva» hay que mirar qué versión resuelve realmente (`dependencyInsight`/`dependencies`).»
