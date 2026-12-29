const wasm = fetch(chrome.runtime.getURL("chess.wasm"))
  .then((r) => r.arrayBuffer())
  .then((bytes) => WebAssembly.instantiate(bytes))
  .then(({ instance }) => instance.exports);
chrome.runtime.onMessage.addListener((fen, sender, reply) => {
  if (
    sender.id !== chrome.runtime.id ||
    !/^https:\/\/(www\.chess\.com|lichess\.org)\/analysis(?:[/?#]|$)/.test(
      sender.url,
    ) ||
    typeof fen !== "string" ||
    fen.length > 200 ||
    !/^[1-8pnbrqkPNBRQK/]+ [wb] - - 0 1$/.test(fen)
  )
    return false;
  wasm
    .then((e) => {
      const bytes = new TextEncoder().encode(fen);
      new Uint8Array(e.memory.buffer, e.input(), bytes.length).set(bytes);
      const ptr = e.analyse(bytes.length);
      reply(
        JSON.parse(
          new TextDecoder().decode(
            new Uint8Array(e.memory.buffer, ptr, e.length()),
          ),
        ),
      );
    })
    .catch(() => reply({ error: "Analysis unavailable" }));
  return true;
});
