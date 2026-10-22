# Plan: flecos del refactor (R4)

Rama `fix/flecos-refactor` (desde `origin/master`). Bloque R4 de `docs/hoja-de-ruta.md`: tres arreglos pequeños e
independientes, un commit con su test cada uno. Ejecutado por un agente solo, sin el usuario: las decisiones que le
tocaban quedan aquí con opciones y la recomendada aplicada (todas fáciles de revertir).

## Verificación previa contra el código

| Fleco | Estado real |
|---|---|
| Comparación de la ficha | **Confirmado y distinto de lo documentado.** `docs/refactor/14-verificacion-fase8.md` dice que la ficha usa «las estaciones conocidas del mismo combustible», pero `StationDetailViewModel` pasa `snapshot.results` (la lista **filtrada** de Explorar: radio, marcas, precio máximo, 24 h, búsqueda) a `compareStation`, que además descarta todo si el combustible de la ficha no es el explorado. |
| «cuesta 0,000 €/L menos» | **Causa localizada**: `compareStation` ordena con `sortedBy` (estable) y toma `firstOrNull()` como más barata; con un **empate** al precio mínimo, la segunda estación del empate ve a la otra como «la más barata» y `ComparisonLine` pinta una diferencia de 0,000. No hay captura (no hay emulador en esta sesión): se reproduce con un test que falla (los AVD existen pero no se arrancaron: PC compartido). |
| Lecturas de Room | **Confirmado.** `dao.observeAll()` no se captura en ningún repositorio; la excepción llega a `stateIn(viewModelScope)` y cierra la app. Lo reconoce `docs/refactor/15-verificacion-fase9.md`. Consumidores: Explorar, Garage, Editor, Repostajes, GLP, Ruta, Favoritas, Ficha y el trabajo de alertas. |
| Borrador del editor | **Confirmado.** El borrador vive en `ProfileEditorViewModel` (`Local.draft`), sin `SavedStateHandle`. |

## Decisiones (el usuario ausente) — opciones, pros y contras

### D1. Qué conjunto compara la ficha
- **A. La lista filtrada de Explorar (hoy).** + coincide con lo que se ve en la lista. − cambia con los filtros (con una marca filtrada «es la más barata» es mentira), no funciona al cambiar de combustible en la ficha, y contradice lo documentado.
- **B. Todas las estaciones cargadas que venden el combustible.** + literal con la hoja de ruta. − con «Toda España» la «más barata» puede estar a 600 km.
- **C. Estaciones cargadas del mismo combustible y la misma provincia (recomendada, aplicada).** + independiente de los filtros, funciona con cualquier combustible, y es el mismo universo que la media provincial que se muestra justo debajo. − una estación de frontera no se compara con la provincia vecina; la posición pasa a ser tipo «45 de 380» (no el tamaño del radio) y «cuesta X menos» puede apuntar a una estación a 100 km o más en provincias grandes (Badajoz, Cáceres).
- Efecto añadido: ranking con empates (posición = 1 + las estrictamente más baratas) y «la más barata» es la propia estación si está empatada al mínimo (diferencia menor que media milésima), así que desaparece el «0,000 menos».

### D2. Qué se muestra si falla una lectura de Room
- **A. Estado de error en cada ViewModel.** + visible. − toca ~9 consumidores y sus pantallas; es un bloque aparte.
- **B. Seguir con lo último (recomendada, aplicada).** En la frontera de datos, `reading()` registra el fallo y, si no había llegado ningún valor, emite uno de reserva (lista vacía; coche por defecto) y termina: la app no se cae, los datos ya mostrados se conservan y cualquier escritura posterior falla con el `AppError.StorageFailure` que ya se muestra. − el usuario con la base corrupta ve «sin favoritas» sin aviso. Se registra el bloque **R4b** (aviso visible) en la hoja de ruta.
- **C. Dejar caer la app.** Descartada.

### D3. Cómo sobrevive el borrador del editor
- **A. `SavedStateHandle` en el ViewModel (recomendada, aplicada).** + es lo previsto en la Fase 7/8 y se prueba en `commonTest` con `SavedStateHandle()`. − Koin lo inyecta solo, pero la restauración tras matar el proceso con Navigation 3 no se puede comprobar sin dispositivo: queda sin verificar.
- **B. `rememberSaveable` en la pantalla con JSON.** + funciona seguro. − vuelve a la lógica en la UI que la Fase 7 quitó.
- Si `SavedStateHandle` no estuviera en el classpath sin dependencia nueva, se usa B (sin dependencias) y se anota.

## Tareas (un commit por fleco, TDD)

- [x] 1. Comparación de la ficha: tests rojos (empate al mínimo, conjunto de la provincia, combustible cambiado en la ficha, filtros ignorados) → `compareStation` sobre estaciones de la provincia → VM → verde.
- [x] 2. Lecturas de Room: tests rojos con DAO falso que lanza (Favoritas, Repostajes, Perfiles) → operador `reading()` → verde.
- [x] 3. Borrador del editor: test rojo (borrador guardado + `ScreenOpened` → se restaura) → `SavedStateHandle` → verde.
- [x] 4. Hoja de ruta (casilla R4 + R4b), traspaso `docs/handoff/2026-10-22-r4-flecos.md`.
- [x] 5. Verificación: tests ×3 con `--rerun-tasks`, detekt, iOS, `assembleDebug`.
