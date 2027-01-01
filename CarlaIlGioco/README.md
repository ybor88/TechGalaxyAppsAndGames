# Carla – Il gioco

Gestionale: si disegna un marchio, si creano prodotti e si aprono negozi. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/CarlaIlGioco.apk`.
- **Web app** in `../AIForge/pwa/CarlaIlGioco` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `dati.js` | prodotti, materiali, negozi, squadra, eventi, lettere |
| `economia.js` | il mercato, senza grafica |
| `disegni.js` | logo e prodotti in SVG |
| `app.js` | schermate |

## Regole da rispettare

- Marchi, negozi e persone sono inventati: nessun riferimento a persone o aziende vere.
- Dopo ogni modifica ai numeri: `node tools/prova.mjs` gioca alcune carriere da solo.
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, copiarlo in `release/`, poi `php tools/apk_sync.php CarlaIlGioco` dalla cartella AIForge.

Caratteri OFL: vedi `fonts/OFL.txt`.
