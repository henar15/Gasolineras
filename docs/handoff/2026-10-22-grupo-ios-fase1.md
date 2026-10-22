# Traspaso: grupo iOS (R1c, R1d y R1e)

Fecha: 2026-10-22. Rama: `fix/ios-giro-red-release` (desde `origin/master` `4e49813`, **sin upstream y sin `push`**). Plan: `docs/plans/2026-10-22-ios-giro-red-release.md` (todas las casillas marcadas). Informe de iOS: `docs/verificacion/2026-10-22-ios.md`.

## Estado

Cuatro commits locales, uno por bloque (`git log --oneline origin/master..HEAD`):

| Commit | Bloque | Qué |
|---|---|---|
| `c83a1c4` | docs | Agrupación de R1c, R1d y R1e en una rama (hoja de ruta y `AGENTS.md` §11) |
| `3e7fd26` | R1e | `ios.yml`: entrada `configuration` (`Release` por defecto, `Debug`), usada en `-configuration` y en `Products/<configuración>-iphoneos`; sigue sin firmar |
| `0397c3e` | R1d | `Info.plist`: excepción ATS solo para `sedeaplicaciones.minetur.gob.es` (`NSExceptionRequiresForwardSecrecy = false`); `AppError.NetworkUnavailable` conserva la `cause` y `toNetworkError()` la escribe en el log (Kermit, etiqueta `Network`); `NetworkErrorsTest` |
| `517767c` | R1c | `coveredHeightPx` (función pura: recorta a 0 y trata `NaN` como 0) en `ExploreLayout.kt`, usada por `mapLower`; `ExploreLayoutTest` reproduce el −1100 (falló antes, pasa después) |

- **Verificado en JVM/compilación**: tests de host 346 en verde (341 de línea base + 2 de R1d + 3 de R1c), ×3 con `--rerun-tasks`, detekt, puerta de iOS y `assembleDebug`. La evidencia de la verificación final del auditor está en el informe de la sesión.
- **Nada de esto se ha probado en el iPhone**: ATS, el build Release y el giro dependen del run de macOS y del dispositivo.
- Fuentes de lo que se afirma: el tipo de build de Kotlin/Native sale de la variable `CONFIGURATION` de Xcode (documentación de JetBrains y `XcodeEnvironment.kt` del plugin); las claves ATS se comprobaron en la documentación de Apple.

## Problemas abiertos

- **Vista dividida al volver a vertical (iOS)**: investigada, sin causa confirmada. El código no tiene estado que retenga `twoPanes` (`App.kt:68-70`); la única hipótesis que lo explicaría es que `maxWidth`/`maxHeight` del `BoxWithConstraints` no se actualicen tras girar. Si se confirma con el build de esta rama, se abre el bloque `R1f` (`fix/ios-vista-dividida`). No se ha creado hoy un bloque sin evidencia.
- **Memoria al enlazar Release**: `gradle.properties` tiene `-Xmx2048M` para Gradle y el daemon de Kotlin. El run de Debug pasó con eso, pero Release (LLVM con optimizaciones) usa más memoria y tiempo. No está verificado que baste dentro de `timeout-minutes: 60`. Si el run falla por memoria o tiempo, subir los valores (p. ej. `-Xmx4g`) en un commit aparte; no se ha tocado porque también afecta a los builds de Android.
- Un fotograma con las anclas de la hoja antiguas deja el relleno inferior del mapa en 0 (arreglo A). El arreglo B (anclas recalculadas en la misma composición) queda para R8.
- Sin ver todavía el `NSError` real de la descarga en iOS: ATS sigue siendo la causa «probable».
- Lo que R1 no pudo probar en iOS y se prueba ahora con datos: cascada de «atrás» de Navigation 3 (CMP-9338), favoritas (Room) y transiciones. Si el atrás falla: plan B, bloque `fix/navegacion-ios`.

## Siguiente paso exacto

1. Subir la rama (pide confirmación):

   ```bash
   git push -u origin fix/ios-giro-red-release
   ```

2. Lanzar el workflow en Release (gasta minutos de macOS):

   ```bash
   gh workflow run ios.yml --ref fix/ios-giro-red-release -f configuration=Release
   ```

3. Cuando termine, descargar el artefacto `ios-ipa` (`gh run list --workflow ios.yml --limit 1`, luego `gh run download <id> -n ios-ipa`) e instalar `Gasolineras.ipa` con Sideloadly y tu Apple ID.
4. En el iPhone comprobar, anotando OK/fallo en `docs/verificacion/2026-10-22-ios.md`:
   - El listado y el histórico de una ficha cargan (R1d). Si no: Console del iPhone, filtrar «Network», y mirar el `NSError`.
   - Vertical → horizontal → vertical → horizontal, con la lista abierta, sin ficha y con ficha: sin cierre de la app (R1c).
   - ¿Desaparece el stuttering de las animaciones con Release? (R1e).
   - ¿Persiste la vista dividida (mapa y panel «Elige una gasolinera…») al volver a vertical? Capturas.
   - Con datos: abrir Favoritas y volver con el gesto del borde izquierdo; abrir una ficha y volver; marcar una favorita, cerrar la app del todo y reabrir (Room); transiciones.
5. Pedir el PR (skill `mobiai-create-pr`, solo con orden del usuario) con los cuatro commits; en el PR indicar qué quedó sin probar. Después, abrir sesión nueva para el siguiente bloque de la hoja de ruta (R1b, R2, R4 o R6), cada uno desde `origin/master`.

## Skills sugeridas

- `mobiai-mobile-debugging` y `adaptive` (vista dividida / R1f), `mobiai-ios-build` (si el run de Release falla), `mobiai-mobile-verification` y `mobiai-mobile-finishing-branch` (cierre), `mobiai-create-pr` (solo con orden del usuario).
- `mobiai brain save` con lo duradero: el servidor del Ministerio no ofrece ECDHE y el ATS de iOS lo bloquea (excepción por dominio); en iOS un cambio de tamaño no recrea el estado como en Android, así que el código que dependa de anclas o tamaños debe tolerar valores de otra altura.
