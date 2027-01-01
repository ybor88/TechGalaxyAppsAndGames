# Ring Infinito

Gioco 3D di wrestling: crei un lottatore e affronti avversari generati senza fine. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/RingInfinito.apk`. Funziona senza internet.
- **Web app** in `../AIForge/pwa/RingInfinito` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `avversari.js` | la fabbrica degli avversari: da un numero nasce sempre lo stesso lottatore |
| `match.js`, `colpi.js` | regole dell'incontro e mosse, senza grafica |
| `scontro.js`, `palazzetto.js`, `luce.js`, `folla.js`, `effetti.js` | ring, luci, pubblico, regia |
| `aspetto.js`, `costumi.js`, `equip.js`, `mantello.js` | aspetto dei lottatori |
| `main.js`, `salva.js` | menu, creazione, carriera salvata sul dispositivo |

## Regole da rispettare

- Personaggi di fantasia: nessun riferimento a persone o marchi reali.
- Dopo aver cambiato mosse o avversari, rigiocare le regole con `node tools/prova.mjs`.
- L'avviso "non vanno provate a casa" e quello sulle luci intense restano nelle Opzioni.
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, `php tools/apk_sync.php RingInfinito` dalla cartella AIForge.

Corpi e animazioni: Quaternius (CC0). Motore: three.js (MIT). Carattere: Saira (OFL).
