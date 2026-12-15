// Рендер баннера в PNG:  npm i playwright && npx playwright install chromium && node render_banner.js
const { chromium } = require('playwright'); const path = require('path');
(async () => {
  const b = await chromium.launch(); const p = await b.newPage({ viewport: { width: 1200, height: 628 }, deviceScaleFactor: 2 });
  await p.goto('file://' + path.join(__dirname, 'banner.html')); await p.waitForTimeout(800);
  await p.screenshot({ path: path.join(__dirname, 'banner.png') }); await b.close(); console.log('banner.png saved');
})();
