# Revisión de la publicidad — Plan

> **Para agentes:** se ejecuta con `mobiai-mobile-parallel-agents` (investigación en subagentes de alcance acotado) y la sesión principal redacta. Es análisis y planificación: **no se escribe código de producción ni se tocan dependencias, la UI ni `gradle/libs.versions.toml`**.

**Objetivo:** saber si la publicidad de AdMob que hay (solo Android) está bien implementada y decidir la mejor manera de seguir (consentimiento, iOS en R10, web en R7), con evidencia de fuentes oficiales.

**Arquitectura:** inventario comprobado del código (ya hecho, ver más abajo) + investigación en fuentes oficiales por cinco temas independientes + valoración por gravedad + hoja de ruta de bloques nuevos.

**Pila:** Google Mobile Ads SDK (Android e iOS), UMP, Compose / Compose Multiplatform, Kotlin Multiplatform.

**Plataforma:** KMP (Android + iOS; web después).

**Rama / worktree:** `docs/revision-anuncios`, en `.claude/worktrees/anuncios`. Sin push, merge, PR, rebase, reset ni stash.

---

## Hecho: inventario del código (ya comprobado)

Resumen; el detalle con ficheros y líneas irá en el documento de diseño.

- Contrato `expect` en `commonMain`: `core/platform/Ads.kt` (`adsAvailable`, `BannerAd`, `NativeAdSlot`, `rememberAdsPrivacy`).
- Android: `Ads.android.kt` (objeto `Ads` con UMP + `MobileAds.initialize`, banner adaptable *large anchored*, nativo con plantilla en Views, caché de nativos por hueco).
- iOS: `Extras.ios.kt:94-106`, todo vacío.
- IDs: `androidApp/build.gradle.kts` (prueba por defecto; reales de `admob.properties` solo en release), `AndroidAppConfig.ads` rellenado en `GasolinerasApplication.kt`.
- Uso: nativo cada 15 resultados en `PagedList.kt`, banner al final de la ficha (`StationDetailContent.kt:209`), botón «Privacidad de anuncios» en Ajustes.
- Ya existe UMP (la política de privacidad lo menciona); **no** hay `RequestConfiguration`, dispositivos de prueba, `app-ads.txt` ni R8 en release (`isMinifyEnabled = false`).

## Tareas

### Task 1: Subagentes de investigación (en paralelo, solo lectura y web)

Cada uno devuelve un resumen corto con cada afirmación marcada **[oficial]**, **[prensa/comunidad]** o **[supuesto]**, y la URL de la fuente.

- [x] **A. SDK Android**: versión vigente de `play-services-ads` y `user-messaging-platform` frente a las del proyecto (25.5.0 y 4.0.0), requisitos de API, cambios recientes; banner adaptable anclado/en línea frente a nativo; integración en Compose (`AndroidView`, ciclo de vida, `destroy`, `pause`/`resume`, caducidad del nativo); el popup «native ad validator» (qué es y cómo evitarlo en debug).
- [x] **B. SDK iOS**: versión vigente, requisitos de Xcode/iOS, instalación (SPM/CocoaPods) y cómo se enlaza desde un framework KMP; `UIKitView`; ATT y SKAdNetwork; UMP en iOS.
- [x] **C. Consentimiento y políticas**: UMP y Consent Mode en España/UE (qué exige realmente, qué pasa sin consentimiento, certificación de CMP de Google); políticas de AdMob (colocación, etiquetado, clics accidentales, contenido); menores/familias (`tagForChildDirectedTreatment`, `maxAdContentRating`); `app-ads.txt`; ficha de seguridad de datos de Google Play y privacidad de App Store; IDs de prueba y dispositivos de prueba.
- [x] **D. Opciones KMP/CMP**: bibliotecas existentes de AdMob para KMP/CMP (licencia, mantenimiento, última versión, iOS/web, requisitos de dependencia) frente a `expect/actual` o interfaz en `platformModule`.
- [x] **E. Web (R7)**: AdSense y alternativas para una app web en Compose/wasm, consentimiento en web, qué cambia.

### Task 2: Valoración (sesión principal)

- [x] Cruzar el inventario con los resultados; clasificar cada pieza: correcto / incompleto / mal planteado / falta; lista de problemas por gravedad (consentimiento, políticas, rendimiento, ciclo de vida, capas, pruebas, release), incluidas las dos observaciones de R1.

### Task 3: Documento de diseño

- [x] Escribir `docs/designs/2026-10-23-anuncios-revision.md` (con marcas de evidencia y fuentes): inventario, estado oficial, opciones con pros y contras, valoración, propuesta, decisiones D1…Dn (una cada vez, opciones A/B/C, recomendada), qué da ingresos y qué es solo cumplimiento, riesgo de publicar sin consentimiento.

### Task 4: Hoja de ruta y traspaso

- [x] Añadir a `docs/hoja-de-ruta.md` los bloques nuevos (rama, depende de, hecho cuando, te toca, skills) y ajustar R7, R8 y R10 si hace falta.
- [x] Escribir `docs/handoff/2026-10-23-anuncios-revision.md` con el formato de `/handoff`.

### Task 5: Cierre

- [x] Pasar el advisor, añadir los ficheros concretos y hacer un commit local `docs: …` con la línea `Co-Authored-By`. Dejar la rama lista para push y PR cuando el usuario lo ordene.

## Reparto y solapes

Las tareas A–E no tocan ficheros (solo lectura y web), así que van en paralelo. Las tareas 2–4 tocan los mismos ficheros de `docs/` y van **en serie** en la sesión principal.

## Fuera de alcance

Código de producción, dependencias, UI, `libs.versions.toml`, tests, ejecutar la app. Las correcciones propuestas serán bloques de la hoja de ruta, no cambios de esta rama.
