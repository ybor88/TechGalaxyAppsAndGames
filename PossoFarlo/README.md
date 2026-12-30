# Posso Farlo? – Chiedi prima, evita guai

© Roberto Di Flumeri

![Posso Farlo?](logoPossoFarlo.png)

Scrivi con parole tue che cosa vorresti fare: un semaforo dice se la legge italiana lo permette, con la spiegazione in parole
semplici, i rischi, i passi da fare e gli articoli in vigore con i passaggi evidenziati. Gratis, senza account. Web app PWA +
app Android. Non sostituisce un avvocato.

## Come nasce una risposta

`POST /api/possofarlo/chiedi` (`AIForge/src/Controllers/Api/PossoFarloApi.php`):

1. Gemini traduce la domanda in termini giuridici e indica gli articoli da leggere.
2. `App\Models\Leggi` aggiunge gli articoli trovati nell'archivio locale e legge da Normattiva il testo in vigore quel giorno.
3. Gemini risponde leggendo solo quei testi.
4. Ogni citazione viene cercata parola per parola nel testo ufficiale: i rischi senza citazione spariscono e, se non c'è nessuna
   prova, il semaforo resta spento. Le domande non vengono salvate.

## Aggiornamento delle leggi

- **Testi**: sempre riletti in diretta da Normattiva (copia di 7 giorni al massimo, scartata appena l'atto viene modificato); se non risponde si usa l'archivio, e l'app lo scrive.
- **Novità**: la sezione elenca gli atti modificati negli ultimi 60 giorni e segnala le risposte salvate da rivedere.
- **Archivio per la ricerca** (`AIForge/src/Data/leggi`): va rifatto ogni 2-3 mesi, dalla cartella AIForge, con
  `php -d memory_limit=3G tools/leggi_indice.php cartella_di_lavoro`. Poi copiare `src/Data/leggi` in AIForge_upload.
  Per aggiungere una legge basta una riga in `$ATTI` nello stesso file.

## Configurazione

`AIForge/config/config.php`, sezione `possofarlo` (vedi `config.example.php`): limiti giornalieri. La chiave Gemini è quella
già usata da CookForge e Parly.

## App Android (APK)

Guscio Kotlin + WebView con dentro le pagine di `AIForge/pwa/PossoFarlo` (task `syncWeb`). Firma di release: chiave di AIForge
(`../AIForgeApp/keystore.properties`).

- `start.bat`: build + emulatore + avvio app.
- Release: `./gradlew assembleRelease`, copia `app/build/outputs/apk/release/app-release.apk` in `release/PossoFarlo.apk`, poi
  `php tools/apk_sync.php PossoFarlo` dalla cartella AIForge.

## Crediti

Testi di legge: Normattiva, dati aperti CC BY 4.0. Caratteri Red Hat Display e Source Serif 4 (SIL OFL).
