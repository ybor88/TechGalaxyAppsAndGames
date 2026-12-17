// LifeHub AI — frasi in inglese: le parole chiave (date, orari, importi, verbi, domande) vengono riportate
// nella forma che il motore italiano già capisce; il resto del testo (titoli, descrizioni) resta com'è.
// Esempi: "Meeting tomorrow at 10am" → "Meeting domani alle 10:00", "I spent 20 euros on fuel" → "ho speso 20 euro on fuel".
// © Roberto Di Flumeri
package com.lifehub.ai.dominio

object LinguaggioEn {

    private val giorni = listOf("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")
    private val giorniIt = listOf("lunedi", "martedi", "mercoledi", "giovedi", "venerdi", "sabato", "domenica")
    private val mesi = listOf("january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december")
    private val mesiIt = listOf("gennaio", "febbraio", "marzo", "aprile", "maggio", "giugno", "luglio", "agosto", "settembre", "ottobre", "novembre", "dicembre")
    private val numeri = mapOf("a" to "1", "an" to "1", "one" to "1", "two" to "2", "three" to "3", "four" to "4", "five" to "5",
        "six" to "6", "seven" to "7", "eight" to "8", "nine" to "9", "ten" to "10")

    private fun re(p: String) = Regex(p, RegexOption.IGNORE_CASE)

    /** Sostituzioni fisse, nell'ordine: prima le espressioni più lunghe. */
    private val fisse: List<Pair<Regex, String>> = listOf(
        // saluti, ringraziamenti, aiuto
        re("^\\s*(hello|hi|hey|good (morning|afternoon|evening))\\b") to "ciao",
        re("\\b(thanks|thank you|cheers)\\b") to "grazie",
        re("\\bwhat can you do\\b") to "cosa sai fare",
        // creazioni (prima le spese: "add an expense of 20 euros")
        re("\\b(add|new) (an )?expense( of)?\\b") to "uscita di",
        re("\\b(add|new) (an )?income( of)?\\b") to "entrata di",
        re("^\\s*(please\\s+)?remind me to\\b") to "ricordami di",
        re("^\\s*(please\\s+)?remind me\\b") to "ricordami",
        re("^\\s*(please\\s+)?(add|put)\\b") to "aggiungi",
        re("^\\s*(please\\s+)?create\\b") to "crea",
        re("^\\s*(please\\s+)?(note down|write down|note)\\b") to "segna",
        re("^\\s*(please\\s+)?(schedule|book|set up)\\b") to "programma",
        re("^\\s*i (need|have|must|ought) to\\b|^\\s*i must\\b|^\\s*i've got to\\b|^\\s*i have got to\\b") to "devo",
        re("\\bto my (agenda|calendar)\\b|\\bin my (agenda|calendar)\\b") to "in agenda",
        re("\\b(to|in) my (tasks|to-?do list)\\b") to "tra le attivita",
        re("\\bhigh priority\\b") to "priorita alta",
        re("\\blow priority\\b") to "priorita bassa",
        re("\\b(urgent|asap)\\b") to "urgente",
        re("\\bimportant\\b") to "importante",
        re("\\b(no rush|whenever i can|when i can)\\b") to "con calma",
        re("\\b(schedule|calendar)\\b") to "agenda",
        // domande
        re("\\bwhat do i (have|need) to do\\b|\\bwhat('s| is)? (left )?to do\\b|\\bwhat should i do\\b|\\bwhat are my tasks\\b") to "cosa devo fare",
        re("\\bhow much (did i|have i|i) spen[dt]\\b|\\bhow much do i spend\\b|\\bmy (spending|expenses)\\b") to "quanto ho speso",
        re("\\bhow much (do i have|is|have i got) left\\b") to "quanto mi resta",
        re("\\b(which|what) documents?\\b") to "quali documenti",
        re("\\bexpir(e|es|ing|y|ed)\\b|\\bdue to expire\\b|\\brenewals?\\b") to "scadono",
        re("\\bhow (can|could|do) i save( money)?\\b|\\bsave money\\b") to "come posso risparmiare",
        re("\\b(tips|advice|suggestions)\\b") to "consigli",
        re("\\b(what do i have|what have i got|what's on|what is on|what's planned|what is planned)\\b") to "cosa ho",
        re("\\bam i free\\b|\\bdo i have time\\b") to "sono libero",
        re("\\b(summary|overview|my day)\\b") to "riepilogo",
        re("\\bbalance\\b") to "saldo",
        re("\\bfinances?\\b") to "finanze",
        re("\\bgoals?\\b") to "obiettivi",
        re("\\bhealth\\b") to "salute",
        re("\\bhabits?\\b") to "abitudini",
        re("\\b(workouts?|exercise|physical activity)\\b") to "allenamenti",
        re("\\b(appointments?|events)\\b") to "impegni",
        re("\\blast month\\b") to "mese scorso",
        re("\\bthis month\\b") to "questo mese",
        re("\\bthis week\\b") to "questa settimana",
        re("^\\s*(show me|show|tell me|list)\\b") to "mostra",
        re("^\\s*which\\b") to "quali",
        re("^\\s*how much\\b") to "quanto",
        re("^\\s*how many\\b") to "quanti",
        re("^\\s*(how is|how are|how's)\\b") to "come va",
        re("^\\s*what\\b") to "cosa",
        // denaro
        re("\\bi (spent|have spent|paid|bought)\\b") to "ho speso",
        re("\\b(spent|paid|bought)\\b") to "speso",
        re("\\bi (received|earned|got paid|was paid)\\b") to "ho ricevuto",
        re("\\b(received|earned|got paid)\\b") to "ricevuto",
        re("\\b(payslip|paycheck|pay cheque)\\b") to "busta paga",
        re("\\bsalary\\b") to "stipendio",
        re("(\\d)\\s*(euros?|eur)\\b") to "\$1 euro",
        // orari a parole
        re("\\b(at\\s+)?(noon|midday)\\b") to "mezzogiorno",
        re("\\b(at\\s+)?midnight\\b") to "mezzanotte",
        re("\\bin the morning\\b") to "del mattino",
        re("\\bin the afternoon\\b") to "del pomeriggio",
        re("\\bin the evening\\b") to "di sera",
        re("\\bat night\\b") to "di notte",
        // giorni
        re("\\b(the )?day after tomorrow\\b") to "dopodomani",
        re("\\btomorrow\\b") to "domani",
        re("\\btoday\\b") to "oggi",
        re("\\b(tonight|this evening)\\b") to "stasera",
        re("\\bthis morning\\b") to "stamattina",
        re("\\byesterday\\b") to "ieri",
        re("\\bnext week\\b") to "settimana prossima",
        re("\\b(at |by )?(the )?end of (the )?month\\b") to "fine mese",
    )

