# Verificación de la Fase 2 (2026-10-19)

> iOS en verde y verificación sin Mac. Rama `refactor/arquitectura-kmp`.

## Cambios

| Commit | Contenido |
|---|---|
| `0614c47` | Compilación de iOS: `SavedState.read { … }` en `App.kt` (4 errores), import de `timeIntervalSinceNow` (1 error) y, destapado al arreglar los anteriores, `IosUbicacionService` dividido en servicio Kotlin + delegado `NSObject` separado (Kotlin/Native no permite mezclar un supertipo Objective-C con una interfaz Kotlin; el delegado se mantiene vivo en un campo porque `CLLocationManager` lo guarda con referencia débil) |
| siguiente | Proyecto Xcode adaptado de `IoTInventoryApp` (`iosApp/iosApp.xcodeproj`, `Config.xcconfig`, `Info.plist`, catálogo de recursos con icono generado desde el mismo glifo del icono de Android) y workflows `ci.yml` y `ios.yml` |

## Puertas

| Puerta | Resultado |
|---|---|
| `:shared:compileKotlinIosSimulatorArm64` | `BUILD SUCCESSFUL` |
| `:shared:compileKotlinIosArm64` | `BUILD SUCCESSFUL` |
| `:shared:compileIosMainKotlinMetadata` | `BUILD SUCCESSFUL` |
| `:shared:compileTestKotlinIosSimulatorArm64` | `BUILD SUCCESSFUL` |
| `:shared:testAndroidHostTest` | 117 tests, 0 fallos |
| `:androidApp:assembleDebug` | `BUILD SUCCESSFUL` |

## Proyecto Xcode

Adaptaciones respecto a `IoTInventoryApp`: sin la dependencia de MapLibre (paquete, enlace y `-framework`); producto `Gasolineras.app`; identificador `com.example.gasolineras.Gasolineras$(TEAM_ID)`; `IPHONEOS_DEPLOYMENT_TARGET` 16.0 (el original usaba 18.2, que excluiría iPhones más antiguos); `Info.plist` con `CADisableMinimumFrameDurationOnPhone` y `NSLocationWhenInUseUsageDescription` en español; sin claves de cámara ni de tareas en segundo plano; `ContentView.swift` importa `Shared` en lugar de `ComposeApp`.

Comprobaciones hechas aquí (no hay Xcode): ningún resto de `MapLibre`/`IoTInventoryApp` en el `pbxproj`, llaves y paréntesis balanceados, `Info.plist` y JSON de recursos válidos, YAML de los workflows válido.

## Lo que NO se ha podido comprobar

- **El proyecto Xcode no se ha abierto ni compilado** (requiere macOS): se verifica con el workflow `ios.yml`.
- **Los workflows no se han ejecutado**: necesitan `push` a GitHub, que no se hace sin orden expresa. Es probable que la primera ejecución de `ios.yml` necesite algún ajuste.
- **Enlazar el framework** (`linkDebugFrameworkIosSimulatorArm64` y similares) no es posible en Windows.
- El icono de iOS (1024 px) no se ha visto en un dispositivo.

## Siguiente

Fase 3: spikes (KSP + Room 3, Navigation 3 con la cascada de atrás, detekt + compose-rules, `verify()` de Koin).
