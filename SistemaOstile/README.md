# Sistema Ostile

Gioco 3D d'azione: un astronauta visita gli otto pianeti del sistema solare e li libera dallo Sciame. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/SistemaOstile.apk`. Funziona senza internet.
- **Web app** in `../AIForge/pwa/SistemaOstile` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `dati.js` | gli otto pianeti (gravità, cielo, pericolo, nemici, schede), i voli e i potenziamenti |
| `volo.js`, `spazio.js` | le rotte: asteroidi, Sciame, pianeti, Sole e nebulose |
| `superficie.js`, `suolo.js` | esplorazione, ripetitori, pericoli, nemici e boss; terreno generato |
| `modelli.js`, `figura.js`, `corpo.js`, `rig.js` | astronauta, navicella, creature, effetti |
| `main.js` | menu, mappa, pannello di gioco, salvataggi |

## Regole da rispettare

- Quindici tappe: 0 = Terra, dispari = volo, pari = pianeta. Dopo aver cambiato danni, nemici o terreno, rigiocarle tutte.
- Gravità e curiosità delle schede sono dati reali: se si toccano, vanno verificati. Suolo dei giganti gassosi e fitte fasce di asteroidi sono invenzioni, e la schermata Info lo dice.
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, `php tools/apk_sync.php SistemaOstile` dalla cartella AIForge.

Mappe dei pianeti e della Via Lattea: [Solar System Scope](https://www.solarsystemscope.com/textures/), licenza [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), ridotte e convertite. Rocce e materiali: Poly Haven (CC0). Figura e animazioni: Quaternius (CC0). Motore: three.js (MIT). Caratteri: Barlow (OFL).
