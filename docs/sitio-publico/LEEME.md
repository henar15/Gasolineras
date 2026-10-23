# Sitio público de Gasolineras

Esta carpeta es la **fuente** del futuro repositorio público del sitio (dominio propio, repositorio que solo contiene el sitio): portada, política de privacidad (`privacidad/`) y `app-ads.txt`. Nada de esto está publicado todavía.

## Qué debes aportar tú

1. **Responsable**: nombre completo (o razón social), dirección postal, correo de contacto y, si procede, NIF. Quedará público. Huecos: `[[RESPONSABLE_NOMBRE]]`, `[[RESPONSABLE_DIRECCION]]`, `[[RESPONSABLE_CORREO]]`, `[[RESPONSABLE_NIF]]`, `[[FECHA]]`.
2. **Dominio comprado** y la URL final de la política (`https://<dominio>/privacidad/`).
3. **Revisión jurídica** del texto (bases jurídicas, conservación, derechos, menores). Los huecos `[[REVISAR]]` y `[[VERIFICAR]]` marcan lo pendiente.
4. Cuando exista la cuenta de AdMob, la línea de `app-ads.txt` (R12e).

## Pasos

1. Comprar el dominio.
2. Crear un repositorio público nuevo con **solo** el contenido de esta carpeta.
3. En el repositorio: Settings → Pages → dominio propio y HTTPS obligatorio.
4. Comprobar, sin iniciar sesión, que abren `https://<dominio>/privacidad/` y `https://<dominio>/app-ads.txt`.
5. Rellenar todos los huecos. Antes de publicar, `grep -r --exclude=LEEME.md '\[\[' .` debe salir vacío.
6. Poner la URL en `LegalLinks.kt` (`PRIVACY_POLICY_URL`) y en el mensaje de AdMob (R12e).

> Nota: `app-ads.txt` lleva un hueco `[[…]]` hasta R12e (línea de AdMob); el `grep` de arriba lo marcará hasta entonces.
