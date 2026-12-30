// Copyright © Roberto Di Flumeri
package com.scouttable.app.data.lookup

import java.text.Normalizer

/**
 * Chiave di confronto dei nomi di club: le fonti scrivono la stessa squadra in modi diversi
 * ("Barcellona" su it.wikipedia, "Barcelona" su TheSportsDB, "FC Barcelona" su FBref; "PSG" e
 * "Paris Saint-Germain"). Con il confronto esatto lo stemma già salvato per un giocatore non
 * veniva riusato per un compagno di squadra e l'app chiedeva di caricarlo di nuovo.
 */
object ClubNames {

    private val diacritics = Regex("\\p{Mn}+")
    private val nonAlnum = Regex("[^a-z0-9]+")

    // Sigle societarie e parole generiche che non distinguono un club. "United", "City", "Real"
    // restano: Manchester United e Manchester City sono squadre diverse.
    private val noise = setOf(
        "fc", "cf", "ac", "afc", "sc", "ssc", "as", "ss", "us", "cd", "ud", "sd", "rc", "rcd", "sv", "vfb", "vfl",
        "bc", "bk", "kk", "club", "calcio", "football", "futbol", "futebol", "basketball", "basket", "de", "the",
        "e", "1909", "1893", "1899", "1900", "1913", "1907", "1904",
    )

    // Nome italiano / sigla / variante -> nome comune (dopo aver tolto le sigle societarie).
    private val aliases = mapOf(
        "barcellona" to "barcelona",
        "psg" to "paris saint germain", "paris sg" to "paris saint germain",
        "internazionale" to "inter", "inter milan" to "inter", "internazionale milano" to "inter",
        "bayern monaco" to "bayern", "bayern munich" to "bayern", "bayern munchen" to "bayern", "bayern munchen 1900" to "bayern",
        "siviglia" to "sevilla", "seville" to "sevilla",
        "atletico de madrid" to "atletico madrid", "atletico" to "atletico madrid",
        "man utd" to "manchester united", "man united" to "manchester united", "manchester utd" to "manchester united",
        "man city" to "manchester city",
        "tottenham hotspur" to "tottenham", "spurs" to "tottenham",
        "wolverhampton wanderers" to "wolverhampton", "wolves" to "wolverhampton",
        "leeds" to "leeds united", "newcastle" to "newcastle united", "west ham" to "west ham united",
        "lilla" to "lille", "lille osc" to "lille", "marsiglia" to "marseille", "olympique marseille" to "marseille",
        "olympique de marseille" to "marseille", "lione" to "lyon", "olympique lyonnais" to "lyon", "olympique lyon" to "lyon",
        "club bruges" to "brugge", "bruges" to "brugge", "club brugge kv" to "brugge",
        "werder brema" to "werder bremen", "colonia" to "koln", "cologne" to "koln", "amburgo" to "hamburger",
        "hamburg" to "hamburger", "hamburger sv" to "hamburger", "stoccarda" to "stuttgart",
        "borussia monchengladbach" to "monchengladbach", "gladbach" to "monchengladbach",
        "dortmund" to "borussia dortmund", "bvb" to "borussia dortmund",
        "leverkusen" to "bayer leverkusen", "bayer 04 leverkusen" to "bayer leverkusen",
        "stella rossa" to "red star belgrade", "crvena zvezda" to "red star belgrade",
        "steaua bucarest" to "steaua bucuresti", "dinamo zagabria" to "dinamo zagreb", "dinamo kiev" to "dynamo kyiv",
        "dynamo kiev" to "dynamo kyiv", "dinamo mosca" to "dynamo moscow", "spartak mosca" to "spartak moscow",
        "cska mosca" to "cska moscow", "sporting lisbona" to "sporting cp", "sporting" to "sporting cp",
        "sporting clube portugal" to "sporting cp", "olympiakos" to "olympiacos", "sl benfica" to "benfica",
        "sport lisboa benfica" to "benfica", "psv eindhoven" to "psv", "galatasaray sk" to "galatasaray",
        "fenerbahce sk" to "fenerbahce", "besiktas jk" to "besiktas", "zenit san pietroburgo" to "zenit",
        "zenit saint petersburg" to "zenit", "shakhtar donetsk" to "shakhtar", "celtic glasgow" to "celtic",
        "glasgow rangers" to "rangers", "salisburgo" to "salzburg", "red bull salzburg" to "salzburg",
        "rb salzburg" to "salzburg", "rb lipsia" to "rb leipzig", "lipsia" to "rb leipzig", "leipzig" to "rb leipzig",
        "athletic bilbao" to "athletic bilbao", "athletic" to "athletic bilbao", "valencia" to "valencia",
        "villareal" to "villarreal", "betis" to "real betis", "betis siviglia" to "real betis", "real betis balompie" to "real betis",
        "sociedad" to "real sociedad", "monaco" to "monaco", "as monaco" to "monaco",
        "napoli" to "napoli", "hellas verona" to "verona", "chievo verona" to "chievo",
    )

