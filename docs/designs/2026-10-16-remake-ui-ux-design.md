# Remake UI/UX GasolinerasKMP — Especificación de Diseño

**Fecha:** 2026-10-16  
**Plataformas:** Android & iOS (Kotlin Multiplatform / Compose Multiplatform 1.12.1)  
**Referencias:** Material 3 Expressive, directrices `compose-ui-feel` (M3 Expressive + Emil Kowalski)  
**Estado:** Aprobado para Planificación  

---

## 1. Resumen Ejecutivo y Objetivos

El objetivo de este rediseño es transformar la experiencia de usuario de GasolinerasKMP en una aplicación de movilidad fluida, moderna y accesible. Se resuelven las limitaciones de la arquitectura actual (herramientas enterradas en un menú contextual `⋮`, alternancia rígida entre lista y mapa, falta de contexto visual en las tarjetas de precios y alta de repostajes poco adaptada al uso real en surtidor).

### Principios Rectores (`compose-ui-feel`)
1. **Material da los números; Emil da las decisiones:** El esquema `MotionScheme.standard()` rige el 90% de las transiciones cotidianas (aperturas de tarjetas, navegación, toggles) con especificaciones espaciales rápidas (`fastSpatialSpec`, ~140 ms, sin rebote/overshoot). El esquema `expressive()` se reserva exclusivamente para estados vacíos iniciales y confirmaciones de éxito aisladas.
2. **Ergonomía con una mano:** Los controles más frecuentes (cambio lista/mapa, navegación entre pestañas, filtros rápidos) se anclan en el tercio inferior de la pantalla.
3. **Cero cálculos redundantes en UI:** Las métricas comparativas (ahorro respecto a la media provincial) y los precios de referencia se calculan una sola vez en el ViewModel y viajan precalculados en el `UiState`.
4. **Diseño honesto ante datos parciales:** Se eliminan los ceros falsos en consumos y medias cuando el usuario aún no dispone de suficientes repostajes con odómetro.

---

## 2. Arquitectura de Navegación y Shell Global

### 2.1 Barra de Navegación Inferior (4 Destinos)
Se adopta un `Scaffold` con una barra de navegación inferior translúcida con acabado cristal (`SuperficieGlass` con `hazeBlur`), que degrada a un contenedor opaco de alto contraste (`surfaceContainerHigh`) si `LocalAltoContraste` está activo.

```
+-------------------------------------------------------------+
| [Explorar]         [Ruta]         [Mi Coche]    [Favoritas] |
| (Iconos.Surtidor) (Iconos.Ruta)   (Iconos.Car)  (Icons.Fav) |
+-------------------------------------------------------------+
```

- **Explorar:** Feed principal de gasolineras, búsqueda, filtros de combustible y mapa interactivo conmutado mediante píldora flotante.
- **Ruta:** Planificador de gasolineras en trayectos entre dos puntos con control discreto de desvío y cálculo de tramos sin repostar.
- **Mi Coche:** Centro de mando del vehículo: ficha técnica rápida, autonomía estimada fija, resumen de gasto mensual y accesos al registro de repostajes y simulación GLP.
- **Favoritas:** Listado de estaciones monitorizadas con sus precios actualizados de hoy y umbrales de alerta de bajada.

### 2.2 Gestión de Estado de Navegación
Para evitar la pérdida de posición de scroll, filtros o paginación en Explorar al cambiar de pestaña, la navegación entre los 4 destinos se efectúa con:
```kotlin
navController.navigate(ruta) {
    popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
    }
    launchSingleTop = true
    restoreState = true
}
```

### 2.3 Adaptabilidad a Pantallas Anchas (Tablets y Plegables)
A partir de 840 dp de ancho (o 600 dp en horizontal):
- La `NavigationBar` inferior se convierte automáticamente en un `NavigationRail` vertical en el margen izquierdo.
- Se preserva el layout adaptativo de dos paneles (`DosPaneles`): lista a la izquierda y ficha de detalle permanente a la derecha.

### 2.4 Ajustes de la App
El acceso a los ajustes globales (tema claro/oscuro/sistema, interruptor de alto contraste y privacidad de anuncios) se reubica de forma fija en un botón de engranaje (⚙️) integrado en el extremo derecho del buscador superior de la pestaña *Explorar*.

---

## 3. Pestaña 1: "Explorar", Tarjeta Expresiva y Mapa

