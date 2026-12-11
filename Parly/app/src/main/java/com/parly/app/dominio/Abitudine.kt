// Parly — abitudine quotidiana: minuti, serie di giorni, ripasso parole. © Roberto Di Flumeri
package com.parly.app.dominio

import java.time.LocalDate

object Abitudine {

    /** Giorni consecutivi di pratica, fino a oggi (o fino a ieri se oggi non hai ancora parlato). */
    fun serie(secondiPerGiorno: Map<LocalDate, Int>, oggi: LocalDate): Int {
        fun praticato(d: LocalDate) = (secondiPerGiorno[d] ?: 0) > 0
        var giorno = if (praticato(oggi)) oggi else oggi.minusDays(1)
        var n = 0
        while (praticato(giorno)) {
            n++
            giorno = giorno.minusDays(1)
        }
        return n
    }

    /** Serie più lunga di sempre. */
    fun record(secondiPerGiorno: Map<LocalDate, Int>): Int {
        val giorni = secondiPerGiorno.filterValues { it > 0 }.keys.sorted()
        var migliore = 0
        var attuale = 0
        var precedente: LocalDate? = null
        for (g in giorni) {
            attuale = if (precedente != null && precedente.plusDays(1) == g) attuale + 1 else 1
            migliore = maxOf(migliore, attuale)
            precedente = g
        }
        return migliore
    }

    /** Avanzamento verso l'obiettivo del giorno, da 0 a 1. */
    fun avanzamento(secondiOggi: Int, obiettivoMinuti: Int): Float =
        if (obiettivoMinuti <= 0) 1f else (secondiOggi / (obiettivoMinuti * 60f)).coerceIn(0f, 1f)

    /** Minuti degli ultimi 7 giorni, dal più vecchio a oggi. */
    fun settimana(secondiPerGiorno: Map<LocalDate, Int>, oggi: LocalDate): List<Pair<LocalDate, Int>> =
        (6 downTo 0).map { oggi.minusDays(it.toLong()) }.map { it to ((secondiPerGiorno[it] ?: 0) / 60) }

    fun formatoMinuti(secondi: Int): String {
        val m = secondi / 60
        val s = secondi % 60
        return "%d:%02d".format(m, s)
    }
}

/** Una parola da ripassare, con il metodo delle scatole (Leitner). */
data class ParolaRipasso(
    val parola: String,
    val significato: String,
    val esempio: String,
    val scatola: Int,
    val prossimo: LocalDate,
) {
    fun daRipassare(oggi: LocalDate) = !prossimo.isAfter(oggi)
    val imparata get() = scatola >= Ripasso.INTERVALLI.size

    companion object {
        fun nuova(p: ParolaNuova, oggi: LocalDate) = ParolaRipasso(p.parola, p.significato, p.esempio, 0, oggi)
    }
}

object Ripasso {
    /** Giorni di attesa per scatola: sbagli e torni alla prima. */
    val INTERVALLI = listOf(1, 2, 4, 7, 15, 30)

    fun risposta(p: ParolaRipasso, ricordata: Boolean, oggi: LocalDate): ParolaRipasso {
        if (!ricordata) return p.copy(scatola = 0, prossimo = oggi.plusDays(1))
        val nuova = (p.scatola + 1).coerceAtMost(INTERVALLI.size)
        val attesa = INTERVALLI[(nuova - 1).coerceIn(0, INTERVALLI.lastIndex)]
        return p.copy(scatola = nuova, prossimo = oggi.plusDays(attesa.toLong()))
    }

    /** Aggiunge le parole nuove senza doppioni (stessa parola, maiuscole ignorate). */
    fun unisci(esistenti: List<ParolaRipasso>, nuove: List<ParolaNuova>, oggi: LocalDate): List<ParolaRipasso> {
        val chiavi = esistenti.map { it.parola.lowercase().trim() }.toMutableSet()
        val aggiunte = nuove.filter { chiavi.add(it.parola.lowercase().trim()) }.map { ParolaRipasso.nuova(it, oggi) }
        return esistenti + aggiunte
    }
}
