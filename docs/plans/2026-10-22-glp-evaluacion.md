# Evaluación de la sección de GLP frente a la realidad — plan

> **Para quien ejecute:** `mobiai-mobile-executing-plans-with-subagents`. Los pasos usan casillas. **No hay código de producción**: es análisis y planificación (sin TDD, sin tocar UI ni dependencias).

**Objetivo:** juzgar si la sección de GLP de la app está bien planteada para quien conduce un coche de gasolina+GLP (y otros con gas), y convertir la conclusión en bloques de `docs/hoja-de-ruta.md`.

**Enfoque:** reutilizar la investigación de R6 (`docs/designs/2026-10-22-glp-modelo-design.md`), inventariar el código real, investigar solo lo que falta para esta pregunta (decisiones y datos del usuario real), contrastar necesidad frente a oferta y proponer con opciones, pros/contras y recomendada.

**Plataforma:** KMP (solo documentos). **Rama:** `docs/glp-evaluacion`, desde `feat/glp-modelo` (9506e08); depende de que R6 se integre antes en `master`.

---

## Reparto (subagentes, alcances acotados, salida resumida)

Ninguna tarea escribe en el repositorio salvo la 6; las notas largas van a la carpeta de notas compartida (fuera del repo).

| # | Tarea | Quién | Tocan ficheros |
|---|---|---|---|
| 1 | Inventario de código: `features/lpg`, garaje/perfiles, repostajes, ficha, mapa/filtros por combustible, ruta/autonomía, modelo | subagente `Explore` + CodeGraph | solo lectura |
| 2 | Realidad en España A: decisión «¿GLP o gasolina?», coste/100 km, precios y surtidores (Ministerio, CORES, AOGLP, Repsol/Cepsa/…), qué datos tiene a mano el usuario | subagente general | solo lectura/web |
| 3 | Realidad en España B: etiqueta ambiental (DGT), mantenimiento y revisiones, homologación, parque y oferta (bifuel, Dacia Hybrid-G, GNC/GNL), ayudas/IVA | subagente general | solo lectura/web |
| 4 | **Diésel dual-fuel**: ¿tiene mercado real/homologación en España para turismos hoy? (decide la retirada) | subagente general | solo lectura/web |
| 5 | Viabilidad de datos: qué da el Ministerio (GLP/GNC/GNL), cobertura de surtidores en ruta, unidades GNC/GNL | subagente general | solo lectura/web |

Las 1–5 son independientes: se lanzan en paralelo.

## Tareas de redacción (en serie, en la sesión principal)

- [x] **T1. Contraste**: tabla «el usuario necesita» frente a «la app ofrece», veredicto por apartado (correcto, incompleto, sobra, mal planteado, falta) y la pregunta «apartado propio o integrado en perfiles, ficha y ruta».
- [x] **T2. Propuesta**: mantener / quitar / añadir / reestructurar, con opciones A/B/C, pros y contras y recomendada, ordenada por valor y coste. Las decisiones que dependan del usuario se le preguntan de una en una; con el usuario ausente quedan en el §8 del documento con la recomendada aplicada y «pendiente de confirmar».
- [x] **T3. Documento** `docs/designs/2026-10-22-glp-evaluacion.md`: cada afirmación marcada como **verificada**, **de prensa** o **supuesta**, con fuentes.
- [x] **T4. Hoja de ruta** (`docs/hoja-de-ruta.md`): bloques nuevos (rama, depende de, hecho cuando, te toca, skills), lo que afecte a R8 anotado en R8, y la retirada del diésel dual-fuel (si no hay mercado) anotada en su bloque.
- [x] **T5. Traspaso** `docs/handoff/2026-10-22-glp-evaluacion.md` y casillas de este plan al día.
- [x] **T6. Commits locales** (`docs:` + `Co-Authored-By: Claude Sonnet 5.5`), un `git add` por fichero. Sin `push`, merge, PR, rebase, reset ni stash.

## Criterios de terminado

- Cada fila del contraste cita el fichero/línea del código o la fuente.
- Ninguna afirmación del mundo real sin su marca (verificada / prensa / supuesta).
- Los bloques de la hoja de ruta se pueden coger en una sesión sin contexto.
- La rama queda lista para `push` y PR cuando el usuario lo ordene.
