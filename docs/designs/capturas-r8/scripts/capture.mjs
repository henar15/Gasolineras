import { open, snap, OUT, tap, shot } from './lib.mjs';
import fs from 'fs';
const w = Number(process.argv[2]), scheme = process.argv[3];
const h = w >= 1000 ? 900 : w >= 800 ? 1180 : 900;
const tag = `${w}-${scheme === 'light' ? 'claro' : 'oscuro'}`;
const menu = async (p, it) => { await tap(p, 'button', 'Herramientas'); await tap(p, 'button', it, { exact: true, wait: 2500 }); };
const flows = {
  '01-explorar-lista': async (p) => {},
  '04b-ficha-seleccionada-lista': async (p) => { await tap(p, 'button', 'PLENERGY', { wait: 2500 }); },
  '02-explorar-menu': async (p) => { await tap(p, 'button', 'Herramientas'); await p.waitForTimeout(1000); },
  '03-explorar-filtros': async (p) => { await tap(p, 'button', 'Filtros', { wait: 2000 }); },
  '04-ficha': async (p) => { await tap(p, 'button', 'BALLENOIL', { wait: 2500 }); },
  '05-ficha-abajo': async (p) => { await tap(p, 'button', 'BALLENOIL', { wait: 2500 }); await p.mouse.move(w >= 1000 ? w * 0.75 : w / 2, h * 0.6); await p.mouse.wheel(0, 1500); await p.waitForTimeout(1500); },
  '06-perfiles': async (p) => { await tap(p, 'button', 'Perfil: Mi coche', { wait: 2000 }); },
  '07-garaje': async (p) => { await menu(p, 'Mi coche'); },
  '08-editor-coche': async (p) => { await menu(p, 'Mi coche'); await tap(p, 'button', 'Editar Mi coche', { wait: 2500 }); },
  '09-editor-coche-abajo': async (p) => { await menu(p, 'Mi coche'); await tap(p, 'button', 'Editar Mi coche', { wait: 2500 }); await p.mouse.move(w / 2, h * 0.6); await p.mouse.wheel(0, 2500); await p.waitForTimeout(1500); },
  '10-repostajes-pantalla': async (p) => { await menu(p, 'Mi coche'); await tap(p, 'button', 'Mis Repostajes', { exact: false, wait: 2500 }); },
  '10b-repostajes-hoja': async (p) => { await menu(p, 'Mi coche'); await tap(p, 'button', 'Registrar primer repostaje', { wait: 2500 }); },
  '11-ruta': async (p) => { await menu(p, 'En mi ruta'); },
  '12-glp': async (p) => { await menu(p, '¿Me conviene el GLP?'); },
  '13-favoritas-vacio': async (p) => { await menu(p, 'Favoritas y alertas'); },
  '14-ajustes': async (p) => { await menu(p, 'Ajustes'); },
};
for (const [k, f] of Object.entries(flows)) {
  let b;
  try {
    const o = await open(w, h, scheme, 'granted'); b = o.browser;
    await f(o.page);
    await shot(o.page, `${k}_${tag}`);
    fs.writeFileSync(`aria/${k}_${tag}.txt`, await snap(o.page));
  } catch (e) { console.log('FAIL', tag, k, String(e).split('\n')[0]); }
  finally { await b?.close(); }
}
// sin ubicación
let b;
try {
  const o = await open(w, h, scheme, 'denied', {}, 2500); b = o.browser; const p = o.page;
  await shot(p, `15a-sin-ubicacion-2s_${tag}`);
  await p.waitForTimeout(10000);
  await shot(p, `15-sin-ubicacion-popup_${tag}`);
  await tap(p, 'button', 'Ahora no', { wait: 2000 });
  await shot(p, `16-sin-ubicacion-chip_${tag}`);
} catch (e) { console.log('FAIL', tag, 'sin-ubicacion', String(e).split('\n')[0]); } finally { await b?.close(); }
console.log('done', tag);