### 3.1 Cabecera Glass y Filtros
- **Superficie:** `SuperficieGlass` a sangre que cubre la barra de estado del sistema (`statusBarsPadding`).
- **Buscador:** `TextField` con forma redondeada (`CircleShape` o esquinas de 28 dp), icono de búsqueda inicial, botón de limpiar texto (`Clear`) y botón de acceso a `AjustesSheet` (⚙️).
- **Selector de Combustibles:** Fila con desplazamiento horizontal que contiene `FilterChips` para `Gasolina 95`, `Diésel`, `GLP` y un chip desplegable `Otros` (`Gasolina 98`, `Diésel Premium`, `GNC`, etc.).
- **Línea de Contexto:** Indicador de estado de ubicación (`Cerca de ti · 20 km` o `Toda España`), número total de resultados cargados y fecha de última actualización del Ministerio.

### 3.2 Tarjeta Expresiva de Gasolinera (`GasolineraCard`)
La tarjeta se rediseña para permitir una decisión inmediata (menos de 2 segundos) sin obligar al usuario a abrir la ficha de detalle:

1. **Avatar tonal de marca:** Monograma de dos letras (`PL` para Plenoil, `RP` para Repsol, `CE` para Cepsa/Moeve, `BA` para Ballenoil, `BP` para BP, etc.) sobre contenedor con tinte representativo de marca armonizado hacia el color primario de la app.
2. **Nombre y Ubicación:** Rótulo en negrita (`titleSmall`), seguido de la dirección y distancia formateada (`Av. del Sur 12 · 0.8 km`).
3. **Apertura viva en tiempo real:** Punto de color semántico (verde: abierta / 24h; ámbar: cierra en menos de 60 min; rojo: cerrada) acompañado de texto legible derivado de `Horario.kt` (`"Abierta · 24h"` o `"Cierra a las 22:00"`). El reloj de referencia se sincroniza a nivel de pantalla con un único tick por minuto.
4. **Micro-badge de ahorro relativo:** Si el precio de la estación es inferior a la media de su provincia en más de 0.01 €/L, se muestra una etiqueta suave: `"-0.08 €/L vs media prov."`. El mapa `idProvincia -> MediaProvincial` se genera una sola vez en el ViewModel al recibir los datos.
5. **Píldora de Precio:** Contenedor a la derecha (`PildoraPrecio`) con tipografía grande y colores semánticos (`NivelPrecio`: verde para barato, neutro para medio, rojo para caro).
6. **Accesibilidad (TalkBack):** Semántica unificada en una sola frase cohesiva: *"Plenoil, 1 euro con 38 céntimos, barata, a 800 metros, abierta 24 horas"*.

### 3.3 Píldora Flotante Inferior de Alternancia Lista / Mapa
- **Componente:** Cápsula flotante `Surface` centrada horizontalmente a 16 dp sobre la barra de navegación: *"Ver Mapa 🗺️"* o *"Ver Lista 📋"*.
- **Comportamiento con el scroll (`nestedScroll`):**
  - Al hacer scroll descendente, la píldora se retrae suavemente hacia abajo mediante `Modifier.offset` con `fastSpatialSpec()` para dejar leer las últimas tarjetas sin obstáculos.
  - Al hacer scroll ascendente (intención de parada o exploración), reaparece al instante.
- **Acceso rápido:** Permite alternar entre mapa y lista con el pulgar sin tocar la parte superior de la pantalla.

### 3.4 Vista de Mapa Integrada
- El mapa ocupa el espacio entre la cabecera glass superior y la barra de navegación inferior.
- Al pulsar un pin (`PuntoMapa`), emerge en la parte inferior la tarjeta `GasolineraCard` flotante correspondiente a esa estación.
- El botón de atrás del sistema o una pulsación fuera del pin deselecciona la tarjeta; pulsar el botón de lista regresa a la lista conservando el scroll previo.

---

## 4. Pestaña 2: "Ruta" (Itinerarios y Corredores)

### 4.1 Entradas de Itinerario
- Campos de texto de *Origen* y *Destino* con autocompletado y atajo rápido *"Mi ubicación actual"*.
- Selector de combustible activo para calcular precios a lo largo del trayecto.

### 4.2 Control de Desvío Discreto
- Se mantienen los cuatro valores discretos de desvío máximo contrastados en la app actual: `1 km`, `2 km`, `5 km`, `10 km`, dispuestos en una fila de `FilterChips`.

