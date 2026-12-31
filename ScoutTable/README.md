# ScoutTable AI (Android)

App nativa Android (Kotlin + Jetpack Compose + Material 3) per lo scouting automatizzato di
giocatori di **basket** e **calcio**: basta incollare una lista di nomi, l'app recupera da
internet le informazioni di ciascun giocatore e le mostra in tabella con filtri e ordinamento,
calcola una classifica "miglior club" e gestisce una revisione mensile dei giocatori attivi.
Stile grafico derivato dal logo (`logoScoutTable.jpeg`): sfondo blu notte, card molto
arrotondate, accenti in gradiente blu → verde.

## Stato del progetto

> **Sport gestiti:** solo **Basket**, **Calcio** e **Basket regionale**. Il codice degli altri sport
> (lotta, MotoGP, Formula 1, football, rugby, hockey, baseball, ecc.) è stato rimosso dalla 0.2.0;
> eventuali loro dati (versioni precedenti o backup) vengono cancellati all'apertura del database.
>
> **Lingua:** italiano e inglese, con lo switch IT/EN nella schermata iniziale (`i18n/L10n.kt`).

Scaffold completo e funzionante offline (Room + WorkManager), per entrambe le sezioni
Basket/Calcio:

- **Card a scelta**: nella schermata iniziale la × toglie la card di uno sport (Calcio, Basket o Basket
  regionale); si rimette da "Card tolte → Ripristina". I giocatori restano salvati e per gli sport tolti
  non partono notifiche (`data/HiddenSports.kt`).
- **Aggiorna dalla lista**: su ogni giocatore che ha il link della fonte salvato (Wikipedia, FBref,
  Proballers, RealGM, playbasket) c'è un'icona di aggiornamento: rifà la ricerca da quel link e
  mostra cosa cambia prima di salvare (calcio, basket e basket regionale).
- **Mostra lista**: tabella con logo, giocatore, anno, carriera migliore, stato, nazione;
  ordinamento di default per nome; filtri per stato/nazione/carriera migliore + ricerca
  testuale; icona "visiona" che apre la ricerca video di Google per quel giocatore; tocca una
  riga per aprire la **modifica manuale** (o eliminare il giocatore).
- **Genera nuova lista** e **Aggiorna nuova lista**: stesso meccanismo, incolli un elenco di nomi
  (uno per riga) e l'app li cerca su internet. In entrambi i casi i giocatori trovati si
  **aggiungono** alla lista esistente dello sport; se un giocatore è già presente (stesso
  `giocatore + nazione`) viene aggiornato con le informazioni nuove invece di duplicarsi. Non si
  cancella mai la lista precedente.
- **Miglior club**: raggruppa i giocatori per `carriera_migliore` (il club recuperato da
  internet) e mostra una classifica per numero di giocatori, con drill-down sui nominativi.
- **Revisione giocatori**: ogni 30 giorni (WorkManager) marca i giocatori con stato "Attivo"
  come da rivedere; pulsante per eseguire subito e uno per rilanciare automaticamente la
  ricerca su internet per ciascun giocatore segnalato, aggiornando i dati in-app.
- **Avatar 3D** (0.3.4, completino femminile a misura dalla 0.3.5): nella scheda di ogni giocatore, con la divisa del club dello stemma principale
  (colori, scritta, numero), aspetto dalle fonti pubbliche e pulsante "Personalizza". La pagina sta in
  `AIForge/pwa/ScoutTable/avatar` ed è copiata negli asset da `syncAvatar` (`ui/playerdetail/AvatarCard.kt`).
- **Visionato in video** 🎬 (0.3.4): icona, filtro e colonna CSV; le icone stanno su una riga propria sotto il nome.
- **Turni di revisione** (0.3.4): chi non viene trovato in rete lascia il posto agli altri per 7 giorni, così a
  giro vengono rivisti tutti e non sempre gli stessi (`flagDueForReview`).
- **Bandiera delle squadre** (0.3.7): il Paese del club accanto al nome in lista, scheda, classifica, formazione e miglior club
  (`ui/common/PaeseClub.kt`, tabella `avatar/club.txt` dai dati Wikidata, CC0). Nome ambiguo o sconosciuto: nessuna bandiera.
- **Firma dell'APK**: si distribuisce `assembleDebug` (firma di debug), sempre la stessa: cambiandola
  l'aggiornamento non si installerebbe sopra e si perderebbero i dati.
- **Backup dati**: icona nella barra in alto → "Esporta backup" salva un file con il selettore
  di sistema Android (l'utente sceglie dove: una cartella su Google Drive se l'app Drive è
  installata, o qualunque altra posizione); "Importa backup" rilegge quel file (anche su un
  altro dispositivo) e sovrascrive i dati locali. Nessun accesso/account richiesto lato app.

