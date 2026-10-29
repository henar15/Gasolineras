# Decisions

<!--
Architecture decisions specific to this project.
Append entries with: mobiai brain save decision (coming in Phase 2).
Each entry should record: title, status (active|deprecated), platform,
area, date, decision, reason, files.
-->

## Un unico modulo composeApp con KMP + com.android.application (AGP 9 en modo legado)

- id: un-unico-modulo-composeapp-con-kmp-com-android-application-a-20261019-102552
- type: architecture_decision
- status: temporary
- platform: kmp
- area: build
- date: 2026-10-19
- review_after: 2026-12-31

Estado al 2026-10-19: un solo modulo :composeApp mezcla commonMain/androidMain/iosMain y la app Android. Funciona con android.builtInKotlin=false y android.newDsl=false. AGP 9 hace incompatible el plugin KMP con com.android.application/library en el mismo modulo; la guia oficial exige extraer :androidApp y usar com.android.kotlin.multiplatform.library en el modulo compartido. Temporal: se resuelve en el refactor de arquitectura (rama refactor/arquitectura-kmp).

### Files
- composeApp/build.gradle.kts
- gradle.properties

## MVVM + StateFlow, ViewModels construidos a mano con viewModel{} y DI manual

- id: mvvm-stateflow-viewmodels-construidos-a-mano-con-viewmodel-y-20261019-102553
- type: architecture_decision
- status: active
- platform: shared
- area: architecture
- date: 2026-10-19

Estado al 2026-10-19: ViewModels (GasolinerasViewModel, RutaViewModel, GlpViewModel, FavoritasViewModel, AjustesViewModel) exponen StateFlow. App.kt crea una clase privada Dependencias (HttpClient, repositorios) con remember{} y la pasa por parametros a las pantallas. Un GasolinerasViewModel compartido entre lista y detalle. Sin framework de DI. Problema: App.kt (507 lineas) es raiz de composicion, navegacion y logica; varias pantallas reciben repositorios directamente (FavoritasRepositorio, HistoricoRepository).

### Files
- composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt

## Persistencia en ficheros con kotlinx-io (JSON, clave=valor, ProtoBuf); sin base de datos

- id: persistencia-en-ficheros-con-kotlinx-io-json-clave-valor-pro-20261019-102553
- type: architecture_decision
- status: active
- platform: shared
- area: persistence
- date: 2026-10-19

Estado al 2026-10-19: perfiles.json (escritura atomica via expect/actual moverReemplazando), favoritas.json y repostajes.json (ListaPersistente), ajustes.txt (clave=valor), cache de precios en ProtoBuf con TTL 30 min. Dos carpetas: cacheDir (descartable) y ajustesDir (usuario). Lectura sincrona en el arranque. SystemFileSystem de kotlinx-io no existe en wasmJs: para web hace falta abstraer la persistencia detras de interfaces.

### Files
- composeApp/src/commonMain/kotlin/com/example/gasolineras/data/local

## Red con Ktor 3 (OkHttp/Darwin); respuestas parseadas como String en el repositorio

- id: red-con-ktor-3-okhttp-darwin-respuestas-parseadas-como-strin-20261019-102553
- type: architecture_decision
- status: active
- platform: shared
- area: networking
- date: 2026-10-19

Estado al 2026-10-19: GasolineraApi devuelve bodyAsText() y el repositorio parsea con kotlinx-serialization. APIs: Minetur (precios, ~12 MB sin gzip), Photon (lugares) y OSRM (rutas), estas dos publicas sin clave. HttpClient con expectSuccess=true y timeouts de 90 s. No hay tipo de error de dominio: se usa runCatching/Result y e.message llega a la UI.

### Files
- composeApp/src/commonMain/kotlin/com/example/gasolineras/data/remote

## Navigation Compose 2.x con rutas string; plataforma via expect/actual composables

- id: navigation-compose-2-x-con-rutas-string-plataforma-via-expec-20261019-102553
- type: architecture_decision
- status: active
- platform: shared
- area: navigation
- date: 2026-10-19

Estado al 2026-10-19: org.jetbrains.androidx.navigation:navigation-compose 2.9.2 con constantes de ruta string. Lo especifico de plataforma (ubicacion, mapas, anuncios, alertas, atras, compartir) son expect fun @Composable rememberX(). Android: osmdroid, AdMob/UMP, WorkManager, Glance (widget); iOS: CoreLocation y MapKit sin verificar en Mac. CMP 1.12.x trae Navigation 2.10 y Navigation3 1.2 (rc).

### Files
- composeApp/src/commonMain/kotlin/com/example/gasolineras/App.kt
- composeApp/src/commonMain/kotlin/com/example/gasolineras/platform/Plataforma.kt

## Violaciones de capas detectadas en el analisis de arquitectura

- id: violaciones-de-capas-detectadas-en-el-analisis-de-arquitectu-20261019-102553
- type: architecture_decision
- status: active
- platform: shared
- area: architecture
- date: 2026-10-19

2026-10-19: (1) domain/model/Perfil.kt importa ui.list.Filtros, Orden y RADIO_POR_DEFECTO_KM; (2) data/local/PerfilesRepositorio importa ui.list.Orden y platform.moverReemplazando; (3) 15 ficheros de ui importan data directamente; (4) GasolinerasViewModel (597 lineas) mezcla filtrado, ordenacion, descarga, perfiles y ubicacion; construirUiState es logica de dominio dentro de ui; (5) GasolinerasScreen.kt 1719 lineas; (6) el worker de alertas Android construye su propio HttpClient y repositorio fuera de App; (7) errores: 25 runCatching/catch ad hoc y mensajes de excepcion mostrados al usuario. Base de tests: 117 tests commonTest en verde, sin tests de ViewModel ni UI.

### Files
- composeApp/src/commonMain/kotlin/com/example/gasolineras/domain/model/Perfil.kt
- composeApp/src/commonMain/kotlin/com/example/gasolineras/data/local/PerfilesRepositorio.kt

## Estrategia de ramas del refactor: rama propia desde origin/master

- id: estrategia-de-ramas-del-refactor-rama-propia-desde-origin-ma-20261019-103322
- type: architecture_decision
- status: active
- platform: kmp
- area: workflow
- date: 2026-10-19

