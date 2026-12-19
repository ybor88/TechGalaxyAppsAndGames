#!/bin/sh
# Pyrravel — esporta la versione web (Godot 4.8, Web senza thread) e la copia nella PWA di AIForge
# (AIForge/pwa/Pyrravel e AIForge_upload/pwa/Pyrravel). © Roberto Di Flumeri
# Uso: sh export_web.sh   (dalla cartella Pyrravel; richiede i template di export 4.8 installati)
set -e
cd "$(dirname "$0")"
GODOT="${GODOT:-/c/Users/rober/Godot/Godot_v4.8-stable_win64_console.exe}"
VER="${1:-1}"
mkdir -p build_web && touch build_web/.gdignore
"$GODOT" --headless --path . --export-release "Web" build_web/index.html
sed -i 's/<html lang="en">/<html lang="it">/' build_web/index.html
python -I - "$VER" <<'PY'
import sys, json
from PIL import Image
v = sys.argv[1]
src = Image.open('assets/logo.png').convert('RGB')
for s, n in ((192, 'icon-192.png'), (512, 'icon-512.png'), (180, 'apple-touch-icon.png')):
    src.resize((s, s), Image.LANCZOS).save('build_web/' + n, optimize=True)
m = {
  "name": "Pyrravel – L'Ultimo Giuramento",
  "short_name": "Pyrravel",
  "description": "Gioco d'azione 3D: Aldric, l'ultimo cavaliere del Giuramento, sfida il drago Vharzul. © Roberto Di Flumeri",
  "id": "/pwa/Pyrravel/",
  "start_url": "/pwa/Pyrravel/index.html?source=pwa",
  "scope": "/pwa/Pyrravel/",
  "display": "fullscreen",
  "orientation": "landscape",
  "background_color": "#080505",
  "theme_color": "#080505",
  "lang": "it",
  "categories": ["games"],
  "icons": [
    {"src": "/pwa/Pyrravel/icon-192.png", "sizes": "192x192", "type": "image/png", "purpose": "any"},
    {"src": "/pwa/Pyrravel/icon-512.png", "sizes": "512x512", "type": "image/png", "purpose": "any"}
  ]
}
open('build_web/manifest.webmanifest', 'w', encoding='utf-8').write(json.dumps(m, ensure_ascii=False, indent=2) + '\n')
files = ['./', 'index.html', 'index.js', 'index.wasm', 'index.pck', 'index.png', 'index.icon.png',
         'index.apple-touch-icon.png', 'index.audio.worklet.js', 'index.audio.position.worklet.js',
         'manifest.webmanifest', 'icon-192.png', 'icon-512.png', 'apple-touch-icon.png']
sw = """// Pyrravel — service worker: il gioco resta giocabile anche offline dopo il primo avvio. © Roberto Di Flumeri
const VERSION = 'pyrravel-v%s';
const FILES = %s;
self.addEventListener('install', e => {
  e.waitUntil(caches.open(VERSION).then(c => c.addAll(FILES)).then(() => self.skipWaiting()));
});
self.addEventListener('activate', e => {
  e.waitUntil(caches.keys().then(keys => Promise.all(keys.filter(k => k !== VERSION).map(k => caches.delete(k))))
    .then(() => self.clients.claim()));
});
self.addEventListener('fetch', e => {
  if (e.request.method !== 'GET') return;
  e.respondWith(caches.match(e.request, {ignoreSearch: true}).then(r => r || fetch(e.request)));
});
""" % (v, json.dumps(files))
open('build_web/sw.js', 'w', encoding='utf-8').write(sw)
PY
cat > build_web/.htaccess <<'HT'
# Pyrravel (web) — tipi e compressione per i file del motore Godot. © Roberto Di Flumeri
AddType application/wasm .wasm
AddType application/octet-stream .pck
AddType application/manifest+json .webmanifest
<IfModule mod_deflate.c>
    AddOutputFilterByType DEFLATE application/wasm application/octet-stream application/javascript text/html
</IfModule>
<IfModule mod_headers.c>
    <FilesMatch "^sw\.js$">
        Header set Cache-Control "no-cache"
    </FilesMatch>
</IfModule>
HT
for D in ../AIForge/pwa/Pyrravel ../AIForge_upload/pwa/Pyrravel; do
    rm -rf "$D" && mkdir -p "$D"
    cp build_web/index.* build_web/icon-*.png build_web/apple-touch-icon.png build_web/manifest.webmanifest build_web/sw.js build_web/.htaccess "$D"/
done
echo "Web export copiato in AIForge/pwa/Pyrravel e AIForge_upload/pwa/Pyrravel"
