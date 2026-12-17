// LifeHub AI — quando suonano i promemoria degli impegni (anche ricorrenti) e cosa dice il riepilogo del mattino. © Roberto Di Flumeri
package com.lifehub.ai.dominio

import java.time.LocalDate
import java.time.LocalDateTime
import com.lifehub.ai.i18n.tr

data class Avviso(val quando: LocalDateTime, val impegno: Impegno, val giorno: LocalDate)

object Avvisi {
    /**
     * Promemoria che scattano nell'intervallo (da, a]. Gli impegni senza orario avvisano alle 9:
     * del giorno stesso, oppure N giorni prima se l'anticipo è di almeno un giorno.
     */
    fun traIntervallo(impegni: List<Impegno>, da: LocalDateTime, a: LocalDateTime): List<Avviso> {
        val out = mutableListOf<Avviso>()
        var g = da.toLocalDate().minusDays(1)
        val fine = a.toLocalDate().plusDays(1)
        while (!g.isAfter(fine)) {
            for (i in impegni) {
                val anticipo = i.promemoria ?: continue
                if (!Ricorrenze.cadeIl(i, g) || i.completatoIl(g.toEpochDay())) continue
                val quando = if (i.minuti != null) g.atStartOfDay().plusMinutes((i.minuti - anticipo).toLong())
                    else g.minusDays((anticipo / (24 * 60)).toLong()).atTime(9, 0)
                if (quando.isAfter(da) && !quando.isAfter(a)) out += Avviso(quando, i, g)
            }
            g = g.plusDays(1)
        }
        return out.sortedBy { it.quando }
    }

    /** Il prossimo promemoria dopo "da", cercando fino a 60 giorni avanti. */
    fun prossimo(impegni: List<Impegno>, da: LocalDateTime): Avviso? {
        var inizio = da
        repeat(6) {
            val fine = inizio.plusDays(10)
            traIntervallo(impegni, inizio, fine).firstOrNull()?.let { return it }
            inizio = fine
        }
        return null
    }

    fun testo(a: Avviso): String {
        val quandoAvviso = a.quando.toLocalDate()
        val ora = if (a.impegno.minuti != null) tr("at ${Formati.ora(a.impegno.minuti)}", "alle ${Formati.ora(a.impegno.minuti)}") else Formati.relativo(a.giorno, quandoAvviso)
        val prefisso = if (a.impegno.minuti != null && a.giorno != quandoAvviso) Formati.relativo(a.giorno, quandoAvviso) + " " else ""
        return "${a.impegno.titolo} $prefisso$ora" + (a.impegno.luogo?.let { " · $it" } ?: "")
    }

    /** Testo della notifica del mattino, oppure null se non c'è nulla da segnalare. */
    fun riepilogoMattino(s: Istantanea): String? {
        val oggi = s.oggi
        val parti = mutableListOf<String>()
        val imp = Ricorrenze.delGiorno(s.impegni, oggi)
        if (imp.isNotEmpty()) parti += tr("${imp.size} ${if (imp.size == 1) "event" else "events"} (first: ${imp.first().titolo}${imp.first().minuti?.let { " at ${Formati.ora(it)}" } ?: ""})", "${imp.size} ${if (imp.size == 1) "impegno" else "impegni"} (primo: ${imp.first().titolo}${imp.first().minuti?.let { " alle ${Formati.ora(it)}" } ?: ""})")
        val oggiAtt = s.attivita.count { !it.completata && it.scadenza != null && it.scadenza <= oggi.toEpochDay() }
        if (oggiAtt > 0) parti += tr("$oggiAtt ${if (oggiAtt == 1) "task to close" else "tasks to close"}", "$oggiAtt ${if (oggiAtt == 1) "attività da chiudere" else "attività da chiudere"}")
        val doc = Scadenze.daGestire(s.documenti, oggi)
        if (doc.isNotEmpty()) parti += doc.take(2).joinToString(", ") { "${it.nome} ${Scadenze.descrizione(it, oggi)}" }
        return if (parti.isEmpty()) null else parti.joinToString(" · ")
    }
}
