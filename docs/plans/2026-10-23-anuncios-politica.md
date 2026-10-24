# Sitio público y política de privacidad · Plan de implementación (R12a)

> **Para agentes:** ejecutar con `mobiai-mobile-executing-plans-with-subagents` (un subagente por tarea, en serie; la sesión principal coordina y revisa). Las casillas se marcan al terminar cada tarea. Implementadores: `sonnet`; ediciones puramente mecánicas de documentación: `haiku`; revisiones: `sonnet`.

> **Reglas duras:** worktree propio `C:\Users\Tidop\Desktop\GasolinerasKMP\.claude\worktrees\anuncios-r12ab` (Git Bash: `/c/Users/Tidop/Desktop/GasolinerasKMP/.claude/worktrees/anuncios-r12ab`; todo comando empieza por `cd <esa ruta> &&`; la carpeta compartida `...\worktrees\GasolinerasKMP\refactor-arquitectura` **no se usa**: otras sesiones le cambian la rama), rama `docs/privacidad-publica` (cortada de `origin/master`). Gradle siempre con el candado del PC (`L="$(cygpath -u "$TEMP")/gasolineras-gradle.lock"; until mkdir "$L" 2>/dev/null; do sleep 20; done; ./gradlew <tareas> --console=plain -q 2>&1 | tail -30; rmdir "$L"`). Ficheros temporales con prefijo `r12ab-`. Solo `git add` de ficheros concretos; commits locales con prefijo de tipo, **sin** `Co-Authored-By` ni firma; sin `push`, PR ni merge. No se toca R12c–R12f ni el código de GLP.

**Objetivo:** dejar en el repositorio todo lo que se puede preparar **sin datos legales del usuario** para tener una URL pública estable con la política de privacidad corregida y un `app-ads.txt`, más el enlace a la política en Ajustes y el `README` apuntando a la copia única.

**Arquitectura:** el sitio estático vive en `docs/sitio-publico/` como **fuente** del futuro repositorio público nuevo (D2-B: dominio propio, repositorio que solo contiene el sitio). La política tiene **una sola copia** (se borran las dos actuales). Los datos del responsable y los puntos que el usuario debe decidir quedan como **huecos `[[…]]` visibles**; nada se publica en ningún servicio externo. En la app, una constante con la URL (vacía hasta que exista el dominio) gobierna un botón «Política de privacidad» en Ajustes que se oculta si no hay URL.

**Tecnología:** HTML estático sin dependencias; Compose Multiplatform (`LocalUriHandler`, ya incluido: **sin dependencias nuevas**); `kotlin.test`.

**Plataforma:** KMP (la UI mínima es de `commonMain`; iOS y web la reciben igual). Android e iOS no pueden romperse.

---

## Lo comprobado y lo supuesto (para esta política)

