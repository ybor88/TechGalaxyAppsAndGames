// LifeHub AI — suggerimenti personalizzati calcolati dai dati dell'utente (nessun dato lascia il telefono). © Roberto Di Flumeri
package com.lifehub.ai.dominio

import java.time.YearMonth
import com.lifehub.ai.i18n.tr

enum class AreaSuggerimento { FINANZE, DOCUMENTI, ATTIVITA, AGENDA, SALUTE, OBIETTIVI, GENERALE }

/** priorita: più alta = più urgente. */
data class Suggerimento(val titolo: String, val testo: String, val area: AreaSuggerimento, val priorita: Int)

object Suggerimenti {

    /** Spese ricorrenti non essenziali del mese (abbonamenti, svago...): il primo posto dove risparmiare. */
    fun ricorrentiNonEssenziali(s: Istantanea): List<Movimento> {
        val mese = YearMonth.from(s.oggi)
        // l'ultima occorrenza di ogni spesa ricorrente (anche se questo mese non è ancora stata addebitata)
        return s.movimenti.filter { it.tipo == TipoMovimento.USCITA && it.ricorrente && !it.categoria.essenziale && !YearMonth.from(java.time.LocalDate.ofEpochDay(it.giorno)).isAfter(mese) }
            .groupBy { LinguaggioIt.normalizza(it.descrizione).trim() }
            .map { (_, l) -> l.maxBy { it.giorno } }
            .sortedByDescending { it.importoCent }
    }

    /** Risparmio realistico: circa il 40% delle spese ricorrenti non essenziali, arrotondato ai 5 € più vicini. */
    fun stimaRisparmioMensile(s: Istantanea): Long {
        val tot = ricorrentiNonEssenziali(s).sumOf { it.importoCent }
        val stima = tot * 40 / 100
        return ((stima + 250) / 500) * 500
    }

