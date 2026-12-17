// LifeHub AI — calcoli su agenda, finanze, documenti e salute: ricorrenze, scadenze, serie, report. © Roberto Di Flumeri
package com.lifehub.ai.dominio

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import com.lifehub.ai.i18n.tr

/** Tutti i dati dell'utente in un momento: l'assistente e i suggerimenti lavorano su questa fotografia. */
data class Istantanea(
    val oggi: LocalDate,
    val nome: String = "",
    val impegni: List<Impegno> = emptyList(),
    val attivita: List<Attivita> = emptyList(),
    val movimenti: List<Movimento> = emptyList(),
    val budget: List<Budget> = emptyList(),
    val documenti: List<Documento> = emptyList(),
    val abitudini: List<Abitudine> = emptyList(),
    val registro: List<RegistroAbitudine> = emptyList(),
    val allenamenti: List<Allenamento> = emptyList(),
    val obiettivi: List<Obiettivo> = emptyList(),
)

object Ricorrenze {
    /** true se l'impegno cade nel giorno indicato (anche come ripetizione). */
    fun cadeIl(i: Impegno, g: LocalDate): Boolean {
        val inizio = i.data
        if (g.isBefore(inizio)) return false
        return when (i.ricorrenza) {
            Ricorrenza.NESSUNA -> g == inizio
            Ricorrenza.GIORNALIERA -> true
            Ricorrenza.SETTIMANALE -> g.dayOfWeek == inizio.dayOfWeek
            // il 31 nei mesi più corti cade l'ultimo giorno del mese
            Ricorrenza.MENSILE -> g.dayOfMonth == minOf(inizio.dayOfMonth, g.lengthOfMonth())
            Ricorrenza.ANNUALE -> g.month == inizio.month && g.dayOfMonth == minOf(inizio.dayOfMonth, g.lengthOfMonth())
        }
    }

    /** Impegni del giorno in ordine di orario (quelli "tutto il giorno" per primi). */
    fun delGiorno(impegni: List<Impegno>, g: LocalDate): List<Impegno> =
        impegni.filter { cadeIl(it, g) }.sortedWith(compareBy({ it.minuti ?: -1 }, { it.titolo }))
}

enum class StatoScadenza(private val etichettaF: () -> String) { SCADUTO({ tr("Expired", "Scaduto") }), IN_SCADENZA({ tr("Expiring", "In scadenza") }), VALIDO({ tr("Valid", "Valido") }), SENZA_SCADENZA({ tr("No expiry", "Senza scadenza") })
    ;
    val etichetta: String get() = etichettaF()
}

object Scadenze {
    fun giorniMancanti(d: Documento, oggi: LocalDate): Long? = d.scadenza?.let { it - oggi.toEpochDay() }

    fun stato(d: Documento, oggi: LocalDate): StatoScadenza {
        val g = giorniMancanti(d, oggi) ?: return StatoScadenza.SENZA_SCADENZA
        return when {
            g < 0 -> StatoScadenza.SCADUTO
            g <= d.preavvisoGiorni -> StatoScadenza.IN_SCADENZA
            else -> StatoScadenza.VALIDO
        }
    }

    /** Documenti scaduti o in scadenza, dal più urgente. */
    fun daGestire(documenti: List<Documento>, oggi: LocalDate): List<Documento> =
        documenti.filter { stato(it, oggi) in setOf(StatoScadenza.SCADUTO, StatoScadenza.IN_SCADENZA) }.sortedBy { it.scadenza }

    fun descrizione(d: Documento, oggi: LocalDate): String {
        val g = giorniMancanti(d, oggi) ?: return tr("no expiry", "nessuna scadenza")
        return when {
            g < -1 -> tr("expired ${-g} days ago", "scaduto da ${-g} giorni")
            g == -1L -> tr("expired yesterday", "scaduto ieri")
            g == 0L -> tr("expires today", "scade oggi")
            g == 1L -> tr("expires tomorrow", "scade domani")
            else -> tr("expires in $g days", "scade tra $g giorni")
        }
    }
}

object Abitudini {
    fun valore(registro: List<RegistroAbitudine>, id: Long, g: LocalDate) = registro.firstOrNull { it.abitudineId == id && it.giorno == g.toEpochDay() }?.valore ?: 0

    /** Giorni consecutivi con l'obiettivo raggiunto. Oggi conta solo se già raggiunto. */
    fun serie(a: Abitudine, registro: List<RegistroAbitudine>, oggi: LocalDate): Int {
        val raggiunti = registro.filter { it.abitudineId == a.id && it.valore >= a.obiettivo }.map { it.giorno }.toSet()
        var g = if (oggi.toEpochDay() in raggiunti) oggi else oggi.minusDays(1)
        var n = 0
        while (g.toEpochDay() in raggiunti) { n++; g = g.minusDays(1) }
        return n
    }