### 4.3 Visualización de Resultados en Ruta
- Lista ordenada por el punto kilométrico del viaje (`kmEnRuta`), identificando los tramos largos sin estaciones intermedias (`tramosSinEstacion`).
- Cada elemento muestra la tarjeta adaptada con su identificador de kilómetro del trayecto como dato posicional primario y un sub-badge con los kilómetros de desvío respecto a la autovía (`"+1.2 km de desvío"`).

---

## 5. Pestaña 3: "Mi Coche" y Registro Ergonómico de Repostajes

### 5.1 Dashboard del Vehículo
1. **Tarjeta Héroe del Vehículo:**
   - Muestra motorización (`Gasolina 95`, `Diésel`, `Bifuel GLP`), capacidad del depósito (`50 L`) y consumo medio configurado (`6.5 L/100 km`).
   - **Autonomía estimada determinista:** Calculada como $\text{Autonomía} = \frac{\text{litrosDepósito} \times 100}{\text{consumoL100}}$ (ej. *"~769 km de autonomía estimada con depósito lleno"*).
   - Botón directo de edición (icono de lápiz) para modificar los parámetros del vehículo sin entrar a los ajustes generales.
2. **Tarjeta de Acceso 1: Mis Repostajes:**
   - Muestra el gasto total acumulado en el mes corriente (ej. *"145.20 € · 3 repostajes en octubre"*) y coste por 100 km.
   - **Gestión de estado vacío/parcial:** Si no hay repostajes o falta el segundo llenado con cuentakilómetros para calcular consumo real, muestra un contenedor suave con CTA: *"Registra 2 repostajes llenos con km para calcular tu consumo real L/100 y coste/km"*, eliminando ceros vacíos.
   - Al pulsar la tarjeta, se accede al historial completo con desglose mensual y opción de eliminar registros.
3. **Tarjeta de Acceso 2: Calculadora de Ahorro GLP:**
   - Simulación del ahorro económico anual potencial según los kilómetros anuales y consumo del vehículo. Al pulsar, abre la pantalla interactiva `GlpScreen`.

### 5.2 Modal de Alta de Repostaje (`NuevoRepostajeSheet`)
Resuelve el caso de uso real donde el usuario paga un importe redondo en caja o surtidor (ej. "50 €"):

- **Detección de Gasolinera:** La pantalla propone automáticamente la estación más cercana (tomada de la lista ya resuelta en memoria por `GasolinerasViewModel`), permitiendo cambiarla con un botón *"Cambiar gasolinera"*.
- **Precarga de Precio/L:** Al vincular la gasolinera y el combustible, se autocompleta el precio real por litro del día (`Precio €/L`).
- **Chips Rápidos de Importe:** Botones de toque rápido: `[ 20 € ]`, `[ 30 € ]`, `[ 50 € ]`, `[ 70 € ]`.
- **Cálculo Bi-direccional:**
  - Al introducir un importe en €, se deduce automáticamente el volumen:
    $$\text{Litros} = \frac{\text{Importe (€)}}{\text{Precio/L (€/L)}}$$
  - El campo **Litros permanece totalmente editable** para ajustar los decimales exactos que marque el surtidor o el ticket de compra.
  - Si el usuario prefiere teclear litros y precio, el importe se calcula automáticamente.
- **Switch independiente "Depósito lleno":** Interruptor desacoplado de los botones de importe para no falsear el cálculo estricto de consumo real entre llenados.
- **Cuentakilómetros:** Campo opcional para los km actuales del odómetro, mostrando debajo como referencia el último valor registrado para prevenir errores de tecleo (*"Último: 124.500 km"*).
- **Confirmación:** Al guardar, se emite `HapticFeedbackType.Confirm` y el dashboard se actualiza instantáneamente.

---

## 6. Pestaña 4: "Favoritas y Alertas"

- Lista de gasolineras guardadas con la nueva `GasolineraCard`, filtradas para el combustible habitual del vehículo.
- **Badge de alerta activa:** Indicador visible cuando existe un umbral configurado (*"Aviso si baja de 1.350 €"*).
- **Ajuste de alerta:** Diálogo modal rápido con campo de texto numérico para escribir el precio objetivo exacto (ej. 1.349 €), con feedback háptico `Confirm` al guardar.
- Eliminación rápida con icono de papelera.

---

## 7. Pantalla de Detalle (`DetalleScreen`) con Container Transform

