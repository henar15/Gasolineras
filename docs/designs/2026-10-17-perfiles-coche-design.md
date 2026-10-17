# Perfiles de coche y vuelta a las preferencias — Diseño

**Fecha:** 2026-10-17
**Rama:** `monolith-cottontail` (experimental: se acumulan commits y no se mergea hasta la revisión del usuario)
**Plataforma:** KMP (lógica y UI en `commonMain`; el ciclo de vida se observa con lifecycle-runtime-compose, ya presente)

## Problema

- Hoy hay un solo coche, guardado en `Ajustes.vehiculo` (fichero clave=valor de `AjustesRepositorio`).
- El combustible de Explorar no sale del coche: siempre arranca en Gasolina 95 E5. Filtros, orden, radio, texto y zona viven en memoria hasta que Android mata el proceso, a veces horas después. El usuario tiene que "dejar todo como estaba".
- Quien tiene dos coches tiene que reescribir los datos cada vez.

## Objetivo

1. **Perfiles de coche con nombre** (coche + preferencias de búsqueda).
2. **El perfil activo es el punto de partida.** Al volver a la app tras más de 5 minutos en segundo plano, todo vuelve a él.
3. Si cambias algo respecto al perfil, puedes **restaurarlo** o **guardar** los cambios: en el perfil actual, en otro existente o en uno nuevo.

## Modelo

```kotlin
@Serializable
enum class TipoVehiculo { COCHE, MOTO, FURGONETA }

@Serializable
data class PreferenciasBusqueda(
    val combustible: Combustible,          // el combustible de los chips de Explorar
    val orden: Orden = Orden.PRECIO,
    val radioKm: Int? = RADIO_POR_DEFECTO_KM,
    val marcas: Set<String> = emptySet()  // marcas preferidas (filtro); vacío = todas
)

@Serializable
data class PerfilCoche(
    val id: String,                        // aleatorio, estable
    val nombre: String,                    // "Golf", "Furgo del curro"; 1..24 caracteres
    val tipo: TipoVehiculo = TipoVehiculo.COCHE,
    val vehiculo: Vehiculo,                // el modelo actual (depósito, consumo, GLP…)
    val busqueda: PreferenciasBusqueda
)

@Serializable
data class Perfiles(val lista: List<PerfilCoche>, val activoId: String)
```

- `Vehiculo`, `Combustible` y `Orden` pasan a ser `@Serializable`.
- `Vehiculo.combustibleBase` se mantiene para el GLP. El combustible de búsqueda va en `PreferenciasBusqueda`, porque un coche bifuel puede querer ver GLP o gasolina.
- Invariantes:
  - Siempre hay al menos 1 perfil.
  - `activoId` siempre existe en `lista`. Si no, se toma el primero.
  - Los nombres se recortan y no hace falta que sean únicos (se distinguen por el icono y la posición).

## Persistencia

- `PerfilesRepositorio(directorio)` guarda en `perfiles.json`, en el mismo directorio que los ajustes (sobrevive a "borrar caché"), con kotlinx.serialization (ya es dependencia). Expone `val perfiles: StateFlow<Perfiles>`.
- **Migración:** si `perfiles.json` no existe, crea un único perfil "Mi coche" con `Ajustes.vehiculo` y la búsqueda por defecto (combustible = `vehiculo.combustibleBase`). `Ajustes.vehiculo` se deja de escribir, pero se sigue leyendo solo para esta migración.
- Si el JSON está corrupto, se usa un perfil por defecto y el fichero malo se renombra a `perfiles.json.corrupto`. No se pierde en silencio.
- Operaciones:
  - `activar(id)`.
  - `crear(nombre, tipo, vehiculo, busqueda): id`.
  - `actualizar(perfil)`.
  - `borrar(id)`, que falla si es el último. Si se borra el activo, pasa a activo el primero.
  - `reordenar` queda fuera de alcance.
- Escritura atómica con kotlinx-io: `SystemFileSystem.sink("perfiles.json.tmp")` y después `SystemFileSystem.atomicMove(tmp, perfiles.json)`. Hoy `AjustesRepositorio` escribe directamente en el fichero; los perfiles pesan más y no se pueden quedar a medias.

## Comportamiento en Explorar

- **Arranque y cambio de perfil:** `GasolinerasViewModel.aplicarPerfil(perfil)` fija `filtros.combustible`, `orden`, `radioKm`, `marcas` y `vehiculo`, y limpia el texto y la zona.
- **Modificado:** `estaModificado(perfil, filtros)` es true si difieren el combustible, el orden, el radio o las marcas. El texto, la zona, el precio máximo y "solo 24 h" no cuentan: son exploración temporal.
- **Barra de cambios:** aparece bajo los chips cuando hay modificación, como píldora de vidrio:
  "Cambios sin guardar · **Restaurar** · **Guardar**".
  - *Restaurar* aplica de nuevo el perfil activo.
  - *Guardar* abre un menú:
    1. **Actualizar "Golf"** (el activo).
    2. **Actualizar otro perfil…** → lista de los demás.
    3. **Guardar como perfil nuevo…** → diálogo con nombre y tipo. Copia el vehículo del activo con la búsqueda actual, y el nuevo pasa a ser el activo.
- **Vuelta al perfil:** un observador del ciclo de vida de la app guarda la hora en ON_STOP. En ON_START, si han pasado ≥ 5 min (`UMBRAL_VUELTA_PERFIL`), aplica el perfil activo y cierra la ficha, la selección y el panel de búsqueda. El reloj se inyecta para los tests.
- **Medida de la cabecera:** el chip de perfil va dentro de la fila del buscador y no cambia el alto. La barra de cambios queda por debajo de los chips y, como "Buscar en esta zona", no altera `altoCabecera`: es un overlay. Si coinciden las dos, la barra va encima y la pill de zona debajo.

