const { chromium } = require("playwright");
const assert = require("node:assert/strict");
(async () => {
  const browser = await chromium.launch();
  try {
    for (const width of [1440, 1024, 820, 768, 390, 320]) {
      const p = await browser.newPage({
        viewport: { width, height: width < 500 ? 844 : 900 },
        hasTouch: width < 500,
      });
      p.setDefaultTimeout(6000);
      p.on("pageerror", (e) => console.error(e));
      await p.goto(process.argv[2] || "http://127.0.0.1:8736/");
      const ready = () => p.waitForSelector("#options button:nth-child(3)");
      await ready();
      assert.equal(await p.locator("#arrows text").count(), 3);
      assert(
        await p.evaluate(
          () => document.documentElement.scrollWidth <= innerWidth,
        ),
      );
      if ([1440, 390].includes(width) && !process.argv[2])
        await p.screenshot({
          path: `docs/screenshots/${width}.png`,
          fullPage: true,
        });
      const at = (s) => p.locator(`[data-s="${s}"]`);
      if (width < 500) {
        await at("e2").tap();
        await at("e4").tap();
      } else await at("e2").dragTo(at("e4"));
      await p.waitForSelector("#turn:text('Black')");
      await p.click("#undo");
      await p.waitForSelector("#turn:text('White')");
      await p.click("#redo");
      await p.waitForSelector("#turn:text('Black')");
      await p.click("#flip");
      assert.equal(await p.locator(".sq").first().getAttribute("data-s"), "h1");
      await p.fill("#fen", "bad");
      await p.click(".primary");
      await p.waitForSelector("#status:text('Invalid')");
      await p.fill("#fen", "7k/5Q2/6K1/8/8/8/8/8 w - - 0 1");
      await p.click(".primary");
      await p.click("#options button:has-text('M1')");
      await p.waitForSelector("#status:text('Checkmate')");
      console.log(width, "OK");
      await p.close();
    }
  } finally {
    await browser.close();
  }
})();