    fun key(name: String?): String {
        if (name.isNullOrBlank()) return ""
        val plain = Normalizer.normalize(name, Normalizer.Form.NFD).replace(diacritics, "")
            .lowercase().replace(nonAlnum, " ").trim()
        aliases[plain]?.let { return it }
        val stripped = plain.split(' ').filter { it.isNotBlank() && it !in noise }.joinToString(" ")
            .ifBlank { plain }
        return aliases[stripped] ?: stripped
    }

    // Sigla di 3 lettere maiuscole in fondo al nome ("Fenerbahce FEN", "Olimpia Milano OLI",
    // "Chicago BNJ", "Real Madrid (RMA)" o attaccata "Olimpia MilanoOLI"): si toglie SEMPRE.
    // Il resto del nome deve contenere almeno una minuscola, così le squadre scritte tutte in
    // maiuscolo ("ASVEL", "CSKA", "UCAM") non vengono troncate.
    private val trailingCodeSpaced = Regex("""^(.*\p{Ll}.*?)[\s\u00A0]+\(?\p{Lu}{3}\)?$""")
    private val trailingCodeGlued = Regex("""^(.*\p{Ll})\p{Lu}{3}$""")

    // Squadra scritta tutta in maiuscolo con la sua sigla in fondo ("ASVEL ASV", "PAOK (PAO)"): si
    // toglie solo se la sigla sono le prime 3 lettere del nome, per non troncare nomi veri.
    private val trailingCodeUpper = Regex("""^((\p{Lu}{3})[^\p{Ll}]*?)[\s\u00A0]+\(?\2\)?$""")

    // Settore femminile tra parentesi in fondo al nome ("Juventus (W)", "Barcelona (women)"): si toglie,
    // lo dice già la scheda del giocatore.
    private val settore = Regex(
        """\s*[(\[]\s*(?:w|f|women|women['’]?s|ladies|femm?\.?|femminile|feminine|féminines?|femenino)\s*[)\]]\s*$""",
        RegexOption.IGNORE_CASE,
    )

    /** Nome del club senza la sigla finale di 3 lettere maiuscole (vedi [trailingCodeSpaced]). */
    fun clean(name: String?): String {
        val intero = name?.trim().orEmpty()
        val t = intero.replace(settore, "").trim().ifBlank { intero }
        val m = trailingCodeSpaced.matchEntire(t) ?: trailingCodeGlued.matchEntire(t)
            ?: trailingCodeUpper.matchEntire(t) ?: return t
        val base = m.groupValues[1].trim().trimEnd('-', ',', '·').trim()
        return base.ifBlank { t }
    }

    /** Stessa squadra scritta in modo diverso (vedi [key]). */
    fun same(a: String?, b: String?): Boolean {
        val ka = key(a)
        return ka.isNotEmpty() && ka == key(b)
    }
}
