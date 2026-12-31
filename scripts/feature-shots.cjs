// Capture the public web board in a fresh Chromium session, without editing the UI.
const { chromium } = require("playwright");
const assert = require("node:assert/strict");

(async () => {
  const browser = await chromium.launch();
  try {
    const page = await browser.newPage({
      viewport: { width: 390, height: 970 },
      deviceScaleFactor: 2,
      hasTouch: true,
    });
    const capture = async (name) => {
      assert(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth));
      await page.screenshot({ path: `docs/screenshots/web-${name}.png` });
    };
    const ready = () => page.waitForSelector("#practice:enabled");
    await page.goto(process.argv[2] || "https://candra261105.github.io/chess-arrows/");
    await ready();
    await page.tap("#practice");
    await page.tap("#preferences summary");
    await page.selectOption("#level", "Casual");
    await page.selectOption("#style", "Aggressive");
    await capture("opponent");
    await page.tap("#preferences summary");
    await page.tap("#practice");
    await page.fill("#fen", "7k/5Q2/6K1/8/8/8/8/8 w - - 0 1");
    await page.tap(".primary");
    await ready();
    await page.evaluate(() => scrollTo(0, 0));
    await page.waitForSelector("#options button:has-text('M1')");
    await capture("mate");
    await page.tap("#practice");
    await page.tap("[data-s=f7]");
    await page.tap("[data-s=e6]");
    await page.waitForSelector("#review:has-text('Qg7#')");
    assert.equal(await page.textContent("#status"), "Stalemate");
    await capture("review");
  } finally {
    await browser.close();
  }
})();
