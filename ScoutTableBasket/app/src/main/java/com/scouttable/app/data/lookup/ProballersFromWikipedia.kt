// Copyright © Roberto Di Flumeri
package com.scouttable.app.data.lookup

import java.net.URLEncoder
import okhttp3.Request
import org.json.JSONObject

/**
 * Fonte "Wikipedia + Proballers" del basket: dalla voce Wikipedia di un cestista ricava l'URL
 * della sua pagina Proballers, così l'utente incolla solo il link Wikipedia.
 *
 * Il link non è scritto nel wikitext: it.wikipedia lo genera nei "Collegamenti esterni" dai dati
 * di Wikidata (verificato su Gianmarco Pozzecco: .../player/5997, senza nome in coda). Ordine:
 * 1. link esterni della voce indicata (prop=extlinks);
 * 2. link esterni della voce nell'altra lingua (it <-> en);
 * 3. ID Proballers su Wikidata (proprietà P8548), che copre le voci senza il link a fondo pagina
 *    (verificato su Nicolò Melli: nessun link in voce, ID 46680 su Wikidata).
 */
object ProballersFromWikipedia {

    private const val USER_AGENT = "ScoutTableApp/1.0 (Android scouting app; contact: n/a)"
    private val proballersLink = Regex("""https?://(?:www\.)?proballers\.com/(?:[a-z]{2}/)?[^/\s"]+/[^/\s"]+/\d+(?:/[^?#\s"]*)?""", RegexOption.IGNORE_CASE)

    /** URL Proballers del giocatore della voce [title] su [lang].wikipedia, null se non c'è. */
    fun findUrl(lang: String, title: String): String? {
        val raw = extLink(lang, title)
            ?: (if (lang == "it") "en" else "it").let { otherLang ->
                WikipediaItCareerStats.linkedTitle(lang, title, otherLang)?.let { extLink(otherLang, it) }
            }
            ?: wikidataId(lang, title)?.let { "https://www.proballers.com/basketball/player/$it" }
            ?: return null
        return withSlug(ProballersCareerStats.canonicalProfileUrl(raw), title)
    }

    /**
     * Wikipedia e Wikidata danno l'URL senza nome in coda (".../player/5997"), ma Proballers lascia
     * quella forma ferma per sempre sulla verifica di Cloudflare ("Just a moment..."), mentre
     * ".../player/5997/gianmarco-pozzecco" si apre subito (verificato con Chrome su Pozzecco e Melli):
     * per questo la generazione non leggeva Proballers. Si aggiunge il nome come lo scrive
     * Proballers: minuscolo, senza accenti, parole separate da "-".
     */
    internal fun withSlug(url: String, title: String): String {
        if (!Regex("""/player/\d+/?$""").containsMatchIn(url)) return url
        val name = title.replace('_', ' ').replace(Regex("""\s*\([^)]*\)"""), "")
        val slug = java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFD)
            .replace(Regex("""\p{Mn}+"""), "")
            .lowercase()
            .replace(Regex("""[^a-z0-9]+"""), "-")
            .trim('-')
        return if (slug.isBlank()) url else url.trimEnd('/') + "/" + slug
    }

    private fun extLink(lang: String, title: String): String? = runCatching {
        val encoded = URLEncoder.encode(title, "UTF-8")
        val json = get("https://$lang.wikipedia.org/w/api.php?action=query&prop=extlinks&ellimit=500&redirects=1&format=json&titles=$encoded")
            ?: return@runCatching null
        val pages = json.optJSONObject("query")?.optJSONObject("pages") ?: return@runCatching null
        val page = pages.keys().asSequence().firstOrNull()?.let { pages.optJSONObject(it) } ?: return@runCatching null
        val links = page.optJSONArray("extlinks") ?: return@runCatching null
        (0 until links.length())
            .mapNotNull { links.optJSONObject(it)?.optString("*") }
            .firstNotNullOfOrNull { proballersLink.find(it)?.value }
            ?.replaceFirst(Regex("^http://", RegexOption.IGNORE_CASE), "https://")
    }.getOrNull()

    private fun wikidataId(lang: String, title: String): String? = runCatching {
        val encoded = URLEncoder.encode(title, "UTF-8")
        val json = get("https://www.wikidata.org/w/api.php?action=wbgetentities&sites=${lang}wiki&titles=$encoded&redirects=yes&props=claims&format=json")
            ?: return@runCatching null
        val entities = json.optJSONObject("entities") ?: return@runCatching null
        val entity = entities.keys().asSequence().firstOrNull()?.let { entities.optJSONObject(it) } ?: return@runCatching null
        entity.optJSONObject("claims")?.optJSONArray("P8548")?.optJSONObject(0)
            ?.optJSONObject("mainsnak")?.optJSONObject("datavalue")?.optString("value")
            ?.takeIf { it.matches(Regex("""\d+""")) }
    }.getOrNull()

    private fun get(url: String): JSONObject? {
        val request = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        return lookupHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) null else response.body?.string()?.let { JSONObject(it) }
        }
    }
}
