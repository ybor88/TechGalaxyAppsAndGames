# Fight Scugnizzi – Sfide di strada a Napoli

© Roberto Di Flumeri · AIForge Community

![Fight Scugnizzi](logoFightScugnizzi.png)

Fight Scugnizzi è un gioco 3D (web app PWA + app Android) ambientato nei quartieri di Napoli. Crei il tuo scugnizzo
o la tua scugnizza, giri liberamente la città a piedi o in motorino e diventi il campione di ogni quartiere vincendo
sfide sportive stile boxe, sempre leali: chi perde si rialza e stringe la mano.

Online: https://www.aiforge-community.it/pwa/FightScugnizzi/ · Scheda: https://www.aiforge-community.it/project/fightscugnizzi

## Il gioco

- **28 zone di Napoli e provincia**: Quartieri Spagnoli, Spaccanapoli con il Duomo, Rione Sanità, Porta Capuana,
  Vomero, Fuorigrotta, Mergellina, Chiaia e Lungomare, Piazza del Plebiscito con Galleria e Maschio Angioino,
  Capodimonte, Secondigliano, Scampia, Capodichino (aeroporto), Camaldoli, Pianura e Soccavo, Poggioreale,
  Ponticelli e Barra, San Giovanni a Teduccio, Bagnoli, Pozzuoli; e in provincia Caivano (Castello), Afragola
  (stazione Alta Velocità), Volla (mercato), Parco del Vesuvio (cratere), Portici (Reggia), Torre Annunziata
  (Villa di Poppea e pasta al sole), Ercolano (scavi) e Torre del Greco (campanile e corallo).
  Il golfo con Nisida, Procida, Ischia e Capri, e il Vesuvio sullo sfondo.
- **Creatore del personaggio**: sesso, pelle, capelli, barba, maglia (6 tipi, colori, fantasie, scritte, numero),
  pantaloni, scarpe, guanti, catenina, altezza. Il look si cambia nei negozi di abbigliamento.
- **Combattimento**: combo jab–diretto–gancio, calcio frontale, parata (guardia da pugile con le due mani), capriola
  con invulnerabilità, salto, Pugno d'o Vesuvio a barra piena. Hit-stop, scosse della telecamera, scritte a fumetto.
  IA dei rivali: si avvicinano, girano in guardia, attaccano a turno (massimo due alla volta), parano.
- **Città viva**: passanti che non si possono colpire (si scansano e rispondono in napoletano), motorini da guidare,
  botteghe dove mangiare per recuperare energia, consegne di pizze a tempo, scatto con la barra del fiato (CORRI),
  motoscafi nel golfo, traffico di auto moderne (utilitarie, SUV, citycar, taxi, furgoni, autobus), 84 cornetti
  portafortuna, soldi, rispetto e gradi.
- **AdSense**: niente sangue, armi o riferimenti alla criminalità; personaggi e storie inventati.

## Grafica

- Personaggi: modelli e animazioni in motion capture di Quaternius (CC0, `assets/LICENSE_Quaternius_CC0.txt`),
  vestiti dipinti sul corpo via codice e gusci di stoffa generati dal corpo; guardia e calcio procedurali.
- Città costruita via codice (`city.js`, `textures.js`): facciate con persiane e cornici di stucco, botteghe e
  insegne, balconi e ringhiere istanziati, panni stesi che ondeggiano, basoli, mare animato, cielo e Vesuvio.
- Three.js r170 + GLTFLoader + SkeletonUtils. Font Bangers (OFL) e Permanent Marker (Apache 2.0).

## App Android (APK)

Guscio nativo (Kotlin, WebView) con dentro le pagine di `AIForge/pwa/FightScugnizzi` (copiate a ogni build, task
`syncWeb`), servite da `https://appassets.androidplatform.net`: il gioco funziona tutto offline e i progressi restano
sul telefono. Schermo intero, schermo sempre acceso, verticale od orizzontale. Il tasto Indietro chiama
`window.fsBack()`: chiude la finestra aperta o mette in pausa.

La release è firmata con la chiave di AIForge (`../AIForgeApp/keystore.properties`) ed è in `release/FightScugnizzi.apk`.

- `start.bat`: build + emulatore + avvio app (copia l'APK in `FightScugnizzi.apk`).
- Release: `./gradlew assembleRelease`, poi copia `app/build/outputs/apk/release/app-release.apk` in
  `release/FightScugnizzi.apk` e aggiorna la dimensione in `AIForge/downloads/apk/github.json`.

## Codice

- `app/` – progetto Android (`MainActivity.kt`)
- `../AIForge/pwa/FightScugnizzi/` – il gioco: `index.html`, `app.css`, `main.js` (avvio, creatore, HUD, comandi,
  minimappa, salvataggio), `game.js` (giocatore, telecamera, combattimento, IA, passanti, motorino, missioni),
  `city.js` (quartieri, collisioni, mappa), `textures.js`, `people.js` (personaggi e animazioni), `audio.js`
  (suoni e tarantella sintetizzati), `data.js` (quartieri, campioni, frasi), `lib/` (Three.js), `assets/`, `fonts/`
