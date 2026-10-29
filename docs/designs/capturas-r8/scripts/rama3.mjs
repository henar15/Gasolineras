// Capturas de la rama 3 (empates, PriceTag, selección que se desplaza, reducir movimiento).
// Uso: node rama3.mjs <url> <carpeta de salida>; Playwright y Chromium los pone el entorno.
import { createRequire } from 'module';
import fs from 'fs';

// Playwright viene instalado globalmente (NODE_PATH); los módulos ES no leen NODE_PATH.
const { chromium } = createRequire(import.meta.url)('playwright');

const [url = 'http://127.0.0.1:8770/', out = '.'] = process.argv.slice(2);
// El servidor local no debe pasar por el proxy de salida, si lo hay.
const proxy = process.env.HTTPS_PROXY
  ? { server: process.env.HTTPS_PROXY, bypass: '127.0.0.1,localhost' }
  : undefined;
const madrid = { latitude: 40.4168, longitude: -3.7038 };

async function open(w, h, scheme, extra = {}) {
  const browser = await chromium.launch({ proxy });
  const ctx = await browser.newContext({
    viewport: { width: w, height: h }, colorScheme: scheme, deviceScaleFactor: 1,
    geolocation: madrid, permissions: ['geolocation'], ...extra,
  });
  const page = await ctx.newPage();
  await page.goto(url);
  await page.waitForTimeout(20000);
  return { browser, page };
}

async function tap(page, role, name, wait = 1500, exact = false) {
  const box = await page.getByRole(role, { name, exact }).first().boundingBox();
  if (!box) throw new Error(`sin caja: ${role} ${name}`);
  await page.mouse.click(box.x + box.width / 2, box.y + box.height / 2);
  await page.waitForTimeout(wait);
}

const shot = (page, name) => page.screenshot({ path: `${out}/${name}.png` });
const aria = async (page, name) => fs.writeFileSync(`${out}/${name}.txt`, await page.locator('body').ariaSnapshot());

const runs = {
  async '412-barata'() {
    const { browser, page } = await open(412, 900, 'light');
    await tap(page, 'radio', 'Barata', 2500).catch(() => tap(page, 'button', 'Barata', 2500));
    await shot(page, '412-barata'); await aria(page, '412-barata');
    await browser.close();
  },
  async '412-cerca'() {
    const { browser, page } = await open(412, 900, 'dark');
    await tap(page, 'radio', 'Cerca', 2500).catch(() => tap(page, 'button', 'Cerca', 2500));
    await shot(page, '412-cerca'); await aria(page, '412-cerca');
    await browser.close();
  },
  async '1440-seleccion'() {
    const { browser, page } = await open(1440, 900, 'light');
    await tap(page, 'radio', 'Barata', 2500).catch(() => tap(page, 'button', 'Barata', 2500));
    const rows = page.getByRole('button').filter({ hasText: /€/ });
    const first = await rows.nth(1).boundingBox();
    if (first) { await page.mouse.click(first.x + 40, first.y + first.height / 2); await page.waitForTimeout(2500); }
    await shot(page, '1440-seleccion-1');
    const third = await rows.nth(3).boundingBox();
    if (third) { await page.mouse.click(third.x + 40, third.y + third.height / 2); await page.waitForTimeout(150); }
    await shot(page, '1440-seleccion-en-marcha');
    await page.waitForTimeout(2000);
    await shot(page, '1440-seleccion-2'); await aria(page, '1440-seleccion-2');
    await browser.close();
  },
  async '1440-reducir-movimiento'() {
    const { browser, page } = await open(1440, 900, 'light', { reducedMotion: 'reduce' });
    await tap(page, 'radio', 'Barata', 2500).catch(() => tap(page, 'button', 'Barata', 2500));
    const rows = page.getByRole('button').filter({ hasText: /€/ });
    const first = await rows.nth(1).boundingBox();
    if (first) { await page.mouse.click(first.x + 40, first.y + first.height / 2); await page.waitForTimeout(2500); }
    const third = await rows.nth(3).boundingBox();
    if (third) { await page.mouse.click(third.x + 40, third.y + third.height / 2); await page.waitForTimeout(150); }
    await shot(page, '1440-reducir-movimiento-150ms');
    await browser.close();
  },
};

for (const [name, run] of Object.entries(runs)) {
  try { await run(); console.log('ok', name); } catch (e) { console.log('FAIL', name, String(e).split('\n')[0]); }
}
