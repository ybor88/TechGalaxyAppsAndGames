# LifeHub AI

**La tua vita, organizzata in un unico posto.** App Android (APK).

© Roberto Di Flumeri

LifeHub AI mette insieme agenda, attività, finanze personali, documenti con scadenza, salute e obiettivi, con un
assistente a cui scrivere in italiano ("Riunione domani alle 10", "Ho speso 35 euro al supermercato", "Quali documenti
scadono?"). Tutto resta **sul telefono**: niente account, niente cloud. L'app non ha il permesso di accedere a
Internet e il backup automatico di Android è disattivato.

> **Nota onesta sull'"IA"**: l'assistente non è un modello linguistico in cloud. È un motore di comprensione
> dell'italiano che gira sul dispositivo: riconosce date, orari, importi e intenzioni con regole scritte e testate, e
> calcola i consigli dai tuoi dati (abbonamenti, budget, scadenze, abitudini). Per questo funziona offline, risponde
> subito e non vede nessuno dei tuoi dati.

## Avvio rapido (Windows)

Requisiti: Android Studio (SDK e JDK inclusi). Facoltativo: un emulatore (AVD) o un telefono collegato via USB.

```
start.bat                 unit test + build + emulatore + installa + avvia
start.bat --solo-apk      unit test + build, genera LifeHubAI.apk senza emulatore
start.bat --salta-test    salta gli unit test
start.bat NomeAVD         usa un emulatore specifico
```

L'APK pronto viene copiato in `LifeHubIA\LifeHubAI.apk`. Per il telefono: copialo sul dispositivo, aprilo e consenti
"installa app sconosciute". Al primo avvio puoi caricare dei **dati di esempio** (fittizi) per provare subito l'app;
si cancellano dal Profilo.

## Funzioni

| Sezione | Cosa fa |
|---|---|
| Home | Saluto, impegni di oggi con barra colorata per categoria e spunta, sei spazi (Attività, Calendario, Finanze, Documenti, Salute, Obiettivi) con contatori, suggerimento del giorno |
| Agenda intelligente | Calendario mensile con puntini per categoria, impegni del giorno e dei 7 giorni successivi, ricorrenze (giornaliera, settimanale, mensile, annuale), durata, luogo, promemoria da 0 minuti a 1 giorno prima |
| Task e progetti | Attività con progetto, priorità e scadenza; filtri Da fare / Completate / per progetto; ritardi evidenziati |
| Finanze personali | Entrate e uscite per mese, saldo e quota risparmiata, proiezione delle uscite a fine mese, budget per categoria con barra, grafico a ciambella per categoria, spese ricorrenti; la categoria si indovina dalla descrizione |
| Documenti e scadenze | CIE, SPID, patente, passaporto, tessera sanitaria, bollette, assicurazioni, revisione, bollo, contratti: stato (scaduto / in scadenza / valido) con preavviso personalizzabile |
| Salute e benessere | Abitudini quotidiane (acqua, passi, sonno, meditazione, lettura...) con anello di avanzamento e serie di giorni; allenamenti con minuti, calorie stimate e grafico settimanale |
| Obiettivi | Traguardi misurabili (es. 3.000 € di fondo emergenza, 100 km di corsa) con percentuale e scadenza |
| Assistente IA | Chat in italiano: crea impegni, attività ("ricordami di...") e spese/entrate; risponde su agenda di oggi/domani/settimana, spese del mese o per categoria, saldo, cose da fare, scadenze, salute, obiettivi e consigli |
| Report | Saldo, attività completate, abitudini e allenamento della settimana; entrate/uscite degli ultimi 6 mesi; spese del mese per categoria; elenco dei consigli |
| Notifiche | Promemoria di ogni impegno (anche ricorrente) e riepilogo del mattino all'ora scelta con impegni, attività e documenti in scadenza; ripianificati dopo il riavvio del telefono |

## I consigli

Calcolati dai dati, in ordine di urgenza: documenti scaduti o in scadenza, attività in ritardo, budget superati o quasi
esauriti, proiezione delle uscite sopra le entrate, risparmio possibile sugli abbonamenti non essenziali (stima
prudente: 40% della spesa ricorrente, arrotondata a 5 €), giornate piene, movimento sotto i 150 minuti settimanali
consigliati dall'OMS, obiettivi vicini alla scadenza.

## Test

- **44 unit test** (`app/src/test`): comprensione dell'italiano (orari, "e mezza", "del pomeriggio", "tra 3 giorni",
  giorni della settimana, date, importi), intenzioni e risposte dell'assistente, ricorrenze, scadenze, serie delle
  abitudini, report, consigli e stima del risparmio, orari dei promemoria e riepilogo del mattino, dati di esempio.
- **Prova sull'emulatore**: primo avvio, tutte le schermate, chat con l'assistente (impegno e spesa creati davvero),
  creazione/modifica/eliminazione dai moduli, notifica di promemoria ricevuta all'orario previsto, cancellazione dei
  dati. Le schermate sono in `screenshots/`.

## Struttura

```
app/src/main/java/com/lifehub/ai/
├── MainActivity.kt, LifeHubApp.kt
├── dominio/                 logica pura, testata con JUnit
│   ├── Modelli.kt           entità Room (impegni, attività, movimenti, documenti, abitudini, obiettivi...)
│   ├── LinguaggioIt.kt      date, orari, importi e categorie dal testo italiano
│   ├── Assistente.kt        intenzioni e risposte della chat
│   ├── Analisi.kt           ricorrenze, scadenze, abitudini, report
│   ├── Suggerimenti.kt      consigli e suggerimento del giorno
│   ├── Avvisi.kt            orari dei promemoria e riepilogo del mattino
│   ├── Formati.kt           euro, date e orari in italiano
│   └── Esempi.kt            dati di esempio (fittizi)
├── dati/                    Room, preferenze, repository, AlarmManager e notifiche
└── ui/                      Jetpack Compose: Home, Agenda, Attività, Finanze, Documenti, Salute, Obiettivi,
                             Assistente, Report, Profilo; grafici disegnati con Canvas
```

Tecnologie: Kotlin, Jetpack Compose, Material 3, Room, AlarmManager. minSdk 26 (Android 8).
