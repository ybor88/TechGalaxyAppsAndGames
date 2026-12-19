# Scovalook – Il prezzo più basso della moda donna

© Roberto Di Flumeri

![Scovalook](logoScovalook.png)

Scovalook è una web app (PWA) e un'app Android per chi cerca moda e trucchi da donna al prezzo più basso. Scrivi un
prodotto ("gonna plissettata", "sneakers bianche", "rossetto rosso") o scegli una categoria e Scovalook mette in cima
l'offerta più economica, spedizione compresa, poi apre la stessa ricerca su tutti i negozi già ordinata dal prezzo più basso.

Online: https://www.aiforge-community.it/pwa/Scovalook/ · Scheda: https://www.aiforge-community.it/project/scovalook

## Funzionalità

- **Ricerca libera** e **12 categorie**: Maglie, T-shirt, Gonne, Vestiti, Jeans e pantaloni, Intimo e notte, Scarpe,
  Borse, Trucchi, Mare, Accessori, Sport, ognuna con le ricerche più popolari.
- **Prezzo più basso in evidenza** (prezzo + spedizione) dai risultati di **Google Shopping**, poi tutte le offerte in
  ordine di prezzo con il nome del negozio, filtro per prezzo massimo e per negozio.
- **Vedi tutto su Google Shopping**: la ricerca completa ordinata dal prezzo più basso. Nell'APK si apre in una schermata
  interna (Indietro o "← Scovalook" tornano ai risultati); i prodotti si aprono nel negozio o nella sua app.
- **Confronta su tutti i negozi**: Amazon, SHEIN, AliExpress, Temu, eBay, Zalando, ASOS, Vinted (usato).
- **Preferiti** con il prezzo visto e "Ricontrolla i prezzi"; **ricerche recenti**; scelta dei negozi; italiano e inglese.

## Da dove arrivano i prezzi (solo servizi gratuiti)

Google non permette ai programmi di leggere direttamente le sue pagine (captcha e divieto nei termini d'uso), quindi i
risultati di Google Shopping arrivano da servizi che li forniscono in JSON, usati **solo nei piani gratuiti**, senza carta di credito:

| Chiave | Servizio | Gratis |
|---|---|---|
| `serpapi_key` | https://serpapi.com (piano Free) | 250 ricerche al mese, per sempre |
| `serper_key` | https://serper.dev | 2.500 ricerche all'iscrizione |

Si usa prima SerpApi, poi Serper. Quando una quota finisce la fonte riposa un'ora e si passa all'altra; finite entrambe
l'app mostra "Vedi tutto su Google Shopping", che è gratis e senza limiti. Ogni ricerca resta in cache 2 ore.
Facoltative, anch'esse gratuite: eBay Browse API (`ebay_client_id`, `ebay_client_secret`) e AliExpress Affiliate API.

Le chiavi vanno in `AIForge/config/config.php` sotto `'scovalook' => [...]` oppure nel file `AIForge/config/scovalook.json`
(modello: `config/scovalook.example.json`; la cartella `config/` non è raggiungibile dal web e il file non va su GitHub).
Senza chiavi l'app funziona con Google Shopping e i link ai negozi.

## Privacy

Nessuna registrazione. Ricerche, preferiti e impostazioni restano nel `localStorage` del telefono.

## App Android (APK)

Guscio nativo (Kotlin, WebView) con dentro le pagine di `AIForge/pwa/Scovalook` (copiate a ogni build, task `syncWeb`),
servite da `https://appassets.androidplatform.net`. Le ricerche `/api/scovalook/...` vanno al sito online
`https://www.aiforge-community.it` (per un server locale: `SCOVALOOK_API=http://10.0.2.2:8099` in `local.properties`).
I link dei negozi si aprono nelle app del telefono; il tasto Indietro torna alla home.

La release è firmata con la chiave di AIForge (`../AIForgeApp/keystore.properties`) ed è in `release/Scovalook.apk`.

- `start.bat`: build + emulatore + avvio app (copia l'APK in `Scovalook.apk`).
- Release: `./gradlew assembleRelease`, poi copia `app/build/outputs/apk/release/app-release.apk` in
  `release/Scovalook.apk` e aggiorna la dimensione in `AIForge/downloads/apk/github.json`.

## Codice

- `app/` – progetto Android (`MainActivity.kt`)
- `../AIForge/pwa/Scovalook/` – la web app (index.html, core.js, app.js, app.css, manifest, service worker, icone)
- `../AIForge/src/Controllers/Api/ScovalookApi.php` – `GET /api/scovalook/search?q=&cat=`
- `../AIForge/database/migrations/2026-12-19_scovalook.sql` – scheda del progetto su AIForge con screenshot
