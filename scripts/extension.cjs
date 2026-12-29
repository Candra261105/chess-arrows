const { chromium } = require("playwright");
const assert = require("node:assert/strict");
const dir = require("node:path").resolve("target/chromium");

// Route both domains to synthetic boards. This test never accesses a chess account.
function fixture(lichess) {
  const ranks = [
    "rnbqkbnr",
    "pppppppp",
    "........",
    "........",
    "........",
    "........",
    "PPPPPPPP",
    "RNBQKBNR",
  ];
  const roles = {
    p: "pawn",
    q: "queen",
    k: "king",
    n: "knight",
    r: "rook",
    b: "bishop",
  };
  const pieces = ranks
    .join("")
    .split("")
    .map((c, i) => {
      if (c === ".") return "";
      const color = c === c.toLowerCase() ? "black" : "white";
      const x = i % 8,
        y = Math.floor(i / 8);
      if (lichess)
        return `<piece class="${color} ${roles[c.toLowerCase()]}" style="position:absolute;left:${x * 12.5}%;top:${y * 12.5}%;width:12.5%;height:12.5%"></piece>`;
      return `<div class="piece ${color[0]}${c.toLowerCase()} square-${x + 1}${8 - y}"></div>`;
    })
    .join("");
  const tag = lichess ? "cg-board" : "wc-chess-board";
  return `<body><${tag} style="display:block;position:relative;width:480px;height:480px">${pieces}</${tag}></body>`;
}

(async () => {
  const context = await chromium.launchPersistentContext("", {
    channel: "chromium",
    headless: true,
    args: [`--disable-extensions-except=${dir}`, `--load-extension=${dir}`],
  });
  try {
    for (const domain of ["www.chess.com", "lichess.org"]) {
      const p = await context.newPage();
      p.setDefaultTimeout(6000);
      p.on("pageerror", (e) => console.error(e.message));
      await p.route("**/*", (r) =>
        r.fulfill({
          contentType: "text/html",
          body: fixture(domain === "lichess.org"),
        }),
      );
      await p.goto(`https://${domain}/analysis`);
      const host = p.locator("#chess-arrows-practice");
      await host.getByText("Start arrows").click();
      const canvas = host.locator("canvas");
      await canvas.waitFor({ state: "visible" });
      assert(
        await canvas.evaluate((c) =>
          c
            .getContext("2d")
            .getImageData(0, 0, 1200, 1200)
            .data.some((v) => v),
        ),
      );
      assert.equal(
        (await host.locator("span").textContent()).split(" · ").length,
        3,
      );
      await host.getByText("Turn: White").click();
      await host.getByText("Turn: Black").waitFor();
      await canvas.waitFor({ state: "visible" });
      await p.evaluate(() => {
        document.body.firstElementChild.style.cssText +=
          ";width:320px;height:320px";
      });
      await p.waitForFunction(
        () =>
          document
            .querySelector("#chess-arrows-practice")
            .shadowRoot.querySelector("canvas").style.width === "320px",
      );
      await host.getByText("Stop").click();
      await canvas.waitFor({ state: "hidden" });
      await p.goto(`https://${domain}/play`);
      assert.equal(await host.count(), 0);
      console.log(domain, "fixture passed");
      await p.close();
    }
  } finally {
    await context.close();
  }
})();
