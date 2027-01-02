# Ludoteche Vicine! – Trova dove giocare vicino a te

Posti per bambini in Italia, su mappa e in ordine di distanza. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/LudotecheVicine.apk`.
- **Web app** in `../AIForge/pwa/LudotecheVicine` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `dati/` | luoghi e comuni (OpenStreetMap, ODbL) |
| `orari.js` | lettura degli orari di apertura |
| `app.js` | ricerca, mappa, preferiti |

## Regole da rispettare

- Dati da rifare ogni 2-3 mesi: `python tools/aggiorna_dati.py`, poi ricompilare.
- La posizione resta sul dispositivo; attribuzione a OpenStreetMap sempre visibile.
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, copiarlo in `release/`, poi `php tools/apk_sync.php LudotecheVicine` dalla cartella AIForge.
