# Decora la Torta Magica

Gioco per bambini dai 3 anni: si decora una torta toccando gli ingredienti. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/TortaMagica.apk`.
- **Web app** in `../AIForge/pwa/TortaMagica` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `app.js` | gioco, ordini, album |
| `suoni.js` | suoni generati dal codice |
| `img/` | torte e decorazioni |

## Regole da rispettare

- Nessuna pubblicità, acquisto, account o raccolta dati.
- Non si può perdere e non c'è tempo.
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, copiarlo in `release/`, poi `php tools/apk_sync.php TortaMagica` dalla cartella AIForge.
