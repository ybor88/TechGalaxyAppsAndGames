// Parly — correzioni di fine sessione e parole nuove. © Roberto Di Flumeri
package com.parly.app.dominio

import com.parly.app.i18n.tr
import org.json.JSONArray
import org.json.JSONObject

data class Correzione(val frase: String, val corretta: String, val spiegazione: String)
data class ParolaNuova(val parola: String, val significato: String, val esempio: String)

data class Revisione(
    val errori: List<Correzione>,
    val parole: List<ParolaNuova>,
    val commento: String,
) {
    fun json(): JSONObject = JSONObject()
        .put("errori", JSONArray().apply {
            errori.forEach { put(JSONObject().put("frase", it.frase).put("corretta", it.corretta).put("spiegazione", it.spiegazione)) }
        })
        .put("parole", JSONArray().apply {
            parole.forEach { put(JSONObject().put("parola", it.parola).put("significato", it.significato).put("esempio", it.esempio)) }
        })
        .put("commento", commento)

    companion object {
        val VUOTA = Revisione(emptyList(), emptyList(), "")

        /** Legge la risposta del modello: accetta anche testo attorno al JSON. */
        fun daTesto(testo: String): Revisione? {
            val inizio = testo.indexOf('{')
            val fine = testo.lastIndexOf('}')
            if (inizio < 0 || fine <= inizio) return null
            return try {
                daJson(JSONObject(testo.substring(inizio, fine + 1)))
            } catch (e: Exception) {
                null
            }
        }

        fun daJson(o: JSONObject): Revisione {
            val errori = mutableListOf<Correzione>()
            o.optJSONArray("errori")?.let { a ->
                for (i in 0 until a.length()) {
                    val e = a.optJSONObject(i) ?: continue
                    val frase = e.optString("frase").trim()
                    val corretta = e.optString("corretta").trim()
                    if (frase.isEmpty() || corretta.isEmpty()) continue
                    if (normalizza(frase) == normalizza(corretta)) continue
                    errori += Correzione(frase, corretta, e.optString("spiegazione").trim())
                }
            }
            val parole = mutableListOf<ParolaNuova>()
            o.optJSONArray("parole")?.let { a ->
                for (i in 0 until a.length()) {
                    val p = a.optJSONObject(i) ?: continue
                    val parola = p.optString("parola").trim()
                    if (parola.isEmpty()) continue
                    parole += ParolaNuova(parola, p.optString("significato").trim(), p.optString("esempio").trim())
                }
            }
            return Revisione(errori, parole, o.optString("commento").trim())
        }

        fun normalizza(s: String) = s.lowercase().replace(Regex("""[^a-z0-9' ]"""), "").replace(Regex("""\s+"""), " ").trim()
    }
}

/**
 * Correttore senza IA per la modalità demo: riconosce gli errori più tipici
 * di chi parla italiano. Con la chiave IA la correzione la fa il modello.
 */
object CorrettoreBase {
    private data class Regola(val trova: Regex, val sostituisci: (MatchResult) -> String, val spiegazione: String)

    private const val DURATA = """(?:\d+|a|one|two|three|four|five|six|seven|eight|nine|ten) (?:years?|months?|weeks?|days?)"""
    private val ING = mapOf("work" to "working", "live" to "living", "study" to "studying", "teach" to "teaching", "play" to "playing")
    private val PERFETTO = mapOf(
        "i am" to "I have", "i'm" to "I have", "we are" to "we have", "we're" to "we have",
        "they are" to "they have", "they're" to "they have", "you are" to "you have", "you're" to "you have",
    )

