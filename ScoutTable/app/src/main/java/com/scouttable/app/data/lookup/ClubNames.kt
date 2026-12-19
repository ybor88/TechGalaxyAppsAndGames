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

    // Sigla di 3 lettere maiuscole attaccata in fondo al nome dopo l'aggiornamento delle squadre:
    // la fonte la ricava dalle PRIME TRE LETTERE del nome ("Fenerbahce FEN", "Olimpia Milano OLI").
    // Si toglie SOLO in quel caso; se le tre lettere non sono l'inizio del nome sono parte del nome
    // vero e restano ("Chicago BNJ" resta così: altrimenti sarebbe "CHI").
    private val trailingCode = Regex("""^(.*\p{Ll}.*?)[\s\u00A0]+\(?(\p{Lu}{3})\)?$""")

    /** Prime [n] lettere del nome in maiuscolo, senza accenti, spazi e segni (es. "Fenerbahçe" -> "FEN"). */
    private fun firstLetters(name: String, n: Int): String =
        Normalizer.normalize(name, Normalizer.Form.NFD).replace(diacritics, "")
            .filter { it.isLetter() }.take(n).uppercase()

    /** Nome del club senza la sigla finale fatta dalle prime tre lettere del nome (vedi [trailingCode]). */
    fun clean(name: String?): String {
        val t = name?.trim().orEmpty()
        val m = trailingCode.matchEntire(t) ?: return t
        val base = m.groupValues[1].trim()
        val code = m.groupValues[2]
        return if (base.isNotBlank() && firstLetters(base, code.length) == code) base else t
    }

    /** Stessa squadra scritta in modo diverso (vedi [key]). */
    fun same(a: String?, b: String?): Boolean {
        val ka = key(a)
        return ka.isNotEmpty() && ka == key(b)
    }
}