## UI

- **Chip de perfil** a la izquierda del texto del buscador: icono del tipo y nombre corto (elipsis a unos 10 caracteres), más un punto de color primary si está modificado. Al tocarlo se abre `SelectorPerfilSheet` (ModalBottomSheet) con:
  - La lista de perfiles: icono, nombre y "Diésel A · 50 L · 6,0 L/100", con radio en el activo y un botón de editar en cada uno.
  - "Añadir coche" al final.
  - Al elegir un perfil, se activa y se aplica.
- **Formulario de perfil** (`EditorPerfil`): nombre, tipo (3 chips con morph, reutilizando `ChipCombustible`), combustible, depósito, consumo, bloque GLP (el que hoy está en Ajustes, movido aquí), orden y radio por defecto, y botón "Borrar perfil" (desactivado si es el último).
- **Mi coche:** cabecera con el perfil activo (como hoy, con su nombre) y la sección "Mis coches" con la lista. Al tocar uno, se edita. El botón de editar abre el formulario.
- **Ajustes:** pierde la sección "Tu coche" (pasa a Mi coche) y conserva tema, alto contraste, privacidad y créditos.

## Movimiento y háptica (compose-ui-feel)

| Elemento | Movimiento | Háptica |
|---|---|---|
| Nombre del chip al cambiar de perfil | `AnimatedContent`: deslizamiento vertical corto + fade (spatial expressive fast) | `seleccion()` al elegir |
| Punto de "modificado" | `scaleIn(0.6)` + fade (effects) | — |
| Barra de cambios | Entra desde arriba (spring expressive) y sale por el mismo lado, más corta | — |
| Restaurar | Los chips vuelven con su morph | `alternar(false)` |
| Guardar | La barra se compacta en un check y sale | `confirmar()` |

Todo es interrumpible. Con "Quitar animaciones", el estado final se sigue viendo: punto, barra y nombre.

## Accesibilidad

- Chip: `contentDescription` "Perfil: Golf, con cambios sin guardar" y rol Button.
- La barra es una live region educada que anuncia "Cambios sin guardar".
- Las filas del selector tienen `selectable(role = RadioButton)`.

## Tests (commonTest)

- `PerfilesRepositorioTest`:
  - Migración desde `Ajustes.vehiculo`.
  - Crear, actualizar y activar.
  - No se puede borrar el último.
  - Borrar el activo pasa el activo al primero.
  - JSON corrupto: perfil por defecto y fichero renombrado.
  - Persiste y se relee.
- `PerfilTest`:
  - `estaModificado` (cada campo que cuenta y los que no).
  - `aplicarPerfil` deja los filtros iguales al perfil.
- `VueltaPerfilTest`: < 5 min no aplica; ≥ 5 min aplica (reloj falso).

## Fuera de alcance

- Sincronizar en la nube o compartir perfiles.
- Reordenar perfiles.
- Iconos por modelo de coche.
- Repostajes por perfil: hoy son globales. Asociarlos al perfil activo sería el siguiente paso natural, pero no entra aquí.

## Pendiente anotado por el usuario

- Revisar el criterio de orden "Barata / Cercana / Equilibrada", en un grill aparte después de los perfiles.

## Verificación (emulador Pixel_9a API 36, 2026-10-17)

| # | Comprobación | Resultado |
|---|---|---|
| 1 | Instalar encima de la versión anterior | OK: chip "Mi coche" con el coche que ya había |
| 2 | Cambiar el combustible o el orden | OK: punto en el chip y la barra "Cambios sin guardar" |
| 3 | Restaurar | OK |
| 4 | Guardar como nuevo "Furgo" (furgoneta) | OK: chip "Furgo", se conserva lo explorado y la barra sale |
| 5 | Cambiar de perfil en el selector | OK: el nombre se anima y la búsqueda se limpia aunque las preferencias coincidan |
| 6 | Orden "Cercana", app 5,5 min en segundo plano y volver | OK: vuelve a "Barata" y sin barra |
| 8 | Editor: renombrar, cambiar depósito, crear, borrar (no el último), descartar con atrás | OK |
| 9 | Ajustes sin "Tu coche" | OK |
| — | GLP → "Configurar coche con GLP" | OK: abre el editor con bifuel ya marcado; descartar no guarda nada |
| — | Doble toque en Guardar o Borrar | OK: una sola acción |
| 7, 10 | Volver tras 1 min; escala de animación 0 | No verificado en esta pasada |

Arreglado tras la revisión final:
- Escritura compatible con Android 7.0/7.1: `atomicMove` de kotlinx-io requiere API 26, así que en Android se usa `File.renameTo`.
- Un cambio de perfil siempre se aplica; solo guardar conserva lo explorado.
- Doble toque.
- JSON robusto (perfil a perfil, valores por defecto escritos, fichero corrupto con marca de tiempo).
- Accesibilidad de la barra y de los chips.

Desviaciones aceptadas respecto al diseño:
- En Mi coche, tocar una fila activa el perfil y el lápiz lo edita.
- `Ajustes.vehiculo` se sigue escribiendo como respaldo de la migración.

Pendiente:
- Probarlo en un dispositivo real con API 24-25.
- Compilar iOS.
- Revisar "Barata / Cercana / Equilibrada" (petición del usuario).
