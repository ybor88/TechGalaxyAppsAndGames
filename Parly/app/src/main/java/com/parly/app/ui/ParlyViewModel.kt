// Parly — stato dell'app e logica della chiamata. © Roberto Di Flumeri
package com.parly.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.parly.app.dati.Archivio
import com.parly.app.dati.Ascolto
import com.parly.app.dati.ErroreIA
import com.parly.app.dati.Impostazioni
import com.parly.app.dati.MotoreClaude
import com.parly.app.dati.MotoreServer
import com.parly.app.dati.MotoreIA
import com.parly.app.dati.Promemoria
import com.parly.app.dati.SessioneSalvata
import com.parly.app.dati.Voce
import com.parly.app.dominio.Abitudine
import com.parly.app.dominio.ParolaRipasso
import com.parly.app.dominio.Parlato
import com.parly.app.dominio.Prompt
import com.parly.app.dominio.Revisione
import com.parly.app.dominio.Ripasso
import com.parly.app.dominio.Scenari
import com.parly.app.dominio.Scenario
import com.parly.app.dominio.Turno
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale

enum class Schermata { BENVENUTO, HOME, PAROLE, PROFILO, CHIAMATA, RIEPILOGO }
enum class StatoChiamata { INATTIVO, ASCOLTA, PENSA, PARLA }

data class Chiamata(
    val scenario: Scenario = Scenari.tutti.last(),
    val turni: List<Turno> = emptyList(),
    val stato: StatoChiamata = StatoChiamata.INATTIVO,
    val parziale: String = "",
    val rispostaInCorso: String = "",
    val volume: Float = 0f,
    val secondi: Int = 0,
    val lento: Boolean = false,
    val ascoltoAutomatico: Boolean = true,
    val errore: String? = null,
)

data class Riepilogo(
    val scenario: Scenario,
    val secondi: Int,
    val battute: Int,
    val paroleDette: Int,
    val revisione: Revisione? = null,
    val caricamento: Boolean = true,
    val errore: String? = null,
)

data class UiStato(
    val schermata: Schermata = Schermata.HOME,
    val impostazioni: Impostazioni = Impostazioni(),
    val diario: Map<LocalDate, Int> = emptyMap(),
    val parole: List<ParolaRipasso> = emptyList(),
    val sessioni: List<SessioneSalvata> = emptyList(),
    val chiamata: Chiamata = Chiamata(),
    val riepilogo: Riepilogo? = null,
) {
    val oggi: LocalDate get() = LocalDate.now()
    val secondiOggi get() = diario[oggi] ?: 0
    val serie get() = Abitudine.serie(diario, oggi)
    val daRipassare get() = parole.filter { it.daRipassare(oggi) && !it.imparata }
}

class ParlyViewModel(app: Application) : AndroidViewModel(app) {
    private val archivio = Archivio(app)
    private val _stato = MutableStateFlow(UiStato())
    val stato: StateFlow<UiStato> = _stato

    @Volatile private var voceAttiva = false
    @Volatile private var rispostaFinita = true
    private var timer: Job? = null
    private var richiesta: Job? = null
    private var richiesteNonCapito = 0

    private val voce = Voce(app) { parla -> suVoce(parla) }
    private val ascolto = Ascolto(
        app,
        suParziale = { t -> aggiornaChiamata { it.copy(parziale = t) } },
        suVolume = { v -> aggiornaChiamata { it.copy(volume = v) } },
        suFinito = { testo, errore -> suAscoltoFinito(testo, errore) },
    )

    val riconoscimentoDisponibile get() = ascolto.disponibile

    init {
        ricarica()
        val imp = archivio.impostazioni()
        _stato.update { it.copy(schermata = if (imp.configurato) Schermata.HOME else Schermata.BENVENUTO) }
        voce.impostaLocale(Locale.forLanguageTag(imp.accento.locale))
    }

    private fun ricarica() = _stato.update {
        it.copy(
            impostazioni = archivio.impostazioni(),
            diario = archivio.diario(),
            parole = archivio.parole(),
            sessioni = archivio.sessioni(),
        )
    }

    private var motoreCache: Pair<String, MotoreIA>? = null

    /** Il client IA viene creato una volta sola per chiave (la prima creazione è la più lenta). */
    @Synchronized
    private fun motore(): MotoreIA {
        val chiave = _stato.value.impostazioni.chiaveApi
        motoreCache?.let { (k, m) -> if (k == chiave) return m }
        // Senza chiave personale: IA gratuita tramite il server AIForge (con limite giornaliero, poi demo)
        val m = if (chiave.isBlank()) MotoreServer(archivio.idDispositivo()) else MotoreClaude(chiave)
        motoreCache = chiave to m
        return m
    }

