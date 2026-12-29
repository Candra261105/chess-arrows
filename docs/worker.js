const engine = fetch("./chess.wasm")
  .then((r) => r.arrayBuffer())
  .then((b) => WebAssembly.instantiate(b))
  .then((r) => r.instance.exports);
onmessage = async ({ data }) => {
  try {
    const e = await engine,
      bytes = new TextEncoder().encode(data);
    if (bytes.length > 512) return postMessage({ error: "Position too long." });
    new Uint8Array(e.memory.buffer, e.input(), bytes.length).set(bytes);
    const ptr = e.analyse(bytes.length);
    postMessage(
      JSON.parse(
        new TextDecoder().decode(
          new Uint8Array(e.memory.buffer, ptr, e.length()),
        ),
      ),
    );
  } catch {
    postMessage({ error: "Unable to start analysis. Reload this page." });
  }
};
