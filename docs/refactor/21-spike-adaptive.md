# Spike R8 · `adaptive-navigation3` 1.3.0 con CMP 1.12.2

Rama `spike/r8-adaptive` (de usar y tirar), cortada de `master` `e611f2c`. Plan: `docs/plans/2026-10-28-r8-spike-adaptive.md`. Capturas: `docs/designs/capturas-r8/spike/`. Fecha: 2026-10-28.

## Resumen

**La biblioteca funciona con nuestra pila**: compila en Android, iOS y web sin tocar versiones, da dos paneles con un umbral propio de 720 dp y «atrás» (Escape, botón del navegador, gesto de Android) cierra la ficha sin salir de la app. Tiene tres costes reales, que están al final: el directive se construye a mano, la lista se queda fija en 300 dp y hay que sincronizar la selección del ViewModel con la pila.

## Criterios

| CA | Resultado | Evidencia |
|---|---|---|
| CA1 | **PASA** | `:shared:compileKotlinWasmJs` y la puerta de iOS (`compileKotlinIosSimulatorArm64`, `compileKotlinIosArm64`, `compileIosMainKotlinMetadata`, `compileTestKotlinIosSimulatorArm64`): `BUILD SUCCESSFUL`. iOS imprime un aviso nuevo de KLIB (abajo) |
| CA2 | **PASA** | `:androidApp:assembleDebug`: `BUILD SUCCESSFUL`, sin avisos con `allWarningsAsErrors`. Opt-ins en la sección «Opt-ins» |
| CA3 | **PASA en web** | A 412, 820 y 1440 px: Escape cierra la ficha y el «atrás» del navegador también, sin cambiar la URL ni salir de la app (9 comprobaciones PASS, capturas `spike-escape_*` y `spike-atras_*`). En Android, un gesto de atrás desde el borde cierra la ficha de una vez (`a-horizontal-tras-atras.png`) |
| CA4 | **A probar por el usuario** | El gesto cierra la ficha, pero **la animación predictiva no se puede juzgar con capturas**: hay que verla a mano (P1) |
| CA5 | **PASA** | Web a 820 px (x del detalle = 332 px) y Android en horizontal (~923 dp): dos paneles con el umbral de 720 dp. No se probó una anchura de 720–839 dp **en Android** (el emulador es un móvil); a 820 px en web sí |
| CA6 | **PASA con reparo** | En Android con dos paneles el mapa y la hoja siguen en el panel de la lista y la hoja se arrastra (`a-horizontal-vacio.png`). Reparo: la lista queda estrecha (ver «Costes») |
| CA7 | **Se anota** | APK debug: 31.933.790 → 32.229.316 bytes (**+295.526**, +0,9 %). Distribución web: 21.967.628 → 22.211.307 bytes (**+243.679**, +1,1 %) |

## Opt-ins

`@OptIn(ExperimentalMaterial3AdaptiveApi::class)` hace falta en **cada** función que toca `rememberListDetailSceneStrategy`, `ListDetailSceneStrategy.listPane` / `detailPane` o `PaneScaffoldDirective`. En el spike: `AppNavigation`, `exploreEntries` y `paneDirective`. Sin él, el compilador da un error («This material3 adaptive API is experimental…»). Con `allWarningsAsErrors` no basta con un aviso.

## Costes y hallazgos

1. **`PaneScaffoldDirective` no tiene `copy()`.** Para un umbral propio hay que construirlo con su constructor (`maxHorizontalPartitions`, `horizontalPartitionSpacerSize`, `maxVerticalPartitions`, `verticalPartitionSpacerSize`, `defaultPanePreferredWidth`, `excludedBounds`). Se pierde lo que calcula `calculatePaneScaffoldDirective` (tablero, bisagras): en el spike se dejan los valores sencillos.
2. **El ancho preferido de cada panel manda.** Con el valor por defecto (360 dp) dos paneles no caben en 720 dp; se puso 300 dp. Resultado: **la lista queda fija en 300 dp** a 820, 1440 y en Android horizontal, y la ficha se estira con el resto. Hoy `TwoPanes` reparte 45 %/55 %. A 300 dp el buscador queda en «B…», los chips se cortan, las direcciones salen «Calle Jose P…» y el FAB «+» se solapa con un chip. La biblioteca ofrece ancho preferido por entrada (metadatos de panel) y un asa para redimensionar; **la rama 5 tiene que decidirlo** (es una decisión de diseño, no un fallo).
3. **La selección sigue en el ViewModel.** El spike la copia a la pila con `Navigator.syncPaneDetail` (efecto sobre `paneDetailId`) y con un `onBack` de `NavDisplay` que limpia la selección si se sale de la ficha con dos paneles. Funciona, pero son dos fuentes de verdad; la rama 5 debe moverla a la pila (la observación 8 de `docs/verificacion/2026-10-22-android.md`).
4. **Aviso nuevo de KLIB en iOS:** `The same 'unique_name=window-core_commonMain' found in more than one library` (`androidx.window` y `org.jetbrains.androidx.window`, ambos 1.5.0). Los otros cinco avisos de KLIB ya salían en la rama 0 (`savedstate-compose`, `navigationevent-compose`, etc.). No rompe la compilación.
5. **Versiones.** La 1.3.0 se compiló contra CMP 1.10.0, `navigation3-ui` 1.1.0 y `navigationevent-compose` 1.0.1; nuestra pila es CMP 1.12.2, navigation3 1.2.0-rc01. No hubo error de binarios en ninguna plataforma.
6. **Foco del buscador.** Tras rotar y tras el gesto de atrás el buscador aparece con el cursor (a veces abre el teclado). No se comprobó si ya ocurría antes del spike.

## No comprobado

La animación del atrás predictivo (CA4); iOS en ejecución (solo compila; enlazar necesita Mac); Safari; una anchura de 720–839 dp en Android; la tableta física; que `:shared:testAndroidHostTest` y `:shared:detekt` sigan en verde con el spike (no se ejecutaron: el spike no se integra).

## Recomendación para P1

**A (adoptar)**, con la condición de resolver en la rama 5 el ancho de la lista (hallazgo 2) y mover la selección a la pila (hallazgo 3). Ningún criterio falla; el coste en tamaño es de ~0,3 MB en cada plataforma. B (estrategia propia) solo si no se quiere una API experimental con `@OptIn` en la navegación. C no hace falta: el umbral de 720 dp es posible con la biblioteca.
