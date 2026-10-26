import { open, snap, OUT, tap, shot } from './lib.mjs';
const box = async (p, role, name, nth = 0) => p.getByRole(role, { name, exact: true }).nth(nth).boundingBox();
const inter = (a, b) => { if (!a || !b) return null; const x = Math.max(0, Math.min(a.x + a.width, b.x + b.width) - Math.max(a.x, b.x)); const y = Math.max(0, Math.min(a.y + a.height, b.y + b.height) - Math.max(a.y, b.y)); return Math.round(x * y); };
// 1. FAB sobre «Favorita» (ficha) a 412 y 360
for (const w of [412, 360]) {
  const { browser, page } = await open(w, 800, 'light', 'granted');
  await tap(page, 'button', 'BALLENOIL', { wait: 2500 });
  const fav = await box(page, 'button', 'Favorita'), fab = await box(page, 'button', 'Herramientas'), nav = await box(page, 'button', 'Cómo llegar'), sh = await box(page, 'button', 'Compartir');
  console.log(`[${w}] Favorita`, JSON.stringify(fav), 'FAB', JSON.stringify(fab), 'Cómo llegar', JSON.stringify(nav), 'Compartir', JSON.stringify(sh), 'solape FAB∩Favorita px²=', inter(fav, fab));
  await browser.close();
}
// 2. Escape con foco en el buscador
{
  const { browser, page } = await open(412, 900, 'light', 'granted');
  await tap(page, 'textbox', 'Buscar gasolinera o ciudad', { wait: 800 });
  await page.keyboard.type('mad', { delay: 80 }); await page.waitForTimeout(2500);
  await shot(page, 'b1-escape-antes_412-claro');
  await page.keyboard.press('Escape'); await page.waitForTimeout(1500);
  await shot(page, 'b2-escape-despues_412-claro');
  const s = await snap(page); console.log('[escape] focus en textbox:', await page.evaluate(() => document.activeElement?.tagName + ' ' + (document.activeElement?.getAttribute('aria-label') || '')), '| textbox en snapshot:', /textbox "Buscar/.test(s));
  await browser.close();
}
// 3. «Atrás» del navegador desde Editar coche
{
  const { browser, page } = await open(412, 900, 'light', 'granted');
  await tap(page, 'button', 'Herramientas'); await tap(page, 'button', 'Mi coche', { exact: true, wait: 2500 });
  await tap(page, 'button', 'Editar Mi coche', { wait: 2500 });
  console.log('[back] antes:', (await snap(page)).split('\n').filter(l => /Editar coche|Mi Coche|Nombre/.test(l)).slice(0, 3).join(' | '));
  await page.goBack(); await page.waitForTimeout(2500);
  await shot(page, 'b3-atras-desde-editor_412-claro');
  console.log('[back] después de goBack:', (await snap(page)).split('\n').filter(l => /Editar coche|Mi Coche|Nombre|Filtros|Guardar|descartar|Descartar/i.test(l)).slice(0, 5).join(' | '));
  await browser.close();
}
// 4. Árbol de accesibilidad tras cerrar la hoja de Ajustes (R7: obsoleto)
{
  const { browser, page } = await open(412, 900, 'light', 'granted');
  await tap(page, 'button', 'Herramientas'); await tap(page, 'button', 'Ajustes', { exact: true, wait: 2000 });
  const before = (await snap(page)).includes('Alto contraste');
  await page.keyboard.press('Escape'); await page.waitForTimeout(2500);
  await shot(page, 'b4-tras-cerrar-ajustes_412-claro');
  const after = await snap(page);
  console.log('[a11y] antes: Ajustes en árbol =', before, '| tras Escape: Alto contraste aún en árbol =', after.includes('Alto contraste'), '| Herramientas en árbol =', after.includes('Herramientas'), '| botón Cerrar hoja =', after.includes('Cerrar hoja'));
  await browser.close();
}
