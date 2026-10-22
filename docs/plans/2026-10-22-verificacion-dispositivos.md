# Verificación en dispositivos (R1) Plan de implementación

> **Para agentes:** ejecutar con `mobiai-mobile-executing-plans-with-subagents`: un subagente por tarea, la sesión principal coordina y revisa (`AGENTS.md` §1). Anunciar cada skill con `Usando mobiai-<nombre> para <acción>`. Los pasos usan casillas `- [ ]` y se marcan al terminar cada tarea. La sesión principal solo hace lo que exige tu confirmación (T3) y revisa capturas.

## Skills y subagentes por tarea

| Tarea | Skill de MobiAI | Subagente | Notas |
|---|---|---|---|
| T1 entorno | `mobiai-android-device` | `general-purpose` | Solo adb y emulador; informa del resultado en 5 líneas |
| T2 tableta | `mobiai-android-device`, `mobiai-mobile-verification` | `general-purpose` | Devuelve las capturas y lo que ve; la sesión principal las revisa |
| T3 workflow iOS | `mobiai-ios-build` | sesión principal | Pide tu OK antes de lanzar; no se delega |
| T4 informe Android | `mobiai-mobile-verification` | `general-purpose` | Escribe el informe con las capturas ya revisadas |
| T5 iOS | `mobiai-ios-device` | sesión principal | Lo hace el usuario; yo vuelco su resultado |
| T6 arreglos | `mobiai-mobile-debugging`, `mobiai-mobile-tdd`, `mobiai-write-tests`, `mobiai-kmp` | un `general-purpose` por fallo | Antes de cambiar una firma, `callsites`; después, `auditor` |
| T7 cierre | `mobiai-mobile-verification`, `mobiai-mobile-finishing-branch` | `auditor` | Tests, detekt y puerta de iOS; el PR solo con orden y `mobiai-create-pr` |

Antes de decidir arquitectura en T6: `mobiai brain context`; después, `mobiai brain save` con lo duradero.

**Objetivo:** comprobar en Android (emulador) e iOS (`.ipa`) lo que no se ha ejecutado tras el refactor, documentarlo en `docs/verificacion/` con capturas y arreglar o derivar los fallos.

**Arquitectura:** sin cambios de código previstos. Solo documentación y capturas; si aparece un fallo pequeño se arregla con test primero (`AGENTS.md` §7), y si es grande pasa a un bloque nuevo de `docs/hoja-de-ruta.md`.

**Stack:** Android SDK (emulador, adb), GitHub Actions (`.github/workflows/ios.yml`), Sideloadly.

**Plataforma:** KMP (Android + iOS).

**Rama:** `test/verificacion-dispositivos`, desde `origin/master` (ya creada, sin upstream). **Sin `push`, PR ni merge sin orden expresa** (`AGENTS.md` §9).

---

## Estado actual (ejecutado antes de este plan; se rehace lo que falle la revisión)

Se empezó sin plan por error; queda aquí como registro y se revisa en T1. Entorno: AVD `Pixel_9a` (Android 36.1, Play Store), APK debug de `master`, ubicación simulada en Madrid.

| Comprobación | Resultado | Captura |
|---|---|---|
| Arranque, lista y mapa con datos reales | OK (208 gasolineras) | `02-lista-madrid.jpg` |
| Ficha en hoja del mapa, gráfico, banner de anuncios (ID de prueba) | OK | `04`, `15` |
| Favorita persistida en Room y reapertura | OK | `07`, `10-favorita-con-aviso.jpg` |
| Aviso de bajada: diálogo, umbral 1,700, `AlertsWorker` programado | OK | `08`, `09` |
| Notificación de bajada (canal `price-alerts`) y su toque abre Favoritas | OK | `11`, `12` |
| «Atrás» en Android: Favoritas → mapa con ficha → ficha plegada | OK | `13`, `14` |
| Widget «Gasolinera más barata cerca» con datos, su toque abre la app | OK | `16`, `17` |
| Hoja del mapa en tableta | **Pendiente** (el intento con `wm size` rompió el SystemUI del emulador) | — |
| iOS (`.ipa`, atrás de Navigation 3, Room, transiciones) | **Pendiente** | — |

**Observaciones sin diagnosticar** (a registrar en T4, no a arreglar ya):
- Hoja del mapa plegada: queda un hueco en blanco grande bajo «Ver ficha / Cómo llegar» (`14-atras-2.jpg`).
- Ruido del emulador, no de la app: `com.google.android.bluetooth` falla en bucle («Bluetooth keeps stopping») y el SystemUI se cae si se cambia el tamaño con `adb shell wm size`. Contramedidas: `adb shell svc bluetooth disable` y un AVD de tableta real, no `wm size`.

---

## Estructura de ficheros

- Crear: `docs/verificacion/2026-10-22-android.md` (resultado Android), `docs/verificacion/2026-10-22-ios.md` (resultado iOS), `docs/verificacion/capturas/` (ya existe).
- Modificar: `docs/hoja-de-ruta.md` (casilla R1 y, si hace falta, bloques nuevos), `~/.android/avd/Tablet_Test.avd/config.ini` (fuera del repo).
- No se toca código de `shared/` ni `androidApp/` salvo un arreglo pequeño de T6.

