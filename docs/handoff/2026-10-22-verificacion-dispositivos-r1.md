# Traspaso: verificación en dispositivos (R1)

Fecha: 2026-10-22. Rama: `test/verificacion-dispositivos` (desde `origin/master` `d2830bf`, **sin upstream y sin `push`**). Plan: `docs/plans/2026-10-22-verificacion-dispositivos.md` (todas las casillas marcadas salvo el cierre de este traspaso). Informes: `docs/verificacion/2026-10-22-android.md` y `docs/verificacion/2026-10-22-ios.md`, con capturas JPEG en `docs/verificacion/capturas/`.

## Estado

- **R1 hecho y marcado** en `docs/hoja-de-ruta.md`, con una salvedad: la cascada de «atrás» de Navigation 3 (CMP-9338), Room y las transiciones **no se pudieron probar en iOS**, porque sin listado no hay fichas ni favoritas. Se prueban al final de R1d. Si el atrás falla, plan B: bloque `fix/navegacion-ios`.
- **Android** (móvil y tableta, emuladores): alerta y `AlertsWorker`, widget, banner de anuncios (IDs de prueba), hoja del mapa y «atrás» funcionan. Sus fallos pasan a R1b y R8; la observación 5 a R4.
- **iOS** (iPhone17,3, iOS 26.6.1, `.ipa` Debug de `master`): tres fallos con causa investigada (detalle y evidencia en el informe de iOS):
  1. **Crash al girar de vertical a horizontal**: causa verificada en 5 informes `.ips`. `PaddingValues(bottom = layout.mapLower)` en `ExploreScreenContent.kt:195` lanza `IllegalArgumentException` porque `mapLower` sale negativo un fotograma (anclas de la hoja de la altura anterior, `BottomSheet3Anchors.kt:144`). → R1c.
  2. **Sin listado**: causa probable ATS. El servidor del Ministerio no acepta ECDHE (comprobado con `openssl`); Safari y la búsqueda de Ruta funcionan, el listado no. No se ha visto el `NSError` real. → R1d.
  3. **Stuttering**: build Debug (`ios.yml` usa `-configuration Debug`). Un Release sin firmar se instala igual con Sideloadly. → R1e.
- **Commits locales** de esta rama (todos documentos): `94809b3`, `a698583`, `d423d6f`, `5e4592d` y el de cierre (`git log --oneline origin/master..HEAD`). No hay cambios de código.

## Problemas abiertos

- **Los bloques nuevos (R1b, R1c, R1d, R1e) solo existen en esta rama.** Cada sesión coge el siguiente bloque de `origin/master`, así que hay que integrar el PR de esta rama antes (`mobiai-create-pr`, solo con orden del usuario) o no los verán.
- Sin confirmar: el `NSError` real de la descarga en iOS; si la «vista dividida» que se ve al volver a vertical en iOS es otro fallo (R1c lo reproduce); si el crash también puede darse en Android con pantalla dividida o un plegable.
- Observaciones de Android sin captura: «atrás» en tableta, texto «cuesta 0,000 €/L menos» en la ficha (R4), anuncio nativo de prueba tapando la lista.
- Limitaciones de las pruebas: solo emuladores, ubicación simulada, anuncios de prueba, `AlertsWorker` comprobado al programarse (no una ejecución periódica).

## Entorno local (limpieza pendiente, nada del repo)

- Emulador `Tablet_Test` (2560×1600) y `Pixel_9a` en `~/.android/avd/`; puede haber uno arrancado (`adb devices`; apagar con `adb emu kill`).
- `.ipa` Debug sin firmar descargado en `C:\Users\Tidop\Desktop\GasolinerasKMP-ipa\Gasolineras.ipa` (artefacto del run 39772701055, caduca el 2026-10-29).
- `.codegraph/` sin seguimiento en git; los informes `.ips` están en `C:\Users\Tidop\Downloads\ios debug\` (no se copiaron al repo).

## Siguiente paso exacto

1. Pedir al usuario que integre el PR de esta rama (o decidir con él cómo) para que R1b–R1e estén en `master`.
2. Abrir una sesión nueva por bloque, cada una con `git switch -c <rama> origin/master` y `git branch --unset-upstream`. Orden recomendado:
   - **R1d** (`fix/ios-red-ats`): desbloquea probar iOS. Es un cambio de `Info.plist` y de log.
   - **R1c** (`fix/ios-giro`): Kotlin puro, test en JVM. Se puede hacer en paralelo con R1d.
   - **R1e** (`chore/ios-release-workflow`): workflow con entrada `configuration`; lanzarlo necesita `push` y la orden del usuario.
   - Después, R1b (selección y «atrás» en tableta), R2, R4 y R6, que no dependen de nada.
3. Cada bloque con `mobiai-mobile-tdd` y subagentes (`mobiai-mobile-executing-plans-with-subagents`), y verificación de `AGENTS.md` §7.

## Skills sugeridas

- `mobiai-mobile-debugging` (R1c y R1d), `mobiai-mobile-tdd` y `mobiai-write-tests` (R1c), `mobiai-ios-build` (R1d y R1e), `mobiai-mobile-verification` y `mobiai-mobile-finishing-branch` (cierre de cada bloque), `mobiai-create-pr` (solo con orden del usuario).
- `adaptive` y `navigation-3` para R1b y R1c. `mobiai brain save` con lo duradero: el servidor del Ministerio no ofrece ECDHE y el ATS de iOS lo bloquea; en iOS un cambio de tamaño no recrea el estado, a diferencia de Android.
- Context7 para la documentación de bibliotecas (Ktor Darwin, Navigation 3, Kotlin Multiplatform).
