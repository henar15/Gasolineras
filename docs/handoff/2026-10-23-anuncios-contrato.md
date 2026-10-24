# Traspaso: R12a y R12b (publicidad)

Fecha: 2026-10-24. Worktree `C:/Users/Tidop/Desktop/GasolinerasKMP/.claude/worktrees/anuncios-r12ab`. Planes: `docs/plans/2026-10-23-anuncios-politica.md` y `docs/plans/2026-10-23-anuncios-contrato.md` (D5 = A confirmada por el usuario). Documento de contexto: `docs/designs/2026-10-23-anuncios-revision.md`. Sin `push`, PR ni merge; la integración la hace la sesión coordinadora con merge de `origin/master`.

## Estado

- **R12a** (`docs/privacidad-publica`, último commit `9ef76db`): política única y corregida en `docs/sitio-publico/privacidad/index.html` (plantilla con huecos `[[…]]`), portada, `app-ads.txt` solo con comentarios, `LEEME.md` con los pasos del usuario, botón «Política de privacidad» en Ajustes (oculto mientras `PRIVACY_POLICY_URL` esté vacía), README y hoja de ruta. **Casilla principal sin marcar** a propósito.
- **R12b** (`refactor/anuncios-contrato`, apilada sobre R12a con un merge): `AdsController` + puerto `AdsSdk` con fake y tests, `AdsConfig` desde el manifiesto, `AndroidAdsSdk`/`AdsActivityTracker`/`AndroidNativeAds`, enlazado en Koin (iOS y web: `DisabledAdsController`), release que falla sin `admob.properties` (`checkReleaseAdmob`), mapa de anuncios en `AGENTS.md` §6. **Casilla principal sin marcar**: falta ver el formulario de UMP.

## Verificación (fresca, rama R12b)

`:shared:testAndroidHostTest --rerun-tasks` ×3: 495 tests, 0 fallos. `:shared:detekt --rerun-tasks`, puerta de iOS de `AGENTS.md` §2, `:shared:compileKotlinWasmJs` y `:androidApp:assembleDebug`: en verde. Release: sin `admob.properties` falla con mensaje; con IDs de prueba falla; con claves de forma válida inventadas pasa; con configuration cache activa sin avisos.

## Sin verificar

- **Prueba en emulador**: no había emulador. No se vio el formulario de UMP ni el botón «Privacidad de anuncios» ni cuántas veces arranca el consentimiento al girar. Con el App ID de prueba y sin mensaje publicado en AdMob puede que no salga formulario: probablemente solo se pueda cerrar en R12e.
- Que UMP exija el hilo principal (se usa `Dispatchers.Main` por prudencia, supuesto).
- Si la Activity se destruye con el formulario de UMP abierto (rotación), la continuación podría no resolverse y, al ser `start()` idempotente, no se reintenta (sin timeout). Revisar en R12e.
- Un `initialize` que falla no se reintenta hasta reiniciar el proceso (decisión: una vez por proceso).
- Aspecto del HTML de la política en navegador y del botón de Ajustes en dispositivo.
- Topics, `AD_ID`, dónde guarda UMP la decisión, base jurídica, menores: texto con `[[VERIFICAR]]`/`[[REVISAR]]`; no es asesoramiento jurídico.

## Problemas abiertos / siguiente paso exacto

1. **Usuario (R12a)**: responsable (nombre, dirección, correo, NIF), dominio, repositorio público con Pages, revisión jurídica, rellenar los huecos, poner la URL en `LegalLinks.kt`; entonces marcar R12a.
2. **R12c** debe quitar también la clave `banner` del release, el manifiesto y `AdsConfig` (nota añadida en la hoja de ruta).
3. **R12e**: mensaje «European regulations» publicado, prueba del formulario con dispositivo de prueba (`testDevice`/`forceEea` en `admob.properties`), línea de `app-ads.txt` e identificador de certificación de Google (la ayuda de AdMob no lo da: se dejó `[[VERIFICAR]]`).
4. Integración: traer `origin/master` con merge; solapes probables en `strings.xml`, `App.kt`, `AGENTS.md`, `docs/hoja-de-ruta.md`.
5. `AppModuleGraphTest` solo cubre `appModule`; el `platformModule` de Android lo valida el plugin de Koin al compilar.

## Decisiones tomadas y cómo revertirlas

- D5 = A (usuario). Revertir: borrar `AdsController*`/`AndroidAdsSdk` y restaurar `object Ads` desde `e3b3ca0`.
- Rama de R12a/R12b con los nombres de la hoja de ruta, reutilizadas con `-B`/`-C` tras el incidente de la carpeta compartida; punteros antiguos solo en el reflog.
- Metadatos del manifiesto (en vez de `BuildConfig`) para IDs: revertir restaurando `buildConfigField` en `androidApp/build.gradle.kts`.
- Release rechaza los IDs de prueba de Google (guardia extra no pedida): quitar la condición en `checkReleaseAdmob`.
- Una vez por proceso para `MobileAds.initialize` (supuesto de práctica del ejemplo oficial).

## Skills sugeridas

`mobiai-create-pr`/`mobiai-mobile-finishing-branch` (solo con orden del usuario), `mobiai-mobile-tdd` y `compose-ui-feel` (R12c), `mobiai-android-device` (prueba de UMP en emulador).
