import { createRequire } from 'module';
const require = createRequire('C:/Users/Tidop/AppData/Local/npm-cache/_npx/9833c18b2d85bc59/node_modules/');
export const { chromium } = require('playwright');
export const OUT = 'C:/Users/Tidop/AppData/Roaming/warp/Warp/data/worktrees/GasolinerasKMP/r8-auditoria/docs/designs/capturas-r8/';
export async function open(w, h, scheme, geo, extra = {}, settle = 12000) {
  const browser = await chromium.launch({ executablePath: 'C:/Users/Tidop/AppData/Local/ms-playwright/chromium-1217/chrome-win64/chrome.exe' });
  const ctx = await browser.newContext({ viewport: { width: w, height: h }, colorScheme: scheme, deviceScaleFactor: 1, ...extra,
    ...(geo === 'granted' ? { geolocation: { latitude: 40.4168, longitude: -3.7038 }, permissions: ['geolocation'] } : {}) });
  const page = await ctx.newPage();
  await page.goto('http://127.0.0.1:8770/');
  await page.waitForTimeout(settle);
  return { browser, ctx, page };
}
export const snap = async (page) => page.locator('body').ariaSnapshot();
export async function tap(page, role, name, opts = {}) {
  const loc = page.getByRole(role, { name, exact: opts.exact ?? false }).nth(opts.nth ?? 0);
  const b = await loc.boundingBox();
  if (!b) throw new Error('no box for ' + role + ' ' + name);
  await page.mouse.click(b.x + b.width / 2, b.y + b.height / 2);
  await page.waitForTimeout(opts.wait ?? 1200);
}
export async function shot(page, name) { await page.screenshot({ path: OUT + name + '.jpg', type: 'jpeg', quality: 80 }); }
