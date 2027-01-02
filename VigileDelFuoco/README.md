# Vigile del Fuoco – Devi spegnere gli incendi!

Interventi in prima persona, 24 missioni. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/VigileDelFuoco.apk`.
- **Web app** in `../AIForge/pwa/VigileDelFuoco` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `mappa.js` | edifici e boschi generati da un seme |
| `missioni.js` | le missioni |
| `fuoco.js` | fiamme, fumo, acqua |
| `app.js` | propagazione, salvataggi, schermate |

## Regole da rispettare

- Nessuna scena cruenta; resta l'avviso sul 112 e 115.
- Dopo modifiche a `mappa.js` o ai numeri rigiocare tutte le missioni: cambiando i semi cambiano le case.
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, copiarlo in `release/`, poi `php tools/apk_sync.php VigileDelFuoco` dalla cartella AIForge.
