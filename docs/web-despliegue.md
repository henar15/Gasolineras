# Publicar la web en Cloudflare Pages

Guía para publicar la primera versión web (`wasmJs`) con **Cloudflare Pages** (decisión D11/P7: se prueba con un solo proveedor y se puede cambiar después). La hace el propietario del proyecto; nada de esto se ejecuta desde el código. Última revisión de las fuentes: 2026-10-26.

Leyenda: **VERIFICADO** = leído en la documentación oficial citada en la fecha indicada; **SIN CONFIRMAR** = no verificado, hay que comprobarlo al publicar.

---

## 1. Qué se sube

La carpeta de producción que genera Gradle:

```
./gradlew :shared:wasmJsBrowserDistribution
```

Resultado: `shared/build/dist/wasmJs/productionExecutable` (unos 22 MB con los mapas de código; el fichero más grande es un `.wasm` de ~8,3 MiB). Contiene `index.html`, `shared.js`, trozos `267.js`, `569.js`, `982.js`, un `.js` con hash, tres `.wasm` con hash en el nombre, `favicon.svg`, `composeResources/` y el fichero **`_headers`**, que llega solo a esa carpeta (viene de `shared/src/wasmJsMain/resources/_headers`).

Límites del plan gratuito frente a lo que hay (VERIFICADO, https://developers.cloudflare.com/pages/platform/limits/ y https://developers.cloudflare.com/pages/get-started/direct-upload/, 2026-10-26):

| Límite | Valor | Nuestra distribución |
|---|---|---|
| Fichero más grande | 25 MiB | ~8,3 MiB: cabe |
| Ficheros por sitio | 20.000 (Git) / 1.000 (arrastrar y soltar) | ~70: cabe |
| Reglas en `_headers` | 100 (línea máx. 2.000 caracteres) | 4 reglas |
| Compilaciones | 500 al mes, máx. 20 min | solo con Git |

Los `.js.map` (mapas de código, ~4 MB) también se suben; son opcionales y exponen el código fuente de la web (que ya es público en el repositorio). Si no los quieres, bórralos de una copia de la carpeta antes de subir.

## 2. Reglas del `_headers` y por qué

Sintaxis VERIFICADA (https://developers.cloudflare.com/pages/configuration/headers/, 2026-10-26): fichero llamado `_headers` en la raíz de la salida; cada regla es una ruta y, debajo y con sangría, `Nombre: valor`; una sola `*` por ruta; si una petición coincide con varias reglas, **se suman** las cabeceras y las repetidas se unen con comas. Por eso ninguna ruta cae en dos reglas.

| Ruta | Cabecera | Motivo |
|---|---|---|
| `/*.wasm` | `Cache-Control: public, max-age=31536000, immutable` | Los tres `.wasm` llevan el hash del contenido en el nombre (`658820f7….wasm`…): un año y sin revalidar. Son ~17 MB de los ~18 MB de la primera carga. |
| `/` | `Cache-Control: no-cache` | El `index.html` no lleva hash: hay que revalidarlo para que una versión nueva llegue. |
| `/*.js` | `Cache-Control: no-cache` | `shared.js` y los trozos `267.js`, `569.js`, `982.js` no llevan hash. Se revalidan con `ETag` (Pages lo añade y responde 304 si no cambió: VERIFICADO, https://developers.cloudflare.com/pages/configuration/serving-pages/). |
| `/composeResources/*` | `Cache-Control: no-cache` | Recursos de Compose sin hash en el nombre. |

No se ponen `COOP/COEP`: la base de datos usa el VFS `opfs-sahpool`, que no los necesita (informe 19). Tampoco se fuerza `Content-Type`: Pages ya envía uno (VERIFICADO que lo envía, junto a `X-Content-Type-Options: nosniff`) pero **SIN CONFIRMAR que para `.wasm` sea `application/wasm`**; se mira en la comprobación 2. Si no lo fuera, añade al `_headers`:

```
/*.wasm
  Content-Type: application/wasm
```

(en la misma regla de `/*.wasm`, no en una regla aparte).

La sintaxis del fichero se comprobó con un analizador propio (4 reglas, ninguna ruta en dos reglas). **La prueba real de las cabeceras solo se puede hacer ya publicado**: el servidor local `tools/serve-web.py` no lee `_headers`. También **SIN CONFIRMAR** que «arrastrar y soltar» aplique el `_headers` igual que Git (la documentación dice «en el directorio de salida»; se ve en la comprobación 4).

Aviso de comportamiento (VERIFICADO, serving-pages): sin `404.html`, Pages trata el sitio como una SPA y devuelve el `index.html` para cualquier ruta que no exista. Si una ruta de un `.wasm`/`.js` estuviera mal, no verías un 404 sino HTML con código 200: en DevTools se reconoce porque el «tipo» no es el esperado.

## 3. Crear la cuenta y publicar (Direct Upload)

1. Crea una cuenta gratuita en <https://dash.cloudflare.com/sign-up> (la haces tú).
2. Construye la distribución (sección 1) y comprueba que existe `shared/build/dist/wasmJs/productionExecutable/_headers`.
3. En el panel: **Workers & Pages → Create application → Get started** en la opción de **subir ficheros** (arrastrar y soltar). Los textos exactos del panel cambian con el tiempo; la guía oficial es https://developers.cloudflare.com/pages/get-started/direct-upload/ (VERIFICADO el flujo: nombre del proyecto → arrastrar la carpeta → *Deploy site*).
4. Nombre del proyecto: da la dirección `<nombre>.pages.dev`; elige uno que no te importe que sea público.
5. Arrastra la carpeta `productionExecutable` (o un zip de su contenido, con `index.html` y `_headers` en la raíz del zip, no dentro de una subcarpeta) y pulsa **Deploy site**.
6. Abre `https://<nombre>.pages.dev` y haz las comprobaciones de la sección 4.

Nuevas versiones: **Create a new deployment** en el proyecto y vuelve a arrastrar la carpeta. Un proyecto de Direct Upload **no se puede convertir luego a Git** (VERIFICADO): para despliegues automáticos habría que crear otro proyecto.

### Alternativa: conectar el repositorio (no recomendada ahora)

Cloudflare compila en su propia imagen (v3, VERIFICADO https://developers.cloudflare.com/pages/configuration/build-image/): trae Node 22.16, Go, Python, Ruby, Bun… pero **no documenta Java ni Gradle**; la compilación de este proyecto necesita JDK y Gradle, por lo que probablemente fallaría (**SIN CONFIRMAR**, habría que probar con un `JAVA_HOME` descargado en el script de build, frágil y lento; el límite de 20 min de la compilación y el descargar Kotlin/Gradle en cada build lo empeoran). Si más adelante se quiere automatizar, lo razonable es compilar en un workflow de GitHub Actions y subir la carpeta (eso exigiría credenciales de Cloudflare en los secretos del repositorio: decisión aparte, no se hace ahora).

## 4. Lista de comprobaciones en el sitio publicado

Sustituye `URL` por `https://<nombre>.pages.dev` y `HASH` por el nombre real de un `.wasm` (míralo en DevTools → Network, filtro `wasm`). Se puede hacer con DevTools (F12 → Network → clic en la petición → Headers) o con `curl`.

1. **HTTPS.** La dirección empieza por `https://` y no hay avisos de contenido mixto en la consola. (OPFS exige contexto seguro.)
2. **Tipo del `.wasm`.** `curl -sI URL/HASH.wasm | grep -i content-type` → debe ser `application/wasm`. Si no: añade la regla `Content-Type` de la sección 2 y vuelve a publicar.
3. **Compresión.** `curl -sI -H "Accept-Encoding: br, gzip, zstd" URL/HASH.wasm | grep -i -E "content-encoding|content-length"`. Vale `br`, `gzip` o `zstd`. La documentación de Cloudflare (VERIFICADO, https://developers.cloudflare.com/speed/optimization/content/compression/) incluye `application/wasm`, JS y HTML entre los tipos comprimidos y dice que el plan gratuito usa Zstandard por defecto; **SIN CONFIRMAR que eso valga igual para Pages**. En DevTools compara «Size» (transferido) con «Content size»: el `.wasm` de 8,3 MiB debería transferirse bastante más pequeño.
4. **Caché.** `curl -sI URL/HASH.wasm | grep -i cache-control` → `public, max-age=31536000, immutable`. `curl -sI URL/ | grep -i cache-control` y `curl -sI URL/shared.js | grep -i cache-control` → `no-cache` (si en vez de eso sale `public, max-age=0, must-revalidate`, es el valor por defecto de Pages y también vale; significa que el `_headers` no se aplicó, anótalo). Además `curl -sI URL/ | grep -i etag`, y repite con `-H 'If-None-Match: <etag>'` para ver un `304`.
5. **OPFS operativo.** Abre la app, ve a favoritas y crea una; recarga la página: sigue ahí. Abre una **segunda pestaña** con la misma URL: debe mostrar el aviso de que solo una pestaña puede abrir la base (diseño del informe 19). Cierra la primera y recarga la segunda: ya funciona.
6. **Sin datos del usuario hacia fuera.** DevTools → Network, recarga con la caché desactivada y usa la app (buscar, favoritas, ruta). Los únicos dominios distintos al propio deben ser el del Ministerio (datos de precios), Photon (búsqueda de lugares) y OSRM (rutas). Nada de analítica ni terceros. Las peticiones a Photon/OSRM llevan el texto buscado y las coordenadas de la ruta: es el comportamiento esperado.
7. **Ruta Madrid–Toledo y «Cómo llegar».** Calcula una ruta de Madrid a Toledo: aparece el trazado y las gasolineras de la ruta con el coste real. Pulsa «Cómo llegar» en una estación: abre el mapa externo con las coordenadas correctas.
8. **Primera carga.** En DevTools → Network, con «Disable cache» desactivado, una segunda visita debe pedir los `.wasm` desde la caché del disco («disk cache») y solo revalidar `index.html` y los `.js`.

### Si algo falla

- *El `.wasm` no se carga / «Incorrect response MIME type»*: añade la regla de `Content-Type` (comprobación 2).
- *La app se queda en «Cargando gasolineras…»*: consola de DevTools. Una ruta mal escrita devuelve `index.html` con 200 (SPA de Pages); mira el tipo de la petición fallida.
- *Las cabeceras no aparecen*: confirma que `_headers` está en la raíz de lo subido (si subiste un zip, no dentro de una subcarpeta), que no tiene BOM ni sangrías con caracteres raros y que han pasado unos minutos desde el despliegue. Si sigue sin aplicarse con arrastrar y soltar, anótalo: se prueba con Wrangler o con otro proveedor (D11 permite cambiar).
- *Versión antigua tras publicar*: recarga forzada (Ctrl+F5). Si ocurre con frecuencia, revisa que no haya reglas de caché propias en un dominio personalizado (VERIFICADO: Cloudflare lo desaconseja, serving-pages).
- *No funciona OPFS*: comprueba HTTPS (comprobación 1) y que no estés en modo privado del navegador.

## 5. Comparación de proveedores (corta)

| | Cloudflare Pages | Vercel | Netlify |
|---|---|---|---|
| Plan gratuito | Sí. Ficheros ≤ 25 MiB, ≤ 20.000 ficheros, 100 reglas `_headers` (VERIFICADO 2026-10-26) | Hobby gratuito | Gratuito por créditos (300 al mes; 20 por GB transferido) |
| Uso comercial en el plan gratuito | **SIN CONFIRMAR** (la página de límites no lo menciona; hay que leer los términos) | **No**: Hobby es solo uso no comercial y cita anunciar productos/AdSense como comercial | **SIN CONFIRMAR** |
| Cabeceras propias | `_headers` (este proyecto ya lo trae) | `vercel.json` | `_headers` o `netlify.toml` |
| Publicar sin Git | Arrastrar carpeta (hasta 1.000 ficheros) | CLI | Arrastrar carpeta |

Los datos de Vercel y Netlify los aportó el coordinador y no se han vuelto a verificar aquí. **El uso comercial importa**: los anuncios llegarán al final del desarrollo, así que antes de ponerlos hay que leer los términos del proveedor elegido (o pasar a un plan de pago / cambiar de proveedor). Nada de eso bloquea probar ahora.

## 6. Lo que queda para el final

- **Dominio propio**: se compra y se enlaza cuando la web esté cerrada; mientras, vale `*.pages.dev`.
- **Anuncios y trámite legal** (consentimiento, política de privacidad, avisos legales, condiciones de uso comercial del proveedor): al final del desarrollo, junto al cambio de paquete y `applicationId`.

Esta guía no contiene claves, tokens ni credenciales: no las pegues en el repositorio.