## Dependencias y paralelismo

```
T1 ──► T2 (tableta) ──► T4 (informe Android) ──┐
T3 (workflow iOS, necesita OK) ──► T5 (iOS) ───┴──► T6 (arreglos) ──► T7 (cierre)
```

T3 puede lanzarse ya y corre en GitHub mientras se hace T2. Los workflows corren sobre `master` (R1 no cambia código), así que **no hace falta empujar esta rama**.

---

### Task 1: Limpiar capturas y recuperar el entorno

**Files:**
- Delete: `docs/verificacion/capturas/_tmp.png`, `10-estado.png`, `18-tableta-vertical.png`, `19-tableta-horizontal.png` (descartes o en negro)
- Modify: `~/.android/avd/Tablet_Test.avd/config.ini`

- [x] **Step 1: Borrar las capturas descartadas** (son nuestras, sin seguimiento en git)

```bash
rm docs/verificacion/capturas/_tmp.png docs/verificacion/capturas/10-estado.png docs/verificacion/capturas/18-tableta-vertical.png docs/verificacion/capturas/19-tableta-horizontal.png
```

- [x] **Step 2: Comprobar el AVD clonado**

```bash
ls ~/.android/avd; grep -E "^(AvdId|avd.ini.displayname|hw.lcd.(width|height|density)|hw.device.name|skin.name)" ~/.android/avd/Tablet_Test.avd/config.ini; cat ~/.android/avd/Tablet_Test.ini
```

Esperado: existe `Tablet_Test.avd` con la pantalla del Pixel 9a. Si el clon quedó a medias por el cuelgue, repetirlo: `rm -rf ~/.android/avd/Tablet_Test.* && cp -r ~/.android/avd/Pixel_9a.avd ~/.android/avd/Tablet_Test.avd && cp ~/.android/avd/Pixel_9a.ini ~/.android/avd/Tablet_Test.ini`.

- [x] **Step 3: Convertirlo en tableta** (Pixel Tablet: 2560×1600, 320 dpi)

Editar `config.ini`: `AvdId=Tablet_Test`, `avd.ini.displayname=Tablet_Test`, `hw.lcd.width=1600`, `hw.lcd.height=2560`, `hw.lcd.density=320`, `hw.device.name=pixel_tablet`; borrar la línea `skin.name`/`skin.path` si existe. En `Tablet_Test.ini`: `path=` y `path.rel=avd/Tablet_Test.avd`.

- [x] **Step 4: Arrancar sin snapshot y comprobar que el sistema no está roto**

```bash
"$LOCALAPPDATA/Android/Sdk/emulator/emulator" -avd Tablet_Test -no-snapshot &
adb wait-for-device; adb shell svc bluetooth disable; adb shell wm dismiss-keyguard
adb shell dumpsys window | grep isKeyguardShowing
```

Esperado: `isKeyguardShowing=false`. Si el SystemUI sigue en bucle, cold boot con `-wipe-data`.

---

### Task 2: Hoja del mapa en tableta

**Files:** capturas `18-tableta-vertical.jpg`, `19-tableta-horizontal.jpg`, `20-tableta-ficha.jpg`.

- [x] **Step 1: Instalar y abrir con ubicación**

```bash
./gradlew :androidApp:assembleDebug --console=plain -q 2>&1 | tail -15
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
adb shell pm grant com.example.gasolineras android.permission.ACCESS_FINE_LOCATION
adb shell pm grant com.example.gasolineras android.permission.POST_NOTIFICATIONS
adb shell am start -n com.example.gasolineras/.MainActivity
adb emu geo fix -3.7038 40.4168
```

- [x] **Step 2: Vertical, lista + ficha de una gasolinera** — captura `18` y `20`. Esperado: un panel de lista/mapa y la ficha sin recortar texto ni solapes; sin hueco en blanco como en móvil.

- [x] **Step 3: Horizontal** (`adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1`) — captura `19`. Esperado: dos paneles (`TwoPanes` en `ExploreHost`), seleccionar una estación actualiza el panel derecho.

- [x] **Step 4: Rotar con la ficha abierta** y comprobar que mantiene selección y filtros. Volver a vertical con `user_rotation 0`.

---

### Task 3: Lanzar el workflow de iOS (requiere tu OK)

Gasta minutos de macOS (el workflow es manual a propósito). **Pide confirmación antes de lanzarlo.**

- [x] **Step 1: Lanzar sobre `master`**

```bash
gh workflow run ios.yml --ref master
gh run list --workflow ios.yml --limit 1
```

- [x] **Step 2: Cuando termine, descargar `Gasolineras.ipa`** (artefacto del run; pedir confirmación con nombre, origen y tamaño antes de descargarlo) a una carpeta nueva y vacía fuera del repo.

---

### Task 4: Informe de Android

**Files:** Create `docs/verificacion/2026-10-22-android.md`