### 7.1 Transición Espacial Continua (D2a)
- Al pulsar una gasolinera en *Explorar*, *Ruta* o *Favoritas*:
  - La tarjeta de origen se expande espacialmente hacia la pantalla de detalle mediante `SharedTransitionLayout` + `Modifier.sharedBounds()`.
  - **Especificación de movimiento:** `MotionScheme.standard().fastSpatialSpec()` (~140 ms, sin rebote/overshoot), cumpliendo estrictamente con la regla de Emil Kowalski para transiciones de uso frecuente (decenas de veces al día).
  - La píldora de precio y el rótulo mutan suavemente hacia la cabecera superior del detalle.
  - Los detalles secundarios (mapa de situación, tabla de todos los combustibles disponibles con semáforo barato/caro, gráfica histórica de 30 días, mejor día para repostar y horario) entran con desvanecimiento decelerado (`fadeIn()` + slide sutil).
- **Gesto de atrás predictivo:** En Android 14+ (y gesto de retroceso en iOS), el detalle se contrae fluidamente de vuelta al marco exacto de la tarjeta de la lista.

### 7.2 Acciones de la Ficha
- Botón principal de acción: Lanzar navegador externo (Google Maps, Apple Maps o Waze según plataforma).
- Botón de compartir información de la estación (`rememberCompartir()`).
- Botón toggle para añadir o quitar de favoritas con animación de icono y confirmación háptica.

---

## 8. Criterio de Movimiento, Hápticos y Accesibilidad

### 8.1 Tabla de Decisiones de Movimiento (`compose-ui-feel`)

| Elemento / Acción | Frecuencia | Motion Spec | Justificación |
|---|---|---|---|
| Apertura de Ficha Detalle | Decenas/día | `standard().fastSpatialSpec()` (~140 ms) | Frecuente: continuidad espacial sin demora ni rebote |
| Alternancia Lista / Mapa | Decenas/día | `standard().fastSpatialSpec()` | Píldora inferior al alcance del pulgar |
| Scroll y ocultación de píldora | Cientos/día | `standard().fastSpatialSpec()` | Reacción inmediata al dedo |
| Cambio de pestaña en BottomBar | Cientos/día | Crossfade suave (`fadeIn() + fadeOut()`, ~100 ms) | Cero distracción en navegación base |
| Guardar repostaje / Añadir favorita | Ocasional | `standard().defaultEffectsSpec()` + `Confirm` | Acción ocasional: estándar sin rebote, háptico Confirm causal |

### 8.2 Hápticos por Capas
- **Sin háptico:** En el tap ordinario de tarjetas, durante el scroll o en recomposiciones de listas.
- **`HapticFeedbackType.Confirm`:** Al guardar un repostaje nuevo o activar una favorita.
- **`HapticFeedbackType.Reject`:** Ante errores de validación de importes numéricos.

### 8.3 Accesibilidad y Contraste
- **Cumplimiento WCAG AA:** Todas las paletas tonales de precio (verde/rojo) y etiquetas provinciales se generan mediante `MaterialKolor` en espacio HCT con ratios de contraste aptos para lectura bajo luz solar directa.
- **Modo Alto Contraste:** Si `LocalAltoContraste` está activo, se anulan los efectos de desenfoque de Haze y se utilizan fondos completamente opacos (`surfaceContainerHigh`) con bordes marcados.
- **Iconos vectoriales locales:** Se añade el vector de coche (`DirectionsCar`) directamente a `Iconos.kt` para evitar dependencias pesadas de `material-icons-extended`.

---

## 9. Criterios de Verificación y Pruebas

1. **Prueba de peor caso tipográfico:** Comprobar rótulos de estaciones con nombres largos (ej. *"Estación de Servicio Cooperativa Agrícola San Isidro Labrador"*), textos traducidos y escalado de fuentes del sistema al 200%.
2. **Prueba de persistencia de navegación:** Cambiar de pestaña desde una lista con scroll intermedio en *Explorar* y verificar que al volver se conservan el scroll exacto, la paginación y los filtros de combustible.
3. **Prueba de fórmula de repostaje:** Verificar que al teclear 50 € con un precio de 1.389 €/L, el campo de litros calcule 36.00 L, y que al corregir manualmente los litros a 36.50 L el importe y el precio respeten los valores introducidos.
4. **Prueba de degradación de movimiento:** Ejecutar con animación deshabilitada en opciones de desarrollador de Android y verificar que `sharedBounds` degrada limpiamente a corte directo sin parpadeos ni demoras.
