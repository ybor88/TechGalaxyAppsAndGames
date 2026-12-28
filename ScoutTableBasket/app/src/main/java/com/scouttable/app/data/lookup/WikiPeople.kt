// Copyright © Roberto Di Flumeri
package com.scouttable.app.data.lookup

import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject

/** Utilità Wikipedia condivise (allenatori, ricerca giocatori): foto della voce e nazione dall'aggettivo italiano. */
object WikiPeople {
    private const val USER_AGENT = "ScoutTableApp/1.0 (Android scouting app)"

    /** Foto dell'atleta: miniatura della voce (REST "page/summary"), altrimenti il file dell'infobox. */
    suspend fun photoUrl(title: String, imageFile: String?, lang: String = "it"): String? = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = URLEncoder.encode(title.replace(' ', '_'), "UTF-8")
            val request = Request.Builder()
                .url("https://$lang.wikipedia.org/api/rest_v1/page/summary/$encoded")
                .header("User-Agent", USER_AGENT)
                .build()
            lookupHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val json = JSONObject(response.body?.string() ?: return@use null)
                json.optJSONObject("thumbnail")?.optString("source")?.ifBlank { null }
                    ?: json.optJSONObject("originalimage")?.optString("source")?.ifBlank { null }
            }
        }.getOrNull() ?: imageFile?.let {
            "https://commons.wikimedia.org/wiki/Special:FilePath/" + URLEncoder.encode(it.replace(' ', '_'), "UTF-8") + "?width=300"
        }
    }

    private val italianDemonyms = mapOf(
        "statunitense" to "United States", "canadese" to "Canada", "messicano" to "Mexico", "messicana" to "Mexico",
        "giapponese" to "Japan", "britannico" to "United Kingdom", "britannica" to "United Kingdom", "inglese" to "England",
        "scozzese" to "Scotland", "gallese" to "Wales", "irlandese" to "Ireland", "nordirlandese" to "Northern Ireland",
        "italiano" to "Italy", "italiana" to "Italy", "tedesco" to "Germany", "tedesca" to "Germany",
        "francese" to "France", "australiano" to "Australia", "australiana" to "Australia", "neozelandese" to "New Zealand",
        "portoricano" to "Puerto Rico", "portoricana" to "Puerto Rico", "samoano" to "Samoa", "indiano" to "India",
        "sudafricano" to "South Africa", "spagnolo" to "Spain", "austriaco" to "Austria", "svizzero" to "Switzerland",
        "olandese" to "Netherlands", "belga" to "Belgium", "svedese" to "Sweden", "russo" to "Russia", "brasiliano" to "Brazil",
    )

    internal fun countryFromItalianDemonym(raw: String): String {
        val first = raw.split(',', '/', ' ').firstOrNull { it.isNotBlank() }.orEmpty()
        return italianDemonyms[first] ?: italianDemonyms[raw.trim()] ?: ""
    }
}


/** Utilità minime per i template del wikitext: ricerca con graffe bilanciate e parametri. */
internal object WikiTemplates {

    /** Contenuto (senza le graffe esterne) di ogni template [name] nel testo, annidati compresi. */
    fun find(text: String, name: String): List<String> =
        findMatching(text) { it.equals(name, ignoreCase = true) }

    /** Come [find], per i template il cui nome inizia con [prefix] (es. "Carriera "). */
    fun findPrefixed(text: String, prefix: String): List<String> =
        findMatching(text) { it.startsWith(prefix, ignoreCase = true) }

    private fun findMatching(text: String, accept: (String) -> Boolean): List<String> {
        val out = mutableListOf<String>()
        var i = text.indexOf("{{")
        while (i >= 0) {
            val end = closing(text, i)
            if (end < 0) break
            val inner = text.substring(i + 2, end)
            val name = inner.substringBefore('|').substringBefore('\n').trim()
            if (accept(name)) out += inner
            i = text.indexOf("{{", i + 2)
        }
        return out
    }

    /** Indice delle "}}" che chiudono le "{{" in [start], -1 se non bilanciate. */
    private fun closing(text: String, start: Int): Int {
        var depth = 0
        var i = start
        while (i < text.length - 1) {
            when {
                text.startsWith("{{", i) -> { depth++; i += 2 }
                text.startsWith("}}", i) -> {
                    depth--
                    if (depth == 0) return i
                    i += 2
                }
                else -> i++
            }
        }
        return -1
    }

