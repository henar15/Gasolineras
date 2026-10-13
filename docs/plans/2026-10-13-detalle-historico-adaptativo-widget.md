# Detalle rediseñado, histórico, depósito configurable, dos paneles, widget y pull-to-refresh — Plan

> **For agentic workers:** Use `mobiai-mobile-executing-plans` to implement this plan task-by-task.

**Goal:** Resolver los problemas de la crítica de la pantalla de detalle y añadir: gráfica de evolución
de precio (4), depósito/consumo configurables (5), lista+detalle en dos paneles en pantallas anchas (6),
widget + acceso directo (7) y deslizar para actualizar (8).

**Platform:** KMP (Android + iOS), Compose Multiplatform. Widget y acceso directo: solo Android.

---

## Evidencia

- Histórico: `EstacionesTerrestresHist/FiltroMunicipioProducto/{dd-MM-yyyy}/{IDMunicipio}/{IDProducto}`
  ~7 KB / 0,25 s por fecha (Ávila, municipio 395). `IDMunicipio` es el ID interno del Ministerio (no INE).
  Precio en `PrecioProducto`. Llega al menos a 6 meses atrás.
- Horarios: 11.513 estaciones, el 99,8 % encaja en `D[-D]: hh:mm-hh:mm [y hh:mm-hh:mm]` separado por `;`
  o `24H`; con horas de 1 dígito y espacios alrededor del guion, prácticamente el 100 %.
- `Margen`: D 53 %, I 24 %, N 23 % (lado de la carretera). `Tipo Venta`: todas P (público).

## Decisiones

- **Abierta ahora:** parser común con kotlinx-datetime (día de la semana + hora local). Si no se
  entiende el horario, no se muestra estado (mejor nada que un dato falso).
- **Comparación con las de alrededor:** se calcula sobre los resultados actuales de la lista (mismo
  combustible, radio y filtros): puesto ("3ª más barata de 19") y diferencia con la más barata, con
  enlace a su ficha.
- **Histórico:** 30 días, un punto cada 3 días (11 peticiones pequeñas en paralelo, máx. 4 a la vez),
  más el precio de hoy. Las fechas pasadas no cambian: caché en memoria por (municipio, producto, fecha).
  Gráfica de línea en Canvas propio (sin librería), con tooltip al tocar y resumen textual para TalkBack.
- **Depósito y consumo:** en Ajustes (litros 20–90, consumo 3–12 L/100 km); afectan al ahorro del
  detalle y al orden "Equilibrada". Se guardan en el mismo fichero de ajustes.
- **Dos paneles:** con ancho >= 840 dp (o >= 600 dp en horizontal), lista a la izquierda y detalle a la
  derecha, con `BoxWithConstraints`; sin librería adaptive (su API para CMP aún cambia mucho).
  En móvil, la navegación sigue igual.
- **Widget (Glance):** muestra la más barata de la última lista calculada (combustible, nombre, precio,
  distancia). La app lo actualiza al recalcular resultados; tocarlo abre la app. Sin trabajo en segundo
  plano ni permiso de ubicación en background (la app ya tiene los datos).
- **Acceso directo** estático "Más barata cerca" (mantener pulsado el icono): abre la app ordenada por precio.
- **Pull-to-refresh:** `PullToRefreshBox` de M3 con el indicador Expressive.

## Tareas

1. Dominio: `idMunicipio` y `margen` en DTO/modelo/codec (v3); `Combustible.idProducto`;
   `Horario.kt` (parser + `estadoApertura`), tests.
2. Detalle: orden nuevo (nombre + estado + distancia -> comparación con alrededor -> precios pulsables ->
   info), barra inferior fija (Cómo llegar + Compartir), quitar duplicado CP/provincia, posición del usuario
   en el mapa, descripción accesible del mapa, chip de margen.
3. Histórico: API + repositorio + `GraficaPrecio` (skill dataviz), estados de carga/error.
4. Ajustes: depósito y consumo; uso en ahorro y en orden Equilibrada.
5. Dos paneles en `App.kt`.
6. Pull-to-refresh en la lista.
7. Widget Glance + acceso directo.
8. Verificación: tests, build, Pixel 9 Pro (vertical y horizontal), emulador tablet para dos paneles.

---

## Ejecucion (2026-10-13)

Hecho y probado en Pixel 9 Pro (vertical) y emulador Pixel 9a (horizontal = dos paneles, widget):
- Detalle reordenado, chip "Abierta · cierra a las 22:00", margen, comparacion con la zona ("2ª mas barata
  de 19", enlace a la mas barata con ahorro en el deposito), grafica de 30 dias, tabla pulsable con
  flechas frente a la media, barra fija Como llegar / Compartir, tu posicion en el mapa.
- Encontrado al probar: el mapa nativo pintaba fuera de su panel en modo dos paneles (`clipToBounds`),
  y en horizontal ocupaba casi toda la altura (ahora 40 % del alto, 160-300 dp). La grafica se tragaba
  el scroll vertical (ahora solo arrastre horizontal).
- Widget 3x1 con los colores del sistema (GlanceTheme) y acceso directo "Mas barata" registrados.
- Pendiente menor: imagen de vista previa del widget en el selector (ahora sale el icono de la app).
