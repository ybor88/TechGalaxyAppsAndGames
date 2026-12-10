// HoopsMeet — service worker: app installabile, interfaccia disponibile offline, notifiche push. © Roberto Di Flumeri
const VERSION = 'hoopsmeet-v1'; // aumentala a ogni rilascio: le app installate si aggiornano
const SHELL = ['./', 'assets/app.css', 'assets/app.js', 'assets/icons/logo.svg', 'assets/icons/icon-192.png',
  'assets/vendor/leaflet/leaflet.js', 'assets/vendor/leaflet/leaflet.css', 'manifest.webmanifest'];

self.addEventListener('install', event => {
  event.waitUntil(caches.open(VERSION).then(c => c.addAll(SHELL)).then(() => self.skipWaiting()));
});

self.addEventListener('activate', event => {
  event.waitUntil(caches.keys().then(keys => Promise.all(keys.filter(k => k !== VERSION).map(k => caches.delete(k))))
    .then(() => self.clients.claim()));
});

self.addEventListener('fetch', event => {
  const url = new URL(event.request.url);
  // API e mappe sempre dalla rete: mai dati vecchi su posti e partite.
  if (event.request.method !== 'GET' || url.origin !== location.origin || url.pathname.includes('/api/')) return;
  event.respondWith(
    fetch(event.request).then(res => {
      if (res.ok && (url.pathname.includes('/assets/') || event.request.mode === 'navigate')) {
        const copy = res.clone();
        caches.open(VERSION).then(c => c.put(event.request.mode === 'navigate' ? './' : event.request, copy));
      }
      return res;
    }).catch(() => caches.match(event.request.mode === 'navigate' ? './' : event.request, { ignoreSearch: true }))
  );
});

// Il push arriva senza contenuto: chiediamo al server l'ultima notifica dell'utente e la mostriamo.
self.addEventListener('push', event => {
  event.waitUntil((async () => {
    let n = { title: 'HoopsMeet', body: 'Hai una nuova notifica', link: '#/notifiche' };
    try {
      const res = await fetch('api/notifications?latest=1', { credentials: 'include' });
      const data = await res.json();
      if (data.notifications && data.notifications[0]) n = data.notifications[0];
    } catch (e) { /* offline: notifica generica */ }
    await self.registration.showNotification(n.title, {
      body: n.body, icon: 'assets/icons/icon-192.png', badge: 'assets/icons/icon-192.png',
      tag: 'hm-' + (n.id || 'x'), data: { link: n.link || '#/notifiche' },
    });
  })());
});

self.addEventListener('notificationclick', event => {
  event.notification.close();
  const target = new URL('./' + (event.notification.data?.link || ''), self.registration.scope).href;
  event.waitUntil(self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then(list => {
    for (const c of list) { if ('focus' in c) { c.navigate(target); return c.focus(); } }
    return self.clients.openWindow(target);
  }));
});
