// LifeHub AI — formattazione di importi, date e orari in italiano. © Roberto Di Flumeri
package com.lifehub.ai.dominio

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

object Formati {
    val giorniSettimana = listOf("lunedì", "martedì", "mercoledì", "giovedì", "venerdì", "sabato", "domenica")
    val giorniBrevi = listOf("Lun", "Mar", "Mer", "Gio", "Ven", "Sab", "Dom")
    val mesi = listOf("gennaio", "febbraio", "marzo", "aprile", "maggio", "giugno", "luglio", "agosto", "settembre", "ottobre", "novembre", "dicembre")
    val mesiBrevi = listOf("Gen", "Feb", "Mar", "Apr", "Mag", "Giu", "Lug", "Ago", "Set", "Ott", "Nov", "Dic")

    /** 123456 → "1.234,56 €"; con intero=true "1.235 €". */
    fun euro(cent: Long, intero: Boolean = false): String {
        val segno = if (cent < 0) "-" else ""
        val a = abs(cent)
        if (intero) {
            val e = (a + 50) / 100
            return "$segno${migliaia(e)} €"
        }
        return "$segno${migliaia(a / 100)},${"%02d".format(a % 100)} €"
    }

    private fun migliaia(n: Long): String = n.toString().reversed().chunked(3).joinToString(".").reversed()

    fun ora(minuti: Int?): String = if (minuti == null) "Tutto il giorno" else "%02d:%02d".format(minuti / 60, minuti % 60)

    fun giornoSettimana(d: LocalDate) = giorniSettimana[d.dayOfWeek.value - 1]

    /** "Ven 4 Dic 2026" come nell'intestazione "Oggi". */
    fun dataBreve(d: LocalDate) = "${giorniBrevi[d.dayOfWeek.value - 1]} ${d.dayOfMonth} ${mesiBrevi[d.monthValue - 1]} ${d.year}"

    /** "venerdì 4 dicembre" (con l'anno se diverso da quello di riferimento). */
    fun dataLunga(d: LocalDate, oggi: LocalDate = LocalDate.now()): String =
        "${giornoSettimana(d)} ${d.dayOfMonth} ${mesi[d.monthValue - 1]}" + if (d.year != oggi.year) " ${d.year}" else ""

    fun meseAnno(d: LocalDate) = "${mesi[d.monthValue - 1].replaceFirstChar { it.uppercase() }} ${d.year}"

    /** "oggi", "domani", "ieri", "tra 3 giorni", "3 giorni fa" oppure la data. */
    fun relativo(d: LocalDate, oggi: LocalDate = LocalDate.now()): String {
        val diff = ChronoUnit.DAYS.between(oggi, d)
        return when {
            diff == 0L -> "oggi"
            diff == 1L -> "domani"
            diff == -1L -> "ieri"
            diff in 2..6 -> "tra $diff giorni"
            diff in -6..-2 -> "${-diff} giorni fa"
            else -> "il ${d.dayOfMonth} ${mesi[d.monthValue - 1]}" + if (d.year != oggi.year) " ${d.year}" else ""
        }
    }

    fun inizioSettimana(d: LocalDate): LocalDate = d.with(DayOfWeek.MONDAY)

    fun saluto(oraDelGiorno: Int) = when (oraDelGiorno) {
        in 5..12 -> "Buongiorno"
        in 13..17 -> "Buon pomeriggio"
        in 18..23 -> "Buonasera"
        else -> "Ciao"
    }
}
