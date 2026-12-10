# GhostScan

**See the unseen. Control your network.**
*Network awareness for a safer tomorrow.*

GhostScan è un'app per Windows che ti mostra **chi è collegato alla tua rete di casa**, riconosce i
dispositivi e ti avvisa quando entra qualcuno che non conosci. I dispositivi nuovi sono in rosso e possono
essere bloccati dal router con una procedura guidata.

![Dashboard](screenshots/01-dashboard.png)

## Cosa fa

- **Scansione della rete (ARP)**: interroga ogni indirizzo della rete locale come fa il router. In pochi secondi
  trova tutti i dispositivi collegati, anche quelli che non rispondono al ping. Non servono permessi di amministratore.
- **Riconoscimento**: dal MAC ricava il produttore (database Wireshark, oltre 59.000 produttori) e legge il nome
  del dispositivo (DNS, NetBIOS, mDNS). Da nome e produttore deduce il tipo: smartphone, PC, TV, console,
  stampante, telecamera, smart home…
- **Dispositivi autorizzati**: alla prima scansione scegli quali dispositivi sono tuoi. Da quel momento ogni
  MAC nuovo compare in **rosso come possibile intruso**.
- **Protezione continua**: controlla la rete ogni 60 secondi (intervallo regolabile) e manda una **notifica sul
  desktop** quando entra uno sconosciuto o quando un dispositivo bloccato si ripresenta. Chiudendo la finestra
  resta attivo vicino all'orologio e può partire all'accensione del PC.
- **Blocca dalla rete**: GhostScan riconosce il router dell'operatore (TIM, Vodafone, WindTre, Fastweb, Iliad,
  FRITZ!Box, TP-Link…), apre la sua pagina, copia il MAC negli appunti e spiega passo per passo dove bloccarlo.
- **Log**: prima e ultima rilevazione di ogni dispositivo, riconnessioni, avvisi e storico dei blocchi
  (ultimi 6 mesi), esportabile in CSV.

## Avvio

Serve **Python 3.10 o successivo** ([python.org](https://www.python.org/downloads/), spunta "Add python.exe to PATH").

- doppio clic su **`start.bat`**: installa la libreria necessaria (PySide6) e apre GhostScan sulla tua rete;
- doppio clic su **`start-demo.bat`**: apre una **rete dimostrativa**, utile per provare l'app senza mostrare la tua.

Da terminale:

```
pip install -r requirements.txt
python main.py              # la tua rete
python main.py --demo       # rete dimostrativa
python main.py --minimized  # parte ridotto a icona
```

I dati restano sul PC, in `%APPDATA%\GhostScan\ghostscan.db`. GhostScan non invia nulla a Internet.

## Perché il blocco passa dal router

Esistono programmi che "buttano fuori" gli altri con tecniche come l'**ARP spoofing** o la **deautenticazione
Wi-Fi**. Sono tecniche d'attacco: rallentano o bloccano tutta la rete, sono instabili e usarle sulle reti di
altri è un reato. GhostScan **non le usa**: il blocco lo fa il router, l'unico che ha davvero l'autorità per
decidere chi entra. Il rimedio definitivo resta cambiare la password del Wi-Fi (WPA2 o WPA3), perché chi la
conosce può rientrare con un altro dispositivo o con un MAC diverso.

> **Usa GhostScan solo sulla tua rete o su reti che sei autorizzato a gestire.**

## Schermate

| Scansione | Dispositivi | Blocchi |
|---|---|---|
| ![](screenshots/02-scansione-in-corso.png) | ![](screenshots/04-dispositivi.png) | ![](screenshots/05-blocchi.png) |

| Blocco guidato | Log | Impostazioni |
|---|---|---|
| ![](screenshots/08-blocca.png) | ![](screenshots/07-log.png) | ![](screenshots/06-impostazioni.png) |

Le schermate sono prese in modalità demo: la rete mostrata è fittizia.

## Struttura

```
main.py                 avvio (una sola copia per volta, --demo, --minimized)
ghostscan/network.py    rilevamento della rete e scansione ARP (SendARP di Windows)
ghostscan/vendors.py    produttore dal MAC e tipo di dispositivo
ghostscan/store.py      archivio SQLite: dispositivi, stati, log
ghostscan/routers.py    guida al blocco per operatore
ghostscan/demo.py       rete dimostrativa
ghostscan/ui/           interfaccia PySide6 (tema, finestra, controllore, barra del titolo Matrix)
data/manuf.tsv.gz       database dei produttori (da Wireshark)
tests/                  test: python -m unittest discover -s tests
```

## Note

Il database dei produttori proviene dal file `manuf` del progetto Wireshark (GPL). GhostScan è pensato per Windows 10 e 11.
La barra del titolo nera e verde richiede Windows 11; su Windows 10 la barra è scura.

---
© Roberto Di Flumeri
