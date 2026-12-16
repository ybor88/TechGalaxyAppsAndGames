// CookForge — stato dell'app e azioni (ricerca, IA, community, account). © Roberto Di Flumeri
package com.cookforge.app.ui

import com.cookforge.app.i18n.tr
import android.app.Application
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cookforge.app.dati.Api
import com.cookforge.app.dati.Archivio
import com.cookforge.app.dati.AutoreProfilo
import com.cookforge.app.dati.Bozza
import com.cookforge.app.dati.Commento
import com.cookforge.app.dati.ErroreApi
import com.cookforge.app.dati.Lettore
import com.cookforge.app.dati.ListaIngredienti
import com.cookforge.app.dati.Prodotto
import com.cookforge.app.dati.Ricetta
import com.cookforge.app.dati.RicettaWeb
import com.cookforge.app.dati.Utente
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

enum class Scheda { ESPLORA, CERCA, PROFILO }

sealed interface Pagina {
    data object Schede : Pagina
    data class Dettaglio(val id: Int) : Pagina
    data class Web(val ricetta: RicettaWeb) : Pagina
    data object AnteprimaIa : Pagina
    data object Editor : Pagina
    data class Autore(val id: Int) : Pagina
    data object Accesso : Pagina
}

class CookViewModel(app: Application) : AndroidViewModel(app) {
    private val archivio = Archivio(app)
    private val api = Api(archivio)

    // navigazione
    var pila by mutableStateOf(listOf<Pagina>(Pagina.Schede)); private set
    var scheda by mutableStateOf(Scheda.ESPLORA)
    val pagina get() = pila.last()
    var avviso by mutableStateOf<String?>(null); private set
    // posizione delle liste: tornando da una ricetta si riparte da dove eri
    val listaEsplora = LazyListState()
    val listaCerca = LazyListState()

    var utente by mutableStateOf(archivio.utente()); private set

    // Esplora
    var settimana by mutableStateOf(emptyList<Ricetta>()); private set
    var recenti by mutableStateOf(emptyList<Ricetta>()); private set
    var caricaHome by mutableStateOf(false); private set
    var erroreHome by mutableStateOf<String?>(null); private set
    var testoRicerca by mutableStateOf("")
    var risultatiTesto by mutableStateOf<List<Ricetta>?>(null); private set

    // Cerca per ingredienti
    var ingredienti by mutableStateOf(archivio.ingredienti()); private set
    var preferenze by mutableStateOf(emptyList<String>())
    var community by mutableStateOf<List<Ricetta>?>(null); private set
    var web by mutableStateOf<List<RicettaWeb>?>(null); private set
    var linkGoogle by mutableStateOf(""); private set
    var cercando by mutableStateOf(false); private set
    var erroreRicerca by mutableStateOf<String?>(null); private set
    var iaInCorso by mutableStateOf(false); private set
    var fotoInCorso by mutableStateOf(false); private set
    var prodotto by mutableStateOf<Prodotto?>(null)
    var bozzaIa by mutableStateOf<Bozza?>(null); private set

    // Dettaglio
    var ricetta by mutableStateOf<Ricetta?>(null); private set
    var commenti by mutableStateOf(emptyList<Commento>()); private set
    var caricaRicetta by mutableStateOf(false); private set
    var erroreRicetta by mutableStateOf<String?>(null); private set

    // Editor
    var bozza by mutableStateOf(Bozza())
    var fotoNuova by mutableStateOf<ByteArray?>(null)
    var pubblicando by mutableStateOf(false); private set

    // Profilo e autore
    var mie by mutableStateOf<List<Ricetta>?>(null); private set
    var preferite by mutableStateOf<List<Ricetta>?>(null); private set
    var erroreMie by mutableStateOf<String?>(null); private set
    var autore by mutableStateOf<AutoreProfilo?>(null); private set
    var accessoInCorso by mutableStateOf(false); private set
    var erroreAccesso by mutableStateOf<String?>(null)

    /** Azione da completare dopo l'accesso (es. "metti like"). */
    private var dopoAccesso: (() -> Unit)? = null

    init { caricaHome() }

    // ---------- Navigazione ----------

