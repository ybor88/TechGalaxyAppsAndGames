// CookForge — modelli dei dati e lettura dal JSON del server AIForge. © Roberto Di Flumeri
package com.cookforge.app.dati

import org.json.JSONArray
import org.json.JSONObject

data class Ingrediente(val nome: String, val quantita: String = "")

data class Autore(val id: Int, val nome: String, val avatar: String? = null)

data class Ricetta(
    val id: Int,
    val titolo: String,
    val intro: String,
    val foto: String?,
    val minuti: Int,
    val porzioni: Int,
    val difficolta: String,
    val tag: List<String>,
    val conIa: Boolean,
    val like: Int,
    val cucinata: Int,
    val cucinataSettimana: Int?,
    val commenti: Int,
    val autore: Autore,
    val piace: Boolean,
    val preferita: Boolean,
    val cucinataOggi: Boolean,
    val url: String,
    val corrispondenze: Int?,
    // solo nel dettaglio
    val ingredienti: List<Ingrediente> = emptyList(),
    val passaggi: List<String> = emptyList(),
    val fonteNome: String = "",
    val fonteUrl: String = "",
    val mia: Boolean = false,
)

data class Commento(val id: Int, val testo: String, val autore: Autore, val data: String)

/** Ricetta trovata sul web: solo anteprima (titolo, foto, ingredienti) e link alla fonte. */
data class RicettaWeb(
    val id: String,
    val titolo: String,
    val foto: String?,
    val zona: String,
    val categoria: String,
    val ingredienti: List<Ingrediente>,
    val corrispondenze: Int,
    val fonteUrl: String,
    val fonteNome: String,
)

/** Ricetta in scrittura: nuova, modificata o generata dall'IA. */
data class Bozza(
    val id: Int? = null,
    val titolo: String = "",
    val intro: String = "",
    val minuti: Int = 0,
    val porzioni: Int = 2,
    val difficolta: String = "facile",
    val tag: List<String> = emptyList(),
    val ingredienti: List<Ingrediente> = listOf(Ingrediente("")),
    val passaggi: List<String> = listOf(""),
    val conIa: Boolean = false,
    val fonteNome: String = "",
    val fonteUrl: String = "",
    val fotoAttuale: String? = null,
)

data class Prodotto(val codice: String, val nome: String, val marca: String, val quantita: String, val immagine: String?, val ingrediente: String)

data class Utente(val id: Int, val nome: String, val email: String, val avatar: String?)

data class AutoreProfilo(val autore: Autore, val bio: String, val dal: String, val like: Int, val cucinate: Int, val ricette: List<Ricetta>)

object Lettore {
    val DIFFICOLTA = listOf("facile", "media", "difficile")

    fun autore(o: JSONObject?): Autore =
        Autore(o?.optInt("id") ?: 0, o?.optString("name").orEmpty(), o?.stringaONull("avatar"))

    fun ingredienti(a: JSONArray?): List<Ingrediente> = (0 until (a?.length() ?: 0)).mapNotNull { i ->
        val o = a!!.optJSONObject(i) ?: return@mapNotNull null
        Ingrediente(o.optString("name"), o.optString("qty")).takeIf { it.nome.isNotBlank() }
    }

    fun stringhe(a: JSONArray?): List<String> = (0 until (a?.length() ?: 0)).map { a!!.optString(it) }.filter { it.isNotBlank() }

    fun ricetta(o: JSONObject): Ricetta = Ricetta(
        id = o.optInt("id"),
        titolo = o.optString("title"),
        intro = o.optString("intro"),
        foto = o.stringaONull("photo"),
        minuti = o.optInt("minutes"),
        porzioni = o.optInt("servings"),
        difficolta = o.optString("difficulty", "facile"),
        tag = stringhe(o.optJSONArray("tags")),
        conIa = o.optBoolean("ai_assisted"),
        like = o.optInt("likes"),
        cucinata = o.optInt("cooked"),
        cucinataSettimana = if (o.isNull("week_cooked")) null else o.optInt("week_cooked"),
        commenti = o.optInt("comments"),
        autore = autore(o.optJSONObject("author")),
        piace = o.optBoolean("liked"),
        preferita = o.optBoolean("favorite"),
        cucinataOggi = o.optBoolean("cooked_today"),
        url = o.optString("url"),
        corrispondenze = if (o.has("match")) o.optInt("match") else null,
        ingredienti = ingredienti(o.optJSONArray("ingredients")),
        passaggi = stringhe(o.optJSONArray("steps")),
        fonteNome = o.optString("source_name"),
        fonteUrl = o.optString("source_url"),
        mia = o.optBoolean("mine"),
    )

    fun ricette(a: JSONArray?): List<Ricetta> = (0 until (a?.length() ?: 0)).mapNotNull { a!!.optJSONObject(it)?.let(::ricetta) }