    fun vai(s: Schermata) = _stato.update { it.copy(schermata = s) }

    fun salvaImpostazioni(i: Impostazioni) {
        archivio.salva(i)
        voce.impostaLocale(Locale.forLanguageTag(i.accento.locale))
        Promemoria.aggiorna(getApplication(), i)
        ricarica()
    }

    fun completaBenvenuto(i: Impostazioni) {
        salvaImpostazioni(i.copy(configurato = true))
        vai(Schermata.HOME)
    }

    // ------------------------------------------------------------------ chiamata
    private fun aggiornaChiamata(f: (Chiamata) -> Chiamata) = _stato.update { it.copy(chiamata = f(it.chiamata)) }

    private fun velocita(): Float {
        val c = _stato.value.chiamata
        return _stato.value.impostazioni.livello.velocitaVoce * (if (c.lento) 0.78f else 1f)
    }

    fun avviaChiamata(scenario: Scenario) {
        richiesteNonCapito = 0
        _stato.update {
            it.copy(
                schermata = Schermata.CHIAMATA,
                chiamata = Chiamata(scenario = scenario, turni = listOf(Turno(false, scenario.apertura)), stato = StatoChiamata.PARLA),
            )
        }
        rispostaFinita = true
        voce.parla(scenario.apertura, velocita())
        // prepara il client IA mentre il robot dice la prima battuta
        viewModelScope.launch(Dispatchers.IO) { motore() }
        timer?.cancel()
        timer = viewModelScope.launch {
            while (isActive) {
                delay(1000)
                aggiornaChiamata { it.copy(secondi = it.secondi + 1) }
            }
        }
    }

    private fun suVoce(parla: Boolean) {
        voceAttiva = parla
        if (parla || !rispostaFinita) return
        viewModelScope.launch(Dispatchers.Main) {
            val c = _stato.value.chiamata
            if (_stato.value.schermata != Schermata.CHIAMATA || c.stato != StatoChiamata.PARLA || voceAttiva) return@launch
            aggiornaChiamata { it.copy(stato = StatoChiamata.INATTIVO) }
            if (c.ascoltoAutomatico && ascolto.disponibile) ascolta()
        }
    }

    fun ascolta() {
        voce.ferma()
        aggiornaChiamata { it.copy(stato = StatoChiamata.ASCOLTA, parziale = "", errore = null) }
        ascolto.avvia(_stato.value.impostazioni.accento.locale)
    }

    /** Tocco sul microfono: avvia o conclude l'ascolto, oppure interrompe il robot. */
    fun microfono() {
        when (_stato.value.chiamata.stato) {
            StatoChiamata.ASCOLTA -> ascolto.stop()
            StatoChiamata.PENSA -> Unit
            else -> ascolta()
        }
    }

    fun ascoltoAutomatico(attivo: Boolean) = aggiornaChiamata { it.copy(ascoltoAutomatico = attivo) }

    private fun suAscoltoFinito(testo: String?, errore: String?) {
        if (testo == null) {
            aggiornaChiamata { it.copy(stato = StatoChiamata.INATTIVO, parziale = "", volume = 0f, errore = errore) }
            return
        }
        invia(testo)
    }

    /** Invio della frase dell'utente (voce o tastiera) e risposta del robot. */
    fun invia(testo: String) {
        val frase = testo.trim()
        if (frase.isEmpty()) return
        val nonCapito = Parlato.nonHaCapito(frase)
        if (nonCapito) richiesteNonCapito++ else richiesteNonCapito = 0
        aggiornaChiamata {
            it.copy(
                turni = it.turni + Turno(true, frase), stato = StatoChiamata.PENSA, parziale = "",
                rispostaInCorso = "", volume = 0f, errore = null, lento = it.lento || nonCapito,
            )
        }
        chiediRisposta(nota = nonCapito)
    }

