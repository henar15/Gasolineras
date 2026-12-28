// Browser checks for the web build (R8). Playwright and Chromium are the ones already installed on this PC (npx cache
// and ms-playwright); they are not project dependencies. Paths come from environment variables, with this PC's values
// as defaults.
import { createRequire } from 'module';
import { mkdirSync, readFileSync } from 'fs';

const NODE_MODULES = process.env.PLAYWRIGHT_NODE_MODULES
  ?? 'C:/Users/Tidop/AppData/Local/npm-cache/_npx/9833c18b2d85bc59/node_modules/';
const CHROMIUM = process.env.CHROMIUM_PATH
  ?? 'C:/Users/Tidop/AppData/Local/ms-playwright/chromium-1217/chrome-win64/chrome.exe';
export const BASE_URL = process.env.WEB_URL ?? 'http://127.0.0.1:8770/';
export const OUT = `${process.env.OUT_DIR ?? 'docs/designs/capturas-r8/rama0'}/`;
mkdirSync(OUT, { recursive: true });

const require = createRequire(NODE_MODULES);
const { chromium } = require('playwright');

/**
 * Launches Chromium. PROXY_SERVER sends the traffic through an egress proxy (local addresses are bypassed) and
 * CHROMIUM_NO_SANDBOX=1 is for running as root in a container; both are unset on this PC.
 */
export function launch() {
  const proxy = process.env.PROXY_SERVER
    ? { server: process.env.PROXY_SERVER, bypass: '127.0.0.1,localhost' }
    : undefined;
  return chromium.launch({
    executablePath: CHROMIUM,
    proxy,
    args: process.env.CHROMIUM_NO_SANDBOX ? ['--no-sandbox'] : [],
  });
}

/**
 * Answers the Ministry's service with the JSON in STATIONS_JSON (a saved copy of EstacionesTerrestres), after delayMs.
 * The real service has no CORS headers for a local origin, so a browser on localhost cannot read it. Does nothing
 * without STATIONS_JSON.
 */
export async function mockStations(ctx, delayMs = 0) {
  if (!process.env.STATIONS_JSON) return;
  const body = readFileSync(process.env.STATIONS_JSON);
  await ctx.route('**/ServiciosRESTCarburantes/PreciosCarburantes/**', async (route) => {
    if (delayMs) await new Promise((r) => setTimeout(r, delayMs));
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      headers: { 'access-control-allow-origin': '*' },
      body,
    });
  });
}

/** Opens the app at w x h with Madrid as the granted location and waits for the first load. */
export async function open(w, h, scheme = 'light', settle = 12000) {
  const browser = await launch();
  const ctx = await browser.newContext({
    viewport: { width: w, height: h },
    colorScheme: scheme,
    deviceScaleFactor: 1,
    geolocation: { latitude: 40.4168, longitude: -3.7038 },
    permissions: ['geolocation'],
  });
  await mockStations(ctx);
  const page = await ctx.newPage();
  await page.goto(BASE_URL);
  await page.waitForTimeout(settle);
  return { browser, page };
}

export const snap = (page) => page.locator('body').ariaSnapshot();

export const byRole = (page, role, name, exact = false) => page.getByRole(role, { name, exact }).first();

/** Clicks the centre of the element: Compose paints on a canvas, the accessibility node only gives the box. */
export async function tap(page, role, name, { exact = false, wait = 1200 } = {}) {
  const b = await byRole(page, role, name, exact).boundingBox();
  if (!b) throw new Error(`no box for ${role} ${name}`);
  await page.mouse.click(b.x + b.width / 2, b.y + b.height / 2);
  await page.waitForTimeout(wait);
}

/** Box of the element, or null when it is not in the tree (waiting for it would just time out). */
export async function box(page, role, name, exact = true) {
  const loc = byRole(page, role, name, exact);
  return (await loc.count()) === 0 ? null : loc.boundingBox();
}

/** Overlapping area of two boxes in px² (0 if one is missing). */
export function overlap(a, b) {
  if (!a || !b) return 0;
  const x = Math.max(0, Math.min(a.x + a.width, b.x + b.width) - Math.max(a.x, b.x));
  const y = Math.max(0, Math.min(a.y + a.height, b.y + b.height) - Math.max(a.y, b.y));
  return Math.round(x * y);
}

/** Buttons with no accessible name in a snapshot ("- button" or "- button:" alone on a line). */
export const unnamedButtons = (s) => s.split('\n').filter((l) => /^\s*- button\s*:?\s*$/.test(l)).length;

export const shot = (page, name) => page.screenshot({ path: `${OUT}${name}.jpg`, type: 'jpeg', quality: 80 });

/** Collects PASS/FAIL/INFO lines; finish() prints them and returns the exit code. */
export function report() {
  const lines = [];
  return {
    check(id, ok, detail) { lines.push(`${ok ? 'PASS' : 'FAIL'} ${id} · ${detail}`); },
    info(id, detail) { lines.push(`INFO ${id} · ${detail}`); },
    finish() {
      console.log(lines.join('\n'));
      return lines.some((l) => l.startsWith('FAIL')) ? 1 : 0;
    },
  };
}
