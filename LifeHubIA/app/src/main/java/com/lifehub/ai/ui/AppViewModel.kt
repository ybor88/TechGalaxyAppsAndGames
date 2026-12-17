// LifeHub AI — stato dell'app: dati dal database in tempo reale e azioni dell'utente. © Roberto Di Flumeri
package com.lifehub.ai.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lifehub.ai.dati.Pianificatore
import com.lifehub.ai.dati.Repository
import com.lifehub.ai.dominio.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import com.lifehub.ai.i18n.tr

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val repo = Repository.get(app)
    private val db = repo.db

    val oggi = MutableStateFlow(LocalDate.now())
    val nome = repo.prefs.nome
    val benvenuto = MutableStateFlow(!repo.prefs.benvenutoFatto)
    val notifiche = MutableStateFlow(repo.prefs.notifiche)
    val riepilogoMattino = MutableStateFlow(repo.prefs.riepilogoMattino)
    val oraRiepilogo = MutableStateFlow(repo.prefs.oraRiepilogo)
    val staScrivendo = MutableStateFlow(false)

    private fun <T> Flow<List<T>>.stato() = stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val impegni = db.impegni().tutti().stato()
    val attivita = db.attivita().tutte().stato()
    val movimenti = db.movimenti().tutti().stato()
    val budget = db.movimenti().budget().stato()
    val documenti = db.documenti().tutti().stato()
    val abitudini = db.salute().abitudini().stato()
    val registro = db.salute().registro(0).stato()
    val allenamenti = db.salute().allenamenti().stato()
    val obiettivi = db.obiettivi().tutti().stato()
    val messaggi = db.messaggi().tutti().stato()

    /** Fotografia sempre aggiornata di tutti i dati: alimenta home, report e suggerimenti. */
    @Suppress("UNCHECKED_CAST")
    val istantanea: StateFlow<Istantanea> = combine(
        listOf(oggi, nome, impegni, attivita, movimenti, budget, documenti, abitudini, registro, allenamenti, obiettivi)
    ) { a ->
        Istantanea(
            oggi = a[0] as LocalDate, nome = a[1] as String,
            impegni = a[2] as List<Impegno>, attivita = a[3] as List<Attivita>, movimenti = a[4] as List<Movimento>,
            budget = a[5] as List<Budget>, documenti = a[6] as List<Documento>, abitudini = a[7] as List<Abitudine>,
            registro = a[8] as List<RegistroAbitudine>, allenamenti = a[9] as List<Allenamento>, obiettivi = a[10] as List<Obiettivo>,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Istantanea(LocalDate.now()))

    fun aggiornaGiorno() { oggi.value = LocalDate.now() }

    private fun esegui(blocco: suspend () -> Unit) { viewModelScope.launch { blocco() } }

    // ---- Benvenuto e profilo ----
    fun completaBenvenuto(n: String, esempi: Boolean) = esegui {
        repo.prefs.impostaNome(n)
        if (esempi) repo.caricaEsempi(oggi.value)
        repo.prefs.benvenutoFatto = true
        benvenuto.value = false
    }
    fun impostaNome(n: String) = repo.prefs.impostaNome(n)
    fun caricaEsempi() = esegui { repo.caricaEsempi(oggi.value) }
    fun cancellaTutto() = esegui {
        repo.cancellaTutto()
        notifiche.value = repo.prefs.notifiche; riepilogoMattino.value = repo.prefs.riepilogoMattino; oraRiepilogo.value = repo.prefs.oraRiepilogo
        benvenuto.value = true
    }
    fun impostaNotifiche(v: Boolean) { repo.prefs.notifiche = v; notifiche.value = v; Pianificatore.pianifica(getApplication()) }
    fun impostaRiepilogo(v: Boolean) { repo.prefs.riepilogoMattino = v; riepilogoMattino.value = v; Pianificatore.pianifica(getApplication()) }
    fun impostaOraRiepilogo(m: Int) { repo.prefs.oraRiepilogo = m; oraRiepilogo.value = m; Pianificatore.pianifica(getApplication()) }

    // ---- Dati ----
    fun salva(i: Impegno) = esegui { repo.salvaImpegno(i) }
    fun elimina(i: Impegno) = esegui { repo.eliminaImpegno(i) }
    fun segna(i: Impegno, giorno: LocalDate, fatto: Boolean) = esegui { repo.segnaImpegno(i, giorno.toEpochDay(), fatto) }
    fun salva(a: Attivita) = esegui { repo.salvaAttivita(a) }
    fun elimina(a: Attivita) = esegui { repo.eliminaAttivita(a) }
    fun segna(a: Attivita, fatta: Boolean) = esegui { repo.segnaAttivita(a, fatta) }
    fun salva(m: Movimento) = esegui { repo.salvaMovimento(m) }
    fun elimina(m: Movimento) = esegui { repo.eliminaMovimento(m) }
    fun salvaBudget(c: CategoriaSpesa, cent: Long) = esegui { repo.salvaBudget(c, cent) }
    fun salva(d: Documento) = esegui { repo.salvaDocumento(d) }
    fun elimina(d: Documento) = esegui { repo.eliminaDocumento(d) }
    fun salva(a: Abitudine) = esegui { repo.salvaAbitudine(a) }
    fun elimina(a: Abitudine) = esegui { repo.eliminaAbitudine(a) }
    fun registra(a: Abitudine, g: LocalDate, v: Int) = esegui { repo.registra(a, g, v) }
    fun salva(a: Allenamento) = esegui { repo.salvaAllenamento(a) }
    fun elimina(a: Allenamento) = esegui { repo.eliminaAllenamento(a) }
    fun salva(o: Obiettivo) = esegui { repo.salvaObiettivo(o) }
    fun elimina(o: Obiettivo) = esegui { repo.eliminaObiettivo(o) }

    // ---- Assistente ----
    fun chiedi(testo: String) {
        val t = testo.trim()
        if (t.isEmpty() || staScrivendo.value) return
        staScrivendo.value = true
        esegui {
            repo.aggiungiMessaggio(Messaggio(dallUtente = true, testo = t))
            val risposta = runCatching { repo.eseguiRichiesta(t, oggi.value) }.getOrElse { tr("An error occurred: please try again.", "Si è verificato un errore: riprova.") }
            kotlinx.coroutines.delay(350)
            repo.aggiungiMessaggio(Messaggio(dallUtente = false, testo = risposta))
            staScrivendo.value = false
        }
    }
    fun svuotaChat() = esegui { repo.svuotaChat() }
}
