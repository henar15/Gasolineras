# Revisión de la publicidad (AdMob): estado, valoración y propuesta

Fecha de la investigación y de acceso a todas las fuentes: 2026-10-22. Rama: `docs/revision-anuncios`. Plan: `docs/plans/2026-10-23-anuncios-revision.md`. Traspaso: `docs/handoff/2026-10-23-anuncios-revision.md`.

**Alcance**: análisis y planificación. No se ha escrito código de producción, ni tocado dependencias, UI ni `gradle/libs.versions.toml`. No se ha ejecutado la app ni se ha entrado en las consolas de AdMob o Play, así que todo lo que dependa de ellas está marcado como pendiente de comprobar.

**Marcas de evidencia** (las mismas que usa `docs/designs/2026-10-22-glp-evaluacion.md`):

| Marca | Significa |
|---|---|
| **[VERIFICADA]** | leída en una fuente oficial (Google, Android, Apple, JetBrains, BOE) el 2026-10-22; se da la URL |
| **[CÓDIGO]** | observada en el repositorio; se da fichero y línea |
| **[PRENSA]** | repositorio, foro o blog de terceros; se da la URL |
| **[SUPUESTA]** | inferencia mía sin fuente directa; hay que probarla |

Las notas íntegras de los cinco subagentes (con la tabla completa de afirmaciones y sus URL) están **fuera del repositorio**, en `side-session-notes/local_e7d1cc84-df4f-4b46-a7f4-28e60e1af671/anuncios/{A-sdk-android,B-sdk-ios,C-consentimiento-politicas,D-bibliotecas-kmp,E-web}.md`. Este documento las condensa. Tres afirmaciones decisivas las repetí yo mismo contra la fuente oficial (marcadas «reverificada»).

---

## 0. Resumen

**Veredicto: incompleto, no mal planteado.** La base es correcta: se pide consentimiento antes de inicializar el SDK, no se piden anuncios sin `canRequestAds()`, hay etiqueta «Anuncio», los anuncios de prueba no pueden dar un bloqueo de cuenta y las vistas se destruyen. Pero **no está listo para publicarse**, por seis razones que son de cumplimiento o de configuración, no de estilo:

1. **No hay política de privacidad pública** (repo privado, sin Pages) ni enlace a ella dentro de la app. Play la exige y el mensaje de consentimiento de AdMob también.
2. **El consentimiento no se ha probado en el EEE y una premisa del código es falsa**: el comentario de `Ads.android.kt:95-96` dice que sin formulario publicado no hay anuncios en el EEE; Google dice lo contrario (con 3.0.0, `canRequestAds()` devuelve `true` si la app no tiene mensajes configurados). Hay que publicar el mensaje en AdMob y probarlo con un dispositivo de prueba.
3. **Un build release sin `admob.properties` sale con IDs de prueba sin avisar** (y con la cadena `"null"` como ID si falta una clave).
4. **El banner de la ficha está mal elegido y mal colocado**: es el anclado «grande» (pensado para pantallas sin scroll) dentro de una columna con scroll, y queda a 16 dp de la barra de botones fija, un patrón que la política de AdMob desaconseja.
5. **Caducidad y ciclo de vida de los nativos**: se guardan toda la sesión sin caducar (Google pide recargar tras 1 hora) y se arranca el consentimiento en cada recreación de la Activity.
6. **El SDK que se usa (`play-services-ads`) está «en modo mantenimiento»**: deprecado el 2027-06-30 y retirado el 2028-06-30 (reverificada). No hay prisa, pero condiciona cuánto invertir en él.

Los dos hallazgos de R1 no son ruido: el «native ad validator» es una herramienta oficial de Google que avisa de posibles infracciones de política de la plantilla nativa (§4.1). Pulsar «See issues» una vez dice qué marca.

**Lo que pide ingresos reales y lo que solo es cumplimiento** (detalle en §5): para cobrar hace falta que la app esté publicada en la tienda y vinculada en AdMob, con los IDs reales; todo lo demás (política pública, mensaje de consentimiento, ficha de seguridad de datos, etiquetado, no pulsar anuncios propios) es cumplimiento y es lo que evita que AdMob limite o suspenda el servicio.

**Propuesta** (§6): corregir Android en tres bloques pequeños (sitio público y política; contrato y consentimiento con tests; formatos conformes), migrar al SDK Next-Gen en un bloque propio antes de 2027-06-30, hacer iOS (R10) con un **puente Swift propio** sin dependencias de Gradle, y dejar la web **sin anuncios** en R7. Decisiones D1–D9 en §7, de una en una.

---

## 1. Inventario comprobado

### 1.1 Contrato y capas

| Pieza | Dónde | Qué hace |
|---|---|---|
| Contrato `expect` | `shared/src/commonMain/.../core/platform/Ads.kt:11-30` | `adsAvailable()`, `BannerAd(modifier)`, `NativeAdSlot(gap, modifier)`, `rememberAdsPrivacy(): (() -> Unit)?` |
| Android | `shared/src/androidMain/.../core/platform/Ads.android.kt` (372 líneas) | objeto global `Ads`: UMP (`:83-103`), `refresh` y `MobileAds.initialize` en `Dispatchers.IO` (`:111-122`), carga y caché de nativos por hueco (`:79-81`, `:126-155`), `release()` (`:158-162`); `BannerAd` (`:188-227`); `NativeAdSlot` (`:242-274`); plantilla `NativeTemplate` en Views (`:277-372`) |
| iOS | `shared/src/iosMain/.../core/platform/Extras.ios.kt:94-106` | los cuatro `actual` vacíos (`adsAvailable() = false`) |
| Config transitoria | `shared/src/androidMain/.../core/platform/AndroidAppConfig.kt:3-22` (`AdsConfig`, `object AndroidAppConfig`), rellenada en `androidApp/.../GasolinerasApplication.kt:15-18` | IDs de banner y nativo; el propio comentario dice «Phase 6 replaces it with Koin bindings» y esa fase ya está hecha |
| Arranque | `androidApp/.../MainActivity.kt:30` (`Ads.start(this)` en cada `onCreate`), `:47-51` (`Ads.release()` solo si `isFinishing`) | |

### 1.2 IDs y configuración

- `androidApp/build.gradle.kts:10-15`: lee `admob.properties` (fuera de git, `.gitignore:14`).
- `:54-57`: en **todos** los tipos de build, App ID = `admob.properties.appId` si existe, o el de prueba `ca-app-pub-3940256099942544~3347511713`; unidades de banner y nativo = las de prueba.
- `:81-84`: solo en `release` **y** solo si existe el fichero, las unidades pasan a las de `admob.properties` (`banner`, `nativo`); si falta una clave sale el texto `"null"`.
- `:79`: `isMinifyEnabled = false` en release.
- `androidApp/src/main/AndroidManifest.xml:19-22`: `APPLICATION_ID` por placeholder `${admobAppId}`. No hay `NATIVE_AD_DEBUGGER_ENABLED`.
- `gradle/libs.versions.toml:27-28`: `play-services-ads 25.5.0`, `user-messaging-platform 4.0.0`; `shared/build.gradle.kts:62`.
- No hay `RequestConfiguration`, ni dispositivos de prueba, ni `ConsentDebugSettings`, ni `app-ads.txt`.

