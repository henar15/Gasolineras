// R9: the app in English (and the Spanish one unchanged). Usage: LOCALE=en-US node tools/web-checks/r9-ingles.mjs
// Environment: see lib.mjs, plus LOCALE (en-US by default; es-ES checks that Spanish is untouched).
import { BASE_URL, launch, mockStations, report, shot, snap, tap } from './lib.mjs';

const locale = process.env.LOCALE ?? 'en-US';
const english = locale.startsWith('en');
const r = report();

// Words only the Spanish texts have: none may show in the English app.
const SPANISH = /\b(Gasolina|Barata|Cerca|Mejor|Filtros|Ajustes|gasolineras|Buscar|Cómo llegar|Abierta|Cerrada|Favorita|Compartir|Horario|Todos los precios|Limpiar|Herramientas|Perfil|euros por litro|Distancia máxima|Ver ficha)\b/;
const EXPECT = english
  ? { fuel: 'Petrol 95 E5', summary: /stations nearby/, sort: 'Cheapest', filters: 'Filters', maxDistance: 'Maximum distance', allPrices: 'All prices' }
  : { fuel: 'Gasolina 95 E5', summary: /gasolineras cerca/, sort: 'Barata', filters: 'Filtros', maxDistance: 'Distancia máxima', allPrices: 'Todos los precios' };

/** Snapshot taken until [ok] holds on it (the accessibility tree of a canvas app is rebuilt when it is read). */
async function until(page, ok, tries = 20) {
  let s = '';
  for (let i = 0; i < tries; i++) {
    s = await snap(page);
    if (ok(s)) return s;
    await page.waitForTimeout(700);
  }
  return s;
}

const browser = await launch();
const ctx = await browser.newContext({
  viewport: { width: 412, height: 915 },
  locale,
  geolocation: { latitude: 40.4168, longitude: -3.7038 },
  permissions: ['geolocation'],
});
await mockStations(ctx);
const page = await ctx.newPage();
await page.goto(BASE_URL);
await page.waitForTimeout(14000);

const list = await until(page, (s) => s.includes(EXPECT.fuel));
await shot(page, `${locale}-1-lista`);
const lang = await page.evaluate(() => document.documentElement.lang);
r.check('página · lang', lang === (english ? 'en' : 'es'), `<html lang="${lang}">`);
r.check('lista · combustible', list.includes(`button "${EXPECT.fuel}"`), `«${EXPECT.fuel}» en los chips`);
r.check('lista · resumen', EXPECT.summary.test(list), `resumen ${EXPECT.summary}`);
r.check('lista · orden', list.includes(`button "${EXPECT.sort}"`), `«${EXPECT.sort}» en el selector de orden`);
const residual = (s) => s.split('\n').filter((l) => SPANISH.test(l)).slice(0, 3).map((l) => l.trim().slice(0, 90));
if (english) r.check('lista · sin español', residual(list).length === 0, residual(list).join(' | ') || 'sin palabras en español');

// Filters sheet.
await tap(page, 'button', EXPECT.filters, { exact: true, wait: 1500 });
const filters = await until(page, (s) => s.includes(EXPECT.maxDistance));
await shot(page, `${locale}-2-filtros`);
r.check('filtros · texto', filters.includes(EXPECT.maxDistance), `«${EXPECT.maxDistance}»`);
if (english) r.check('filtros · sin español', residual(filters).length === 0, residual(filters).join(' | ') || 'sin palabras en español');
// A fresh load: the filters sheet keeps the accessibility tree modal and hides the list behind it.
await page.reload();
await page.waitForTimeout(12000);

// Detail of the first station.
await until(page, (t) => /euros (por litro|per liter)/.test(t));
const row = page.getByRole('button', { name: /(euros por litro|euros per liter)/ }).first();
try { await row.waitFor({ timeout: 15000 }); } catch { /* reported below */ }
const rb = (await row.count()) === 0 ? null : await row.boundingBox();
if (rb) await page.mouse.click(rb.x + rb.width / 2, rb.y + rb.height / 2);
await page.waitForTimeout(2500);
const detail = await until(page, (s) => s.includes(EXPECT.allPrices));
await shot(page, `${locale}-3-ficha`);
if (process.env.DEBUG_SNAP) console.log(detail.split('\n').slice(0, 30).join('\n'));
r.check('ficha · precios', detail.includes(EXPECT.allPrices), `«${EXPECT.allPrices}»`);
if (english) r.check('ficha · sin español', residual(detail).length === 0, residual(detail).join(' | ') || 'sin palabras en español');

await browser.close();
process.exit(r.finish());
