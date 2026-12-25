# Soccer Vision – Gli occhi di un vero calciatore

© Roberto Di Flumeri

![Soccer Vision](logoSoccerVision.png)

Soccer Vision è un gioco di calcio 3D in prima persona (web app PWA + app Android): scegli la nazione, la tua città e
giochi il Campionato delle Città da attaccante o da portiere, vedendo il campo con gli occhi del calciatore. Squadre,
maglie e stemmi sono inventati. Gratis, senza account.

Online: https://www.aiforge-community.it/pwa/SoccerVision/ · Scheda: https://www.aiforge-community.it/project/soccervision

## Giocatori

Corpi con proporzioni reali (1,71–1,89 m) costruiti in `world.js`: forme morbide al tornio per busto, cosce, polpacci,
braccia e collo; articolazioni anca, ginocchio, caviglia, spalla e gomito; maglia con colletto, numero sulla schiena e
stemma; calzettoni con banda, scarpe con suola; volto con naso, orecchie, occhi, sopracciglia e capelli di vari stili.
Animazioni di corsa (cadenza, piegamento del ginocchio, braccia a 90°, torsione del busto), posizione da fermo,
portiere pronto al tuffo, tiro di destro e tuffo. In prima persona restano visibili braccia, gambe e scarpe.

## App Android (APK)

Guscio nativo (Kotlin, WebView) con dentro le pagine di `AIForge/pwa/SoccerVision` (copiate a ogni build, task
`syncWeb`), servite da `https://appassets.androidplatform.net`: il gioco funziona tutto offline e la carriera resta sul
telefono. Schermo intero (barre di sistema nascoste), schermo sempre acceso, verticale od orizzontale, vibrazione su
tiri e parate. Il tasto Indietro chiama `window.svBack()`: in partita mette o toglie la pausa, altrove torna indietro.

La release è firmata con la chiave di AIForge (`../AIForgeApp/keystore.properties`) ed è in `release/SoccerVision.apk`.

- `start.bat`: build + emulatore + avvio app (copia l'APK in `SoccerVision.apk`).
- Release: `./gradlew assembleRelease`, poi copia `app/build/outputs/apk/release/app-release.apk` in
  `release/SoccerVision.apk` e aggiorna la dimensione in `AIForge/downloads/apk/github.json`.

## Codice

- `app/` – progetto Android (`MainActivity.kt`)
- `../AIForge/pwa/SoccerVision/` – il gioco: `index.html`, `main.js` (interfaccia, carriera, controlli, audio),
  `match.js` (azioni di gioco), `world.js` (stadio, giocatori, pallone), `data.js` (nazioni e città), `lib/` (Three.js)
