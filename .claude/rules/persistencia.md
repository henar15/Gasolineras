---
paths:
  - "shared/src/**/data/**"
  - "shared/src/**/core/database/**"
  - "shared/src/**/core/settings/**"
  - "shared/src/**/core/di/**"
  - "shared/sqlite-web-worker/**"
  - "shared/schemas/**"
---

# Persistencia e inyección de dependencias (AGENTS.md §5)

- **Contrato primero**: la UI y el dominio solo conocen interfaces de repositorio (devuelven `Flow` y lanzan `AppError`). Eso es lo que deja la web preparada.
- **Datos de usuario** (perfiles de coche, favoritas con umbral de alerta, repostajes): Room 3 (`core/database/AppDatabase`; entidades, DAO y repositorios en `features/<f>/data/`). Esquemas exportados en `shared/schemas/`; pruebas de Room en `androidHostTest` (base en memoria).
- **Controlador por plataforma**, fijado en `platformModule`; `commonMain` no conoce ni el controlador ni el dispatcher:
    - Android e iOS: `BundledSQLiteDriver` con `Dispatchers.IO` (fichero `gasolineras.db` en `AppDirectories.settings`).
    - Web: `WebWorkerSQLiteDriver` (fichero `gasolineras.db` en OPFS a través del worker `shared/sqlite-web-worker`, VFS `opfs-sahpool`). Sin COOP/COEP, **una sola pestaña** puede abrir la base: la segunda lo sabe por Web Locks (`StorageOwnership`, `WebStorageOwnership`) y el banner de la raíz lo dice sin «Reintentar». Exige HTTPS.
- **Lecturas**: `Flow` que no lanzan. El operador `reading()` registra el fallo, ofrece un valor de reserva si aún no había ninguno y **espera un reintento** en vez de terminar; la app no se cae. Cada recogida que falla se anota en `ReadFailureMonitor` (puerto de dominio `StorageReads`) y un único banner de la raíz (`StorageBannerViewModel`, `StorageReadBanner` en `App.kt`) avisa con «Reintentar», que vuelve a leer en todos los consumidores a la vez. Los repositorios reciben el monitor por constructor.
- **Escrituras**: `suspend`, lanzan `AppError.StorageFailure`. Las operaciones que antes eran dos escrituras (crear + activar, guardar + activar) son **una sola transacción en el contrato**: Room emite en cada transacción confirmada y un estado intermedio rompería a quien sigue el perfil activo.
- **Ajustes** (tema, alto contraste): DataStore Preferences detrás de `UserPreferencesRepository` (fichero en Android e iOS, `WebLocalStorage` en web). En Android e iOS, una única lectura bloqueante al arrancar, en el punto de entrada de cada plataforma, para que el primer fotograma salga con el tema correcto. **En web no se puede bloquear**: el primer fotograma usa los valores por defecto y la lectura real llega de forma asíncrona (`runBlockingAtStartup(default, block)` y el parámetro `startupRead` del repositorio); `index.html` pinta el fondo del tema del sistema para que no haya destello blanco.
- **Caché de precios**: detrás de la interfaz `PriceCache`, enlazada en el `platformModule` de cada plataforma. En Android e iOS, `StationCache`: ficheros descartables (ProtoBuf), con TTL y versión en el nombre; se puede borrar sin consecuencias. En web, `OpfsPriceCache` (texto con Base64 en OPFS; si OPFS falla degrada a sin caché, como `NoPriceCache`).
- **Sin usuarios, sin migraciones**: se puede cambiar cualquier formato de datos sin compatibilidad hacia atrás; se desinstala y reinstala la app. Con Room, un cambio de esquema sin subir la versión falla al abrir la base: **solo en desarrollo** se usa `fallbackToDestructiveMigration(dropAllTables = true)` y se exportan los esquemas. **Antes de una release se quita ese fallback, se introducen versionado y migraciones de esquema y se avisa al usuario** (en `IoTInventoryApp` está prohibido porque ya publicó).
- **Koin**: un módulo por funcionalidad en `core/di/modules` y un `platformModule`; ViewModels con `viewModelOf(::X)`. El **plugin de compilador de Koin** valida el grafo en compilación (también en iOS) **solo si el punto de entrada (`initKoin`, con `startKoin`) está en `commonMain` del mismo módulo `:shared`**; con una dependencia ausente el build falla con `KOIN-D001`. Además, un test de `androidHostTest` ejecuta `verify()` (solo JVM; con `@OptIn(KoinExperimentalAPI::class)`).
