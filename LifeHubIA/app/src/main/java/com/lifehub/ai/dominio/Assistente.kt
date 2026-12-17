// LifeHub AI — assistente: capisce richieste in italiano, crea impegni/attività/spese e risponde con i tuoi dati.
// Funziona interamente sul telefono, senza Internet. © Roberto Di Flumeri
package com.lifehub.ai.dominio

import com.lifehub.ai.i18n.L10n
import java.time.LocalDate
import java.time.YearMonth
import com.lifehub.ai.i18n.tr

sealed interface Intento {
    data class NuovoImpegno(val titolo: String, val giorno: LocalDate, val minuti: Int?) : Intento
    data class NuovaAttivita(val titolo: String, val scadenza: LocalDate?, val priorita: Priorita) : Intento
    data class NuovoMovimento(val tipo: TipoMovimento, val cent: Long, val categoria: CategoriaSpesa, val descrizione: String, val giorno: LocalDate) : Intento
    data class Agenda(val giorno: LocalDate) : Intento
    data object AgendaSettimana : Intento
    data object Scadenze : Intento
    data class Spese(val categoria: CategoriaSpesa?, val mese: YearMonth) : Intento
    data object Saldo : Intento
    data object DaFare : Intento
    data object Consigli : Intento
    data object Salute : Intento
    data object Obiettivi : Intento
    data object Riepilogo : Intento
    data object Aiuto : Intento
    data object Saluto : Intento
    data object Grazie : Intento
    data class NonCapito(val testo: String) : Intento
}

object Assistente {

    val esempi: List<String> get() = if (!L10n.isIt) listOf(
        "What do I have today?",
        "Meeting tomorrow at 10",
        "I spent 35 euros at the supermarket",
        "Which documents are expiring?",
        "How can I save?",
        "Remind me to pay the bill on Friday",
        "How much did I spend this month?",
        "What do I have to do?",
    ) else listOf(
        "Cosa ho in agenda oggi?",
        "Riunione domani alle 10",
        "Ho speso 35 euro al supermercato",
        "Quali documenti scadono?",
        "Come posso risparmiare?",
        "Ricordami di pagare la bolletta venerdì",
        "Quanto ho speso questo mese?",
        "Cosa devo fare?",
    )

    private fun ha(n: String, vararg parole: String) = parole.any { Regex("\\b$it").containsMatchIn(n) }

