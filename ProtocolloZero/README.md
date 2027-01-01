# Protocollo Zero

Gioco di chimica e biologia: indagini, laboratorio e Settore 7 in 3D. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/ProtocolloZero.apk`. Funziona senza internet.
- **Web app** in `../AIForge/pwa/ProtocolloZero` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `dati.js` | le dieci missioni, i focolai generati, terapie e misure di prevenzione |
| `prove.js` | microscopio, sequenza, molecola, soluzione, dose, piano di risposta |
| `settore.js`, `tuta.js` | Settore 7 generato, aria, tuta, neutralizzante |
| `laboratorio.js`, `mappa.js` | laboratorio 3D e planisfero del contagio |
| `main.js`, `audio.js` | menu, salvataggi, suoni |

## Regole da rispettare

- Patogeni inventati, principi scientifici veri: solo riconoscimento, cura e prevenzione, mai procedure di laboratorio reali.
- Dopo aver cambiato `pianta()` in `settore.js`, verificare che ogni livello sia percorribile.
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, `php tools/apk_sync.php ProtocolloZero` dalla cartella AIForge.

Corpi e animazioni: Quaternius (CC0). Motore: three.js (MIT). Coste: Natural Earth (pubblico dominio). Caratteri: Saira e JetBrains Mono (OFL).
