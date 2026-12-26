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


## Grafica: calciatori 3D veri e prima persona

- **Prima persona** (`match.js`, `updateCamera` e `placeView`): la telecamera è negli occhi del tuo giocatore.
  Da attaccante vedi in basso le tue scarpe e il pallone (corpo "vista gambe" agganciato alla telecamera e inclinato
  verso l'obiettivo); da portiere vedi i tuoi guantoni, portati nel punto giusto dello schermo con la cinematica
  inversa a due ossa (pronto, tuffo, presa). Nel tuffo la vista scende e si inclina.
- **Calciatori** (`players.js`): modello umano con scheletro di 65 ossa, viso, capelli e barba, animazioni in motion
  capture (corsa, scatto, attesa, esultanza, caduta…) mescolate secondo la velocità; tiro, posizione del portiere,
  tuffo e delusione sono ritocchi procedurali sulle ossa. Le divise sono dipinte sul corpo via codice usando una mappa
  delle zone (`assets/kitmap.png`: maglia, maniche, pantaloncini, calzettoni, scarpe con le coordinate del corpo):
  tinta unita, strisce, cerchi, fascia o metà, numero e nome sulla schiena, guanti con polsino. Scarpe lisce generate
  dal piede del modello.
- Modelli e animazioni: **Quaternius** (Universal Base Characters, Universal Animation Library 1 e 2), licenza **CC0**
  (`assets/LICENSE_Quaternius_CC0.txt`). Gli asset sono preparati con uno script (gltf-transform): texture ridotte,
  animazioni scelte e alleggerite, mappe delle divise. Totale circa 1,9 MB.
- Stadio serale: tribune piene, fari, cartelloni LED, maxischermo, scia del pallone, coriandoli, neve a dicembre;
  post-processing fatto in casa (bagliore, ACES, vignettatura). Three.js r170 + GLTFLoader: stesso gioco su Android
  (APK), iPhone e PC.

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
