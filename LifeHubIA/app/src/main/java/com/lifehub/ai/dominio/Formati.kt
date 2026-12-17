// LifeHub AI — formattazione di importi, date e orari in italiano. © Roberto Di Flumeri
package com.lifehub.ai.dominio

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import com.lifehub.ai.i18n.L10n
import kotlin.math.abs
import com.lifehub.ai.i18n.tr

object Formati {
    // Nomi nella lingua scelta (switch IT/EN). Il riconoscimento delle frasi usa le proprie liste in LinguaggioIt.
    private val giorniIt = listOf("lunedì", "martedì", "mercoledì", "giovedì", "venerdì", "sabato", "domenica")
    private val giorniEn = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    private val brevi = listOf("Lun", "Mar", "Mer", "Gio", "Ven", "Sab", "Dom")
    private val breviEn = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val mesiIt = listOf("gennaio", "febbraio", "marzo", "aprile", "maggio", "giugno", "luglio", "agosto", "settembre", "ottobre", "novembre", "dicembre")
    private val mesiEn = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    private val mesiBreviIt = listOf("Gen", "Feb", "Mar", "Apr", "Mag", "Giu", "Lug", "Ago", "Set", "Ott", "Nov", "Dic")
    private val mesiBreviEn = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val giorniSettimana: List<String> get() = if (L10n.isIt) giorniIt else giorniEn
    val giorniBrevi: List<String> get() = if (L10n.isIt) brevi else breviEn
    val mesi: List<String> get() = if (L10n.isIt) mesiIt else mesiEn
    val mesiBrevi: List<String> get() = if (L10n.isIt) mesiBreviIt else mesiBreviEn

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

    fun ora(minuti: Int?): String = if (minuti == null) tr("All day", "Tutto il giorno") else "%02d:%02d".format(minuti / 60, minuti % 60)

    fun giornoSettimana(d: LocalDate) = giorniSettimana[d.dayOfWeek.value - 1]

    /** "Ven 4 Dic 2026" come nell'intestazione "Oggi". */
    fun dataBreve(d: LocalDate) = "${giorniBrevi[d.dayOfWeek.value - 1]} ${d.dayOfMonth} ${mesiBrevi[d.monthValue - 1]} ${d.year}"

    /** "venerdì 4 dicembre" (con l'anno se diverso da quello di riferimento). */
    fun dataLunga(d: LocalDate, oggi: LocalDate = LocalDate.now()): String =
        (if (L10n.isIt) "${giornoSettimana(d)} ${d.dayOfMonth} ${mesi[d.monthValue - 1]}" else "${giornoSettimana(d)}, ${mesi[d.monthValue - 1]} ${d.dayOfMonth}") +
            if (d.year != oggi.year) " ${d.year}" else ""

    fun meseAnno(d: LocalDate) = "${mesi[d.monthValue - 1].replaceFirstChar { it.uppercase() }} ${d.year}"

    /** "oggi", "domani", "ieri", "tra 3 giorni", "3 giorni fa" oppure la data. */
    fun relativo(d: LocalDate, oggi: LocalDate = LocalDate.now()): String {
        val diff = ChronoUnit.DAYS.between(oggi, d)
        return when {
            diff == 0L -> tr("today", "oggi")
            diff == 1L -> tr("tomorrow", "domani")
            diff == -1L -> tr("yesterday", "ieri")
            diff in 2..6 -> tr("in $diff days", "tra $diff giorni")
            diff in -6..-2 -> tr("${-diff} days ago", "${-diff} giorni fa")
            else -> tr("on ${mesi[d.monthValue - 1]} ${d.dayOfMonth}", "il ${d.dayOfMonth} ${mesi[d.monthValue - 1]}") + if (d.year != oggi.year) " ${d.year}" else ""
        }
    }

    fun inizioSettimana(d: LocalDate): LocalDate = d.with(DayOfWeek.MONDAY)

    fun saluto(oraDelGiorno: Int) = when (oraDelGiorno) {
        in 5..12 -> tr("Good morning", "Buongiorno")
        in 13..17 -> tr("Good afternoon", "Buon pomeriggio")
        in 18..23 -> tr("Good evening", "Buonasera")
        else -> tr("Hi", "Ciao")
    }
}
