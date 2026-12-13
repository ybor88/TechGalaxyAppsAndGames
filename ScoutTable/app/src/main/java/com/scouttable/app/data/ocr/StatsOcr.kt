// Copyright © Roberto Di Flumeri
package com.scouttable.app.data.ocr

import com.scouttable.app.data.Sport
import java.text.Normalizer
import kotlin.math.abs

/** Una parola letta nell'immagine, con il suo riquadro in pixel. */
data class OcrWord(val text: String, val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val centerX: Int get() = (left + right) / 2
    val centerY: Int get() = (top + bottom) / 2
    val height: Int get() = (bottom - top).coerceAtLeast(1)
    val width: Int get() = (right - left).coerceAtLeast(1)
}

/** Una riga di testo letta nell'immagine: il testo intero e le sue parole. */
data class OcrLine(val text: String, val words: List<OcrWord>) {
    val left: Int get() = words.minOfOrNull { it.left } ?: 0
    val right: Int get() = words.maxOfOrNull { it.right } ?: 0
    val top: Int get() = words.minOfOrNull { it.top } ?: 0
    val bottom: Int get() = words.maxOfOrNull { it.bottom } ?: 0
    val centerY: Int get() = (top + bottom) / 2
    val height: Int get() = (bottom - top).coerceAtLeast(1)
}

/**
 * Come riconoscere una statistica nel testo: [keys] sono etichette per esteso (italiano e inglese,
 * es. "presenze", "games played") cercate nelle righe "etichetta valore"; [abbr] sono le sigle delle
 * intestazioni di tabella (es. "GP", "PTS"), cercate come parole intere sopra una colonna di numeri.
 * [national]: statistica della Nazionale (le righe che parlano di Nazionale vanno solo a queste).
 */
data class OcrSpec(val keys: List<String>, val abbr: List<String> = emptyList(), val national: Boolean = false)

/**
 * Statistiche lette da un'immagine (screenshot di una tabella di carriera, scheda di un sito,
 * foto di un tabellino): il testo arriva dall'OCR ([StatsImageReader]) e qui si abbina alle
 * statistiche dello sport.
 *
 * Due modi, nell'ordine:
 * 1. tabella: una sigla d'intestazione (GP, G, A, PTS, HR, TD…) con sotto una colonna di numeri; si
 *    prende il numero sulla riga del totale ("Totale", "Career", "Carriera"…) o, senza riga di
 *    totale, il più alto della colonna (le statistiche di carriera sono cumulative);
 * 2. righe "etichetta valore" ("Presenze 512", "Touchdown: 64", "1.234 punti"), anche con il
 *    valore su una riga a parte, a destra o subito sotto l'etichetta.
 */
object StatsOcr {

    private val totalWords = setOf("totale", "totali", "total", "totals", "career", "carriera", "tot", "tot.")
    private val nationalMarkers = listOf("nazional", "national", "internazional", "international", "caps")

    // Interi: "512", "3,465", "1.566", "1 234"; non i decimali ("30.1", ".310").
    private val integerRegex = Regex("""(?<![\d.,])(\d{1,3}(?:[.,   ]\d{3})+|\d+)(?!\d|[.,]\d)""")

    /** Intero di un testo ("3,465" -> 3465), null se non è un numero intero. */
    fun parseInt(raw: String): Int? {
        val t = raw.trim().trim(':', ';', '(', ')', '*', '†')
        val m = integerRegex.matchEntire(t) ?: return null
        return m.groupValues[1].filter(Char::isDigit).toIntOrNull()
    }

    private fun normalize(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("""\p{Mn}+"""), "")

    /** Posizione dell'etichetta [key] come parola intera in [text] (già normalizzato), null se assente. */
    private fun findKey(text: String, key: String): IntRange? =
        Regex("""(?<![\p{L}])""" + Regex.escape(normalize(key)) + """(?![\p{L}])""").find(text)?.range

    private fun isAbbr(word: String, abbr: String): Boolean {
        val w = word.trim().trim(':', '.', '(', ')')
        // Le sigle di una lettera (G, A, H, W, K) solo maiuscole e identiche: troppo facili da confondere.
        return if (abbr.length == 1) w == abbr else w.equals(abbr, ignoreCase = true)
    }

    /** Valori trovati: indice della statistica in [specs] -> numero letto. */
    fun extract(lines: List<OcrLine>, specs: List<OcrSpec>): Map<Int, Int> {
        val result = linkedMapOf<Int, Int>()
        val words = lines.flatMap { it.words }
        fromTable(words, specs, result)
        fromLabels(lines, specs, result)
        return result
    }

