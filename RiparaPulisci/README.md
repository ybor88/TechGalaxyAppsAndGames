# Ripara e Pulisci!

Trova doppioni, file temporanei e file pesanti, e controlla dove si ferma la connessione. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/RiparaPulisci.apk`.
- **Web app** in `../AIForge/pwa/RiparaPulisci` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `motore.js` | ricerca e confronto dei file nella web app, prova di velocità |
| `rete.js` | controllo della rete nella web app e comandi per Windows |
| `app.js` | schermate |
| `Pulizia.kt` | ricerca, doppioni ed eliminazione su Android |
| `Rete.kt` | controllo della rete su Android |

## Regole da rispettare

- Di ogni gruppo di doppioni resta sempre una copia: il controllo è anche nel codice nativo.
- Si elimina solo quello che la ricerca ha trovato e che la persona ha confermato.
- Mai promettere «telefono più veloce» o «RAM liberata»: l'app libera spazio.
- I nomi dei file non escono dal dispositivo.
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, copiarlo in `release/`, poi `php tools/apk_sync.php RiparaPulisci` dalla cartella AIForge.

Caratteri: Kanit e Barlow (OFL).
