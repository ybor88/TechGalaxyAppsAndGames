# Vesti la Principessa Unicorno

Gioco per bambini dai 3 anni: si veste la principessa. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/PrincipessaUnicorno.apk`.
- **Web app** in `../AIForge/pwa/PrincipessaUnicorno` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `abiti.js` | elenco dei capi |
| `app.js` | gioco, richieste, album |
| `img/` | capi e capelli, uno per file |

## Regole da rispettare

- Nessuna pubblicità, acquisto, account o raccolta dati.
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, copiarlo in `release/`, poi `php tools/apk_sync.php PrincipessaUnicorno` dalla cartella AIForge.
