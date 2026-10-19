# Eventos hacia el ViewModel: práctica actual y guía oficial (2026-10-19)

> Decisión D15 (elegida: `onEvent` con eventos sellados en todos los ViewModels). Esta investigación valida la elección y fija sus guardas.

## 1. Qué dice la guía oficial

- [Eventos de UI](https://developer.android.com/topic/architecture/ui-layer/events): una función con nombre por acción (`refreshNews()`, `userMessageShown()`); no recomienda un manejador genérico ni un tipo sellado de eventos, ni lo prohíbe. Los eventos puntuales van como estado, no como `Channel`/`SharedFlow`.
- [State holders](https://developer.android.com/topic/architecture/ui-layer/stateholders): **no dice nada** sobre qué hacer cuando un ViewModel crece o expone muchas funciones. Lo que sí fija: la lógica de negocio vive en dominio/datos y se invoca desde el ViewModel; la lógica de UI puede ir en clases simples con `remember`; no pasar el ViewModel a composables hijos. Cualquier receta para ViewModels grandes es una extrapolación (mover lógica a dominio/datos, separar lógica de UI en clases simples).

## 2. Qué hacen proyectos reales

Muestreo con la API de GitHub (hasta 30 `*ViewModel.kt` principales por repositorio; heurística por expresiones regulares: "punto único de eventos" = `onEvent`/`onAction`/`handleAction`/`eventSink`/…; "funciones públicas" = `fun` no privada a nivel de clase). Aproximado, no exhaustivo.

| Proyecto | Tipo | ViewModels | Punto único de eventos | Funciones públicas (sin evento): mediana / máx. |
|---|---|---|---|---|
| android/nowinandroid | muestra oficial Google | 7 | 0 | 3 / 6 |
| android/architecture-samples | muestra oficial Google | 4 | 0 | 4 / 6 |
| android/compose-samples | muestras oficiales | 24 | 0 | 2,5 / 10 |
| JetBrains/kotlinconf-app | KMP, JetBrains | 17 | 0 | 2 / 7 |
| touchlab/DroidconKotlin | KMP | 18 | 0 | 0 / 3 |
| chrisbanes/tivi | Circuit (presenters) | 1 | 0 | — |
| **bitwarden/android** | producción grande | 30 | **30 (`handleAction`)** | — |
| mozilla-mobile/firefox-android | producción | 8 | 0 | 1 / 9 |
| Automattic/pocket-casts-android | producción | 30 | 0 | 5 / 21 |
| wikimedia/apps-android-wikipedia | producción | 30 | 0 | 2 / 15 |
| duckduckgo/Android | producción | 30 | 0 | 4 / **181** (`BrowserTabViewModel`) |

## 3. Conclusiones

1. **Lo más extendido es una función por acción** (9 de 11 proyectos), y es lo que usan todas las muestras oficiales de Google y de JetBrains.
2. **Funciona porque sus ViewModels son pequeños** (mediana de 2–4 funciones públicas, máximo 6–10 en las muestras). Cuando crecen, el patrón no ofrece freno: Pocket Casts llega a 21, Wikipedia a 15 y DuckDuckGo a **181** en un solo ViewModel. Es exactamente el síntoma de `GasolinerasViewModel`.
3. **El punto único de eventos también se usa a gran escala**: Bitwarden lo aplica en sus 30 ViewModels medidos (`handleAction`), y en Circuit/Tivi la UI emite eventos a un `eventSink`.
4. La guía oficial **no contradice** `onEvent`: mantiene el flujo unidireccional (eventos arriba, estado abajo). Es una elección de estilo; simplemente no es el estilo de sus muestras.
5. Cuando un ViewModel acumula 20 acciones, la guía no prescribe nada; la salida razonable es la ya decidida: sacar la lógica a clases/casos de uso y dejar el ViewModel como coordinador.

## 4. Guardas para que `onEvent` no se degrade

- Cada rama del `when (event)` delega en una función privada o en una clase: máximo ~3 líneas por rama; el `when` no contiene lógica.
- Los eventos se nombran por lo que ocurre en la UI (`QueryChanged`, `FuelSelected`), no por la orden interna.
- Sin mutadores públicos en los ViewModels: lo vigila el `ArchitectureTest` (el único `fun` público de un ViewModel es `onEvent`).
- La pantalla recibe `onEvent` como una referencia estable (`viewModel::onEvent`); el contenido sin estado recibe `state` y `onEvent`.
- Ningún trabajo asíncrono en `init`/constructor.

## 5. Limitaciones del muestreo

Hasta 30 ViewModels por repositorio, filtrando por ruta; las expresiones regulares pueden fallar con estilos poco habituales (por ejemplo, la mediana de 0 en DroidconKotlin sugiere otra estructura). Los datos de adopción son indicativos, no estadísticos.
