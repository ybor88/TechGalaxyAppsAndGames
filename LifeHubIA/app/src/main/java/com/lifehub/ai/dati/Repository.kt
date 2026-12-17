// LifeHub AI — accesso unico ai dati: database, preferenze, fotografia per l'assistente. © Roberto Di Flumeri
package com.lifehub.ai.dati

import android.content.Context
import com.lifehub.ai.dominio.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

class Preferenze(context: Context) {
    private val p = context.getSharedPreferences("lifehub", Context.MODE_PRIVATE)
    private val _nome = MutableStateFlow(p.getString("nome", "") ?: "")
    val nome: StateFlow<String> = _nome

    var benvenutoFatto: Boolean
        get() = p.getBoolean("benvenuto", false)
        set(v) = p.edit().putBoolean("benvenuto", v).apply()
    var notifiche: Boolean
        get() = p.getBoolean("notifiche", true)
        set(v) = p.edit().putBoolean("notifiche", v).apply()
    var riepilogoMattino: Boolean
        get() = p.getBoolean("riepilogo", true)
        set(v) = p.edit().putBoolean("riepilogo", v).apply()
    /** Ora del riepilogo del mattino in minuti dalla mezzanotte. */
    var oraRiepilogo: Int
        get() = p.getInt("ora_riepilogo", 8 * 60)
        set(v) = p.edit().putInt("ora_riepilogo", v).apply()
    /** Ultimo istante (epoch secondi) fino a cui i promemoria sono già stati mostrati. */
    var ultimoAvviso: Long
        get() = p.getLong("ultimo_avviso", 0)
        set(v) = p.edit().putLong("ultimo_avviso", v).apply()
    var ultimoRiepilogo: Long
        get() = p.getLong("ultimo_riepilogo", 0)
        set(v) = p.edit().putLong("ultimo_riepilogo", v).apply()

    fun impostaNome(v: String) {
        p.edit().putString("nome", v.trim()).apply()
        _nome.value = v.trim()
    }

    fun azzera() {
        p.edit().clear().apply()
        _nome.value = ""
    }
}

class Repository(private val context: Context) {
    val db = LifeHubDb.get(context)
    val prefs = Preferenze(context)

    /** Dopo ogni modifica all'agenda ripianifica il prossimo promemoria. */
    private fun ripianifica() = Pianificatore.pianifica(context)

    suspend fun salvaImpegno(i: Impegno): Long {
        val r = db.impegni().salva(i)
        ripianifica()
        return if (i.id != 0L) i.id else r
    }
    suspend fun eliminaImpegno(i: Impegno) { db.impegni().elimina(i); ripianifica() }

    /** Spunta l'impegno: per quelli ricorrenti vale solo per il giorno indicato. */
    suspend fun segnaImpegno(i: Impegno, giorno: Long, fatto: Boolean) {
        salvaImpegno(i.copy(completato = fatto, giornoCompletato = if (fatto) giorno else null))
    }

    suspend fun salvaAttivita(a: Attivita) = db.attivita().salva(a)
    suspend fun eliminaAttivita(a: Attivita) = db.attivita().elimina(a)
    suspend fun segnaAttivita(a: Attivita, fatta: Boolean) =
        db.attivita().salva(a.copy(completata = fatta, completataIl = if (fatta) LocalDate.now().toEpochDay() else null))

    suspend fun salvaMovimento(m: Movimento) = db.movimenti().salva(m)
    suspend fun eliminaMovimento(m: Movimento) = db.movimenti().elimina(m)
    suspend fun salvaBudget(c: CategoriaSpesa, cent: Long) = if (cent > 0) db.movimenti().salvaBudget(Budget(c, cent)) else db.movimenti().eliminaBudget(c)

    suspend fun salvaDocumento(d: Documento) = db.documenti().salva(d)
    suspend fun eliminaDocumento(d: Documento) = db.documenti().elimina(d)

    suspend fun salvaAbitudine(a: Abitudine) = db.salute().salvaAbitudine(a)
    suspend fun eliminaAbitudine(a: Abitudine) { db.salute().eliminaRegistro(a.id); db.salute().eliminaAbitudine(a) }
    suspend fun registra(a: Abitudine, giorno: LocalDate, valore: Int) = db.salute().registra(RegistroAbitudine(a.id, giorno.toEpochDay(), valore.coerceAtLeast(0)))
    suspend fun salvaAllenamento(a: Allenamento) = db.salute().salvaAllenamento(a)
    suspend fun eliminaAllenamento(a: Allenamento) = db.salute().eliminaAllenamento(a)