    fun capisci(testo: String, oggi: LocalDate): Intento {
        // in inglese le parole chiave diventano quelle che il motore italiano capisce (LinguaggioEn)
        val t = if (L10n.isIt) testo.trim() else LinguaggioEn.inItaliano(testo.trim())
        val n = LinguaggioIt.normalizza(t).replace(Regex("[?!]+"), " ").trim()
        if (n.isEmpty()) return Intento.Aiuto
        val parole = n.split(Regex("\\s+")).size

        if (parole <= 3 && ha(n, "ciao", "buongiorno", "buonasera", "salve", "hey", "ehi", "hola")) return Intento.Saluto
        if (ha(n, "grazie", "perfetto", "ottimo", "fantastico") && parole <= 4) return Intento.Grazie
        if (ha(n, "aiuto", "cosa sai fare", "cosa puoi fare", "come funzion", "help", "comandi")) return Intento.Aiuto

        // ---- Movimenti di denaro ----
        val speso = ha(n, "ho speso", "speso", "spesi", "ho pagato", "pagato", "aggiungi (una )?spesa", "nuova spesa", "uscita di", "ho comprato", "comprato")
        val entrata = ha(n, "ho ricevuto", "ricevuto", "incassato", "ho guadagnato", "guadagnato", "entrata di", "nuova entrata", "aggiungi (una )?entrata", "mi hanno pagato", "stipendio di", "accredito")
        if ((speso || entrata) && !n.startsWith("quanto")) {
            val imp = LinguaggioIt.estraiImporto(t, almenoNumero = true)
            if (imp != null) {
                val senzaImporto = LinguaggioIt.pulisci(t, listOf(imp.second))
                val dt = LinguaggioIt.estraiDataOra(senzaImporto, oggi)
                var descr = dt.resto.replace(Regex("(?i)\\b(ho speso|ho pagato|spesi|speso|pagato|ho ricevuto|ricevuto|incassato|ho guadagnato|guadagnato|ho comprato|comprato|aggiungi|una|nuova|spesa di|spesa|entrata di|entrata|uscita di|mi hanno pagato|accredito)\\b"), " ")
                descr = LinguaggioIt.pulisci(descr.replace(Regex("(?i)^\\s*(per|al|allo|alla|ai|in|da|dal|dalla|di)\\s+"), ""), emptyList())
                    .replace(Regex("(?i)^(per|al|allo|alla|ai|in|da|dal|dalla|di)\\s+"), "").trim()
                    .replace(LinguaggioEn.preposizioniIniziali, "").trim()
                val tipo = if (entrata && !speso) TipoMovimento.ENTRATA else TipoMovimento.USCITA
                val cat = if (tipo == TipoMovimento.ENTRATA) (if (ha(n, "stipendio", "busta paga")) CategoriaSpesa.STIPENDIO else CategoriaSpesa.ENTRATE_EXTRA) else LinguaggioIt.categoriaSpesa(t)
                val d = descr.ifBlank { cat.etichetta }.replaceFirstChar { it.uppercase() }
                return Intento.NuovoMovimento(tipo, imp.first, cat, d, dt.giorno ?: oggi)
            }
        }

        // ---- Domande (prima delle creazioni: "cosa ho domani" non è un impegno) ----
        val domanda = n.startsWith("cosa") || n.startsWith("quali") || n.startsWith("quanto") || n.startsWith("quanti") || n.startsWith("che ") ||
            n.startsWith("come") || n.startsWith("mostra") || n.startsWith("dimmi") || n.startsWith("elenca") || n.startsWith("c'e") || n.startsWith("dove") || testo.contains("?")
        if (domanda || parole <= 3) {
            when {
                ha(n, "scaden", "scade", "documenti", "rinnov") -> return Intento.Scadenze
                ha(n, "risparmi", "consigl", "suggeri", "migliorare", "ottimizz") -> return Intento.Consigli
                ha(n, "quanto ho speso", "spese", "speso", "uscite", "spendo", "spesa") -> {
                    val cat = LinguaggioIt.categoriaSpesa(t).takeIf { it != CategoriaSpesa.ALTRO && !ha(n, "spesa$") }
                    val mese = if (ha(n, "mese scorso", "scorso mese")) YearMonth.from(oggi).minusMonths(1) else YearMonth.from(oggi)
                    return Intento.Spese(cat, mese)
                }
                ha(n, "saldo", "bilancio", "quanto mi resta", "entrate", "risparmiato", "conti", "finanz") -> return Intento.Saldo
                ha(n, "obiettiv", "traguard") -> return Intento.Obiettivi
                ha(n, "salute", "abitudin", "acqua", "passi", "allenament", "sport", "attivita fisica", "benessere") -> return Intento.Salute
                ha(n, "da fare", "devo fare", "task", "to do", "todo", "attivita", "compiti", "progett") -> return Intento.DaFare
                ha(n, "riepilogo", "giornata", "situazione", "panoramica") -> return Intento.Riepilogo
                ha(n, "settimana") && ha(n, "agenda", "impegni", "appuntamenti", "cosa ho", "programma") -> return Intento.AgendaSettimana
                ha(n, "agenda", "impegni", "appuntament", "cosa ho", "programma", "calendario", "riunion", "sono liber", "ho tempo") -> {
                    val g = LinguaggioIt.estraiDataOra(t, oggi).giorno ?: oggi
                    return Intento.Agenda(g)
                }
            }
        }

        // ---- Creazioni ----
        val creaVerbo = Regex("^(?:per favore\\s+)?(aggiungi|crea|segna|segnami|inserisci|metti|programma|fissa|annota|nuov[oa]|ricordami|promemoria|devo|ricorda(?:mi)?)\\b").find(n)
        val dt = LinguaggioIt.estraiDataOra(t, oggi)
        val parolaImpegno = ha(n, "riunion", "appuntament", "impegno", "evento", "visita", "cena", "pranzo", "incontro", "call", "meeting", "colloquio", "dentista", "medico", "palestra", "allenamento", "lezione", "festa", "compleanno", "volo", "treno",
            "appointment", "dinner", "lunch", "visit", "party", "birthday", "flight", "train", "class", "lesson", "doctor", "dentist", "gym", "workout", "interview", "conference")
        val parolaAttivita = ha(n, "attivita", "task", "to-do", "todo", "da fare", "compito")
        if (creaVerbo != null || dt.giorno != null || dt.minuti != null || parolaImpegno || parolaAttivita) {
            var titolo = dt.resto
            titolo = titolo.replace(Regex("(?i)^(?:per favore\\s+)?(aggiungi|crea|segna|segnami|inserisci|metti|programma|fissa|annota|nuov[oa]|ricordami|ricorda(?:mi)?|promemoria|devo)\\b\\s*"), "")
            titolo = titolo.replace(Regex("(?i)^(un|una|uno|l'|il|la|lo|di|che|in agenda|un'?)\\s*"), "")
            titolo = titolo.replace(Regex("(?i)^(attivita|attività|task|to-?do|impegno|evento|promemoria)\\s*(:|di|per)?\\s*"), "")
            titolo = titolo.replace(Regex("(?i)\\s+(in agenda|nel calendario|tra le attivit[aà]|alle attivit[aà])$"), "")
            titolo = LinguaggioIt.pulisci(titolo, emptyList())
            titolo = titolo.replace(LinguaggioEn.preposizioniIniziali, "")
                .replace(Regex("(?i)\\s+(on|at|by|for|the|to|in)$"), "").trim()
            val prio = when {
                ha(n, "urgente", "importante", "priorita alta", "subito", "assolutamente") -> Priorita.ALTA
                ha(n, "quando (puoi|posso|riesco)", "priorita bassa", "con calma", "prima o poi") -> Priorita.BASSA
                else -> Priorita.MEDIA
            }
            titolo = titolo.replace(Regex("(?i)\\b(urgente|importante|priorit[aà] (alta|bassa)|con calma|prima o poi)\\b"), "").replace(Regex("\\s+"), " ").trim().trim(',', '.', '-')
            if (titolo.isBlank()) return Intento.NonCapito(testo)
            titolo = titolo.replaceFirstChar { it.uppercase() }
            val isImpegno = !parolaAttivita && (dt.minuti != null || parolaImpegno)
            return if (isImpegno) Intento.NuovoImpegno(titolo, dt.giorno ?: oggi, dt.minuti)
            else Intento.NuovaAttivita(titolo, dt.giorno, prio)
        }
        return Intento.NonCapito(testo)
    }

