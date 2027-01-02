# Scasso – Demolisci tutte le macchine

Palla da demolizione contro auto vuote, 30 livelli. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/Scasso.apk`.
- **Web app** in `../AIForge/pwa/Scasso` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `auto.js` | carrozzerie che si deformano |
| `fisica.js` | palla, catena, urti |
| `mondo.js` | deposito |
| `app.js` | livelli, officina |

## Regole da rispettare

- Auto inventate, mai con persone dentro.
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, copiarlo in `release/`, poi `php tools/apk_sync.php Scasso` dalla cartella AIForge.
