const $ = (s) => document.querySelector(s);
const start = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
const colors = ["#adf27b", "#6dd6ff", "#ffb673"];
const shapes = {
  p: "M16 51Q16 40 25 31A10 10 0 1 1 39 31Q48 40 48 51Z",
  r: "M17 51L21 26L14 21V9H21V15H28V9H36V15H43V9H50V21L43 26L47 51Z M21 26H43 M19 44H45",
  n: "M15 51Q14 42 32 30L20 35L12 31L13 25L25 12L24 5L34 11Q52 13 50 51Z M25 21L27 20 M36 17Q45 22 44 41",
  b: "M14 51Q16 45 26 41C9 27 29 18 32 9C35 18 55 27 38 41Q48 45 50 51Z M23 41H41 M39 19L30 30",
  q: "M18 51L8 17L22 32L20 12L32 30L44 12L42 32L56 17L46 51Z M17 43H47",
  k: "M32 7V22M25 13H39 M18 51C18 39 3 28 16 23Q24 20 32 30Q40 20 48 23C61 28 46 39 46 51Z M32 30V42M17 43Q32 39 47 43",
};
function piece(c) {
  const light = c === c.toUpperCase();
  return `<svg viewBox="0 0 64 64" aria-hidden="true"><g stroke-linecap="round" stroke-linejoin="round" fill="${light ? "#fffaf0" : "#192026"}" stroke="${light ? "#192026" : "#eef1df"}" stroke-width="${light ? 3 : 1.7}"><path d="${shapes[c.toLowerCase()]}"/><path d="M12 56L15 50H49L52 56Z"/></g></svg>`;
}
let pos,
  selected = "",
  flipped = false,
  busy = false,
  drag,
  mode;
const past = [],
  future = [],
  worker = new Worker("worker.js");
const toggle = $("#practice"),
  level = $("#level"),
  style = $("#style");
let practice = false,
  pending,
  review = "";
const rounds = [],
  undone = [];
for (const input of [level, style]) {
  const key = `chess-arrows:${input.id}`;
  try {
    const saved = localStorage.getItem(key);
    if ([...input.options].some((o) => o.value === saved)) input.value = saved;
  } catch {
    /* Storage is optional. */
  }
  input.onchange = () => {
    try {
      localStorage.setItem(key, input.value);
    } catch {}
    draw();
  };
}

