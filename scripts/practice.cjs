const { chromium } = require("playwright");
const assert = require("node:assert/strict");
(async () => {
  const browser = await chromium.launch();
  try {
    for (const width of [1280, 390, 320]) {
      const page = await browser.newPage({
        viewport: { width, height: 850 },
        hasTouch: width < 500,
      });
      const errors = [];
      page.on("pageerror", (e) => errors.push(e.message));
      page.setDefaultTimeout(8000);
      const ready = () => page.waitForSelector("#practice:enabled");
      const press = (selector) =>
        width < 500 ? page.tap(selector) : page.click(selector);
      const move = async (a, b) => {
        await press(`[data-s=${a}]`);
        await press(`[data-s=${b}]`);
        await ready();
      };
      const fen = () => page.inputValue("#fen");
      await page.goto(process.argv[2] || "http://127.0.0.1:8736/");
      await ready();
      const start = await fen();
      assert(
        await page.evaluate(() => {
          for (const l of level.options) {
            level.value = l.value;
            for (const s of style.options) {
              style.value = s.value;
              if (!pos.legal.includes(reply(pos.moves).uci)) return false;
            }
          }
          level.value = "Intermediate";
          style.value = "Balanced";
          return true;
        }),
      );
      await press("#practice");
      assert.equal(await page.locator("#arrows text").count(), 0);
      await move("e2", "e4");
      const after = await fen();
      assert.match(after, / w .* 2$/);
      assert.equal(await page.locator(".last").count(), 2);
      if (width === 1280 && !process.argv[2])
        await page.screenshot({ path: "docs/screenshots/practice.png" });
      await press("#undo");
      assert.equal(await fen(), start);
      await press("#redo");
      assert.equal(await fen(), after);
      await press("#preferences summary");
      await page.selectOption("#level", "Expert");
      await page.selectOption("#style", "Creative");
      assert(
        await page.evaluate(
          () => document.documentElement.scrollWidth <= innerWidth,
        ),
      );
      await press("#practice");
      assert(await page.isVisible("#review"));
      await press("#undo");
      await ready();
      assert.match(await fen(), / b /);
      await press("#practice");
      await move("e7", "e5");
      assert.match(await fen(), / b .* 2$/);
      await press("#reset");
      await ready();
      assert.equal(await fen(), start);
      await press("#practice");
      await page.fill("#fen", "7k/5Q2/6K1/8/8/8/8/8 w - - 0 1");
      await press(".primary");
      await ready();
      await press("#practice");
      await move("f7", "g7");
      assert.equal(await page.textContent("#status"), "Checkmate");
      assert.match(await page.textContent("#review"), /Qg7#/);
      await press("#undo");
      await move("f7", "e6");
      assert.equal(await page.textContent("#status"), "Stalemate");
      assert.match(
        await page.textContent("#review"),
        /ended the game immediately/,
      );
      assert(await page.isVisible("#review"));
      await page.waitForFunction(() => navigator.serviceWorker.controller);
      await page.context().setOffline(true);
      await page.reload();
      await ready();
      assert.equal(await page.inputValue("#level"), "Expert");
      assert.equal(await page.inputValue("#style"), "Creative");
      assert.equal(
        await page.getAttribute("#practice", "aria-checked"),
        "false",
      );
      await press("#practice");
      await move("d2", "d4");
      assert.match(await fen(), / w .* 2$/);
      assert.deepEqual(errors, []);
      console.log(width, "practice and offline OK");
      await page.close();
    }
  } finally {
    await browser.close();
  }
})();
