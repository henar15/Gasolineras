# Bugfixes

<!--
Bugfixes and workarounds worth remembering for this project.
Append entries with: mobiai brain save bugfix (coming in Phase 2).
Mark temporary workarounds as status: temporary so the agent does not
treat them as permanent decisions.
-->

## iOS no compila: 5 errores en commonMain/iosMain (verificado desde Windows)

- id: ios-no-compila-5-errores-en-commonmain-iosmain-verificado-de-20261019-102841
- type: bug_fix
- status: active
- platform: ios
- area: build
- date: 2026-10-19

2026-10-19, :composeApp:compileKotlinIosSimulatorArm64 FALLA en monolith-cottontail@721aeb3. (1) App.kt:289,297,344,345: entrada.arguments?.getString/getBoolean no existen en SavedState de Navigation KMP; hay que usar androidx.savedstate.read { } o rutas tipadas. (2) Ubicacion.ios.kt:47: NSDate.timeIntervalSinceNow sin resolver. El compilador de klibs de Kotlin/Native SI funciona en Windows, asi que el compile iOS se puede usar como puerta de verificacion sin Mac (el link/ejecucion y Xcode siguen requiriendo Mac). Resolver en la primera fase del refactor.

### Files
- composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt
- composeApp/src/iosMain/kotlin/com/example/gasolineras/platform/Ubicacion.ios.kt
