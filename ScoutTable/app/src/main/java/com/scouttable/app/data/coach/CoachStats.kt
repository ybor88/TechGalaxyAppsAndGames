// Copyright © Roberto Di Flumeri
package com.scouttable.app.data.coach

import com.scouttable.app.data.athlete.WikiTemplates
import com.scouttable.app.data.lookup.countryFromCode

/**
 * Lettura delle statistiche da allenatore dal wikitesto di Wikipedia (nessuna rete: testabile).
 *
 * Calcio: sezione "Statistiche da allenatore" di it.wikipedia. Ogni stagione ha {{WDL|G|V|N|P}},
 * ogni squadra la riga "Totale <squadra>" con {{WDLtot|G|V|N|P}} e in fondo "Totale carriera".
 * La sottosezione "Nazionale" ha le panchine da commissario tecnico.
 *
 * Basket: sezione "(Head) coaching record" di en.wikipedia, una tabella per NBA, EuroLeague,
 * campionati nazionali, nazionale e college, ognuna con la riga "Career" ({{Winning percentage|V|P}};
 * nella tabella NBA la seconda coppia sono i playoff). In ripiego la sezione "Statistiche" di
 * it.wikipedia (colonne V, P, % V, G e riga "Carriera").
 */
object CoachStats {

    data class Parsed(val records: List<CoachRecord>, val total: CoachRecord?) {
        val isEmpty: Boolean get() = total == null || total.partite <= 0
    }

    // ------------------------------------------------------------------ sezioni

    private val headingRegex = Regex("""^(=+)\s*(.*?)\s*\1\s*$""", RegexOption.MULTILINE)

    private data class Section(val title: String, val level: Int, val body: String)

    /** Testo della prima sezione il cui titolo soddisfa [match], fino alla sezione dello stesso livello. */
    private fun section(text: String, match: (String) -> Boolean): Section? {
        val headings = headingRegex.findAll(text).toList()
        val i = headings.indexOfFirst { match(it.groupValues[2]) }
        if (i < 0) return null
        val level = headings[i].groupValues[1].length
        val end = headings.drop(i + 1).firstOrNull { it.groupValues[1].length <= level }?.range?.first ?: text.length
        return Section(headings[i].groupValues[2], level, text.substring(headings[i].range.last + 1, end))
    }

    /** Sottosezioni dirette di [s]: (titolo, testo). Il testo prima del primo sottotitolo ha titolo "". */
    private fun subsections(s: Section): List<Pair<String, String>> {
        val heads = headingRegex.findAll(s.body).filter { it.groupValues[1].length > s.level }.toList()
        if (heads.isEmpty()) return listOf("" to s.body)
        val out = mutableListOf("" to s.body.substring(0, heads.first().range.first))
        heads.forEachIndexed { k, h ->
            val end = heads.getOrNull(k + 1)?.range?.first ?: s.body.length
            out += h.groupValues[2] to s.body.substring(h.range.last + 1, end)
        }
        return out
    }

    // ------------------------------------------------------------------ numeri

