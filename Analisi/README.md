# ANALISÌ – Da zero ad Analisi 1 e 2

© Roberto Di Flumeri

![ANALISÌ](logoAnalisi.png)

ANALISÌ è un'app di formazione (web app PWA + app Android) per capire davvero Analisi 1 e Analisi 2:
**Capisci · Provi · Avanzi**. Gratis, senza abbonamenti e senza account.

Online: https://www.aiforge-community.it/pwa/Analisi/ · Scheda: https://www.aiforge-community.it/project/analisi

## Funzionalità

- **Onboarding**: nome, esame da preparare (Analisi 1, Analisi 2 o tutto), punto di partenza, minuti al giorno e data
  dell'esame facoltativa → piano con data di fine stimata e minuti al giorno necessari.
- **49 micro-lezioni in 14 moduli** (`course/r0.txt`, `a1.txt`, `a1b.txt`, `a2.txt`): Livello 0 Ripasso, Analisi 1
  (funzioni, limiti, continuità, derivate, studio di funzione, integrali, serie), Analisi 2 (funzioni di due variabili,
  derivate parziali, max/min e Lagrange, integrali doppi e tripli, curve e superfici).
- **Ogni lezione**: spiegazione con esempio svolto → grafico interattivo con cursori (2D, curve di livello, superfici 3D
  ruotabili) → "Perché serve?" → test di 5 esercizi → risultato.
- **Esercizi** (245): scelta multipla, vero/falso, numeri, espressioni e primitive con tastiera matematica e anteprima
  KaTeX. Ogni errore tipico ha il suo messaggio e il link alla parte della spiegazione da rivedere. Serve l'80% per
  sbloccare la lezione dopo; altrimenti mini-percorso di recupero (AI, con ripiego offline).
- **Tutor AI** in ogni pagina ("Chiedi al Tutor"), anche con la foto di un esercizio (fotocamera o galleria).
- **Simulazione d'esame** (60/90/120 min): 8 domande chiuse + 2 esercizi aperti con foto del foglio, corretti dall'AI,
  voto in trentesimi e storico.
- Dati solo sul dispositivo; backup esportabile/importabile dal profilo.

## Struttura

- Pagine web: `../AIForge/pwa/Analisi` (copiate nell'APK dal task Gradle `syncWeb`, servite da
  `https://appassets.androidplatform.net`).
- Tutor e correzioni: `POST https://www.aiforge-community.it/api/analisi/ai` (`AIForge/src/Controllers/Api/AnalisiApi.php`).
- Guscio Android: `app/src/main/java/com/analisi/app/MainActivity.kt` (WebView, back → `window.anBack`, backup con
  `AnalisiAndroid.saveBackup`, scelta foto fotocamera/galleria con FileProvider).

## Build

`start.bat` compila, avvia l'emulatore e installa la versione debug. La release firmata (`gradlew assembleRelease`) usa la
chiave di `../AIForgeApp/keystore.properties`; l'APK pubblicato è `release/Analisi.apk`.

Librerie: KaTeX 0.16.11 (licenza MIT).
