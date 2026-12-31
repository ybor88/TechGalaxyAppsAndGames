# Balloon! – Storie in fumetti e cartoni

© Roberto Di Flumeri

![Balloon!](logoBalloon.png)

Racconti la storia e i personaggi: l'IA scrive il copione e Balloon! lo trasforma in un cartone animato con voci
italiane, musica e rumori e in un fumetto da sfogliare. Si scarica in video (MP4), audio (MP3), PDF e PNG e si condivide
su WhatsApp, Instagram, TikTok, Facebook e sulle altre app. Gratis, senza account. Web app PWA + app Android.

## Come nasce un cartone

1. **Idea**: anche una frase. I personaggi si descrivono a parole e il disegno cambia mentre scrivi; oppure si ritoccano a
   mano (62 specie, 24 abiti, capelli, colori, accessori, 10 voci).
2. **Copione**: `POST /api/balloon/storia` (`AIForge/src/Controllers/Api/BalloonApi.php`, Google Gemini, stessa chiave di
   Parly e CookForge). La risposta è un JSON che `storia.js` controlla e ripara. Se l'IA non è raggiungibile ci sono quattro
   trame già pronte (`aiuti.js`) che usano i personaggi scritti dall'utente.
3. **Cartone**: tutto sul dispositivo. `regia.js` calcola tempi, movimenti, inquadrature e labiale; `suono.js` fa doppiaggio,
   musica e rumori; `esporta.js` crea il video.
4. **Modifiche**: ogni battuta, scena e personaggio si cambia a mano, oppure si chiede all'IA ("fai finire la storia sotto la
   pioggia"). Cinque stili: Cartone 3D (predefinito, `cartone3d.js`), cartone, fumetto, manga, pastello. Tre formati: 9:16, 1:1, 16:9.

## Privacy

Storie, voci e video restano sul dispositivo (IndexedDB). Al server arriva solo il testo dell'idea e, per le modifiche, il
copione: serve per la risposta e non viene conservato.

## App Android (APK)

Guscio nativo (Kotlin, WebView) con dentro le pagine di `AIForge/pwa/Balloon` (copiate a ogni build, task `syncWeb`), voce
italiana compresa: l'APK pesa circa 50 MB e funziona offline, tranne la scrittura delle storie con l'IA.

- **File**: passano al ponte `BalloonAndroid` (`begin` → `chunk` base64 → `finish(azione, app)`).
- **Video per i social**: se il WebView non sa creare H.264 e AAC, il video viene convertito dal telefono (Media3 Transformer).
- **Indietro**: `window.balloonBack()` chiude il pannello aperto, poi torna all'inizio.

La release è firmata con la chiave di AIForge (`../AIForgeApp/keystore.properties`) ed è in `release/Balloon.apk`.

- `start.bat`: build + emulatore + avvio app (copia l'APK in `Balloon.apk`).
- Release: `./gradlew assembleRelease`, copia `app/build/outputs/apk/release/app-release.apk` in `release/Balloon.apk`, poi
  `php tools/apk_sync.php Balloon` dalla cartella AIForge.
- Se cambi gli elenchi (specie, luoghi, azioni...): `node tools/balloon_elenchi.mjs` dalla cartella AIForge controlla che il
  server li conosca tutti.

## Crediti

Three.js (MIT). Disegni, animazioni, musiche, rumori e storie di esempio: originali. Voce: modello "Paola" per Piper (CC0). ONNX Runtime Web
(MIT), mp4-muxer (MIT), lamejs (LGPL), AndroidX Media3 (Apache 2.0). Caratteri: Bangers, Comic Neue, Baloo 2 (SIL OFL).