### 1.3 Dónde y cuándo se muestran

| Formato | Dónde | Cuándo |
|---|---|---|
| Nativo (tarjeta con la forma y el fondo de `StationCard`) | `PagedList.kt:40-41` (`FIRST_AD_POSITION = 5`, `AD_INTERVAL = 15`), `:71` (`adsAvailable()`), `:105-109` | tras la 5.ª ficha y luego cada 15; un hueco = una petición |
| Banner adaptable anclado «grande» | `StationDetailContent.kt:209`, dentro de una `Column` con `verticalScroll` (`:170-177`), con la barra de acciones fija debajo (`:212-222`; relleno inferior `barHeight + 16.dp` en `:175`) | al final de la ficha |
| Botón «Privacidad de anuncios» | `SettingsSheet.kt:86-90`, alimentado por `App.kt:84` | solo si `privacyOptionsRequirementStatus == REQUIRED` (`Ads.android.kt:112-113`) |
| Etiqueta | `strings.xml:379` («Anuncio»), usada en el banner (`:211-216`) y dentro de la plantilla nativa (`:289-294`) | |

### 1.4 Carga y destrucción

- **Consentimiento y arranque**: `Ads.start` → `requestConsentInfoUpdate` → `loadAndShowConsentFormIfRequired` → `refresh` (`:83-103`); `refresh` también se llama justo después para el caso de consentimiento de una sesión anterior (`:102`). Si `canRequestAds()` y no está `initializing`, `MobileAds.initialize` en un `CoroutineScope(Dispatchers.IO)` suelto (`:115-121`). `_ready` pasa a `true` y no vuelve a `false`.
- **Banner**: `AdView` creado dentro de `remember(width)` y `loadAd` dentro de esa lambda (`:196-207`); se monta con altura 0 hasta `onAdLoaded` (`:219-224`); `destroy()` en `DisposableEffect` (`:208`). Sin `pause()`/`resume()`.
- **Nativo**: `AdLoader` con el `Context` de la composición (`:137`, `:245`); mapa `natives` por hueco en el `object` global, sin caducidad (`:80`); `release()` destruye y vacía solo al cerrar la Activity (`MainActivity.kt:47-51`); un `AndroidView` con `factory`/`update` y sin `onReset`/`onRelease` (`:268-272`).
- **iOS**: nada se pide ni se muestra; la UI ya tolera «sin anuncios» (`PagedList.kt:71`, `Extras.ios.kt:97`).

### 1.5 Cumplimiento de las capas de `AGENTS.md` §3 y §6

| Regla | Estado |
|---|---|
| Contrato en `commonMain`, plataforma enlazada en `platformModule` (§3.5) | **Parcial.** El contrato está en `commonMain`, pero es un conjunto de `@Composable expect fun`, no una interfaz enlazada en Koin; el estado (`readyOnes`, `privacyRequired`) vive en un `object Ads` global que `MainActivity` llama directamente, y los IDs llegan por un `lateinit` estático (`AndroidAppConfig`). `AGENTS.md` §3.5 prefiere la interfaz y §5 pide un módulo de Koin por funcionalidad |
| `expect fun @Composable` para vistas nativas (§3.5, §6 «Mapa») | Admisible: es el mismo patrón que el mapa; los anuncios son vistas |
| Trabajo asíncrono fuera de `init` y en `appScope` (§4) | **Incumple**: `CoroutineScope(Dispatchers.IO).launch` suelto (`:119`), sin `appScope` |
| Inyectar `Clock` (§4) | No hay caducidad de nativos, así que tampoco `Clock` |
| Tests con fakes (§7) | **No hay ningún test de anuncios** (`grep` en `commonTest`/`androidHostTest`: nada). Sin interfaz no hay fake posible |
| Textos en recursos (§6) | Cumple (`ad_label`) |
| `ArchitectureTest` (imports de `com.google.android.` solo en `androidMain`) | Cumple |

---

## 2. Qué dice la documentación oficial

### 2.1 SDK Android (tema A)

| Afirmación | Marca | Fuente |
|---|---|---|
| `play-services-ads` vigente **25.5.0** (2026-09-17); UMP **4.0.0** (2025-10-31). El proyecto usa exactamente esas | VERIFICADA | https://dl.google.com/android/maven2/com/google/android/gms/play-services-ads/maven-metadata.xml · https://developers.google.com/admob/android/rel-notes |
| Requisitos de 25.5.0: minSdk 24 (el proyecto: 24), compileSdk ≥ 35 (37), Kotlin ≥ 2.1 | VERIFICADA | rel-notes · https://developers.google.com/admob/android/quick-start |
| «Google Mobile Ads SDK is in maintenance mode»; v25 **deprecada el 2027-06-30, retirada el 2028-06-30**; sustituto **GMA Next-Gen** (`ads-mobile-sdk` 1.5.0, 2026-09-24) | VERIFICADA (reverificada por mí) | https://developers.google.com/admob/android/deprecation |
| `getLargeAnchoredAdaptiveBannerAdSize` es la API nueva (las deprecadas son las `CurrentOrientation/Landscape/Portrait`). Nada del código actual está obsoleto | VERIFICADA | rel-notes 25.0.0 · https://developers.google.com/admob/android/migration |
| El banner anclado «grande» es «para diseños sin scroll»; para contenido que se desplaza Google recomienda **inline adaptive** | VERIFICADA | https://developers.google.com/admob/android/banner/anchored-adaptive · https://developers.google.com/admob/android/banner/inline-adaptive |
| Cargar un `AdView` con altura 0: ninguna norma lo permite ni lo prohíbe; el ejemplo oficial de lista los carga **sin adjuntar** y los monta en `onAdLoaded`. Posible aviso «Not enough space to show ad» | VERIFICADA (silencio) / SUPUESTA (el aviso) | `LazyBannerScreen.kt` del repo de ejemplos de Google, commit `eac5db1` |
| `destroy()` es obligatorio; `pause()`/`resume()` no, pero el ejemplo Compose oficial los usa | VERIFICADA | https://developers.google.com/android/reference/com/google/android/gms/ads/AdView |
| Nativos: título, CTA, icono (si existe), atribución y AdChoices son obligatorios; **«A main video or image asset is not required»**; `MediaView` solo para vídeo. La plantilla actual **no infringe** la tabla de activos | VERIFICADA | https://support.google.com/admob/answer/6329638 |
| Nativos en lista: precargar, **borrar la caché y recargar tras 1 hora**, llamar a `destroy()` siempre y comprobar que no queden referencias en `onDestroy` | VERIFICADA | https://developers.google.com/admob/android/native |
| Reutilizar un mismo `NativeAd` en un `NativeAdView` nuevo (lo que pasa al volver a un hueco): la documentación no lo dice | VERIFICADA (silencio) | https://developers.google.com/admob/android/native/advanced |
| `MobileAds.initialize` en segundo plano es lo que hace el ejemplo oficial; el código lo hace bien | VERIFICADA | quick-start |
| Los AAR de ads y UMP traen sus propias reglas de consumidor: activar R8 no exige reglas de anuncios | VERIFICADA en el AAR local / SUPUESTA como afirmación oficial | caché local de Gradle |

