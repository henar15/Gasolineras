---
paths:
  - "shared/src/**/ui/**"
  - "shared/src/**/core/theme/**"
  - "shared/src/**/core/navigation/**"
  - "shared/src/**/core/platform/**"
  - "shared/src/**/composeResources/**"
  - "shared/src/**/App.kt"
  - "androidApp/**"
  - "iosApp/**"
---

# UI, diseño e i18n (AGENTS.md §6)

- **Navegación**: Navigation 3 con rutas `@Serializable : NavKey`; un ViewModel por entrada (con los *decorators* de entrada). Las escenas adaptativas sustituyen al panel dividido hecho a mano. En web, Escape y el «atrás» del navegador pasan por el despachador de `navigationevent`: el `actual` web de `HandleBack` usa `NavigationBackHandler`, y `BrowserBackBridge` (`wasmJsMain/…/core/navigation/`) mantiene una sola entrada centinela, marcada en `history.state`, mientras haya algún manejador activo (lógica pura `reduceSentinel` en `commonMain`, probada en `commonTest`); sin URLs profundas; «adelante» no reabre nada.
- **Componentes en tres niveles**: `core/theme/components` (design system: primitivas visuales sin dominio, tema, hápticos), `core/ui/components` (componentes compartidos con significado de dominio, usados por **2 o más** funcionalidades) y `features/<f>/ui/components` (locales). Un componente sube de nivel cuando lo usa una segunda funcionalidad. Los modelos de dominio que comparten varias funcionalidades (estación, combustible, coche…) viven en `core/domain`, para que `core/ui/components` no dependa de ninguna funcionalidad concreta. Los componentes son **sin estado** y reciben solo datos y callbacks, **nunca un ViewModel ni un repositorio**. `@Preview` en los públicos cuando sea posible. Tope orientativo: ~300 líneas por fichero y ~100 por composable.
- **Tema y movimiento**: `MaterialTheme.colorScheme`, `typography` y `shapes`; movimiento con `MaterialTheme.motionScheme` (nunca `spring(...)` suelto); sin `fontWeight` ni `.sp` a mano. Criterio de animación y hápticos: skill `compose-ui-feel`.
- **Accesibilidad**: objetivos táctiles de al menos 48 dp, `contentDescription` en todo icono con significado, filas conmutables con `toggleable(role = Role.Switch)`.
- **Textos**: nunca texto visible en línea; siempre `stringResource(Res.string.xxx)` desde `composeResources/values/strings.xml` (español por defecto; fuera de un `@Composable`, `getString(...)` en una función `suspend`). `ArchitectureTest` falla si aparece un literal que parezca texto en `ui/`, `core/theme` o `core/platform` (excepciones exactas en `KNOWN_LITERALS`). **Excepción documentada**: las ayudas de presentación en español de `core/utils/Formats.kt` (separador decimal, horarios, «Abierta · cierra a las…», resumen de resultados) y las etiquetas de los enumerados de dominio (`FuelType.label`, `SortOrder.label`) siguen en código hasta que se decida el inglés (`values-en`).
- **Mapa**: contrato estable `StationsMap` / `SingleStationMap` (estado y eventos) en `core/platform/Platform.kt`. Hoy: osmdroid en Android y MapKit básico en iOS detrás del contrato. La migración a un mapa multiplataforma se decide en una fase aparte, con spike. En web no hay mapa: `PlatformFeatures.stationMaps = false` en su `platformModule`, leído en `AppNavigation`, y Explorar, la ficha y la ruta reciben `showMap = false` (la lista ocupa el sitio del mapa).
- **Anuncios**: `AdsController` (`core/platform`, `commonMain`), enlazado en Koin, expone `state` (`ready` = `canRequestAds` y SDK iniciado; `privacyOptionsRequired`) y `start()` idempotente, que se llama desde `MainActivity.onCreate`. El puerto `AdsSdk` es por plataforma: Android `AndroidAdsSdk` (UMP y MobileAds, con `AdsActivityTracker`); iOS y web, `DisabledAdsController`. Las vistas `BannerAd` y `NativeAdSlot` son `expect` (como el mapa) y solo se pintan si `ready`. `adsAvailable()` y `rememberAdsPrivacy()` son funciones comunes. La configuración (`AdsConfig`) llega por metadatos del manifiesto desde `manifestPlaceholders`; las herramientas de prueba de consentimiento (`testDevice`, `forceEea` en `admob.properties`) solo existen en debug. El release falla (`checkReleaseAdmob`) sin `appId`, `banner` y `nativo` en `admob.properties` y rechaza los IDs de prueba de Google. Nunca IDs reales en git.
- **Estados**: `isLoading` en el estado de UI; una lista vacía siempre muestra un estado vacío.
- **Pantallas anchas**: la app tiene modo de dos paneles (tableta, plegable, horizontal). Las decisiones por tamaño de ventana viven **solo en la capa de navegación/escenas**, nunca dentro de componentes; sin truncar texto fijo ni bloquear la orientación.
