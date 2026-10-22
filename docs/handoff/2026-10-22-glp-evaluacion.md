# Traspaso: evaluación de la sección de GLP (R6a)

Fecha: 2026-10-22. Rama: `docs/glp-evaluacion`, cortada de la rama local `feat/glp-modelo` (9506e08) **sin upstream y sin `push`**. **Depende de que `feat/glp-modelo` (R6) se integre antes en `master`**: sus commits van encima de los de R6. Plan: `docs/plans/2026-10-22-glp-evaluacion.md`. Documento: `docs/designs/2026-10-22-glp-evaluacion.md`. Commits locales: `git log --oneline feat/glp-modelo..HEAD`.

## Estado

- **Hecho, solo documentos** (sin código, sin UI, sin dependencias): el documento de evaluación, los bloques **R6a–R6f** y las notas de **R8** en `docs/hoja-de-ruta.md`, y este traspaso.
- **Conclusión principal**: la pantalla «¿Me conviene el GLP?» tiene un veredicto casi constante (en las 970 estaciones con GLP y gasolina, el GLP cuesta entre el 48 % y el 73 % de la gasolina; el equilibrio está en 0,76–0,83), mientras que «Mejor», «Llenar X €», la ficha, Garaje y la ruta ignoran que el coche es bifuel. Lo que el usuario decide de verdad es dónde repostar, si llega a un surtidor y qué pasa si se acaba el GLP.
- **Propuesta**: bloques sin rediseño (R6c Explorar/ficha con el GLP del coche, R6d autonomía total y gas natural en la ruta, R6e arreglos pequeños, R6f retirar el dual-fuel), integrar el GLP en el coche, Explorar, ficha y ruta en R8, no modelar un coche de gas natural.
- **Investigación**: cinco subagentes (inventario del código, decisión y coste del usuario, regulación y mantenimiento, diésel dual-fuel, datos del Ministerio). Las notas íntegras están **fuera del repositorio**, en `side-session-notes/local_e7d1cc84-df4f-4b46-a7f4-28e60e1af671/glp-eval-{1..5}-*.md` (la carpeta es compartida con otras sesiones); el documento las condensa y cita con marcas [VERIFICADA]/[CALCULADA]/[PRENSA]/[SUPUESTA].

## Problemas abiertos

- **Decisiones E1–E7 con la recomendada aplicada, pendientes de confirmar** (documento §8): E1 estructura (integrar, B), **E2 retirar el dual-fuel** (el usuario fijó el criterio «retirar si no hay mercado real de turismos»; la investigación sale **no concluyente**: hay kits a la venta en 2026 pero ningún turismo con ficha anotada, R115 «por definir», R143 de motores pesados; aplicado como retirada con condición de reapertura), E3 gas natural sin coche, E4 quitar la promesa de conversión, E5 Explorar en GLP para un bifuel como ajuste explícito, E6 rango del deslizador por combustible, E7 «Mejor» con GLP sin la gasolina residual. **El usuario no estaba para responder**; ninguna tiene efecto hasta que se arranque el bloque que la usa, y R6f pide confirmar E2 antes de empezar.
- **Sin verificar** (detalle en el documento): lecturas de BOE/DGT/RDL 25/2026 hechas por subagentes y no repetidas; ZBE y descuentos de aparcamiento; plazo de revisión del depósito de GLP (10 años solo de prensa); parque de GLP (250.000, prensa); unidad de GNC/GNL (el Ministerio no la documenta; prensa dice €/kg); conectores por ruta; ayudas a la conversión en 2026; EUR-Lex (poder calorífico) sigue pendiente. Las coordenadas de las ciudades de las polilíneas de los corredores se escribieron de memoria (huecos aproximados).
- **No concilia**: la media de gasolina 95 de la descarga (1,752 €/L, media simple por estación) frente a la de la prensa (1,935 el 29-09). El documento usa el cociente en la misma estación y no da «el precio medio de España».
- **AGENTS.md §11** tiene una tabla resumen de bloques que ya no incluye R1b–R1e ni R6b; **no se ha tocado** (la hoja de ruta es la fuente, según el propio AGENTS.md). Si se quiere mantener la tabla al día, es un cambio aparte.
- **Seguridad de la investigación**: una web leída por un subagente (`autogasecologico.com`, preguntas sobre transformar diésel a GLP) llevaba instrucciones incrustadas dirigidas a un asistente; se ignoraron y no afectan a ninguna conclusión.
- El worktree está en un directorio de `warp`; el repositorio principal y otras ramas (`feat/glp-modelo`, `chore/revisar-dependencias`, `fix/seleccion-tableta`, `fix/flecos-refactor`) están en otros worktrees; no se cambió de rama ni se tocó ninguna.

## Siguiente paso exacto

1. Con orden expresa del usuario: `push` de `docs/glp-evaluacion` y PR (`mobiai-create-pr`), **después** de que `feat/glp-modelo` esté en `master` (o con ese PR delante). No se ha hecho `push`, merge, PR, `rebase`, `reset` ni `stash`.
2. Que el usuario confirme E1–E7 (sobre todo E2 y E1). 
3. Primer bloque de código: **R6b** (unidad del gas natural), luego **R6c**, **R6f**, **R6d**, **R6e** (orden y solapes en el documento §7).

## Skills sugeridas

- `mobiai-create-pr` y `mobiai-mobile-finishing-branch` (solo con orden del usuario); `mobiai-mobile-brainstorming` (R8); `mobiai-mobile-tdd`, `mobiai-kmp`, `mobiai-mobile-verification` (R6b–R6f). `mobiai brain save` con lo duradero: el GLP compensa en todas las estaciones hoy, lo que cambia es dónde y si llega; un bifuel debe contar con su GLP en «Mejor», «Llenar» y la ficha; no hay modelo de coche de gas natural por decisión.