    private val refRegex = Regex("""<ref[^>]*/>|<ref[^>]*>.*?</ref>""", RegexOption.DOT_MATCHES_ALL)
    private val commentRegex = Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL)

    private fun stripRefs(s: String) = s.replace(refRegex, "").replace(commentRegex, "")

    /** "101+4" -> 105, "1,390*" -> 1390, "8<sup>+</sup>" -> 8; null se non è un numero. */
    private fun number(raw: String): Int? {
        val t = raw.replace(Regex("""<[^>]+>"""), "").replace("'", "").replace(",", "").replace("*", "").trim().trimEnd('+').trim()
        if (!Regex("""\d+(\s*\+\s*\d+)*""").matches(t)) return null
        return t.split('+').sumOf { it.trim().toInt() }
    }

    /** I primi quattro argomenti numerici di {{WDL|G|V|N|P|...}} / {{WDLtot|...}}. */
    private fun wdlArgs(inner: String): IntArray? {
        val nums = WikiTemplates.split(inner).drop(1).filter { !it.contains('=') }.mapNotNull { number(it) }
        return if (nums.size >= 4) intArrayOf(nums[0], nums[1], nums[2], nums[3]) else null
    }

    private fun templates(row: String, name: String): List<IntArray> =
        WikiTemplates.find(row, name).mapNotNull(::wdlArgs)

    // ------------------------------------------------------------------ calcio

    private val calcioTeam = Regex("""\{\{\s*Calcio\s+([^|}]+)""")
    private val nazTeam = Regex("""\{\{\s*Naz(?:NB)?\s*\|[^|}]*\|\s*([A-Z]{3})""")
    private val totaleRegex = Regex("""Totale\s+([^|{<\n]+)""")

    fun parseCalcio(wikitext: String): Parsed {
        val text = stripRefs(wikitext)
        val sec = section(text) { Regex("""statistiche\s+(da\s+)?allenatore""", RegexOption.IGNORE_CASE).containsMatchIn(it) }
            ?: return Parsed(emptyList(), null)
        var club: CoachRecord? = null
        val clubRows = mutableListOf<CoachRecord>()
        var national: CoachRecord? = null
        val nationalRows = mutableListOf<CoachRecord>()
        for ((title, body) in subsections(sec)) {
            val t = title.lowercase()
            if (t.contains("dettaglio") || t.contains("panchine")) continue
            val isNational = t.contains("nazional")
            val (rows, career) = calcioTable(body, isNational)
            if (rows.isEmpty() && career == null) continue
            if (isNational) {
                nationalRows += rows
                val sum = career ?: rows.reduceOrNull { a, b -> a + b }
                if (sum != null) national = (national?.plus(sum) ?: sum).copy(label = "Nazionale")
            } else {
                clubRows += rows
                val sum = career ?: rows.reduceOrNull { a, b -> a + b }
                if (sum != null) club = (club?.plus(sum) ?: sum).copy(label = "Club")
            }
        }
        val total = listOfNotNull(club, national).reduceOrNull { a, b -> a + b }?.copy(label = "Totale")
        return Parsed(clubRows + nationalRows, total)
    }

    /** Bilancio per squadra (in ordine di prima apparizione) e "Totale carriera" della tabella. */
    private fun calcioTable(body: String, national: Boolean): Pair<List<CoachRecord>, CoachRecord?> {
        val order = mutableListOf<String>()
        val seasonal = mutableMapOf<String, IntArray>()
        val totals = mutableMapOf<String, IntArray>()
        var current: String? = null
        var career: IntArray? = null
        for (row in body.split(Regex("""\n\|-[^\n]*"""))) {
            val team = teamOf(row, national)
            if (team != null) {
                current = team
                if (team !in order) order += team
            }
            val tot = templates(row, "WDLtot").firstOrNull()
            if (tot != null) {
                if (Regex("""Totale\s+carriera""", RegexOption.IGNORE_CASE).containsMatchIn(row)) { career = tot; continue }
                // "Totale Parma": vale per la squadra corrente (anche se il nome è scritto diversamente).
                val name = current ?: totaleRegex.find(row)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotBlank() } ?: continue
                if (name !in order) order += name
                totals[name] = tot
                continue
            }
            val key = current ?: continue
            val wdl = templates(row, "WDL").firstOrNull() ?: if (!national) competitionSum(row) else null
            if (wdl != null) seasonal[key] = (seasonal[key] ?: IntArray(4)).also { acc -> for (k in 0..3) acc[k] += wdl[k] }
        }
        val rows = order.mapNotNull { name ->
            val v = totals[name] ?: seasonal[name] ?: return@mapNotNull null
            if (v[0] <= 0) null else CoachRecord(if (national) "Nazionale $name" else name, v[0], v[1], v[2], v[3])
        }
        return rows to career?.let { CoachRecord("Totale carriera", it[0], it[1], it[2], it[3]) }
    }

    private fun teamOf(row: String, national: Boolean): String? {
        nazTeam.find(row)?.let { m -> return countryFromCode(m.groupValues[1]) ?: m.groupValues[1] }
        if (national) return null
        return calcioTeam.find(row)?.groupValues?.get(1)?.trim()
    }

    /**
     * Stagione senza {{WDL}} (alcune voci lo omettono): somma dei gruppi "Comp || G || V || N || P"
     * di campionato e coppe, cioè ogni cella non numerica seguita da quattro numeri.
     */
    private fun competitionSum(row: String): IntArray? {
        val cells = row.split("||").map { it.substringAfterLast('\n').trim() }
        val acc = IntArray(4)
        var found = false
        var i = 0
        while (i + 4 < cells.size) {
            val q = (1..4).map { number(cells[i + it]) }
            if (number(cells[i]) == null && q.all { it != null }) {
                for (k in 0..3) acc[k] += q[k]!!
                found = true
                i += 5
            } else i++
        }
        return if (found && acc[0] > 0) acc else null
    }

    // ------------------------------------------------------------------ basket (en.wikipedia)

    private val winPct = Regex("""\{\{\s*Winning percentage\s*\|\s*([\d,]+)\s*\|\s*([\d,]+)""", RegexOption.IGNORE_CASE)

    fun parseBasketEn(wikitext: String): Parsed {
        val text = stripRefs(wikitext)
        val sec = section(text) { Regex("""coaching\s+record|coaching\s+statistics""", RegexOption.IGNORE_CASE).containsMatchIn(it) }
            ?: return Parsed(emptyList(), null)
        val records = mutableListOf<CoachRecord>()
        for ((title, body) in subsections(sec)) {
            val label = basketLabel(title, body)
            // College: righe {{CBB yearly record end | overall = 76–129}}.
            WikiTemplates.find(body, "CBB yearly record end").forEach { inner ->
                val overall = WikiTemplates.params(inner)["overall"].orEmpty()
                val m = Regex("""([\d,]+)\s*[–-]\s*([\d,]+)""").find(overall) ?: return@forEach
                val w = number(m.groupValues[1]) ?: 0; val l = number(m.groupValues[2]) ?: 0
                if (w + l > 0) records += CoachRecord("College (NCAA)", w + l, w, 0, l)
            }
            for (careerRow in careerRows(body)) {
                val wps = winPct.findAll(careerRow).map { (number(it.groupValues[1]) ?: 0) to (number(it.groupValues[2]) ?: 0) }.toList()
                if (wps.isNotEmpty()) {
                    val (w, l) = wps[0]
                    val isNba = label.startsWith("NBA")
                    if (w + l > 0) records += CoachRecord(if (isNba) "NBA stagione regolare" else label, w + l, w, 0, l)
                    if (isNba && wps.size >= 2) {
                        val (pw, pl) = wps[1]
                        if (pw + pl > 0) records += CoachRecord("NBA playoff", pw + pl, pw, 0, pl)
                    }
                } else {
                    // "Career||1023|||815|||208||.797": partite, vinte, perse.
                    val nums = careerRow.substringAfter("Career").split("|").mapNotNull { number(it) }
                    if (nums.size >= 3 && nums[1] + nums[2] > 0) records += CoachRecord(label, nums[1] + nums[2], nums[1], 0, nums[2])
                }
            }
        }
        val total = records.reduceOrNull { a, b -> a + b }?.copy(label = "Totale")
        return Parsed(records, total)
    }

    /** Testo delle righe "Career" delle tabelle (fino alla riga successiva o alla fine tabella). */
    private fun careerRows(body: String): List<String> =
        Regex("""\|[^\n]*\bCareer\b[\s\S]*?(?=\n\|-|\n\|\}|\{\{s-end|\z)""", RegexOption.IGNORE_CASE)
            .findAll(body).map { it.value }.toList()

    private fun basketLabel(title: String, body: String): String {
        val t = title.lowercase()
        return when {
            t.contains("nba") || (t.isBlank() && body.contains("NBA coach statistics", ignoreCase = true)) -> "NBA"
            t.contains("euroleague") || t.contains("euroliga") || (t.isBlank() && body.contains("Euroleague coach statistics", ignoreCase = true)) -> "Eurolega"
            t.contains("regional") || t.contains("adriatic") || t.contains("aba") -> "Leghe regionali"
            t.contains("domestic") || t.contains("league") -> "Campionati nazionali"
            t.contains("national") -> "Nazionale"
            t.contains("college") -> "College (NCAA)"
            t.isBlank() -> "Club"
            else -> title.trim()
        }
    }

    // ------------------------------------------------------------------ basket (it.wikipedia, ripiego)

    fun parseBasketIt(wikitext: String): Parsed {
        val text = stripRefs(wikitext)
        val sec = section(text) { it.trim().lowercase().startsWith("statistiche") } ?: return Parsed(emptyList(), null)
        val records = mutableListOf<CoachRecord>()
        for ((title, body) in subsections(sec)) {
            if (title.lowercase().contains("giocatore")) continue
            body.split("{|").drop(1).forEach { table ->
                val label = title.ifBlank { "Club" }.trim()
                val rows = table.substringBefore("|}").split(Regex("""\n\|-[^\n]*"""))
                val careerRow = rows.firstOrNull { it.contains("Carriera") }
                val (w, l) = if (careerRow != null) {
                    val nums = careerRow.substringAfter("Carriera").split("|", "!").mapNotNull { number(it) }
                    if (nums.size >= 2) nums[0] to nums[1] else 0 to 0
                } else {
                    // Somma delle stagioni: riga "{{Basket Squadra}}" e poi "|V||P||% V||G||...".
                    rows.filter { it.contains("{{Basket") }.fold(0 to 0) { acc, r ->
                        val dataLine = r.lines().firstOrNull { it.startsWith("|") && !it.startsWith("|-") } ?: return@fold acc
                        val nums = dataLine.trimStart('|').split("||").mapNotNull { number(it) }
                        if (nums.size >= 2) (acc.first + nums[0]) to (acc.second + nums[1]) else acc
                    }
                }
                if (w + l > 0) records += CoachRecord(label, w + l, w, 0, l)
            }
        }
        val total = records.reduceOrNull { a, b -> a + b }?.copy(label = "Totale")
        return Parsed(records, total)
    }
}