    fun commenti(a: JSONArray?): List<Commento> = (0 until (a?.length() ?: 0)).mapNotNull { i ->
        val o = a!!.optJSONObject(i) ?: return@mapNotNull null
        Commento(o.optInt("id"), o.optString("body"), autore(o.optJSONObject("author")), o.optString("created_at"))
    }

    fun ricetteWeb(a: JSONArray?): List<RicettaWeb> = (0 until (a?.length() ?: 0)).mapNotNull { i ->
        val o = a!!.optJSONObject(i) ?: return@mapNotNull null
        RicettaWeb(
            o.optString("id"), o.optString("title"), o.stringaONull("photo"), o.optString("area"), o.optString("category"),
            ingredienti(o.optJSONArray("ingredients")), o.optInt("match"), o.optString("source_url"), o.optString("source_name"),
        )
    }

    /** Bozza dalla ricetta generata dall'IA (POST /cookforge/ai/recipe). */
    fun bozzaIa(o: JSONObject): Bozza = Bozza(
        titolo = o.optString("title"),
        intro = o.optString("intro"),
        minuti = o.optInt("minutes"),
        porzioni = o.optInt("servings").takeIf { it > 0 } ?: 2,
        difficolta = o.optString("difficulty").takeIf { it in DIFFICOLTA } ?: "facile",
        tag = stringhe(o.optJSONArray("tags")),
        ingredienti = ingredienti(o.optJSONArray("ingredients")).ifEmpty { listOf(Ingrediente("")) },
        passaggi = stringhe(o.optJSONArray("steps")).ifEmpty { listOf("") },
        conIa = true,
    )

    fun bozzaDa(r: Ricetta): Bozza = Bozza(
        id = r.id, titolo = r.titolo, intro = r.intro, minuti = r.minuti, porzioni = r.porzioni, difficolta = r.difficolta,
        tag = r.tag, ingredienti = r.ingredienti.ifEmpty { listOf(Ingrediente("")) }, passaggi = r.passaggi.ifEmpty { listOf("") },
        conIa = r.conIa, fonteNome = r.fonteNome, fonteUrl = r.fonteUrl, fotoAttuale = r.foto,
    )

    /** Dati della bozza nel formato atteso da POST /cookforge/recipes. */
    fun json(b: Bozza): JSONObject = JSONObject().apply {
        b.id?.let { put("id", it) }
        put("title", b.titolo.trim())
        put("intro", b.intro.trim())
        put("minutes", b.minuti)
        put("servings", b.porzioni)
        put("difficulty", b.difficolta)
        put("tags", JSONArray(b.tag))
        put("ingredients", JSONArray(b.ingredienti.filter { it.nome.isNotBlank() }.map { JSONObject().put("name", it.nome.trim()).put("qty", it.quantita.trim()) }))
        put("steps", JSONArray(b.passaggi.map { it.trim() }.filter { it.isNotEmpty() }))
        put("ai_assisted", b.conIa)
        put("source_name", b.fonteNome.trim())
        put("source_url", b.fonteUrl.trim())
    }

    fun prodotto(o: JSONObject): Prodotto = Prodotto(
        o.optString("code"), o.optString("name"), o.optString("brand"), o.optString("quantity"), o.stringaONull("image"), o.optString("ingredient"),
    )

    fun utente(o: JSONObject): Utente = Utente(o.optInt("id"), o.optString("name"), o.optString("email"), o.stringaONull("avatar_url"))

    fun profilo(o: JSONObject): AutoreProfilo {
        val a = o.optJSONObject("author") ?: JSONObject()
        return AutoreProfilo(autore(a), a.optString("bio").takeIf { it != "null" }.orEmpty(), a.optString("since"), a.optInt("likes"), a.optInt("cooked"), ricette(o.optJSONArray("recipes")))
    }
}

/** Ingredienti scritti a mano: "zucchine, uova e parmigiano" → [zucchine, uova, parmigiano]. */
object ListaIngredienti {
    fun dividi(testo: String): List<String> = testo
        .split(',', ';', '\n', '+')
        .flatMap { it.split(Regex("\\s+e\\s+", RegexOption.IGNORE_CASE)) }
        .map { it.trim().trim('.', '-').lowercase() }
        .filter { it.length in 2..60 }
        .distinct()

    fun aggiungi(lista: List<String>, nuovi: List<String>): List<String> =
        (lista + nuovi.map { it.trim().lowercase() }.filter { it.isNotEmpty() }).distinct().take(20)
}

internal fun JSONObject.stringaONull(chiave: String): String? =
    if (isNull(chiave)) null else optString(chiave).takeIf { it.isNotBlank() && it != "null" }
