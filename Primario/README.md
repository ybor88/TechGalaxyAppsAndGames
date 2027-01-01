# Primario

Simulazione di carriera in ospedale, da tirocinante a direttore sanitario. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/Primario.apk`. Funziona senza internet.
- **Web app** in `../AIForge/pwa/Primario` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `dati.js` | gradi, ospedali, casi, triage, colloqui, infermeria, interventi, esami, decisioni |
| `scena.js`, `persone.js` | ambienti e persone in 3D |
| `chirurgia.js` | i gesti della sala operatoria |
| `mappa.js` | planisfero degli ospedali |
| `main.js`, `audio.js` | agenda, carriera, salvataggi, suoni |

## Regole da rispettare

- Ospedali e pazienti inventati; i contenuti clinici sono semplificati e vanno verificati prima di cambiarli.
- Niente immagini crude in sala operatoria. L'avviso "è un gioco, non dà indicazioni per curarsi" resta nelle Opzioni.
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, `php tools/apk_sync.php Primario` dalla cartella AIForge.

Corpi e animazioni: Quaternius (CC0). Motore: three.js (MIT). Coste: Natural Earth (pubblico dominio). Carattere: Red Hat Display (OFL).
