# L'altra Riva

Gioco 3D di avventura: una zattera, cinque traversate tra onde e tempeste, cinque isole da esplorare. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/AltraRiva.apk`. Funziona senza internet.
- **Web app** in `../AIForge/pwa/AltraRiva` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `dati.js` | testi e numeri di mari, isole, messaggi in bottiglia e difficoltà |
| `viaggio.js`, `mare.js` | le traversate: onde, vento, vela, squali, falle, imprevisti |
| `terra.js`, `isola.js`, `piante.js` | le isole: raccolta, fuoco, pesca, riparo, prova finale |
| `oggetti.js`, `figura.js`, `corpo.js`, `rig.js` | zattera, animali, oggetti e superstite |
| `main.js` | menu, rotta, pannello di gioco, salvataggi |

## Regole da rispettare

- Dieci tappe: pari = mare, dispari = isola. Dopo aver cambiato distanze, danni o terreno, rigiocarle tutte.
- Con `?debug` su localhost è disponibile `window.A` per le prove automatiche.
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, `php tools/apk_sync.php AltraRiva` dalla cartella AIForge.

Modelli e materiali: Poly Haven (CC0). Figura e animazioni: Quaternius (CC0). Motore: three.js (MIT). Caratteri e altri crediti: schermata Info del gioco.
