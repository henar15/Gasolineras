# R7 · `@sqlite.org/sqlite-wasm` 3.54.1-build1 (D12)

Fecha: 2026-10-24. Rama `feat/web`.

## Cambio

- `shared/sqlite-web-worker/package.json`: `3.53.4-build2` → `3.54.1-build1`.
- `kotlin-js-store/wasm/yarn.lock` regenerado con `./gradlew kotlinWasmUpgradeYarnLock`: contiene 3.54.1-build1 y ninguna 3.53.4. **VERIFICADO**

## Resultados

| Paso | Resultado |
|---|---|
| `:shared:wasmJsBrowserDistribution` | VERIFICADO: verde. Avisos de webpack los conocidos (3 «Critical dependency», 2 de tamaño; informe 19 §11.2). |
| Persistencia (Chromium de Playwright, 412 px, producción) | VERIFICADO: se creó el coche «Coche R7» (queda activo), se marcó una favorita (PLENERGY, Arafo) y se eligió el tema Oscuro. Tras recargar, y tras cerrar la pestaña y abrir otra, siguen los tres (coche en la barra, tema oscuro, favorita en «Favoritas y alertas»). Captura: `r7-sqlite-persistencia.png`. |
| Segunda pestaña con la primera abierta | VERIFICADO: la app arranca y no se cae, muestra el aviso «No se pudieron leer tus datos guardados» con «Reintentar» (R4b) y la consola registra `NoModificationAllowedError` (2 veces) y `SQLiteException`/`StorageFailure`. Consola: `r7-sqlite-segunda-pestana.txt`; captura: `r7-sqlite-segunda-pestana.png`. |

Matiz: en la segunda pestaña la barra mostró «Mi coche» (el valor de reserva, no el coche guardado) y el tema oscuro se mantuvo (ajustes por `localStorage`, no por SQLite). Es el comportamiento esperado de R4b.

## `TRUNCATE`: NO se aplica

El informe 19 §11.1 lo condiciona a medir una ventaja o a un error. No hay forma barata de medirlo sin instrumentar el worker y no hay ningún error (con sahpool, WAL cae a `delete` sin consecuencias). **SUPUESTO**: sin ventaja medible.

Criterio para reabrir: un error de diario (journal) o una medida que muestre ventaja.

## Sin verificar

Solo Chromium; no Firefox ni Safari. Sin pruebas de rendimiento ni de bases grandes.
