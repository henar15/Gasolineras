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

## iOS no carga el listado del Ministerio: ATS y servidor sin ECDHE

- id: ios-no-carga-el-listado-del-ministerio-ats-y-servidor-sin-ec-20261022-181246
- type: bug_fix
- status: active
- platform: ios
- area: network
- date: 2026-10-22

### Symptom
La app en iPhone muestra «Sin conexión» al descargar el listado; la búsqueda de Ruta (Photon) y Safari sí funcionan.

### Root Cause
El servidor sedeaplicaciones.minetur.gob.es solo habla TLS 1.2 y no acepta ninguna suite ECDHE (comprobado con openssl). App Transport Security de iOS exige forward secrecy y lo bloquea. NetworkErrors.kt traducía cualquier IOException a NetworkUnavailable sin causa, por eso no se veía el motivo.

### Investigation Notes
Causa probable, sin ver el NSError real: se confirma al probar el .ipa de master en el iPhone (R1d).

### Resolution
Excepción ATS solo para ese host con NSExceptionRequiresForwardSecrecy=false y causa conservada en el log (Kermit, etiqueta Network). Quitar la excepción si el servidor añade ECDHE.

### Files
- iosApp/iosApp/Info.plist
- shared/src/commonMain/kotlin/com/example/gasolineras/core/network/NetworkErrors.kt

## iOS no recrea el estado al cambiar de tamaño: anclas de otra altura

- id: ios-no-recrea-el-estado-al-cambiar-de-tama-o-anclas-de-otra-20261022-181246
- type: bug_fix
- status: active
- platform: ios
- area: compose
- date: 2026-10-22

### Symptom
La app se cierra al girar de vertical a horizontal en iOS (IllegalArgumentException en PaddingValues).

### Root Cause
mapLower salía negativo durante un fotograma: las anclas de la hoja se actualizan tras la composición (LaunchedEffect) y siguen siendo las de la altura anterior. Android recrea la actividad y no lo sufre; iOS no recrea nada.

### Investigation Notes
Verificado con 5 informes .ips. Latente también en Android con pantalla dividida o plegable.

### Resolution
coveredHeightPx recorta a 0 y trata NaN como 0. Regla duradera: el código que depende de anclas o tamaños debe tolerar valores de otra altura. La opción B (anclas recalculadas en la misma composición) queda para R8.

### Files
- shared/src/commonMain/kotlin/com/example/gasolineras/features/explore/ui/ExploreLayout.kt

## Enlazar iOS en Release se queda sin memoria con 2 GB

- id: enlazar-ios-en-release-se-queda-sin-memoria-con-2-gb-20261022-181246
- type: bug_fix
- status: active
- platform: ios
- area: ci
- date: 2026-10-22

### Symptom
ios.yml en Release falla en :shared:linkReleaseFrameworkIosArm64 con OutOfMemoryError: Java heap space (DevirtualizationAnalysis, LTO).

### Root Cause
org.gradle.jvmargs y kotlin.daemon.jvmargs de gradle.properties fijan 2 GB; Debug no optimiza y basta, Release necesita más.

### Investigation Notes
No consta en qué proceso corre el compilador nativo, por eso se suben los dos. Con 4 GB el run salió bien (macos-26).

### Resolution
Paso del workflow que añade -Xmx4g al gradle.properties del usuario del runner; los builds locales siguen con 2 GB.

### Files
- .github/workflows/ios.yml

## En web stringArrayResource devuelve una lista vacía en la primera composición

- id: en-web-stringarrayresource-devuelve-una-lista-vac-a-en-la-pr-20261023-130533
- type: bug_fix
- status: active
- platform: kmp
- area: compose-resources
- date: 2026-10-23

### Symptom
Al abrir la ficha en el navegador (wasmJs), BestDaySkeleton lanzaba IndexOutOfBoundsException («Empty list doesn't contain element at index 0») y la composición quedaba rota. En Android e iOS no pasa.

### Root Cause
Compose Resources lee las cadenas de forma asíncrona en web (ResourceState.web.kt) y bloqueando en Android/iOS (ResourceState.blocking.kt): en web, stringArrayResource es una lista vacía hasta que llegan.

### Investigation Notes
Encontrado en la primera ejecución web de R3 (Chromium 155). Commit 1544296.

### Resolution
List<String>.itemOrBlank(index) en core/ui (etiqueta vacía mientras no llega), con test. Regla: nunca indexar directamente el resultado de stringArrayResource.

### Files
- shared/src/commonMain/kotlin/com/example/gasolineras/core/ui/StringArrays.kt
- shared/src/commonMain/kotlin/com/example/gasolineras/features/stationdetail/ui/BestDay.kt
