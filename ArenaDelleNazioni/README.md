# Arena delle Nazioni – Torneo mondiale di arti marziali

© Roberto Di Flumeri

![Arena delle Nazioni](logoArenaDelleNazioni.png)

Picchiaduro 3D: crei il tuo lottatore, scegli un Paese sul mappamondo e affronti il suo campione nella sua arena.
Il torneo finisce quando hai vinto in tutte le 195 nazioni. Gratis, senza account, offline.

Online: https://www.aiforge-community.it/pwa/ArenaDelleNazioni/ · Scheda: https://www.aiforge-community.it/project/arena-delle-nazioni

## Il gioco

- 195 nazioni, 31 discipline (kenjutsu, capoeira, taekwondo, muay thai, lucha libre, savate…), 33 tipi di arena, 36 costumi
- Catene di colpi, contrattacchi, parata perfetta, prese, schivate, guardia che si consuma, mossa speciale
- Creatore del lottatore, 4 abilità, stili e costumi da imparare battendo i campioni
- Tastiera, touch e gamepad; palestra con esercizi guidati

## Codice

- `../AIForge/pwa/ArenaDelleNazioni/`: il gioco (copiato nell'APK dal task Gradle `syncWeb`)
  - `nazioni.js` Paesi, campioni e arene · `costumi.js` abiti · `mosse.js` mosse e discipline · `lotta.js` regole e avversario automatico
    (senza grafica, girano in Node) · `rig.js` `lottatori.js` `combattente.js` `equip.js` personaggi · `arene.js` `folla.js` `effetti.js` scena ·
    `gioco.js` l'incontro · `mondo.js` mappamondo · `vetrina.js` creatore · `salvataggio.js` carriera · `audio.js` suoni e musica · `main.js` interfaccia
  - a ogni modifica aumenta `VERSION` in `sw.js`; con `?debug` lo stato è in `window.__a`
- `app/`: guscio Android (WebView, schermo intero). Il tasto Indietro chiama `window.anBack()`.
- `tools/`: `prova.mjs` torneo automatico di controllo · `equilibra.mjs` bilancia le discipline · `carriera.mjs` carriera simulata ·
  `galleria.html`, `mondo.html` viste di prova · `dati.js` prepara mappa e bandiere

## Build

`start.bat` compila, avvia l'emulatore e installa. Release: `gradlew assembleRelease`, poi copia
`app/build/outputs/apk/release/app-release.apk` in `release/ArenaDelleNazioni.apk` e, da `AIForge`, `php tools/apk_sync.php ArenaDelleNazioni`.
La firma usa `../AIForgeApp/keystore.properties`.

Crediti: Three.js (MIT), corpi e parte delle animazioni Quaternius (CC0), mappa Natural Earth (pubblico dominio),
bandiere flag-icons (MIT), font Cinzel e Barlow Condensed (OFL).
