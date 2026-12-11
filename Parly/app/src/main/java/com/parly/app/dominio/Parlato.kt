// Parly — aiuti per il parlato: frasi in streaming e richieste di ripetere. © Roberto Di Flumeri
package com.parly.app.dominio

/**
 * Riceve il testo del modello a pezzi (streaming) e restituisce le frasi complete,
 * così la voce inizia a parlare appena la prima frase è pronta.
 */
class DivisoreFrasi {
    private val buffer = StringBuilder()

    /** Aggiunge un pezzo di testo e restituisce le frasi già complete. */
    fun aggiungi(pezzo: String): List<String> {
        buffer.append(pezzo)
        val frasi = mutableListOf<String>()
        var inizio = 0
        var i = 0
        while (i < buffer.length) {
            val c = buffer[i]
            if (c == '.' || c == '?' || c == '!') {
                // fine frase solo se segue uno spazio (evita "3.5", "Mr.Smith", "...")
                val dopo = if (i + 1 < buffer.length) buffer[i + 1] else null
                if (dopo != null && dopo.isWhitespace() && !abbreviazione(buffer, inizio, i)) {
                    val frase = buffer.substring(inizio, i + 1).trim()
                    if (frase.isNotEmpty()) frasi += frase
                    inizio = i + 1
                }
            }
            i++
        }
        if (inizio > 0) buffer.delete(0, inizio)
        return frasi
    }

    /** Restituisce l'ultimo pezzo rimasto, a fine risposta. */
    fun chiudi(): String? {
        val resto = buffer.toString().trim()
        buffer.clear()
        return resto.ifEmpty { null }
    }

    private fun abbreviazione(b: CharSequence, inizio: Int, punto: Int): Boolean {
        if (b[punto] != '.') return false
        var s = punto - 1
        while (s >= inizio && b[s].isLetter()) s--
        val parola = b.substring(s + 1, punto).lowercase()
        return parola in ABBREVIAZIONI
    }

    companion object {
        private val ABBREVIAZIONI = setOf("mr", "mrs", "ms", "dr", "st", "vs", "etc", "e.g", "i.e")
    }
}

object Parlato {
    private val FRASI_NON_CAPITO = listOf(
        "sorry", "pardon", "can you repeat", "could you repeat", "repeat please", "say that again",
        "i don't understand", "i didn't understand", "i do not understand", "i don't get it",
        "slower", "slowly", "what do you mean", "what does", "non ho capito", "non capisco", "ripeti",
    )

    /** true se l'utente chiede di ripetere o dice di non aver capito. */
    fun nonHaCapito(testo: String): Boolean {
        val t = testo.lowercase().trim().trimEnd('?', '!', '.')
        if (t == "what" || t == "sorry" || t == "huh" || t == "eh") return true
        return FRASI_NON_CAPITO.any { t.contains(it) } && t.split(" ").size <= 10
    }

    /** Toglie dal testo del modello ciò che la voce non deve leggere (markdown, parentesi). */
    fun perVoce(testo: String): String = testo
        .replace(Regex("""\[[^\]]*\]"""), "")
        .replace(Regex("""\*+|_{2,}|#+|`+"""), "")
        .replace(Regex("""\s+"""), " ")
        .trim()

    /** Numero di parole pronunciate, per le statistiche. */
    fun parole(testo: String): Int = testo.split(Regex("""\s+""")).count { it.any(Char::isLetterOrDigit) }
}
