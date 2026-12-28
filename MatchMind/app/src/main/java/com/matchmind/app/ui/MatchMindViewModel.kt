package com.matchmind.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.matchmind.app.MatchMindApp
import com.matchmind.app.dati.ConteggioSport
import com.matchmind.app.dati.Preferenze
import com.matchmind.app.dati.Repository
import com.matchmind.app.dati.SchedinaCompleta
import com.matchmind.app.dati.inDominio
import com.matchmind.app.dominio.Contabilita
import com.matchmind.app.dominio.Esperienza
import com.matchmind.app.dominio.Generatore
import com.matchmind.app.dominio.Movimento
import com.matchmind.app.dominio.SchedinaChiusa
import com.matchmind.app.dominio.Sport
import com.matchmind.app.dominio.StatoSchedina
import com.matchmind.app.dominio.Strategia
import com.matchmind.app.dominio.sportDi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.matchmind.app.i18n.tr

// Stato e azioni dell'app. © Roberto Di Flumeri
class MatchMindViewModel(app: Application) : AndroidViewModel(app) {
    private val matchMind = app as MatchMindApp
    private val repo = matchMind.repository
    private val impostazioni = matchMind.impostazioni

    val preferenze: StateFlow<Preferenze?> = impostazioni.preferenze.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val schedine: StateFlow<List<SchedinaCompleta>> = repo.schedine.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    /** Bollette giocate da sole dal motore esperienza (credito finto). */
    val automatiche: StateFlow<List<com.matchmind.app.dati.SchedinaEntity>> =
        repo.automatiche.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val movimenti: StateFlow<List<Movimento>> = repo.movimenti.map { l -> l.map { it.inDominio() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    /** Partite analizzate in attesa di risultato, per sport. */
    val osservazioniInAttesa: StateFlow<Map<Sport, Int>> = repo.osservazioniInAttesa
        .map { l: List<ConteggioSport> ->
            l.mapNotNull { c -> Sport.entries.firstOrNull { it.name == c.sport }?.let { sport -> sport to c.numero } }.toMap()
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val _attivita = MutableStateFlow<String?>(null)
    /** Messaggio dell'operazione in corso (null = nessuna). */
    val attivita = _attivita.asStateFlow()

    private val _messaggio = MutableStateFlow<String?>(null)
    val messaggio = _messaggio.asStateFlow()

    private val _proposta = MutableStateFlow<Repository.Proposta?>(null)
    val proposta = _proposta.asStateFlow()

    private val _esperienza = MutableStateFlow(mapOf(Sport.CALCIO to Esperienza.vuota(Sport.CALCIO), Sport.BASKET to Esperienza.vuota(Sport.BASKET)))
    val esperienza = _esperienza.asStateFlow()

    init {
        viewModelScope.launch {
            aggiornaEsperienza()
            // all'apertura si verificano in automatico le schedine con partite già giocate
            if (repo.schedine.first().any { s -> s.schedina.stato == StatoSchedina.IN_CORSO.name && s.selezioni.any { it.inizio < System.currentTimeMillis() } }) {
                verifica(silenziosa = true)
            }
        }
    }

    fun mostra(testo: String) { _messaggio.value = testo }
    fun messaggioLetto() { _messaggio.value = null }

    private suspend fun aggiornaEsperienza() {
        _esperienza.value = Sport.entries.associateWith { repo.esperienza(it) }
    }

    private fun esegui(descrizione: String, azione: suspend () -> Unit) {
        if (_attivita.value != null) return
        viewModelScope.launch {
            _attivita.value = descrizione
            try {
                azione()
            } catch (e: Exception) {
                _messaggio.value = tr("Operation failed: ${e.message ?: "unexpected error"}", "Operazione non riuscita: ${e.message ?: "errore imprevisto"}")
            } finally {
                _attivita.value = null
            }
        }
    }

    // ── Primo avvio e credito ────────────────────────────────────────────────

    fun configura(creditoIniziale: Double, puntata: Double) = esegui(tr("Setting up your virtual account…", "Preparo il tuo conto virtuale…")) {
        repo.ricarica(creditoIniziale)
        val p = preferenze.value ?: Preferenze()
        impostazioni.salva(p.copy(puntata = puntata, configurato = true))
    }

    fun ricarica(importo: Double) = esegui(tr("Topping up…", "Ricarico…")) {
        repo.ricarica(importo)
        _messaggio.value = tr("Topped up ${importo.euro()} of virtual credit", "Ricaricati ${importo.euro()} di credito virtuale")
    }

    fun azzera() = esegui(tr("Resetting credit…", "Azzero il credito…")) {
        repo.azzera()
        _messaggio.value = tr("Credit reset: you can top up a new virtual balance", "Credito azzerato: puoi ricaricare un nuovo saldo virtuale")
    }

    fun salva(p: Preferenze) = viewModelScope.launch { impostazioni.salva(p) }

    // ── Backup (cambio telefono) ─────────────────────────────────────────────

    /** Nome proposto per il file: MatchMind-backup-2026-11-09.json */
    fun nomeFileBackup() = "MatchMind-backup-${java.time.LocalDate.now()}.json"

    fun esportaBackup(destinazione: android.net.Uri) = esegui(tr("Saving backup…", "Salvo il backup…")) {
        val testo = repo.esportaBackup(preferenze.value ?: impostazioni.preferenze.first())
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val uscita = getApplication<Application>().contentResolver.openOutputStream(destinazione, "wt")
                ?: error(tr("cannot write the file", "impossibile scrivere il file"))
            uscita.bufferedWriter(Charsets.UTF_8).use { it.write(testo) }
        }
        val n = schedine.value.size
        _messaggio.value = tr("Backup saved: $n ${if (n == 1) "betslip" else "betslips"}, credit and experience. ", "Backup salvato: $n ${if (n == 1) "schedina" else "schedine"}, credito ed esperienza. ") +
            tr("Copy it to the new phone and use \"Import backup\".", "Copialo sul nuovo telefono e usa \"Importa backup\".")
    }

    fun importaBackup(origine: android.net.Uri) = esegui(tr("Restoring backup…", "Ripristino il backup…")) {
        val testo = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val ingresso = getApplication<Application>().contentResolver.openInputStream(origine) ?: error(tr("cannot read the file", "impossibile leggere il file"))
            ingresso.bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
        val c = try {
            repo.importaBackup(testo)
        } catch (e: com.matchmind.app.dati.Backup.BackupNonValido) {
            _messaggio.value = tr("${e.message}. No data was changed.", "${e.message}. Nessun dato è stato modificato.")
            return@esegui
        }
        impostazioni.salva(c.preferenze)
        aggiornaEsperienza()
        val data = if (c.creatoIl > 0) tr(" from ${c.creatoIl.dataOra()}", " del ${c.creatoIl.dataOra()}") else ""
        _messaggio.value = tr("Backup$data restored: ${c.schedine.size} betslips, ${c.movimenti.size} transactions, ", "Backup$data ripristinato: ${c.schedine.size} schedine, ${c.movimenti.size} movimenti, ") +
            tr("${c.osservazioni.size} experience matches. Balance: ${Contabilita.saldo(c.movimenti.map { it.inDominio() }).euro()}", "${c.osservazioni.size} partite di esperienza. Saldo: ${Contabilita.saldo(c.movimenti.map { it.inDominio() }).euro()}")
    }

    fun cancellaTutto() = esegui(tr("Deleting data…", "Cancello i dati…")) {
        repo.cancellaTutto()
        impostazioni.salva(Preferenze())
        aggiornaEsperienza()
        _messaggio.value = tr("Data deleted", "Dati cancellati")
    }

    // ── Bolletta sicura ──────────────────────────────────────────────────────

    /** Bolletta ×5 (1 € → almeno 5 €) su calcio e basket di oggi e domani, oppure Singola 80% (vedi [Generatore.bollettaCinque]). */
    fun bollettaSicura(singola: Boolean = false) {
        val p = preferenze.value ?: Preferenze()
        val nome = tr("football and basketball", "calcio e basket")
        val soglia = Generatore.PROBABILITA_SINGOLA
        esegui(if (singola) tr("Looking for the safest $nome match…", "Cerco la partita più sicura di $nome…") else tr("Building the most likely ×5 betslip…", "Compongo la bolletta ×5 più probabile…")) {
            val proposta = repo.bollettaSicura(p.mercati, singola)
            aggiornaEsperienza()
            _messaggio.value = when {
                proposta.schedina.pronostici.isNotEmpty() -> { _proposta.value = proposta; null }
                proposta.erroriRete > 0 && proposta.partiteAnalizzate == 0 ->
                    tr("No connection to the results server: check your network and try again.", "Nessuna connessione con il server dei risultati: controlla la rete e riprova.")
                proposta.partiteAnalizzate == 0 ->
                    tr("There are no $nome matches today or tomorrow.", "Oggi e domani non ci sono partite di $nome.")
                !singola ->
                    tr("The ${proposta.partiteAnalizzate} matches of today and tomorrow are not enough to reach odds of 5 with sensible picks. Try again later.", "Le ${proposta.partiteAnalizzate} partite di oggi e domani non bastano per arrivare a quota 5 con pronostici sensati. Riprova più tardi.")
                else ->
                    tr("Of ${proposta.partiteAnalizzate} $nome matches none is safe enough (at least ", "Su ${proposta.partiteAnalizzate} partite di $nome nessuna è abbastanza sicura (almeno il ") +
                        tr("${soglia.percentuale()}, reliable teams): better not to play today. Try again later.", "${soglia.percentuale()}, squadre affidabili): oggi meglio non giocare. Riprova più tardi.")
            }
        }
    }

    fun annullaProposta() { _proposta.value = null }

    // ── Motore esperienza ────────────────────────────────────────────────────

    /** Lancia subito il motore esperienza: chiude le partite giocate e analizza tutte quelle dei prossimi giorni. */
    fun motoreEsperienza() = esegui(tr("The experience engine is analysing every match in every league…", "Il motore esperienza analizza tutte le partite di tutte le leghe…")) {
        val r = repo.motoreEsperienza()
        aggiornaEsperienza()
        _messaggio.value = if (r.analizzate == 0 && r.erroriRete > 0)
            tr("Results server unreachable: check your network and try again.", "Server dei risultati non raggiungibile: controlla la rete e riprova.")
        else tr("Experience engine: ${r.analizzate} matches analysed (${r.nuove} new), ${r.imparate} just learned. ", "Motore esperienza: ${r.analizzate} partite analizzate (${r.nuove} nuove), ${r.imparate} appena imparate. ") +
            (if (r.autoGiocate > 0) tr("It played ${r.autoGiocate} ${if (r.autoGiocate == 1) "betslip" else "betslips"} on its own today (fake credit). ", "Ha giocato da solo ${r.autoGiocate} ${if (r.autoGiocate == 1) "bolletta" else "bollette"} di oggi (credito finto). ") else "") +
            tr("The model has learned from ${r.totaleImparate} matches in total. It runs on its own every ", "Il modello ha imparato da ${r.totaleImparate} partite in tutto. Gira da solo ogni ") +
            tr("${com.matchmind.app.dati.MotoreEsperienzaWorker.ORE_TRA_GIRI} hours, even if you don't play.", "${com.matchmind.app.dati.MotoreEsperienzaWorker.ORE_TRA_GIRI} ore, anche se non giochi.")
    }

    fun gioca(puntata: Double) {
        val proposta = _proposta.value ?: return
        esegui(tr("Saving the betslip…", "Registro la schedina…")) {
            repo.gioca(proposta.schedina, puntata)
            _proposta.value = null
            _messaggio.value = tr("Betslip played: ${puntata.euro()} at odds ${proposta.schedina.quotaTotale.quota()}", "Schedina giocata: ${puntata.euro()} a quota ${proposta.schedina.quotaTotale.quota()}")
        }
    }

    fun verifica(silenziosa: Boolean = false) = esegui(tr("Checking real results…", "Verifico i risultati reali…")) {
        val r = repo.verifica()
        aggiornaEsperienza()
        if (silenziosa && r.vinte + r.perse + r.rimborsate == 0) return@esegui
        _messaggio.value = when {
            r.erroriRete > 0 && r.vinte + r.perse + r.rimborsate == 0 -> tr("Results unreachable: check your connection.", "Risultati non raggiungibili: controlla la connessione.")
            r.controllate == 0 -> tr("No betslips to check.", "Nessuna schedina da verificare.") + if (r.osservazioniChiuse > 0) tr(" Experience learned from ${r.osservazioniChiuse} new matches.", " L'esperienza ha imparato da ${r.osservazioniChiuse} nuove partite.") else ""
            else -> buildString {
                append(tr("Checked ${r.controllate}: ", "Verificate ${r.controllate}: "))
                append(listOfNotNull(
                    r.vinte.takeIf { it > 0 }?.let { tr("$it won", "$it vinte") },
                    r.perse.takeIf { it > 0 }?.let { tr("$it lost", "$it perse") },
                    r.rimborsate.takeIf { it > 0 }?.let { tr("$it refunded", "$it rimborsate") },
                    r.ancoraInCorso.takeIf { it > 0 }?.let { tr("$it still pending", "$it ancora in corso") },
                ).joinToString(", "))
                if (r.osservazioniChiuse > 0) append(tr(". Experience: +${r.osservazioniChiuse} matches", ". Esperienza: +${r.osservazioniChiuse} partite"))
            }
        }
    }

    // ── Statistiche ──────────────────────────────────────────────────────────

    fun schedineChiuse(sport: Sport?): List<SchedinaChiusa> = schedine.value
        .filter { sport == null || it.schedina.sport == sport.name }
        .filter { it.schedina.chiusaIl != null }
        .map { SchedinaChiusa(sportDi(it.schedina.sport), it.schedina.chiusaIl!!, it.schedina.puntata, it.schedina.vincita, StatoSchedina.valueOf(it.schedina.stato), it.schedina.quotaTotale) }

    fun mesi(sport: Sport?) = Contabilita.riepilogoMensile(schedineChiuse(sport))

    /** Bollette chiuse del motore per un tipo (Sicura o Singola). */
    fun chiuseAutomatiche(tipo: Strategia): List<SchedinaChiusa> = automatiche.value
        .filter { it.strategia == tipo.name && it.chiusaIl != null }
        .map { SchedinaChiusa(sportDi(it.sport), it.chiusaIl!!, it.puntata, it.vincita, StatoSchedina.valueOf(it.stato), it.quotaTotale) }
}
