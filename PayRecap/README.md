# PayRecap

**Il tuo cedolino, in un colpo d'occhio.** App Android (APK).

© Roberto Di Flumeri

PayRecap trasforma la busta paga in un riepilogo semplice. Carichi il cedolino in **PDF** (anche protetto da password)
o in **foto** e l'app estrae lordo, netto, tasse, contratto, ferie, ROL e straordinari. Tutto avviene **sul telefono**:
l'app non chiede il permesso di accedere a Internet e il backup automatico di Android è disattivato.

## Avvio rapido (Windows)

Requisiti: Android Studio (SDK e JDK inclusi). Facoltativo: un emulatore (AVD) o un telefono collegato via USB.

```
start.bat                 unit test + build + emulatore + installa + avvia
start.bat --demo          come sopra, con due cedolini di esempio già caricati
start.bat --solo-apk      unit test + build, genera PayRecap.apk senza emulatore
start.bat --salta-test    salta gli unit test
start.bat NomeAVD         usa un emulatore specifico
```

L'APK pronto viene copiato in `PayRecap\PayRecap.apk`. Per il telefono: copialo sul dispositivo, aprilo e
consenti "installa app sconosciute".

## Funzioni

| Funzione | Dettaglio |
|---|---|
| Caricamento | PDF digitale (testo letto direttamente), PDF protetto da password, PDF scansionato o foto (OCR offline). Anche "Apri con" / "Condividi" da altre app |
| Revisione | Dopo la lettura mostra i campi riconosciuti (es. 11 su 11) e quelli mancanti; ogni valore si può correggere prima di salvare. Si può vedere il testo letto |
| Riepilogo economico | Lordo e netto effettivi, IRPEF, addizionali regionale e comunale, contributi, totale e incidenza sul lordo |
| Stima IRPEF | Scaglioni 2026 e detrazione lavoro dipendente su base annua. È sempre etichettata **STIMA**: dipende da contratto, imponibile progressivo, detrazioni e conguagli; fa fede il cedolino |
| Contratto | Tipo (indeterminato, determinato, apprendistato, part-time...), CCNL, livello, scadenza con giorni mancanti |
| Ferie e ROL | Maturati, goduti e residui, in giorni o ore |
| Straordinario | Non è un residuo: ore effettuate, pagate, accantonate e banca ore residua, quando presenti |
| Confronto | Ogni voce rispetto al mese precedente (le tredicesime si confrontano tra loro) |
| Avvisi | Variazioni di netto, lordo e tasse oltre soglia; netto maggiore del lordo; voci non riepilogate; ferie in negativo o accumulate; conti ferie/ROL che non tornano; straordinario non riconosciuto; contratto in scadenza o scaduto; cambi di livello, CCNL o contratto; IRPEF lontana dalla stima |
| Storico | Grafico lordo/netto degli ultimi 12 mesi, totali dell'anno, elenco cedolini con variazione del netto e numero di avvisi |
| Impostazioni | Soglia degli avvisi (3–30%), preavviso scadenza (15–180 giorni), cedolini di esempio, eliminazione dei dati |

## Come legge il cedolino

1. **PDF**: PdfBox estrae ogni parola con la sua posizione (anche con password). Se il PDF è una scansione, o il testo
   riconosce poche voci, le pagine vengono disegnate e lette con l'OCR; si tiene la lettura migliore.
2. **Foto**: OCR con PP-OCR su ONNX Runtime (modelli inclusi nell'APK, funziona offline). Le foto storte o girate vengono raddrizzate,
   quelle piccole ingrandite, quelle sbiadite rilette con più contrasto.
   La lettura mostra la percentuale, si può annullare, non aggiunge passaggi dopo 20 secondi e si ferma da sola a 90 (1.4.0).
   Nelle immagini piccole del modulo vidimato più diffuso (`ModuloNoto.kt`) rilegge da vicino ogni casella e tiene i valori che fanno tornare i conti (1.5.0). Dalla 1.6.0 ferie e permessi si confermano con il residuo stampato, la ricerca delle scritte usa metà memoria e, se il lettore si interrompe, riprova prima di fermarsi.
3. **Riconoscimento**: `dominio/LettoreGriglia.kt` legge i moduli a caselle (etichetta sopra, valore sotto), le tabelle
   ferie/permessi anche girate, i progressivi dell'anno (che ignora), e controlla che competenze − trattenute = netto.
   `dominio/ParserCedolino.kt` completa con le etichette riga per riga. Quello che manca si inserisce a mano.

## Test

- **70 unit test** (`app/src/test`): parser (numeri, periodo, tredicesima, etichette, tabelle ferie/ROL, straordinario,
  contratto, azienda), analisi (confronti, ogni tipo di avviso, soglie, stima IRPEF, scaglioni e detrazioni),
  ricomposizione delle righe OCR.
- **Prova sul dispositivo**: in `test_cedolini/` ci sono tre cedolini fittizi per provare la lettura reale:
  PDF digitale, PDF protetto (password `RSSMRA80A01H501U`) e foto JPG per l'OCR. `genera_cedolini.py` li rigenera
  (richiede `reportlab` e `pymupdf`). Per provarli: `adb push test_cedolini\<file> /sdcard/Download/`, poi
  "Carica il cedolino" nell'app.

## Struttura

```
app/src/main/java/com/payrecap/app/
├── MainActivity.kt          apertura app e file ricevuti da altre app
├── dominio/                 logica pura, testata con JUnit
│   ├── Cedolino.kt          modello (entità Room)
│   ├── ParserCedolino.kt    riconoscimento delle voci dal testo
│   ├── Analisi.kt           confronti, avvisi, stima IRPEF
│   ├── LettoreGriglia.kt    lettura per posizione: caselle, tabelle, conti
│   └── Esempi.kt            cedolini di esempio (dati fittizi)
├── dati/                    Room, preferenze, estrazione testo (PdfBox + PP-OCR)
└── ui/                      Jetpack Compose: Riepilogo, Storico, Impostazioni, Revisione
```

Tecnologie: Kotlin, Jetpack Compose, Material 3, Room, PdfBox-Android, ONNX Runtime + PP-OCR (Apache 2.0). minSdk 26.