    private fun fromTable(words: List<OcrWord>, specs: List<OcrSpec>, result: MutableMap<Int, Int>) {
        val usedHeaders = mutableSetOf<OcrWord>()
        specs.forEachIndexed { i, spec ->
            if (i in result || spec.abbr.isEmpty()) return@forEachIndexed
            val headers = words.filter { w -> w !in usedHeaders && spec.abbr.any { isAbbr(w.text, it) } }
            for (h in headers) {
                // Colonna: numeri sotto l'intestazione che ne sovrappongono la larghezza (allargata di
                // mezza altezza: i numeri allineati a destra o centrati sporgono un po').
                val pad = h.height / 2
                val column = words.filter { w ->
                    w.top >= h.bottom - h.height / 3 && w.left < h.right + pad && w.right > h.left - pad && parseInt(w.text) != null
                }
                if (column.isEmpty()) continue
                val totalRow = words.firstOrNull { it.top > h.bottom && normalize(it.text).trim(':', '.') in totalWords }
                val pick = totalRow?.let { t ->
                    column.filter { abs(it.centerY - t.centerY) <= maxOf(it.height, t.height) }.minByOrNull { abs(it.centerX - h.centerX) }
                } ?: column.maxByOrNull { parseInt(it.text) ?: 0 }
                val value = pick?.let { parseInt(it.text) } ?: continue
                result[i] = value
                usedHeaders += h
                break
            }
        }
    }

    private fun fromLabels(lines: List<OcrLine>, specs: List<OcrSpec>, result: MutableMap<Int, Int>) {
        for (line in lines) {
            val text = normalize(line.text)
            val national = nationalMarkers.any { it in text }
            // Tutte le etichette presenti nella riga, dalla più lunga: "gol in nazionale" batte "gol",
            // e una riga "Presenze 512 Gol 200" dà due statistiche.
            val found = specs.indices
                .filter { it !in result && specs[it].national == national }
                .flatMap { i -> specs[i].keys.mapNotNull { k -> findKey(text, k)?.let { Triple(i, k, it) } } }
                .sortedByDescending { it.third.last - it.third.first }
            val consumed = mutableListOf<IntRange>()
            val numbers = integerRegex.findAll(text).toList()
            for ((i, _, range) in found) {
                if (i in result || consumed.any { it.first <= range.last && range.first <= it.last }) continue
                val value = numberNear(numbers, range, single = found.distinctBy { it.first }.size == 1)
                    ?: if (found.distinctBy { it.first }.size == 1) valueBeside(line, lines) else null
                if (value != null) {
                    result[i] = value
                    consumed += range
                }
            }
        }
    }

    /**
     * Il numero intero subito dopo l'etichetta nella riga; con una sola etichetta nella riga anche
     * l'ultimo prima ("1.234 punti").
     */
    private fun numberNear(numbers: List<MatchResult>, key: IntRange, single: Boolean): Int? {
        val after = numbers.firstOrNull { it.range.first > key.last }
        val before = if (single) numbers.lastOrNull { it.range.last < key.first } else null
        return (after ?: before)?.groupValues?.get(1)?.filter(Char::isDigit)?.toIntOrNull()
    }

    /** Valore su una riga a parte: un numero solo sulla stessa altezza a destra, o subito sotto. */
    private fun valueBeside(label: OcrLine, lines: List<OcrLine>): Int? {
        val numeric = lines.filter { it !== label && parseInt(it.text) != null }
        val right = numeric.filter { it.left >= label.right - label.height && abs(it.centerY - label.centerY) <= label.height }
            .minByOrNull { it.left - label.right }
        if (right != null) return parseInt(right.text)
        val below = numeric.filter { it.top >= label.bottom - label.height / 3 && it.top - label.bottom <= label.height * 2 &&
            it.right >= label.left && it.left <= label.right }
            .minByOrNull { it.top }
        return below?.let { parseInt(it.text) }
    }

    // ---------------------------------------------------------------- etichette per statistica

