# HoopsMeet

**Trova, organizza e gioca a basket nella tua zona!** Web app da browser, installabile come app (PWA). Un progetto esclusivo su [AIForge](https://www.aiforge-community.it).

© Roberto Di Flumeri

HoopsMeet mette in contatto chi vuole giocare a basket: trovi i campetti vicino a te sulla mappa, crei una partita o ti unisci a una già in programma, prenoti il tuo posto e ti presenti in campo.

## Avvio rapido (Windows)

Requisiti: PHP 8.1 o successivo (con le estensioni `pdo_sqlite`, `gd`, `openssl` e `curl`, già incluse nel PHP per Windows). Non servono database, Node o Composer.

```
start.bat
```

`start.bat` fa tutto da solo:

1. chiude un eventuale avvio precedente (solo la porta 8300);
2. crea `config/config.php` se manca;
3. crea il database SQLite con i dati dimostrativi, solo la prima volta;
4. avvia il server e apre http://localhost:8300.

**Account dimostrativi** (tutti con password `HoopsDemo2026`):

| Utente | Email | Cosa mostra |
|---|---|---|
| Marco | `marco@hoopsmeet.it` | organizzatore: "Pickup al Vomero", torneo, presenze da confermare per la partita di ieri |
| Ciro | `ciro@hoopsmeet.it` | ha una partita in corso e può usare "Cerchiamo giocatori adesso" |
| Giulia | `giulia@hoopsmeet.it` | giocatrice intermedia, organizza il 3vs3 della domenica |
| Sara, Pietro | `sara@`, `pietro@hoopsmeet.it` | principianti in lista d'attesa per "Basket serale" |
| Luca, Davide, Chiara, Antonio, Fatima, Elena, Nadia | `nome@hoopsmeet.it` | altri giocatori della zona |

I dati demo sono a **Napoli** (Vomero, Fuorigrotta, Mergellina, Arenella) con orari calcolati rispetto al momento dell'avvio. I profili lo dichiarano nella presentazione.

- **Ricreare i dati da zero:** `php -d extension=pdo_sqlite tools\seed.php --reset`
- **Rigenerare le icone:** `php tools\icons.php`

Il GPS del browser funziona su `localhost` e su `https://`. Se la posizione non è disponibile, l'app mostra la zona di Napoli (si cambia in `config.php`).

## Come funziona

| Funzione | Cosa fa |
|---|---|
| **Campi** | Ogni utente registra un campetto con nome, posizione sulla mappa (o "sono al campo adesso" con il GPS), foto, al chiuso o all'aperto, gratis o a pagamento, numero di canestri. Un campo entro 60 m da uno esistente viene rifiutato con il link a quello già registrato. Diventa **Verificato** quando lo confermano 2 giocatori diversi da chi l'ha aggiunto. |
| **Eventi** | L'organizzatore sceglie campo, giorno, ora, durata, formato (3vs3 o 5vs5), posti, livello richiesto, partita o torneo amatoriale. Può ripeterlo ogni settimana fino a 8 settimane. Occupa il primo posto. |
| **Vicino a me** | Mappa ed elenco degli eventi entro 1, 5 o 10 km (25 km sulla mappa), con il contatore dei posti: **verde** se ci sono posti, **giallo** dall'80% in su, **rosso** se è pieno. Filtri per formato e "solo con posti liberi". |
| **Partecipazione** | "Partecipo" e il posto è tuo. Se è pieno entri in **lista d'attesa**: se qualcuno si ritira, il primo in lista viene promosso in automatico e riceve una notifica. Il livello richiesto viene controllato. I posti sono assegnati dentro una transazione con blocco, quindi due persone non possono prendere lo stesso ultimo posto. |
| **Partita in corso** | Da 30 minuti prima dell'inizio fino alla fine, l'organizzatore può attivare **"Cerchiamo giocatori adesso"**: tutti i giocatori entro 5 km che hanno lasciato attivo l'avviso ricevono una notifica. |
| **Affidabilità** | A fine partita l'organizzatore conferma chi si è presentato (entro 7 giorni, una volta sola). Chi c'era: +2 punti e una partita in più. Chi ha prenotato e non si è presentato: −15 punti e un'assenza. Ritirarsi prima dell'inizio non costa nulla. |
| **Profilo giocatore** | Livello, ruolo, formato preferito, presentazione, affidabilità, partite giocate, assenze e ultime partite. |
| **Notifiche** | Nell'app (campanella) e **push sul telefono**: nuovo giocatore, promozione dalla lista d'attesa, evento annullato, promemoria 2 ore prima, partita vicina che cerca giocatori, campo verificato, assenza registrata. |

## Architettura

| Livello | Tecnologia |
|---|---|
| Client | Web app in JavaScript senza framework, installabile (manifest + service worker), interfaccia disponibile anche offline. Mappa **Leaflet 1.9.4 + OpenStreetMap** (inclusa in `assets/vendor`, nessun CDN) |
| Server | PHP 8.1+ senza dipendenze: un solo `index.php` che serve la pagina e le API JSON in `/api/...` |
| Database | **SQLite** in locale (creato da solo), **MySQL/MariaDB** su Aruba. Stesse query per entrambi |
| Push | Web Push con chiavi VAPID generate al primo avvio in `data/vapid.json`. Il push parte senza contenuto e il service worker chiede al server l'ultima notifica: niente librerie di cifratura |

```
HoopsMeet/
├─ index.php            ingresso: pagina dell'app, API, header di sicurezza
├─ src/                 core.php (database, sessione), api.php (tutte le API), notify.php (notifiche e push)
├─ assets/              app.js, app.css, icone, Leaflet
├─ database/            schema.sqlite.sql, schema.mysql.sql
├─ tools/               seed.php (dati demo), icons.php (icone e anteprima social)
├─ config/              config.example.php (config.php resta fuori da git)
├─ data/                database SQLite e chiavi push (fuori da git, non pubblico)
├─ uploads/courts/      foto dei campi
├─ screenshots/         schermate dell'app
└─ start.bat            avvio in locale
```

## Sicurezza e privacy

- Password con `password_hash` (bcrypt); sessione in cookie `HttpOnly`, `SameSite=Lax`, `Secure` su HTTPS; ID di sessione rigenerato al login.
- Token CSRF su ogni richiesta che modifica dati.
- Query preparate ovunque; testi degli utenti mostrati sempre con escaping.
- Limiti di frequenza salvati nel database: login (10 tentativi ogni 15 minuti per account, 60 per IP perché sulle reti mobili molti condividono lo stesso IP), registrazione, campi, eventi, iscrizioni, "cerca giocatori".
- Foto ricodificate in JPEG (max 1280 px): spariscono EXIF e posizione GPS; si accettano solo JPG, PNG e WebP.
- Content Security Policy senza script inline; `.htaccess` blocca `src/`, `config/`, `database/`, `data/`, `tools/` e qualsiasi script tra gli upload.
- La posizione dell'utente si salva solo per l'avviso "cerchiamo giocatori", **arrotondata a circa 100 m**, e si può disattivare dal profilo.

## Pubblicazione su Aruba

HoopsMeet si pubblica dentro AIForge, all'indirizzo **https://www.aiforge-community.it/hoopsmeet/**, e usa **lo stesso database MySQL di AIForge**. Tutte le sue tabelle hanno il prefisso `hm_` (`hm_users`, `hm_events`…), quindi non toccano quelle del portale (`users`, `rate_limits`…).

1. **Database:** esegui `AIForge_db/nuova_app_hoopsmeet.sql` in phpMyAdmin. Crea le tabelle `hm_` e aggiunge la scheda nella vetrina AIForge, da approvare. Si può rieseguire senza creare doppioni.
2. **FTP:** carica la cartella `AIForge_upload/hoopsmeet/` nella radice del sito come `hoopsmeet/`. È già pronta: contiene solo i file da pubblicare e `config/config.php` di produzione (database Aruba, `debug` spento, fuori da git).
3. **Permessi:** `hoopsmeet/uploads/courts/` e `hoopsmeet/data/` devono essere scrivibili da PHP. In `data/` nasce da sola la chiave delle notifiche push.
4. **HTTPS:** obbligatorio per il GPS, per l'installazione come app e per le notifiche push.
5. **Dati demo:** non vanno messi online. Sono campi e partite inventati: qualcuno potrebbe presentarsi davvero al campetto.

Per un'installazione separata (altro dominio o altro database) basta copiare `config/config.example.php` in `config/config.php`, impostare `db.driver` a `mysql`, i dati del database e `app.debug` a `false`, e importare `database/schema.mysql.sql`.

---

Un progetto esclusivo su **AIForge**, progetti digitali potenziati dall'IA.