    /** Parti separate dai "|" di primo livello (non dentro altri template o wikilink). */
    fun split(inner: String): List<String> {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var braces = 0
        var brackets = 0
        var i = 0
        while (i < inner.length) {
            when {
                inner.startsWith("{{", i) -> { braces++; current.append("{{"); i += 2; continue }
                inner.startsWith("}}", i) -> { braces--; current.append("}}"); i += 2; continue }
                inner.startsWith("[[", i) -> { brackets++; current.append("[["); i += 2; continue }
                inner.startsWith("]]", i) -> { brackets--; current.append("]]"); i += 2; continue }
                inner[i] == '|' && braces == 0 && brackets == 0 -> { parts += current.toString(); current.clear() }
                else -> current.append(inner[i])
            }
            i++
        }
        parts += current.toString()
        return parts
    }

    /** Parametri con nome ("chiave = valore"), chiavi in minuscolo senza spazi. */
    fun params(inner: String): Map<String, String> =
        split(inner).drop(1).mapNotNull { part ->
            val eq = part.indexOf('=')
            if (eq <= 0) return@mapNotNull null
            val key = part.substring(0, eq).trim().lowercase().replace(" ", "")
            if (key.isEmpty() || key.contains('{') || key.contains('[')) null else key to part.substring(eq + 1).trim()
        }.toMap()

    private val refRegex = Regex("""<ref[^>]*/>|<ref[^>]*>.*?</ref>""", RegexOption.DOT_MATCHES_ALL)
    private val linkRegex = Regex("""\[\[([^\]|]+)(?:\|([^\]]*))?]]""")

    /** Testo leggibile: senza ref, tag, grassetti; i link diventano il testo mostrato; i template
     *  con un solo argomento diventano quell'argomento ({{F1|1991}} -> 1991), gli altri spariscono. */
    fun clean(raw: String): String {
        var s = raw.replace(refRegex, "")
        // Immagini incorporate ("[[File:Cintura.png|center|100px|didascalia]]"): non sono testo.
        s = s.replace(Regex("""\[\[(?:File|Image|Immagine|Categoria|Category):(?:[^\[\]]|\[\[[^\]]*]])*]]""", RegexOption.IGNORE_CASE), "")
        s = s.replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), ", ")
        s = s.replace(Regex("""<[^>]+>"""), "")
        s = s.replace("'''", "").replace("''", "")
        // Anni delle stagioni ({{MGP|2013|MotoGP}}, {{F1|1991}}): l'anno, anche con un secondo argomento.
        s = s.replace(Regex("""\{\{\s*(?:MGP|F1)\s*\|\s*(\d{4})[^\{\}]*\}\}""", RegexOption.IGNORE_CASE)) { it.groupValues[1] }
        // Bandiere ({{Bandiera|DEU}}): non sono testo, vanno tolte prima della regola "un solo argomento".
        s = s.replace(Regex("""\{\{\s*(?:bandiera|band|flagicon|flag)\s*\|[^\{\}]*\}\}""", RegexOption.IGNORE_CASE), "")
        repeat(3) {
            s = s.replace(Regex("""\{\{\s*formatnum:\s*([^\}]*)\}\}""", RegexOption.IGNORE_CASE)) { it.groupValues[1] }
            s = s.replace(Regex("""\{\{[^\{\}|]*\|([^\{\}|]*)\}\}""")) { it.groupValues[1] }
            s = s.replace(Regex("""\{\{[^\{\}]*\}\}"""), "")
        }
        s = linkRegex.replace(s) { m -> m.groupValues[2].ifBlank { m.groupValues[1] } }
        s = s.replace("&nbsp;", " ")
        return s.replace(Regex("""\s+"""), " ").trim().trim(',').trim()
    }

    private val numberRegex = Regex("""\d{1,3}(?:[.  ]\d{3})+(?!\d)|\d+""")

    /** Primo numero del valore ("308 (306 partenze)" -> 308, "'''7''' (1994, ...)" -> 7, "1.566" -> 1566). */
    fun firstNumber(raw: String?): Int {
        if (raw.isNullOrBlank()) return 0
        val m = numberRegex.find(clean(raw)) ?: return 0
        return m.value.filter(Char::isDigit).toIntOrNull() ?: 0
    }

    /** "50 [44]" o "104 (43)" -> (numero, KO tra parentesi); 0 se assenti. */
    fun numberAndBracket(raw: String?): Pair<Int, Int> {
        if (raw.isNullOrBlank()) return 0 to 0
        val text = clean(raw)
        // KO tra quadre (pugilato, "50 [44]") o tonde (kickboxing, "104 (43)").
        val main = firstNumber(text.substringBefore('[').substringBefore('('))
        val bracket = Regex("""[\[(]\s*(\d+)""").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        return main to bracket
    }
}
