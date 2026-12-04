const CACHE_NAME = "vr-solar-lab-v1";

self.addEventListener("install", (event) => {
  self.skipWaiting();
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k)))
    ).then(() => self.clients.claim())
  );
});

// Cache-first for immutable CheerpJ runtime chunks & stale-while-revalidate for local app files
self.addEventListener("fetch", (event) => {
  const req = event.request;
  if (req.method !== "GET") return;

  const url = new URL(req.url);
  const isCheerpjCdn = url.hostname === "cjrtnc.leaningtech.com";
  const isJar = url.pathname.endsWith(".jar");

  // Do not intercept Range requests (CheerpJ uses HTTP Range for rt.jar)
  if (req.headers.has("range")) return;

  if (isCheerpjCdn) {
    event.respondWith(
      caches.open(CACHE_NAME).then((cache) =>
        cache.match(req).then((cached) => {
          if (cached) return cached;
          return fetch(req).then((resp) => {
            if (resp && resp.status === 200) {
              cache.put(req, resp.clone());
            }
            return resp;
          });
        })
      )
    );
  } else if (isJar) {
    event.respondWith(
      caches.open(CACHE_NAME).then((cache) =>
        cache.match(req).then((cached) => {
          const network = fetch(req).then((resp) => {
            if (resp && resp.status === 200) {
              cache.put(req, resp.clone());
            }
            return resp;
          });
          return cached || network;
        })
      )
    );
  }
});