    // ---------------- Risposte ----------------

    fun rispondi(i: Intento, s: Istantanea): String {
        val oggi = s.oggi
        return when (i) {
            is Intento.Saluto -> "${Formati.saluto(java.time.LocalTime.now().hour)}${if (s.nome.isNotBlank()) " ${s.nome}" else ""}! " + tr("How can I help you today? I can tell you what's on your agenda, record an expense or remind you of a deadline.", "Come posso aiutarti oggi? Posso dirti cosa hai in agenda, segnare una spesa o ricordarti una scadenza.")
            is Intento.Grazie -> tr("You're welcome! I'm here whenever you need me. 😊", "Figurati! Sono qui quando ti serve. 😊")
            is Intento.Aiuto -> tr("Here's what I can do:\n", "Ecco cosa posso fare:\n") +
                tr("• Agenda: \"Meeting tomorrow at 10\", \"What do I have on Friday?\"\n", "• Agenda: \"Riunione domani alle 10\", \"Cosa ho venerdì?\"\n") +
                tr("• Tasks: \"Remind me to call the accountant\", \"What do I have to do?\"\n", "• Attività: \"Ricordami di chiamare il commercialista\", \"Cosa devo fare?\"\n") +
                tr("• Finances: \"I spent 25 euros on fuel\", \"How much did I spend this month?\", \"How can I save?\"\n", "• Finanze: \"Ho speso 25 euro di benzina\", \"Quanto ho speso questo mese?\", \"Come posso risparmiare?\"\n") +
                tr("• Documents: \"Which documents are expiring?\"\n", "• Documenti: \"Quali documenti scadono?\"\n") +
                tr("• Health and goals: \"How is my health?\", \"How are my goals going?\"\n", "• Salute e obiettivi: \"Come va la salute?\", \"A che punto sono i miei obiettivi?\"\n") +
                tr("Everything stays on your phone.", "Tutto resta sul tuo telefono.")
            is Intento.Agenda -> agenda(i.giorno, s)
            is Intento.AgendaSettimana -> {
                val righe = (0..6).mapNotNull { d ->
                    val g = oggi.plusDays(d.toLong())
                    val l = Ricorrenze.delGiorno(s.impegni, g)
                    if (l.isEmpty()) null else "• ${Formati.relativo(g, oggi).replaceFirstChar { it.uppercase() }}: " + l.joinToString(", ") { (if (it.minuti != null) Formati.ora(it.minuti) + " " else "") + it.titolo }
                }
                if (righe.isEmpty()) tr("You have nothing scheduled in the next 7 days. A free week! 🎉", "Nei prossimi 7 giorni non hai impegni in agenda. Settimana libera! 🎉") else tr("Your next 7 days:\n", "I tuoi prossimi 7 giorni:\n") + righe.joinToString("\n")
            }
            is Intento.Scadenze -> {
                val l = Scadenze.daGestire(s.documenti, oggi)
                val prossimi = s.documenti.filter { Scadenze.stato(it, oggi) == StatoScadenza.VALIDO }.sortedBy { it.scadenza }.take(2)
                when {
                    l.isNotEmpty() -> tr("Documents to handle:\n", "Documenti da gestire:\n") + l.joinToString("\n") { "• ${it.nome}: ${Scadenze.descrizione(it, oggi)}" } +
                        if (prossimi.isNotEmpty()) tr("\nLater on: ", "\nPiù avanti: ") + prossimi.joinToString(", ") { "${it.nome} (${Formati.relativo(LocalDate.ofEpochDay(it.scadenza!!), oggi)})" } else ""
                    s.documenti.isEmpty() -> tr("You haven't added any documents yet. Add your ID card, driving licence, insurance and bills from the Documents section: I'll warn you before they expire.", "Non hai ancora inserito documenti. Aggiungi carta d'identità, patente, assicurazione e bollette dalla sezione Documenti: ti avviserò prima che scadano.")
                    else -> tr("No documents expiring. 👍", "Nessun documento in scadenza. 👍") + if (prossimi.isNotEmpty()) tr(" The next one is ${prossimi.first().nome}, ${Scadenze.descrizione(prossimi.first(), oggi)}.", " Il prossimo è ${prossimi.first().nome}, ${Scadenze.descrizione(prossimi.first(), oggi)}.") else ""
                }
            }
            is Intento.Spese -> {
                val nomeMese = if (i.mese == YearMonth.from(oggi)) tr("this month", "questo mese") else tr("in ${Formati.mesi[i.mese.monthValue - 1]}", "a ${Formati.mesi[i.mese.monthValue - 1]}")
                if (i.categoria != null) {
                    val tot = Report.spesoCategoria(s.movimenti, i.mese, i.categoria)
                    val b = s.budget.firstOrNull { it.categoria == i.categoria }
                    tr("On ${i.categoria.etichetta.lowercase()} you spent ${Formati.euro(tot)} $nomeMese.", "Per ${i.categoria.etichetta.lowercase()} hai speso ${Formati.euro(tot)} $nomeMese.") + if (b != null) tr(" The budget is ${Formati.euro(b.limiteCent, true)}: ", " Il budget è ${Formati.euro(b.limiteCent, true)}: ") + (if (tot > b.limiteCent) tr("you've gone over it.", "l'hai superato.") else tr("you have ${Formati.euro(b.limiteCent - tot)} left.", "ti restano ${Formati.euro(b.limiteCent - tot)}.")) else ""
                } else {
                    val tot = Report.totali(s.movimenti, i.mese)
                    val cat = Report.spesePerCategoria(s.movimenti, i.mese).take(3)
                    if (tot.usciteCent == 0L) tr("You haven't recorded any expenses $nomeMese. Tell me for example \"I spent 20 euros on fuel\".", "Non hai registrato spese $nomeMese. Dimmi per esempio \"ho speso 20 euro di benzina\".")
                    else tr("$nomeMese you spent ${Formati.euro(tot.usciteCent)}.", "$nomeMese hai speso ${Formati.euro(tot.usciteCent)}.").replaceFirstChar { it.uppercase() } +
                        tr("\nMain items: ", "\nLe voci principali: ") + cat.joinToString(", ") { "${it.first.etichetta} ${Formati.euro(it.second, true)}" } + "."
                }
            }
            is Intento.Saldo -> {
                val t = Report.totali(s.movimenti, YearMonth.from(oggi))
                if (t.entrateCent == 0L && t.usciteCent == 0L) tr("No transactions this month yet.", "Questo mese non ci sono ancora movimenti.")
                else tr("This month: income ${Formati.euro(t.entrateCent)}, expenses ${Formati.euro(t.usciteCent)}, balance ${Formati.euro(t.saldoCent)}.", "Questo mese: entrate ${Formati.euro(t.entrateCent)}, uscite ${Formati.euro(t.usciteCent)}, saldo ${Formati.euro(t.saldoCent)}.") +
                    if (t.entrateCent > 0) tr(" You're putting aside ${t.risparmioPerc}% of your income.", " Stai mettendo da parte il ${t.risparmioPerc}% delle entrate.") + (if (t.risparmioPerc >= 20) tr(" Great! 💪", " Ottimo! 💪") else tr(" A good target is 20%.", " Un buon obiettivo è il 20%.")) else ""
            }
            is Intento.DaFare -> {
                val l = Report.daFare(s.attivita, oggi)
                if (l.isEmpty()) tr("You have no tasks to do. All done! ✅", "Non hai attività da fare. Tutto completato! ✅")
                else tr("You have ${l.size} ${if (l.size == 1) "task" else "tasks"} to do:\n", "Hai ${l.size} ${if (l.size == 1) "attività" else "attività"} da fare:\n") + l.take(6).joinToString("\n") { a ->
                    "• ${a.titolo}" + (a.scadenza?.let { val d = LocalDate.ofEpochDay(it); if (d.isBefore(oggi)) tr(" (overdue, was ${Formati.relativo(d, oggi)})", " (in ritardo, era ${Formati.relativo(d, oggi)})") else " (${Formati.relativo(d, oggi)})" } ?: "") + if (a.priorita == Priorita.ALTA) " ❗" else ""
                } + if (l.size > 6) tr("\n…and ${l.size - 6} more.", "\n…e altre ${l.size - 6}.") else ""
            }
            is Intento.Consigli -> {
                val l = Suggerimenti.tutti(s).take(3)
                tr("Here are my tips:\n", "Ecco i miei consigli:\n") + l.joinToString("\n") { "• ${it.titolo}: ${it.testo}" }
            }
            is Intento.Salute -> {
                val min = Report.minutiAllenamentoSettimana(s.allenamenti, oggi)
                val ab = s.abitudini.joinToString("\n") { a -> tr("• ${a.nome}: ${Abitudini.valore(s.registro, a.id, oggi)}/${a.obiettivo} ${a.unita} today", "• ${a.nome}: ${Abitudini.valore(s.registro, a.id, oggi)}/${a.obiettivo} ${a.unita} oggi") + Abitudini.serie(a, s.registro, oggi).let { if (it >= 2) tr(" (🔥 $it days in a row)", " (🔥 $it giorni di fila)") else "" } }
                tr("Physical activity in the last 7 days: $min minutes out of the recommended 150.", "Attività fisica negli ultimi 7 giorni: $min minuti su 150 consigliati.") + (if (ab.isNotEmpty()) tr("\nHabits:\n$ab", "\nAbitudini:\n$ab") else tr("\nAdd a few habits (water, steps, sleep) from the Health section.", "\nAggiungi qualche abitudine (acqua, passi, sonno) dalla sezione Salute."))
            }
            is Intento.Obiettivi -> if (s.obiettivi.isEmpty()) tr("You don't have any goals yet. Create one in the Goals section, for example \"Save €1,000\".", "Non hai ancora obiettivi. Creane uno nella sezione Obiettivi, per esempio \"Risparmiare 1.000 €\".")
                else tr("Your goals:\n", "I tuoi obiettivi:\n") + s.obiettivi.joinToString("\n") { "• ${it.titolo}: ${it.percentuale}%" + if (it.raggiunto) " ✅" else "" }
            is Intento.Riepilogo -> riepilogo(s)
            is Intento.NuovoImpegno -> tr("Done! I added \"${i.titolo}\" ${Formati.relativo(i.giorno, oggi)}", "Fatto! Ho aggiunto \"${i.titolo}\" ${Formati.relativo(i.giorno, oggi)}") + (if (i.minuti != null) tr(" at ${Formati.ora(i.minuti)}", " alle ${Formati.ora(i.minuti)}") else "") + tr(". I'll remind you beforehand. 📅", ". Ti avviserò prima. 📅")
            is Intento.NuovaAttivita -> tr("I added the task \"${i.titolo}\"", "Ho aggiunto l'attività \"${i.titolo}\"") + (i.scadenza?.let { tr(" due ${Formati.relativo(it, oggi)}", " con scadenza ${Formati.relativo(it, oggi)}") } ?: "") + (if (i.priorita == Priorita.ALTA) tr(" with high priority", " con priorità alta") else "") + ". ✅"
            is Intento.NuovoMovimento -> if (i.tipo == TipoMovimento.USCITA) {
                val mese = YearMonth.from(i.giorno)
                val speso = Report.spesoCategoria(s.movimenti, mese, i.categoria) + i.cent
                val b = s.budget.firstOrNull { it.categoria == i.categoria }
                tr("Recorded an expense of ${Formati.euro(i.cent)} (${i.categoria.etichetta}: ${i.descrizione}).", "Registrata una spesa di ${Formati.euro(i.cent)} (${i.categoria.etichetta}: ${i.descrizione}).") +
                    if (b != null) tr(" ${i.categoria.etichetta} budget: ${Formati.euro(speso, true)} of ${Formati.euro(b.limiteCent, true)}", " Budget ${i.categoria.etichetta.lowercase()}: ${Formati.euro(speso, true)} su ${Formati.euro(b.limiteCent, true)}") + (if (speso > b.limiteCent) tr(" ⚠️ exceeded.", " ⚠️ superato.") else ".") else ""
            } else tr("Recorded income of ${Formati.euro(i.cent)} (${i.descrizione}). 💰", "Registrata un'entrata di ${Formati.euro(i.cent)} (${i.descrizione}). 💰")
            is Intento.NonCapito -> tr("I'm not sure I understood \"${i.testo.take(60)}\". Try for example: \"Meeting tomorrow at 10\", \"I spent 20 euros on fuel\" or \"What do I have to do?\". Type \"help\" to see everything I can do.", "Non sono sicuro di aver capito \"${i.testo.take(60)}\". Prova per esempio: \"Riunione domani alle 10\", \"Ho speso 20 euro di benzina\" oppure \"Cosa devo fare?\". Scrivi \"aiuto\" per vedere tutto quello che so fare.")
        }
    }

