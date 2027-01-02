# Milo e le Mille Avventure

Platform 3D per tutta la famiglia: la volpe Milo ricompone la Grande Mappa attraverso sette mondi (28 capitoli) e mille avventure generate. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/MiloMilleAvventure.apk`.
- **Web app** in `../AIForge/pwa/MiloMilleAvventure` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `livelli.js` | i sette mondi e il generatore dei livelli, da un seme fisso |
| `fisica.js` | movimento, collisioni, nemici e meccanismi, 60 passi al secondo, senza grafica |
| `scena.js` | terreno, cieli, acqua, vegetazione, effetti |
| `milo.js` | Milo: pelo, sciarpa, pose e animazioni |
| `main.js` | comandi, telecamera, schermate, salvataggi |
| `figure/milo.bin` | il modello di Milo, creato da `tools/scolpisci.mjs` |
| `tools/prova.mjs` | un robot che gioca tutti i livelli e controlla che si possano finire |
| `tools/logo.py` | ritaglia il logo dalla copertina |

## Regole da rispettare

- Dopo ogni modifica a `livelli.js` o `fisica.js`: `node tools/prova.mjs` (circa un minuto e mezzo) deve dare **0 non finiti**. Con `node tools/prova.mjs 0.2 a37` si provano singoli livelli.
- Cambiare i semi cambia i livelli: chi ha già giocato ritroverebbe avventure diverse.
- Niente scene violente: i ricci si spaventano e scappano, Milo cade e riparte dall'ultima pietra.
- I progressi restano sul dispositivo (`milo-avventure-1`).
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, copiarlo in `release/`, poi `php tools/apk_sync.php MiloMilleAvventure` dalla cartella AIForge.
