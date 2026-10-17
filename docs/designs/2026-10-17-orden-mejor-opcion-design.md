# Orden de la lista: "Mejor opción" por coste real — Diseño

**Fecha:** 2026-10-17
**Rama:** `monolith-cottontail` (experimental: no se mergea hasta la revisión del usuario)
**Plataforma:** KMP (`commonMain`)

## Diagnóstico del orden actual

Hoy hay tres órdenes:
- **Barata:** precio por litro; si hay empate, la más cercana.
- **Cercana:** distancia en línea recta.
- **Equilibrada:** `precio × (depósito + consumo × 2 × distancia / 100)`.

Por defecto se usa Barata, y sin ubicación se fuerza Barata.

Problemas:
1. "Equilibrada" no explica qué equilibra ni enseña el número por el que ordena, así que el orden parece arbitrario.
2. La fórmula supone el depósito lleno desde cero (el precio pesa demasiado) y mide en línea recta (por carretera hay un 25–40 % más).
3. "Barata" dentro de 10 km pone primero una gasolinera a 9,8 km que es 1 céntimo más barata, aunque ir hasta allí cueste más que lo que se ahorra.
4. La tarjeta compara con la media de la provincia, que no es una decisión real. La pregunta del usuario es "¿me compensa ir a esta en vez de a la de al lado?".
5. Las cerradas se mezclan con las abiertas.

**Referencias:**
- GasBuddy y clever-tanken ordenan por precio o distancia. GasBuddy tiene además un "Find Gas" que combina ambos sin explicar el cálculo.
- GasolinaApp ordena por precio, distancia o ambos.
- Google Maps ordena por relevancia.
- No hay ninguna que muestre el ahorro neto descontando el desvío: es el elemento diferencial.

## Decisiones (grill con el usuario, 2026-10-17)

| Tema | Decisión |
|---|---|
| Qué responde la lista por defecto | "¿Dónde me sale más barato?": orden **Mejor** por coste real |
| Litros del cálculo | Automático: media de tus repostajes (≥ 2); si no, el 70 % del depósito |
| Selector | Botones conectados M3 Expressive: **Mejor · Barata · Cerca** |
| Ahorro de la tarjeta | Frente a la **gasolinera abierta más cercana**, con el desvío ya descontado |
| Cerradas / destacada | Las cerradas van al final, atenuadas; no hay tarjeta destacada |

## Modelo

- `enum class Orden { MEJOR, PRECIO, DISTANCIA }` con etiquetas "Mejor", "Barata" y "Cerca". `EQUILIBRADA` desaparece y se lee como `MEJOR` con `@JsonNames("EQUILIBRADA")`.
- Por defecto: `Filtros.orden = MEJOR` y `PreferenciasBusqueda.orden = MEJOR`.
- **Migración de `perfiles.json`:** se añade `Perfiles.version: Int = 1`. Al leer, si `version < 2`, los perfiles con `orden == PRECIO` pasan a `MEJOR`, porque era el valor por defecto y no una elección. Después se guarda `version = 2`. Los que estaban en `DISTANCIA` se respetan.

## Coste real (funciones puras en `domain/util/CosteReal.kt`)

```kotlin
const val FACTOR_CARRETERA = 1.3          // línea recta → carretera
const val FRACCION_DEPOSITO_TIPICA = 0.7
const val UMBRAL_AHORRO_VISIBLE_EUR = 0.10

fun litrosTipicos(repostajes: List<Repostaje>, deposito: Int): Double
// media de litros de los repostajes si hay 2 o más; si no, deposito × 0,7

fun costeReal(precio: Double, distanciaKm: Double, litros: Double, consumoL100: Double): Double
// precio × litros + precio × consumoL100 / 100 × distanciaKm × 2 × FACTOR_CARRETERA

fun ahorroFrente(referencia: Double, coste: Double): Double?   // null si |dif| < 0,10
```

Los repostajes son hoy globales (no por perfil), así que se usa la media global. Asociarlos a cada perfil es una mejora futura.

## Orden y referencia (`construirUiState`)

`construirUiState` recibe dos parámetros nuevos: `litrosTipicos: Double` y `ahora: LocalDateTime`. Para la apertura se usa `estadoApertura` de `domain/util/Horario.kt`.

`ItemGasolinera` gana:
- `cerrada: Boolean`
- `costeReal: Double?` (null sin distancia)
- `ahorro: Double?` (frente a la referencia, ya con el umbral aplicado)
- `esReferencia: Boolean`

