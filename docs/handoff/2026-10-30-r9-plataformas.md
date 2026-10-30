# Traspaso R9-3 · plataformas (`feat/ingles-plataformas`)

## Estado
Terminada y comprobada hasta donde se puede en la nube. Plan: `docs/plans/2026-10-30-ingles.md`. Sale de la rama de R9-2 (#61 sin fusionar): al fusionarla hay que reiniciar esta rama desde `master` y abrir la PR.

Puerta de `AGENTS.md` §2 en verde: tests de host ×3, `detekt`, la puerta iOS, `assembleDebug` (valida manifiesto y recursos nuevos), tests web y distribución web.

## Hecho
- **Android**:
  - `androidApp/src/main/res/values-en/strings.xml`: widget y atajo.
  - `res/xml/locales_config.xml` (`es`, `en`) y `android:localeConfig` en el manifiesto, para que el sistema (Android 13+) ofrezca el idioma por app.
  - **El nombre de la app («Gasolineras») no se traduce**: es el nombre propio y está en el manifiesto y en el widget.
- **iOS**: `CFBundleLocalizations` (`es`, `en`) en `Info.plist`; `es.lproj` y `en.lproj` con `InfoPlist.strings` para el aviso de ubicación (el valor del plist queda de reserva); `es` en `knownRegions` del proyecto. Los ficheros se incluyen solos (el grupo es sincronizado con el sistema de ficheros).
- **Web** (`index.html`): con un navegador en inglés cambian el `lang`, la descripción y el texto de carga antes de que Compose pinte; el `<noscript>` es bilingüe.
- **`StringResourcesTest`**: ahora también compara los recursos de `androidApp` (rojo visto antes de crear `values-en`); `androidApp/src/main/res` es entrada de la tarea de test.
- **Playwright** (`tools/web-checks/r9-ingles.mjs`): añade la comprobación de `<html lang>`; `en-US` 9 PASS y `es-ES` sin cambios.

## Abierto (pruebas tuyas, en dispositivo)
- **Android real**: cambiar el idioma de la app en Ajustes del sistema; el widget (frases y voz) y la notificación de alertas en inglés.
- **iOS real** (`.ipa` de CI): el aviso de ubicación en inglés y en español. **No se ha podido compilar el proyecto de Xcode en la nube**: el `Info.plist` y los `.strings` solo se han validado como ficheros.
- Revisión de las traducciones (R9-2) y las pantallas de Garaje, Repostajes, Ruta, Favoritas y Ajustes en inglés.
- Sigue en español el sitio público (`docs/sitio-publico`) y la política de privacidad: fuera de alcance de R9.

## Siguiente
Con R9 cerrado, el siguiente bloque sin aparcar de `docs/hoja-de-ruta.md` es R10 (piezas de plataforma; empieza por el spike de MapLibre y necesita tu aprobación de bibliotecas) o R11 (tests de UI y capturas). R12 y R10-ios-anuncios siguen aparcados hasta el final.