    /** Riporta in "italiano per il motore" le parti riconosciute di una frase inglese. */
    fun inItaliano(testo: String): String {
        var t = " " + testo.trim() + " "
        // 3pm, 10:30 am, at 9 am → "alle 15:00"
        t = re("\\b(?:at\\s+)?(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm|a\\.m\\.|p\\.m\\.)(?=\\W)").replace(t) { m ->
            var h = m.groupValues[1].toInt() % 12
            if (m.groupValues[3].lowercase().startsWith("p")) h += 12
            " alle %02d:%s ".format(h, m.groupValues[2].ifEmpty { "00" })
        }
        // at 10, at 10:30 → alle 10, alle 10:30
        t = re("\\bat\\s+(\\d{1,2}(?:[:.]\\d{2})?)\\b").replace(t) { " alle ${it.groupValues[1]} " }
        // in 3 days / in a week / in two months → tra 3 giorni / tra 1 settimane / tra 2 mesi
        t = re("\\bin\\s+(\\d{1,2}|${numeri.keys.joinToString("|")})\\s+(days?|weeks?|months?)\\b").replace(t) { m ->
            val n = numeri[m.groupValues[1].lowercase()] ?: m.groupValues[1]
            val u = m.groupValues[2].lowercase()
            " tra $n " + when { u.startsWith("day") -> "giorni"; u.startsWith("week") -> "settimane"; else -> "mesi" } + " "
        }
        // on Friday, next Monday, this Sunday → venerdi, lunedi prossimo, domenica
        t = re("\\b(?:on\\s+)?(?:(next|this)\\s+)?(${giorni.joinToString("|")})\\b").replace(t) { m ->
            val g = giorniIt[giorni.indexOf(m.groupValues[2].lowercase())]
            " " + if (m.groupValues[1].equals("next", true)) "$g prossimo" else g
        }
        // 15 March, 15th of March, March 15th → 15 marzo
        val mesiRe = mesi.joinToString("|")
        t = re("\\b(?:on\\s+)?(?:the\\s+)?(\\d{1,2})(?:st|nd|rd|th)?\\s+(?:of\\s+)?($mesiRe)(?:\\s+(\\d{4}))?\\b").replace(t) { m ->
            " ${m.groupValues[1]} ${mesiIt[mesi.indexOf(m.groupValues[2].lowercase())]} ${m.groupValues[3]} "
        }
        t = re("\\b(?:on\\s+)?($mesiRe)\\s+(\\d{1,2})(?:st|nd|rd|th)?(?:,?\\s+(\\d{4}))?\\b").replace(t) { m ->
            " ${m.groupValues[2]} ${mesiIt[mesi.indexOf(m.groupValues[1].lowercase())]} ${m.groupValues[3]} "
        }
        // on the 15th → il 15
        t = re("\\bon\\s+the\\s+(\\d{1,2})(?:st|nd|rd|th)\\b").replace(t) { " il ${it.groupValues[1]} " }
        for ((r, s) in fisse) t = r.replace(t, s)
        return t.replace(Regex("\\s+"), " ").trim()
    }

    /** Parole inglesi rimaste in testa a descrizioni e titoli ("at the supermarket" → "supermarket"). */
    val preposizioniIniziali = Regex("(?i)^(?:at the|at|on the|on|for the|for|to the|to|in the|in|from the|from|of)\\s+")
}
