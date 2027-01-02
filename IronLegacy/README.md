# Iron Legacy – Bodybuilder Simulator

Simulatore di bodybuilding: 14 esercizi, 5 gare. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/IronLegacy.apk`.
- **Web app** in `../AIForge/pwa/IronLegacy` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `atleta.js` | corpo, muscoli per gruppo, abiti |
| `mosse.js` | esercizi e pose |
| `rig.js` | scheletro con cinematica inversa |
| `scena.js` | palestra, palco, attrezzi |
| `app.js` | carriera e schermate |

## Regole da rispettare

- Atleti adulti e sempre vestiti da gara o da palestra; niente diete né sostanze.
- Resta l'avviso sull'istruttore.
- Corpi di partenza Quaternius, licenza CC0 (`modelli/`).
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, copiarlo in `release/`, poi `php tools/apk_sync.php IronLegacy` dalla cartella AIForge.
