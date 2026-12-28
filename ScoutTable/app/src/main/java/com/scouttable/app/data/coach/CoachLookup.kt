// Copyright © Roberto Di Flumeri
package com.scouttable.app.data.coach

import com.scouttable.app.data.Sport
import com.scouttable.app.data.lookup.WikiTemplates
import com.scouttable.app.data.lookup.WikiPeople
import com.scouttable.app.data.lookup.WikipediaItCareerStats
import com.scouttable.app.data.lookup.countryFromCode
import com.scouttable.app.data.lookup.countryFromDemonym
import com.scouttable.app.data.lookup.lookupHttpClient
import java.net.URLDecoder
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject

/**
 * Cerca un allenatore su Wikipedia (da link o da nome) e ne legge il bilancio di carriera:
 * calcio da it.wikipedia ("Statistiche da allenatore"), basket da en.wikipedia ("Coaching record")
 * con ripiego su it.wikipedia. Vedi [CoachStats] per la lettura delle tabelle.
 */
object CoachLookup {

    private const val USER_AGENT = "ScoutTableApp/1.0 (Android scouting app)"

    sealed class Result {
        data class Found(val coach: Coach) : Result()
        data class NotFound(val message: String) : Result()
    }

    /** "Nome" o link Wikipedia (it/en) -> lingua e titolo della voce. */
    private data class Page(val lang: String, val title: String)

    private fun pageFromLink(input: String): Page? {
        val m = Regex("""(\w+)(?:\.m)?\.wikipedia\.org/wiki/([^?#\s]+)""", RegexOption.IGNORE_CASE).find(input) ?: return null
        return Page(m.groupValues[1].lowercase(), URLDecoder.decode(m.groupValues[2], "UTF-8").replace('_', ' ').trim())
    }

    suspend fun lookup(sport: Sport, input: String, existingId: String? = null): Result = withContext(Dispatchers.IO) {
        val line = input.trim()
        if (line.isBlank()) return@withContext Result.NotFound("riga vuota")
        val link = pageFromLink(line)
        val wantLang = if (sport.isBasket) "en" else "it"
        // Titolo nella lingua della fonte: link diretto, traduzione con i langlinks o ricerca per nome.
        val title = when {
            link == null -> search(wantLang, line, if (sport.isBasket) "basketball coach" else "allenatore calcio")
            link.lang == wantLang -> link.title
            else -> WikipediaItCareerStats.linkedTitle(link.lang, link.title, wantLang)
        }
        var parsed = CoachStats.Parsed(emptyList(), null)
        var page: Pair<String, String>? = null
        var lang = wantLang
        if (title != null) {
            page = raw(wantLang, title)
            page?.let { (_, text) ->
                parsed = if (sport.isBasket) CoachStats.parseBasketEn(text) else CoachStats.parseCalcio(text)
            }
        }
        // Basket: se en.wikipedia non ha la tabella, la voce italiana ("Statistiche").
        if (sport.isBasket && parsed.isEmpty) {
            val itTitle = when {
                link?.lang == "it" -> link.title
                title != null -> WikipediaItCareerStats.linkedTitle("en", title, "it")
                else -> search("it", line, "allenatore pallacanestro")
            }
            itTitle?.let { raw("it", it) }?.let { itPage ->
                val itParsed = CoachStats.parseBasketIt(itPage.second)
                if (!itParsed.isEmpty) { parsed = itParsed; page = itPage; lang = "it" }
            }
        }
        val (pageTitle, text) = page ?: return@withContext Result.NotFound("voce Wikipedia non trovata")
        if (parsed.isEmpty) return@withContext Result.NotFound("nella voce non ci sono statistiche da allenatore")
        val total = parsed.total!!
        val bio = if (lang == "it") bioIt(text) else bioEn(text)
        val coach = Coach(
            id = existingId ?: java.util.UUID.randomUUID().toString(),
            sport = sport,
            nome = bio.nome.ifBlank { pageTitle.replace(Regex("""\s*\([^)]*\)"""), "") },
            anno = bio.anno,
            nazione = com.scouttable.app.data.lookup.normalizeBirthCountry(bio.nazione),
            squadra = bio.squadra.ifBlank { parsed.records.lastOrNull { !it.label.startsWith("Nazionale") && !it.label.startsWith("NBA") && it.label != "Eurolega" }?.label.orEmpty() },
            fotoUrl = WikiPeople.photoUrl(pageTitle, null, lang),
            partite = total.partite,
            vinte = total.vinte,
            pareggiate = total.pareggiate,
            perse = total.perse,
            dettaglio = CoachRecord.encode(parsed.records),
            sourceUrl = "https://$lang.wikipedia.org/wiki/" + pageTitle.replace(' ', '_'),
            updatedAt = System.currentTimeMillis(),
        )
        Result.Found(coach)
    }

