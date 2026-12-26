/** Regenerate the review sheet from the same self-contained viewer users open. */
const { chromium } = require('playwright-core');
const { execFileSync } = require('node:child_process');
const { pathToFileURL } = require('node:url');

async function capture() {
  const browser = await chromium.launch({args: ['--enable-gpu']});
  try {
    const page = await browser.newPage({viewport: {width: 920, height: 680}});
    await page.goto(pathToFileURL(process.argv[2] || 'build/Nail-effects.html').href);
    const inputs = [];
    for (const [index, name] of ['Summon', 'Emerge', 'Hover', 'Charge', 'Drop', 'Impact', 'Burst', 'Aftermath'].entries()) {
      await page.getByRole('button', {name, exact: true}).click();
      await page.locator('aside').filter({hasText:name}).waitFor({timeout:30000});
      const path = 'build/phase-' + index + '.png';
      await page.screenshot({path});
      inputs.push('-i', path);
    }
    execFileSync('ffmpeg', ['-v','error','-y', ...inputs, '-filter_complex',
      'xstack=inputs=8:layout=0_0|w0_0|w0+w1_0|w0+w1+w2_0|0_h0|w0_h0|w0+w1_h0|w0+w1+w2_h0,scale=2400:-1',
      'docs/celestial-portal-sequence.png'], {windowsHide:true});
  } finally {
    await browser.close();
  }
}
capture().catch(error => {console.error(error); process.exitCode = 1;});
