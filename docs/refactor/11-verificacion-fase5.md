# Verificación de la Fase 5 — Inglés y nueva estructura (2026-10-19)

> Rama `refactor/arquitectura-kmp`. Objetivo: todo el código en inglés y repartido en `core/` y `features/<f>/{data,domain,ui}`, sin cambiar el comportamiento.

## Qué se ha hecho (un commit por tanda)

| Tanda | Detalle |
|---|---|
| Identificadores y nombres de tests | Renombrado con un **lexer de Kotlin** que solo toca código (no comentarios, ni textos de usuario, ni rutas de paquete): ~12.600 usos de ~1.530 nombres. Los tests pasan a `given … when … then …` (sin comas ni puntos: Kotlin/Native no los admite en nombres) |
| Código de migración fuera | Migración del coche de Ajustes a perfiles, v1→v2 del orden, clave `gasolinaBifuel`, alias `EQUILIBRADA`; se quitan sus 5 tests (de 139 a 134) |
| Ficheros divididos | `Refuel`/`Favorite`, `PersistentList`/`RefuelsRepository`/`FavoritesRepository`, `SortOrder`+`Filters` frente al estado de Explorar, `GeoCoordinate` junto a `Geo` |
| Estructura | 113 ficheros movidos a `core/{data,domain,network,platform,settings,theme,ui,utils}` y `features/{explore,favorites,garage,lpg,route,settings,stationdetail}`; paquetes e imports reescritos por script |
| Comentarios | 765 bloques traducidos con una tabla y aplicados por script; el código sin comentarios es idéntico antes y después (comprobado automáticamente) |
| Android y ficheros persistidos | Acciones de intent (`CHEAPEST`, `FAVORITES`), recursos, `shortcuts.xml`, widget, nombres de los ficheros guardados y claves de ajustes |
| detekt | Activo: `config/detekt/detekt.yml` + línea base de 298 hallazgos; falla solo con hallazgos nuevos (comprobado con una línea larga) y se ejecuta en `ci.yml` |
| `ArchitectureTest` | Reescrito: dominio puro, datos sin UI, UI sin almacenamiento/red, funcionalidades aisladas entre sí, `core` sin funcionalidades y `commonMain` sin APIs de plataforma |

Los textos de interfaz y las claves de Compose Resources (`logo_*`) no se tocan: pasan a recursos en las Fases 7–8.

## Puertas

| Puerta | Resultado |
|---|---|
| `./gradlew :shared:testAndroidHostTest` | **134 tests, 0 fallos** |
| `:androidApp:assembleDebug` | OK |
| `:shared:compileKotlinIosSimulatorArm64`, `compileKotlinIosArm64`, `compileIosMainKotlinMetadata`, `compileTestKotlinIosSimulatorArm64` | OK |
| `:shared:detekt` | OK (con la línea base) |
| Prueba de humo en el emulador (Pixel 9a) | La lista carga con ubicación, aparece el formulario de consentimiento de AdMob, y las acciones `CHEAPEST` y `FAVORITES` renombradas abren Explorar y «Favoritas y alertas» |

## Excepciones conocidas del `ArchitectureTest` (22, solo pueden encoger)

- **`core` → funcionalidades (3):** `RoutesApi` usa `decodePolyline` (ruta); `AlertsWorker` usa `FavoritesRepository` y `Favorite`. Se resuelven al partir `RoutesApi` y con Koin (Fase 6).
- **Funcionalidad → funcionalidad (18):** `explore` usa `favorites`, `settings` y `stationdetail`; `garage` y `route` usan componentes de `explore` y `settings` (`FuelRow`, `SwitchRow`, `RADII_KM`); `lpg`, `route` y `stationdetail` usan `LocationState`, `StationItem`, `ExploreUiState`, `ProvincialAverage` o el ViewModel de `explore`. Se resuelven subiendo los componentes a `core/ui/components` y los modelos comunes a `core/domain` en las Fases 7–8.
- **Datos → plataforma (1):** `ProfilesRepository` usa `moveReplacing`; desaparece con Room (Fase 9).

## Decisiones tomadas durante la fase (a confirmar con el usuario)

1. Se añade **`core/data`** (repositorio de estaciones, caché y lista persistente) y **`core/ui`** (componentes con significado de dominio compartidos): no estaban en la lista inicial de `AGENTS.md`, que se ha actualizado.
2. `RoutesApi` (OSRM + Photon) vive en `core/network` porque Explorar y Ruta usan la búsqueda de lugares; se partirá en la Fase 6.
3. `ProfileChangesBar` y `ProfileSelectorSheet` pasan a `core/ui/components` (los usa Explorar) y los modelos de perfil a `core/domain`.
4. Mapa de nombres de dominio aplicado: `Gasolinera→Station`, `Combustible→FuelType`, `PerfilCoche→VehicleProfile`, `Repostaje→Refuel`, `Favorita→Favorite`, `Vehiculo→Vehicle`, `Orden→SortOrder`, `Filtros→Filters`, `GasolinerasViewModel→ExploreViewModel`, GLP→LPG.

## Límites y pendientes

- Algunos nombres automáticos son mejorables (`strokeData`, `toneValue`, `transitionValue`, `scheduleWork`…): se repasan al tocar cada funcionalidad (Fases 7–8).
- No se ha comprobado visualmente el widget en la pantalla de inicio ni el banner de anuncios; `ios.yml` y el proyecto Xcode siguen sin ejecutarse (necesitan el CI de macOS).
- Los ficheros guardados en el móvil cambian de nombre y de claves: hay que reinstalar la app (sin usuarios no hay migración).
- Git avisa de «LF will be replaced by CRLF»: los scripts escriben LF; no afecta al contenido.
