# Verificación de la Fase 10 — Cierre (2026-10-20)

> Rama `refactor/arquitectura-kmp`. Objetivo: textos fuera del código, build sin advertencias, documentación al día y lista de excepciones de `ArchitectureTest` vacía. Sin plan detallado aparte: la fase son cuatro tareas independientes y se verifica aquí.

## Qué se ha hecho

| Tarea | Commits | Detalle |
|---|---|---|
| Advertencias a cero y `allWarningsAsErrors` | `0418748` | Obsoletos sustituidos: `AnchoredDraggableState` con `flingBehavior` (la hoja del mapa liquida con `anchoredDrag` + `performFling`, mismo muelle y mismo umbral del 50 %), `rememberModalBottomSheetState` → `rememberFullSheetState` (`rememberBottomSheetState` con `Hidden` y `Expanded`), `TextFieldLabelPosition.Attached` → `Cutout`, banner de anuncios → `getLargeAnchoredAdaptiveBannerAdSize`. Opt-in global de `ExperimentalCoroutinesApi` para los tests. Aviso de versión del plugin de Koin a `info` (`koinCompiler { versionCheckSeverity }`). Los *scripts* de Gradle ya no usan los delegados obsoletos (`by creating` / `by registering`) |
| Textos a recursos | `ade489f` | ~150 literales de `explore`, `stationdetail`, `core/ui`, `core/theme` y `androidMain` (notificación de alerta con `getString`, atribuciones del mapa, «Anuncio», «Tu ubicación») pasan a `strings.xml` (+ matrices `weekday_names` / `weekday_initials`). Los textos hablados para TalkBack (`spokenPrice`, `spokenDistance`, resumen del gráfico, nivel de precio) pasan a `@Composable` con recursos. **Test nuevo en `ArchitectureTest`**: falla ante un literal que parezca texto en `ui/`, `theme/` o `platform/` (una sola excepción exacta: el nombre de la fuente de teselas `IGNBase`) |
| Escapes `\uXXXX` | `ade489f` | Los 53 escapes de caracteres imprimibles pasan a los caracteres reales (regla de §8); no queda ninguno en código |
| `ArchitectureTest` | `8691d92` (fase 9) | Lista de excepciones **vacía** |
| README, `AGENTS.md`, memoria | este commit | README reescrito (funciones, estructura real, comandos, iOS, notas); `AGENTS.md` pasa de «refactor en curso» a «terminado en la rama» y gana la §11 «Abierto tras el refactor»; dos entradas en `.mobiai/brain` (fases 5-9 y fase 10) |

## Decisiones de la fase

- **`allWarningsAsErrors` en `:shared` y `:androidApp`**, con una excepción acotada: las tareas `*KotlinMetadata` (metadatos del código compartido de iOS) avisan de bibliotecas duplicadas (`savedstate`, `collection`, `navigationevent`…: las compilaciones AndroidX y JetBrains de las dependencias). No vienen de este código; todas las compilaciones reales (Android, iOS arm64 y simulador, tests) sí fallan ante un aviso.
- **Las ayudas de presentación en español** de `core/utils/Formats.kt` (decimales con coma, «Abierta · cierra a las…», resumen «209 gasolineras cerca») y las etiquetas de `FuelType`/`SortOrder` **siguen en código**, documentado en `AGENTS.md` §6: pasarlas a recursos es el trabajo de la traducción (decisión de más adelante) y hacerlo ahora no cambiaría ningún comportamiento.
- **Las atribuciones del mapa** («© IGN España (CC BY 4.0)») son recursos; el nombre de la fuente de teselas y su crédito interno son constantes.
- **Propiedad `nativo` de `admob.properties`** y `BuildConfig.ADMOB_NATIVO`: nombres en español que se conservan porque renombrar la clave obligaría a editar el fichero local del usuario (fuera de git).

## Puertas

| Puerta | Resultado |
|---|---|
| `./gradlew :shared:testAndroidHostTest` | **341 tests, 0 fallos**; tres pasadas con `--rerun-tasks` en verde |
| `:shared:detekt` | OK; línea base en 196 hallazgos |
| iOS (`compileKotlinIosArm64`, `…SimulatorArm64`, `compileIosMainKotlinMetadata`, `compileTestKotlinIosSimulatorArm64`) y `:androidApp:assembleDebug` | OK, sin advertencias (salvo las de metadatos descritas) |
| Emulador (Pixel 9a) tras el cambio de la hoja y de los textos | Arrastrar la hoja del mapa de «cerca» a lista completa y de vuelta (liquida en el ancla), filtros en la hoja modal a pantalla completa, lista de resultados («209 gasolineras cerca · desde 1,659 €/L»), tarjeta y ficha con todos los textos, pastilla «Buscar en esta zona», menú de herramientas. Sin fallos de la app en `logcat` |

## Sin verificar

- iOS en dispositivo (compila; la cascada de «atrás» y Room no se han ejecutado).
- La notificación de bajada de precio (ahora `getString` en el *worker*), el widget y el banner de anuncios (tamaño adaptativo «grande»: puede ser algo más alto que el anterior).
- La hoja del mapa en tableta y plegable (solo el emulador de teléfono): el cambio de `settle(velocity)` a `flingBehavior` quita el *decay* del fling, así que un lanzamiento muy rápido ya no «patina» antes de liquidar.
