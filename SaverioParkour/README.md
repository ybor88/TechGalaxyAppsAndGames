# Saverio Parkour

Parkour per bambini di circa tre anni: un tocco, un'acrobazia, non si perde mai. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/SaverioParkour.apk`.
- **Web app** in `../AIForge/pwa/SaverioParkour` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `bimbo.js` | personaggio 3D (copia identica in LelioKarate) |
| `acrobazie.js` | le acrobazie |
| `mondo.js` | i sei luoghi e gli ostacoli |
| `suoni.js` | suoni, musica e voce (copia identica in LelioKarate) |
| `app.js` | gioco, album, schermate |

## Regole da rispettare

- Nessuna pubblicità, acquisto, account o raccolta di dati. La scheda sul portale non mostra annunci (età sotto i 6 anni).
- Un solo gesto, niente testi indispensabili, nessun modo di perdere.
- Su Android la voce passa dal ponte `Voce` in `MainActivity.kt`: senza sintesi italiana il gioco resta muto ma funziona.
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, copiarlo in `release/`, poi `php tools/apk_sync.php SaverioParkour` dalla cartella AIForge.

Three.js (MIT). Carattere: Baloo 2 (OFL).