### 2.2 El «native ad validator» (R1: observaciones 6 y del bifuel)

- Es la herramienta oficial **Native Validator**: comprueba la plantilla de un anuncio nativo **solo con anuncios de prueba**, está activada por defecto, se muestra como un popup junto al anuncio y «See Issues» abre la lista a pantalla completa. «Live ad requests will never show Native Validator.» **[VERIFICADA]** https://developers.google.com/admob/android/native/validator (reverificada por mí)
- Se desactiva con `<meta-data android:name="com.google.android.gms.ads.flag.NATIVE_AD_DEBUGGER_ENABLED" android:value="false"/>` dentro de `<application>`; con Next-Gen, `setNativeValidatorDisabled()`. **[VERIFICADA]** (reverificada por mí)
- La ayuda de AdMob avisa de que publicar un bloque nativo con problemas sin corregir puede dar una **infracción de política**. **[VERIFICADA]** https://support.google.com/admob/answer/9923650
- Que el popup aparezca encima del editor de coche (que no tiene anuncio) **no está documentado**. Hipótesis: el `NativeAdView` de la lista sigue adjunto bajo la pantalla nueva y el popup es una ventana del SDK anclada a él. **[SUPUESTA]**. Cómo comprobarla: pulsar «See Issues» (qué marca), abrir el editor con el validador apagado, y `adb shell dumpsys window` para ver si hay una ventana propia.
- **Veredicto: señal, no ruido.** `docs/verificacion/2026-10-22-android.md:90-94` lo clasificó «sin gravedad / propuesta: ninguna»; hay que corregir eso con un paso de diagnóstico (bloque R12c).

### 2.3 SDK iOS (tema B)

| Afirmación | Marca | Fuente |
|---|---|---|
| Google Mobile Ads iOS **13.11.0** (2026-09-29); UMP iOS **3.1.0** (2025-10-29). iOS ≥ 13.0, Xcode ≥ 26.2 desde 13.4.0; el runner `macos-26` trae Xcode 26.6 (el CI actual cumple); el proyecto despliega a iOS 16 | VERIFICADA | https://developers.google.com/admob/ios/rel-notes · https://developers.google.com/admob/ios/privacy/download · imagen de `macos-26` de `actions/runner-images` |
| Instalación recomendada: Swift Package Manager. CocoaPods trunk pasa a solo lectura el **2026-12-02** (fechas «no definitivas») | VERIFICADA | https://blog.cocoapods.org/CocoaPods-Specs-Repo/ |
| Info.plist: `GADApplicationIdentifier` (ID de la **app iOS**, distinto del de Android) y `SKAdNetworkItems` obligatorias; ATS: `NSAllowsArbitraryLoadsForMedia` y `...InWebContent` fusionadas con el diccionario ATS existente (excepción de minetur); `NSUserTrackingUsageDescription` solo si se pide ATT. Hoy el proyecto no tiene ninguna; tampoco `PrivacyInfo.xcprivacy` | VERIFICADA / CÓDIGO (`iosApp/iosApp/Info.plist`) | https://developers.google.com/admob/ios/quick-start · .../privacy/app-transport-security · .../privacy/idfa |
| **ATT no es obligatorio** para mostrar anuncios; sin él el IDFA va a ceros y el SDK sigue sirviendo. El efecto en ingresos no está documentado | VERIFICADA / SUPUESTA (ingresos) | https://developers.google.com/admob/ios/privacy/idfa · https://developer.apple.com/app-store/user-privacy-and-data-use/ |
| El mensaje de UMP puede incluir el aviso ATT si se crea un mensaje IDFA en AdMob; en el EEE sin decisión, el mensaje europeo (TCF) sale antes | VERIFICADA | https://support.google.com/admob/answer/10114020 · .../10115027 |
| Una app iOS «no publicada» en AdMob recibe **servicio de anuncios limitado** hasta estar en la App Store y vinculada. Hoy iOS se distribuye por Sideloadly | VERIFICADA | https://support.google.com/admob/answer/2773509 |
| Nativos iOS: obligatorio `GADNativeAdView` (registro por vistas deprecado en 12.13.0); la fila compacta sin `MediaView` es válida, igual que en Android | VERIFICADA | rel-notes · https://support.google.com/admob/answer/6329638 |
| Banner: `largeAnchoredAdaptiveBanner(width:)` desde 13.0.0 (equivalente al de Android); inline adaptable para contenido con scroll; desde 13.11.0 las variantes portrait/landscape van en la cola principal | VERIFICADA | rel-notes |
| Compose en iOS: `UIKitView` con `Cooperative` por defecto (retraso táctil ~150 ms). Abiertos en YouTrack: **CMP-10437** (vistas de interop desfasadas en dispositivo físico con animaciones en ítems de lista; no se ve en simulador), **CMP-9250** (un toque que detiene un fling llega al anuncio: riesgo de clic accidental), CMP-10873, CMP-10400/10472 (no poner anuncios en diálogos) | VERIFICADA | https://youtrack.jetbrains.com/issue/CMP-10437 · /CMP-9250 · /CMP-10873 |

### 2.4 Consentimiento y políticas (tema C)

