# StackUp – Da zero a Full Stack Developer

© Roberto Di Flumeri

![StackUp](logoStackUp.png)

StackUp è un'app di formazione (web app PWA + app Android) che porta chi parte da zero fino al livello di
**Full Stack Developer Junior**: un percorso guidato e interattivo con esercizi veri, verifica automatica del codice e
un **Tutor AI** che aiuta senza dare la soluzione già pronta. Gratis, senza abbonamenti e senza account.

Online: https://www.aiforge-community.it/pwa/StackUp/ · Scheda: https://www.aiforge-community.it/project/stackup

## Funzionalità

- **Onboarding**: profilo locale (nome, email facoltativa), test iniziale di 12 domande (10 + 2 di logica) →
  livello di partenza (Zero Assoluto / Principiante / Intermedio), obiettivo, minuti al giorno →
  **piano personalizzato** con data di fine stimata.
- **6 livelli, 21 moduli, 61 lezioni** (`course/l0.txt` … `l5.txt`): Pensiero computazionale, Basi del codice (JS),
  Front-End (HTML, CSS, DOM, responsive, React, Tailwind), Back-End (Node, Express, REST, SQL, MongoDB, hash, JWT,
  sicurezza), Full Stack (fetch, Git/GitHub, env, deploy, mini app), Job Ready (README, CV, LinkedIn, candidatura,
  esercizi da colloquio, simulazione di colloquio con l'AI).
- **Ogni lezione**: spiegazione → esempio interattivo (RUN) → esercizio guidato con aiuti passo-passo → verifica
  automatica → quiz di 3 domande → riepilogo. La lezione successiva si sblocca solo dopo esercizio e quiz.
- **Tipi di esercizio**: JavaScript e Node.js (Web Worker con Express, bcryptjs, jsonwebtoken e MongoDB didattici,
  `request()` e `fetch` verso il proprio server), pagine HTML/CSS/JS/React/Tailwind (iframe isolato), SQL (SQLite con
  sql.js), ordinare i passi di un algoritmo, prevedere l'output di uno pseudocodice, terminale Git simulato, testi
  (README, CV, LinkedIn) controllati con regole.
- **Tutor AI** in ogni schermata (chat, "💡 Spiegami" sulla riga di codice, aiuto guidato dopo 3 tentativi, soluzione
  visibile dopo 3 tentativi falliti), **Ripassa con AI** (5 domande sui punti deboli), **simulazione di colloquio**.
- **Editor integrato**: evidenziazione per HTML, CSS, JavaScript, Python e SQL, suggerimenti automatici, tasti dei
  simboli, RUN e console, salvataggio automatico; editor libero (HTML, JS/Node, React, SQL, Python solo evidenziazione).
- **Dashboard**: percentuale del percorso, lezione consigliata con "Continua", prossimo obiettivo, argomenti da ripassare.
- **Mappa del percorso**, profilo con modifica del piano, backup esporta/importa.

Non inclusi su richiesta: progetti con valutazione/portfolio pubblico, XP, streak, badge, classifiche, certificati e
abbonamenti.

## Privacy

Nessuna registrazione: profilo, progressi, codice e chat restano nel `localStorage` del dispositivo (prefisso
`stackup_`). Le domande al Tutor passano dal server AIForge (`POST /api/stackup/ai`, `StackupApi.php`, piano gratuito
di Google Gemini con limiti giornalieri) solo per ottenere la risposta e non vengono salvate.

## App Android (APK)

Guscio nativo (Kotlin, WebView) con dentro le pagine di `AIForge/pwa/StackUp` (copiate a ogni build, task `syncWeb`),
servite da `https://appassets.androidplatform.net`: il corso funziona offline, internet serve solo al Tutor. Il server
risponde con CORS a quell'origine. Il backup si salva con la finestra "Salva" di Android.

La release è firmata con la chiave di AIForge (`../AIForgeApp/keystore.properties`) ed è in `release/StackUp.apk`.

- `start.bat`: build + emulatore + avvio app (copia l'APK in `StackUp.apk`).
- Release: `./gradlew assembleRelease`, poi copia `app/build/outputs/apk/release/app-release.apk` in
  `release/StackUp.apk` e aggiorna la dimensione in `AIForge/downloads/apk/github.json`.

## Codice

- `app/` – progetto Android (`MainActivity.kt`)
- `../AIForge/pwa/StackUp/` – la web app: `index.html`, `core.js` (dati, Tutor, editor, esecuzione del codice),
  `app.js` (corso e schermate), `app.css`, `course/` (le lezioni in testo), `lib/` (React, Babel, Tailwind, sql.js)
- `../AIForge/src/Controllers/Api/StackupApi.php` – Tutor AI lato server
- `../AIForge/database/migrations/2026-12-22_stackup.sql` – scheda del progetto su AIForge con screenshot

### Formato delle lezioni (`course/lN.txt`)

`#LEVEL n | titolo | descrizione | emoji`, `#MODULE titolo`, `=== id | titolo`, poi `topic:` / `libs:` / `action:` e le
sezioni `--- explain`, `--- example <lang>`, `--- ex <tipo> [lang]`, `--- steps`, `--- start`, `--- sol`, `--- tests`
(`messaggio :: espressione`), `--- fixed <lang>`, `--- setup`/`--- check` (SQL), `--- order`, `--- answer`, `--- cmds`
(`compito || regex || output`), `--- quiz` (`?` domanda, `+` giusta, `-` sbagliata, `!` spiegazione), `--- recap`.
Dopo ogni modifica al corso aumenta `VERSION` in `sw.js`.
