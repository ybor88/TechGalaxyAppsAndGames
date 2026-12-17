// LifeHub AI — comprensione di date, orari e importi scritti in italiano ("domani alle 10", "35,50 euro"). © Roberto Di Flumeri
package com.lifehub.ai.dominio

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class DataOra(val giorno: LocalDate?, val minuti: Int?, val resto: String)

object LinguaggioIt {

    /** Minuscolo e senza accenti, stessa lunghezza dell'originale: gli indici restano allineati. */
    fun normalizza(s: String): String = buildString(s.length) {
        for (c in s.lowercase()) append(
            when (c) {
                'à', 'á', 'â' -> 'a'; 'è', 'é', 'ê' -> 'e'; 'ì', 'í' -> 'i'; 'ò', 'ó' -> 'o'; 'ù', 'ú' -> 'u'
                '’', '`' -> '\''
                else -> c
            }
        )
    }

    private val numeriParole = mapOf(
        "un" to 1, "uno" to 1, "una" to 1, "due" to 2, "tre" to 3, "quattro" to 4, "cinque" to 5, "sei" to 6,
        "sette" to 7, "otto" to 8, "nove" to 9, "dieci" to 10, "quindici" to 15, "venti" to 20, "trenta" to 30,
    )
    private val giorni = listOf("lunedi", "martedi", "mercoledi", "giovedi", "venerdi", "sabato", "domenica")
    private val mesiIt = listOf("gennaio", "febbraio", "marzo", "aprile", "maggio", "giugno", "luglio", "agosto", "settembre", "ottobre", "novembre", "dicembre")
    private val mesiRe = mesiIt.joinToString("|")
    private val num = "(\\d{1,2}|${numeriParole.keys.joinToString("|")})"

    private fun numero(s: String): Int = s.toIntOrNull() ?: numeriParole[s] ?: 1

