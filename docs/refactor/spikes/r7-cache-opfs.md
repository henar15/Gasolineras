# R7 PR6: caché de precios en OPFS (Tarea 30c)

Implementación: `OpfsPriceCache` (`wasmJsMain`, cáscara fina de `js()` sobre la API asíncrona de OPFS en el hilo principal), formato `PriceCacheText`, fichero `"$key-v3.txt"`, TTL `StationCache.TTL_MS` (30 min), reloj inyectado. Cualquier fallo de OPFS (no disponible, contexto no seguro, escritura rechazada) se traga en JS: lectura = fallo de caché, escritura = no-op; sin aviso (como `NoPriceCache`).

Medición: Chrome estable (Playwright, `channel: chrome`), 412 px, geolocalización en Madrid (un trozo `prov-28`), servidor local `tools/serve-web.py`, perfil limpio. Tiempos = de `goto` hasta que aparece la lista. Capturas: `r7-cache-opfs-*.png`.

| Escenario | Hasta la lista | Peticiones a `EstacionesTerrestres` | Estado |
|---|---|---|---|
| Carga 1, sin caché | 2049 ms | 1 (`FiltroProvincia`, 200) | VERIFICADO |
| Carga 2, con caché | 939 ms | 0 | VERIFICADO |
| Carga 3, caché caducada (sello −31 min reescrito en OPFS) | 1307 ms | 1 (se refresca y reescribe el sello) | VERIFICADO |
| Sin OPFS (`navigator.storage.getDirectory` rechaza) | 1989 ms | 1 | VERIFICADO: la lista sale, sin error ni aviso |

- Tamaño del fichero: `prov-28-v3.txt` = 214 206 bytes (Madrid). La caché de «todas» (~12 MB parseado) no se midió: SUPUESTO que crece proporcionalmente (Base64 = 4/3 del ProtoBuf); la cuota de OPFS en Chrome es holgada, pero no se probó.
- Como `StationRepositoryImpl` hace stale-while-revalidate por trozos, con la caché vigente no se pide nada; con la caché caducada se pinta lo guardado y se refresca.
- WebKit de Playwright: `createSyncAccessHandle` no existe y `createWritable` existe pero el fichero queda con 0 bytes (VERIFICADO con una escritura de prueba). Resultado: `decode` devuelve null, cada carga es un fallo de caché (2390 ms y 2067 ms, ambas con petición), la app funciona sin errores. Safari real: SUPUESTO sin probar.
- Dos pestañas escribiendo el mismo fichero: no se probó (SUPUESTO que `createWritable` lo admite; el último gana).