- **Simula partita** (icona a bandiera in alto, basket, calcio e basket regionale): incolli due
  link squadra (basket: Proballers o Basketball-Reference; calcio: Transfermarkt, consigliato,
  o FBref), scegli chi gioca in casa e i colori delle casacche (ricavati dallo stemma,
  modificabili). Nel basket ogni giocatore affronta tutti i giocatori dell'altra squadra; nel
  calcio (4-4-2) solo quelli del suo reparto: portiere contro portiere, difensori contro
  difensori, centrocampisti contro centrocampisti, attaccanti contro attaccanti
  (`data/simulation/MatchSimulator.kt`); la partita scorre su un campo 2D
  con lo stemma della squadra di casa, tabellone LED, barra di avanzamento e cronaca, poi
  risultato, duelli vinti da ciascun giocatore, migliore in campo e tabella di tutti i duelli.
  FBref è dietro una verifica Cloudflare che dall'app non si supera mai: con un link FBref l'app
  ricava il nome della squadra dal link e la cerca su Transfermarkt, da cui legge i dati.
- **NBA vs mondo** (icona a globo, solo basket): bilancio e albo d'oro delle partite tra squadre
  NBA e squadre internazionali da Wikipedia, con stemmi e record di vittorie.
- **Basket regionale**: terza sezione con tutte le funzioni del basket (tranne Detentori),
  generata dalle schede giocatore di playbasket.it, con una lista separata.
- **Detentori**: solo testi, senza stemmi dei club (non più scaricati); "Top club" è la classifica
  dei club per titoli, maschile e femminile. Se l'app contiene competizioni nuove mai scaricate,
  all'apertura i dati si aggiornano da soli.

- **Statistiche da immagine**: "Statistiche da immagine" nei dialoghi di modifica e
  "Nuovo giocatore da immagine" in Genera. L'OCR di ML Kit (Google Play Services) legge l'immagine sul
  dispositivo e `data/ocr/StatsOcr.kt` abbina i numeri alle statistiche dello sport: tabelle con
  sigle (GP, G, A, PTS, HR, TD…, riga del totale) o righe "etichetta valore".

## Recupero automatico dei dati da internet

Non serve preparare nessun file: "Genera nuova lista" e "Aggiorna nuova lista" mostrano solo
una casella di testo dove incollare i nomi (uno per riga, opzionalmente `Nome Cognome Anno` per
evitare omonimi — es. "Francesco Totti 1976"). `PlayerLookupService`
(`data/lookup/PlayerLookupService.kt`) combina più fonti:

