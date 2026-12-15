# ScamRadar – Controlla prima di cliccare

© Roberto Di Flumeri

![ScamRadar](logoScamRadar.png)

ScamRadar ti dice in pochi secondi se un messaggio che hai ricevuto è una truffa. Funziona con SMS, email,
messaggi WhatsApp o Telegram, link e screenshot. Pensa al falso pacco in giacenza, alla finta banca o a Poste,
al "mamma ho cambiato numero", ai finti investimenti e alle offerte di lavoro troppo belle per essere vere.
ScamRadar li analizza e ti spiega con parole semplici se puoi fidarti.

È pensato per tutti, soprattutto per chi ha genitori e nonni che spesso non sanno a chi chiedere.

## Funzionalità

- **Analisi immediata**: incolli il testo o il link, oppure scegli uno screenshot, e premi "Analizza".
- **Condivisione diretta**: da WhatsApp, Telegram, SMS o email usi "Condividi → ScamRadar", senza copiare
  nulla. Funziona anche selezionando un testo e scegliendo "ScamRadar" nel menu, o condividendo uno screenshot.
- **Verdetto a semaforo**: 🟢 Sicuro, 🟡 Attenzione, 🔴 Truffa probabile.
- **Spiegazione chiara**: ogni motivo del verdetto è scritto in parole semplici, per esempio "Finge di essere
  Poste Italiane" o "Sito creato da pochi giorni".
- **Controllo dei link**: siti che imitano aziende note (anche con una lettera diversa o con lettere di altri
  alfabeti), link accorciati, piattaforme gratuite, estensioni a rischio; online l'età del sito, la presenza
  nelle liste dei siti pericolosi e la destinazione dei link accorciati.
- **Lettura degli screenshot**: OCR sul telefono (ML Kit con modello incluso, funziona anche senza Google Play
  Services).
- **Cosa fare adesso**: come bloccare il mittente e cosa fare se hai già cliccato, dato codici o mandato soldi.
- **A chi segnalarlo (pop-up)**: con il verdetto giallo o rosso si apre un pop-up con a chi si può segnalare il
  messaggio (Polizia Postale – commissariatodips.it, l'azienda imitata, la piattaforma da cui è arrivato).
  ScamRadar **non segnala mai niente da solo**: decide l'utente, con il suo buon senso. Il pop-up si riapre con
  il pulsante "A chi segnalarlo".
- **Condividi il risultato**: per mandarlo a un figlio o a un genitore.

## Come decide

Il motore è in `app/src/main/java/com/scamradar/app/engine/`:

| File | Cosa fa |
|---|---|
| `TextRules.kt` | Frasi tipiche delle truffe italiane: pacco, banca/Poste, finto parente, investimenti, lavoro, premi, enti e multe, bollette, account, annunci (Subito, Vinted), finta assistenza, app di controllo remoto, "conto di sicurezza", richieste di codici, carte regalo e cripto, fretta, minacce |
| `Brands.kt` | Aziende ed enti più imitati con i loro domini ufficiali |
| `Links.kt`, `LinkRules.kt` | Estrazione dei link (anche senza http) e controlli fatti sul telefono |
| `Analyzer.kt` | Punteggio e semaforo: rosso con un segnale decisivo o punteggio ≥ 6, giallo da 2, altrimenti verde |
| `Advice.kt` | Consigli pratici per tipo di truffa e testo da condividere |

I controlli online sono in `data/OnlineChecker.kt`. Il **sito sospetto non viene mai aperto** e il **testo del
messaggio non lascia mai il telefono**:

- liste di siti di phishing scaricate intere ogni 6 ore e consultate sul telefono:
  [Phishing Army](https://phishing.army) e [OpenPhish](https://openphish.com) (feed gratuito);
- età del dominio dai registri: RDAP (`rdap.org`), e `whois.nic.it` per i domini .it, che non hanno RDAP;
- link accorciati (bit.ly e simili): si chiede solo al servizio di accorciamento dove porta il link.

I controlli online si possono disattivare dalla schermata principale.

## Build

- Debug: `start.bat` (compila, installa sull'emulatore e copia `ScamRadar.apk` nella cartella del progetto),
  oppure `gradlew assembleDebug`.
- Release: `gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk`, da copiare in
  `release/ScamRadar.apk`.
  - Codice ridotto con R8.
  - Solo librerie native arm64-v8a e armeabi-v7a, circa 21 MB. Con `-PwithX86` si aggiunge x86_64 per provare
    la release sull'emulatore.
  - Firma: `keystore.properties` del progetto o, se manca, quello di `AIForgeApp` (stessa chiave delle altre
    app). Senza nessuno dei due si usa la chiave debug.
- Test: `gradlew testDebugUnitTest`. 21 truffe realistiche devono essere rosse (al massimo 2 gialle senza
  controlli online) e 8 messaggi normali devono restare verdi.

## Limiti

ScamRadar aiuta a decidere ma non può riconoscere ogni truffa: i truffatori cambiano spesso i messaggi. Le
regole vanno aggiornate quando compaiono nuove campagne.
