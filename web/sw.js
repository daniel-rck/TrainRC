// Liefert sofort aus dem Cache und holt im Hintergrund die neue Fassung für den nächsten Start.
const CACHE='zugfunk';
const FILES=['./','manifest.webmanifest','icon-192.png','icon-512.png','icon-maskable.png'];
self.addEventListener('install',e=>{
  self.skipWaiting();
  e.waitUntil(caches.open(CACHE).then(c=>c.addAll(FILES.map(f=>new Request(f,{cache:'reload'})))));
});
self.addEventListener('activate',e=>e.waitUntil(self.clients.claim()));
self.addEventListener('fetch',e=>{
  if(e.request.method!=='GET'||new URL(e.request.url).origin!==location.origin) return;
  const key=e.request.mode==='navigate'?'./':e.request;
  const fresh=fetch(key,{cache:'no-cache'}).then(async r=>{
    if(r.ok&&!r.redirected) await (await caches.open(CACHE)).put(key,r.clone());
    return r;
  });
  e.waitUntil(fresh.catch(()=>{}));
  e.respondWith(caches.match(key).then(hit=>hit||fresh));
});