    suspend fun salvaObiettivo(o: Obiettivo) = db.obiettivi().salva(o)
    suspend fun eliminaObiettivo(o: Obiettivo) = db.obiettivi().elimina(o)

    suspend fun aggiungiMessaggio(m: Messaggio) = db.messaggi().aggiungi(m)
    suspend fun svuotaChat() = db.messaggi().svuota()

    /** Tutti i dati in un colpo: per l'assistente, i suggerimenti e le notifiche. */
    suspend fun istantanea(oggi: LocalDate = LocalDate.now()) = Istantanea(
        oggi = oggi,
        nome = prefs.nome.value,
        impegni = db.impegni().elenco(),
        attivita = db.attivita().elenco(),
        movimenti = db.movimenti().elenco(),
        budget = db.movimenti().elencoBudget(),
        documenti = db.documenti().elenco(),
        abitudini = db.salute().elencoAbitudini(),
        registro = db.salute().elencoRegistro(),
        allenamenti = db.salute().elencoAllenamenti(),
        obiettivi = db.obiettivi().elenco(),
    )

    /** Esegue l'azione capita dall'assistente e restituisce la risposta da mostrare in chat. */
    suspend fun eseguiRichiesta(testo: String, oggi: LocalDate = LocalDate.now()): String {
        val intento = Assistente.capisci(testo, oggi)
        val prima = istantanea(oggi)
        when (intento) {
            is Intento.NuovoImpegno -> salvaImpegno(Impegno(titolo = intento.titolo, giorno = intento.giorno.toEpochDay(), minuti = intento.minuti,
                categoria = categoriaImpegno(intento.titolo)))
            is Intento.NuovaAttivita -> salvaAttivita(Attivita(titolo = intento.titolo, scadenza = intento.scadenza?.toEpochDay(), priorita = intento.priorita))
            is Intento.NuovoMovimento -> salvaMovimento(Movimento(tipo = intento.tipo, importoCent = intento.cent, categoria = intento.categoria,
                descrizione = intento.descrizione, giorno = intento.giorno.toEpochDay()))
            else -> Unit
        }
        return Assistente.rispondi(intento, prima)
    }

    private fun categoriaImpegno(titolo: String): CategoriaImpegno {
        val n = LinguaggioIt.normalizza(titolo)
        return when {
            Regex("riunion|call|meeting|cliente|report|colloquio|ufficio|lavoro|progetto|client|interview|office|work|project").containsMatchIn(n) -> CategoriaImpegno.LAVORO
            Regex("medic|dentist|visita|palestra|allenament|corsa|yoga|analisi|doctor|gym|workout|run|check-?up").containsMatchIn(n) -> CategoriaImpegno.SALUTE
            Regex("mamma|papa|figli|famiglia|nonn|compleanno|bambin|mum|mom|dad|kids|family|grand|birthday").containsMatchIn(n) -> CategoriaImpegno.FAMIGLIA
            Regex("lezione|esame|corso|studio|scuola|universita|lesson|exam|course|study|school|university|class").containsMatchIn(n) -> CategoriaImpegno.STUDIO
            else -> CategoriaImpegno.PERSONALE
        }
    }

    /** Sostituisce tutti i dati con quelli di esempio (fittizi) per provare l'app. */
    suspend fun caricaEsempi(oggi: LocalDate = LocalDate.now()) {
        val e = Esempi.genera(oggi)
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            db.clearAllTables()
        }
        e.impegni.forEach { db.impegni().salva(it) }
        e.attivita.forEach { db.attivita().salva(it) }
        e.movimenti.forEach { db.movimenti().salva(it) }
        e.budget.forEach { db.movimenti().salvaBudget(it) }
        e.documenti.forEach { db.documenti().salva(it) }
        e.abitudini.forEach { db.salute().salvaAbitudine(it) }
        e.registro.forEach { db.salute().registra(it) }
        e.allenamenti.forEach { db.salute().salvaAllenamento(it) }
        e.obiettivi.forEach { db.obiettivi().salva(it) }
        ripianifica()
    }

    suspend fun cancellaTutto() {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { db.clearAllTables() }
        prefs.azzera()
        Pianificatore.pianifica(context)
    }

    companion object {
        @Volatile private var istanza: Repository? = null
        fun get(context: Context): Repository = istanza ?: synchronized(this) {
            istanza ?: Repository(context.applicationContext).also { istanza = it }
        }
    }
}
