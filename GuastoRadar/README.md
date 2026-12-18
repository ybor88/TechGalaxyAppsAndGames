# GuastoRadar – Officina, gommista e soccorso stradale vicino a te

© Roberto Di Flumeri

![GuastoRadar](logoGuastoRadar.png)

GuastoRadar è una web app (PWA) per chi ha un guasto all'auto. Con il GPS del telefono trova, entro la distanza scelta (**2, 5, 10, 20 o 50 km**, predefinita 5),
officine, gommisti, soccorso stradale, distributori, colonnine di ricarica ed elettrauto, ordinati per distanza,
con orari, telefono e navigazione verso la destinazione.

Online: https://www.aiforge-community.it/pwa/GuastoRadar/ · Scheda: https://www.aiforge-community.it/project/guastoradar

## Funzionalità

- **GPS in alta precisione** (Geolocation API): il permesso viene chiesto all'apertura o al tocco di una categoria.
  Senza GPS si può cercare una città o un indirizzo.
- **6 categorie**: Officina, Gommista, Soccorso stradale, Carburante, Ricarica elettrica, Elettrauto.
- **Distanza a scelta** (2–50 km, ricordata sul telefono) e **risultati ordinati per distanza**: nome, distanza, indirizzo, telefono e orari di apertura
  (aperto/chiuso adesso, orario di chiusura, tabella della settimana) e filtro "Aperti ora".
- **Portami lì**: apre Google Maps con
  `https://www.google.com/maps/dir/?api=1&origin=LAT,LON&destination=LAT,LON&travelmode=driving&dir_action=navigate`.
- **Chiama** con un tocco, **mappa** dei risultati (Leaflet + OpenStreetMap), **preferiti**.
- **Sei in panne?**: 112, soccorso ACI 803.116, invio della posizione via WhatsApp/SMS, carri attrezzi vicini,
  checklist di sicurezza e consigli per i guasti più comuni.
- Italiano e inglese. App Android (APK) e web app installabile su iPhone e PC.

## Privacy

Nessuna registrazione. La posizione serve solo alla ricerca e non viene salvata: preferiti e ultima ricerca restano
nel `localStorage` del telefono.

## App Android (APK)

L'APK è un guscio nativo (Kotlin, WebView) con dentro le stesse pagine della web app, quindi sito e app restano
sempre uguali:

- le pagine arrivano da `AIForge/pwa/GuastoRadar` (copiate nell'APK a ogni build, task `syncWeb`) e sono servite da
  `https://appassets.androidplatform.net` (origine sicura: il GPS del browser funziona);
- permesso di posizione nativo all'apertura, GPS in alta precisione;
- le ricerche `/api/guastoradar/...` vengono girate al sito online `https://www.aiforge-community.it`, sia in release sia
  nell'APK di `start.bat` (per sviluppare il server in locale: `GUASTORADAR_API=http://10.0.2.2:8099` in `local.properties`;
  se non risponde, l'app usa comunque il sito online);
- "Portami lì" apre Google Maps, "Chiama" il telefono, "Invia la mia posizione" la condivisione di Android;
- il tasto Indietro torna alla home, dalla home chiude l'app.

La release è firmata con la chiave di AIForge (`../AIForgeApp/keystore.properties`) ed è in `release/GuastoRadar.apk`.

## Avvio in locale

`start.bat` (da PowerShell: `./start.bat`, opzionale il nome dell'emulatore): compila l'APK, avvia l'emulatore, imposta la
posizione di prova (Napoli) e apre l'app. L'APK è l'app vera, uguale a quella pubblicata: cerca sul sito online ed è firmato
con la chiave di AIForge, quindi va bene anche da installare sul telefono (`GuastoRadar.apk`).

Build di release: `./gradlew assembleRelease`, poi copia `app/build/outputs/apk/release/app-release.apk` in
`release/GuastoRadar.apk` e aggiorna la dimensione in `AIForge/downloads/apk/github.json`.

## Codice

- `app/` – progetto Android (`MainActivity.kt`)
- `../AIForge/pwa/GuastoRadar/` – la web app (index.html, core.js, app.js, app.css, manifest, service worker, icone)
- `../AIForge/src/Controllers/Api/GuastoRadarApi.php` – le API sul server AIForge: `GET /api/guastoradar/nearby?cat=&lat=&lon=&km=&src=tomtom|osm`
  e `GET /api/guastoradar/geocode?q=`. Tiene la chiave TomTom sul server, mette in cache le ricerche (6 ore,
  coordinate arrotondate a ~100 m) e limita le richieste per IP.

## Fonti dei dati

- **TomTom Search API** (fonte principale): attività, telefono e orari.
- **OpenStreetMap / Overpass API** (fonte secondaria): unita ai risultati TomTom senza doppioni.