    private fun agenda(g: LocalDate, s: Istantanea): String {
        val l = Ricorrenze.delGiorno(s.impegni, g)
        val quando = Formati.relativo(g, s.oggi)
        if (l.isEmpty()) return tr("${quando.replaceFirstChar { it.uppercase() }} you have nothing scheduled. 🎉", "${quando.replaceFirstChar { it.uppercase() }} non hai impegni in agenda. 🎉")
        return tr("${quando.replaceFirstChar { it.uppercase() }} you have ${l.size} ${if (l.size == 1) "event" else "events"}:\n", "${quando.replaceFirstChar { it.uppercase() }} hai ${l.size} ${if (l.size == 1) "impegno" else "impegni"}:\n") +
            l.joinToString("\n") { "• ${Formati.ora(it.minuti)} — ${it.titolo}" + (it.luogo?.let { l -> " ($l)" } ?: "") + if (it.completatoIl(g.toEpochDay())) " ✓" else "" }
    }

    fun riepilogo(s: Istantanea): String {
        val oggi = s.oggi
        val imp = Ricorrenze.delGiorno(s.impegni, oggi)
        val da = Report.daFare(s.attivita, oggi)
        val scad = Scadenze.daGestire(s.documenti, oggi)
        val t = Report.totali(s.movimenti, YearMonth.from(oggi))
        val sb = StringBuilder(tr("Here's your day:\n", "Ecco la tua giornata:\n"))
        sb.append(tr("• Agenda: ", "• Agenda: ")).append(if (imp.isEmpty()) tr("no events", "nessun impegno") else tr("${imp.size} events, the first at ${Formati.ora(imp.first().minuti)} (${imp.first().titolo})", "${imp.size} impegni, il primo alle ${Formati.ora(imp.first().minuti)} (${imp.first().titolo})")).append('\n')
        sb.append(tr("• Tasks to do: ${da.size}", "• Attività da fare: ${da.size}")).append(Report.inRitardo(s.attivita, oggi).size.let { if (it > 0) tr(", $it of them overdue", ", di cui $it in ritardo") else "" }).append('\n')
        sb.append(tr("• Documents: ", "• Documenti: ")).append(if (scad.isEmpty()) tr("nothing expiring soon", "nessuna scadenza vicina") else scad.joinToString(", ") { "${it.nome} (${Scadenze.descrizione(it, oggi)})" }).append('\n')
        sb.append(tr("• This month's spending: ${Formati.euro(t.usciteCent, true)}", "• Spese del mese: ${Formati.euro(t.usciteCent, true)}"))
        val sug = Suggerimenti.delGiorno(s)
        sb.append("\n💡 ${sug.titolo}")
        return sb.toString()
    }
}
