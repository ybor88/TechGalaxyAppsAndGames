# SongMaker – La tua voce diventa una canzone

© Roberto Di Flumeri

![SongMaker](logoSongMaker.png)

SongMaker è un'app musicale (web app PWA + app Android): scrivi il testo (anche con l'AI), scegli genere ed emozione,
registri il tuo timbro (5 vocali, 10 secondi) e la **voce AI canta tutto il testo con la tua voce**, a tempo sulla
base; poi l'app aggiunge cori e prepara copertina e video da pubblicare su YouTube, Instagram e Facebook. Chi preferisce
può ancora cantare la canzone di persona. Gratis, senza account.

## La voce AI (tutto nel telefono)

`voice.js` fa cantare il testo con il timbro di chi usa l'app, senza server e senza costi:

1. **Timbro**: registrazione guidata delle vocali A E I O U; per ognuna trova il tratto intonato, l'altezza media e
   ritaglia i singoli periodi della voce (grani). Il timbro resta nel telefono (IndexedDB, store `profile`).
2. **Testo → suoni**: regole dell'italiano (c/g dolci e dure, gli, gn, sc, qu, doppie, semivocali, accenti) e
   divisione in sillabe; con poche note unisce le vocali tra parole (sinalefe).
3. **Melodia**: per ogni verso note da 1/8 o 1/16 sulla griglia della base, nella tonalità e negli accordi della
   canzone, dentro l'estensione della voce registrata; le sillabe accentate durano di più, i ritornelli si ripetono uguali.
4. **Sintesi**: le vocali sono grani della voce vera rimessi in fila all'altezza della nota (PSOLA), con vibrato,
   legato e passaggi morbidi tra le vocali; consonanti con rumore filtrato, chiusure e nasali. Nel ritornello
   raddoppio e armonia a una terza.

Online: https://www.aiforge-community.it/pwa/SongMaker/ · Scheda: https://www.aiforge-community.it/project/songmaker

## Privacy

Nessuna registrazione: canzoni, registrazioni e impostazioni restano sul dispositivo (IndexedDB e `localStorage`).
Solo l'aiuto AI sui testi passa dal server AIForge (`POST /api/songmaker/lyrics`, `SongmakerApi.php`) per ottenere la
risposta.

## App Android (APK)

Guscio nativo (Kotlin, WebView) con dentro le pagine di `AIForge/pwa/SongMaker` (copiate a ogni build, task `syncWeb`),
servite da `https://appassets.androidplatform.net`: base, voce, copertina e video funzionano offline, internet serve solo
all'AI dei testi (il server risponde con CORS a quell'origine).

- **Microfono**: il permesso Android viene chiesto la prima volta che premi "Registra".
- **File**: MP3, WAV, video e copertina passano al ponte `SongMakerAndroid` (`begin` → `chunk` base64 → `finish`) e si
  salvano con la finestra "Salva" di Android o si condividono dal menu di condivisione (FileProvider).
- **Carica audio**: selettore di file di Android.
- **Indietro**: `window.smBack()` chiude il pannello aperto, poi torna all'elenco delle canzoni.

La release è firmata con la chiave di AIForge (`../AIForgeApp/keystore.properties`) ed è in `release/SongMaker.apk`.

- `start.bat`: build + emulatore + avvio app (copia l'APK in `SongMaker.apk`).
- Release: `./gradlew assembleRelease`, poi copia `app/build/outputs/apk/release/app-release.apk` in
  `release/SongMaker.apk` e aggiorna la dimensione in `AIForge/downloads/apk/github.json`.

## Codice

- `app/` – progetto Android (`MainActivity.kt`)
- `../AIForge/pwa/SongMaker/` – la web app: `index.html`, `app.js` (schermate), `audio.js` (base e voce), `voice.js` (voce AI), `media.js`
  (copertina e video), `app.css`, `lib/lame.min.js` (MP3)
