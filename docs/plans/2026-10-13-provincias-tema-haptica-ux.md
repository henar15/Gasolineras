# Carga por provincia, selector de tema, haptica y legibilidad — Plan

> **For agentic workers:** Use `mobiai-mobile-executing-plans` to implement this plan task-by-task.

**Goal:** Descargar solo las provincias que tocan el radio del usuario en vez de toda Espana; tema
Sistema/Claro/Oscuro + alto contraste persistente; haptica en las selecciones; cards compactas con
provincia en chip de color; y mejoras de legibilidad/accesibilidad.

**Platform:** KMP (Android + iOS), Compose Multiplatform.

---

## Evidencia (API del Ministerio, medido hoy)

| Peticion | Tamano | Tiempo |
|---|---|---|
| `EstacionesTerrestres/` (toda Espana) | 12,2 MB | ~3 s fibra / ~10 s emulador |
| `EstacionesTerrestres/FiltroProvincia/05` (Avila) | 76 KB | 0,19 s |
| `EstacionesTerrestres/FiltroProvinciaProducto/05/1` | 27 KB | 0,12 s |

Cada estacion trae `IDProvincia`, `IDMunicipio` e `IDCCAA`.

## Decisiones

- **Que provincias pedir:** tabla estatica de las 52 provincias con el recuadro (lat/lon min/max) de
  sus gasolineras, generada hoy desde el listado completo (`scratchpad/bbox.py`). Con la ubicacion y
  el radio se piden las provincias cuyo recuadro intersecta el circulo. Sin geocodificacion inversa
  (red extra y APIs distintas por plataforma) y sin perder estaciones junto a una frontera.
- **`FiltroProvincia` y no `FiltroProvinciaProducto`:** el detalle muestra todos los precios y la media
  provincial; con todos los productos un cambio de combustible no necesita red. 76 KB es asumible.
- **Cuando se descarga toda Espana:** sin ubicacion (permiso denegado/GPS), radio "Todas" o busqueda por
  texto (puede ser otra ciudad). Queda en cache igual que ahora.
- **Cache por provincia** (clave `prov-05`, TTL 30 min) y otra para `todas`. Cambiar el radio reutiliza
  las provincias ya descargadas; las peticiones de varias provincias van en paralelo.
- **Tema:** Sistema / Claro / Oscuro + "Alto contraste" (MaterialKolor `contrastLevel`, y sin
  transparencias glass). Persistido en un fichero de ajustes (kotlinx-io), sin librerias nuevas.
- **Haptica:** `LocalHapticFeedback` comun: `SegmentTick` en selecciones de grupo, `ToggleOn/Off` en
  chips/switch, `SegmentFrequentTick` en los pasos del slider, `Confirm` al terminar de actualizar,
  `Reject` en error.

## Tareas

1. **Datos por provincia** — `domain/util/Provincias.kt` (tabla + `provinciasEnRadio`), DTO con
   `IDProvincia`, `Gasolinera.idProvincia`, API `obtenerProvincia(id)`, repositorio con
   `gasolineras(alcance, forzar)` y cache por clave; codec ProtoBuf v2.
   Tests: `provinciasEnRadio` (Avila 10 km -> solo 05; Madrid centro 50 km incluye 28, 19, 45...).
2. **ViewModel** — `Alcance` derivado de ubicacion + radio + busqueda (`Pendiente` / `Provincias` /
   `Todas`) y `flatMapLatest` a la carga. Test del calculo de alcance.
3. **Ajustes y tema** — `AjustesRepositorio`, `AjustesViewModel`, `TemaGasolineras(modo, contraste)`,
   barras del sistema segun el tema elegido (expect/actual), mapa oscuro segun el tema de la app.
   Hoja "Ajustes" desde la cabecera.
4. **Haptica** — `rememberHaptica()` y uso en chips, toggles, slider, actualizar.
5. **Cards compactas + chips de provincia** — color por provincia en HCT (matiz por id, tono 90/30,
   armonizado), textos en formato titulo ("Avila" en vez de "AVILA"), precio con flecha
   barata/cara (no solo color), descripcion accesible de toda la card.
6. **Legibilidad/accesibilidad** — horario legible ("Abierto 24 h"), unidades leidas por TalkBack,
   alto contraste sin glass.
7. Verificacion: tests, build, emulador claro/oscuro, en el Pixel solo instalar (sin tocar la UI).
