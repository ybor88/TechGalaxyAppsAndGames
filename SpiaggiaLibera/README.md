# Spiaggia Libera – Trova la tua spiaggia libera vicino a te

© Roberto Di Flumeri

![Spiaggia Libera](logoSpiaggiaLibera.png)

Spiaggia Libera è una web app (PWA) con app Android che mostra **solo le spiagge libere** entro la distanza scelta:
scegli il Comune (o usa la posizione), scegli la distanza da 1 a 20 km e vedi la mappa. Gratis, senza account.

Online: https://www.aiforge-community.it/pwa/SpiaggiaLibera/ · Scheda: https://www.aiforge-community.it/project/spiaggia-libera

## Funzionalità

- Ricerca del Comune o della località (elenco dentro l'app, ricerca online come riserva) oppure GPS.
- Cursore della distanza da 1 a 20 km, mappa con il cerchio del raggio, elenco ordinato per distanza.
- Tipi: **libera** (indicata come gratuita su OSM), **libera attrezzata**, **probabilmente libera** (nessuno stabilimento
  mappato), **con stabilimenti** (nascosta di default). Escluse spiagge private, a pagamento e naturiste.
- Scheda: fondo (sabbia/ciottoli/scogli), servizi vicini con distanza (docce, bagni, acqua, parcheggio, bar, ristorante),
  bagnino, cani, accessibilità, foto da Wikidata/Wikimedia Commons, **Portami lì** (Google Maps, Mappe di Apple su iPhone).
- **Affollamento ora**: segnalazioni anonime (poco / abbastanza / piena) valide 3 ore, inviabili solo entro 1,5 km dalla
  spiaggia; il server salva solo un'impronta del dispositivo e il livello, poi le cancella.
- Preferiti, note con stelle e foto personali: solo sul dispositivo.

## Struttura

- Web app: `../AIForge/pwa/SpiaggiaLibera` (copiata nell'APK dal task Gradle `syncWeb`).
- Dati: `data/index.json`, `data/places.json`, `data/t/<lat>_<lon>.json`, generati da `tools/build_data.py`
  dall'estratto Italia di Geofabrik (OpenStreetMap, ODbL). Per aggiornarli:
  `python tools/build_data.py italy-AAMMGG.osm.pbf ../AIForge/pwa/SpiaggiaLibera/data` (serve `pip install osmium`),
  poi aumenta `VERSION` in `sw.js` e ricompila l'APK.
- Server: `AIForge/src/Controllers/Api/SpiaggiaApi.php` (`/api/spiaggia/crowd`, `/api/spiaggia/geocode`), tabella
  `spiaggia_crowd` (migrazione `2026-12-22_spiaggia_libera.sql`).
- Guscio Android: `app/src/main/java/com/spiaggialibera/app/MainActivity.kt` (WebView, GPS, foto, condivisione,
  Indietro → `window.slBack`).

## Build

`start.bat` compila e installa la versione debug sull'emulatore; la release (`gradlew assembleRelease`) usa la chiave di
`../AIForgeApp/keystore.properties`. APK pubblicato: `release/SpiaggiaLibera.apk`.

Librerie: Leaflet 1.9.4 (BSD-2). Mappa e dati © contributori OpenStreetMap.