| Afirmación | Marca |
|---|---|
| El SDK de anuncios recoge IP (ubicación aproximada), interacciones, diagnósticos e identificadores (ID de publicidad, ID de conjunto de apps) para publicidad, analítica y prevención del fraude; cifrado TLS; el usuario puede restablecer/borrar el ID de publicidad | **VERIFICADA** (https://developers.google.com/admob/android/privacy/play-data-disclosure, leída hoy) |
| `requestConsentInfoUpdate` se pide en cada arranque; el usuario cambia su elección desde el formulario de «opciones de privacidad» | **VERIFICADA** (https://developers.google.com/admob/android/privacy) |
| En EEE/Reino Unido/Suiza hace falta CMP certificado con TCF para anuncios personalizados; el mensaje «European regulations» exige la URL de la política | **VERIFICADA** (revisión de anuncios §2.4, fuentes oficiales) |
| `AD_ID`, `ACCESS_ADSERVICES_*` y la **API Topics**: qué incluye hoy el manifiesto fusionado | **SUPUESTA** hasta mirar `merged_manifests` en R12e → la política lo dice en términos genéricos y lleva un hueco `[[VERIFICAR]]` |
| Dónde guarda UMP la decisión (almacenamiento local de la app) | **SUPUESTA** (no leído en fuente oficial hoy) → redactado genérico: «se guarda en el almacenamiento local de la app» |
| Umbral de menores en España: 14 años (LOPDGDD art. 7) | De la revisión de anuncios §4.2; el texto lleva un hueco `[[REVISAR]]` y depende de **D9** (público 18+, decidida en R12e) |
| Bases jurídicas (art. 6.1.b y 6.1.a RGPD, art. 22.2 LSSI-CE), conservación y derechos | Texto **propuesto**, no es asesoramiento jurídico; hueco `[[REVISAR]]` en cada base |

## Qué debe aportar el usuario (no se inventa nada)

1. **Responsable**: nombre completo (o razón social), dirección postal y correo de contacto, y si procede NIF; es un dato personal que quedará público. Hasta entonces, huecos `[[RESPONSABLE_NOMBRE]]`, `[[RESPONSABLE_DIRECCION]]`, `[[RESPONSABLE_CORREO]]`, `[[RESPONSABLE_NIF]]`. (Los datos que había en la política antigua se eliminan de la plantilla; siguen en el historial de git.)
2. **Dominio comprado** (D2-B) y la URL final de la política (`https://<dominio>/privacidad/`).
3. **Crear el repositorio público nuevo** del sitio (solo contiene el sitio) y activar GitHub Pages con el dominio propio (pasos en `docs/sitio-publico/LEEME.md`).
4. **Revisión jurídica** del texto (bases, conservación, derechos, menores). La sesión no la puede dar.
5. Cuando exista la cuenta de AdMob: la línea de `app-ads.txt` (R12e).

## Estructura de ficheros

| Fichero | Acción |
|---|---|
| `docs/sitio-publico/privacidad/index.html` | **Crear** (mover con `git mv` desde `docs/web-privacidad/index.html` y reescribir) |
| `docs/sitio-publico/index.html` | Crear: portada mínima con enlace a la política |
| `docs/sitio-publico/app-ads.txt` | Crear: solo comentario `#` con la línea que irá en R12e (válido y vacío de entradas) |
| `docs/sitio-publico/LEEME.md` | Crear: pasos del usuario (dominio, repo, Pages, comprobación `grep '\[\['`) |
| `docs/politica-privacidad.html` | **Borrar** (copia duplicada) |
| `README.md:136` | Modificar: enlace a la copia única |
| `shared/src/commonMain/kotlin/com/example/gasolineras/core/utils/LegalLinks.kt` | Crear |
| `shared/src/commonTest/kotlin/com/example/gasolineras/core/utils/LegalLinksTest.kt` | Crear |
| `shared/src/commonMain/composeResources/values/strings.xml` | Modificar: `settings_privacy_policy` |
| `shared/src/commonMain/kotlin/com/example/gasolineras/features/settings/ui/SettingsSheet.kt` | Modificar: botón opcional |
| `shared/src/commonMain/kotlin/com/example/gasolineras/App.kt:98-103` | Modificar: pasar la URL y abrirla |
| `docs/hoja-de-ruta.md` (R12a) | Modificar al cerrar: sub-casillas |

---

### Tarea 1: Política corregida y única (documentación)

**Files:** mover `docs/web-privacidad/index.html` → `docs/sitio-publico/privacidad/index.html`; borrar `docs/politica-privacidad.html`.

- [x] **Paso 1:** `git mv docs/web-privacidad/index.html docs/sitio-publico/privacidad/index.html` (crear el directorio antes) y `git rm docs/politica-privacidad.html` (comprobar antes con `diff` que eran idénticas: lo eran).
- [x] **Paso 2:** reescribir el HTML conservando el estilo (CSS en línea, tema claro/oscuro, `lang="es"`) con estas secciones y contenido; **todo hueco entre `[[` y `]]` y resaltado** (`<mark>`), para que no pase desapercibido:
  1. *Quién es el responsable*: `[[RESPONSABLE_NOMBRE]]`, `[[RESPONSABLE_NIF]]`, `[[RESPONSABLE_DIRECCION]]`, `[[RESPONSABLE_CORREO]]`. Fecha de la última actualización: `[[FECHA]]`.
  2. *Resumen*: sin cuentas ni servidores propios; ajustes, favoritas, coches y repostajes solo en el dispositivo; la app muestra anuncios de Google AdMob.
  3. *Qué datos se tratan, para qué, base jurídica y conservación* (tabla): ubicación aproximada/precisa (en el dispositivo, nunca a un servidor propio; base: consentimiento del permiso, art. 6.1.a/6.1.b `[[REVISAR]]`); datos locales (hasta desinstalar o borrar datos); **IP y metadatos de conexión** que reciben, al conectarse, el Ministerio (sedeaplicaciones.minetur.gob.es), el IGN (zona del mapa visible), Photon (photon.komoot.io) y OSRM (router.project-osrm.org) (texto de búsqueda y coordenadas de origen/destino solo al usar «Gasolineras en mi ruta»), y Google (publicidad); datos de publicidad (ver 5).
  4. *Servicios de terceros* con enlace a la política de cada uno donde exista (Google: policies.google.com/privacy y policies.google.com/technologies/partner-sites; los demás `[[ENLACE]]` si no se verifica).
  5. *Publicidad y consentimiento*: descripción **genérica** del mensaje de Google (UMP) en EEE, Reino Unido y Suiza: se pide consentimiento al abrir la app, se puede revocar en *Ajustes → Privacidad de anuncios* (el botón aparece solo cuando el formulario lo exige), la decisión se guarda en el almacenamiento local de la app; sin consentimiento solo anuncios limitados; qué recoge el SDK (IP/ubicación aproximada, interacciones, diagnósticos, ID de publicidad y de conjunto de apps — fuente oficial arriba); cómo restablecer o borrar el ID de publicidad en Android; `AD_ID` y API Topics en términos condicionales con `[[VERIFICAR contra el manifiesto fusionado en R12e]]`. Base: consentimiento (art. 6.1.a RGPD y art. 22.2 LSSI-CE) `[[REVISAR]]`. El texto debe poder ajustarse al «diseño de tres botones» real del mensaje publicado en R12e `[[REVISAR en R12e]]`.
  6. *Notificaciones y segundo plano* (sin cambios de fondo).
  7. *Menores*: no dirigida a menores de `[[14 / 18 — D9]]`; no recopila conscientemente datos de menores.
  8. *Tus derechos*: acceso, rectificación, supresión, oposición, limitación, portabilidad y retirada del consentimiento; cómo ejercerlos (correo del responsable) y reclamación ante la AEPD (aepd.es); aclarar que, al no haber servidores propios, el responsable no tiene datos del usuario, y que para Google se ejerce ante Google.
  9. *Cambios* en la política.
- [x] **Paso 3 (comprobación):** `grep -c '\[\[' docs/sitio-publico/privacidad/index.html` ≥ 8 y `grep -n 'henarhh14\|Henar' -r docs/sitio-publico` sin resultados. Abrir el HTML en el navegador integrado y comprobar que los huecos se ven resaltados y que el tema oscuro funciona.
- [x] **Paso 4:** commit `docs: política de privacidad única y corregida (plantilla con huecos del responsable)`; `git add` solo de los tres ficheros.

### Tarea 2: Portada, `app-ads.txt` y guía del sitio

**Files:** crear `docs/sitio-publico/index.html`, `app-ads.txt`, `LEEME.md`.

- [x] **Paso 1:** `index.html`: título «Gasolineras», una frase de descripción y enlace a `privacidad/`; mismo CSS y tema; sin huecos personales.
- [x] **Paso 2:** `app-ads.txt` con solo comentarios: `# Plantilla (R12e): sustituir por la línea de AdMob "google.com, pub-XXXXXXXXXXXXXXXX, DIRECT, f08c47fec0942fa0" cuando exista la cuenta.` Aviso: el `pub-…` es un ID real del usuario, **no se commitea hasta que él lo decida**; hoy el fichero no declara ningún vendedor. (El formato de la línea y la ubicación en la raíz son de https://support.google.com/admob/answer/9363762, VERIFICADA en la revisión; el valor `f08c47fec0942fa0` es el identificador de certificación de Google que figura en esa misma ayuda — **comprobarlo en la ayuda antes de dejar el comentario**).
- [x] **Paso 3:** `LEEME.md` (qué es la carpeta, qué aportar: lista de arriba; pasos: comprar dominio → crear repo público nuevo con solo el contenido de esta carpeta → Settings → Pages → dominio propio + HTTPS → comprobar `https://<dominio>/privacidad/` y `/app-ads.txt` sin iniciar sesión → rellenar huecos → `grep '\[\[' -r .` debe salir vacío antes de publicar → poner la URL en `LegalLinks.kt` y en el mensaje de AdMob en R12e).
- [x] **Paso 4:** commit `docs: portada, app-ads.txt y guía de publicación del sitio`.

### Tarea 3: Enlace a la política en Ajustes (TDD, UI mínima)

**Files:** `core/utils/LegalLinks.kt` (nuevo), `LegalLinksTest.kt` (nuevo), `strings.xml`, `SettingsSheet.kt`, `App.kt`.

- [x] **Paso 1: test que falla**

```kotlin
package com.example.gasolineras.core.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LegalLinksTest {

    @Test
    fun `given a blank url when resolving the privacy policy link then there is no link`() {
        // GIVEN / WHEN
        val link = privacyPolicyLink("  ")

        // THEN
        assertNull(link)
    }

    @Test
    fun `given a non https url when resolving the privacy policy link then there is no link`() {
        // GIVEN / WHEN
        val link = privacyPolicyLink("http://example.org/privacidad/")

        // THEN
        assertNull(link)
    }

    @Test
    fun `given an https url when resolving the privacy policy link then it is returned trimmed`() {
        // GIVEN / WHEN
        val link = privacyPolicyLink(" https://example.org/privacidad/ ")

        // THEN
        assertEquals("https://example.org/privacidad/", link)
    }
}
```

- [x] **Paso 2:** ejecutar `:shared:testAndroidHostTest --tests "*LegalLinksTest"`; antes, crear `LegalLinks.kt` con un esqueleto que solo compile (`const val PRIVACY_POLICY_URL = ""` y `fun privacyPolicyLink(url: String = PRIVACY_POLICY_URL): String? = null`). Debe **fallar por aserción** el test del https (`expected <https://example.org/privacidad/> but was <null>`); los otros dos pasan por casualidad.
- [x] **Paso 3: implementación mínima**

```kotlin
package com.example.gasolineras.core.utils

/**
 * Public URL of the privacy policy (the site of docs/sitio-publico, see its LEEME.md). Empty until the domain exists:
 * with no URL the settings sheet shows no link.
 */
const val PRIVACY_POLICY_URL = ""

/** [url] when it is a usable https link, null otherwise. */
fun privacyPolicyLink(url: String = PRIVACY_POLICY_URL): String? =
    url.trim().takeIf { it.startsWith("https://") }
```

- [x] **Paso 4:** recurso `settings_privacy_policy` = «Política de privacidad» en `strings.xml` (junto a `settings_ads_privacy`); en `SettingsSheet`/`SettingsSheetContent` nuevo parámetro `onPrivacyPolicy: (() -> Unit)? = null` y, **antes** del botón de anuncios, un `OutlinedButton` análogo que se pinta solo si no es null (mismo estilo, `stringResource(Res.string.settings_privacy_policy)`). En `App.kt`: `val uriHandler = LocalUriHandler.current`, `val policy = privacyPolicyLink()` y `onPrivacyPolicy = policy?.let { url -> { uriHandler.openUri(url) } }`.
- [x] **Paso 5:** tests en verde + `:shared:detekt` (sin hallazgos nuevos) + `:shared:compileKotlinIosSimulatorArm64 :shared:compileKotlinWasmJs`. Si `allWarningsAsErrors` marca algo, se corrige, no se silencia.
- [x] **Paso 6:** commit `feat: enlace a la política de privacidad en Ajustes (oculto hasta que haya URL)`.

### Tarea 4: README, hoja de ruta y cierre

- [x] **Paso 1:** `README.md:136` → `**Privacidad:** [docs/sitio-publico/privacidad](docs/sitio-publico/privacidad/index.html) (plantilla; la URL pública llegará con el dominio, R12a).` Buscar y corregir otras referencias a las rutas antiguas (`grep -rn "politica-privacidad\|web-privacidad" --include=*.md .`, excluyendo los documentos históricos de la revisión).
- [x] **Paso 2:** `docs/hoja-de-ruta.md` bloque R12a: dividir «Hecho cuando» en sub-casillas: `[x]` política única corregida y plantilla del sitio en el repositorio; `[x]` enlace en Ajustes (oculto hasta tener URL); `[ ]` **del usuario**: responsable, dominio, repositorio público, Pages, revisión jurídica, URL en `LegalLinks.kt`. La casilla principal de R12a **queda sin marcar** hasta que la URL abra sin iniciar sesión (eso no lo puede comprobar ninguna sesión sin el dominio); se anota así en el traspaso. Cambiar la rama del bloque si procede (ya es `docs/privacidad-publica`).
- [x] **Paso 3 (revisión, `sonnet`):** que revise el diff completo contra este plan y contra la lista «comprobado/supuesto» (que nada supuesto se afirme sin el hueco). Corregir lo que marque.
- [x] **Paso 4:** commit `docs: README y hoja de ruta de R12a`.

## Verificación de R12a (basta lo que toca)

`:shared:testAndroidHostTest` (línea base 472 + 3 nuevos), `:shared:detekt`, puerta de compilación de iOS de `AGENTS.md` §2 (cambió `commonMain`) y `:shared:compileKotlinWasmJs`. No se ejecuta la app (la UI es un botón oculto con URL vacía): **sin verificar en dispositivo** el aspecto del botón; queda para la primera vez que haya URL.

## Autocomprobación del plan

- Cobertura: carencias de §4.2 punto 1 → responsable (T1.1), IP de terceros (T1.3), base jurídica y conservación (T1.3), derechos (T1.8), umbral de menores (T1.7), consentimiento según el mensaje real (T1.5, con hueco hasta R12e), UMP/AdMob/`AD_ID`/Topics (T1.5), copia única (T1), enlace en la app (T3) y en el README (T4), `app-ads.txt` (T2).
- Lo que **no** se hace: publicar nada, comprar dominio, rellenar datos legales, la URL real, el `pub-…` de AdMob.

## Ajustes tras la revisión de Opus (obligatorios; prevalecen sobre lo anterior)

- **Terceros que faltan en la política (T1 paso 2, punto 3):** añadir Apple (MapKit, solo en iOS) y los enlaces externos que abre la app (OpenStreetMap y Google Maps, vía `Browser.*.kt`) con una línea condicional por plataforma y `[[VERIFICAR]]` donde no se haya leído la política del tercero.
- **TDD de `LegalLinksTest` (T3):** dos de los tres tests pasan con el esqueleto; se declaran **tests de regresión**, no rojos de TDD. El rojo real es el del https.
- **Solape con GLP:** los cambios en `strings.xml`, `App.kt`, `SettingsSheet.kt`, `README.md` y `docs/hoja-de-ruta.md` son mínimos y localizados (sin reordenar ni reformatear). Antes de integrar hay que rehacer la rama sobre `origin/master` una vez integrado GLP (con el `rebase` que autorice el usuario).
