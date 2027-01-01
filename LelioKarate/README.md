# Lelio Karate

Karate per bambini di circa cinque anni: cinque allenamenti, esami e sei cinture. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/LelioKarate.apk`.
- **Web app** in `../AIForge/pwa/LelioKarate` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `mosse.js` | pose e colpi |
| `dojo.js` | la palestra e le tavolette |
| `bimbo.js`, `suoni.js` | personaggi e audio (copie identiche in SaverioParkour) |
| `app.js` | i cinque giochi, gli esami, la cerimonia |

## Regole da rispettare

- Nessuna pubblicità, acquisto, account o raccolta di dati. La scheda sul portale non mostra annunci (età sotto i 6 anni).
- Non si combatte contro persone: solo tavolette e palline.
- `#prova` nell'indirizzo espone `__l` per le prove automatiche.
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, copiarlo in `release/`, poi `php tools/apk_sync.php LelioKarate` dalla cartella AIForge.

Three.js (MIT). Carattere: Baloo 2 (OFL).
