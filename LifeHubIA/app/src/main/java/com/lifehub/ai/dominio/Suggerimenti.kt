// LifeHub AI — suggerimenti personalizzati calcolati dai dati dell'utente (nessun dato lascia il telefono). © Roberto Di Flumeri
package com.lifehub.ai.dominio

import java.time.YearMonth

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
                if (scaduto) "${d.nome} è scaduto" else "${d.nome} in scadenza",
                "${d.nome} ${Scadenze.descrizione(d, oggi)}. " + if (scaduto) "Rinnovalo il prima possibile." else "Prenota il rinnovo per tempo, così eviti code e more.",
                AreaSuggerimento.DOCUMENTI, if (scaduto) 95 else 80 - (Scadenze.giorniMancanti(d, oggi) ?: 0).toInt().coerceIn(0, 30),
            )
        }

        // Attività in ritardo
        val ritardo = Report.inRitardo(s.attivita, oggi)
        if (ritardo.isNotEmpty()) out += Suggerimento(
            "${ritardo.size} ${if (ritardo.size == 1) "attività in ritardo" else "attività in ritardo"}",
            "Parti da \"${ritardo.maxBy { it.priorita.peso }.titolo}\": chiudere prima la cosa più importante libera la testa per il resto.",
            AreaSuggerimento.ATTIVITA, 75,
        )

        // Budget superati
        s.budget.forEach { b ->
            val speso = Report.spesoCategoria(s.movimenti, mese, b.categoria)
            if (b.limiteCent > 0 && speso > b.limiteCent) {
                val perc = ((speso - b.limiteCent) * 100 / b.limiteCent).toInt()
                out += Suggerimento("Budget ${b.categoria.etichetta} superato", "Hai speso ${Formati.euro(speso, true)} su ${Formati.euro(b.limiteCent, true)} (+$perc%). Prova a rimandare le spese non urgenti a inizio mese.", AreaSuggerimento.FINANZE, 70)
            } else if (b.limiteCent > 0 && speso * 100 / b.limiteCent >= 85) {
                out += Suggerimento("Budget ${b.categoria.etichetta} quasi esaurito", "Hai usato il ${speso * 100 / b.limiteCent}% del budget: restano ${Formati.euro(b.limiteCent - speso, true)} fino a fine mese.", AreaSuggerimento.FINANZE, 55)
            }
        }

        // Proiezione: a questo ritmo le uscite superano le entrate?
        val tot = Report.totali(s.movimenti, mese)
        val proiezione = Report.proiezioneUscite(s.movimenti, oggi)
        if (tot.entrateCent > 0 && oggi.dayOfMonth >= 5 && proiezione > tot.entrateCent) {
            out += Suggerimento("Attenzione al ritmo di spesa", "Con il ritmo attuale a fine mese spenderai circa ${Formati.euro(proiezione, true)}, più delle entrate (${Formati.euro(tot.entrateCent, true)}).", AreaSuggerimento.FINANZE, 72)
        }

        // Risparmio sulle spese ricorrenti
        val risparmio = stimaRisparmioMensile(s)
        if (risparmio >= 500) {
            val voci = ricorrentiNonEssenziali(s).take(3).joinToString(", ") { it.descrizione }
            out += Suggerimento("Puoi risparmiare circa ${Formati.euro(risparmio, true)} al mese", "Riducendo alcune spese ricorrenti ($voci). Controlla gli abbonamenti che usi poco: disdirne uno o passare al piano base fa la differenza in un anno (${Formati.euro(risparmio * 12, true)}).", AreaSuggerimento.FINANZE, 60)
        }

        // Agenda
        val domani = Ricorrenze.delGiorno(s.impegni, oggi.plusDays(1))
        if (domani.size >= 5) out += Suggerimento("Domani è una giornata piena", "Hai ${domani.size} impegni: prepara stasera quello che ti serve e lascia 15 minuti tra un impegno e l'altro.", AreaSuggerimento.AGENDA, 50)
        val oggiImp = Ricorrenze.delGiorno(s.impegni, oggi)
        val prossimo = oggiImp.firstOrNull { (it.minuti ?: 0) > 0 && !it.completatoIl(oggi.toEpochDay()) }
        if (prossimo != null && oggiImp.size >= 3) out += Suggerimento("Oggi hai ${oggiImp.size} impegni", "Il prossimo è \"${prossimo.titolo}\" alle ${Formati.ora(prossimo.minuti)}. Blocca mezz'ora libera per le attività importanti.", AreaSuggerimento.AGENDA, 40)

        // Salute
        val minuti = Report.minutiAllenamentoSettimana(s.allenamenti, oggi)
        if (s.allenamenti.isEmpty()) out += Suggerimento(
            "Tieni traccia del movimento",
            "L'OMS consiglia almeno 150 minuti di attività fisica a settimana. Registra camminate e allenamenti nella sezione Salute: ti dirò quanto ti manca.",
            AreaSuggerimento.SALUTE, 25,
        ) else if (minuti < 150) out += Suggerimento(
            "Muoviti un po' di più",
            "Questa settimana hai fatto $minuti minuti di attività fisica: l'OMS consiglia almeno 150 minuti a settimana. Bastano ${((150 - minuti) / 5).coerceAtLeast(10)} minuti di camminata al giorno.",
            AreaSuggerimento.SALUTE, 35,
        )
        s.abitudini.forEach { a ->
            val serie = Abitudini.serie(a, s.registro, oggi)
            if (serie >= 3) out += Suggerimento("${a.nome}: $serie giorni di fila!", "Ottimo lavoro, continua così: le abitudini si consolidano dopo qualche settimana di costanza.", AreaSuggerimento.SALUTE, 20)
        }
        s.abitudini.firstOrNull { it.tipo == TipoAbitudine.ACQUA }?.let { a ->
            val ieri = Abitudini.valore(s.registro, a.id, oggi.minusDays(1))
            if (ieri in 1 until a.obiettivo) out += Suggerimento("Bevi un po' di più", "Ieri hai bevuto $ieri ${a.unita} su ${a.obiettivo}. Tieni una bottiglia sulla scrivania.", AreaSuggerimento.SALUTE, 30)
        }

        // Obiettivi
        s.obiettivi.filter { !it.raggiunto && it.scadenza != null }.forEach { o ->
            val giorni = o.scadenza!! - oggi.toEpochDay()
            if (giorni in 0..30 && o.percentuale < 80) out += Suggerimento("Obiettivo \"${o.titolo}\"", "Sei al ${o.percentuale}% e mancano $giorni giorni: serve uno sprint finale.", AreaSuggerimento.OBIETTIVI, 45)
        }
        s.obiettivi.filter { it.raggiunto }.take(1).forEach { o ->
            out += Suggerimento("Obiettivo raggiunto!", "Hai completato \"${o.titolo}\". Fissane uno nuovo per mantenere lo slancio.", AreaSuggerimento.OBIETTIVI, 15)
        }

        if (s.impegni.isEmpty() && s.attivita.isEmpty() && s.movimenti.isEmpty() && s.documenti.isEmpty()) out += Suggerimento(
            "Inizia dall'assistente",
            "Scrivi come parli: \"Riunione domani alle 10\", \"Ho speso 20 euro di benzina\" o \"Ricordami di pagare la bolletta venerdì\". Al resto penso io.",
            AreaSuggerimento.GENERALE, 50,
        )

        if (out.isEmpty()) out += Suggerimento(
            "Tutto sotto controllo",
            "Nessuna scadenza urgente e conti in ordine. Aggiungi spese, documenti e abitudini: più dati inserisci, più i consigli diventano precisi.",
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
