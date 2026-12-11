# Parly — Speak English. Every day.

App Android (Kotlin + Jetpack Compose) per parlare inglese a voce con un robot, 10 minuti al giorno.

© Roberto Di Flumeri

## Come funziona

- **Parli a voce**: premi il microfono e parli in inglese. Il riconoscimento vocale di Android trascrive la tua voce.
- **Il robot risponde a voce**: Claude (Anthropic) genera la risposta in streaming e la sintesi vocale inizia a leggere
  appena la prima frase è pronta, così sembra una telefonata vera. Con **Mani libere** il microfono si riapre da solo
  quando il robot ha finito di parlare. Puoi interromperlo toccando il microfono.
- **Scenari pratici**: colloquio di lavoro, meeting, call con un cliente, aeroporto, ristorante, chiacchiere libere.
  Il robot interpreta il ruolo e apre lui la conversazione.
- **Correzione gentile**: durante la chiamata il robot non ti corregge mai. A fine sessione vedi i tuoi errori con la
  frase corretta (che puoi ascoltare), la spiegazione in italiano e un commento di incoraggiamento.
- **Livelli A2, B1, B2, C1**: cambiano vocabolario, lunghezza delle frasi e velocità della voce.
- **Non ho capito** (🐢): la prima volta ripete l'ultima frase più piano, la seconda chiede al robot di riformularla
  con parole più semplici. Anche se dici "Sorry?", "Can you repeat?" o "non ho capito" la voce rallenta da sola.
- **Abitudine quotidiana**: obiettivo di minuti al giorno (5, 10, 15 o 20), anello di avanzamento, serie di giorni
  consecutivi, record, grafico degli ultimi 7 giorni e promemoria serale (solo se non hai ancora fatto i tuoi minuti).
- **Parole da ripassare**: le espressioni utili di ogni conversazione finiscono in schede con ripetizione dilazionata
  (1, 2, 4, 7, 15, 30 giorni; se sbagli si ricomincia).
- **Tastiera di riserva**: se il telefono non ha il riconoscimento vocale o neghi il microfono, puoi scrivere.

## Intelligenza artificiale

- Modello: `claude-opus-5-5`, tramite l'SDK ufficiale `com.anthropic:anthropic-java`.
- Conversazione in streaming con `effort: low` (risposte brevi e rapide); correzione di fine sessione con
  `effort: medium`, in formato JSON.
- I fallback lato server (`fallbacks: "default"`) sono attivi: se una richiesta viene rifiutata dai filtri di
  sicurezza, il server riprova con un modello di riserva. Se il rifiuto resta, il robot cambia argomento.
- **Gratis, senza chiave**: di default l'app chiama `https://www.aiforge-community.it/api/parly/chat`. Il server AIForge
  tiene la chiave Anthropic e usa `claude-haiku-5-5` (conversazione senza ragionamento, effort `low`; correzione con
  effort `medium`). Limiti giornalieri per telefono (codice anonimo casuale), per IP e totali, configurabili in
  `config.php` → `parly`. Finite le risposte gratuite del giorno, l'app passa ai dialoghi preparati.
- **Chiave API personale (facoltativa)**: chi la inserisce in Profilo (console.anthropic.com → API Keys) usa Parly senza
  limiti con `claude-opus-5-5`, direttamente dal telefono. Resta salvata solo nelle preferenze private dell'app; il backup
  Android è disattivato. Ogni conversazione consuma token sul suo account Anthropic.
- **Dialoghi preparati (offline)**: battute pronte per ogni scenario e un correttore che riconosce gli errori più tipici di
  chi parla italiano ("I have 30 years", "I am agree", "depend from", "since three years", "explain me", "informations"...).

## Avvio rapido (Windows)

Requisiti: Android Studio (SDK e JDK inclusi). Facoltativo: un emulatore (AVD) o un telefono collegato via USB.

```
start.bat                 unit test + build + emulatore + installa + avvia
start.bat --solo-apk      unit test + build, genera Parly.apk senza emulatore
start.bat --salta-test    salta gli unit test
start.bat NomeAVD         usa un emulatore specifico
```

L'APK pronto viene copiato in `Parly\Parly.apk`: copialo sul telefono, aprilo e consenti "installa app sconosciute".
È firmato con la chiave di debug, quindi va bene per provarla e distribuirla a mano, non per il Play Store.

Nota sull'emulatore: di solito non ha il riconoscimento vocale Google (l'app passa alla tastiera) e la sua rete può
essere lenta. Su un telefono vero la conversazione a voce è più rapida.

## Test

- **21 unit test** (`app/src/test`): divisione delle frasi durante lo streaming (numeri e abbreviazioni come "Mr."),
  riconoscimento di "non ho capito", pulizia del testo per la voce, lettura del JSON di correzione, correttore della
  modalità demo, serie di giorni e record, ripasso delle parole, prompt e scenari.
- **Prova sull'emulatore** (schermate in `screenshots/`): primo avvio, livello, modalità demo, chiamata con risposte
  e voce, "Non ho capito", riepilogo con correzioni, ripasso parole, profilo, e una chiamata vera verso Claude con una
  chiave non valida, per verificare che SDK e rete funzionino su Android e che l'errore arrivi in italiano.

## Struttura

```
app/src/main/java/com/parly/app/
├── MainActivity.kt
├── dominio/            logica pura, testata con JUnit
│   ├── Livelli.kt      livelli A2–C1 e i 6 scenari
│   ├── Prompt.kt       istruzioni per il modello (conversazione e correzione)
│   ├── Parlato.kt      frasi in streaming, "non ho capito", testo per la voce
│   ├── Correzioni.kt   revisione di fine sessione e correttore demo
│   └── Abitudine.kt    minuti, serie, record, ripasso a scatole
├── dati/
│   ├── MotoreIA.kt     Claude (streaming) e motore demo
│   ├── Voce.kt         sintesi vocale e riconoscimento vocale
│   ├── Archivio.kt     impostazioni, minuti, parole, sessioni (sul telefono)
│   └── Promemoria.kt   notifica giornaliera
└── ui/                 Compose: Benvenuto, Home, Chiamata, Riepilogo, Parole, Profilo
```

Il logo e le icone sono in `assets/` (`logo.png`, `icon-512.png`).
