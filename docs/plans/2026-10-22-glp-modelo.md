# R6 · GLP: investigación y modelo — Plan

> Rama `feat/glp-modelo` (desde `origin/master`). Bloque R6 de `docs/hoja-de-ruta.md`. Sesión sin el usuario presente: las decisiones que le tocan se documentan con opciones, pros y contras en el diseño (`docs/designs/2026-10-22-glp-modelo-design.md`) y se aplica la recomendada si es fácil de revertir.

**Objetivo.** Documentar con fuentes cómo funcionan el GLP bifuel y el «GLP híbrido» (cuándo gasta cada combustible, consumo real, depósito y autonomía) y corregir el modelo (`core/domain/Vehicle.kt`, `Consumption.kt`, `features/lpg/domain/Bifuel.kt`, `LpgAnalysis.kt`) con tests. **No se toca la UI** (se rehace en R8): las firmas existentes se conservan y lo nuevo entra con valores por defecto.

**Ambigüedad del encargo.** El texto del bloque R6 habla del modelo de *vehículo* GLP; el encargo de la sesión mencionaba además los precios del Ministerio. Se hace lo que dice el bloque y se añade una sección corta «Datos del Ministerio» que verifica que `FuelType.LPG/CNG/LNG` y el DTO ya cubren esos campos (no hay que añadir tipos de combustible).

## Tareas

- [x] 1. Investigación con fuentes → `docs/designs/2026-10-22-glp-modelo-design.md` (tabla «verificado / supuesto», decisiones con opciones).
- [x] 2. **Consumo real de un bifuel de gasolina** (`lpgConsumptions`): TDD. Hoy el consumo medido de la gasolina se usa como «consumo solo con gasolina», pero en un bifuel que va casi siempre con GLP esa gasolina es la del arranque en frío y sale ridículamente bajo; falsea el veredicto. Se unifica con el diésel dual-fuel: lo medido es el consumo del modo GLP y el consumo «solo gasolina» sale del coche.
- [x] 3. **Autonomía total** (`Vehicle.primaryRangeKm`, `Vehicle.totalRangeKm`): TDD. Suma de lo que da el GLP y lo que queda en el depósito base cuando se acaba (bifuel de gasolina: suma de depósitos; dual-fuel: el diésel se gasta también en modo mixto). Contraste con el dato homologado del Dacia Hybrid-G 150 (1.500 km).
- [x] 4. **Trayecto que sigue con el combustible base cuando se acaba el GLP** (`LpgAnalysis.Ready.tripCostFallingBack`…): TDD. Hoy el coste del trayecto supone todo el viaje en modo GLP aunque el depósito no llegue; un bifuel vuelve solo a gasolina.
- [x] 5. **Constantes y KDoc con fuente**: factor GLP/gasolina (1,2) con el rango 10–29 % que sí está en fuentes, relleno al 80 % (UNECE R67, tolerancia +0/−5 %), equivalencia diésel/GLP. Sin cambio de comportamiento salvo tests de caracterización.
- [x] 6. **Fixture del Ministerio** (3–4 estaciones reales de Madrid, GLP / GNC / GNL / ninguno) y test de lectura por el repositorio real: comprueba que GLP, GNC y GNL llegan al dominio.
- [x] 7. Verificación (tests ×3, detekt, iOS, `assembleDebug`), casilla R6 y traspaso `docs/handoff/2026-10-22-r6-glp.md`.

## Restricciones

- Sin dependencias nuevas, sin campos nuevos en `Vehicle` que lleguen a Room (`ProfileEntity` mapea campo a columna: un campo nuevo sería un cambio de esquema). Todo lo nuevo son propiedades derivadas o funciones puras.
- Firmas públicas existentes intactas (`compareBifuel`, `lpgConsumptions`, `lpgAnalysis`); lo nuevo con valores por defecto. `LpgViewModel` y los composables compilan sin tocarse.
- Un único Gradle a la vez, con el candado de `%TEMP%` (`AGENTS.md` y encargo).
