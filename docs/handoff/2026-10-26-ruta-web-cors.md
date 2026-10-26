# Traspaso · Ruta en Firefox y WebKit (`fix/ruta-web-cors`)

Rama cortada de `origin/master` (`1514227`). Sin `push`. Commits: `9a42cb8` sin `User-Agent` en web · `61404a0` el fallo de red se muestra con «Reintentar» · `7948966` detekt · `eaa2104` capturas · este traspaso.

## Causas (dos, con evidencia en Firefox 157)
1. **CORS:** `RoutesApi` enviaba `User-Agent`; el preflight de OSRM solo admite `X-Requested-With` y `Content-Type`. Arreglo: `ClientIdentity(userAgent: String?)` enlazado en cada `platformModule` (Android e iOS con su valor, web `null`; nunca datos personales).
2. **Pantalla muda:** el motor Js de Ktor lanza un `kotlin.Error` («Fail to fetch») que ningún `catch (e: Exception)` ve; la corrutina moría y la pantalla se quedaba en «Planifica tu ruta». Arreglo: un interceptor de `HttpSend` traduce exactamente `kotlin.Error` a `IOException` (`AppError.NetworkUnavailable`); otros `Error` siguen propagándose. Afectaba a toda llamada de red en web. Además, la búsqueda de sitios ya no traga el fallo: `RouteUiState.searchError` y `SearchRetryClicked`.

## Verificado
Host **606**, navegador **550**, detekt, iOS, `assembleDebug`, `compileKotlinWasmJs` y distribución en verde (tests de host y detekt repetidos al final). Madrid → Toledo en Chromium, Firefox y WebKit; con Photon u OSRM bloqueados sale el error con «Reintentar» y reintentar funciona (`r7-ruta-cors-*`).

## Sin verificar
Android e iOS en dispositivo (solo compilan: que el `User-Agent` nativo llegue a Photon/OSRM); Photon en WebKit sin `User-Agent` medido por separado. WebKit de Playwright sigue sin OPFS (aviso de almacenamiento, conocido).
