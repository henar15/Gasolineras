// R8, branch 0: one check per finding, plus the before/after screenshots.
// Usage: node tools/web-checks/r8-base.mjs antes|despues   (the app served on WEB_URL, default 127.0.0.1:8770)
import { open, snap, tap, box, overlap, shot, report, unnamedButtons } from './lib.mjs';

const phase = process.argv[2] ?? 'despues';
const r = report();
const ROW = /euros por litro/; // a station row of the list: its spoken sentence
const GARAGE = /^(Garaje|Mi coche)$/; // the menu entry, before and after A-11
const lastRow = (s) => s.split('\n').filter((l) => ROW.test(l)).pop() ?? '';

async function openGarage(page) {
  await tap(page, 'button', 'Herramientas');
  await tap(page, 'button', GARAGE, { wait: 2500 });
}

// A-01: the tools button never sits over the detail's action bar, at any width.
for (const w of [360, 412, 820, 1440]) {
  const { browser, page } = await open(w, 900);
  await shot(page, `01-lista_${w}-${phase}`);
  r.check(`A-11 nombres lista@${w}`, unnamedButtons(await snap(page)) === 0, 'ningún botón sin nombre');
  await tap(page, 'button', ROW, { wait: 2500 });
  await shot(page, `04-ficha_${w}-${phase}`);
  const fab = await box(page, 'button', 'Herramientas');
  let worst = 0;
  for (const n of ['Cómo llegar', 'Compartir', 'Favorita']) worst = Math.max(worst, overlap(fab, await box(page, 'button', n)));
  // With two panes the FAB must still be there (over the list): hiding it everywhere is not the fix.
  const fabOk = w < 840 || fab !== null;
  r.check(`A-01@${w}`, worst === 0 && fabOk, `solape máximo FAB∩barra = ${worst} px²; FAB ${fab ? 'visible' : 'oculto'}`);
  await browser.close();
}

// A-07: Escape in the search field closes the suggestions and leaves the detail behind it open.
{
  const { browser, page } = await open(412, 900);
  await tap(page, 'button', ROW, { wait: 2500 });
  await tap(page, 'textbox', 'Buscar gasolinera o ciudad', { wait: 800 });
  await page.keyboard.type('mad', { delay: 80 });
  await page.waitForTimeout(2500);
  const panelOpen = !(await snap(page)).includes('button "Gasolina 95 E5"'); // the chips leave the tree under the panel
  await page.keyboard.press('Escape');
  await page.waitForTimeout(1500);
  await page.screenshot(); // throwaway: headless Chromium only advances the canvas animation when a frame is requested
  await page.waitForTimeout(1500);
  await shot(page, `b2-escape_412-${phase}`);
  const after = await snap(page);
  const chips = after.includes('button "Gasolina 95 E5"');
  const detail = after.includes('button "Cómo llegar"');
  r.check('A-07', panelOpen && chips && detail, `panel abierto antes=${panelOpen}; chips tras Escape=${chips}; ficha sigue=${detail}`);
  await browser.close();
}

// A-09: at the end of the list the last row is clear of the floating buttons.
for (const w of [360, 412, 820, 1440]) {
  const { browser, page } = await open(w, 900);
  await page.mouse.move(Math.min(200, w / 4), 500);
  let tail = '';
  let stable = 0;
  for (let i = 0; i < 80 && stable < 3; i++) {
    await page.mouse.wheel(0, 3000);
    await page.waitForTimeout(600);
    const t = lastRow(await snap(page));
    stable = t === tail ? stable + 1 : 0;
    tail = t;
  }
  await shot(page, `09-final-lista_${w}-${phase}`);
  const last = await page.getByRole('button', { name: ROW }).last().boundingBox();
  const fab = await box(page, 'button', 'Herramientas');
  r.check(`A-09@${w}`, fab !== null && last !== null && overlap(last, fab) === 0, `última fila ∩ FAB = ${overlap(last, fab)} px²; FAB ${fab ? 'visible' : 'ausente'}`);
  await browser.close();
}

// A-02, A-04, A-11, A-13, A-14, A-15: Garage and Refuels at 1440 (and 412 for the screenshots).
for (const w of [412, 1440]) {
  const { browser, page } = await open(w, 900);
  await openGarage(page);
  await shot(page, `07-garaje_${w}-${phase}`);
  const g = await snap(page);
  if (w === 1440) {
    r.check('A-04', /heading "(Garaje|Mi Coche)"/.test(g), 'el título de la pantalla es heading');
    r.check('A-11', /heading "Garaje"/.test(g) && !g.includes('Mi Coche'), 'destino «Garaje», sin «Mi Coche»');
    r.check('A-11 nombres garaje', unnamedButtons(g) === 0, 'ningún botón sin nombre');
    const first = await box(page, 'button', 'Registrar primer repostaje');
    r.check('A-02', first !== null && first.width <= 640, `ancho del botón de repostajes = ${first?.width} px`);
    r.info('A-13/A-15', `ver 07-garaje_1440-${phase} (botón relleno, icono vectorial)`);
  }
  await tap(page, 'button', 'Registrar primer repostaje', { exact: true, wait: 2500 });
  await shot(page, `10-repostajes_${w}-${phase}`);
  const rf = await snap(page);
  if (w === 1440) {
    const ok = rf.includes('Aún no hay repostajes') && rf.includes('button "Registrar primer repostaje"') && !rf.includes('button "Añadir"');
    r.check('A-14', ok, 'estado vacío con título, acción dentro y sin FAB');
  }
  await browser.close();
}

// A-05: is there a slider node in the web tree? (Information: CMP 1.12.2 may not emit it.)
{
  const { browser, page } = await open(412, 900);
  await openGarage(page);
  await tap(page, 'button', /^Editar /, { wait: 2500 });
  await shot(page, `08-editor_412-${phase}`);
  const sliders = (await snap(page)).split('\n').filter((l) => /slider/.test(l));
  r.info('A-05 editor', sliders.length ? sliders.join(' | ') : 'ningún nodo slider en el árbol web');
  await browser.close();
}
{
  const { browser, page } = await open(412, 900);
  await tap(page, 'button', 'Filtros', { exact: true, wait: 2000 });
  await shot(page, `03-filtros_412-${phase}`);
  const sliders = (await snap(page)).split('\n').filter((l) => /slider/.test(l));
  r.info('A-05 filtros', sliders.length ? sliders.join(' | ') : 'ningún nodo slider en el árbol web');
  await browser.close();
}

// A-21 (depends on the day's data: information) and the empty right pane at 1440.
{
  const { browser, page } = await open(1440, 900);
  r.check('NoStationSelected', (await snap(page)).includes('Elige una gasolinera de la lista para ver su ficha.'), 'texto del panel vacío');
  await tap(page, 'button', ROW, { wait: 2500 });
  const repeated = (await snap(page)).split('\n').filter((l) => /\b(Calle|Avenida|Camino|Carretera|Plaza|Paseo) \1\b/i.test(l));
  r.info('A-21', repeated.length ? repeated.join(' | ') : 'sin prefijo repetido en la ficha abierta');
  await browser.close();
}

// Dark theme screenshots.
{
  const { browser, page } = await open(412, 900, 'dark');
  await shot(page, `01-lista_412-oscuro-${phase}`);
  await openGarage(page);
  await shot(page, `07-garaje_412-oscuro-${phase}`);
  await browser.close();
}

process.exit(r.finish());
