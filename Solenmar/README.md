# Solenmar – La balena tra le nuvole

© Roberto Di Flumeri

![Solenmar](logoSolenmar.png)

Avventura steampunk in pixel art. Tock, giovane cartografo, pilota l'aliante tra isole sospese, ne disegna le mappe
e recupera i sei frammenti del cuore di Solenmar, la balena d'ottone che porta sul dorso la città di Mar-Ossa.

## Come si gioca

- **Volo**: su/Spazio per cabrare, giù per picchiare. Le correnti calde sollevano, quelle fredde spingono giù.
  Gli anelli segnano la rotta; il vento e la tempesta cambiano il volo.
- **Isole**: piattaforme, planata, rampino, lanterna, chiave del vapore, leve, valvole, piastre, casse e sfiati.
- **Mappa viva**: completa tutte le pietre di rilievo e almeno il 75% dell'isola. La rotta diventa reale e la
  balena (dal Timone) può spostarsi lì e raggiungere isole più lontane.
- **Boss ambientali**: sei guardiani da battere con campane, luce, vapore, acqua, tubi e parafulmini.
- **Città**: ogni frammento riaccende un distretto (Officina, Mercato, Osservatorio, Serra, Archivio).
- **Scelte**: aiuta o ostacola l'Ordine del Vapore. Ci sono tre finali.
- **Extra**: 2 isole segrete visibili solo con la tempesta, mappe rare, pagine del diario, semi di nuvola,
  prove di volo a tempo.

## Struttura

| Percorso | Contenuto |
|---|---|
| `web/src/01_core.js` … `09_main.js` | Sorgenti del gioco: nucleo, grafica, volo, isole, città, livelli, storia, interfaccia, regia |
| `web/solenmar.js` | Gioco unito, generato da `node tools/build.js` |
| `web/data/courses.json` | Percorsi fissi delle prove a tempo, usati anche dal server di AIForge |
| `tools/levels.py` | Disegno dei livelli (genera `web/src/06_levels.js`) |
| `tools/levelcheck.js` | Verifica con la vera fisica che ogni oggetto e boss sia raggiungibile |
| `tools/parity_gen.js` | Casi di prova per il confronto tra il motore di volo JS e quello PHP |
| `app/` | App Android: una WebView a schermo intero che carica il gioco offline |

## Comandi

```
python tools/levels.py        # rigenera i livelli
node tools/levelcheck.js      # controlla che i livelli siano completabili
node tools/build.js           # unisce i sorgenti e copia il gioco in AIForge/assets/games/solenmar
start.bat                     # build debug, emulatore e avvio dell'app
```

L'APK firmato è in `release/Solenmar.apk`.

## Online su AIForge

Su `/play/solenmar` si gioca l'avventura intera nel browser. Le **prove di volo** inviano solo i comandi
dati all'aliante: il server (`AIForge/src/Games/Solenmar.php`) rigioca il volo passo per passo con lo stesso
motore e calcola il tempo vero, che finisce nella classifica condivisa.