function reply(moves) {
  // Each level uses the same search. Lower levels consider wider score gaps.
  const temperature = [165, 90, 43, 20, 7][level.selectedIndex];
  const best = moves[0].score;
  const weights = moves.map(({ san, score }, i) => {
    let bias = 1;
    if (style.value === "Aggressive" && /[x+#]/.test(san)) bias = 4;
    if (style.value === "Defensive")
      bias = san.startsWith("O-O") ? 6 : i === 0 ? 3 : 1;
    if (style.value === "Creative" && i > 0 && /^[NB]/.test(san)) bias = 4;
    return bias * Math.exp((score - best) / temperature);
  });
  let pick = Math.random() * weights.reduce((a, b) => a + b, 0);
  return moves[weights.findIndex((w) => (pick -= w) <= 0)] || moves[0];
}

function summarize() {
  const notes = rounds.flatMap((r) => r.notes);
  if (!notes.length) return "";
  const biggest = notes.reduce((a, b) => (a.loss >= b.loss ? a : b));
  const { who, move, best, loss } = biggest;
  const title = `Practice review · ${rounds.length} ${rounds.length === 1 ? "turn" : "turns"}`;
  if (notes.length === 1 && move.san.endsWith("#"))
    return `${title}\nYou found the mate with ${move.san}.`;
  if (loss < 30)
    return `${title}\nEvery move was within 0.30 pawns of the engine’s first choice.`;
  const why =
    best.score > 29000
      ? best.san.endsWith("#")
        ? "would have ended the game immediately"
        : "kept a forced mate"
      : move.score < -29000 && best.score >= -29000
        ? "avoided a forced mate"
        : `scored about ${(loss / 100).toFixed(1)} pawns higher in the short search`;
  const tactic = best.san.includes("x")
    ? "The capture"
    : best.san.includes("+")
      ? "The check"
      : "The alternative";
  return `${title}\nTurn ${biggest.turn}: ${who} played ${move.san}. ${tactic} ${best.san} ${why}.`;
}
function note(before, uci, who) {
  const move = before.moves.find((m) => m.uci === uci),
    best = before.moves[0];
  return {
    who,
    move,
    best,
    loss: best.score - move.score,
    turn: rounds.length + 1,
  };
}
function show(position) {
  pos = position;
  selected = "";
  drag = null;
  $("#fen").value = pos.fen;
  draw();
}
toggle.onclick = () => {
  if (busy || !pos) return;
  review = practice ? summarize() : "";
  if (practice) {
    for (const r of rounds)
      past.push(r.before, ...(r.middle ? [r.middle] : []));
    if (rounds.length) future.length = 0;
  }
  rounds.length = undone.length = 0;
  practice = !practice;
  toggle.setAttribute("aria-checked", String(practice));
  show(pos);
};
function ask(fen, move = "", kind = "play") {
  if (busy) return;
  if (practice && move && kind === "play") {
    pending = { before: pos, notes: [note(pos, move, "You")] };
  }
  busy = true;
  toggle.disabled = level.disabled = style.disabled = true;
  mode = kind;
  $("#status").textContent =
    practice && move ? "Computer thinking…" : "Analyzing…";
  worker.postMessage(fen + "\n" + move + "\npractice");
}
worker.onmessage = ({ data }) => {
  busy = false;
  toggle.disabled = level.disabled = style.disabled = false;
  if (data.error || !data.moves) {
    if (pending) show(pending.before);
    pending = null;
    toggle.disabled = !pos;
    $("#status").textContent =
      data.error || "Engine update needed. Reload this page.";
    return;
  }
  if (practice) {
    if (mode === "reset") {
      past.length = future.length = 0;
      rounds.length = undone.length = 0;
    } else {
      if (mode === "play" && !data.state) {
        const move = reply(data.moves);
        pending.middle = data;
        pending.notes.push(note(data, move.uci, "Computer"));
        show(data);
        return ask(data.fen, move.uci, "reply");
      }
      rounds.push({ ...pending, after: data });
      pending = null;
      undone.length = 0;
    }
    return show(data);
  }
  review = "";
  if (mode === "undo") {
    future.push(pos);
    past.pop();
  } else if (mode === "redo") {
    past.push(pos);
    future.pop();
  } else if (pos) {
    past.push(pos);
    future.length = 0;
  }
  show(data);
};
worker.onerror = () => {
  $("#status").textContent = "Engine unavailable. Reload to retry.";
  busy = false;
};
const index = (i) => (flipped ? 63 - i : i);
const square = (i) => "abcdefgh"[i % 8] + (8 - Math.floor(i / 8));
function point(s) {
  const i = index((8 - Number(s[1])) * 8 + s.charCodeAt(0) - 97);
  return [(i % 8) * 100 + 50, Math.floor(i / 8) * 100 + 50];
}
function arrow(m, i) {
  const [x, y] = point(m),
    [u, v] = point(m.slice(2)),
    angle = Math.atan2(v - y, u - x),
    d = Math.hypot(u - x, v - y);
  const offset =
    pos.top.filter((a) => a.uci.slice(0, 4) === m.slice(0, 4)).length > 1
      ? (i - 1) * 31
      : 0;
  const a = (angle * 180) / Math.PI;
  return `<g transform="translate(${x} ${y}) rotate(${a}) translate(0 ${offset})" fill="${colors[i]}" stroke="#182322" stroke-width="3"><path d="M10 -7H${d - 33}V-20L${d} 0L${d - 33} 20V7H10Z"/><g transform="translate(${d * 0.47} 0) rotate(${-a})"><circle r="16"/><text y="8" text-anchor="middle" font-size="22" font-weight="800" stroke="none" fill="#12171b">${i + 1}</text></g></g>`;
}
const cells = Array.from({ length: 64 }, (_, i) => {
  const b = document.createElement("button");
  b.className = "sq" + ((i + Math.floor(i / 8)) % 2 ? " dark" : "");
  $("#grid").append(b);
  b.onclick = (e) => {
    if (e.detail === 0) choose(b.dataset.s);
  };
  return b;
});
function draw() {
  if (!pos) return;
  const [board, turn] = pos.fen.split(" "),
    pieces = board.replaceAll("/", "").replace(/\d/g, (n) => " ".repeat(+n));
  $("#turn").textContent =
    (turn === "w" ? "White" : "Black") +
    " to move" +
    (pos.check ? " · Check" : "");
  const last = rounds.at(-1)?.notes.at(-1).move.uci;
  cells.forEach((b, i) => {
    const s = square(index(i)),
      c = pieces[index(i)];
    b.dataset.s = s;
    b.setAttribute(
      "aria-label",
      s +
        " " +
        (c === " "
          ? "empty"
          : (c === c.toUpperCase() ? "white " : "black ") +
            ["pawn", "rook", "knight", "bishop", "queen", "king"][
              "prnbqk".indexOf(c.toLowerCase())
            ]),
    );
    b.innerHTML =
      (c === " " ? "" : piece(c)) +
      (i % 8 ? "" : `<i>${s[1]}</i>`) +
      (i < 56 ? "" : `<small>${s[0]}</small>`);
    b.classList.toggle("sel", selected === s);
    b.classList.toggle(
      "last",
      practice && !!last && [last.slice(0, 2), last.slice(2, 4)].includes(s),
    );
    b.classList.toggle(
      "legal",
      !!selected && pos.legal.some((m) => m.startsWith(selected + s)),
    );
  });
  $("#undo").disabled = !(practice ? rounds : past).length;
  $("#redo").disabled = !(practice ? undone : future).length;
  $("form").hidden = $("#help").hidden = practice;
  $("#training").hidden = !practice;
  $(".tag").textContent = practice ? "SOLO PRACTICE" : "POSITION ANALYSIS";
  $("h2").textContent = practice ? pos.state || "Your move" : "Candidate moves";
  $("#review").textContent = practice && pos.state ? summarize() : review;
  $("#review").hidden = !$("#review").textContent;
  $("#arrows").innerHTML =
    selected || practice
      ? ""
      : pos.top
          .map((m, i) => arrow(m.uci, i))
          .reverse()
          .join("");
  $("#options").replaceChildren();
  if (practice) {
    const notes = rounds.at(-1)?.notes;
    $("#round").textContent = notes
      ? notes.map((n) => `${n.who}   ${n.move.san}`).join("    ·    ")
      : `You play ${turn === "w" ? "White" : "Black"}. The computer replies after each move.`;
    $("#preferences summary").textContent = `${level.value} · ${style.value}`;
    $("#status").textContent =
      pos.state || "Switch off Practice to review your moves.";
    return;
  }
  pos.top.forEach(({ san, uci, score }, i) => {
    const b = document.createElement("button");
    const label =
      Math.abs(score) > 29000
        ? `${score < 0 ? "−" : ""}M${Math.ceil((30000 - Math.abs(score)) / 2)}`
        : (score > 0 ? "+" : "") + (score / 100).toFixed(2);
    b.style.setProperty("--color", colors[i]);
    b.innerHTML = `<b>${i + 1}</b>${san}<span>${uci.slice(0, 2)} → ${uci.slice(2)}</span><strong>${label}</strong>`;
    b.onclick = () => ask(pos.fen, uci);
    $("#options").append(b);
  });
  $("#status").textContent =
    pos.state || "Select a move to play it on the board.";
}
function choose(s) {
  if (!pos || busy || (practice && pos.state)) return;
  const moves = selected
    ? pos.legal.filter((m) => m.startsWith(selected + s))
    : [];
  if (moves.length > 1) {
    $("#promotions").replaceChildren();
    for (const m of moves) {
      const b = document.createElement("button");
      b.textContent = { q: "Queen", r: "Rook", n: "Knight", b: "Bishop" }[m[4]];
      b.onclick = () => {
        $("dialog").close();
        ask(pos.fen, m);
      };
      $("#promotions").append(b);
    }
    $("dialog").showModal();
  } else if (moves.length) ask(pos.fen, moves[0]);
  else {
    selected =
      selected !== s && pos.legal.some((m) => m.startsWith(s)) ? s : "";
    draw();
  }
}
const grid = $("#grid");
grid.onpointerdown = (e) => {
  if (!pos || busy || !e.isPrimary || e.button !== 0) return;
  const b = e.target.closest(".sq");
  if (!b) return;
  grid.setPointerCapture(e.pointerId);
  drag = {
    s: b.dataset.s,
    icon: b.querySelector("svg"),
    x: e.clientX,
    y: e.clientY,
  };
};
grid.onpointermove = (e) => {
  if (drag?.icon && e.isPrimary) {
    drag.icon.style.zIndex = 2;
    drag.icon.style.transform = `translate(${e.clientX - drag.x}px,${e.clientY - drag.y}px)`;
  }
};
grid.onpointercancel = () => {
  drag = null;
  draw();
};
grid.onpointerup = (e) => {
  if (!drag || !e.isPrimary) return;
  const s = document.elementFromPoint(e.clientX, e.clientY)?.closest(".sq")
    ?.dataset.s;
  const from = drag.s;
  drag = null;
  if (!s) return draw();
  if (s !== from) selected = from;
  draw();
  choose(s);
};
function historyStep(back) {
  if (busy) return;
  if (!practice)
    return ask((back ? past : future).at(-1).fen, "", back ? "undo" : "redo");
  const round = (back ? rounds : undone).pop();
  (back ? undone : rounds).push(round);
  show(back ? round.before : round.after);
}
$("#undo").onclick = () => historyStep(true);
$("#redo").onclick = () => historyStep(false);
$("#flip").onclick = () => {
  flipped = !flipped;
  draw();
};
$("#reset").onclick = () => ask(start, "", "reset");
$("form").onsubmit = (e) => {
  e.preventDefault();
  ask($("#fen").value.trim().replace(/\s+/g, " "));
};
$("#copy").onclick = async () => {
  if (!pos) return;
  try {
    await navigator.clipboard.writeText(pos.fen);
    $("#status").textContent = "Position copied.";
  } catch {
    $("#fen").value = pos.fen;
    $("#fen").select();
    $("#status").textContent = "Copy the selected text.";
  }
};
ask(start);
if ("serviceWorker" in navigator) {
  navigator.serviceWorker.register("./offline.js").catch(() => {
    console.warn("Offline cache unavailable.");
  });
}
