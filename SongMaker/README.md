# SongMaker – La tua voce diventa una canzone

© Roberto Di Flumeri

![SongMaker](logoSongMaker.png)

SongMaker è un'app musicale (web app PWA + app Android): scrivi il testo (anche con l'AI), scegli genere ed emozione,
canti seguendo il testo che scorre a tempo (come al karaoke), scegli quanto correggere l'intonazione e l'app crea
la base, sistema la voce, aggiunge cori e prepara copertina e video da pubblicare su YouTube, Instagram e Facebook.
Gratis, senza account.

## Registrazione guidata

- Si registra una parte alla volta: strofa, seconda strofa (se il testo ne ha una diversa), ritornello e bridge.
- 4 colpi di metronomo, poi il testo scorre riga per riga a tempo con la base; la riga da cantare si colora mentre
  la canti, con i battiti visibili in alto. Con le cuffie si sente anche la base di quella parte.
- La registrazione si ferma da sola a fine parte. Poi si sceglie l'intonazione (naturale, leggera, media, forte =
  effetto autotune), si ascolta la voce sulla base o da sola e si conferma oppure si rifà.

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
- `../AIForge/pwa/SongMaker/` – la web app: `index.html`, `app.js` (schermate), `audio.js` (base e voce), `media.js`
  (copertina e video), `app.css`, `lib/lame.min.js` (MP3)
