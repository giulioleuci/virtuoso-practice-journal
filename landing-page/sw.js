// Removes the service worker of the old web app, which was published at this address
// and keeps showing it from its cache. The journal it saved (IndexedDB) is not touched.
// Keep this file: a browser may come back after months.
self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', (event) => event.waitUntil((async () => {
  // Caches are shared by the whole origin: only the ones of this scope.
  const own = (await caches.keys()).filter((key) => key.endsWith(self.registration.scope));
  await Promise.all(own.map((key) => caches.delete(key)));
  await self.registration.unregister();
  for (const client of await self.clients.matchAll({ type: 'window' })) client.navigate(client.url);
})()));
