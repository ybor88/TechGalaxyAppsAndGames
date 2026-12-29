# Tagliami Così! – Provalo su di te, mostralo al barbiere

© Roberto Di Flumeri

![Tagliami Così!](logoTagliamiCosi.png)

Carichi una tua foto, scegli il taglio (16 da uomo, 14 da donna, o descritto a parole), il colore e la barba: l'IA li
applica alla foto e il volto resta il tuo. Poi mostri al barbiere la foto a tutto schermo con le misure, gliela mandi su
WhatsApp o condividi lo schermo in diretta. Gratis, senza account. Web app PWA + app Android.

## Come funziona

1. **Foto** (`volto.js`, sul dispositivo): MediaPipe trova il viso, controlla che sia frontale e uno solo, e ritaglia 3:4.
2. **Colore** (sul dispositivo, anche offline): la maschera dei capelli viene ricolorata mantenendo luci e ombre.
3. **Taglio e barba** (`POST /api/tagliami/prova`, `AIForge/src/Controllers/Api/TagliamiApi.php`): FLUX.2 klein su Cloudflare
   Workers AI. La risposta viene allineata alla foto vera e si prendono solo capelli e barba: viso, vestiti e sfondo sono
   quelli originali. Se il risultato non somiglia alla persona viene scartato e si riprova una volta.
4. **Schermo condiviso** (`/api/tagliami/schermo`): il telefono cifra le immagini (AES-GCM) con una chiave che sta solo nel
   link dopo il `#`. Il server conserva il blocco cifrato al massimo 30 minuti e lo cancella alla chiusura.

## Attivare l'IA

In `AIForge/config/config.php` (vedi `config.example.php`, sezione `tagliami`): Account ID e token API di un account
Cloudflare gratuito. La quota gratuita basta per circa 75 foto al giorno. Senza questi dati l'app funziona con colori,
catalogo e schede, e avvisa che l'IA non è disponibile.

## Privacy

Foto e prove restano sul dispositivo (IndexedDB). Il ritaglio parte solo quando si prova un taglio, dopo il consenso, e
AIForge non lo salva.

## App Android (APK)

Guscio Kotlin + WebView con dentro le pagine di `AIForge/pwa/TagliamiCosi` (task `syncWeb`). Firma di release: chiave di
AIForge (`../AIForgeApp/keystore.properties`).

- `start.bat`: build + emulatore + avvio app.
- Release: `./gradlew assembleRelease`, copia `app/build/outputs/apk/release/app-release.apk` in `release/TagliamiCosi.apk`, poi
  `php tools/apk_sync.php TagliamiCosi` dalla cartella AIForge.
- Se cambi tagli, colori o barbe: `node tools/tagliami_elenchi.mjs` dalla cartella AIForge.

## Crediti

Disegni dei tagli, testi e interfaccia: originali. MediaPipe Tasks Vision (Google, Apache 2.0). FLUX.2 klein 4B (Black Forest
Labs, Apache 2.0). QR Code Generator (Kazuhiko Arase, MIT). Caratteri Kanit e Barlow (SIL OFL).
