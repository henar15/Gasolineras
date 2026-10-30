// R11: screenshots of the main screens for visual review (not a regression test: the fonts differ between machines).
// Usage: node tools/web-checks/r11-capturas.mjs        (MATRIX=full for every combination; ONLY=900-light-en for one)
// Environment: see lib.mjs (WEB_URL, OUT_DIR, PLAYWRIGHT_NODE_MODULES, CHROMIUM_PATH, PROXY_SERVER,
// CHROMIUM_NO_SANDBOX, STATIONS_JSON). The web has no system font scale, so the 150 % case is Android only.
import { mkdirSync, readdirSync, writeFileSync } from 'fs';
import { BASE_URL, OUT, launch, mockStations, snap } from './lib.mjs';

const WORDS = {
  en: { tools: 'Tools', settings: 'Settings', garage: 'Garage', route: 'On my route', favorites: 'Favorites and alerts',
        back: 'Back', filters: 'Filters', closeDetail: 'Close details', row: /euros per liter/ },
  es: { tools: 'Herramientas', settings: 'Ajustes', garage: 'Garaje', route: 'En mi ruta', favorites: 'Favoritas y alertas',
        back: 'Atrás', filters: 'Filtros', closeDetail: 'Cerrar ficha', row: /euros por litro/ },
};

// Widths follow the sizes the Android testing guide proposes (400, 610 and 900 dp).
const SMALL = [
  { width: 400, scheme: 'light', lang: 'en' },
  { width: 400, scheme: 'dark', lang: 'en' },
  { width: 400, scheme: 'light', lang: 'es' },
  { width: 610, scheme: 'light', lang: 'en' },
  { width: 900, scheme: 'light', lang: 'en' },
  { width: 900, scheme: 'dark', lang: 'es' },
];
const FULL = [400, 610, 900].flatMap((width) =>
  ['light', 'dark'].flatMap((scheme) => ['en', 'es'].map((lang) => ({ width, scheme, lang }))));
const MATRIX = (process.env.MATRIX === 'full' ? FULL : SMALL)
  .filter((c) => !process.env.ONLY || `${c.width}-${c.scheme}-${c.lang}` === process.env.ONLY);
const HEIGHT = 915;

const taken = [];
const missed = [];

async function until(page, ok, tries = 20) {
  for (let i = 0; i < tries; i++) {
    if (ok(await snap(page))) return true;
    await page.waitForTimeout(700);
  }
  return false;
}

async function tapName(page, name) {
  const loc = page.getByRole('button', { name, exact: true }).first();
  if ((await loc.count()) === 0) return false;
  const b = await loc.boundingBox();
  if (!b) return false;
  await page.mouse.click(b.x + b.width / 2, b.y + b.height / 2);
  await page.waitForTimeout(1500);
  return true;
}

async function shot(page, ctxName, screen) {
  const file = `${ctxName}__${screen}.jpg`;
  await page.screenshot({ path: `${OUT}${file}`, type: 'jpeg', quality: 80 });
  taken.push({ ctxName, screen, file });
}

/** Opens [open] from the tools menu, takes the screenshot and goes back. */
async function tool(page, ctxName, w, label, screen, { back = true } = {}) {
  // After closing a detail the tools button can take a moment to come back: one retry.
  const opened = async () => (await tapName(page, w.tools)) && (await tapName(page, label));
  if (!(await opened())) {
    await page.waitForTimeout(5000);
    if (!(await opened())) {
      missed.push(`${ctxName} · ${screen}`);
      return false;
    }
  }
  await page.waitForTimeout(1500);
  await shot(page, ctxName, screen);
  if (back && !(await tapName(page, w.back))) missed.push(`${ctxName} · ${screen} (volver)`);
  return true;
}

mkdirSync(OUT, { recursive: true });
const browser = await launch();
for (const c of MATRIX) {
  const w = WORDS[c.lang];
  const ctxName = `${c.width}-${c.scheme}-${c.lang}`;
  const ctx = await browser.newContext({
    viewport: { width: c.width, height: HEIGHT },
    colorScheme: c.scheme,
    locale: c.lang === 'en' ? 'en-US' : 'es-ES',
    geolocation: { latitude: 40.4168, longitude: -3.7038 },
    permissions: ['geolocation'],
  });
  await mockStations(ctx);
  const page = await ctx.newPage();
  await page.goto(BASE_URL);
  await page.waitForTimeout(13000);
  await until(page, (s) => w.row.test(s));
  await shot(page, ctxName, '1-lista');

  // The detail of the first station.
  const row = page.getByRole('button', { name: w.row }).first();
  if ((await row.count()) > 0) {
    const b = await row.boundingBox();
    if (b) { await page.mouse.click(b.x + b.width / 2, b.y + b.height / 2); await page.waitForTimeout(2500); await shot(page, ctxName, '2-ficha'); }
    await tapName(page, w.closeDetail);
  } else {
    missed.push(`${ctxName} · 2-ficha`);
  }

  await tool(page, ctxName, w, w.garage, '3-garaje');
  await tool(page, ctxName, w, w.route, '4-ruta');
  await tool(page, ctxName, w, w.favorites, '5-favoritas');

  // The two sheets keep the accessibility tree modal: each one starts from a fresh load.
  if (await tapName(page, w.filters)) { await page.waitForTimeout(1000); await shot(page, ctxName, '6-filtros'); } else { missed.push(`${ctxName} · 6-filtros`); }
  await page.reload();
  await page.waitForTimeout(12000);
  await tool(page, ctxName, w, w.settings, '7-ajustes', { back: false });
  await ctx.close();
}
await browser.close();

// A page to look at them all together: built from the files in the folder, so a run of one context adds to the rest.
const files = readdirSync(OUT).filter((f) => /^[^_]+__.+\.jpg$/.test(f)).sort();
const parts = files.map((file) => ({ file, ctxName: file.split('__')[0], screen: file.split('__')[1].replace('.jpg', '') }));
const screens = [...new Set(parts.map((t) => t.screen))].sort();
const contexts = [...new Set(parts.map((t) => t.ctxName))];
const cell = (ctxName, screen) => {
  const t = parts.find((x) => x.ctxName === ctxName && x.screen === screen);
  return t ? `<td><a href="${t.file}"><img src="${t.file}" loading="lazy"></a></td>` : '<td class="miss">—</td>';
};
writeFileSync(`${OUT}index.html`, `<!doctype html><meta charset="utf-8"><title>Capturas R11</title>
<style>body{font:14px system-ui;margin:16px}table{border-collapse:collapse}td,th{border:1px solid #8884;padding:4px;vertical-align:top}
img{max-width:220px;display:block}.miss{color:#888;text-align:center}</style>
<h1>Capturas R11</h1><p>Para revisar a ojo, no una prueba de regresión. Filas: anchura (dp) · tema · idioma.</p>
<table><tr><th></th>${screens.map((s) => `<th>${s}</th>`).join('')}</tr>
${contexts.map((c) => `<tr><th>${c}</th>${screens.map((s) => cell(c, s)).join('')}</tr>`).join('\n')}</table>`);

console.log(`${taken.length} capturas en ${OUT}index.html`);
if (missed.length) console.log(`No alcanzadas (${missed.length}): ${missed.join('; ')}`);
process.exit(0);
