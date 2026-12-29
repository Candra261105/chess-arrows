(() => {
  const lichess = location.hostname === "lichess.org";
  const host = document.createElement("div");
  host.id = "chess-arrows-practice";
  const root = host.attachShadow({ mode: "open" });
  const panel = document.createElement("div"),
    canvas = document.createElement("canvas");
  panel.style.cssText =
    "display:flex;flex-wrap:wrap;gap:5px;align-items:center;border-radius:9px;color:#fff;background:#12171b;padding:6px;font:14px system-ui;position:fixed;z-index:2147483647;max-width:95vw";
  canvas.width = canvas.height = 1200;
  canvas.style.cssText =
    "position:fixed;pointer-events:none;z-index:2147483646";
  root.append(canvas, panel);
  document.documentElement.append(host);
  let active = false,
    black = false,
    key = "",
    revision = 0,
    current;
  const button = (label, callback) => {
    const el = document.createElement("button");
    el.textContent = label;
    el.style.cssText =
      "cursor:pointer;background:#adf27b;border:0;border-radius:6px;padding:8px;color:#12171b;font:600 14px system-ui";
    el.onclick = callback;
    panel.append(el);
    return el;
  };
  const start = button("Start arrows", () => {
    active = !active;
    start.textContent = active ? "Stop" : "Start arrows";
    clear();
    update();
  });
  const turn = button("Turn: White", () => {
    black = !black;
    turn.textContent = black ? "Turn: Black" : "Turn: White";
    clear();
    update();
  });
  const status = document.createElement("span");
  panel.append(status);
  function clear() {
    revision++;
    key = "";
    canvas.hidden = true;
    status.textContent = "";
  }
  function read() {
    if (!/^\/analysis(?:\/|$)/.test(location.pathname) || document.hidden)
      return;
    const candidates = [
      ...document.querySelectorAll(
        lichess
          ? "cg-board"
          : "wc-chess-board, chess-board, wc-board, .board-layout-chessboard .board",
      ),
    ].filter((b) => b.getBoundingClientRect().width >= 200);
    const board = candidates.sort((a, b) => b.clientWidth - a.clientWidth)[0];
    if (!board) return;
    const rect = board.getBoundingClientRect();
    if (
      Math.abs(rect.width - rect.height) > 4 ||
      rect.bottom < 0 ||
      rect.top > innerHeight
    )
      return;
    const flip = !!board.closest(
      ".orientation-black,.flipped,[orientation='black']",
    );
    const pieces = (board.shadowRoot || board).querySelectorAll(
      lichess ? "piece:not(.ghost)" : ".piece",
    );
    const grid = Array(64).fill("");
    let valid = true;
    for (const piece of pieces) {
      let index, role;
      if (lichess) {
        const p = piece.getBoundingClientRect();
        const x = ((p.left - rect.left) * 8) / rect.width,
          y = ((p.top - rect.top) * 8) / rect.height;
        if (
          Math.abs(Math.round(x) - x) > 0.06 ||
          Math.abs(Math.round(y) - y) > 0.06 ||
          x < -0.06 ||
          x > 7.06 ||
          y < -0.06 ||
          y > 7.06
        ) {
          valid = false;
          break;
        }
        index = Math.round(y) * 8 + Math.round(x);
        if (flip) index = 63 - index;
        const type = Object.entries({
          pawn: "p",
          knight: "n",
          bishop: "b",
          rook: "r",
          queen: "q",
          king: "k",
        }).find(([kind]) => piece.classList.contains(kind));
        if (
          !type ||
          (!piece.classList.contains("white") &&
            !piece.classList.contains("black"))
        ) {
          valid = false;
          break;
        }
        role = piece.classList.contains("white")
          ? type[1].toUpperCase()
          : type[1];
      } else {
        const square = piece.className.match(/\bsquare-([1-8])([1-8])\b/),
          code = piece.className.match(/\b([wb])([pnbrqk])\b/);
        if (!square || !code) {
          valid = false;
          break;
        }
        index = (8 - Number(square[2])) * 8 + Number(square[1]) - 1;
        role = code[1] === "w" ? code[2].toUpperCase() : code[2];
      }
      if (grid[index]) {
        valid = false;
        break;
      }
      grid[index] = role;
    }
    const rows = Array.from({ length: 8 }, (_, i) =>
      grid
        .slice(i * 8, i * 8 + 8)
        .map((c) => c || ".")
        .join("")
        .replace(/\.+/g, (s) => s.length),
    );
    const fen =
      valid && grid.includes("K") && grid.includes("k")
        ? rows.join("/") + (black ? " b" : " w") + " - - 0 1"
        : "";
    return { rect, flip, fen };
  }
  function paint(top, flip) {
    const ctx = canvas.getContext("2d");
    ctx.clearRect(0, 0, 1200, 1200);
    function point(s) {
      const x = s.charCodeAt(0) - 97,
        y = 8 - Number(s[1]);
      return [
        ((flip ? 7 - x : x) + 0.5) * 150,
        ((flip ? 7 - y : y) + 0.5) * 150,
      ];
    }
    top.forEach(({ uci }, i) => {
      const [x, y] = point(uci),
        [u, v] = point(uci.slice(2));
      const d = Math.hypot(u - x, v - y),
        angle = Math.atan2(v - y, u - x);
      ctx.save();
      ctx.translate(x, y);
      ctx.rotate(angle);
      if (top.filter((m) => m.uci.slice(0, 4) === uci.slice(0, 4)).length > 1)
        ctx.translate(0, (i - 1) * 45);
      ctx.fillStyle = ["#adf27b", "#6dd6ff", "#ffb673"][i];
      ctx.strokeStyle = "#12171b";
      ctx.lineWidth = 4;
      ctx.beginPath();
      ctx.moveTo(0, -10);
      ctx.lineTo(d - 46, -10);
      ctx.lineTo(d - 46, -30);
      ctx.lineTo(d, 0);
      ctx.lineTo(d - 46, 30);
      ctx.lineTo(d - 46, 10);
      ctx.lineTo(0, 10);
      ctx.closePath();
      ctx.fill();
      ctx.stroke();
      ctx.translate(0.47 * d, 0);
      ctx.rotate(-angle);
      ctx.beginPath();
      ctx.arc(0, 0, 23, 0, 2 * Math.PI);
      ctx.fill();
      ctx.stroke();
      ctx.fillStyle = "#12171b";
      ctx.font = "bold 32px sans-serif";
      ctx.textAlign = "center";
      ctx.fillText(String(i + 1), 0, 11);
      ctx.restore();
    });
    canvas.hidden = false;
  }
  function update() {
    current = read();
    if (!current) {
      host.hidden = true;
      clear();
      return;
    }
    host.hidden = false;
    const { rect, fen, flip } = current;
    Object.assign(canvas.style, {
      left: rect.left + "px",
      top: rect.top + "px",
      width: rect.width + "px",
      height: rect.height + "px",
    });
    panel.style.left =
      Math.max(0, Math.min(rect.left, innerWidth - panel.offsetWidth)) + "px";
    panel.style.top =
      Math.max(
        0,
        Math.min(
          innerHeight - panel.offsetHeight,
          rect.bottom + panel.offsetHeight < innerHeight
            ? rect.bottom + 2
            : rect.top - panel.offsetHeight,
        ),
      ) + "px";
    if (!active) return;
    if (!fen) {
      clear();
      status.textContent = "Board unreadable";
      return;
    }
    const next = fen + flip;
    if (next === key) return;
    clear();
    key = next;
    const token = revision;
    status.textContent = "Analyzing…";
    chrome.runtime.sendMessage(fen, (result) => {
      const failed = chrome.runtime.lastError;
      if (revision !== token) return;
      if (failed || !result || result.error) {
        status.textContent = "Check board and turn";
        return;
      }
      paint(result.top, flip);
      status.textContent =
        result.state || result.top.map((m) => m.san).join(" · ");
    });
  }
  update();
  setInterval(update, 350);
  window.addEventListener(
    "scroll",
    () => {
      canvas.hidden = true;
      key = "";
      revision++;
    },
    { passive: true, capture: true },
  );
  document.addEventListener("visibilitychange", update);
})();