    fun apri(p: Pagina) {
        pila = pila + p
        when (p) {
            is Pagina.Dettaglio -> caricaRicetta(p.id)
            is Pagina.Autore -> caricaAutore(p.id)
            else -> Unit
        }
    }

    fun indietro(): Boolean {
        if (pila.size <= 1) return false
        pila = pila.dropLast(1)
        // tornando a una ricetta già aperta prima, la ricarico
        (pila.last() as? Pagina.Dettaglio)?.let { if (ricetta?.id != it.id) caricaRicetta(it.id) }
        return true
    }

    fun vaiAScheda(s: Scheda) {
        pila = listOf(Pagina.Schede)
        scheda = s
        if (s == Scheda.PROFILO && utente != null) caricaMie()
    }

    fun mostra(msg: String) { avviso = msg }
    fun avvisoLetto() { avviso = null }

    private fun conAccesso(azione: () -> Unit) {
        if (utente != null) azione() else {
            dopoAccesso = azione
            erroreAccesso = null
            apri(Pagina.Accesso)
        }
    }

    private fun gestisci(e: Throwable, mostraAvviso: Boolean = true): String {
        val msg = e.message ?: tr("Something went wrong.", "Qualcosa non ha funzionato.")
        if (e is ErroreApi && e.serveAccesso) {
            utente = null
        }
        if (mostraAvviso) avviso = msg
        return msg
    }

    // ---------- Esplora ----------

    fun caricaHome() {
        caricaHome = true; erroreHome = null
        viewModelScope.launch {
            runCatching { api.home() }
                .onSuccess { (s, r) -> settimana = s; recenti = r }
                .onFailure { erroreHome = gestisci(it, false) }
            caricaHome = false
        }
    }

    fun cercaTesto() {
        val t = testoRicerca.trim()
        if (t.isEmpty()) { risultatiTesto = null; return }
        viewModelScope.launch {
            runCatching { api.cerca(testo = t) }.onSuccess { risultatiTesto = it }.onFailure { gestisci(it) }
        }
    }

    fun cercaTag(tag: String) {
        testoRicerca = tag
        viewModelScope.launch {
            runCatching { api.cerca(tag = tag) }.onSuccess { risultatiTesto = it }.onFailure { gestisci(it) }
        }
    }

    fun chiudiRicercaTesto() { testoRicerca = ""; risultatiTesto = null }

    // ---------- Ingredienti ----------

    fun aggiungiIngredienti(testo: String) {
        aggiorna(ListaIngredienti.aggiungi(ingredienti, ListaIngredienti.dividi(testo)))
    }

    fun togliIngrediente(i: String) = aggiorna(ingredienti - i)

    fun svuotaIngredienti() {
        aggiorna(emptyList()); community = null; web = null; bozzaIa = null
    }

    private fun aggiorna(lista: List<String>) {
        ingredienti = lista
        archivio.salvaIngredienti(lista)
    }

    fun cercaPerIngredienti() {
        if (ingredienti.isEmpty()) { avviso = tr("Add at least one ingredient.", "Aggiungi almeno un ingrediente."); return }
        cercando = true; erroreRicerca = null
        viewModelScope.launch {
            val c = async { runCatching { api.cerca(ingredienti = ingredienti) } }
            val w = async { runCatching { api.web(ingredienti) } }
            c.await().onSuccess { community = it }.onFailure { erroreRicerca = gestisci(it, false); community = emptyList() }
            w.await().onSuccess { (lista, g) -> web = lista; linkGoogle = g }.onFailure { web = emptyList() }
            cercando = false
        }
    }

    fun creaConIa() {
        if (ingredienti.isEmpty()) { avviso = tr("Add at least one ingredient.", "Aggiungi almeno un ingrediente."); return }
        iaInCorso = true
        viewModelScope.launch {
            runCatching { api.ricettaIa(ingredienti, preferenze, "") }
                .onSuccess { bozzaIa = it; apri(Pagina.AnteprimaIa) }
                .onFailure { gestisci(it) }
            iaInCorso = false
        }
    }

