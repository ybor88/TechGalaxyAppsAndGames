# Scovalook – Il prezzo più basso della moda donna

© Roberto Di Flumeri

![Scovalook](logoScovalook.png)

Scovalook è una web app (PWA) e un'app Android per chi cerca moda e trucchi da donna al prezzo più basso. Funziona in
due passi: **1)** scrivi il prodotto nella barra di ricerca ("gonna plissettata", "sneakers bianche", "rossetto rosso");
**2)** tocca uno dei negozi e la ricerca si apre lì, già ordinata dal prezzo più basso.

Online: https://www.aiforge-community.it/pwa/Scovalook/ · Scheda: https://www.aiforge-community.it/project/scovalook

## Funzionalità

- **Passo 1 – barra di ricerca** e **12 categorie** (Maglie, T-shirt, Gonne, Vestiti, Jeans e pantaloni, Intimo e notte,
  Scarpe, Borse, Trucchi, Mare, Accessori, Sport), ognuna con le ricerche più popolari; la categoria aggiunge le parole
  giuste alla ricerca ("michael kors" in Borse → "michael kors borsa donna").
- **Passo 2 – negozi**: Google Shopping, Amazon, SHEIN, AliExpress, Temu, eBay, Zalando, ASOS, Vinted (usato). I pulsanti
  restano grigi finché non si scrive il prodotto; poi ognuno apre la ricerca già ordinata dal prezzo più basso. Nell'APK
  Google Shopping si apre in una schermata interna, gli altri negozi nelle loro app o nel browser.
- **Ricerche recenti**, scelta dei negozi da mostrare, italiano e inglese.

Nessun servizio a pagamento né chiavi API: l'app non usa più SerpApi/Serper e non chiama il server per cercare.

## Privacy

Nessuna registrazione. Ricerche recenti e impostazioni restano nel `localStorage` del telefono.

## App Android (APK)

Guscio nativo (Kotlin, WebView) con dentro le pagine di `AIForge/pwa/Scovalook` (copiate a ogni build, task `syncWeb`),
servite da `https://appassets.androidplatform.net`.
I link dei negozi si aprono nelle app del telefono; il tasto Indietro torna alla home.

La release è firmata con la chiave di AIForge (`../AIForgeApp/keystore.properties`) ed è in `release/Scovalook.apk`.

- `start.bat`: build + emulatore + avvio app (copia l'APK in `Scovalook.apk`).
- Release: `./gradlew assembleRelease`, poi copia `app/build/outputs/apk/release/app-release.apk` in
  `release/Scovalook.apk` e aggiorna la dimensione in `AIForge/downloads/apk/github.json`.

## Codice

- `app/` – progetto Android (`MainActivity.kt`)
- `../AIForge/pwa/Scovalook/` – la web app (index.html, core.js, app.js, app.css, manifest, service worker, icone)
- `../AIForge/database/migrations/2026-12-19_scovalook.sql` – scheda del progetto su AIForge con screenshot
- `../AIForge/database/migrations/2026-12-19_scovalook_due_passi.sql` – scheda aggiornata alla versione in due passi