    /**
     * Come riconoscere nel testo la statistica con etichetta [label] (le etichette dei campi dei
     * dialoghi di modifica, es. "Gol nei club", "Touchdown", "Presenze in Nazionale") per [sport].
     */
    fun specFor(sport: Sport, label: String): OcrSpec {
        val l = normalize(label)
        val national = "nazional" in l
        fun spec(keys: List<String>, abbr: List<String> = emptyList()) = OcrSpec(keys, if (national) emptyList() else abbr, national)
        val gamesAbbr = buildList {
            addAll(listOf("GP", "PG", "MP", "APP", "APPS", "PRES"))
            // Baseball e football: "G" sono le partite; negli altri sport "G" sono i gol.
            if (sport == Sport.BASEBALL || sport == Sport.FOOTBALL) add("G")
        }
        return when {
            national && ("presenz" in l || "partit" in l) ->
                spec(listOf("presenze in nazionale", "partite in nazionale", "presenze nazionale", "international caps", "caps"))
            national && "gol subiti" in l -> spec(listOf("gol subiti in nazionale", "goals conceded"))
            national && "gol" in l -> spec(listOf("gol in nazionale", "reti in nazionale", "international goals", "goals"))
            national && "punti" in l -> spec(listOf("punti in nazionale", "international points", "points"))
            national && "assist" in l -> spec(listOf("assist in nazionale", "assists"))
            national && "rimbalzi" in l -> spec(listOf("rimbalzi in nazionale", "rebounds"))
            national && "palle recuperate" in l -> spec(listOf("palle recuperate in nazionale", "steals"))
            national && "minuti" in l -> spec(listOf("minuti in nazionale", "minutes"))
            "all-star" in l -> spec(listOf("all-star", "all star", "selezioni all-star"))
            "pro bowl" in l -> spec(listOf("pro bowl"))
            "all-pro" in l -> spec(listOf("all-pro", "all pro"))
            "mvp" in l -> spec(listOf("mvp", "most valuable player"))
            "super bowl" in l -> spec(listOf("super bowl", "super bowl vinti"))
            "touchdown" in l -> spec(listOf("touchdown", "touchdowns"), listOf("TD", "TDS"))
            "yard" in l -> spec(listOf("yard", "yards", "yard totali"), listOf("YDS", "YARDS"))
            "sack" in l -> spec(listOf("sack", "sacks"), listOf("SCK", "SACK", "SACKS"))
            "intercetti" in l -> spec(listOf("intercetti", "intercettazioni", "interceptions"), listOf("INT"))
            "fuoricampo" in l -> spec(listOf("fuoricampo", "home run", "home runs"), listOf("HR"))
            "rbi" in l || "battuti" in l -> spec(listOf("punti battuti", "runs batted in"), listOf("RBI"))
            "valide" in l -> spec(listOf("valide", "hits"), listOf("H"))
            "strikeout" in l -> spec(listOf("strikeout", "strikeouts", "eliminazioni al piatto"), listOf("SO", "K"))
            "lanciator" in l && "vittorie" in l -> spec(listOf("vittorie", "wins"), listOf("W"))
            "grandi giri" in l -> spec(listOf("grandi giri", "grandi giri vinti", "grand tours", "grand tour wins"))
            "tappe" in l -> spec(listOf("tappe", "tappe vinte", "stage wins", "stages"))
            "monumento" in l -> spec(listOf("classiche monumento", "monumento", "monuments"))
            "giri veloci" in l -> spec(listOf("giri veloci", "fastest laps"))
            "pole" in l -> spec(listOf("pole position", "pole", "poles"))
            "podi" in l -> spec(listOf("podi", "podiums", "podium"))
            "mondiali" in l -> spec(listOf("mondiali vinti", "mondiali", "titoli mondiali", "world championships", "world titles", "world champion"))
            "titoli" in l || "world series" in l || "stanley" in l ->
                spec(listOf("titoli vinti", "titoli", "trofei", "titles", "championships", "world series", "stanley cup"))
            "ko subit" in l -> spec(listOf("ko subiti", "sconfitte per ko", "persi per ko", "losses by knockout"))
            "per ko" in l -> spec(listOf("vittorie per ko", "vinti per ko", "by knockout", "knockouts", "ko"), listOf("KO", "KOS"))
            "pareggi" in l -> spec(listOf("pareggi", "draws", "draw"), listOf("D"))
            label.trim().equals("Persi", ignoreCase = true) -> spec(listOf("persi", "sconfitte", "losses", "loss"), listOf("L"))
            label.trim().equals("Vinti", ignoreCase = true) -> spec(listOf("vinti", "vittorie", "wins"), listOf("W"))
            "gare vinte" in l -> spec(listOf("gare vinte", "vittorie", "wins", "victories"), listOf("W", "WINS"))
            "gare disputate" in l -> spec(listOf("gare disputate", "gare", "gp disputati", "gran premi", "races", "starts", "entries"))
            "punti ottenuti" in l -> spec(listOf("punti ottenuti", "punti", "points", "career points"), listOf("PTS", "PT"))
            "incontri" in l -> spec(listOf("incontri disputati", "incontri", "total fights", "fights", "matches"))
            sport == Sport.CICLISMO && l == "vittorie" -> spec(listOf("vittorie", "wins", "victories"))
            "stagioni" in l -> spec(listOf("stagioni", "stagioni giocate", "seasons", "anni da professionista"), listOf("SEASONS", "YRS"))
            "gol subiti" in l -> spec(listOf("gol subiti", "reti subite", "goals conceded", "goals against"), listOf("GA", "GS"))
            "gol evitati" in l -> spec(listOf("gol evitati", "intercetti", "interceptions"))
            "tackle" in l -> spec(listOf("tackle", "tackles", "contrasti"), listOf("TKL", "COMB", "CMB", "TCKL"))
            "rimbalzi" in l -> spec(listOf("rimbalzi", "rebounds"), listOf("REB", "RB", "TRB", "RIMB"))
            "palle recuperate" in l -> spec(listOf("palle recuperate", "recuperi", "steals"), listOf("STL", "ST", "REC"))
            "assist" in l -> spec(listOf("assist", "assists"), listOf("A", "AST", "ASS"))
            "gol" in l -> spec(listOf("gol", "goals", "reti", "gol segnati"), listOf("G", "GLS", "GOL", "GF"))
            "punti" in l -> spec(listOf("punti", "points", "punti segnati"), listOf("PTS", "PT", "PUNTI"))
            "presenz" in l || "partit" in l -> spec(
                listOf("presenze", "partite", "partite giocate", "games played", "games", "appearances", "matches"),
                gamesAbbr,
            )
            else -> spec(listOf(label))
        }
    }
}
