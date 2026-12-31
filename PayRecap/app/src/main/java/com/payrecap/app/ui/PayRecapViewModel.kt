// PayRecap — © Roberto Di Flumeri
package com.payrecap.app.ui

import com.payrecap.app.i18n.tr
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.payrecap.app.dati.EsitoEstrazione
import com.payrecap.app.dati.Estrattore
import com.payrecap.app.dati.PayRecapDb
import com.payrecap.app.dati.Preferenze
import com.payrecap.app.dominio.Cedolino
import com.payrecap.app.dominio.Esempi
import com.payrecap.app.dominio.Impostazioni
import com.payrecap.app.dominio.ParserCedolino
import com.payrecap.app.dominio.Pezzo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class Scheda { RIEPILOGO, STORICO, IMPOSTAZIONI }

sealed class StatoCaricamento {
    data object Nessuno : StatoCaricamento()
    data class Elaborazione(val messaggio: String, val quota: Float? = null, val lenta: Boolean = false) : StatoCaricamento()
    data class Password(val uri: Uri, val errata: Boolean) : StatoCaricamento()
    data class Revisione(
        val bozza: Cedolino,
        val riconosciuti: Int?,
        val totali: Int?,
        val mancanti: List<String>,
        val metodo: String?,
        val nuovo: Boolean,
        val nonDovuti: List<String> = emptyList(),
    ) : StatoCaricamento()
    data class Errore(val messaggio: String) : StatoCaricamento()
}

class PayRecapViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = PayRecapDb.get(app).cedolini()
    private val estrattore = Estrattore(app) { testo, pezzi -> LocalDate.now().let { ParserCedolino.analizza(testo, it.year, it.monthValue, null, pezzi) } }
    private val preferenze = Preferenze(app)

    /** null finché il database non ha risposto: evita di mostrare per un attimo lo stato "nessun cedolino". */
    val cedolini: StateFlow<List<Cedolino>?> =
        dao.tutti().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _scheda = MutableStateFlow(Scheda.RIEPILOGO)
    val scheda = _scheda.asStateFlow()

    private val _selezionato = MutableStateFlow<Long?>(null)
    val selezionato = _selezionato.asStateFlow()

    private val _caricamento = MutableStateFlow<StatoCaricamento>(StatoCaricamento.Nessuno)
    val caricamento = _caricamento.asStateFlow()

    private val _impostazioni = MutableStateFlow(preferenze.leggi())
    val impostazioni = _impostazioni.asStateFlow()

    /** La lettura in corso: si può annullare. */
    private var lavoro: Job? = null

    fun vaiA(s: Scheda) { _scheda.value = s }

    fun seleziona(id: Long) {
        _selezionato.value = id
        _scheda.value = Scheda.RIEPILOGO
    }

    // ------------------------------------------------------------ caricamento documento

    fun caricaDocumento(uri: Uri, password: String? = null) {
        _caricamento.value = StatoCaricamento.Elaborazione(tr("Reading the payslip…", "Lettura del cedolino in corso…"))
        lavoro?.cancel()
        var segno = System.currentTimeMillis(); val via = segno
        lavoro = viewModelScope.launch {
            val io = coroutineContext[Job]
            estrattore.avanzamento = { q, n ->
                val s = _caricamento.value
                if (io?.isActive == true && s is StatoCaricamento.Elaborazione && s.quota != q) {
                    segno = System.currentTimeMillis()
                    _caricamento.value = StatoCaricamento.Elaborazione(if (n > 1) tr("Second look at the details ($n)…", "Ricontrollo i dettagli (passaggio $n)…") else tr("Reading the payslip…", "Lettura del cedolino in corso…"), q, segno - via > 25_000)
                }
            }
            // se la lettura non dà più segni di vita si avvisa, invece di girare per sempre
            val guardia = launch {
                while (isActive) { delay(2_000); if (System.currentTimeMillis() - segno > 90_000) {
                    _caricamento.value = StatoCaricamento.Errore(tr("Reading stopped responding. Close and reopen the app, then try with the original PDF or a photo of just the payslip.", "La lettura si è fermata. Chiudi e riapri l'app, poi prova con il PDF originale o con una foto del solo cedolino."))
                    io?.cancel(); break
                } }
            }
            val esito = try { estrattore.estrai(uri, password) } finally { guardia.cancel() }
            when (esito) {
                is EsitoEstrazione.PasswordRichiesta -> _caricamento.value = StatoCaricamento.Password(uri, false)
                is EsitoEstrazione.PasswordErrata -> _caricamento.value = StatoCaricamento.Password(uri, true)
                is EsitoEstrazione.Errore -> _caricamento.value = StatoCaricamento.Errore(esito.messaggio)
                is EsitoEstrazione.Testo -> {
                    if (esito.testo.isBlank()) {
                        _caricamento.value = StatoCaricamento.Errore(
                            tr("No readable text was found in the document. Try an original PDF or a sharper photo.", "Nel documento non è stato trovato testo leggibile. Prova con un PDF originale o una foto più nitida."),
                        )
                    } else {
                        val r = withContext(Dispatchers.Default) { interpreta(esito.testo, esito.nomeFile, esito.pezzi, esito.altre) }
                        apriRevisione(r, esito.metodo)
                    }
                }
            }
        }
    }

    private fun interpreta(testo: String, nomeFile: String?, pezzi: List<Pezzo> = emptyList(), altre: List<Pair<String, List<Pezzo>>> = emptyList()): ParserCedolino.Risultato {
        val oggi = LocalDate.now()
        fun leggi(t: String, p: List<Pezzo>) = ParserCedolino.analizza(t, oggi.year, oggi.monthValue, nomeFile, p)
        return altre.fold(leggi(testo, pezzi)) { a, (t, p) -> if (a.campiMancanti.isEmpty()) a else ParserCedolino.completa(a, leggi(t, p)) }
    }

    private fun apriRevisione(r: ParserCedolino.Risultato, metodo: String) {
        _caricamento.value = StatoCaricamento.Revisione(r.cedolino, r.campiRiconosciuti, r.campiTotali, r.campiMancanti, metodo, nuovo = true, nonDovuti = r.campiNonDovuti)
    }

    /** Apre la revisione sul cedolino di esempio di novembre (demo e screenshot). */
    fun apriRevisioneEsempio() = apriRevisione(interpreta(Esempi.NOVEMBRE_2026, "esempio_novembre_2026.pdf"), tr("PDF text", "Testo PDF"))

    fun modifica(c: Cedolino) {
        _caricamento.value = StatoCaricamento.Revisione(c, null, null, emptyList(), null, nuovo = false)
    }

    fun annullaCaricamento() { lavoro?.cancel(); _caricamento.value = StatoCaricamento.Nessuno }

    fun salva(c: Cedolino) {
        viewModelScope.launch {
            // un solo cedolino per periodo: quello nuovo sostituisce il precedente dello stesso mese
            val esistente = dao.perPeriodo(c.anno, c.mese, c.aggiuntiva)
            val daSalvare = if (esistente != null && esistente.id != c.id) {
                if (c.id != 0L) dao.elimina(c)
                c.copy(id = esistente.id)
            } else c
            val id = dao.salva(daSalvare)
            _selezionato.value = if (daSalvare.id != 0L) daSalvare.id else id
            _caricamento.value = StatoCaricamento.Nessuno
            _scheda.value = Scheda.RIEPILOGO
        }
    }

    fun elimina(c: Cedolino) {
        viewModelScope.launch {
            dao.elimina(c)
            if (_selezionato.value == c.id) _selezionato.value = null
        }
    }

    /** Carica due cedolini fittizi (ottobre e novembre 2026) passando dal parser vero. */
    fun caricaEsempi() {
        viewModelScope.launch {
            var ultimo = 0L
            for ((testo, nome) in listOf(Esempi.OTTOBRE_2026 to "esempio_ottobre_2026.pdf", Esempi.NOVEMBRE_2026 to "esempio_novembre_2026.pdf")) {
                val c = ParserCedolino.analizza(testo, 2026, 11, nome).cedolino
                val esistente = dao.perPeriodo(c.anno, c.mese, c.aggiuntiva)
                ultimo = dao.salva(if (esistente != null) c.copy(id = esistente.id) else c).let { if (esistente != null) esistente.id else it }
            }
            _selezionato.value = ultimo
            _scheda.value = Scheda.RIEPILOGO
        }
    }

    fun eliminaTutto() {
        viewModelScope.launch {
            dao.eliminaTutti()
            _selezionato.value = null
        }
    }

    fun aggiornaImpostazioni(i: Impostazioni) {
        _impostazioni.value = i
        preferenze.scrivi(i)
    }
}