    fun ingredientiDaFoto(jpeg: ByteArray) {
        fotoInCorso = true
        viewModelScope.launch {
            runCatching { api.ingredientiDaFoto(jpeg) }
                .onSuccess {
                    if (it.isEmpty()) avviso = tr("I did not recognise any ingredients: try with more light or closer.", "Non ho riconosciuto ingredienti: prova con più luce o più da vicino.")
                    else { aggiorna(ListaIngredienti.aggiungi(ingredienti, it)); avviso = tr("Found: ${it.joinToString(", ")}. Fix the list if needed.", "Trovati: ${it.joinToString(", ")}. Correggi la lista se serve.") }
                }
                .onFailure { gestisci(it) }
            fotoInCorso = false
        }
    }

    fun codiceLetto(codice: String) {
        viewModelScope.launch {
            runCatching { api.codiceABarre(codice) }.onSuccess { prodotto = it }.onFailure { gestisci(it) }
        }
    }

    fun aggiungiProdotto(nome: String) {
        aggiorna(ListaIngredienti.aggiungi(ingredienti, listOf(nome)))
        prodotto = null
        cercaPerIngredienti()
    }

    // ---------- Ricetta ----------

    fun caricaRicetta(id: Int) {
        if (ricetta?.id != id) ricetta = null
        caricaRicetta = true; erroreRicetta = null
        viewModelScope.launch {
            runCatching { api.ricetta(id) }
                .onSuccess { (r, c) -> ricetta = r; commenti = c }
                .onFailure { erroreRicetta = gestisci(it, false) }
            caricaRicetta = false
        }
    }

    fun piace() = conAccesso {
        val r = ricetta ?: return@conAccesso
        viewModelScope.launch {
            runCatching { api.interruttore(r.id, "like") }
                .onSuccess { (on, n) -> ricetta = r.copy(piace = on, like = n); aggiornaListe(r.id) { it.copy(piace = on, like = n) } }
                .onFailure { gestisci(it) }
        }
    }

    fun preferita() = conAccesso {
        val r = ricetta ?: return@conAccesso
        viewModelScope.launch {
            runCatching { api.interruttore(r.id, "favorite") }
                .onSuccess { (on, _) ->
                    ricetta = r.copy(preferita = on)
                    avviso = if (on) tr("Saved to favourites.", "Salvata nei preferiti.") else tr("Removed from favourites.", "Tolta dai preferiti.")
                    preferite = null
                }
                .onFailure { gestisci(it) }
        }
    }

    fun cucinata() = conAccesso {
        val r = ricetta ?: return@conAccesso
        viewModelScope.launch {
            runCatching { api.cucinata(r.id) }
                .onSuccess { (n, msg) -> ricetta = r.copy(cucinata = n, cucinataOggi = true); avviso = msg }
                .onFailure { gestisci(it) }
        }
    }

    fun commenta(testo: String, fatto: () -> Unit) = conAccesso {
        val r = ricetta ?: return@conAccesso
        viewModelScope.launch {
            runCatching { api.commenta(r.id, testo) }
                .onSuccess { commenti = it; ricetta = r.copy(commenti = it.size); fatto() }
                .onFailure { gestisci(it) }
        }
    }

    fun eliminaCommento(c: Commento) {
        viewModelScope.launch {
            runCatching { api.eliminaCommento(c.id) }
                .onSuccess { commenti = commenti - c; ricetta = ricetta?.copy(commenti = commenti.size) }
                .onFailure { gestisci(it) }
        }
    }

    fun eliminaRicetta() {
        val r = ricetta ?: return
        viewModelScope.launch {
            runCatching { api.elimina(r.id) }
                .onSuccess {
                    avviso = tr("Recipe deleted.", "Ricetta eliminata.")
                    mie = mie?.filter { it.id != r.id }
                    settimana = settimana.filter { it.id != r.id }; recenti = recenti.filter { it.id != r.id }
                    indietro()
                }
                .onFailure { gestisci(it) }
        }
    }

    private fun aggiornaListe(id: Int, f: (Ricetta) -> Ricetta) {
        settimana = settimana.map { if (it.id == id) f(it) else it }
        recenti = recenti.map { if (it.id == id) f(it) else it }
        community = community?.map { if (it.id == id) f(it) else it }
    }

