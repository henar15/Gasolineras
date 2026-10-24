# Compartir en web con respaldo de portapapeles (R5-D6, R7 Tarea 18, 2026-10-24)

> Plan: `docs/plans/2026-10-24-web-primera-version.md`, Tarea 18. Parada P4 respondida: **B** (copiar y avisar).
>
> **Etiquetas**: **VERIFICADO** = ejecutado; **DOCUMENTADO** = leído en el código publicado; **SUPUESTO** = deducido sin comprobar.

## 1. ¿Sirve `LocalClipboard` en `wasmJs` con CMP 1.12.2? (18.1)

- **DOCUMENTADO**: `PlatformClipboard.web.kt` (rama `jb-main` de `compose-multiplatform-core`, no la etiqueta 1.12.2) lee `window.navigator.clipboard`, usa `clipboard.write`/`ClipboardItem` si existen y cae a `writeText` para texto plano (Firefox anterior al 127).
- **SUPUESTO**: no se pudo leer `Clipboard.setClipEntry`, `ClipEntry` ni cómo se crea uno de texto en web (si hay `withPlainText`, si es experimental, si exige activación del usuario). Tampoco se localizó la etiqueta exacta de la 1.12.2.
- **Decisión**: no se puede afirmar que el camino exista y no sea interno, así que se usa la **rama 18.4-B**: `navigator.clipboard.writeText` directamente en `Share.wasmJs.kt`, sin API experimental de Compose. Reabrir si más adelante se unifica el portapapeles con `LocalClipboard`.

## 2. Resultado

- `rememberShare(onCopy: () -> Unit = {})` en el contrato; Android e iOS ignoran `onCopy` (siempre hay hoja de compartir).
- Web: Web Share si existe; si no, `navigator.clipboard.writeText` y `onCopy()` al resolverse; los rechazos (hoja cerrada, copia denegada) se capturan y no avisan.
- La ficha (`DetailScreen`, `StationDetailScreen`) muestra «Copiado al portapapeles» en su `SnackbarHost`.
- **Desviación de nombre**: el plan decía `onCopied`/`onShareCopied`; compose-rules (`ParameterNaming`) exige presente en lambdas de composables, así que son `onCopy`/`onShareCopy`.
- **No verificado en navegador**: la prueba manual es la Tarea 19.1.
