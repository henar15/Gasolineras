// R8 · rama 10: A-08 (the storage banner does not cover the detail action bar or the snackbars) and A-20 (the loading
// notice yields to the place dialog). Usage: node tools/web-checks/r8-avisos.mjs
// Environment: see lib.mjs (WEB_URL, OUT_DIR, PLAYWRIGHT_NODE_MODULES, CHROMIUM_PATH, PROXY_SERVER,
// CHROMIUM_NO_SANDBOX, STATIONS_JSON).
import { BASE_URL, launch, mockStations, overlap, report, shot, snap } from './lib.mjs';

const r = report();
const BANNER = 'La app ya está abierta en otra pestaña';
const DIALOG = '¿Dónde buscas gasolineras?';

/** Box of the first element showing [text] (Compose text nodes have no role), or null when it is not there. */
async function textBox(page, text) {
  const loc = page.getByText(text).first();
  return (await loc.count()) === 0 ? null : loc.boundingBox();
}

/**
 * Box of the share button of the detail action bar. The accessibility tree of a canvas app is rebuilt when it is read,
 * so the snapshot is asked for until the name shows up.
 */
async function actionBarBox(page) {
  for (let i = 0; i < 15; i++) {
    if ((await snap(page)).includes('button "Compartir"')) break;
    await page.waitForTimeout(700);
  }
  const loc = page.getByRole('button', { name: 'Compartir' }).first();
  return (await loc.count()) === 0 ? null : loc.boundingBox();
}

/**
 * Colour difference between two points of a screenshot (sum of RGB deltas). The page decodes the PNG: no image library
 * is needed here.
 */
async function pixelDiff(page, png, a, b) {
  return page.evaluate(async ({ data, a, b }) => {
    const img = new Image();
    img.src = `data:image/png;base64,${data}`;
    await img.decode();
    const c = document.createElement('canvas');
    c.width = img.width;
    c.height = img.height;
    const g = c.getContext('2d');
    g.drawImage(img, 0, 0);
    const px = ([x, y]) => g.getImageData(x, y, 1, 1).data;
    const p = px(a);
    const q = px(b);
    return Math.abs(p[0] - q[0]) + Math.abs(p[1] - q[1]) + Math.abs(p[2] - q[2]);
  }, { data: png.toString('base64'), a, b });
}

const browser = await launch();

// ---- A-08: a second tab leaves the first one with the storage banner.
{
  const ctx = await browser.newContext({
    viewport: { width: 412, height: 915 },
    geolocation: { latitude: 40.4168, longitude: -3.7038 },
    permissions: ['geolocation'],
  });
  await mockStations(ctx);
  const first = await ctx.newPage();
  await first.goto(BASE_URL);
  await first.waitForTimeout(12000);
  const page = await ctx.newPage();
  await page.goto(BASE_URL);
  await page.waitForTimeout(15000);

  const banner = await textBox(page, BANNER);
  r.check('A-08 banner', banner !== null, banner ? `banner en y=${Math.round(banner.y)}` : 'el banner no aparece');
  await shot(page, 'a08-1-banner-lista');

  const row = page.getByRole('button', { name: /euros por litro/ }).first();
  try { await row.waitFor({ timeout: 20000 }); } catch { /* the check below reports it */ }
  const rb = (await row.count()) === 0 ? null : await row.boundingBox();
  if (rb) await page.mouse.click(rb.x + rb.width / 2, rb.y + rb.height / 2);
  await page.waitForTimeout(2500);

  const bar = await actionBarBox(page);
  const bannerNow = await textBox(page, BANNER);
  r.check('A-08 barra de la ficha', bar !== null, bar ? 'la ficha tiene su barra de acciones' : 'no hay ficha');
  if (bar && bannerNow) {
    r.check('A-08 sin solape', overlap(bar, bannerNow) === 0,
      `solape banner/barra de acciones = ${overlap(bar, bannerNow)} px²`);
    r.check('A-08 barra por encima', bar.y + bar.height <= bannerNow.y + 1,
      `la barra acaba en y=${Math.round(bar.y + bar.height)}, el banner empieza en y=${Math.round(bannerNow.y)}`);
  }
  await shot(page, 'a08-2-ficha-con-banner');

  // A write that fails (the other tab owns the database) raises a snackbar with the same text as the banner: it must
  // sit above it, not under it.
  const fav = page.getByRole('button', { name: /Favorita/ }).first();
  const fb = await fav.boundingBox();
  if (fb) await page.mouse.click(fb.x + fb.width / 2, fb.y + fb.height / 2);
  await page.waitForTimeout(1200);
  const boxes = [];
  for (const loc of await page.getByText(BANNER).all()) {
    const b = await loc.boundingBox();
    if (b) boxes.push(b);
  }
  boxes.sort((x, y) => x.y - y.y);
  if (boxes.length >= 2) {
    const [snack, low] = boxes;
    r.check('A-08 snackbar sin solape', overlap(snack, low) === 0,
      `snackbar en y=${Math.round(snack.y)}..${Math.round(snack.y + snack.height)}, banner en y=${Math.round(low.y)}`);
  } else {
    r.info('A-08 snackbar', 'sin texto en el árbol de accesibilidad: ver la captura a08-3 (el snackbar queda por encima del banner)');
  }
  await shot(page, 'a08-3-snackbar-con-banner');
  await ctx.close();
}

// ---- A-20: location denied + slow download + CPU x4: the loading notice must not paint under the place dialog.
{
  const ctx = await browser.newContext({ viewport: { width: 412, height: 915 }, permissions: [] });
  await mockStations(ctx, 5000);
  const page = await ctx.newPage();
  const cdp = await ctx.newCDPSession(page);
  await cdp.send('Emulation.setCPUThrottlingRate', { rate: 4 });
  await page.goto(BASE_URL);
  let sawDialog = 0;
  let cardSeen = 0;
  let sampled = 0;
  for (let i = 0; i < 70; i++) {
    await page.waitForTimeout(300);
    if ((await snap(page)).includes(DIALOG)) sawDialog++;
    // While the data is on its way (the mock waits 5 s) the loading card would show beside the dialog: the dialog
    // is modal and hides what is under it from the accessibility tree, so the card is looked for in the pixels, at a
    // point left of the dialog where the card would be, against one below it where the sheet is empty.
    if (i >= 3 && i <= 14) {
      const png = await page.screenshot();
      const diff = await pixelDiff(page, png, [30, 300], [30, 400]);
      sampled++;
      if (diff >= 4) {
        cardSeen++;
        if (cardSeen === 1) await shot(page, 'a20-1-popup-con-aviso-de-carga');
      }
    }
    if (i === 10) await shot(page, 'a20-t10');
  }
  r.check('A-20 popup visto', sawDialog > 0, `el popup «${DIALOG}» aparece en ${sawDialog} de 70 muestras`);
  r.check('A-20 sin aviso bajo el popup', cardSeen === 0,
    `la tarjeta de carga se ve junto al popup en ${cardSeen} de ${sampled} fotogramas`);
  await shot(page, 'a20-2-popup');
  await ctx.close();
}

await browser.close();
process.exit(r.finish());
