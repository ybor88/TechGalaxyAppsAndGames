# CV Promosso!

App che controlla il curriculum: verdetto, punteggio e modifiche da fare. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/CVPromosso.apk`. Funziona senza internet.
- **Web app** in `../AIForge/pwa/CVPromosso` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `analisi.js` | le regole e il punteggio, senza grafica |
| `leggi.js` | lettura di PDF, DOCX, TXT e foto |
| `lettore.js`, `ocr/`, `lib/ort*` | lettura delle immagini sul dispositivo |
| `app.js` | schermate, correzione, confronto con l'annuncio, storico |

## Regole da rispettare

- Il CV non lascia mai il dispositivo: nessuna chiamata a server. Nello storico solo nome del file, data e punteggio.
- Il punteggio non considera età, nome, foto o provenienza.
- Per i test usare solo CV inventati.
- `ocr/` e `lib/ort*` sono pesanti: se cambiano, aumentare anche `PESANTI` in `sw.js`.
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, `php tools/apk_sync.php CVPromosso` dalla cartella AIForge.

PDF.js (Apache 2.0), fflate (MIT), ONNX Runtime Web (MIT), modelli PaddleOCR (Apache 2.0). Caratteri: Kanit e Barlow (OFL).