| Afirmación | Marca | Fuente |
|---|---|---|
| EEE, Reino Unido y Suiza: la política de consentimiento de Google obliga a obtener consentimiento válido (cookies/almacenamiento local y datos personales para personalizar), identificar los destinatarios y dar medios de retirarlo; incumplirla permite a Google limitar o suspender el servicio | VERIFICADA | https://www.google.com/about/company/user-consent-policy/ |
| Para servir anuncios **personalizados** en EEE/Reino Unido hace falta un CMP certificado por Google con TCF (desde 2024-01-16; Suiza desde 2024-07-31); sin él solo se sirven anuncios limitados. UMP es el CMP de Google | VERIFICADA | https://support.google.com/admob/answer/13554116 · https://developers.google.com/admob/android/privacy/gdpr |
| En AdMob hay que **publicar un mensaje «European regulations»** (Privacidad y mensajes) con la **URL de la política de privacidad obligatoria**; nace inactivo y tarda hasta 10 min | VERIFICADA | https://support.google.com/admob/answer/10113207 |
| UMP 3.0.0: «`canRequestAds` devuelve `true` cuando la app no tiene mensajes de privacidad configurados» | VERIFICADA (reverificada por mí) | https://developers.google.com/admob/android/privacy/release-notes |
| El flujo de `Ads.android.kt:83-122` coincide con la guía oficial (actualización en cada arranque, formulario si procede, `canRequestAds()`, marca anti-doble inicio, inicialización en segundo plano, punto de entrada de opciones) | VERIFICADA / CÓDIGO | https://developers.google.com/admob/android/privacy |
| Faltan solo `ConsentDebugSettings` + `addTestDeviceHashedId` + `reset()`, útiles únicamente para probar. Desde España basta con el ID de dispositivo de prueba y `reset()` | VERIFICADA | misma guía |
| **Consent Mode** es opcional y exige Firebase Analytics: **no aplicable** a esta app | VERIFICADA | https://developers.google.com/admob/android/privacy/consent-mode |
| Política de colocación: no poner banners junto a elementos interactivos ni «emparedados»; separar con hueco no clicable; reservar espacio fijo; los nativos deben distinguirse del contenido y no solapar el anuncio | VERIFICADA | https://support.google.com/admob/answer/6128877 · .../6275345 · .../6329638 |
| No hay política específica para apps de precios de combustible, ni cifra oficial de anuncios por pantalla | VERIFICADA (ausencia) / SUPUESTA | https://support.google.com/publisherpolicies/answer/10502938 |
| Menores: una app general no debe declararse infantil; declarar solo **18+** en el público objetivo de Play evita la Política de Familias. `setTagForChildDirectedTreatment` y `setTagForUnderAgeOfConsent` están **deprecadas** desde 25.3.0 (nuevo `setAgeRestrictedTreatment`); con `allWarningsAsErrors` usarlas rompería el build | VERIFICADA | https://support.google.com/googleplay/android-developer/answer/9285070 · https://developers.google.com/admob/android/targeting |
| `app-ads.txt`: **no obligatorio**; va en la **raíz** del sitio del desarrollador que figura en la ficha de Play | VERIFICADA | https://support.google.com/admob/answer/9363762 |
| Ficha de seguridad de datos de Play: declarar identificadores de dispositivo (ID de publicidad), IP/ubicación aproximada, interacciones y diagnósticos de AdMob; **las coordenadas de ruta enviadas a Photon/OSRM y la zona de mapa que recibe el IGN también cuentan** | VERIFICADA / SUPUESTA (clasificación exacta) | https://developers.google.com/admob/android/privacy/play-data-disclosure · https://support.google.com/googleplay/android-developer/answer/10787469 |
| Permiso `AD_ID`: lo fusiona el SDK; sin él el ID de publicidad es cero | VERIFICADA | https://developer.android.com/about/versions/13/behavior-changes-13#ad-id |
| IDs de prueba de Google: sin riesgo; pulsar anuncios reales propios puede marcar la cuenta por actividad no válida; los emuladores son dispositivos de prueba | VERIFICADA | https://developers.google.com/admob/android/test-ads · https://support.google.com/admob/answer/2753860 |
| La app debe **vincularse** a su ficha de Play en AdMob; sin vincular, servicio limitado | VERIFICADA | https://support.google.com/admob/answer/2773509 |

---

## 3. Opciones multiplataforma (tema D) y web (tema E)

### 3.1 ¿Hay una biblioteca oficial de AdMob para KMP/CMP?