- **[TheSportsDB](https://www.thesportsdb.com/)** (API gratuita, chiave di test `123`): anno di
  nascita, nazione, ruolo, club attuale e stemma — sia per il calcio (`strSport = "Soccer"`) sia
  per il basket (`strSport = "Basketball"`).
- **Wikipedia** (`action=raw`, nessuna chiave richiesta): presenze/gol di carriera per il calcio
  (sommando `capsN`/`goalsN` dall'infobox) e presenze stimate/punti/assist per il basket (da
  `statNvalue`, es. "32,292 (30.1 ppg)" → punti e partite stimate dividendo per la media). Serve
  anche come **fallback per i giocatori ritirati**: TheSportsDB smette di riportare un club reale
  per loro (usa un placeholder `"_Retired ..."`), quindi club/competizione/stemma per un ritirato
  vengono recuperati dal club con più presenze su Wikipedia, poi cercato di nuovo su TheSportsDB
  per lo stemma.
- **Proballers** (opzionale, solo basket): se nella riga incolli anche il link alla pagina
  giocatore (`Nome Cognome | https://www.proballers.com/...`), i suoi dati stagione-per-stagione
  (più precisi della stima Wikipedia) hanno la precedenza.

Limiti da tenere presenti:
- Sono fonti gratuite di terze parti: nomi poco noti o scritti in modo ambiguo possono non
  essere trovati (l'app segnala quali nomi non ha trovato a fine ricerca).
- Le presenze per il basket (senza URL Proballers) sono una **stima**, non un dato esatto.
- L'assist non è tracciato per il calcio da nessuna delle due fonti: il campo esiste nel database
  ma non viene mostrato in UI per quello sport.
- Se la ricerca prende dati sbagliati/incompleti, tocca il giocatore nella lista per aprire
  la **modifica manuale** (modifica tutti i campi, oppure elimina il giocatore).

## Classifica "Miglior club"

Raggruppa i giocatori per `carriera_migliore` (il club recuperato da internet, o inserito a
mano) e conta quanti giocatori della tua lista appartengono a ciascun club, in ordine
decrescente — calcolato separatamente per Basket e Calcio. Non essendoci più un punteggio
("valore") a disposizione, la classifica riflette quanto un club è rappresentato nella tua
lista di giocatori scoutati, non una valutazione qualitativa assoluta del club.

## Allenatori (calcio e basket)

Icona col fischietto in alto, nelle sezioni Calcio e Basket: si incollano i link Wikipedia degli
allenatori (o i nomi, uno per riga) e l'app crea una scheda con partite allenate, vinte,
pareggiate (solo calcio) e perse, con le percentuali e il dettaglio per squadra o competizione.

- Calcio: it.wikipedia, sezione "Statistiche da allenatore" (righe "Totale carriera", "Totale
  <squadra>" e panchine in Nazionale).
- Basket: en.wikipedia, sezione "Coaching record" (NBA stagione regolare + playoff, EuroLeague,
  campionati nazionali, leghe regionali, Nazionale, college); se manca, la tabella "Statistiche"
  di it.wikipedia.

Le schede si ordinano per % vittorie, partite, nome o prossima revisione; si aggiornano da
Wikipedia o si eliminano. Il campo "Cerca allenatore" filtra per nome, squadra o nazione e lascia
su ogni scheda il suo posto reale in classifica (per % vittorie, o per partite se è quello l'ordine).

Revisione: ogni scheda va riletta da Wikipedia 30 giorni dopo l'ultima lettura. Sulla card c'è
l'indicatore "Revisione tra N gg" / "Da revisionare" con la data dell'ultima lettura; in cima alla
lista un riquadro elenca gli allenatori scaduti con il pulsante "Revisiona", e l'esito dice cosa è
cambiato (es. "partite 690→704, vinte 400→408") o "nessuna novità". Il controllo giornaliero manda
anche una notifica quando qualche allenatore entra in revisione.

## Correggi lista (duplicati e stemmi)

Il bottone "Correggi lista" della lista giocatori divide le schede in tre gruppi:

- **duplicati certi** (stesso link, oppure stesso nome e anno): già spuntati nel dialogo;
- **possibili duplicati** (nomi simili, come "L. Doncic", "Doncic Luka", un errore di battitura o un
  nome incompleto, ma dati uguali: stesso anno, oppure stesse presenze e punti/gol, oppure stessa
  nazione e stesso club; oppure stesso nome con l'anno mancante): **non spuntati**, si eliminano
  solo quelli che approvi tu;
- **omonimi** (stesso nome ma anni o nazioni diversi, es. padre e figlio): solo elencati, non
  vengono mai toccati.

Dopo la conferma, completa gli stemmi mancanti prendendoli da un compagno
dello stesso club già in lista. I nomi dei club scritti in modo diverso dalle fonti ("Barcellona" e
"Barcelona", "PSG" e "Paris Saint-Germain") contano come la stessa squadra, anche nella richiesta
dello stemma durante "Genera lista".

## Come aprire/buildare il progetto

1. Installa **Android Studio** (Koala o successivo) oppure usa `gradlew.bat` da riga di
   comando (richiede l'Android SDK — percorso in `local.properties`, non versionato).
2. Apri la cartella come progetto esistente, lascia sincronizzare Gradle.
3. Esegui `start.bat` (Windows) per buildare, installare su un device/emulatore connesso e
   lanciare l'app; `start.bat --dry-run` per vedere i comandi senza eseguirli.

## Backup dati (Google Drive incluso, senza configurazione)

`BackupManager` (`data/drive/BackupManager.kt`) esporta/importa il database come un file
qualunque, tramite il selettore di sistema Android (Storage Access Framework):

- **Esporta backup**: apre il dialog "Salva come" di sistema. Se l'app Google Drive è
  installata e l'utente è già loggato, "Google Drive" compare tra le posizioni disponibili
  esattamente come per salvare un PDF o una foto da qualsiasi altra app — nessun accesso
  richiesto dentro ScoutTable.
- **Importa backup**: apre il dialog "Apri" di sistema per scegliere il file esportato in
  precedenza (da Drive o da qualunque altra posizione/dispositivo) e sovrascrive i dati locali;
  richiede di riavviare l'app per vedere i dati importati.

Questo approccio (deliberatamente più semplice della prima versione basata su Google Sign-In +
Drive REST API) non richiede nessuna credenziale OAuth né un progetto Google Cloud: la versione
precedente falliva con l'errore "codice 10" (`DEVELOPER_ERROR`) finché non si registrava un
OAuth Client ID per pacchetto+SHA-1, un passaggio manuale scomodo per un uso personale.

## Limiti noti / prossimi passi

- Nessun test automatizzato; verificato solo tramite build (`gradlew assembleDebug`).
- Il ripristino da Drive sovrascrive il file del database mentre l'app è aperta: dopo un
  "Ripristina" è necessario **riavviare l'app**.
- iOS non è coperto da questo progetto (come per `MyCallBagEyeNeurologyIOS`, andrebbe creato
  come progetto separato se necessario).
