# Naviga lo Stesso!

Salva le pagine prima di partire e le fa leggere senza segnale. © Roberto Di Flumeri

- **App Android** in questa cartella: `start.bat` compila, installa e avvia sull'emulatore. APK pronto in `release/NavigaLoStesso.apk`.
- **Web app** in `../AIForge/pwa/NavigaLoStesso` (le stesse pagine sono copiate nell'APK durante la compilazione).

## Com'è fatto

| File | Cosa contiene |
|---|---|
| `fonti.js` | ricerca e scaricamento da Wikipedia e Wikivoyage |
| `archivio.js` | zaino, coda e ricerca nella web app (IndexedDB) |
| `app.js` | schermate |
| `BrowserActivity.kt` | browser che mostra la copia salvata quando manca la rete |
| `Zaino.kt`, `Raccolta.kt` | pagine salvate su Android |

## Regole da rispettare

- Ogni voce salvata riporta fonte, licenza CC BY-SA e collegamento all'originale.
- Dire sempre che si legge solo quello che è stato salvato: senza rete non si naviga su pagine nuove.
- Le pagine salvate restano sul dispositivo.
- A ogni modifica: aumentare `VERSION` in `sw.js`, ricompilare l'APK, copiarlo in `release/`, poi `php tools/apk_sync.php NavigaLoStesso` dalla cartella AIForge.

Testi: Wikipedia e Wikivoyage (CC BY-SA). Caratteri: Kanit e Barlow (OFL).