**No.** Google mantiene plugins oficiales de Unity y Flutter y los SDK nativos; ninguno de KMP/CMP **[VERIFICADA]** (lista de repositorios de https://api.github.com/orgs/googleads/repos). Todas las existentes son de terceros, de un solo mantenedor y de menos de 7 meses (salvo Basic-Ads, de marzo de 2025):

| | AdMob CMP | KMP-Ads | Basic-Ads |
|---|---|---|---|
| Repo | github.com/Meet-Miyani/admob-compose-multiplatform | github.com/shivathapaa/KMP-Ads | github.com/LexiLabs-App/basic-ads |
| Licencia | Apache-2.0 | Apache-2.0 | MIT |
| Última versión | 2.6.0 (2026-10-08) | 1.0.0 (2026-10-12; 5 commits) | 1.2.1 estable (2026-08-23); 1.3.0-beta01 (2026-09-27) |
| Formatos / UMP | 6 formatos; UMP→ATT→init | 6 formatos; UMP | banner, intersticial, recompensado, nativo; UMP |
| Android | **GMA Next-Gen**; **minSdk 26** (proyecto: 24) | `play-services-ads` 25.5.0, minSdk 24 | `play-services-ads` 25.x, minSdk 24 |
| iOS | klibs con cinterop prefabricado + SPM en Xcode | **puente Swift** (interfaz Kotlin implementada en Swift), sin cinterop | CocoaPods dentro de la biblioteca (estable) / SwiftPM import «Alpha» (beta) |
| Nativo personalizable | DSL propio, parcial | solo colores | sí (clase abstracta con `@Composable`) |
| Web | no | no | no |
| Riesgo | minSdk, fuerza Next-Gen, CI sin pruebas del SDK | madurez muy baja; ya rompió el protocolo del puente | beta con SwiftPM import Alpha; estable en CMP 1.11 |

Todo [PRENSA] salvo lo oficial; fuentes por biblioteca en `D-bibliotecas-kmp.md`. Descartadas (licencia propietaria, abandonadas o forks parados): BonyGoD/AdMobKMP, KAdmob, los dos «MultiAds». **Ninguna ofrece AdMob en web**: AdMob es solo para apps **[VERIFICADA]** https://support.google.com/admob/answer/3481829. No se ha encontrado una regla de AdMob contra el uso de envoltorios; sí aplican a todas las reglas del nativo (activos dentro del `NativeAdView`, sin clics propios).

### 3.2 Comparación con el enfoque del proyecto

| Opción | A favor | En contra | Riesgo |
|---|---|---|---|
| **A. Contrato en `commonMain` + implementación por plataforma; iOS con puente Swift propio** (reutiliza lo que hay) | 0 dependencias Gradle; sin bloqueo de minSdk; conserva la plantilla nativa; la puerta de compilación de iOS en Windows sigue válida (el framework Kotlin nunca referencia `GAD*`); es `AGENTS.md` §3.5; sin factor autobús | ~300–400 líneas de Swift propias; Swift solo se compila en macOS (cada error cuesta una ejecución de CI); `project.pbxproj` a mano desde Windows; hay que confirmar los dos paquetes SPM de Google | Medio: trabajo propio y pruebas en dispositivo |
| **B. AdMob CMP** | la más completa y mejor documentada | **minSdk 26 (bloqueante)**; fuerza Next-Gen ya; cinterop en Beta con Kotlin 2.4.20 exacto; tira `Ads.android.kt`; una persona | Alto |
| **C. KMP-Ads** | mismo patrón que A, mismo SDK | 4 artefactos y un motor de políticas que no se necesita; nativo solo con colores; 5 commits | Alto por madurez |
| **D. Basic-Ads** | una dependencia; nativo con plantilla propia | beta con SwiftPM import (Alpha); sin Next-Gen; API propia | Medio-alto |

**Recomendada: A**, usando Basic-Ads y KMP-Ads como código de referencia, no como dependencias (cómo registrar `GADNativeAdView` en `UIKitView`, cómo ordenar UMP→ATT→init). La razón son tres restricciones del proyecto: minSdk 24, la puerta de iOS en Windows y la política de dependencias (`AGENTS.md` §2: toda dependencia nueva exige confirmación expresa). **La política de dependencias afecta**: B, C y D añaden artefactos Gradle de terceros; A no añade ninguno, pero los **dos paquetes SPM de Google** en `iosApp` (GMA y UMP) también necesitan esa confirmación.

### 3.3 Web (R7)

- **AdSense es la opción realista** para un proyecto personal; Ad Manager/GPT es para editores grandes. AdMob no sirve para web. **[VERIFICADA]** / **[PRENSA]** (TechCrunch 2011: Google pasó la web móvil de AdMob a AdSense).
- **La web de Compose es un canvas**: un anuncio de AdSense es HTML/iframe que debería ir fuera del canvas o superpuesto con `WebElementView` (CMP 1.9; se superpone al canvas y no se pueden dibujar composables por encima). Hojas, diálogos y menús quedarían debajo del anuncio, lo que choca con la política «Ads interfering». **[VERIFICADA]** (`WebElementView`) / **[PRENSA]** (Slack) / **[SUPUESTA]** (el choque).
- **AdSense revisa el sitio antes de aprobarlo** (AdMob no): rechaza «muy poco texto» y prohíbe anuncios en pantallas de navegación o sin contenido editorial. Una SPA wasm con una sola URL y poco HTML indexable es candidata a rechazo; no he encontrado fuente de si `Mediapartners-Google` renderiza Wasm. **[VERIFICADA]** (política) / **[SUPUESTA]** (el rechazo).
- **Consentimiento web**: CMP certificado con TCF (desde 2024-01-16); la guía de la AEPD de julio de 2023 exige poder rechazar «en la misma capa y al mismo nivel». Usar el diseño de tres botones con «No consentir». **[VERIFICADA]** / la combinación es **[SUPUESTA]**. No es asesoramiento jurídico.
- `ads.txt` va en la raíz del dominio; `github.io` figura en la Public Suffix List, así que con anuncios web haría falta casi seguro un dominio propio **[SUPUESTA]**.
- **Recomendado: el `actual` de `wasmJs` es un no-op** (`adsAvailable() = false`, el resto vacío), como en iOS hoy; R7 sigue «sin anuncios». Reabrir (bloque R12f) solo si se cumplen **todas**: R7 y R8 hechos, dominio propio y tráfico medido, HTML indexable fuera del canvas, decidido dónde va el anuncio y qué pasa con hojas y diálogos, política web redactada, y comprobado con la cuenta real que el sitio pasa la revisión.

---

## 4. Valoración

### 4.1 ¿Está bien implementado lo que hay?

| Pieza | Veredicto |
|---|---|
| Orden consentimiento → inicialización → petición | **Correcto** (coincide con la guía y el ejemplo oficial) |
| IDs de prueba en debug | **Correcto** (coinciden con los oficiales) |
| Etiqueta «Anuncio», AdChoices con hueco, plantilla nativa compacta | **Correcto** (no infringe la tabla de activos) |
| Destrucción del banner (`destroy`) | **Correcto**; sin `pause`/`resume` (recomendado, no obligatorio) |
| Gestión del consentimiento tras el arranque (retirada, rotación, pruebas) | **Incompleto** |
| Configuración de release y de dispositivos de prueba | **Falta / mal planteado** |
| Banner de la ficha (tipo y colocación) | **Mal planteado** |
| Caché y ciclo de vida de los nativos | **Incompleto** |
| Separación de capas, inyección y tests | **Incompleto** (parcial) |
| Documentos de cumplimiento (política pública, ficha de datos, mensaje en AdMob, `app-ads.txt`) | **Falta** |
| iOS | **Falta** (contrato preparado, sin implementación) |

### 4.2 Problemas ordenados por gravedad

| # | Gravedad | Área | Problema | Dónde | Qué hacer |
|---|---|---|---|---|---|
| 1 | **Alta (bloquea publicar)** | Cumplimiento | No hay política de privacidad pública (repo privado, sin Pages) ni enlace dentro de la app; Play y el mensaje de AdMob la exigen. La política actual tiene carencias (responsable solo «Henar», «no se envía ningún dato que te identifique» ignorando la IP, sin base jurídica ni derechos, umbral de menores 16 frente a 14 en España, describe el consentimiento como siempre pedido) | `docs/web-privacidad/index.html:18,40-41,49-53,65`; `README.md:136`; sin enlace en `SettingsSheet.kt` | R12a |
| 2 | **Alta** | Consentimiento | El mensaje «European regulations» no está publicado/probado y el comentario de `Ads.android.kt:95-96` es falso: con UMP ≥ 3.0.0, sin mensaje publicado `canRequestAds()` es `true`, así que se pedirían anuncios sin formulario en el EEE (limitados, según Google, pero sin consentimiento registrado) | `Ads.android.kt:95-96,115` | R12b (código y prueba) + R12e (publicar el mensaje) |
| 3 | **Alta** | Release | Un release sin `admob.properties` sale con App ID y unidades de prueba **sin avisar** (no ingresa nada); si falta una clave sale `"null"`; el App ID real se aplica también en debug | `build.gradle.kts:54-57,81-84` | R12b |
| 4 | **Media-alta** | Políticas | El banner queda 16 dp sobre la barra de botones fija («Cómo llegar», favorita): patrón desaconsejado (clics accidentales → actividad no válida → desactivación del servicio) | `StationDetailContent.kt:175,209,212-222` | D3 y R12c |
| 5 | **Media-alta** | Consentimiento | Tras retirar el consentimiento, `readyOnes` sigue `true` y los composables siguen pidiendo anuncios (`BannerAd`/`NativeAdSlot` solo miran `readyOnes`, no `canRequestAds()`) | `Ads.android.kt:120,189-190,243-244` | R12b |
| 6 | **Media** | Políticas / ciclo de vida | Banner anclado «grande» en contenido con scroll (Google recomienda inline adaptive); `loadAd` dentro de `remember` (efecto en composición) y vista adjunta a 0 dp mientras carga | `Ads.android.kt:195-207,219-224` | R12c |
| 7 | **Media** | Rendimiento / memoria | Nativos guardados toda la sesión sin caducidad (Google: recargar tras 1 h); `AdLoader` con el `Context` de la Activity; `release()` solo con `isFinishing`; carrera entre `release()` y una carga en vuelo deja un anuncio huérfano (`:139` frente a `:161`); sin `onReset`/`onRelease` en `AndroidView` | `Ads.android.kt:80,126-162,245,268-272` | R12c |
| 8 | **Media** | Diferenciación del nativo | Misma forma y color que las fichas (`shapes.medium`, `surfaceContainerLow`): la política exige distinguir claramente el anuncio del contenido; la píldora «Anuncio» ayuda pero un revisor puede valorar el conjunto | `Ads.android.kt:262-267` | R12c; R8 |
| 9 | **Media** | Estrategia | El SDK está en mantenimiento; deprecado el 2027-06-30 | `libs.versions.toml:27` | R12d |
| 10 | **Media** | Consentimiento / ciclo de vida | `Ads.start(this)` en cada `onCreate`, también tras girar la pantalla; los callbacks de UMP capturan la Activity | `MainActivity.kt:30`; `Ads.android.kt:83-108` | R12b |
| 11 | **Media** | Capas | Objeto global y `lateinit` estático en vez de interfaz en `platformModule`; ámbito de corrutina suelto; sin `Clock` | `Ads.android.kt:68-122`; `AndroidAppConfig.kt:15-22` | R12b (D5) |
| 12 | **Media** | Pruebas | Cero tests de anuncios (sin interfaz no hay fake); sin dispositivo de prueba registrado para cuando haya IDs reales | repo | R12b |
| 13 | **Media** | R1 | El popup de «native ad validator» sobre la lista y sobre el editor de coche: señal de Google sobre la plantilla, no ruido; no se sabe qué marca | `docs/verificacion/2026-10-22-android.md:90-94` | R12c (D4) |
| 14 | **Baja** | Documentación | Comentario falso (punto 2); sin `ConsentDebugSettings` para probar el formulario | `Ads.android.kt:95-96` | R12b |
| 15 | **Baja** | Release | `isMinifyEnabled = false` (los AAR traen sus reglas; el riesgo de R8 está en otras bibliotecas) | `build.gradle.kts:79` | fuera de este tema (R-futuro) |
| 16 | **Informativa** | Cumplimiento | Declarar público objetivo 18+; ficha de datos de Play (incluyendo Photon/OSRM e IGN); `app-ads.txt` opcional; manifiesto fusionado por comprobar (`ACCESS_ADSERVICES_*`, `AD_ID`) | consolas | R12e |
| 17 | **Informativa** | Optimización | Sin `MediaView` solo se pierde demanda de vídeo; sin mediación | `Ads.android.kt:277-347` | no hacer ahora |

### 4.3 Sobre el estado de iOS y la web

iOS no tiene ningún riesgo hoy (no hay anuncios). La web tampoco. El riesgo está en **hacerlo deprisa**: ver §3.3 y R10.

---

## 5. Ingresos reales frente a cumplimiento, y el riesgo de publicar sin consentimiento

### 5.1 Qué hace falta para cobrar

**[VERIFICADA]** (fuentes en §2.4): app publicada en Play y **vinculada** a su ficha en AdMob (sin vincular: servicio limitado); App ID y unidades **reales** (en release); cuenta de pago verificada. Nada de esto se puede hacer antes de que exista la ficha de Play. Con la app sin usuarios, **no se puede estimar el ingreso** (no hay cifras con fuente y no las invento); lo único que se puede afirmar es que en el EEE sin consentimiento solo se sirven anuncios **limitados**, que rinden menos **[VERIFICADA]** (la diferencia exacta, no).

### 5.2 Qué es solo cumplimiento (no genera un euro, pero evita el bloqueo)

Política de privacidad pública y enlazada en la consola y en la app · mensaje de consentimiento publicado con esa URL · ficha de seguridad de datos coherente con la política · declaración del ID de publicidad · etiquetado «Anuncio» y respeto de AdChoices · no pulsar anuncios propios con IDs reales · público objetivo 18+. Todo **[VERIFICADA]**.

### 5.3 Qué es solo optimización de ingresos (opcional)

`app-ads.txt` · `MediaView` (demanda de vídeo) · mediación · otros formatos (intersticial, app-open, recompensado) · conjunto personalizado de socios publicitarios. Hoy no merece la pena nada de esto: la app no tiene usuarios.

### 5.4 Riesgo de publicar sin consentimiento o con uno mal implementado

| Consecuencia | Marca |
|---|---|
| **Operativa (la más probable)**: Google puede limitar o suspender el servicio de AdMob y rescindir el contrato si se incumple la política de consentimiento; Play puede rechazar o retirar la app por falta de política de privacidad o declaraciones inexactas | VERIFICADA (https://www.google.com/about/company/user-consent-policy/ · https://support.google.com/admob/answer/6128543 · https://support.google.com/googleplay/android-developer/answer/10787469) |
| **Económica**: sin CMP solo anuncios limitados en el EEE: menos ingresos | VERIFICADA |
| **Legal**: LSSI-CE art. 22.2 (consentimiento para dispositivos de almacenamiento/recuperación de datos salvo los técnicos): infracción leve del art. 38.4.g, hasta 30.000 € (la página del BOE avisa de modificaciones dejadas sin efecto en 2025: verificar vigencia de los arts. 38-39); RGPD art. 83: hasta 20 M€ o el 4 % en infracciones de las condiciones del consentimiento. La guía de cookies de la AEPD (2023-07-11) no menciona apps; su aplicación a identificadores móviles es interpretativa | VERIFICADA (normas) / SUPUESTA (aplicabilidad a apps) |
| **Probabilidad real de multa** de la AEPD a un desarrollador individual con una app pequeña | SUPUESTA (sin datos): baja; el riesgo práctico es la suspensión de AdMob o el rechazo en las tiendas |

Nada de esto es asesoramiento jurídico; Google remite al editor a su propio asesor. Ni siquiera con el mensaje publicado se puede asegurar el cumplimiento legal completo (Google dice que no lo verifica).

---

## 6. Propuesta

### 6.1 Opciones de conjunto

| Opción | Qué es | A favor | En contra |
|---|---|---|---|
| **A. Corregir lo que hay, cumplir y publicar Android con anuncios; después iOS con puente propio; web sin anuncios** | La hoja de ruta de §6.2 | Aprovecha un código que en lo esencial está bien; el cumplimiento principal (política pública, ficha de datos) hay que hacerlo igualmente por pedir ubicación y descargar datos; abre la vía a ingresos | Trabajo de documentos y consolas que solo el usuario puede hacer; el nativo y el consentimiento requieren pruebas en dispositivo |
| **B. Publicar primero sin anuncios y activarlos en una actualización** | `adsAvailable() = false` en release hasta que R12a–R12e estén | Quita el riesgo del lanzamiento; la UI ya lo tolera | Una actualización posterior cambia la ficha de datos y vuelve a pasar por revisión; el usuario verá aparecer anuncios más tarde |
| **C. Quitar los anuncios del producto** | Borrar `Ads*` y el botón de privacidad | Cero riesgo de cumplimiento de publicidad | Se pierde el único modelo de ingresos previsto; hay que reescribir la política |
| **D. Migrar ya a una biblioteca KMP (AdMob CMP)** | §3.2 B | Cubre iOS de golpe | minSdk 26 y Next-Gen forzados, mantenedor único (§3.2) |

**Recomendada: A**, con B como válvula (si en el momento de publicar R12a–R12e no están listos, se lanza con anuncios apagados). Razón: el cumplimiento que arrastra la publicidad es en gran parte el mismo que la app ya necesita (política pública, ficha de datos), la base del código es correcta, y las correcciones son pequeñas; D descarta lo que funciona y añade dependencias y un bloqueo de minSdk.

### 6.2 Hoja de ruta (bloques nuevos; texto listo para `docs/hoja-de-ruta.md`)

| Bloque | Rama | Depende de | Hecho cuando |
|---|---|---|---|
| **R12a** Sitio público y política de privacidad | `docs/privacidad-publica` | D2 | una URL pública estable sirve la política corregida y un `app-ads.txt` (vacío o con la línea de AdMob) en la raíz; la política cubre las carencias del §4.2 punto 1; hay enlace a ella en Ajustes |
| **R12b** Contrato de anuncios, consentimiento y configuración de release, con tests | `refactor/anuncios-contrato` | D5 | existe una interfaz de consentimiento y configuración enlazada en `platformModule`, con fake y tests; `Ads.start` una vez por proceso; `canRequestAds()` gobierna los formatos; `ConsentDebugSettings` y dispositivos de prueba solo en debug; el release falla sin las tres claves; sin `AndroidAppConfig` transitorio ni `CoroutineScope` suelto |
| **R12c** Banner y nativo conformes con la política | `fix/anuncios-formatos` | R12b; D3, D4 | los formatos siguen las guías de §2.1; el validador se ha revisado con «See issues» y apagado en debug; los nativos caducan a la hora y no se filtran; la plantilla se distingue del contenido; verificado con anuncios de prueba en móvil y tableta |
| **R12d** Migración al SDK GMA Next-Gen | `chore/anuncios-next-gen` | R12b; confirmación de la dependencia | la implementación de Android usa `ads-mobile-sdk`; terminado **antes del 2027-06-30** |
| **R12e** Salida a producción de los anuncios en Android | *(sin rama de código, salvo el IDs/manifiesto si cambian)* | R12a, R12b, R12c y la ficha de Play | app vinculada en AdMob; mensaje «European regulations» publicado con la URL de R12a y probado en el EEE; IDs reales en `admob.properties`; dispositivo de desarrollo registrado como de prueba; ficha de seguridad de datos y declaración del ID de publicidad completas; público objetivo 18+ |
| **R12f** Publicidad web (AdSense) | `spike/anuncios-web` | R7, R8 y las condiciones de §3.3 | decisión documentada con prueba de aprobación; **no se hace en R7** |

**Ajustes a bloques existentes**:

- **R7**: `actual` de `wasmJs` de los cuatro `expect` de anuncios como **no-op**. Sigue «sin anuncios».
- **R8**: entrada nueva: reglas de colocación de la política de AdMob (no junto a controles, no emparedado, distinguible del contenido) y paridad de la plantilla nativa; decidir si vuelve un banner a la ficha.
- **R10** («alertas y anuncios en iOS»): la parte de anuncios pasa a un bloque propio **R10-ios-anuncios** (`feat/anuncios-ios`) con tres PRs: (1) contrato Kotlin `AdsBridge`/`AdsBridgeHolder`/`NoopAdsBridge` y los `actual` de iOS sobre un fake (verificable en Windows); (2) adaptador Swift con SPM, `Info.plist` y UMP/ATT con banner (CI de macOS); (3) nativo y pruebas en dispositivo. Depende de R12b, R12e, D7 y de la decisión de publicar en App Store. **Te toca**: confirmar los dos paquetes SPM de Google, crear la app iOS en AdMob y publicar su mensaje.

### 6.3 Por qué ese orden

R12a no depende de código y desbloquea todo lo demás (la URL se necesita en el mensaje de AdMob y en la ficha de Play). R12b antes que R12c porque sin la interfaz no hay fakes ni tests de lo que se corrige. R12d después, para tocar una sola vez la capa que ya está aislada. R12e último porque necesita la ficha de Play. iOS lo último porque una app iOS sin publicar en App Store recibe servicio limitado.

---

## 7. Decisiones del usuario (se preguntan de una en una; esta es la lista completa)

**Respondidas el 2026-10-22 (en esta sesión): D1 = A (Android con anuncios reales), D2 = B (dominio propio), D3 = B (quitar el banner de la ficha).** Las opciones y razones de cada una se conservan abajo. D4–D9 **se preguntan al empezar el bloque que las usa** (D4 y D5 en R12b/R12c, D6 en R12d, D7 en R10-ios-anuncios, D8 en R12f, D9 en R12e); es una decisión de calendario, no un olvido.

Cada una con opciones, a favor y en contra de **cada** opción y la recomendada con su razón.

**D1 — ¿Qué alcance tiene la publicidad en el primer lanzamiento?** *(respondida: A)*
- **A. Android con anuncios reales desde el lanzamiento (R12a–R12e).** A favor: el cumplimiento es en gran parte el que ya hace falta; abre ingresos. En contra: bloquea el lanzamiento hasta cerrar los documentos y las consolas.
- **B. Lanzar sin anuncios y activarlos en una actualización.** A favor: quita el riesgo del lanzamiento. En contra: segunda revisión de Play con la ficha de datos cambiada; los usuarios ven aparecer anuncios después.
- **C. Sin anuncios.** A favor: cero riesgo de publicidad. En contra: sin ingresos; hay que reescribir la política.
- **Recomendada: A**, con B como válvula si no llegan a tiempo los documentos.

**D2 — ¿Dónde se aloja la política de privacidad y el `app-ads.txt`?** (necesita raíz de hostname) *(respondida: B)*
- **A. Repositorio público `henar15.github.io`.** A favor: gratis, sin dominio; sirve `/app-ads.txt` en la raíz. En contra: la cuenta personal queda en la URL; que AdMob acepte `github.io` como dominio del desarrollador es SUPUESTO.
- **B. Dominio propio** (alojando el sitio estático en GitHub Pages desde un repo público nuevo que contenga solo el sitio). A favor: lo que haría falta de todos modos para AdSense y un correo de contacto; independiente del nombre de usuario. En contra: coste anual (unos euros, SUPUESTO) y alta de dominio.
- **C. Hosting estático gratuito con subdominio** (Cloudflare Pages, Netlify). A favor: gratis, el repo principal sigue privado. En contra: subdominio de terceros; misma duda sobre la aceptación en `app-ads.txt`.
- **Recomendada: B.** Razón: es lo único que sirve a la vez para Play, AdMob, `app-ads.txt` y una futura web con anuncios. Aparte, hay que decidir **quién figura como responsable** en la política (nombre completo, correo y dirección), que es un dato personal público; si la actividad pasa a ser económica, la LSSI exige identificarse (no es asesoramiento jurídico).

**D3 — ¿Qué se hace con el banner de la ficha?** *(respondida: B; consecuencia: `BannerAd` sale del contrato y de la UI en R12c, y el trabajo de iOS pasa a ser solo nativo)*
- **A. Banner inline adaptive al final, con más separación de la barra de botones.** A favor: conserva el formato; sigue la recomendación de Google para contenido con scroll. En contra: aún queda cerca de «Cómo llegar»; sin cifra oficial de separación, hay que comprobarlo; más código (tamaño, carga sin adjuntar, `pause`/`resume`).
- **B. Quitarlo de la ficha; solo nativos en la lista.** A favor: elimina el riesgo de clics accidentales; menos código (y menos Swift en iOS); R8 rehace la ficha de todos modos. En contra: menos huecos publicitarios.
- **C. Anclado fuera del scroll** (fijo abajo). A favor: es el uso para el que está pensado el tipo «anclado». En contra: siempre visible junto a los controles y ocupa pantalla.
- **Recomendada: B**, y que R8 decida si vuelve otro formato. Razón: el riesgo (desactivación del servicio por actividad no válida) pesa más que el ingreso de un banner en una ficha sin usuarios.

**D4 — ¿Qué se hace con el validador de nativos?**
- **A. Pulsar «See Issues» una vez, corregir lo que marque, y apagarlo solo en debug.** A favor: se corrige la señal antes de publicar. En contra: un ciclo de prueba en dispositivo.
- **B. Apagarlo ya.** A favor: sin popup. En contra: se pierde el aviso de política.
- **C. Dejarlo.** A favor: nada que tocar. En contra: popup en pantallas de debug, tapando UI.
- **Recomendada: A.**

**D5 — ¿Cómo queda la capa de anuncios?**
- **A. Interfaz de consentimiento y configuración enlazada en `platformModule`; las vistas siguen siendo `expect`.** A favor: testeable con fake; sigue §3.5; mismo patrón que el mapa. En contra: dos mecanismos.
- **B. Dejarlo como está.** A favor: nada que tocar. En contra: sin tests, objeto global, `lateinit` estático.
- **C. Interfaz completa con fábricas de vistas.** A favor: un solo mecanismo; encaja con el puente de iOS. En contra: más indirección.
- **Recomendada: A.** El puente de iOS necesitará la interfaz completa en `iosMain` de todos modos.

**D6 — ¿Cuándo se migra al SDK Next-Gen?**
- **A. Legacy ahora; Next-Gen en un bloque propio (R12d) antes del 2027-06-30.** A favor: corrección pequeña y segura primero. En contra: se toca dos veces la implementación.
- **B. Next-Gen dentro de R12b.** A favor: una sola vez. En contra: mezcla correcciones con cambio de SDK; dependencia nueva a confirmar; las páginas de Google se contradicen en `compileSdk` (34 frente a 35).
- **C. Esperar al retiro en 2028.** A favor: nada que hacer. En contra: SDK sin cambios nuevos y riesgo de que la fecha se pase.
- **Recomendada: A.**

**D7 — ¿Cómo y cuándo se hacen los anuncios en iOS (R10)?**
- **A. Puente Swift propio.** A favor/en contra: ver §3.2 (0 dependencias Gradle, puerta de Windows intacta; Swift solo compila en macOS, ~3–6 ejecuciones de CI).
- **B. Biblioteca KMP** (Basic-Ads o AdMob CMP). A favor: menos código propio. En contra: dependencia nueva de mantenedor único, minSdk 26 en AdMob CMP, beta en Basic-Ads.
- **C. Aplazar hasta decidir App Store.** A favor: iOS sin publicar recibe servicio limitado, así que no hay ingreso real; no hay riesgo de CMP-10437/9250. En contra: la hoja de ruta ya lo prevé.
- **Recomendada: A, programada después de R12e y de decidir App Store** (C como consecuencia de ese orden). Hace falta confirmar los dos paquetes SPM de Google.

**D8 — ¿Y la web (R7)?**
- **A. Sin anuncios en R7 (`actual` no-op).** A favor: sin CMP web, sin revisión de AdSense, sin el problema del canvas. En contra: ningún ingreso web.
- **B. AdSense tras R7**, con dominio propio y HTML indexable. A favor: vía de ingresos. En contra: riesgo de rechazo, CMP web y trabajo de maquetación.
- **C. Banner con `WebElementView` ya.** A favor: rápido. En contra: z-order no documentado, hojas y diálogos debajo, riesgo de política.
- **Recomendada: A.**

**D9 — ¿Qué público objetivo se declara en Play?**
- **A. Solo 18+.** A favor: evita la Política de Familias. En contra: excluye en la ficha a conductores de 16–17 (efecto práctico mínimo).
- **B. 16–17 y 18+.** A favor: más honesto con el uso real. En contra: puede considerarse público con menores en algunos lugares y arrastra obligaciones.
- **Recomendada: A**, y alinear el texto de la política (hoy «menores de 16», el umbral español es 14).

---

## 8. Qué no se sabe y cómo comprobarlo

| Duda | Cómo se comprueba |
|---|---|
| Qué hace UMP en el EEE sin mensaje publicado (y con el App ID de prueba) | logcat con `Consent: status=… canRequestAds=…` (`Ads.android.kt:114`), dispositivo de prueba + `reset()`; probar antes y después de publicar el mensaje |
| Qué marca el validador y por qué sale sobre el editor de coche | «See Issues»; `dumpsys window`; abrir el editor con el validador apagado |
| Si reutilizar un `NativeAd` en un `NativeAdView` nuevo duplica impresiones o retiene la Activity | LeakCanary; Ad Inspector |
| Efecto real de cargar un `AdView` a 0 dp | logcat («Not enough space to show ad») |
| Manifiesto fusionado actual (`AD_ID`, `ACCESS_ADSERVICES_*`) | un build y `merged_manifests` (solo lectura) |
| Si AdMob acepta `github.io` para `app-ads.txt` | cuenta real; D2-B lo evita |
| Cuantías de la LSSI (arts. 38-39) | texto consolidado vigente del BOE |
| Clasificación exacta de las coordenadas de ruta en la ficha de datos de Play | Play Console; asesoramiento si hace falta |
| iOS: si compila el adaptador Swift, si SPM resuelve, comportamiento de CMP-10437/9250 y re-firma de Sideloadly | solo con Mac/CI/dispositivo |
| Si `Mediapartners-Google` renderiza Wasm; z-order de `WebElementView` | R3 (spike web) |

---

## 9. Notas de método

- Cinco subagentes de solo lectura (SDK Android, SDK iOS, consentimiento y políticas, bibliotecas KMP, web), con las dudas del código dadas en cada instrucción; informes completos fuera del repo (ver arriba).
- Verifiqué yo mismo: las fechas de deprecación del SDK (https://developers.google.com/admob/android/deprecation), la clave de manifiesto del validador y la nota de UMP 3.0.0. Una página citada por un subagente (`.../native/native-validator`) da 404; la correcta es `.../native/validator`.
- Contradicciones entre subagentes y cómo se resolvieron: el subagente A cita la nota de UMP 3.0.0 («`canRequestAds` es `true` sin mensajes») y el C la deja como «desconocido»; gana la nota oficial, que verifiqué. El subagente C sugiere «16 dp» como separación insuficiente; no hay cifra oficial, queda como SUPUESTA.
- No se ejecutó la app, no se entró en AdMob ni Play y no se tocó código, UI ni `gradle/libs.versions.toml`.