    private fun chiediRisposta(nota: Boolean) {
        val c = _stato.value.chiamata
        val livello = _stato.value.impostazioni.livello
        val storia = if (nota) {
            c.turni.dropLast(1) + c.turni.last().let { it.copy(testo = it.testo + " " + Prompt.NOTA_NON_CAPITO) }
        } else c.turni
        val vel = velocita()
        rispostaFinita = false
        richiesta?.cancel()
        richiesta = viewModelScope.launch {
            try {
                val risposta = withContext(Dispatchers.IO) { motore() }.rispondi(c.scenario, livello, storia) { frase ->
                    voce.parla(frase, vel)
                    aggiornaChiamata { ch ->
                        ch.copy(stato = StatoChiamata.PARLA, rispostaInCorso = (ch.rispostaInCorso + " " + frase).trim())
                    }
                }
                rispostaFinita = true
                aggiornaChiamata { it.copy(turni = it.turni + Turno(false, risposta), rispostaInCorso = "", stato = StatoChiamata.PARLA) }
                if (!voceAttiva) suVoce(false)
            } catch (e: ErroreIA) {
                rispostaFinita = true
                aggiornaChiamata { it.copy(stato = StatoChiamata.INATTIVO, rispostaInCorso = "", errore = e.message) }
            }
        }
    }

    /** "Non ho capito": la prima volta ripete più piano, la seconda chiede parole più semplici. */
    fun nonHoCapito() {
        val c = _stato.value.chiamata
        if (c.stato == StatoChiamata.PENSA) return
        ascolto.ferma()
        voce.ferma()
        richiesteNonCapito++
        aggiornaChiamata { it.copy(lento = true, errore = null) }
        if (richiesteNonCapito >= 2) {
            richiesteNonCapito = 0
            aggiornaChiamata { it.copy(turni = it.turni + Turno(true, "Sorry, I didn't understand."), stato = StatoChiamata.PENSA) }
            chiediRisposta(nota = true)
            return
        }
        val ultima = c.turni.lastOrNull { !it.utente }?.testo ?: return
        rispostaFinita = true
        aggiornaChiamata { it.copy(stato = StatoChiamata.PARLA) }
        voce.parla(ultima, velocita())
    }

    fun velocitaNormale() = aggiornaChiamata { it.copy(lento = false) }

    fun riascolta(testo: String) {
        voce.ferma()
        voce.parla(testo, velocita())
    }

    fun parlaParola(testo: String) {
        voce.ferma()
        voce.parla(testo, _stato.value.impostazioni.livello.velocitaVoce)
    }

    /** Riaggancia: salva i minuti e prepara il riepilogo con le correzioni. */
    fun termina() {
        timer?.cancel()
        richiesta?.cancel()
        rispostaFinita = true
        ascolto.ferma()
        voce.ferma()
        val c = _stato.value.chiamata
        val oggi = LocalDate.now()
        archivio.aggiungiSecondi(oggi, c.secondi)
        val battute = c.turni.count { it.utente }
        if (battute == 0) {
            ricarica()
            vai(Schermata.HOME)
            return
        }
        val riepilogo = Riepilogo(
            scenario = c.scenario, secondi = c.secondi, battute = battute,
            paroleDette = c.turni.filter { it.utente }.sumOf { Parlato.parole(it.testo) },
        )
        _stato.update { it.copy(schermata = Schermata.RIEPILOGO, riepilogo = riepilogo, chiamata = c.copy(stato = StatoChiamata.INATTIVO)) }
        ricarica()
        correggi()
    }

    fun correggi() {
        val r = _stato.value.riepilogo ?: return
        val c = _stato.value.chiamata
        _stato.update { it.copy(riepilogo = r.copy(caricamento = true, errore = null)) }
        viewModelScope.launch {
            try {
                val revisione = withContext(Dispatchers.IO) { motore() }.correggi(_stato.value.impostazioni.livello, c.turni)
                val oggi = LocalDate.now()
                archivio.salvaParole(Ripasso.unisci(archivio.parole(), revisione.parole, oggi))
                archivio.aggiungiSessione(SessioneSalvata(oggi, r.scenario.id, r.secondi, r.battute, revisione))
                ricarica()
                _stato.update { it.copy(riepilogo = r.copy(revisione = revisione, caricamento = false)) }
            } catch (e: ErroreIA) {
                _stato.update { it.copy(riepilogo = r.copy(caricamento = false, errore = e.message)) }
            }
        }
    }

    // ------------------------------------------------------------------ parole
    fun rispostaParola(p: ParolaRipasso, ricordata: Boolean) {
        val oggi = LocalDate.now()
        val aggiornate = archivio.parole().map { if (it.parola == p.parola) Ripasso.risposta(it, ricordata, oggi) else it }
        archivio.salvaParole(aggiornate)
        ricarica()
    }

    fun eliminaParola(p: ParolaRipasso) {
        archivio.salvaParole(archivio.parole().filterNot { it.parola == p.parola })
        ricarica()
    }

    fun cancellaTutto() {
        archivio.cancellaTutto()
        ricarica()
        vai(Schermata.BENVENUTO)
    }

    override fun onCleared() {
        ascolto.ferma()
        voce.chiudi()
    }
}
