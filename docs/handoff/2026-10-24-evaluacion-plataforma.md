# Traspaso: R5 evaluación `expect/actual` frente a biblioteca (2026-10-24)

**Estado**: hecho (solo documentación). Rama `docs/evaluacion-plataforma` desde `master` 654d69a; sin push, PR ni merge. Sin código, Gradle ni dependencias tocados.

- **Informe**: `docs/refactor/20-evaluacion-plataforma.md` (inventario, evaluación por pieza, tabla resumen, efecto en la hoja de ruta, decisiones R5-D1…R5-D7, lo no verificado, fuentes del 2026-10-24). Redactado por un subagente Opus a partir de una hoja de hechos verificada; revisado por la sesión principal.
- **Hoja de ruta**: R5 marcada; resultado añadido; R7 (sin «cuatro `expect`»; mapa y ubicación según R5), R10 (contenido concretado) y R10-ios-anuncios (`actual` de iOS) ajustados. Las dependencias de R7 y R10 no cambian.
- **Hallazgos**: 13 `expect` + `AppDatabaseConstructor`; MapLibre Compose 0.20.0 sin `wasm-js`; osmdroid archivado (2024-11-20); Compass 4.0.1 con `wasm-js` pero sin Play Services por defecto; KMPNotifier no sustituye a `AlertsWorker`.

## Decisiones pendientes del usuario (A/B/C con pros y contras en el informe §5)
- R5-D1 mapa Android/iOS (recomendada B: spike de MapLibre Compose en R10) — bloquea R10.
- R5-D2 mapa web (C: sin mapa en R7; A en R10) — bloquea R7.
- R5-D3 ubicación (B: `navigator.geolocation` solo en web) — bloquea R7.
- R5-D4 alertas iOS (B: puente propio `BGTaskScheduler`) — bloquea R10.
- R5-D5 anuncios (A, confirma D7-A), R5-D6 enlaces y compartir (A), R5-D7 ficheros y widget (A).

## Siguiente paso exacto
1. El usuario responde R5-D1…D7 de una en una. 2. `mobiai brain save` con las decisiones (no hecho: no hay decisiones aún). 3. Empezar el plan de R7 con R5-D2 y D3 resueltas.

## Notas
- El documento está en `docs/refactor/`, no en `docs/designs/` como decía R5 (indicado en la hoja de ruta).
- Sin verificar: licencia del wrapper `maplibre-compose`, rendimiento y WMTS del IGN, `LocalUriHandler`/`LocalClipboard` en `wasmJs`, Compass en nuestro flujo, `kmpworkmanager`.
- No existe un tipo `StationMap` en el código; el contrato son `SingleStationMap` y `StationsMap`, aunque `AGENTS.md` §6 y el brain D20 lo nombran.
- Skills sugeridas: `mobiai-mobile-planning`, `mobiai-kmp`, `mobiai-brain`.
