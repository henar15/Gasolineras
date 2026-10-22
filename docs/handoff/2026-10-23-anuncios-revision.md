# Traspaso: revisión de la publicidad (AdMob)

Fecha: 2026-10-22. Rama: `docs/revision-anuncios`, cortada de `origin/master` (9a48599) **sin upstream y sin `push`**, en el worktree `.claude/worktrees/anuncios`. Plan: `docs/plans/2026-10-23-anuncios-revision.md`. Documento: `docs/designs/2026-10-23-anuncios-revision.md`. Commits locales: `git log --oneline origin/master..HEAD`.

## Estado

- **Hecho, solo documentos** (sin código, sin UI, sin dependencias, sin tocar `gradle/libs.versions.toml`): el documento de revisión, los bloques **R12a–R12f** y **R10-ios-anuncios** en `docs/hoja-de-ruta.md` (con ajustes en R7, R8 y R10) y este traspaso.
- **Veredicto**: la publicidad de Android está **incompleta, no mal planteada**. Lo bueno: UMP antes de inicializar, `canRequestAds()` respetado, etiqueta «Anuncio», IDs de prueba por defecto, vistas destruidas. Lo que impide publicar: sin política de privacidad pública ni enlace en la app; consentimiento sin probar en el EEE (el comentario de `Ads.android.kt:95-96` es falso: con UMP ≥ 3.0.0 sin mensaje publicado `canRequestAds()` es `true`); un release sin `admob.properties` sale con IDs de prueba sin avisar; banner anclado «grande» dentro de contenido con scroll y a 16 dp de la barra de botones; nativos sin caducidad de 1 hora; `Ads.start` en cada `onCreate`; SDK en modo mantenimiento (**deprecado el 2027-06-30**, retirado el 2028-06-30).
- **Observaciones de R1**: el «native ad validator» es una herramienta oficial de Google (solo con anuncios de prueba) que avisa de posibles infracciones de la plantilla nativa: es **señal, no ruido**. Falta pulsar «See Issues» una vez para saber qué marca; por qué sale sobre el editor de coche no está documentado (hipótesis en el §2.2 del documento). Se apaga con `NATIVE_AD_DEBUGGER_ENABLED=false`.
- **Multiplataforma**: no existe biblioteca oficial de Google para AdMob en KMP/CMP; las de terceros son de un mantenedor y recientes (AdMob CMP exige minSdk 26 y Next-Gen; KMP-Ads y Basic-Ads son jóvenes). Recomendado: contrato en `commonMain` + puente Swift propio para iOS (0 dependencias Gradle). Web: `actual` no-op en R7; AdSense solo como R12f condicional.
- **Investigación**: cinco subagentes de solo lectura. Las notas íntegras están **fuera del repositorio**, en `side-session-notes/local_e7d1cc84-df4f-4b46-a7f4-28e60e1af671/anuncios/{A-sdk-android,B-sdk-ios,C-consentimiento-politicas,D-bibliotecas-kmp,E-web}.md` (carpeta compartida con otras sesiones). Reverifiqué yo mismo las fechas de deprecación, la clave del validador y la nota de UMP 3.0.0.

## Problemas abiertos

- **Decisiones respondidas por el usuario el 2026-10-22**: **D1 = A** (Android con anuncios reales, con «lanzar sin anuncios» como válvula si R12a–R12e no llegan a tiempo), **D2 = B** (dominio propio; el usuario compra el dominio y decide quién figura como responsable), **D3 = B** (quitar el banner de la ficha; `BannerAd` sale del contrato en R12c y R8 decide si vuelve algún formato). Registradas en el §7 del documento y en `docs/hoja-de-ruta.md`.
- **Decisiones D4–D9 pendientes por diseño** (se preguntan al empezar el bloque que las usa, de una en una, con opciones, pros y contras y recomendada, §7 del documento): D4 validador y D5 capas (R12b/R12c), D6 cuándo migrar a Next-Gen (R12d), D7 iOS (R10-ios-anuncios), D8 web (R12f), D9 público 18+ (R12e). No es un olvido: ninguna tiene efecto antes de su bloque.
- **Sin verificar** (documento §8): comportamiento de UMP en el EEE sin mensaje publicado (solo foros), qué marca el validador, si reutilizar un `NativeAd` en vistas nuevas duplica impresiones o retiene la Activity, efecto de cargar un `AdView` a 0 dp, manifiesto fusionado actual (`AD_ID`, `ACCESS_ADSERVICES_*`), si AdMob acepta `github.io` para `app-ads.txt`, cuantías de la LSSI (el BOE avisa de modificaciones dejadas sin efecto en 2025), clasificación de las coordenadas de ruta en la ficha de datos de Play, y todo lo de iOS (solo con Mac/CI/dispositivo: CMP-10437 y CMP-9250 siguen abiertos).
- **Nada de esto es asesoramiento jurídico** (consentimiento, LSSI, RGPD, identificación del responsable).
- **Contradicciones entre fuentes**: las páginas de Google sobre Next-Gen difieren en `compileSdk` (34 o 35) y AdMob CMP dice minSdk 26 donde Google dice 24; sin resolver, no afecta a la recomendación.
- **Seguridad de la investigación**: ningún subagente informó de instrucciones incrustadas en las páginas leídas.
- `AGENTS.md` §11 tiene una tabla de bloques que no incluye R12; no se ha tocado (la hoja de ruta es la fuente).
- No se ha ejecutado la app ni se ha entrado en las consolas de AdMob o Play.

## Siguiente paso exacto

1. Con orden expresa del usuario: `push` de `docs/revision-anuncios` y PR (`mobiai-create-pr`). No se ha hecho `push`, merge, PR, `rebase`, `reset` ni `stash`.
2. D1–D3 resueltas: el primer bloque es **R12a** (sitio y política; no necesita código de lógica; el usuario compra el dominio) y, en paralelo, **R12b** (contrato y consentimiento con tests; antes se pregunta D5).
3. Antes de **R12e** (consolas): que exista la ficha de Play. Antes del 2027-06-30: **R12d** (Next-Gen).

## Skills sugeridas

- `mobiai-create-pr` y `mobiai-mobile-finishing-branch` (solo con orden del usuario); `mobiai-mobile-planning`, `mobiai-mobile-tdd`, `mobiai-kmp`, `mobiai-write-tests`, `mobiai-mobile-verification` (R12b–R12d); `compose-ui-feel` (R12c); `engineering:documentation` (R12a); `mobiai-ios-build`, `mobiai-ios-device` (R10-ios-anuncios). `mobiai brain save` cuando el usuario decida D1–D9: lo duradero es el veredicto, la fecha de deprecación del SDK y que el consentimiento sin mensaje publicado no bloquea los anuncios.
