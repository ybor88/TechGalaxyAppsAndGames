# TagliaBolletta

© Roberto Di Flumeri

![TagliaBolletta](logoTagliaBolletta.png)

**Confronta · Risparmia · Taglia i costi.** Parte dalla bolletta di luce o gas e la confronta con le offerte per la casa
pubblicate ogni giorno sul Portale Offerte (ARERA / Acquirente Unico). Gratis, senza account.

Online: https://www.aiforge-community.it/pwa/TagliaBolletta/ · Scheda: https://www.aiforge-community.it/project/tagliabolletta

## Funzionalità

- **Bolletta in PDF o foto**: letta sul dispositivo (pdf.js, Tesseract per le foto). In alternativa si scrivono i valori.
- **Codice offerta**: se è in bolletta e l'offerta è ancora in vendita, usa le condizioni ufficiali.
- **Confronto**: quanto spendi oggi in un anno, offerta a metà classifica, offerta più economica, differenza in euro.
- **Classifica** di fisso, variabile e PLACET adatti a provincia, potenza, residenza e consumo, con sconti e condizioni.
- **Prezzo all'ingrosso a scelta** (PUN/PSV: 12 mesi, 3 mesi, ultimo mese, valore scritto) per le offerte variabili.
- **Lettura con l'AI** facoltativa: mostra prima il testo, già senza dati personali.
- **I miei controlli**: storico solo sul dispositivo.

## Struttura

- Pagine web: `../AIForge/pwa/TagliaBolletta` (copiate nell'APK dal task Gradle `syncWeb`). `core.js` = calcoli e lettura
  della bolletta, `app.js` = interfaccia, `data/*.json` = offerte incluse.
- Offerte: `AIForge/src/Models/EnergyOffers.php` converte gli open data; `php tools/tagliabolletta_dati.php` (da AIForge)
  rigenera i file inclusi.
- Server: `AIForge/src/Controllers/Api/TagliaBollettaApi.php` (`offers` offerte del giorno, `read` lettura AI).
- Guscio Android: `app/src/main/java/com/tagliabolletta/app/MainActivity.kt`.

## Build

`start.bat` compila, avvia l'emulatore e installa la versione debug. La release firmata (`gradlew assembleRelease`) usa la
chiave di `../AIForgeApp/keystore.properties`; l'APK pubblicato è `release/TagliaBolletta.apk`.

Gli importi sono stime: prima di firmare vanno verificate le condizioni del fornitore. Librerie: pdf.js e Tesseract.js (Apache 2.0).
