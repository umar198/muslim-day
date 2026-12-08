const CACHE_NAME = "muslim-planner-v23";
const STATE_CACHE_NAME = "mdp-durable-state-v1";
const APP_SHELL = [
  "./",
  "./index.html",
  "./app.html",
  "./ios-install.html",
  "./manifest.webmanifest",
  "./favicon.ico",
  "./favicon-32.png",
  "./apple-touch-icon.png",
  "./icon-192.png",
  "./icon-512.png",
  "./reciter_mahdi.jpg"
];

self.addEventListener("install", event => {
  event.waitUntil(
    caches.open(CACHE_NAME).then(cache =>
      Promise.all(
        APP_SHELL.map(url =>
          fetch(new Request(url, { cache: "reload" }))
            .then(resp => {
              if (resp && resp.status === 200) return cache.put(url, resp);
            })
            .catch(() => {})
        )
      )
    ).then(() => self.skipWaiting())
  );
});

self.addEventListener("activate", event => {
  event.waitUntil(
    caches.keys().then(keys =>
      Promise.all(
        keys
          .filter(k => k !== CACHE_NAME && k !== STATE_CACHE_NAME)
          .map(k => caches.delete(k))
      )
    ).then(() => self.clients.claim())
  );
});

self.addEventListener("fetch", event => {
  if (event.request.method !== "GET") return;
  const reqUrl = new URL(event.request.url);
  if (reqUrl.pathname.endsWith("__mdp_state_v2__.json") || reqUrl.pathname.endsWith("version.json")) return;
  const isHtml = event.request.mode === "navigate" || reqUrl.pathname.endsWith(".html") || reqUrl.pathname.endsWith("/");
  if (isHtml && reqUrl.origin === self.location.origin) {
    // Stale-while-revalidate: instant zero-flicker resume after iOS Screen Time / background wake, fresh in background
    event.respondWith(
      caches.open(CACHE_NAME).then(cache =>
        cache.match(event.request, { ignoreSearch: true }).then(cached => {
          const networkPromise = fetch(new Request(event.request, { cache: "no-cache" })).then(resp => {
            if (resp && resp.status === 200) {
              cache.put(event.request, resp.clone());
            }
            return resp;
          }).catch(() => cached || cache.match("./app.html"));
          return cached || networkPromise;
        })
      )
    );
    return;
  }
  event.respondWith(
    caches.match(event.request).then(cached => {
      if (cached) return cached;
      return fetch(event.request).then(resp => {
        if (resp && resp.status === 200 && event.request.url.startsWith(self.location.origin)) {
          const clone = resp.clone();
          caches.open(CACHE_NAME).then(cache => cache.put(event.request, clone));
        }
        return resp;
      }).catch(() => caches.match("./app.html"));
    })
  );
});