Cálculo:
- **Referencia:** la gasolinera **abierta** con menor distancia. Si no hay ubicación, no hay referencia.
- **MEJOR:** por `costeReal` y, si hay empate, por distancia.
- **PRECIO:** por precio y, si hay empate, por distancia.
- **DISTANCIA:** por distancia y, si hay empate, por precio.
- En los tres órdenes las cerradas van al final, manteniendo el orden entre ellas. Es una partición estable.
- **Sin ubicación:** se fuerza PRECIO, sin ahorro ni referencia. En la UI, "Mejor" y "Cerca" aparecen desactivados con la descripción "Activa la ubicación".

## UI

- **Cabecera del sheet**, en dos líneas:
  1. "210 gasolineras cerca · desde 1,659 €/L".
  2. Grupo de botones conectados "Mejor · Barata · Cerca", a todo el ancho.
     - Los extremos son redondeados y las uniones tienen un radio pequeño.
     - El seleccionado se rellena de `primaryContainer` y redondea sus esquinas interiores con un spring expressive.
     - El color cambia con effects.
     - Al cambiar suena `SegmentTick` (`haptica.seleccion()`).
     - Semántica: `selectableGroup` y `Role.RadioButton`.
     - Con "Quitar animaciones" el estado se sigue viendo.
- **Tarjeta:** el texto de ahorro frente a la media se sustituye por:
  - "Ahorras 2,10 €" en `coloresPrecio.barato` cuando el ahorro es ≥ 0,10.
  - "+0,80 €" en `onSurfaceVariant` cuando sale ≥ 0,10 € más cara.
  - "La más cercana" en `onSurfaceVariant` si es la referencia.
  - Nada en otro caso.
  - Las cerradas se ven con `alpha` 0,6 y su estado de apertura en `caro`.
  - TalkBack: "ahorras 2,10 euros frente a la más cercana".
- **Editor de perfil:** "Al abrir la app" pasa a ofrecer Mejor · Barata · Cerca.
- La ficha mantiene su comparación con la media de la provincia.
- El acceso directo "Más barata" sigue fijando PRECIO.

## Tests

- `CosteRealTest`:
  - Litros típicos con 0, 1 y 2+ repostajes.
  - Coste (incluye el factor carretera).
  - Ahorro con el umbral.
  - El caso "9,8 km por 1 céntimo": Mejor prefiere la cercana.
- `ConstruirUiStateTest`:
  - MEJOR ordena por coste.
  - Las cerradas van al final en los tres órdenes.
  - La referencia es la abierta más cercana.
  - Sin ubicación se usa PRECIO sin ahorro.
- `PerfilesRepositorioTest`:
  - `EQUILIBRADA` se lee como `MEJOR`.
  - Con `version` 1, PRECIO pasa a MEJOR y DISTANCIA se mantiene.
  - Tras guardar, `version` vale 2.

## Fuera de alcance

- Distancia real por carretera (OSRM).
- Valor del tiempo.
- Repostajes por perfil.
- Tarjeta destacada.

## Verificación (emulador Pixel_9a, 2026-10-17)

| # | Comprobación | Resultado |
|---|---|---|
| 1 | Abrir la app | OK: "Mejor" seleccionado; el perfil migrado pasa de Barata a Mejor |
| 2 | Primera tarjeta en Mejor | OK: Alcampo a 4,9 km, "ahorras 3,29 € frente a la más cercana" (desvío descontado) |
| 3-4 | Barata / Cerca | OK: en Cerca la primera es "Más cercana" y el resto muestra "Ahorras" o "+X €" |
| 5 | Cerradas | OK: al final, atenuadas, con "Abre lun 7:00" |
| 6 | Sin ubicación | OK: solo "Barata" activa; "Mejor" y "Cerca" con "Activa la ubicación" |
| 7-8 | Escala 0 y perfil guardado en Cerca | Cubierto por los tests de migración; no se ha mirado a mano |

Ajustes tras la verificación:
- "La más cercana" pasa a "Más cercana", porque se cortaba.
- Durante la primera carga, la cabecera dice "Buscando gasolineras…" en lugar de "Sin gasolineras cerca".

Comprobado, no es fallo:
- El emulador está en GMT con reloj de 12 h: "3:16" eran las 15:16, así que "Cierra 22:00" era correcto.

Pendiente:
- Los horarios del Ministerio están en hora peninsular y la app los compara con la zona horaria del móvil. Un móvil en Canarias (que va una hora por detrás) o de viaje vería mal "abierta/cerrada". Mejora: usar Europe/Madrid, y Atlantic/Canary para las provincias 35 y 38.
- Cambiar el orden marca el perfil como modificado (es lo diseñado: el orden forma parte del perfil).