    // ---------- Scrittura ----------

    fun nuovaRicetta() = conAccesso {
        bozza = Bozza(); fotoNuova = null
        apri(Pagina.Editor)
    }

    fun modifica(r: Ricetta) {
        bozza = Lettore.bozzaDa(r); fotoNuova = null
        apri(Pagina.Editor)
    }

    /** La ricetta dell'IA diventa una bozza da rivedere e pubblicare come propria (resta "nata con l'IA"). */
    fun usaBozzaIa() = conAccesso {
        bozza = bozzaIa ?: return@conAccesso
        fotoNuova = null
        apri(Pagina.Editor)
    }

    /** Ricetta del web: si riscrive con parole proprie e resta indicata la fonte d'ispirazione. */
    fun ispiratiA(w: RicettaWeb) = conAccesso {
        bozza = Bozza(
            titolo = "", ingredienti = w.ingredienti.ifEmpty { listOf(com.cookforge.app.dati.Ingrediente("")) },
            passaggi = listOf(""), fonteNome = w.fonteNome, fonteUrl = w.fonteUrl,
        )
        fotoNuova = null
        apri(Pagina.Editor)
    }

    fun pubblica() {
        val b = bozza
        when {
            b.titolo.trim().length < 3 -> { avviso = tr("Give the recipe a title.", "Dai un titolo alla ricetta."); return }
            b.ingredienti.none { it.nome.isNotBlank() } -> { avviso = tr("Add at least one ingredient.", "Aggiungi almeno un ingrediente."); return }
            b.passaggi.none { it.isNotBlank() } -> { avviso = tr("Write at least one step.", "Scrivi almeno un passaggio."); return }
        }
        pubblicando = true
        viewModelScope.launch {
            runCatching { api.pubblica(b, fotoNuova) }
                .onSuccess { r ->
                    avviso = if (b.id == null) tr("Recipe published! Now the whole community can see it.", "Ricetta pubblicata! Ora la vede tutta la community.") else tr("Recipe updated.", "Ricetta aggiornata.")
                    mie = null
                    caricaHome()
                    // al posto dell'editor (e dell'anteprima IA) si apre la ricetta pubblicata
                    pila = pila.filterNot { it is Pagina.Editor || it is Pagina.AnteprimaIa || (it is Pagina.Dettaglio && it.id == r.id) }
                    apri(Pagina.Dettaglio(r.id))
                }
                .onFailure { gestisci(it) }
            pubblicando = false
        }
    }

    // ---------- Account ----------

    fun accedi(email: String, password: String) = account { api.accedi(email, password) }

    fun registrati(nome: String, email: String, password: String) = account { api.registrati(nome, email, password) }

    private fun account(azione: suspend () -> Utente) {
        accessoInCorso = true; erroreAccesso = null
        viewModelScope.launch {
            runCatching { azione() }
                .onSuccess {
                    utente = it
                    avviso = tr("Hi ${it.nome}!", "Ciao ${it.nome}!")
                    if (pagina == Pagina.Accesso) pila = pila.dropLast(1)
                    caricaHome()
                    (pagina as? Pagina.Dettaglio)?.let { p -> caricaRicetta(p.id) }
                    dopoAccesso?.invoke(); dopoAccesso = null
                    if (pagina == Pagina.Schede && scheda == Scheda.PROFILO) caricaMie()
                }
                .onFailure { erroreAccesso = it.message }
            accessoInCorso = false
        }
    }

    fun esci() {
        viewModelScope.launch {
            api.esci()
            utente = null; mie = null; preferite = null
            caricaHome()
        }
    }

    fun caricaMie() {
        if (utente == null) return
        viewModelScope.launch {
            erroreMie = null
            runCatching { api.mie() }.onSuccess { (m, p) -> mie = m; preferite = p }.onFailure { erroreMie = gestisci(it, false) }
        }
    }

    fun caricaAutore(id: Int) {
        autore = null
        viewModelScope.launch {
            runCatching { api.autore(id) }.onSuccess { autore = it }.onFailure { gestisci(it); indietro() }
        }
    }
}
