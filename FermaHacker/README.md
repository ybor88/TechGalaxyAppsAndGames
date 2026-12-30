# Ferma l'Hacker! – Sei tu la polizia della rete

© Roberto Di Flumeri

![Ferma l'Hacker!](logoFermaHacker.png)

Difendi Valchiara, una città olografica in 3D, da dodici tipi di attacchi informatici. Quando un palazzo diventa rosso scegli
dove intervenire: ogni attacco è una prova diversa, e alla fine insegui il segnale dell'hacker. Gratis, senza account, offline.

Online: https://www.aiforge-community.it/pwa/FermaHacker/ · Scheda: https://www.aiforge-community.it/project/ferma-hacker

## Il gioco

- 30 casi in 6 capitoli, turno di notte senza fine, allerta del giorno uguale per tutti, accademia con 6 difficoltà
- Prove: messaggi trappola, password, siti gemelli, comandi nascosti, aggiornamento truccato, Wi-Fi fantasma, virus del riscatto,
  diluvio di richieste, telefonata, fuga di dati, messaggio cifrato, caccia al segnale. Cambiano a ogni partita
- 10 gradi, 4 attrezzi da migliorare, fascicolo con i consigli per la vita vera
- Città, persone, aziende e indirizzi sono inventati; la polizia della rete del gioco non è un corpo reale

## Codice

- `../AIForge/pwa/FermaHacker/`: il gioco (copiato nell'APK dal task Gradle `syncWeb`)
  - `scena.js` città, attacchi, telecamera e bagliori · `prove.js` le dodici prove · `gioco.js` il turno · `contenuti.js` testi e casi ·
    `main.js` menu · `audio.js` suoni e musica generati · `salvataggio.js` progressi
  - a ogni modifica aumenta `VERSION` in `sw.js`; in locale con `?debug` lo stato è in `window.F`
  - per controllare una prova: ogni prova ha `risolvi()`, che fa una mossa giusta
- `app/`: guscio Android (WebView, schermo intero). Il tasto Indietro chiama `window.fermaBack()`.

## Build

`start.bat` compila, avvia l'emulatore e installa. Release: `gradlew assembleRelease`, poi copia
`app/build/outputs/apk/release/app-release.apk` in `release/FermaHacker.apk` e, da `AIForge`, `php tools/apk_sync.php FermaHacker`.
La firma usa `../AIForgeApp/keystore.properties`.

Crediti: Three.js (MIT), caratteri Saira e JetBrains Mono (OFL).
