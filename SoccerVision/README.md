# Soccer Vision – Il calcio delle grandi decisioni

© Roberto Di Flumeri

![Soccer Vision](logoSoccerVision.png)

Soccer Vision è un gioco di calcio cartoon a decisioni (web app PWA + app Android): scegli la nazione, la tua città e
giochi il Campionato delle Città da attaccante o da portiere. Squadre, maglie e stemmi sono inventati. Gratis, senza
account.

Online: https://www.aiforge-community.it/pwa/SoccerVision/ · Scheda: https://www.aiforge-community.it/project/soccervision

## Come funziona (match.js)

Ogni azione avanza da sola; nei momenti chiave il gioco rallenta (`state = 'decide'`) e `onEvent('choices')` mostra
le scelte con la probabilità di riuscita, calcolata dalla zona del campo e dalla differenza di forza tra le città.

- **Attaccante**: zone a 30 m, al limite, in area e a tu per tu col portiere (`ZONE_Z`). Scelte: dribbling, uno-due,
  passaggio al compagno (assist), tiro; davanti al portiere anche pallonetto e dribbling del portiere.
- **Portiere**: telecamera dietro la porta. Uno contro uno: esci sui piedi o resta in porta; poi il tuffo
  (sinistra, centro, destra) con la "lettura" del tiratore, giusta circa due volte su tre.
- Movimenti a obiettivi (`go`), pallone a parabole (`ballTo`), telecamera alle spalle del tuo giocatore (in verticale
  più alta, così l'azione resta sopra il pannello delle scelte). Divisa di riserva automatica se i colori si somigliano.

## Giocatori cartoon (world.js)

Testa grande con occhioni, pupille e sopracciglia, corpo a capsule morbide, materiali a tre toni (`MeshToonMaterial`)
e contorno nero (forma gonfiata lungo le normali, vista da dietro). Maglia con numero sulla schiena, capelli di cinque
stili, scarpe colorate. Animazioni: corsa elastica, posizione da fermo, portiere pronto, tiro, tuffo, esultanza e
delusione (`pose = 'cheer' | 'sad'`).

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
