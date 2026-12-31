const cacheName = "chess-arrows-board-v1";
const files = [
  "./",
  "index.html",
  "style.css",
  "app.js",
  "worker.js",
  "chess.wasm",
];
const urls = new Set(
  files.map((f) => new URL(f, self.registration.scope).href),
);
self.oninstall = (event) =>
  event.waitUntil(caches.open(cacheName).then((cache) => cache.addAll(files)));
self.onactivate = (event) => event.waitUntil(self.clients.claim());
self.onfetch = (event) => {
  if (event.request.method !== "GET" || !urls.has(event.request.url)) return;
  event.respondWith(
    fetch(event.request).catch(async () => {
      const cache = await caches.open(cacheName);
      return cache.match(event.request);
    }),
  );
};