2026-10-19: monolith-cottontail ya esta mergeada en origin/master (PR #2, bfe0015). El refactor vive en refactor/arquitectura-kmp (worktree refactor-arquitectura), basada en origin/master. No se trabaja en monolith-cottontail. Decision del usuario. Sin push ni PR hasta que lo pida.

## D2: modulos Gradle = :androidApp + :composeApp con paquetes por feature y test de arquitectura

- id: d2-modulos-gradle-androidapp-composeapp-con-paquetes-por-fea-20261019-103728
- type: architecture_decision
- status: active
- platform: kmp
- area: architecture
- date: 2026-10-19

2026-10-19, decision del usuario (opcion A del grill-me). :androidApp (com.android.application, entrada Android, manifest, widget, worker) + :composeApp (com.android.kotlin.multiplatform.library; commonMain/androidMain/iosMain) con vertical slices como paquetes, no como modulos Gradle. Los limites de capa (domain no depende de ui/data/platform; data no depende de ui) se hacen cumplir con un test de arquitectura (p. ej. Konsist). Descartados: :shared extra (B) y un modulo por feature (C); reevaluar si el proyecto crece mucho. Pendiente de la AGP 9 migration: namespace distinto entre app y libreria, androidRuntimeClasspath en vez de debugImplementation.

## D3: DI con Koin 4.2.x, un modulo por funcionalidad y test de verificacion del grafo

- id: d3-di-con-koin-4-2-x-un-modulo-por-funcionalidad-y-test-de-v-20261019-103956
- type: architecture_decision
- status: active
- platform: kmp
- area: dependency_injection
- date: 2026-10-19

2026-10-19, decision del usuario (opcion B del grill-me; primero marco A y luego aclaro que queria Koin). Koin en commonMain, un modulo Koin por vertical slice, y un test que verifica el grafo (cubre lo que no se puede ejecutar en iOS desde Windows). Motivo del riesgo: Koin resuelve en tiempo de ejecucion, una dependencia que falte rompe el arranque. Descartados: DI manual (A) y Metro (C, plugin de compilador sin verificar con Kotlin 2.4.21). Pendiente: comprobar si el plugin de compilador de Koin valida el grafo al compilar y como se integra con CMP/ViewModel.

## D3 detalle: Koin Compiler Plugin >= 1.2.1 valida el grafo al compilar

- id: d3-detalle-koin-compiler-plugin-1-2-1-valida-el-grafo-al-com-20261019-104024
- type: architecture_decision
- status: active
- platform: kmp
- area: dependency_injection
- date: 2026-10-19

2026-10-19, fuente: docs de Koin (compiler-plugin). Koin 4.2.2 + Koin Compiler Plugin 1.2.1: compileSafety por defecto valida el grafo en build (error KOIN-D001), tambien para el DSL clasico (singleOf/get) una vez aplicado. Kotlin 2.4.20 exige plugin >= 1.2.1 (1.2.0 falla con NoSuchMethodError). El repo usa Kotlin 2.4.21: no esta en la lista verificada, el plugin avisa y sigue; comprobar en la fase de DI. El procesador KSP de Koin Annotations esta deprecado: no usarlo. Un binding registrado desde Swift (Koin.declare) si falla en ejecucion. Se aplica el plugin una vez en el modulo compartido.

## D4: Navigation 3 (JetBrains navigation3-ui 1.1.x) con rutas @Serializable NavKey

- id: d4-navigation-3-jetbrains-navigation3-ui-1-1-x-con-rutas-ser-20261019-104123
- type: architecture_decision
- status: active
- platform: kmp
- area: navigation
- date: 2026-10-19

2026-10-19, decision del usuario (opcion B del grill-me). Sustituye a Navigation Compose 2.9.2 con rutas string, que ademas rompe iOS (SavedState.getString/getBoolean). Back stack propio, rutas @Serializable : NavKey registradas con SavedStateConfiguration/SerializersModule (obligatorio en iOS), escenas adaptativas en lugar de DosPaneles a mano. Descartados: Nav2 con rutas tipadas (A, parche que se rehace) y navegacion propia (C). Riesgos a verificar antes de planificar: shared element transitions del detalle y gesto de atras en iOS; adaptive-navigation3 esta en beta.

## D5: errores con tipo propio Resultado<T, E> y AppError sealed en domain

- id: d5-errores-con-tipo-propio-resultado-t-e-y-apperror-sealed-e-20261019-104309
- type: architecture_decision
- status: active
- platform: shared
- area: error_handling
- date: 2026-10-19

2026-10-19, decision del usuario (opcion B del grill-me). domain define sealed interface AppError (SinConexion, Timeout, Servidor(codigo), DatosInvalidos, Almacenamiento, Ubicacion, ...) y Resultado<T, E : AppError> (Ok/Fallo, unas 40 lineas, sin dependencias). La capa data traduce excepciones con un unico llamadaSegura {} que SIEMPRE reenvia CancellationException. domain no contiene textos: ui resuelve el mensaje con recursos (prepara i18n y web). Motivo: hoy hay 25 runCatching/catch, e.message llega al usuario y runCatching sobre funciones suspend (GlpViewModel, FavoritasViewModel) se traga CancellationException. Descartados: Result stdlib + excepciones (A) y kotlin-result/Arrow (C). Reevaluar kotlin-result si hacen falta muchos operadores.

## D4 verificacion: Nav3 shared transitions documentadas; gesto atras iOS pendiente de prueba

- id: d4-verificacion-nav3-shared-transitions-documentadas-gesto-a-20261019-104309
- type: architecture_decision
- status: temporary
- platform: kmp
- area: navigation
- date: 2026-10-19
- review_after: 2026-12-31

2026-10-19. NavDisplay admite sharedTransitionScope (envolver en SharedTransitionLayout) y transicion por entrada con metadata (TransitionKey, PopTransitionKey, PredictivePopTransitionKey); la doc leida es la de Android, la paridad en el port multiplataforma no esta confirmada. Gesto de atras de iOS sin confirmar para NavDisplay (las betas de CMP 1.12 mencionan arreglos del gesto UIKit). PredictiveBackHandler esta deprecado en CMP 1.10.3 en favor de NavigationBackHandler (navigationevent). Accion: spike corto al empezar la fase de navegacion; probar en Mac cuando haya uno.

## Convencion: todo lo referente al codigo en ingles (incluye renombrar el dominio actual)

- id: convencion-todo-lo-referente-al-codigo-en-ingles-incluye-ren-20261019-104354
- type: architecture_decision
- status: active
- platform: shared
- area: conventions
- date: 2026-10-19

2026-10-19, indicacion del usuario durante el grill-me. Identificadores, paquetes, ficheros, comentarios/KDoc y nombres de tests en ingles; textos de usuario en espanol en recursos. Consecuencias: (1) los nombres decididos antes pasan a ingles: Resultado<T,E> -> Outcome<T, E : AppError>, llamadaSegura -> safeCall, errores SinConexion/Servidor/DatosInvalidos/Almacenamiento/Ubicacion -> NoConnection/Server/InvalidData/Storage/Location; (2) el renombrado del dominio (Gasolinera, Combustible, PerfilCoche, Repostaje, Favorita, Vehiculo, Orden...) afecta a datos persistidos: preservar con @SerialName las propiedades y los valores de enums guardados en perfiles.json, favoritas.json, repostajes.json, claves de ajustes.txt y la cache ProtoBuf (versionada -v3), y mantener ids de WorkManager (alertas-precio), canales de notificacion y acciones de intent/shortcuts; (3) test de compatibilidad con JSON antiguo antes de renombrar. Alcance en commits y documentacion: por confirmar.

## D6: MVVM por defecto, MVI ligero en Explorar y Ruta, logica extraida a clases

- id: d6-mvvm-por-defecto-mvi-ligero-en-explorar-y-ruta-logica-ext-20261019-104455
- type: architecture_decision
- status: active
- platform: shared
- area: presentation
- date: 2026-10-19

2026-10-19, decision del usuario (opcion C del grill-me). MVVM con StateFlow<UiState> por defecto (Ajustes, Favoritas, GLP, Repostajes...). MVI ligero (Action sealed + onAction unico) solo si hay >~8 acciones o estado derivado de >=3 fuentes: hoy Explorar y Ruta. La logica sale de los ViewModels a clases normales y testeables: construirUiState -> caso de uso puro de dominio (filtrar, ordenar, coste real, ahorro); sugerencias y lugares del buscador, sincronizacion de perfil y estado de ubicacion -> clases propias; el ViewModel solo coordina. State hoisting: cada pantalla = contenedor con estado (obtiene el ViewModel) + contenido sin estado (solo datos y callbacks). Eventos puntuales como estado consumible, no como canal. El criterio de eleccion MVVM/MVI va en AGENTS.md.

## Requisito: componentizar la UI (sin monolitos, componentes reutilizables)

- id: requisito-componentizar-la-ui-sin-monolitos-componentes-reut-20261019-104532
- type: architecture_decision
- status: active
- platform: shared
- area: ui_components
- date: 2026-10-19

2026-10-19, indicacion del usuario durante el grill-me. Medido: GasolinerasScreen 1719 lineas con 17 composables en un fichero y firma de ~20 parametros (recibe ViewModel y repositorios Favoritas/Historico); ContenidoDetalleGasolinera 729, RutaScreen 643, MiCocheScreen 498, FavoritasScreen 461, EditorPerfilScreen 432, GlpScreen 429. Ya hay ui/componentes (BotonesConectados, BottomSheet3Anclajes, ChipCombustible, LogoMarca, MenuFabExpressive, Pantalla, Precio...), usados por 2-7 ficheros. Regla propuesta (por cerrar en el grill-me, D8): contenedor con estado + contenido sin estado por pantalla; un componente que usan >=2 funcionalidades sube a un design system compartido, el resto vive en su feature; limite orientativo de tamano por fichero/composable; previews. Los componentes no reciben ViewModels ni repositorios.

## D7 investigacion de persistencia: Room 3 estable, DataStore web en 1.3, SQLDelight 2.4.1

- id: d7-investigacion-de-persistencia-room-3-estable-datastore-we-20261019-105126
- type: architecture_decision
- status: temporary
- platform: shared
- area: persistence
- date: 2026-10-19
- review_after: 2026-12-31

2026-10-19. Hechos verificados (detalle y fuentes en docs/refactor/01-investigacion-persistencia.md): Room 3.0.3 estable (2026-09-09), targets Android/iOS/JVM/JS/WasmJS, solo KSP, web sin worker por defecto; DataStore 1.2.1 estable y 1.3.0-rc01 con web (localStorage/session/OPFS), la doc de KMP solo da soporte oficial a Preferences DataStore; SQLDelight 2.4.1 activo, compatible AGP 9 desde 2.3.2; Multiplatform Settings sin push desde 2025-09; KStore Beta pero casi 1:1 con el modelo actual. Corrige un planteamiento erroneo previo de D7 (Room en alpha, DataStore sin web). Riesgo abierto: KSP + com.android.kotlin.multiplatform.library (google/ksp#2476 abierto; KSP 2.3.12 actual) exige spike antes de elegir Room. Decision de D7 pendiente del usuario.

### Files
- docs/refactor/01-investigacion-persistencia.md

## D7: persistencia = interfaces de repositorio + Room 3 (datos de usuario) + DataStore Preferences (ajustes), en dos tiempos

- id: d7-persistencia-interfaces-de-repositorio-room-3-datos-de-us-20261019-111855
- type: architecture_decision
- status: active
- platform: shared
- area: persistence
- date: 2026-10-19

2026-10-19, decision del usuario (opcion B). Tiempo 1: interfaces de repositorio en domain (devuelven Flow y Outcome) con la implementacion actual en ficheros, tests en verde. Tiempo 2: spike de KSP + com.android.kotlin.multiplatform.library + Room 3 con Kotlin 2.4.21; si funciona, cada repositorio pasa a Room 3 con importador de una vez (leer ficheros antiguos, insertar en una transaccion, conservar el fichero como respaldo) y los ajustes a DataStore Preferences (con carga inicial para el tema sin parpadeo). La cache de precios sigue en ficheros (descartable). Si el spike falla: interfaces + ficheros/KStore (opcion A). Alcance web: solo dejar el contrato listo; Room web necesita worker propio y DataStore web llega con 1.3.

### Files
- docs/refactor/01-investigacion-persistencia.md

## D8: componentes de UI en tres niveles (designsystem, compartidos de dominio, locales de feature)

- id: d8-componentes-de-ui-en-tres-niveles-designsystem-compartido-20261019-112140
- type: architecture_decision
- status: active
- platform: shared
- area: ui_components
- date: 2026-10-19

2026-10-19, decision del usuario (opcion B). designsystem = primitivas visuales sin dominio (tema, glass, botones conectados, sheet de 3 anclajes, menu FAB, haptics); compartidos de dominio = piezas con significado de la app usadas por >=2 funcionalidades (StationCard, BrandLogo, PriceText...); locales = feature/x/ui/components. Reglas: un componente sube de nivel cuando lo usa una segunda funcionalidad; sin estado y solo datos+callbacks (nunca ViewModel ni repositorio); @Preview en los publicos cuando sea posible; tope orientativo ~300 lineas por fichero y ~100 por composable vigilado con un test sencillo. Descartados: un unico design system (A) y modulo Gradle :designsystem (C, contradice D2).

## Verificacion de decisiones D2-D8: ajustes y Fase 0 de spikes

- id: verificacion-de-decisiones-d2-d8-ajustes-y-fase-0-de-spikes-20261019-112430
- type: architecture_decision
- status: active
- platform: kmp
- area: architecture
- date: 2026-10-19

2026-10-19, detalle en docs/refactor/02-verificacion-decisiones.md. D2 se mantiene: la tarea testDebugUnitTest cambia con com.android.kotlin.multiplatform.library (host tests opt-in); Konsist 0.18.1 usa kotlin-compiler-embeddable 2.4.21. D3 Koin se mantiene con ajustes: initKoin unico en commonMain de :composeApp con el plugin aplicado, bindings de plataforma en androidMain/iosMain, usar DSL del plugin (no lambdas), verify() de koin-test es solo JVM; corregido que el compile iOS no garantiza detectar el grafo. D4 Nav3: CMP-9338 (swipe-back iOS salta onBack bloqueado) figura resuelto 2026-01-05 estado Answered sin version de arreglo, el spike debe probar la cascada de atras en iOS; VM por entrada requiere decorators; el detalle necesitara otra fuente de estado que el GasolinerasViewModel compartido. D5 se mantiene (Rich Errors KEEP-0462 sigue en discusion). D6 a confirmar: la guia oficial recomienda una funcion por accion, no sealed Action; regla nueva: no lanzar trabajo asincrono en init. Fase 0: spikes agrupados (KSP+Room 3, Koin plugin, Konsist, Nav3 iOS, tareas de test e iOS compile). Plan B: fijar Kotlin 2.4.20.

### Files
- docs/refactor/02-verificacion-decisiones.md

## D6 confirmada: MVI ligero (Action + onAction) en Explorar y Ruta; no lanzar trabajo asincrono en init

- id: d6-confirmada-mvi-ligero-action-onaction-en-explorar-y-ruta-20261019-112733
- type: architecture_decision
- status: active
- platform: shared
- area: presentation
- date: 2026-10-19

2026-10-19, el usuario confirma la opcion C tras ver que la guia oficial recomienda una funcion por accion y no un manejador unico. MVI ligero solo donde haya >~8 acciones o estado derivado de >=3 fuentes (Explorar, Ruta); MVVM con funciones por accion en el resto. Reglas: no lanzar trabajo asincrono en init ni en el constructor del ViewModel (iniciar con stateIn/WhileSubscribed o un initialize() idempotente); eventos puntuales como estado consumible, nunca canales; la logica sale de los ViewModels a clases normales.

## D9: renombrado a ingles en una fase propia al principio, todo el codigo de golpe

- id: d9-renombrado-a-ingles-en-una-fase-propia-al-principio-todo-20261019-112913
- type: architecture_decision
- status: active
- platform: shared
- area: conventions
- date: 2026-10-19

2026-10-19, decision del usuario (opcion A). Una fase propia y mecanica que renombra a ingles identificadores, ficheros, paquetes, comentarios/KDoc y nombres de tests de los ~111 ficheros .kt; los textos de usuario siguen en espanol en recursos. Condiciones: (1) antes de renombrar, tests de caracterizacion y un test que cargue JSON/ajustes.txt antiguos; (2) conservar lo persistido con @SerialName y constantes (valores de enums guardados, claves de ajustes.txt, ids de WorkManager, canales de notificacion, acciones de intent/shortcuts); (3) la cache ProtoBuf es descartable: subir su version; (4) puertas de verificacion tras el renombrado: tests de host, compileKotlinIosSimulatorArm64 y build Android; (5) hacerlo con refactor seguro (IDE o script revisable), un commit por tanda para que el diff sea revisable. Riesgo asumido: diff enorme, ruido en blame y conflictos si algo entra en master mientras tanto; mitigacion: congelar cambios en master durante la fase o rebasar justo antes.

## Sin usuarios: no se conservan datos ni se escribe codigo de transicion hasta release

- id: sin-usuarios-no-se-conservan-datos-ni-se-escribe-codigo-de-t-20261019-113030
- type: architecture_decision
- status: active
- platform: shared
- area: persistence
- date: 2026-10-19

2026-10-19, indicacion del usuario. La app esta en desarrollo y no tiene usuarios: se desinstala y reinstala, y el codigo se mantiene limpio de transiciones hasta que el avise o haya release. Efectos: (1) D9: el renombrado no necesita @SerialName ni test de compatibilidad con JSON antiguo; ids de WorkManager, canal de notificaciones, acciones de intent y claves de ajustes pueden renombrarse; la cache ProtoBuf sigue siendo descartable. (2) D7: Room 3 sin importador de ficheros; el segundo tiempo es un cambio directo de implementacion. (3) Se elimina el codigo de migracion existente: migracion v1->v2 de perfiles, cocheHeredado y Ajustes.vehiculo legado, clave antigua gasolinaBifuel. (4) Antes de una release hay que introducir versionado/migraciones de esquema (avisar al usuario). Sustituye las condiciones (1) y (2) de la entrada D9 y la cautela de datos persistidos de la convencion de codigo en ingles.

## D10: el ingles cubre solo el codigo; commits y documentacion siguen en espanol

- id: d10-el-ingles-cubre-solo-el-codigo-commits-y-documentacion-s-20261019-113225
- type: architecture_decision
- status: active
- platform: shared
- area: conventions
- date: 2026-10-19

2026-10-19, decision del usuario (opcion A). Ingles: identificadores, ficheros, paquetes, comentarios/KDoc y nombres de tests. Espanol: mensajes de commit (con prefijo conventional commits feat/fix/docs/refactor), AGENTS.md, README, docs/ (designs, plans, refactor), conversacion y textos de usuario (recursos). Descartados: commits y docs tecnicas en ingles (B) y todo en ingles (C).

## D11: tests unitarios y de ViewModel en commonTest con Turbine y fakes a mano; tests de UI despues

- id: d11-tests-unitarios-y-de-viewmodel-en-commontest-con-turbine-20261019-113516
- type: architecture_decision
- status: active
- platform: shared
- area: testing
- date: 2026-10-19

2026-10-19, decision del usuario (opcion A). commonTest con kotlin-test, kotlinx-coroutines-test, Turbine (maduro, KMP) y fakes escritos a mano (las interfaces de repositorio de D7 los facilitan); sin mocks ni plugins de compilador salvo que los fakes no basten (Mokkery 3.5.1 seria la opcion). TDD obligatorio y tests de caracterizacion de Explorar antes de dividir GasolinerasViewModel. Tests de UI (runComposeUiTest, experimental, emulador en Android) y capturas (Roborazzi 1.76.0, a verificar en KMP; Compose Preview Screenshot Testing es alpha, no soporta targets no Android y su plugin se declara obsoleto desde AGP 9.5.0-alpha03) se plantean cuando la refactorizacion este estable, por indicacion del usuario.

## D12: calidad = minimo (warnings como errores, test de arquitectura, test de tamanos) + spike de detekt 2.0 alpha y compose-rules

- id: d12-calidad-minimo-warnings-como-errores-test-de-arquitectur-20261019-113735
- type: architecture_decision
- status: active
- platform: shared
- area: quality
- date: 2026-10-19

2026-10-19, decision del usuario (opcion C). Base (opcion A): allWarningsAsErrors, test de arquitectura (Konsist 0.18.1 usa Kotlin 2.4.21, o fallback de imports) y limites de tamano de D8. Spike en Fase 0: detekt 2.0.0-alpha.6 (compilado contra Kotlin 2.4.10/AGP 9.3.1; la estable 1.23.8 es de Kotlin 2.0.21) con reglas de metodo largo, clase grande y complejidad, mas compose-rules 0.6.8 (estado elevado, modifier, previews). Si falla con Kotlin 2.4.21 o el plugin de libreria de AGP 9: salida limpia a la opcion A. Descartados: ktlint/Spotless por ahora (estable anterior a Kotlin 2.4, reformatea todo) y Kover (solo JVM/Android, sin iOS).

## D13: verificacion de iOS replicando el CI de IoTInventoryApp (workflow manual, ipa sin firmar, Sideloadly)

- id: d13-verificacion-de-ios-replicando-el-ci-de-iotinventoryapp-20261019-114319
- type: architecture_decision
- status: active
- platform: ios
- area: ci
- date: 2026-10-19

2026-10-19, indicacion del usuario: en IoTInventoryApp el CI/CD comprueba y genera el ipa para pasarlo despues a un iPhone y probarlo. Se replica: ci.yml en Ubuntu (tests de host + assembleDebug en PR y rama principal), ios.yml solo manual (workflow_dispatch, macOS, coste en repos privados) que compila con xcodebuild sin firmar (CODE_SIGNING_ALLOWED=NO), empaqueta el .ipa y lo sube como artefacto; instalacion en el iPhone con Sideloadly y Apple ID personal (sin cuenta de pago). El proyecto Xcode (iosApp.xcodeproj + Config.xcconfig con la fase de script de Gradle) se adapta del de IoTInventoryApp en lugar de XcodeGen. Los workflows son locales hasta que el usuario pida push. Puerta local en Windows: compileKotlinIosSimulatorArm64 / compileIosMainKotlinMetadata.

### Files
- docs/refactor/03-referencia-iotinventoryapp.md

## Referencia: IoTInventoryApp es plantilla probada (stack, estructura, AGENTS.md, CI, tests)

- id: referencia-iotinventoryapp-es-plantilla-probada-stack-estruc-20261019-114319
- type: architecture_decision
- status: active
- platform: shared
- area: architecture
- date: 2026-10-19

2026-10-19. Proyecto del mismo propietario con Kotlin 2.4.20, AGP 9.3.0, CMP 1.12.0, KSP 2.3.11, Room 3.0.2, Koin 4.2.2, Nav3 1.1.1 y plugin com.android.kotlin.multiplatform.library: el spike de Fase 0 (KSP+Room 3+plugin de libreria) queda de-riesgado. Estructura :shared + :androidApp + iosApp; core/ + features/<f>/{data,domain,ui}; tarea de tests :shared:testAndroidHostTest; ArchitectureTest por imports sin Konsist; AppModuleGraphTest con verify() de Koin; fakes en vez de mocks; AGENTS.md de 302 lineas usable como modelo. Diferencias con las decisiones del grill: onEvent sellado en todos los ViewModels (D6), AppError con runSuspendCatching en vez de Outcome propio (D5), multiplatform-settings para ajustes (D7), nombre :shared (D2), politica de git del agente (el usuario es dueno de git). Decision pendiente: nivel de alineacion.

### Files
- docs/refactor/03-referencia-iotinventoryapp.md

## D14: IoTInventoryApp es la plantilla base completa (estructura, versiones, CI, tests y AGENTS.md)

- id: d14-iotinventoryapp-es-la-plantilla-base-completa-estructura-20261019-114509
- type: architecture_decision
- status: active
- platform: kmp
- area: architecture
- date: 2026-10-19

2026-10-19, decision del usuario (opcion A). Se adopta como base: modulo :shared + :androidApp + iosApp (el compartido se llama shared, no composeApp), core/ + features/<feature>/{data,domain,ui}, versiones del stack (Kotlin 2.4.20, AGP 9.3.0, CMP 1.12.0, KSP 2.3.11, Room 3.0.2, Koin 4.2.2, Nav3 1.1.1, Turbine 1.2.1), CI (ci.yml Ubuntu, ios.yml manual, release.yml), tests (ArchitectureTest por imports, AppModuleGraphTest con verify(), fakes, builders, mothers) y AGENTS.md como modelo. Las diferencias con el grill-me se deciden una a una: eventos (onEvent sellado en todos los VM vs MVI ligero), errores (AppError + runSuspendCatching vs Outcome propio), ajustes (multiplatform-settings vs DataStore) y politica de git del agente. Sustituye en lo estructural a D2 (nombre del modulo) y a la propuesta de paquetes por feature, y hace innecesario el spike de Konsist (se usa ArchitectureTest por imports).

### Files
- docs/refactor/03-referencia-iotinventoryapp.md

## D15: onEvent con eventos sellados en todos los ViewModels (sustituye a D6)

- id: d15-onevent-con-eventos-sellados-en-todos-los-viewmodels-sus-20261019-114926
- type: architecture_decision
- status: active
- platform: shared
- area: presentation
- date: 2026-10-19

2026-10-19, decision del usuario (opcion A), alineada con IoTInventoryApp, con investigacion posterior de practica actual y guia oficial para validarla. Cada ViewModel expone un uiState: StateFlow y una unica fun onEvent(event: XEvent) con interfaz sellada por pantalla; sin mutadores publicos; eventos puntuales como estado consumible, nunca Channel/SharedFlow; sin trabajo asincrono en init. Pantalla = XScreen (con ViewModel) + XScreenContent sin estado (state hoisting). Sustituye a D6 (MVI ligero solo en Explorar y Ruta). La logica de negocio sigue saliendo de los ViewModels a clases/casos de uso puros.

## D15 validada: onEvent es minoria pero escala; guardas de uso

- id: d15-validada-onevent-es-minoria-pero-escala-guardas-de-uso-20261019-115227
- type: architecture_decision
- status: active
- platform: shared
- area: presentation
- date: 2026-10-19

2026-10-19. Muestreo de ViewModels en 11 repos (detalle en docs/refactor/04-investigacion-eventos-viewmodel.md): 9 de 11 usan una funcion publica por accion (incluidas las muestras oficiales de Google y JetBrains, con VMs pequenos: mediana 2-4 funs, max 6-10); Bitwarden usa handleAction en 30 de 30 VMs; en proyectos con funciones por accion los VMs crecen sin freno (Pocket Casts 21, Wikipedia 15, DuckDuckGo BrowserTabViewModel 181). La guia oficial no recomienda ni prohibe un manejador unico y no dice nada de VMs grandes. D15=A se mantiene con guardas: when sin logica (~3 lineas por rama) delegando a funciones privadas o clases, eventos nombrados por lo que ocurre en la UI, ArchitectureTest que impide funciones publicas en ViewModels salvo onEvent, onEvent como referencia estable, sin trabajo asincrono en init.

### Files
- docs/refactor/04-investigacion-eventos-viewmodel.md

## D16 investigacion: excepciones tipadas son el defecto oficial y lo mas usado; errores como valores es la direccion del lenguaje

- id: d16-investigacion-excepciones-tipadas-son-el-defecto-oficial-20261019-120353
- type: architecture_decision
- status: temporary
- platform: shared
- area: error_handling
- date: 2026-10-19
- review_after: 2026-12-31

2026-10-19, detalle en docs/refactor/05-investigacion-errores.md. La guia de la capa de datos de Android indica excepciones por defecto (con excepciones personalizadas para errores conocidos) y Result<T> como alternativa sin preferencia. KEEP-0441 (Rich Errors) sigue en diseno y no esta en Kotlin 2.4; reconoce que las excepciones valen para precondiciones y gestion no local, y que los errores como valores dan composicion y when exhaustivo. Adopcion: kotlin-result 229 ficheros, Arrow 824, frente a Koin 10688, Ktor 13760, Turbine 6424; muestras oficiales usan try/catch; nadie usa Either. Riesgo: runCatching sobre suspend traga la cancelacion (mitigacion: runSuspendCatching + ArchitectureTest). Decision D16 pendiente de confirmar.

### Files
- docs/refactor/05-investigacion-errores.md

## D16: AppError como excepcion sellada + runSuspendCatching (sustituye a D5)

- id: d16-apperror-como-excepcion-sellada-runsuspendcatching-susti-20261019-120653
- type: architecture_decision
- status: active
- platform: shared
- area: error_handling
- date: 2026-10-19

2026-10-19, decision del usuario (opcion A), como IoTInventoryApp. AppError es una clase sellada que extiende Exception; cada error es una clase final sin jerarquias intermedias. Los repositorios lanzan y traducen las excepciones de bajo nivel (red, E/S) a AppError en la frontera de datos; el ViewModel captura con runSuspendCatching o try/catch con rethrowIfCurrentCoroutineCancelled y toAppError(); el estado guarda AppError? (nunca un String resuelto); la UI lo traduce con un when exhaustivo y recursos (AppError.asString()). ArchitectureTest prohibe runCatching y catch (Throwable) en codigo suspend. Sustituye a D5 (Outcome<T, E>). Reevaluar cuando Rich Errors (KEEP-0462) llegue a estable.

### Files
- docs/refactor/05-investigacion-errores.md

## D17: ajustes en DataStore Preferences, con lectura inicial bloqueante para evitar el parpadeo del tema

- id: d17-ajustes-en-datastore-preferences-con-lectura-inicial-blo-20261019-121044
- type: architecture_decision
- status: active
- platform: shared
- area: persistence
- date: 2026-10-19

2026-10-19, decision del usuario (opcion B). Ajustes (modo de tema, alto contraste y similares) en DataStore Preferences (1.2.1 estable; 1.3.0-rc01 anade web) detras de una interfaz propia (UserPreferencesRepository). Al arrancar se hace una unica lectura bloqueante del fichero de ajustes antes de dibujar el primer fotograma, en el punto de entrada de cada plataforma (MainActivity / MainViewController), para que el tema salga correcto sin parpadeo; el resto de lecturas son Flow. Descartados: multiplatform-settings 1.3.0 (ultima version 2024-11-29, sin release en ~23 meses; funciona con Kotlin 2.4.20 en IoTInventoryApp) y ajustes dentro de Room. Diferencia asumida con IoTInventoryApp. La interfaz hace trivial un cambio posterior de implementacion. Nota: D3 queda como el usuario lo formulo (Koin con modulo por feature y test de verificacion del grafo, verify() en host test, como IoTInventoryApp); el plugin de compilador de Koin es un spike opcional posterior, no una decision pendiente; con Kotlin 2.4.20 (version de la plantilla) desaparece la duda de la lista de versiones verificadas. Nota 2026-10-23 (R3): en web no se puede bloquear; el primer fotograma usa los valores por defecto y la lectura llega asincrona (D2 del informe 18, aplicada en spike/web con runBlockingAtStartup(default, block) y startupRead). Android e iOS siguen con la lectura bloqueante.

### Files
- docs/refactor/01-investigacion-persistencia.md

## D18: el agente puede hacer commits locales en la rama de trabajo; nunca push, merge, PR, rebase, reset ni stash sin orden

- id: d18-el-agente-puede-hacer-commits-locales-en-la-rama-de-trab-20261019-121437
- type: architecture_decision
- status: active
- platform: shared
- area: workflow
- date: 2026-10-19

2026-10-19, decision del usuario (opcion A). Difiere de IoTInventoryApp, donde el agente nunca toca git. Permitido: git add de ficheros concretos y git commit local en la rama de trabajo (refactor/arquitectura-kmp), un commit por paso del plan, mensajes en espanol con prefijo conventional commits (feat/fix/docs/refactor/test/chore) y la linea Co-Authored-By. Prohibido sin orden explicita: git push, merge, PR, rebase, reset, stash, force y cualquier cambio de ramas remotas; no commitear secretos (keystore.properties, admob.properties, local.properties). Antes de integrar se usa mobiai-create-pr / mobiai-mobile-finishing-branch.

## D19: se mantiene com.example.gasolineras de momento

- id: d19-se-mantiene-com-example-gasolineras-de-momento-20261019-130151
- type: architecture_decision
- status: temporary
- platform: shared
- area: conventions
- date: 2026-10-19
- review_after: 2026-12-31

2026-10-19, decision del usuario (opcion B): paquete raiz, namespace y applicationId siguen siendo com.example.gasolineras hasta nuevo aviso. Antes de cualquier subida a Google Play hay que cambiarlo (los hilos de foros indican que Play rechaza com.example; sin pagina oficial verificada) y despues no se puede cambiar. Aparece en build.gradle.kts (namespace, applicationId, packageOfResClass), shortcuts.xml (accion, targetPackage, targetClass), README y todos los paquetes Kotlin. Candidato de referencia: com.tidop.gasolineras, como com.tidop.iotinventoryapp en IoTInventoryApp.

## D20: el mapa pasa a un componente con contrato estable; la migracion a MapLibre Compose o MapKit va en una fase aparte con spike

- id: d20-el-mapa-pasa-a-un-componente-con-contrato-estable-la-mig-20261019-130608
- type: architecture_decision
- status: active
- platform: shared
- area: maps
- date: 2026-10-19

2026-10-19, decision del usuario (opcion C). En este refactor el mapa de estaciones se extrae como componente con contrato estable (StationMap con su estado y eventos, nivel de componentes de dominio de D8) y las implementaciones actuales (osmdroid en Android, MapKit basico en iOS) quedan detras del contrato. La migracion a un mapa multiplataforma se decide mas adelante con un spike. Datos: el mapa de iOS no tiene colores por precio, ruta, toque en punto ni eventos de camara; alertas y anuncios desactivados en iOS. MapLibre Compose esta en 0.20.0 (2026-10-10), cinco versiones en un mes, API no estable segun su documentacion, plataformas Android/iOS/escritorio/web (JS, sin Wasm); sin verificar rendimiento con ~12.000 estaciones, agrupacion ni tiles WMTS del IGN. IoTInventoryApp lo usa solo en una pantalla de seleccion de punto con la 0.13.0 y el estilo OpenFreeMap liberty.

## D21: textos a recursos por funcionalidad al tocarla (AppError primero), con repaso final

- id: d21-textos-a-recursos-por-funcionalidad-al-tocarla-apperror-20261019-131033
- type: architecture_decision
- status: active
- platform: shared
- area: i18n
- date: 2026-10-19

2026-10-19, decision del usuario (opcion B): los textos visibles se pasan a Compose resources (composeResources/values/strings.xml, espanol por defecto) funcionalidad a funcionalidad, a medida que se tocan al componentizar; los mensajes de AppError van primero; al final se hace un repaso para cazar los que queden. Un test impide literales nuevos en los paquetes de interfaz. Medido: ~93 Text("...") y ~51 literales en etiquetas/titulos en 18 ficheros, sin contar plantillas ni ViewModels. El ingles (values-en) se decide aparte mas adelante. Hoy solo existe un strings.xml de Android con textos de la propia app.

## Codificacion: UTF-8 con caracteres reales; deroga la regla de ASCII del README

- id: codificacion-utf-8-con-caracteres-reales-deroga-la-regla-de-20261019-132044
- type: architecture_decision
- status: active
- platform: shared
- area: conventions
- date: 2026-10-19

2026-10-19, el usuario pidio usar la convencion mas usada y actual. Fuente: guia de estilo de Android para Kotlin: todos los ficheros en UTF-8; se puede usar el caracter real o el escape, pero los escapes se desaconsejan para caracteres imprimibles y se reservan para no imprimibles (con comentario si hace falta); la guia de convenciones de Kotlin no regula la codificacion. Estado del repo: gradle.properties ya fuerza file.encoding=UTF-8; 49 ficheros usan caracteres no ASCII reales y 22 escapes u+XXXX, asi que la regla del README ya no se cumple. Se sustituyen los escapes de caracteres imprimibles al tocar cada fichero. AGENTS.md actualizado.

## Plan maestro del refactor: 10 fases y puertas de verificacion

- id: plan-maestro-del-refactor-10-fases-y-puertas-de-verificacion-20261019-132044
- type: architecture_decision
- status: active
- platform: kmp
- area: planning
- date: 2026-10-19

2026-10-19. Fases: 1 separar modulos AGP 9 (:androidApp + :shared, romper acoplamientos de Alertas/Anuncios/widget con MainActivity, R y BuildConfig mediante NotificationConfig y AdsConfig); 2 iOS en verde + xcodeproj adaptado de IoT + workflows ci.yml e ios.yml manual; 3 spikes (KSP+Room 3, Nav3 iOS con cascada de atras, detekt+compose-rules, Koin verify); 4 red de seguridad (utilidades de test, caracterizacion de GasolinerasViewModel, ArchitectureTest inicial); 5 renombrado a ingles y estructura core/features sin compatibilidad de datos; 6 cimientos (AppError, Koin, interfaces de repositorio, DataStore, Clock); 7 funcionalidades una a una (settings, favorites, garage, lpg, route); 8 Explorar + ficha + Navigation 3 + contrato StationMap; 9 Room 3; 10 cierre. Pendiente de aprobacion del usuario: versiones (plantilla como minimo conservando parches nuevos), lista unica de dependencias, xcodeproj adaptado de IoT y orden de fases. Cada fase tendra su plan detallado antes de ejecutarse.

### Files
- docs/plans/2026-10-19-refactor-arquitectura.md

## Versiones objetivo y plan detallado de la Fase 1

- id: versiones-objetivo-y-plan-detallado-de-la-fase-1-20261019-141251
- type: architecture_decision
- status: active
- platform: kmp
- area: planning
- date: 2026-10-19

2026-10-19. El usuario pide la ultima version estable de todo y RC solo con cambios significativos; Kermit aprobado, xcodeproj adaptado de IoT aprobado y orden de fases aprobado. Versiones objetivo (docs/refactor/06): Gradle 9.8.1, AGP 9.4.1, Kotlin 2.4.21 (no 2.5.0-Beta1), CMP 1.12.2, kotlinx-serialization 1.12.0-RC y Navigation 3 1.2.0-rc01 como RC adoptadas, kotlinx-datetime 0.8.0, adaptive-navigation3 1.3.0 estable, DataStore 1.2.1 (1.3.0-rc01 solo anade web), Room 3.0.3, KSP 2.3.12, Kermit 2.2.0. El resto ya estaba en su ultima estable. Plan detallado de Fase 1 en docs/plans/2026-10-19-fase1-modulos-agp9.md: 7 tareas (toolchain, serialization RC, datetime, desacoplo con AndroidAppConfig/GasolinerasApplication/AppIntentActions, separacion atomica de modulos, verificacion con 117 tests + iOS sin regresiones + emulador, documentacion). Pendiente de aprobacion para ejecutar.

### Files
- docs/refactor/06-versiones-objetivo.md
- docs/plans/2026-10-19-fase1-modulos-agp9.md

## DataStore 1.3.0-rc01 adoptada (peticion del usuario)

- id: datastore-1-3-0-rc01-adoptada-peticion-del-usuario-20261019-141638
- type: architecture_decision
- status: active
- platform: shared
- area: persistence
- date: 2026-10-19

2026-10-19. El usuario quiere DataStore 1.3.0-rc01 en lugar de la 1.2.1: anade web (localStorage, sessionStorage, OPFS) y DataStore.Builder (requiere CoroutineContext con Job de ambito de aplicacion). Se usa en la Fase 6 para los ajustes. El usuario autoriza encadenar fases y avanzar sin preguntar salvo bloqueo o decision que le corresponda.

### Files
- docs/refactor/06-versiones-objetivo.md

## Fase 1 completada: modulos :androidApp y :shared

- id: fase-1-completada-modulos-androidapp-y-shared-20261019-143555
- type: architecture_decision
- status: active
- platform: kmp
- area: build
- date: 2026-10-19

2026-10-19. Gradle 9.8.1, AGP 9.4.1, CMP 1.12.2, kotlinx-serialization 1.12.0-RC, kotlinx-datetime 0.8.0 y play-services-location 21.4.0. :composeApp pasa a :shared con com.android.kotlin.multiplatform.library (namespace com.example.gasolineras.shared, framework iOS Shared) y nace :androidApp (MainActivity, GasolinerasApplication, manifiesto, recursos, widget, firma y AdMob). Tarea de tests: :shared:testAndroidHostTest (117 tests en verde). Se retiran los flags android.builtInKotlin=false y android.newDsl=false. Transitorio: AndroidAppConfig (AdsConfig, NotificationConfig, AppIntentActions) en shared androidMain, a sustituir por Koin platformModule en la Fase 6. Puerta de iOS: mismos 5 errores, sin regresiones. Prueba manual en emulador correcta (arranque, mapa, precios, acciones MAS_BARATA y FAVORITAS, UMP, notificacion de alerta con icono y apertura de favoritas). Sin comprobar visualmente: widget en pantalla de inicio, banner, rotacion y modo oscuro.

### Files
- docs/refactor/07-verificacion-fase1.md

## Fase 2 completada: iOS compila y proyecto Xcode + workflows

- id: fase-2-completada-ios-compila-y-proyecto-xcode-workflows-20261019-144027
- type: architecture_decision
- status: active
- platform: ios
- area: ci
- date: 2026-10-19

2026-10-19. Las puertas de iOS en Windows (compileKotlinIosSimulatorArm64, compileKotlinIosArm64, compileIosMainKotlinMetadata, compileTestKotlinIosSimulatorArm64) estan en verde. Arreglos: SavedState.read en App.kt, import de timeIntervalSinceNow y separacion del delegado NSObject de IosUbicacionService (Kotlin/Native no permite mezclar un supertipo Objective-C con una interfaz Kotlin). Proyecto Xcode adaptado de IoT sin MapLibre, producto Gasolineras, iOS minimo 16, Info.plist con ubicacion en espanol, icono generado del glifo de Android. Workflows ci.yml (Ubuntu) e ios.yml (manual, macos-26, ipa sin firmar para Sideloadly). Sin verificar: abrir/compilar el xcodeproj y ejecutar los workflows requieren macOS y push.

### Files
- docs/refactor/08-verificacion-fase2.md

## Fase 3 completada: los 5 spikes funcionan con Kotlin 2.4.21; plugin de Koin con entrada en :shared; detekt en Fase 4

- id: fase-3-completada-los-5-spikes-funcionan-con-kotlin-2-4-21-p-20261019-145313
- type: architecture_decision
- status: active
- platform: kmp
- area: planning
- date: 2026-10-19

2026-10-19. Room 3.0.3 + KSP 2.3.12 + androidx.room3 con el plugin de libreria de AGP 9 funcionan en Android e iOS (test de host con SQLite de escritorio en Windows). Koin 4.2.2 verify() en host test; plugin de compilador 1.2.1 funciona con Kotlin 2.4.21 (avisa, usa adaptador 2.4.20) y con un startKoin en commonMain detecta en compilacion la dependencia ausente (KOIN-D001) en Android e iOS: corrige la afirmacion previa, el compile de iOS SI valida el grafo si el punto de entrada esta en el mismo modulo; se adopta en Fase 6. DataStore 1.3.0-rc01 createWithPath + okio compila y pasa test de host. Navigation 3 1.2.0-rc01 + lifecycle-viewmodel-navigation3 + adaptive-navigation3 1.3.0 compilan; la cascada de atras en iOS (CMP-9338) queda para la Fase 8 con el ipa. detekt 2.0.0-alpha.6 + compose-rules 0.6.8 funcionan; 499 hallazgos por defecto (LongMethod 35, CyclomaticComplexMethod 16, ViewModelForwarding 9...): se activa en Fase 4 con linea base. Se mantiene Kotlin 2.4.21 sin plan B. El codigo de spike no se conserva; patch en docs/refactor/spikes.

### Files
- docs/refactor/09-spikes-fase3.md
- docs/refactor/spikes/fase3-spikes.patch

## Fase 4 completada: red de seguridad (139 tests) y ArchitectureTest; ktor-client-mock pendiente de aprobacion

- id: fase-4-completada-red-de-seguridad-139-tests-y-architecturet-20261019-150818
- type: architecture_decision
- status: active
- platform: kmp
- area: testing
- date: 2026-10-19

2026-10-19. 139 tests en verde (117 base + 18 de caracterizacion de GasolinerasViewModel + 4 de ArchitectureTest), estables en 3 ejecuciones con --rerun, mas compileTestKotlinIosSimulatorArm64. Costura de pruebas en GasolinerasViewModel: parametros calculo (CoroutineDispatcher, por defecto Dispatchers.Default) y ahoraInicial (por defecto ahoraLocal()), unico cambio de produccion, escrito tras un test rojo. SeededRepository siembra la cache bajo todas las claves y evita HTTP. Mutaciones (precio invertido, radio ignorado, busqueda sin alcance total, cambio solo de vehiculo, nueva violacion de capa, entrada obsoleta en la lista) detectadas por los tests. Comportamiento descubierto: mientras la ubicacion es desconocida no se carga nada; ambito cambia al terminar la recarga; la media provincial exige 3 muestras. ArchitectureTest codifica el diseno actual con lista exacta de 5 excepciones que solo puede encoger. detekt se activa al final de la Fase 5 (antes la invalidaria el renombrado). PENDIENTE de decision del usuario: anadir ktor-client-mock 3.6.0 (solo tests) para cubrir errores de red y descargas parciales, o esperar a las interfaces de repositorio de la Fase 6.

### Files
- docs/refactor/10-verificacion-fase4.md

## Fases 5-9 completadas: capas, MVVM con onEvent, Navigation 3 y Room 3

- id: fases-5-9-completadas-capas-mvvm-con-onevent-navigation-3-y-20261020-132017
- type: architecture_decision
- status: active
- platform: kmp
- area: architecture
- date: 2026-10-20

2026-10-20. Fases 5-9 cerradas con tests, detekt, compilacion iOS y emulador. Decisiones que no salen del codigo: (1) core/di, core/navigation y core/database son raices de composicion y las unicas de core que pueden importar features (ArchitectureTest). (2) Explorar y la ficha se comunican por contrato (ExplorationRepository.snapshot, LocationRepository, StationDetailSlot), no por un ViewModel compartido. (3) Room 3: lecturas Flow, escrituras suspend con AppError.StorageFailure; las operaciones de dos escrituras son UNA transaccion del contrato (createAndActivate, refreshAndActivate) porque Room emite por transaccion confirmada y un estado intermedio borraba la exploracion de Explorar. (4) Sin lectura bloqueante de Room al arrancar: los ViewModels arrancan en estado de carga. (5) El editor de coche lee el perfil con ScreenOpened, no en el constructor. (6) Navigation 3 sin escenas adaptativas (TwoPanes a mano en ExploreHost); la cascada de atras en iOS sigue sin probar en dispositivo.

### Files
- docs/refactor/11-verificacion-fase5.md
- docs/refactor/12-verificacion-fase6.md
- docs/refactor/13-verificacion-fase7.md
- docs/refactor/14-verificacion-fase8.md
- docs/refactor/15-verificacion-fase9.md

## Fase 10 completada: textos a recursos, advertencias a cero y README

- id: fase-10-completada-textos-a-recursos-advertencias-a-cero-y-r-20261020-132017
- type: architecture_decision
- status: active
- platform: kmp
- area: quality
- date: 2026-10-20

2026-10-20. Todo texto de interfaz sale de composeResources; ArchitectureTest falla ante literales nuevos en ui/theme/platform (excepcion documentada: ayudas de presentacion de core/utils/Formats.kt y etiquetas de enumerados, hasta decidir el ingles). allWarningsAsErrors activo en :shared y :androidApp (excepcion: tareas *KotlinMetadata por bibliotecas duplicadas de las dependencias). El aviso de version del plugin de Koin con Kotlin 2.4.21 se baja a info con koinCompiler versionCheckSeverity. Obsoletos sustituidos: AnchoredDraggableState con flingBehavior, rememberBottomSheetState (rememberFullSheetState), TextFieldLabelPosition.Cutout, banner adaptativo grande. Quedan abiertos en AGENTS.md seccion 11: iOS en dispositivo, adaptive de Navigation 3, migraciones de Room antes de release, traduccion, mapa y alertas en iOS.

### Files
- docs/refactor/16-verificacion-fase10.md
- AGENTS.md

## La selección de estación de Explore vive en el ViewModel (R1b)

- id: la-selecci-n-de-estaci-n-de-explore-vive-en-el-viewmodel-r1b-20261022-142447
- type: architecture_decision
- status: active
- platform: kmp
- area: explore
- date: 2026-10-22

Una sola selección (StationSelection: id + detailOpen) en ExploreViewModel; vertical y dos paneles solo la proyectan (la capa de navegación pasa detailInSheet). Antes había una selección por disposición (rememberSaveable por posición de composición) y por eso, al rotar, volvía la anterior. Atrás cierra primero la ficha visible (backStep pura): DetailClosed en la hoja, SelectionCleared en el panel. No hay estado de selección en ExploreScreenState ni en TwoPanes. Alternativa descartada: un rememberSaveable subido a AppNavigation (sin test posible en commonTest).

### Files
- shared/src/commonMain/kotlin/com/example/gasolineras/features/explore/domain/StationSelection.kt
- shared/src/commonMain/kotlin/com/example/gasolineras/features/explore/ui/ExploreSelectionView.kt
- shared/src/commonMain/kotlin/com/example/gasolineras/core/navigation/ExploreHost.kt

## Web (wasmJs, R3): D2 aplicada; Room con WebWorkerSQLiteDriver y worker propio opfs-sahpool; DataStore en localStorage; caché detrás de PriceCache

- id: web-wasmjs-r3-d2-aplicada-room-con-webworkersqlitedriver-y-w-20261023-130533
- type: architecture_decision
- status: active
- platform: kmp
- area: persistence
- date: 2026-10-23

2026-10-23, spike R3 (rama spike/web). Aplica D2 del informe 18: runBlockingAtStartup(default, block) y UserPreferencesRepositoryImpl(startupRead); Android e iOS siguen bloqueando antes del primer fotograma (D17), web arranca con los valores por defecto y la lectura llega asíncrona (index.html pinta el fondo del tema del sistema). Cada plataforma fija el controlador de Room en platformModule: BundledSQLiteDriver + Dispatchers.IO en Android/iOS, WebWorkerSQLiteDriver en web con el paquete npm local shared/sqlite-web-worker (worker de pruebas de AndroidX adaptado, Apache-2.0; @sqlite.org/sqlite-wasm fijado). VFS opfs-sahpool: sin COOP/COEP, pero una sola pestaña abre la base (la segunda recibe StorageFailure y la app no se cae) y exige HTTPS (OPFS). DataStore en web con WebLocalStorage. La caché de precios está detrás de PriceCache (StationCache en ficheros en Android/iOS, NoPriceCache en web; kotlinx-io SystemFileSystem no existe en el navegador). Decisiones abiertas D6-D12 en docs/refactor/19-spike-web.md §12 (target en master, js, pestañas, caché web, historial del navegador, alojamiento, artefactos).

### Files
- docs/refactor/19-spike-web.md
- shared/src/wasmJsMain/kotlin/com/example/gasolineras/core/di/Modules.wasmJs.kt
- shared/sqlite-web-worker/worker.js
- shared/src/commonMain/kotlin/com/example/gasolineras/core/utils/Blocking.kt
- shared/src/commonMain/kotlin/com/example/gasolineras/core/data/PriceCache.kt

## R4b: aviso de lectura de Room compartido en la raíz, con reintento en reading()

- id: r4b-aviso-de-lectura-de-room-compartido-en-la-ra-z-con-reint-20261023-083207
- type: architecture_decision
- status: active
- platform: kmp
- area: core/database
- date: 2026-10-23

2026-10-23, plan aprobado por el usuario (docs/plans/2026-10-23-aviso-lectura-room.md). Las lecturas fallidas de Room (favoritas, repostajes, coches) se avisan con UN banner discreto en la raíz (App.kt) con «Reintentar», no por pantalla. El estado es compartido: ReadFailureMonitor (implementa el puerto de dominio StorageReads) guarda un token por recogida que falla, de modo que una recogida cancelada se retira sola. reading(what, monitor, fallback) ya no termina tras un fallo: ofrece el valor de reserva una sola vez (indicador aparte de «ha llegado un valor»), espera monitor.retry() y vuelve a recoger la fuente (en coches repite también la siembra). StorageBannerViewModel (solo onEvent) expone AppError.StorageReadFailure?, nunca texto. Descartados: estado en cada ViewModel (cambia tres contratos y ~8 pantallas, y R8 las rehace) y reintento reiniciando los stateIn de los consumidores. Sin Turbine en el proyecto: los tests recogen con backgroundScope.launch(UnconfinedTestDispatcher). Sin verificar en dispositivo: apariencia, solape con FAB/hoja del mapa, base corrupta real.

### Files
- shared/src/commonMain/kotlin/com/example/gasolineras/core/database/StorageErrors.kt
- shared/src/commonMain/kotlin/com/example/gasolineras/core/database/ReadFailureMonitor.kt
- shared/src/commonMain/kotlin/com/example/gasolineras/core/ui/StorageBannerViewModel.kt
## Unidad del precio por combustible (R6b)

- id: unidad-del-precio-por-combustible-r6b-20261023-082358
- type: architecture_decision
- status: active
- platform: kmp
- area: core/domain
- date: 2026-10-23

La unidad del precio sale de FuelType.priceUnit, nunca de la UI. Fuente oficial: anexo I de la Orden ITC/2308/2007 (MITECO): todos los precios en euros por litro salvo PVPGNC, PVPGNL y PVPH2 (GNC, GNL, hidrogeno), en euros por kg. Biogas comprimido/licuado en euros/kg es suposicion (el anexo no los nombra); metanol y amoniaco en euros/L, suposicion. Con combustibles de kilo: sin coste real ni 'Ahorras', 'Mejor' ordena por precio, sin 'Llenar X euros' ni tramo en litros en la ficha (fillLiters = 0). ArchitectureTest prohibe los literales de unidad fuera de Formats.kt. Revertir una suposicion = cambiar una linea del when de priceUnit. Plan: docs/plans/2026-10-23-glp-unidad-gas.md.

### Files
- shared/src/commonMain/kotlin/com/example/gasolineras/core/domain/PriceUnit.kt
- shared/src/commonMain/kotlin/com/example/gasolineras/core/utils/Formats.kt

## R5-D2: sin mapa web en R7; mapa web al final de R10

- id: r5-d2-sin-mapa-web-en-r7-mapa-web-al-final-de-r10-20261024-115536
- type: architecture_decision
- status: active
- platform: kmp
- area: web
- date: 2026-10-24
- review_after: 2027-01-31

### Decisión (usuario, 2026-10-24)
La primera versión web (R7) va sin mapa: la lista hace de Explorar y la ficha abre Google Maps. El mapa web se deja para el final de R10.

### Por qué
MapLibre Compose con wasm-js está hecho en borrador (#1081) pero parado hasta Compose 1.13 estable (el proyecto usa 1.12.2), sin fecha. Alternativas web: Leaflet (5,4 M descargas/semana, última versión 1.9.4 de 2023) y maplibre-gl (4,1 M). Ninguna dependencia npm nueva ahora.

### Al retomarlo
Repetir la comprobación (¿publica wasm-js MapLibre Compose?) y elegir entonces entre esperar, maplibre-gl o Leaflet; confirmar el paquete npm con el usuario.

### Files
- docs/refactor/20-evaluacion-plataforma.md
- docs/hoja-de-ruta.md

## R5-D3: ubicación web solo con navigator.geolocation; Compass anotado

- id: r5-d3-ubicaci-n-web-solo-con-navigator-geolocation-compass-a-20261024-122015
- type: architecture_decision
- status: active
- platform: kmp
- area: web
- date: 2026-10-24

### Decisión (usuario, 2026-10-24)
La ubicación en web (R7) se escribe solo como el actual de web con navigator.geolocation. Android (Play Services) e iOS (CLLocationManager) no cambian. Sin dependencia nueva.

### Por qué
Android e iOS ya cumplen el contrato. Compass 4.0.x (MIT, 459 estrellas, activa, publica wasm-js) quitó Play Services en Android y con minSdk 24 daría primeras posiciones más lentas salvo añadir geolocation-android-gms.

### Para otros proyectos
Compass (jordond/compass) es la biblioteca KMP de ubicación con más estrellas hallada; moko-geo está parada desde 2025-08. Primer candidato a evaluar en una app nueva.

### Files
- docs/refactor/20-evaluacion-plataforma.md
- docs/hoja-de-ruta.md

## R7: la web se construye; fuera la prohibición 14 de AGENTS.md

- id: r7-la-web-se-construye-fuera-la-prohibici-n-14-de-agents-md-20261024-134614
- type: architecture_decision
- status: active
- platform: kmp
- area: web
- date: 2026-10-24

2026-10-24. R7 empieza con el plan docs/plans/2026-10-24-web-primera-version.md. Se retira la prohibición 14 (no tocar la web fuera de sus bloques). Decisiones fijas que el plan aplica: D6, D7, D8 (Web Locks), D10 (spike de navigationevent con parada), D12, R5-D2, R5-D3, R5-D6. Abiertas: P1-P7 del plan (D9 y D11 entre ellas).

## R7 PR2: web sin mapa, lista fija (P2=A) y PlatformFeatures

- id: r7-pr2-web-sin-mapa-lista-fija-p2-a-y-platformfeatures-20261024-171203
- type: architecture_decision
- status: active
- platform: kmp
- area: web
- date: 2026-10-24

2026-10-24. P2=A: sin mapa la lista ocupa el sitio del mapa en Explorar, ficha y ruta. Mecanismo: PlatformFeatures.stationMaps (platformModule) leido en AppNavigation y pasado como showMap; ExploreActions.sheetEnabled; sheetForBack y closeDetailEvent para que atras/cerrar ficha no usen una hoja inexistente. Photon y OSRM funcionan desde el navegador (Madrid-Toledo, sin CORS). Bug previo corregido en PR1: ExploreHost pasaba parametersOf(id) sin el combustible inicial.

## R7 PR3: ubicacion web, segunda pestana con Web Locks y compartir con portapapeles

- id: r7-pr3-ubicacion-web-segunda-pestana-con-web-locks-y-compart-20261024-190602
- type: architecture_decision
- status: active
- platform: kmp
- area: web
- date: 2026-10-24

2026-10-24. D8 aplicada: puerto StorageOwnership (SoleStorageOwner en Android/iOS, WebStorageOwnership con navigator.locks en web); el aviso 'La app ya esta abierta en otra pestana; cierrala para guardar cambios' sale sin Reintentar y, P3=A, la segunda pestana se recarga sola cuando la primera suelta la base. R5-D3: ubicacion con navigator.geolocation, una sola llamada con maximumAge 10 min y timeout 20 s; el codigo 1 es PermissionDenied, el resto Unavailable. P4=B: rememberShare(onCopy) copia con navigator.clipboard y avisa 'Copiado al portapapeles' cuando no hay Web Share (la lambda se llama onCopy, no onCopied: compose-rules ParameterNaming). Hallazgo: Explorar no tiene aviso de permiso de ubicacion denegado (LocationState.Denied no lo consume ninguna pantalla); el boton Centrar no hace nada sin mapa.

## R7 PR4: atras del navegador con puente propio (P1=B)

- id: r7-pr4-atras-del-navegador-con-puente-propio-p1-b-20261025-233124
- type: architecture_decision
- status: active
- platform: kmp
- area: web
- date: 2026-10-25

2026-10-26. P1=B: HandleBack web con NavigationBackHandler (navigationevent 1.1.1 transitiva, sin tocar el catalogo) y BrowserBackBridge con una entrada centinela marcada en history.state; logica pura reduceSentinel en commonMain (13 tests). Sin temporizador: se rearma en el acto y el despachador avisa al quedar sin manejadores. Escape y atras pasan por el mismo despachador. Pendiente de verificar con el boton real de Chrome (riesgo: Chrome salta entradas anadidas sin activacion del usuario). Cadena en web tras PR2: sugerencias, menu, ficha con su seleccion, salir. Hallazgos: Escape con foco en el buscador no cierra las sugerencias; al volver del editor de coche no se restaura la hoja Tus coches. Spike en rama local spike/web-atras.

## Explorar sin ubicacion: popup de sitio, chip y orden aplicado (P1 A, P2 A, P3 A, P4 B, P5 A)

- id: explorar-sin-ubicacion-popup-de-sitio-chip-y-orden-aplicado-20261026-095451
- type: architecture_decision
- status: active
- platform: kmp
- area: explore
- date: 2026-10-26

2026-10-26. Sin ubicacion, el sitio elegido (Photon) es la posicion: hasSearchPosition y shownSortOrder (precio sin posicion, sin escribir en filters). Popup una vez por sesion (memoria del ExploreViewModel) con placeQuery propio y selector de radio; si se cierra, chip fijo Sin ubicacion, elegir sitio. P1 A no persiste; P2 A la ubicacion tardia no mueve el sitio (boton Buscar cerca de mi); P3 A no vuelve el popup tras otra denegacion; P4 B applyProfile solo borra la zona con ubicacion propia; P5 A el radio del popup cuenta como cambio sin guardar. Causa del fallo de la barra: sin mapa la lista empezaba a headerBorder+8dp, igual que ProfileChangesBar (listPanelTop). Anomalia abierta: el arbol de accesibilidad web queda obsoleto tras cerrar el popup; Android sin verificar.
## R5-D1 mapa nativo, R6e confirmadas y anuncios aparcados

- id: r5-d1-mapa-nativo-r6e-confirmadas-y-anuncios-aparcados-20261026-090554
- type: architecture_decision
- status: active
- platform: kmp
- area: decisiones
- date: 2026-10-26

### Decisiones del usuario (2026-10-26)
- R5-D1: B. Spike de MapLibre Compose en R10 (WMTS del IGN, ~12.000 puntos con agrupación en un móvil real, píldoras con precio y logo); si no cumple, se mantiene osmdroid + MapKit. Razón: osmdroid archivado desde 2024-11.
- R6e confirmadas: E4·A (sin promesa de conversión), E6·B (escala del deslizador por combustible), D2·A (precio máximo solo entre combustibles con la misma escala), D3·A (rótulo Gasolina real con GLP). D1 (valores de la escala) se queda; AdBlue y biogás son supuestos.
- Anuncios y trámite legal (R12a del usuario, R12c, R12d, R12e, R10-ios-anuncios, R12f) aparcados hasta el final del desarrollo; al llegar, explicarle todo para monetizar y publicar.

### Files
- docs/hoja-de-ruta.md
- docs/refactor/20-evaluacion-plataforma.md

## R5-D4 alertas iOS con puente propio; D6 y D7 resueltas

- id: r5-d4-alertas-ios-con-puente-propio-d6-y-d7-resueltas-20261026-091910
- type: architecture_decision
- status: active
- platform: kmp
- area: decisiones
- date: 2026-10-26

### Decisiones del usuario (2026-10-26)
- R5-D4: B. Alertas en iOS con puente propio (BGTaskScheduler + UNUserNotificationCenter) detrás de AlertsControl, comparando kmpworkmanager en el spike de R10; KMPNotifier solo si ahorra código real. iOS decide cuándo corre la tarea: el cada 6 h no está garantizado.
- R5-D6: aplicada A (compartir con portapapeles y aviso, hecho en R7 PR3).
- R5-D7: ficheros sin cambios (nada de FileKit); widget: Android como está y el de iOS se reabre cuando haya cuenta de desarrollador de Apple.
- R5-D5 (anuncios) aparcada con el resto de anuncios.

### Files
- docs/refactor/20-evaluacion-plataforma.md
- docs/hoja-de-ruta.md

## R7 PR5: P5 A, P6 B (cache OPFS en PR6), P7 subdominio de un proveedor facil (Vercel u otro)

- id: r7-pr5-p5-a-p6-b-cache-opfs-en-pr6-p7-subdominio-de-un-prove-20261026-124450
- type: architecture_decision
- status: active
- platform: kmp
- area: web
- date: 2026-10-26

2026-10-26. P5=A: Firefox 157 y WebKit 27.2 (Playwright) probados; fallos: la ruta (OSRM) falla en Firefox y WebKit porque RoutesApi manda User-Agent y el preflight de CORS lo rechaza (decision de plataforma: no enviarlo en wasmJs); el WebKit de Playwright no abre OPFS (pendiente probar Safari real). P6=B: PriceCache sobre OPFS en un PR propio (PR6) antes de publicar. P7: el usuario propone probar un alojamiento facil tipo Vercel; el agente no publica; ojo, el plan Hobby de Vercel es no comercial (los anuncios futuros pedirian Pro); alternativas Netlify o Cloudflare Pages; dominio propio al final. Anuncios y tramite legal aparcados.

## R7 PR6: cache de precios en OPFS (D9 = B) con degradacion a sin cache

- id: r7-pr6-cache-de-precios-en-opfs-d9-b-con-degradacion-a-sin-c-20261026-140003
- type: architecture_decision
- status: active
- platform: kmp
- area: web
- date: 2026-10-26

2026-10-26. PriceCache pasa a suspend; PriceCacheText (Base64 del ProtoBuf con sello) en commonMain y OpfsPriceCache en wasmJsMain sobre la API asincrona de OPFS en el hilo principal (createWritable), fichero clave-v3.txt, TTL 30 min, reloj inyectado. Cualquier fallo de OPFS se traga: sin cache y sin aviso. Medido en Chrome con un trozo (prov-28, 214 KB): sin cache 2049 ms, con cache 939 ms y 0 peticiones, caducada 1307 ms con refresco. WebKit de Playwright: createWritable deja el fichero a 0 bytes, la app va sin cache. Sin verificar: Safari real, cuota con el listado completo de 12 MB, dos pestanas escribiendo.
## Ruta web: ClientIdentity por plataforma y kotlin.Error de fetch traducido a red

- id: ruta-web-clientidentity-por-plataforma-y-kotlin-error-de-fet-20261026-133510
- type: architecture_decision
- status: active
- platform: kmp
- area: network
- date: 2026-10-26

2026-10-26. La ruta fallaba en Firefox y WebKit por dos causas: RoutesApi mandaba User-Agent y el preflight de CORS de OSRM no lo admite (solo X-Requested-With y Content-Type), y el motor Js de Ktor lanza kotlin.Error (Fail to fetch) que ningun catch de Exception ve, asi que la corrutina moria y la pantalla se quedaba en estado inicial. Arreglo: ClientIdentity(userAgent) enlazado en cada platformModule (nativo con valor, web null; nunca datos personales) y un interceptor de HttpSend que traduce exactamente kotlin.Error a IOException (-> AppError.NetworkUnavailable). RouteUiState.searchError y SearchRetryClicked muestran el error con Reintentar tambien en la busqueda de sitios.

## R8: dirección visual intermedia (pastel con degradados) y decisiones D1 a D9

- id: r8-direcci-n-visual-intermedia-pastel-con-degradados-y-decis-20261027-084824
- type: architecture_decision
- status: active
- platform: kmp
- area: ui
- date: 2026-10-27

### Decisiones del usuario (2026-10-27)
D1 intermedia (pastel con degradados; ninguna paleta fijada, HCT por tono para el contraste); D2 GLP integrada con asterisco y desmontable, sin calculadora, ajuste en el editor para abrir en GLP; D3 Adaptive por spike (dependencia a confirmar tras el spike); D4 las cinco ideas de motion; D5 orden de §10; D6 fuente del sistema con cifras tabulares; D7 forma sola, B (código dentro) guardada como alternativa; D8 dos paneles a ~720 dp; D9 cabecera de grupo para empates. Prototipos en docs/designs/prototipos-r8/.

### Files
- docs/designs/2026-10-26-r8-direccion-visual.md
- docs/hoja-de-ruta.md

## R8: guiones de navegador como rojo/verde de lo visual

- id: r8-guiones-de-navegador-como-rojo-verde-de-lo-visual-20261028-131134
- type: architecture_decision
- status: active
- platform: kmp
- area: ui
- date: 2026-10-28

Decisión (2026-10-28): hasta R11, lo visual de R8 se comprueba con tools/web-checks/ (Playwright contra la distribución wasm servida con tools/serve-web.py en 8770): se escribe la comprobación, se ve en rojo sobre la distribución anterior y en verde tras el arreglo. A-11 (P0): el destino del menú y el título se llaman 'Garaje'; el perfil por defecto sigue siendo 'Mi coche'. En web no llega keyup de Escape al campo de texto: actuar en keydown.

### Files
- tools/web-checks/r8-base.mjs
- tools/web-checks/lib.mjs

## R8 P1: adoptar adaptive-navigation3 1.3.0

- id: r8-p1-adoptar-adaptive-navigation3-1-3-0-20261029-084451
- type: architecture_decision
- status: active
- platform: kmp
- area: navigation
- date: 2026-10-29

Decisión (2026-10-29), parada P1: A, adoptar org.jetbrains.compose.material3.adaptive:adaptive-navigation3 1.3.0 en la rama 5 (feat/r8-adaptive). El spike (rama spike/r8-adaptive, informe en docs/refactor/21-spike-adaptive.md) pasó CA1–CA7 salvo la animación predictiva, que probó el usuario a mano. Costes conocidos: @OptIn(ExperimentalMaterial3AdaptiveApi) en cada función que toca la estrategia, PaneScaffoldDirective sin copy() (se construye con su constructor), ancho de lista fijo en 300 dp, la selección sigue en el ViewModel y hay que moverla a la pila, y un aviso nuevo de KLIB (window-core) en iOS.

### Files
- docs/refactor/21-spike-adaptive.md
- docs/plans/2026-10-27-r8-rediseno.md