    private val regole get() = listOf(
        Regola(Regex("""\bi have (\d+) years\b""", RegexOption.IGNORE_CASE), { "I am ${it.groupValues[1]} years old" },
            tr("Age is expressed with the verb \"to be\": I am 30 years old, not \"I have\".", "L'età si dice con il verbo \"to be\": I am 30 years old, non \"I have\".")),
        Regola(Regex("""\bi am agree\b""", RegexOption.IGNORE_CASE), { "I agree" },
            tr("\"Agree\" is already a verb: say \"I agree\", without \"am\".", "\"Agree\" è già un verbo: si dice \"I agree\", senza \"am\".")),
        Regola(Regex("""\b(he|she|it) don't\b""", RegexOption.IGNORE_CASE), { "${it.groupValues[1]} doesn't" },
            tr("The third person singular takes \"doesn't\".", "Alla terza persona singolare si usa \"doesn't\".")),
        Regola(Regex("""\bpeople is\b""", RegexOption.IGNORE_CASE), { "people are" },
            tr("\"People\" is plural: people are.", "\"People\" è plurale: people are.")),
        Regola(Regex("""\bexplain me\b""", RegexOption.IGNORE_CASE), { "explain to me" },
            tr("\"Explain\" needs \"to\": explain to me / explain it to me.", "Con \"explain\" serve \"to\": explain to me / explain it to me.")),
        Regola(Regex("""\binformations\b""", RegexOption.IGNORE_CASE), { "information" },
            tr("\"Information\" has no plural: some information.", "\"Information\" non ha il plurale: some information.")),
        Regola(Regex("""\badvices\b""", RegexOption.IGNORE_CASE), { "advice" },
            tr("\"Advice\" has no plural: some advice, a piece of advice.", "\"Advice\" non ha il plurale: some advice, a piece of advice.")),
        Regola(Regex("""\bdepends? from\b""", RegexOption.IGNORE_CASE), { it.value.replace(Regex("from", RegexOption.IGNORE_CASE), "on") },
            tr("Say \"depend on\", not \"depend from\".", "Si dice \"depend on\", non \"depend from\".")),
        Regola(Regex("""\bmake a question\b""", RegexOption.IGNORE_CASE), { "ask a question" },
            tr("You \"ask\" a question, you don't \"make\" it: ask a question.", "Le domande si \"ask\", non si \"make\": ask a question.")),
        Regola(Regex("""\bI (work|live|study|teach|play)\b(.*?)\bsince ($DURATA)""", RegexOption.IGNORE_CASE),
            { "I have been ${ING.getValue(it.groupValues[1].lowercase())}${it.groupValues[2]}for ${it.groupValues[3]}" },
            tr("For something that started in the past and is still going on, use the present perfect continuous (I have been working) and, for the duration, \"for\" (for 5 years); \"since\" goes with a specific point in time (since 2020).", "Per qualcosa iniziato nel passato e che continua si usa il present perfect continuous (I have been working) e, per la durata, \"for\" (for 5 years); \"since\" va con un momento preciso (since 2020).")),
        Regola(Regex("""\b(I am|I'm|we are|we're|they are|they're|you are|you're)\b(.*?)\bsince ($DURATA)""", RegexOption.IGNORE_CASE),
            { "${PERFETTO.getValue(it.groupValues[1].lowercase())} been${it.groupValues[2]}for ${it.groupValues[3]}" },
            tr("For a situation that started in the past and is still true, use the present perfect (I have been) and, for the duration, \"for\" (for 3 years); \"since\" goes with a specific point in time (since 2020).", "Per una situazione iniziata nel passato e ancora vera si usa il present perfect (I have been) e, per la durata, \"for\" (for 3 years); \"since\" va con un momento preciso (since 2020).")),
        Regola(Regex("""\b(he|she) is\b(.*?)\bsince ($DURATA)""", RegexOption.IGNORE_CASE),
            { "${it.groupValues[1]} has been${it.groupValues[2]}for ${it.groupValues[3]}" },
            tr("For a situation that started in the past and is still true, use the present perfect (she has been) and, for the duration, \"for\"; \"since\" goes with a specific point in time.", "Per una situazione iniziata nel passato e ancora vera si usa il present perfect (she has been) e, per la durata, \"for\"; \"since\" va con un momento preciso.")),
        Regola(Regex("""\bi'?m used to (go|work|play|live|eat)\b""", RegexOption.IGNORE_CASE), { "I usually ${it.groupValues[1]}" },
            tr("For a present habit use \"I usually\"; \"I'm used to\" means \"being accustomed to\" and takes -ing.", "Per un'abitudine al presente si usa \"I usually\"; \"I'm used to\" significa \"sono abituato a\" e vuole -ing.")),
        Regola(Regex("""\bthe (life|nature|people) is\b""", RegexOption.IGNORE_CASE), { "${it.groupValues[1]} is" },
            tr("With general concepts English doesn't use \"the\": life is, nature is.", "Con i concetti generali in inglese non si mette \"the\": life is, nature is.")),
        Regola(Regex("""\bi will go there tomorrow morning at (\d+)\b""", RegexOption.IGNORE_CASE), { "I'm going there tomorrow morning at ${it.groupValues[1]}" },
            tr("For plans already decided, the present continuous is more natural: I'm going...", "Per piani già decisi è più naturale il present continuous: I'm going...")),
        Regola(Regex("""\bhow is called\b""", RegexOption.IGNORE_CASE), { "what is it called" },
            tr("Say \"What is it called?\", not \"How is called\".", "Si dice \"What is it called?\", non \"How is called\".")),
        Regola(Regex("""\bi'm boring\b""", RegexOption.IGNORE_CASE), { "I'm bored" },
            tr("\"I'm bored\" = you feel bored; \"I'm boring\" = you are a boring person.", "\"I'm bored\" = mi annoio; \"I'm boring\" = sono noioso.")),
    )

    fun correggi(frasiUtente: List<String>): List<Correzione> {
        val risultato = mutableListOf<Correzione>()
        for (frase in frasiUtente) {
            var corretta = frase
            val spiegazioni = mutableListOf<String>()
            for (r in regole) {
                if (r.trova.containsMatchIn(corretta)) {
                    corretta = r.trova.replace(corretta, r.sostituisci)
                    spiegazioni += r.spiegazione
                }
            }
            if (spiegazioni.isNotEmpty()) risultato += Correzione(frase, maiuscola(corretta), spiegazioni.joinToString(" "))
        }
        return risultato.take(8)
    }

    private fun maiuscola(s: String) = s.replaceFirstChar { it.uppercase() }
}