    /**
     * Estrae giorno e ora dal testo e restituisce il testo senza quelle parti (il titolo dell'impegno).
     * Le date senza anno già passate vanno all'anno successivo; "lunedì" detto di lunedì indica il prossimo.
     */
    fun estraiDataOra(testo: String, oggi: LocalDate): DataOra {
        val n = normalizza(testo)
        val tolti = mutableListOf<IntRange>()
        var giorno: LocalDate? = null
        var minuti: Int? = null

        fun trova(re: Regex): MatchResult? = re.find(n)?.takeIf { m -> tolti.none { it.first <= m.range.last && m.range.first <= it.last } }
        fun togli(m: MatchResult) { tolti += m.range }

        // ---- Ora ----
        trova(Regex("\\b(?:a\\s+)?mezzogiorno\\b"))?.let { minuti = 12 * 60; togli(it) }
        if (minuti == null) trova(Regex("\\b(?:a\\s+)?mezzanotte\\b"))?.let { minuti = 0; togli(it) }
        if (minuti == null) {
            val re = Regex("\\b(?:alle ore|alle|all'|verso le|per le|dalle|ore|h)\\s*(\\d{1,2})(?:[:.](\\d{2}))?(?:\\s*(?:e\\s+(mezza|un quarto|trenta)))?(?:\\s+(?:del|di|della)\\s+(mattina|mattino|pomeriggio|sera|notte))?\\b")
            trova(re)?.let { m ->
                var h = m.groupValues[1].toInt()
                var min = m.groupValues[2].toIntOrNull() ?: 0
                when (m.groupValues[3]) { "mezza", "trenta" -> min = 30; "un quarto" -> min = 15 }
                val fascia = m.groupValues[4]
                if ((fascia == "pomeriggio" || fascia == "sera") && h < 12) h += 12
                // "alle 5" per un appuntamento vuol dire quasi sempre le 17
                if (fascia.isEmpty() && h in 1..7) h += 12
                if (h in 0..23 && min in 0..59) { minuti = h * 60 + min; togli(m) }
            }
        }
        if (minuti == null) {
            trova(Regex("\\b(\\d{1,2})[:.](\\d{2})\\b(?![./]\\d)"))?.let { m ->
                val h = m.groupValues[1].toInt(); val min = m.groupValues[2].toInt()
                if (h in 0..23 && min in 0..59) { minuti = h * 60 + min; togli(m) }
            }
        }

        // ---- Giorno ----
        val semplici = listOf(
            "dopodomani" to 2L, "domani" to 1L, "oggi" to 0L, "stasera" to 0L, "stamattina" to 0L, "stanotte" to 0L, "ieri" to -1L,
        )
        for ((parola, delta) in semplici) {
            val m = trova(Regex("\\b$parola\\b")) ?: continue
            giorno = oggi.plusDays(delta); togli(m)
            if (minuti == null && parola == "stasera") minuti = 20 * 60
            if (minuti == null && parola == "stamattina") minuti = 9 * 60
            break
        }
        if (giorno == null) trova(Regex("\\b(?:tra|fra)\\s+$num\\s+(giorni|giorno|settimane|settimana|mesi|mese)\\b"))?.let { m ->
            val q = numero(m.groupValues[1]).toLong()
            giorno = when {
                m.groupValues[2].startsWith("giorn") -> oggi.plusDays(q)
                m.groupValues[2].startsWith("settiman") -> oggi.plusWeeks(q)
                else -> oggi.plusMonths(q)
            }
            togli(m)
        }
        if (giorno == null) trova(Regex("\\b(?:la\\s+)?(?:settimana prossima|prossima settimana)\\b"))?.let { m ->
            giorno = oggi.with(TemporalAdjusters.next(DayOfWeek.MONDAY)); togli(m)
        }
        if (giorno == null) trova(Regex("\\b(?:a\\s+)?fine mese\\b"))?.let { m ->
            giorno = oggi.with(TemporalAdjusters.lastDayOfMonth()); togli(m)
        }
        if (giorno == null) trova(Regex("\\b(?:il\\s+|la\\s+|questo\\s+|questa\\s+)?(?:prossimo\\s+|prossima\\s+)?(${giorni.joinToString("|")})(?:\\s+prossim[oa])?\\b"))?.let { m ->
            val target = DayOfWeek.of(giorni.indexOf(m.groupValues[1]) + 1)
            var avanti = (target.value - oggi.dayOfWeek.value + 7) % 7
            if (avanti == 0) avanti = 7
            giorno = oggi.plusDays(avanti.toLong()); togli(m)
        }
        if (giorno == null) trova(Regex("\\b(?:il\\s+|l')?(\\d{1,2})\\s+($mesiRe)(?:\\s+(\\d{4}))?\\b"))?.let { m ->
            val g = m.groupValues[1].toInt()
            val mese = mesiIt.indexOf(m.groupValues[2]) + 1
            val anno = m.groupValues[3].toIntOrNull()
            costruisci(g, mese, anno, oggi)?.let { giorno = it; togli(m) }
        }
        if (giorno == null) trova(Regex("\\b(?:il\\s+)?(\\d{1,2})[/-](\\d{1,2})(?:[/-](\\d{2,4}))?\\b"))?.let { m ->
            val anno = m.groupValues[3].toIntOrNull()?.let { if (it < 100) 2000 + it else it }
            costruisci(m.groupValues[1].toInt(), m.groupValues[2].toInt(), anno, oggi)?.let { giorno = it; togli(m) }
        }
        if (giorno == null) trova(Regex("\\b(?:il|l')\\s*(\\d{1,2})\\b(?!\\s*(?:euro|€|%|[:.]\\d))"))?.let { m ->
            val g = m.groupValues[1].toInt()
            if (g in 1..31) {
                var d = runCatching { oggi.withDayOfMonth(g) }.getOrNull()
                if (d == null || d.isBefore(oggi)) d = runCatching { oggi.plusMonths(1).withDayOfMonth(g) }.getOrNull()
                if (d != null) { giorno = d; togli(m) }
            }
        }

        return DataOra(giorno, minuti, pulisci(testo, tolti))
    }

    private fun costruisci(g: Int, m: Int, anno: Int?, oggi: LocalDate): LocalDate? {
        val d = runCatching { LocalDate.of(anno ?: oggi.year, m, g) }.getOrNull() ?: return null
        return if (anno == null && d.isBefore(oggi)) d.plusYears(1) else d
    }

    /** Toglie le parti riconosciute e le parole rimaste appese ("per", "di", virgole). */
    fun pulisci(testo: String, tolti: List<IntRange>): String {
        val sb = StringBuilder(testo)
        tolti.sortedByDescending { it.first }.forEach { sb.replace(it.first, it.last + 1, " ") }
        var r = sb.toString().replace(Regex("\\s+"), " ").trim()
        val appese = Regex("^(?:di|il|la|lo|per|a|alle|al|e|,|-|:)\\s+|\\s+(?:di|il|la|lo|per|a|alle|al|e|del|della|on|at|by|the|,|-|:)$", RegexOption.IGNORE_CASE)
        repeat(4) { r = r.replace(appese, "").trim().trim(',', '-', ':', '.').trim() }
        return r
    }

