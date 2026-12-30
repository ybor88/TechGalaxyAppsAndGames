# Fuori dal Sentiero

Gioco 3D di ingegno e orientamento: deserto, alta montagna, giungla e savana, 12 spedizioni e 72 prove. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/FuoriDalSentiero.apk`. Funziona senza internet.
- **Web app** in `../AIForge/pwa/FuoriDalSentiero` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `spedizioni.js` | testi e dati delle 12 spedizioni, manuale compreso |
| `sfide.js` | i 17 tipi di enigma da tavolo |
| `gioco.js` | percorso, movimento, bussola, bisogni del corpo, prove sul campo (riparo, rotta, legna) |
| `mondo.js`, `luoghi.js`, `materiali.js` | terreno generato, piante, cielo, luce, meteo |
| `eroe.js`, `corpo.js`, `oggetti.js` | esploratore, abiti, zaino e oggetti di scena |

Grafica su tre livelli (Leggera, Alta, Massima); con «Auto» il gioco si adatta al dispositivo.

## Regole da rispettare

- Ogni percorso è verificato in linea retta (pendenza e acqua): dopo aver cambiato `altezza()` o i `seme`, rifare un giro completo delle 12 spedizioni.
- I consigli di sopravvivenza devono restare corretti e prudenti: il gioco non sostituisce un corso.
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, `php tools/apk_sync.php FuoriDalSentiero` dalla cartella AIForge.

Modelli, cieli e materiali: Poly Haven (CC0). Figura e animazioni: Quaternius (CC0). Motore: three.js (MIT). Caratteri: Barlow (OFL).