    private data class Bio(val nome: String, val anno: Int, val nazione: String, val squadra: String)

    private fun bioIt(text: String): Bio {
        val sportivo = WikiTemplates.find(text, "Sportivo").firstOrNull()?.let(WikiTemplates::params).orEmpty()
        val bio = WikiTemplates.find(text, "Bio").firstOrNull()?.let(WikiTemplates::params).orEmpty()
        val squadraRaw = sportivo["squadra"].orEmpty()
        val squadra = Regex("""\{\{\s*Naz(?:NB)?\s*\|[^|}]*\|\s*([A-Z]{3})""").find(squadraRaw)?.let { m ->
            "Nazionale " + (countryFromCode(m.groupValues[1]) ?: m.groupValues[1])
        } ?: Regex("""\{\{\s*(?:Calcio|Basket)\s+([^|}]+)""").find(squadraRaw)?.groupValues?.get(1)?.trim()
            ?: WikiTemplates.clean(squadraRaw)
        val nome = WikiTemplates.clean(sportivo["nome"].orEmpty())
        val anno = Regex("""\d{4}""").find(bio["annonascita"].orEmpty())?.value?.toIntOrNull() ?: 0
        val naz = WikiPeople.countryFromItalianDemonym(WikiTemplates.clean(bio["nazionalità"] ?: bio["nazionalita"] ?: "").lowercase())
        return Bio(nome, anno, naz, squadra)
    }

    private fun bioEn(text: String): Bio {
        val box = WikiTemplates.findPrefixed(text, "Infobox").firstOrNull()?.let(WikiTemplates::params).orEmpty()
        val anno = Regex("""\b(1[89]\d\d|20\d\d)\b""").find(box["birth_date"].orEmpty())?.value?.toIntOrNull() ?: 0
        val nationality = WikiTemplates.clean(box["nationality"].orEmpty())
        // "Čačak, SR Serbia, Yugoslavia": per gli stati che non esistono più si usa la repubblica.
        val parts = WikiTemplates.clean(box["birth_place"].orEmpty()).split(',').map { it.trim() }.filter { it.isNotBlank() }
        val defunct = setOf("yugoslavia", "sfr yugoslavia", "fr yugoslavia", "soviet union", "ussr", "czechoslovakia")
        val place = (if (parts.size >= 2 && parts.last().lowercase() in defunct) parts[parts.size - 2] else parts.lastOrNull().orEmpty())
            .replace(Regex("""^(?:SR|SFR|PR|SAP|Socialist Republic of|People's Republic of)\s+"""), "")
            .replace(Regex("""\s+SSR$|\s+SFSR$"""), "").trim()
            .let { if (it == "West Germany" || it == "East Germany") "Germany" else it }
        val naz = countryFromDemonym(nationality) ?: when (place.uppercase().replace(".", "")) {
            "US", "USA", "UNITED STATES" -> "United States"
            else -> place
        }
        val squadra = WikiTemplates.clean(box["team"] ?: box["current_team"] ?: "")
        return Bio(WikiTemplates.clean(box["name"].orEmpty()), anno, naz, squadra)
    }

    /** Wikitesto della voce (segue i redirect): (titolo, testo). */
    private fun raw(lang: String, title: String, redirectsLeft: Int = 2): Pair<String, String>? = runCatching {
        val encoded = URLEncoder.encode(title.replace(' ', '_'), "UTF-8")
        val request = Request.Builder()
            .url("https://$lang.wikipedia.org/w/index.php?title=$encoded&action=raw")
            .header("User-Agent", USER_AGENT)
            .build()
        lookupHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use null
            val body = response.body?.string() ?: return@use null
            val redirect = Regex("""^#(?:REDIRECT|RINVIA)\s*:?\s*\[\[([^\]|#]+)""", RegexOption.IGNORE_CASE).find(body.trim())
            if (redirect != null) {
                if (redirectsLeft <= 0) return@use null
                return@use raw(lang, redirect.groupValues[1].trim(), redirectsLeft - 1)
            }
            title to body
        }
    }.getOrNull()

    /** Primo risultato della ricerca Wikipedia per "[name] [hint]", poi per il solo nome. */
    private fun search(lang: String, name: String, hint: String): String? =
        searchOnce(lang, "$name $hint") ?: searchOnce(lang, name)

    private fun searchOnce(lang: String, query: String): String? = runCatching {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val request = Request.Builder()
            .url("https://$lang.wikipedia.org/w/api.php?action=query&list=search&srlimit=1&format=json&srsearch=$encoded")
            .header("User-Agent", USER_AGENT)
            .build()
        lookupHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use null
            JSONObject(response.body?.string() ?: return@use null)
                .optJSONObject("query")?.optJSONArray("search")?.optJSONObject(0)?.optString("title")?.ifBlank { null }
        }
    }.getOrNull()
}