    /**
     * Cerca un importo: "35 euro", "€ 12,50", "1.200€". Con almenoNumero=true accetta anche un numero
     * semplice ("ho speso 35 al bar"), ma non orari o date.
     */
    fun estraiImporto(testo: String, almenoNumero: Boolean = false): Pair<Long, IntRange>? {
        val n = normalizza(testo)
        val cifra = "(\\d{1,3}(?:\\.\\d{3})+|\\d+)(?:,(\\d{1,2})|\\.(\\d{1,2})(?!\\d))?"
        val conValuta = listOf(
            Regex("(?:€|eur)\\s*$cifra"),
            Regex("$cifra\\s*(?:€|euro|eur)\\b"),
            Regex("$cifra\\s*€"),
        )
        for (re in conValuta) re.find(n)?.let { return centesimi(it) to it.range }
        if (!almenoNumero) return null
        Regex("(?<![\\d:/.,])$cifra(?![\\d:/]|\\s*(?:giorni|giorno|settiman|mes|anni|minuti|ore|km|%))").findAll(n).forEach { m ->
            val prima = n.substring(0, m.range.first).trimEnd()
            if (prima.endsWith("alle") || prima.endsWith("ore") || prima.endsWith(" il") || prima.endsWith("tra") || prima.endsWith("fra")) return@forEach
            return centesimi(m) to m.range
        }
        return null
    }

    private fun centesimi(m: MatchResult): Long {
        val interi = m.groupValues[1].replace(".", "").toLong()
        val dec = m.groupValues[2].ifEmpty { m.groupValues[3] }
        val cent = when (dec.length) { 0 -> 0L; 1 -> dec.toLong() * 10; else -> dec.toLong() }
        return interi * 100 + cent
    }

    /** Indovina la categoria di una spesa dalle parole usate. */
    fun categoriaSpesa(testo: String): CategoriaSpesa {
        val n = normalizza(testo)
        val regole = listOf(
            CategoriaSpesa.SPESA to listOf("supermercat", "spesa", "esselunga", "coop", "conad", "lidl", "carrefour", "eurospin", "alimentari", "frutta", "pane", "mercato", "supermarket", "grocer", "food shopping"),
            CategoriaSpesa.RISTORANTI to listOf("ristorant", "pizz", "trattoria", "bar", "caffe", "cena", "pranzo", "aperitivo", "sushi", "panino", "colazione", "gelato", "kebab", "mcdonald", "deliveroo", "glovo", "just eat", "restaurant", "coffee", "lunch", "dinner", "breakfast", "takeaway", "ice cream"),
            CategoriaSpesa.TRASPORTI to listOf("trasport", "benzina", "carburante", "diesel", "gasolio", "treno", "autobus", "bus", "metro", "taxi", "uber", "parcheggio", "autostrada", "pedaggio", "biglietto", "trenitalia", "italo", "meccanico", "gomme", "fuel", "petrol", "gas station", "train", "parking", "toll", "ticket", "mechanic", "tyres"),
            CategoriaSpesa.BOLLETTE to listOf("bollett", "luce", "gas", "acqua", "internet", "telefono", "fibra", "enel", "tim", "vodafone", "wind", "iliad", "fastweb", "tari", "condominio", "bill", "electricity", "phone"),
            CategoriaSpesa.ABBONAMENTI to listOf("abbonament", "netflix", "spotify", "disney", "prime", "amazon prime", "dazn", "sky", "youtube", "icloud", "palestra", "now tv", "chatgpt", "app store", "subscription"),
            CategoriaSpesa.CASA to listOf("affitt", "mutuo", "casa", "mobili", "ikea", "elettrodomestic", "pulizie", "ferramenta", "rent", "mortgage", "furniture", "cleaning"),
            CategoriaSpesa.SALUTE to listOf("farmac", "medic", "dentista", "visita", "analisi", "ticket", "medicine", "farmaci", "ottico", "fisioterap", "pharmacy", "doctor", "medicine", "dentist", "optician"),
            CategoriaSpesa.SVAGO to listOf("cinema", "concerto", "teatro", "museo", "viagg", "vacanz", "svago", "hotel", "libro", "videogioco", "giochi", "partita", "evento", "concert", "theatre", "theater", "museum", "trip", "holiday", "vacation", "book", "game"),
            CategoriaSpesa.SHOPPING to listOf("vestit", "scarp", "shopping", "abbigliamento", "zara", "amazon", "regalo", "shopping", "profumo", "cosmetic", "clothes", "shoes", "gift", "perfume"),
            CategoriaSpesa.ISTRUZIONE to listOf("scuola", "corso", "universita", "libri di testo", "tasse universitarie", "master", "school", "course", "university", "tuition"),
        )
        for ((cat, parole) in regole) if (parole.any { Regex("\\b${Regex.escape(it)}").containsMatchIn(n) }) return cat
        return CategoriaSpesa.ALTRO
    }
}