- [x] **Step 1: Escribir el informe** con: entorno (AVD, versión de Android, build de `master` con el hash de `git rev-parse --short origin/master`), la tabla de «Estado actual» más tableta (T2), cada observación con captura, y el veredicto por pieza (alerta, widget, banner, hoja del mapa, atrás).
- [x] **Step 2: Comprobar que cada captura enlazada existe**

```bash
grep -o 'capturas/[^) ]*' docs/verificacion/2026-10-22-android.md | sort -u | while read f; do test -f "docs/verificacion/$f" || echo "FALTA $f"; done
```

Esperado: sin salida.

- [x] **Step 3: Commit** (solo documentos; ver T7 para el mensaje y la línea `Co-Authored-By`).

---

### Task 5: Verificación en iOS (la haces tú)

**Files:** Create `docs/verificacion/2026-10-22-ios.md`

- [ ] **Step 1: Instalar el `.ipa` con Sideloadly** (Apple ID personal).
- [ ] **Step 2: Checklist** que me devuelves con capturas o con una línea por punto:
  1. Arranca y se ve la lista y el mapa (MapKit).
  2. Favorita → reabrir la app: sigue ahí (Room).
  3. **Atrás de Navigation 3 (CMP-9338)**: Favoritas → atrás con el gesto del borde, y desde la ficha → atrás; no debe cerrar la app ni dejar la pantalla en blanco.
  4. Transiciones entre pantallas sin parpadeos.
  5. Alertas y anuncios: no existen en iOS todavía (R10); solo confirmar que no fallan.
- [ ] **Step 3: Volcar el resultado en el informe.** Si el atrás falla, abrir el bloque `fix/navegacion-ios` (plan B: `navigation-compose` solo en iOS) en `docs/hoja-de-ruta.md` justo después de R1.

---

### Task 6: Arreglos

- [ ] **Step 1: Clasificar cada fallo de T2/T5** — pequeño (una pantalla, una causa clara) o grande.
- [ ] **Step 2: Pequeños, uno por commit, con test fallido antes** (`mobiai-mobile-tdd`; si es de UI sin test posible, decirlo en el commit). Verificación completa de T7.
- [ ] **Step 3: Grandes** a un bloque nuevo en `docs/hoja-de-ruta.md`, no a este PR. Candidato a confirmar en T2: el hueco en blanco de la hoja plegada (R8 ya cubre «la hoja del mapa en tableta»; si es solo de móvil, bloque propio).

---

### Task 7: Cierre

- [ ] **Step 1: Marcar R1** en `docs/hoja-de-ruta.md` (`### - [x] R1 ...`) y anotar una línea con el resultado y lo que cambia para los siguientes (R5 usa el resultado de iOS; R10 depende de iOS en marcha).
- [ ] **Step 2: Verificación** (`mobiai-mobile-verification`; solo si T6 tocó código)

```bash
./gradlew :shared:testAndroidHostTest --console=plain -q 2>&1 | tail -30
./gradlew :shared:detekt --console=plain -q 2>&1 | tail -30
./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:compileKotlinIosArm64 :shared:compileIosMainKotlinMetadata :shared:compileTestKotlinIosSimulatorArm64 --console=plain -q 2>&1 | tail -30
```

Esperado: 341 tests en verde (línea base), sin hallazgos nuevos y la puerta de iOS en verde. Con corrutinas, tres veces con `--rerun-tasks`.

- [ ] **Step 3: Commit propuesto**

```bash
git add docs/plans/2026-10-22-verificacion-dispositivos.md docs/verificacion docs/hoja-de-ruta.md
git commit -m "docs: verificación en dispositivos (R1)" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

- [ ] **Step 4: Traspaso** (`AGENTS.md` §1): `docs/handoff/2026-10-22-verificacion-dispositivos-r1.md` con el formato de `/handoff` (estado, problemas abiertos, siguiente paso exacto, skills sugeridas). Cita el plan, los informes de `docs/verificacion/` y los commits por ruta o hash, sin copiarlos. Las decisiones duraderas van a `mobiai brain save`, no al traspaso. La skill `handoff` solo la puedes invocar tú con `/handoff` (guarda en la carpeta temporal por defecto: aquí va en `docs/handoff/`); si prefieres, lo escribo yo a mano con ese formato.
- [ ] **Step 5: Proponer** seguir en una sesión nueva con el siguiente bloque (R2, R4 o R6). El PR (`mobiai-create-pr`) solo cuando lo pidas.

---

## Auto-revisión

- **Cobertura de R1:** notificación y `AlertsWorker` (hecho), widget (hecho), banner (hecho), hoja del mapa en tableta (T2), `.ipa` y atrás de Navigation 3, Room y transiciones (T3, T5), documentación con capturas (T4, T5), fallos pequeños/grandes y bloque `fix/navegacion-ios` (T6).
- **Marcadores pendientes:** ninguno. Las decisiones abiertas están en «Te toca».
- **Te toca:** (1) aprobar el plan; (2) OK para lanzar el workflow de iOS y para descargar el `.ipa`; (3) instalar con Sideloadly y pasarme el checklist de T5.