    /** Percentuale di obiettivi raggiunti negli ultimi 7 giorni (oggi compreso). */
    fun completamentoSettimana(abitudini: List<Abitudine>, registro: List<RegistroAbitudine>, oggi: LocalDate): Int {
        if (abitudini.isEmpty()) return 0
        var ok = 0
        for (i in 0..6) {
            val g = oggi.minusDays(i.toLong())
            ok += abitudini.count { valore(registro, it.id, g) >= it.obiettivo }
        }
        return ok * 100 / (abitudini.size * 7)
    }
}

data class TotaliMese(val mese: YearMonth, val entrateCent: Long, val usciteCent: Long) {
    val saldoCent get() = entrateCent - usciteCent
    /** Quota delle entrate messa da parte, in percentuale. */
    val risparmioPerc get() = if (entrateCent <= 0) 0 else ((saldoCent * 100) / entrateCent).toInt()
}

object Report {
    fun delMese(movimenti: List<Movimento>, mese: YearMonth) = movimenti.filter { YearMonth.from(LocalDate.ofEpochDay(it.giorno)) == mese }

    fun totali(movimenti: List<Movimento>, mese: YearMonth): TotaliMese {
        val m = delMese(movimenti, mese)
        return TotaliMese(mese, m.filter { it.tipo == TipoMovimento.ENTRATA }.sumOf { it.importoCent }, m.filter { it.tipo == TipoMovimento.USCITA }.sumOf { it.importoCent })
    }

    /** Ultimi n mesi, dal più vecchio al corrente. */
    fun andamento(movimenti: List<Movimento>, oggi: LocalDate, n: Int = 6): List<TotaliMese> {
        val corrente = YearMonth.from(oggi)
        return (n - 1 downTo 0).map { totali(movimenti, corrente.minusMonths(it.toLong())) }
    }

    /** Uscite del mese per categoria, dalla più alta. */
    fun spesePerCategoria(movimenti: List<Movimento>, mese: YearMonth): List<Pair<CategoriaSpesa, Long>> =
        delMese(movimenti, mese).filter { it.tipo == TipoMovimento.USCITA }.groupBy { it.categoria }
            .map { (c, l) -> c to l.sumOf { it.importoCent } }.sortedByDescending { it.second }

    fun spesoCategoria(movimenti: List<Movimento>, mese: YearMonth, c: CategoriaSpesa) =
        delMese(movimenti, mese).filter { it.tipo == TipoMovimento.USCITA && it.categoria == c }.sumOf { it.importoCent }

    /** Proiezione delle uscite a fine mese con il ritmo attuale. */
    fun proiezioneUscite(movimenti: List<Movimento>, oggi: LocalDate): Long {
        val mese = YearMonth.from(oggi)
        val uscite = delMese(movimenti, mese).filter { it.tipo == TipoMovimento.USCITA }
        val fisse = uscite.filter { it.ricorrente }.sumOf { it.importoCent }
        val variabili = uscite.filter { !it.ricorrente }.sumOf { it.importoCent }
        return fisse + variabili * mese.lengthOfMonth() / oggi.dayOfMonth
    }

    /** Attività completate per ciascun giorno della settimana corrente (lun → dom). */
    fun completatePerGiorno(attivita: List<Attivita>, oggi: LocalDate): List<Int> {
        val lun = oggi.with(DayOfWeek.MONDAY)
        return (0..6).map { d -> attivita.count { it.completata && it.completataIl == lun.plusDays(d.toLong()).toEpochDay() } }
    }

    fun minutiAllenamentoSettimana(allenamenti: List<Allenamento>, oggi: LocalDate): Int {
        val da = oggi.minusDays(6).toEpochDay()
        return allenamenti.filter { it.giorno in da..oggi.toEpochDay() }.sumOf { it.minuti }
    }

    fun inRitardo(attivita: List<Attivita>, oggi: LocalDate) = attivita.filter { !it.completata && it.scadenza != null && it.scadenza < oggi.toEpochDay() }

    fun daFare(attivita: List<Attivita>, oggi: LocalDate) = attivita.filter { !it.completata }
        .sortedWith(compareBy<Attivita>({ it.scadenza ?: Long.MAX_VALUE }, { -it.priorita.peso }, { it.titolo }))

    fun giorniTra(a: LocalDate, b: LocalDate) = ChronoUnit.DAYS.between(a, b)
}
