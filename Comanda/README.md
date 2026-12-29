# Comanda! – Il gioco del ristorante

© Roberto Di Flumeri

![Comanda!](logoComanda.png)

**Gestisci · Cucina · Servizio · Successo.** Gioco 3D in cui si gestisce un ristorante italiano. Gratis, senza account, offline.

Online: https://www.aiforge-community.it/pwa/Comanda/ · Scheda: https://www.aiforge-community.it/project/comanda

## Il gioco

- **Servizio**: accogli, prendi la comanda, cucina (SALTA! e PRONTO!), servi, porta il conto, pulisci.
- **Menù** (taccuino): 16 ricette, prezzi, ricette nuove da imparare riconoscendo gli ingredienti.
- **Agenda** (calendario): prenotazioni, meteo, eventi, turni e riposi.
- **Pulizia** (spruzzino): tavoli, macchie, punteggio igiene.
- **Forniture** (camion): 11 ingredienti con scadenza, consegna veloce durante il servizio.
- **Locale** (cappello): 10 migliorie, 4 ruoli da assumere, 12 traguardi, 10 livelli.

## Codice

- `../AIForge/pwa/Comanda/`: il gioco (copiato nell'APK dal task Gradle `syncWeb`)
  - `data.js` contenuti e pianta del locale · `sim.js` simulazione del servizio, senza grafica (gira anche in Node) ·
    `campaign.js` giorni, cassa, dispensa, livelli · `models.js` modelli 3D via codice · `world.js` scena, telecamera, effetti ·
    `main.js` interfaccia e ciclo · `audio.js` suoni e musica sintetizzati
  - a ogni modifica aumenta `VERSION` in `sw.js`; aprendo la pagina con `?debug` lo stato è in `window.__c`
- `app/`: guscio Android (WebView, schermo intero). Il tasto Indietro chiama `window.cmBack()`.

## Build

`start.bat` compila, avvia l'emulatore e installa. Release: `gradlew assembleRelease`, poi copia
`app/build/outputs/apk/release/app-release.apk` in `release/Comanda.apk` e, da `AIForge`, `php tools/apk_sync.php Comanda`.
La firma usa `../AIForgeApp/keystore.properties`.

Librerie e font: Three.js (MIT), Lilita One e Nunito (OFL, licenze in `fonts/`).