    fun tutti(s: Istantanea): List<Suggerimento> {
        val out = mutableListOf<Suggerimento>()
        val oggi = s.oggi
        val mese = YearMonth.from(oggi)

        // Documenti
        Scadenze.daGestire(s.documenti, oggi).forEach { d ->
            val scaduto = Scadenze.stato(d, oggi) == StatoScadenza.SCADUTO
            out += Suggerimento(
                if (scaduto) tr("${d.nome} has expired", "${d.nome} è scaduto") else tr("${d.nome} expiring", "${d.nome} in scadenza"),
                "${d.nome} ${Scadenze.descrizione(d, oggi)}. " + if (scaduto) tr("Renew it as soon as possible.", "Rinnovalo il prima possibile.") else tr("Book the renewal in time to avoid queues and late fees.", "Prenota il rinnovo per tempo, così eviti code e more."),
                AreaSuggerimento.DOCUMENTI, if (scaduto) 95 else 80 - (Scadenze.giorniMancanti(d, oggi) ?: 0).toInt().coerceIn(0, 30),
            )
        }

        // Attività in ritardo
        val ritardo = Report.inRitardo(s.attivita, oggi)
        if (ritardo.isNotEmpty()) out += Suggerimento(
            tr("${ritardo.size} ${if (ritardo.size == 1) "overdue task" else "overdue tasks"}", "${ritardo.size} ${if (ritardo.size == 1) "attività in ritardo" else "attività in ritardo"}"),
            tr("Start with \"${ritardo.maxBy { it.priorita.peso }.titolo}\": getting the most important thing done first clears your head for the rest.", "Parti da \"${ritardo.maxBy { it.priorita.peso }.titolo}\": chiudere prima la cosa più importante libera la testa per il resto."),
            AreaSuggerimento.ATTIVITA, 75,
        )

        // Budget superati
        s.budget.forEach { b ->
            val speso = Report.spesoCategoria(s.movimenti, mese, b.categoria)
            if (b.limiteCent > 0 && speso > b.limiteCent) {
                val perc = ((speso - b.limiteCent) * 100 / b.limiteCent).toInt()
                out += Suggerimento(tr("${b.categoria.etichetta} budget exceeded", "Budget ${b.categoria.etichetta} superato"), tr("You spent ${Formati.euro(speso, true)} of ${Formati.euro(b.limiteCent, true)} (+$perc%). Try postponing non-urgent spending to the start of the month.", "Hai speso ${Formati.euro(speso, true)} su ${Formati.euro(b.limiteCent, true)} (+$perc%). Prova a rimandare le spese non urgenti a inizio mese."), AreaSuggerimento.FINANZE, 70)
            } else if (b.limiteCent > 0 && speso * 100 / b.limiteCent >= 85) {
                out += Suggerimento(tr("${b.categoria.etichetta} budget almost used up", "Budget ${b.categoria.etichetta} quasi esaurito"), tr("You've used ${speso * 100 / b.limiteCent}% of the budget: ${Formati.euro(b.limiteCent - speso, true)} left until the end of the month.", "Hai usato il ${speso * 100 / b.limiteCent}% del budget: restano ${Formati.euro(b.limiteCent - speso, true)} fino a fine mese."), AreaSuggerimento.FINANZE, 55)
            }
        }

        // Proiezione: a questo ritmo le uscite superano le entrate?
        val tot = Report.totali(s.movimenti, mese)
        val proiezione = Report.proiezioneUscite(s.movimenti, oggi)
        if (tot.entrateCent > 0 && oggi.dayOfMonth >= 5 && proiezione > tot.entrateCent) {
            out += Suggerimento(tr("Watch your spending pace", "Attenzione al ritmo di spesa"), tr("At the current pace you'll spend about ${Formati.euro(proiezione, true)} by the end of the month, more than your income (${Formati.euro(tot.entrateCent, true)}).", "Con il ritmo attuale a fine mese spenderai circa ${Formati.euro(proiezione, true)}, più delle entrate (${Formati.euro(tot.entrateCent, true)})."), AreaSuggerimento.FINANZE, 72)
        }

        // Risparmio sulle spese ricorrenti
        val risparmio = stimaRisparmioMensile(s)
        if (risparmio >= 500) {
            val voci = ricorrentiNonEssenziali(s).take(3).joinToString(", ") { it.descrizione }
            out += Suggerimento(tr("You could save about ${Formati.euro(risparmio, true)} a month", "Puoi risparmiare circa ${Formati.euro(risparmio, true)} al mese"), tr("By cutting some recurring expenses ($voci). Check the subscriptions you rarely use: cancelling one or moving to the basic plan makes a difference over a year (${Formati.euro(risparmio * 12, true)}).", "Riducendo alcune spese ricorrenti ($voci). Controlla gli abbonamenti che usi poco: disdirne uno o passare al piano base fa la differenza in un anno (${Formati.euro(risparmio * 12, true)})."), AreaSuggerimento.FINANZE, 60)
        }

        // Agenda
        val domani = Ricorrenze.delGiorno(s.impegni, oggi.plusDays(1))
        if (domani.size >= 5) out += Suggerimento(tr("Tomorrow is a busy day", "Domani è una giornata piena"), tr("You have ${domani.size} events: get what you need ready tonight and leave 15 minutes between one event and the next.", "Hai ${domani.size} impegni: prepara stasera quello che ti serve e lascia 15 minuti tra un impegno e l'altro."), AreaSuggerimento.AGENDA, 50)
        val oggiImp = Ricorrenze.delGiorno(s.impegni, oggi)
        val prossimo = oggiImp.firstOrNull { (it.minuti ?: 0) > 0 && !it.completatoIl(oggi.toEpochDay()) }
        if (prossimo != null && oggiImp.size >= 3) out += Suggerimento(tr("You have ${oggiImp.size} events today", "Oggi hai ${oggiImp.size} impegni"), tr("The next one is \"${prossimo.titolo}\" at ${Formati.ora(prossimo.minuti)}. Block out half an hour for important tasks.", "Il prossimo è \"${prossimo.titolo}\" alle ${Formati.ora(prossimo.minuti)}. Blocca mezz'ora libera per le attività importanti."), AreaSuggerimento.AGENDA, 40)

        // Salute
        val minuti = Report.minutiAllenamentoSettimana(s.allenamenti, oggi)
        if (s.allenamenti.isEmpty()) out += Suggerimento(
            tr("Keep track of your exercise", "Tieni traccia del movimento"),
            tr("The WHO recommends at least 150 minutes of physical activity a week. Log walks and workouts in the Health section: I'll tell you how much is left.", "L'OMS consiglia almeno 150 minuti di attività fisica a settimana. Registra camminate e allenamenti nella sezione Salute: ti dirò quanto ti manca."),
            AreaSuggerimento.SALUTE, 25,
        ) else if (minuti < 150) out += Suggerimento(
            tr("Move a bit more", "Muoviti un po' di più"),
            tr("This week you did $minuti minutes of physical activity: the WHO recommends at least 150 minutes a week. ${((150 - minuti) / 5).coerceAtLeast(10)} minutes of walking a day is enough.", "Questa settimana hai fatto $minuti minuti di attività fisica: l'OMS consiglia almeno 150 minuti a settimana. Bastano ${((150 - minuti) / 5).coerceAtLeast(10)} minuti di camminata al giorno."),
            AreaSuggerimento.SALUTE, 35,
        )
        s.abitudini.forEach { a ->
            val serie = Abitudini.serie(a, s.registro, oggi)
            if (serie >= 3) out += Suggerimento(tr("${a.nome}: $serie days in a row!", "${a.nome}: $serie giorni di fila!"), tr("Great job, keep it up: habits stick after a few weeks of consistency.", "Ottimo lavoro, continua così: le abitudini si consolidano dopo qualche settimana di costanza."), AreaSuggerimento.SALUTE, 20)
        }
        s.abitudini.firstOrNull { it.tipo == TipoAbitudine.ACQUA }?.let { a ->
            val ieri = Abitudini.valore(s.registro, a.id, oggi.minusDays(1))
            if (ieri in 1 until a.obiettivo) out += Suggerimento(tr("Drink a bit more", "Bevi un po' di più"), tr("Yesterday you drank $ieri ${a.unita} out of ${a.obiettivo}. Keep a bottle on your desk.", "Ieri hai bevuto $ieri ${a.unita} su ${a.obiettivo}. Tieni una bottiglia sulla scrivania."), AreaSuggerimento.SALUTE, 30)
        }

        // Obiettivi
        s.obiettivi.filter { !it.raggiunto && it.scadenza != null }.forEach { o ->
            val giorni = o.scadenza!! - oggi.toEpochDay()
            if (giorni in 0..30 && o.percentuale < 80) out += Suggerimento(tr("Goal \"${o.titolo}\"", "Obiettivo \"${o.titolo}\""), tr("You're at ${o.percentuale}% with $giorni days to go: time for a final sprint.", "Sei al ${o.percentuale}% e mancano $giorni giorni: serve uno sprint finale."), AreaSuggerimento.OBIETTIVI, 45)
        }
        s.obiettivi.filter { it.raggiunto }.take(1).forEach { o ->
            out += Suggerimento(tr("Goal reached!", "Obiettivo raggiunto!"), tr("You completed \"${o.titolo}\". Set a new one to keep the momentum.", "Hai completato \"${o.titolo}\". Fissane uno nuovo per mantenere lo slancio."), AreaSuggerimento.OBIETTIVI, 15)
        }

        if (s.impegni.isEmpty() && s.attivita.isEmpty() && s.movimenti.isEmpty() && s.documenti.isEmpty()) out += Suggerimento(
            tr("Start with the assistant", "Inizia dall'assistente"),
            tr("Write the way you talk: \"Meeting tomorrow at 10\", \"I spent 20 euros on fuel\" or \"Remind me to pay the bill on Friday\". I'll take care of the rest.", "Scrivi come parli: \"Riunione domani alle 10\", \"Ho speso 20 euro di benzina\" o \"Ricordami di pagare la bolletta venerdì\". Al resto penso io."),
            AreaSuggerimento.GENERALE, 50,
        )

        if (out.isEmpty()) out += Suggerimento(
            tr("All under control", "Tutto sotto controllo"),
            tr("No urgent deadlines and your accounts are in order. Add expenses, documents and habits: the more data you enter, the more precise the tips become.", "Nessuna scadenza urgente e conti in ordine. Aggiungi spese, documenti e abitudini: più dati inserisci, più i consigli diventano precisi."),
            AreaSuggerimento.GENERALE, 0,
        )
        return out.sortedByDescending { it.priorita }
    }

    /** Il suggerimento del giorno: il più urgente; a parità cambia ogni giorno. */
    fun delGiorno(s: Istantanea): Suggerimento {
        val tutti = tutti(s)
        val max = tutti.first().priorita
        val pari = tutti.filter { it.priorita == max }
        return pari[(s.oggi.toEpochDay() % pari.size).toInt()]
    }
}
