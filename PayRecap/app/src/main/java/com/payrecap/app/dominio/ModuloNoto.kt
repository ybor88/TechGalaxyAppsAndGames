// PayRecap — © Roberto Di Flumeri
package com.payrecap.app.dominio

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Il modulo di paga vidimato più diffuso (lo stesso del fac-simile INAIL): le caselle stanno sempre nello stesso posto.
 * Nelle immagini piccole le etichette sono illeggibili ma i numeri no: si riconosce il modulo da come sono disposti gli
 * importi, si rileggono da vicino le singole caselle e tra le letture vale quella che fa tornare i conti.
 * Stessa logica di Modulo in griglia.js nella versione web: se cambi una regola qui, cambiala anche là.
 */
object ModuloNoto {
    /** Dove sta il modulo nella pagina: origine e scala, in orizzontale e in verticale. */
    class Posto(val spie: Int, val x0: Double, val kx: Double, val y0: Double, val ky: Double)
    /** Un pezzo di pagina da rileggere; [id]: casella e numero della prova. */
    class Ritaglio(val id: String, val x0: Float, val y0: Float, val x1: Float, val y1: Float)

    private class Casella(val a: Double, val b: Double, val c: Double, val tipo: Char)
    private fun c(a: Int, b: Int, c: Int, tipo: Char) = Casella(a.toDouble(), b.toDouble(), c.toDouble(), tipo)
    // casella: sinistra, destra, altezza del testo, tipo; le misure sono quelle del fac-simile, 628 punti di larghezza
    private val CASELLE = linkedMapOf(
        "lordo" to c(238, 284, 778, 'n'), "tratt" to c(312, 358, 778, 'n'), "netto" to c(525, 573, 778, 'n'), "irpef1" to c(86, 128, 693, 'n'), "irpef2" to c(530, 571, 693, 'n'),
        "imponibile" to c(80, 126, 672, 'n'), "previdenziale" to c(66, 114, 583, 'n'), "inps" to c(240, 283, 608, 'n'), "altro" to c(240, 283, 619, 'n'), "contributi" to c(530, 573, 629, 'n'),
        "contratto" to c(274, 408, 151, 't'), "livello" to c(504, 526, 150, 'l'), "scadenza" to c(177, 224, 151, 't'), "fine" to c(226, 272, 151, 't'),
        "periodo" to c(375, 452, 64, 't'), "azienda" to c(54, 235, 65, 't'),
        "fAP" to c(54, 95, 216, 'p'), "fMAT" to c(98, 134, 216, 'p'), "fGOD" to c(135, 173, 216, 'p'), "fRES" to c(175, 224, 216, 'p'),
        "pAP" to c(227, 267, 216, 'p'), "pMAT" to c(271, 307, 216, 'p'), "pGOD" to c(309, 346, 216, 'p'), "pRES" to c(349, 397, 216, 'p'),
    )
    // bordo destro e altezza degli importi che identificano il modulo
    private val SPIE = listOf(281 to 778, 355 to 778, 571 to 778, 126 to 693, 569 to 693, 124 to 672, 190 to 672, 252 to 672, 570 to 629, 124 to 713, 112 to 583, 172 to 583, 570 to 583, 280 to 608)
    /** Solo la parte destra della casella, dove sta il numero. */
    private const val DESTRA = 999
    /** Prove per tipo di casella: spostamento in verticale, mezza altezza, margine a sinistra e a destra. */
    private val PROVE = mapOf(
        'n' to listOf(listOf(0, 5, 0, 0), listOf(0, 6, 0, 0), listOf(0, 7, 0, 0), listOf(0, 6, -4, 1)),
        't' to listOf(listOf(0, 5, 0, 0), listOf(0, 6, 0, 0), listOf(-1, 6, 0, 0), listOf(1, 6, 0, 0), listOf(0, 7, 0, 0)),
        'p' to listOf(listOf(0, 5, 0, 0), listOf(0, 6, 0, 0), listOf(0, 7, 0, 0), listOf(-1, 6, 0, 0), listOf(1, 6, 0, 0), listOf(0, 5, 2, 2), listOf(0, 6, 2, 2), listOf(0, 7, 2, 2), listOf(0, 6, -4, 2), listOf(0, 5, DESTRA, 0), listOf(0, 6, DESTRA, 0), listOf(-1, 6, DESTRA, 1), listOf(0, 7, DESTRA, 1)),
        'l' to listOf(listOf(0, 5, 0, 0), listOf(0, 6, 0, 0), listOf(0, 7, 0, 0), listOf(0, 5, 0, -8), listOf(0, 6, 0, -8), listOf(-1, 6, 0, -8), listOf(0, 7, 0, -8), listOf(0, 5, -1, -11), listOf(0, 6, -1, -11), listOf(-1, 5, -1, -11), listOf(0, 7, -1, -11)),
    )

    /** Origine e scala ai minimi quadrati. */
    private fun retta(l: List<Pair<Double, Double>>): Pair<Double, Double> {
        val mx = l.sumOf { it.first } / l.size; val my = l.sumOf { it.second } / l.size
        val b = l.sumOf { (it.first - mx) * (it.second - my) } / l.sumOf { (it.first - mx) * (it.first - mx) }
        return my - b * mx to b
    }

    fun trova(pezzi: List<Pezzo>): Posto? {
        val imp = pezzi.filter { it.casella == null && RE_IMPORTO.containsMatchIn(it.testo) && LettoreGriglia.numeroDi(it.testo) != null }
        var meglio: Posto? = null
        for (n in imp) for (l in imp) {
            val s = (n.x1 - l.x1) / 290.0
            if (s <= 0 || abs(n.cy - l.cy) > 4 * s || n.y1 - n.y0 > 16 * s) continue
            var x = n.x1 - 571 * s to s; var y = (n.cy + l.cy) / 2 - 778 * s to s; var presi = emptyList<Triple<Int, Int, Pezzo>>()
            for (largo in listOf(7, 4)) {
                presi = SPIE.mapNotNull { (a, b) -> imp.find { abs(it.x1 - x.first - a * x.second) < largo * s && abs(it.cy - y.first - b * y.second) < largo * s }?.let { Triple(a, b, it) } }
                if (presi.size < 7) break
                x = retta(presi.map { it.first.toDouble() to it.third.x1.toDouble() }); y = retta(presi.map { it.second.toDouble() to it.third.cy.toDouble() })
            }
            if (presi.size >= 7 && abs(y.second / x.second - 1) < 0.08 && presi.size > (meglio?.spie ?: 0)) meglio = Posto(presi.size, x.first, x.second, y.first, y.second)
        }
        return meglio
    }

    /** I ritagli da rileggere: ogni casella più volte, con margini un po' diversi. [k]: ingrandimento rispetto alla prima lettura. */
    fun ritagli(m: Posto, k: Double, soloPiccole: Boolean): List<Ritaglio> = CASELLE.filter { !soloPiccole || it.value.tipo in "pl" }.flatMap { (id, q) ->
        PROVE.getValue(q.tipo).mapIndexed { i, (dy, h, sx, dx) ->
            Ritaglio("$id|${if (soloPiccole) 1 else 0}$i", ((m.x0 + (if (sx == DESTRA) q.b - 22 else q.a - sx) * m.kx) * k).toFloat(), ((m.y0 + (q.c + dy - h) * m.ky) * k).toFloat(), ((m.x0 + (q.b + dx) * m.kx) * k).toFloat(), ((m.y0 + (q.c + dy + h) * m.ky) * k).toFloat())
        }
    }

    // ------------------------------------------------------------ letture diverse della stessa casella
    private class Voto(val testo: String, val peso: Double)

    /** I valori letti con la loro quota, dal più frequente. */
    private fun <T : Any> conta(l: List<Voto>, f: (String) -> T?): List<Pair<T, Double>> {
        val v = LinkedHashMap<T, Double>(); for (x in l) f(x.testo)?.let { v[it] = (v[it] ?: 0.0) + x.peso }
        val tot = v.values.sum(); return v.map { it.key to it.value / tot }.sortedByDescending { it.second }
    }
    private fun r2(x: Double) = (x * 100).roundToLong() / 100.0
    private fun cifre(s: String) = s.filter { it in '0'..'9' }
    private fun centesimi(n: Double) = (abs(n) * 100).roundToLong().toString().padStart(3, '0')
    private fun numero(t: String): Double? {
        if (t.any { it.isLetter() }) return null
        val s = t.filter { it in '0'..'9' || it in ".,-" }; val n = LettoreGriglia.numeroDi(s.replace(Regex("[.,]{2,}"), ",")) ?: return null
        return if (Regex("""[.,]\d{2}-?$""").containsMatchIn(s)) abs(n) else if (Regex("""\d{3,6}""").matches(s)) n / 100 else null
    }
    private fun ore(t: String): Double? = numero(t) ?: t.trim().takeIf { Regex("""\d{2}""").matches(it) }?.toDouble() // "32" senza decimali

    private val SIMILI = listOf("698", "745", "3578", "2589", "16", "3682", "0854", "1", "3690", "08") // cifre che si confondono, sfocate
    /** Quante cifre (o lettere) compaiono nello stesso ordine in entrambi; quelle che si confondono valgono un po' meno. */
    private fun comuni(a: String, b: String): Double {
        var p = DoubleArray(b.length + 1)
        for (c in a) {
            val q = DoubleArray(b.length + 1)
            for (j in 1..b.length) q[j] = max(max(p[j], q[j - 1]), p[j - 1] + if (c == b[j - 1]) 1.0 else if (c in '0'..'9' && b[j - 1] in SIMILI[c - '0']) 0.8 else 0.0)
            p = q
        }
        return p[b.length]
    }
    private fun somiglia(a: String, b: String) = comuni(a, b) / max(max(a.length, b.length), 1)

    /** Alle letture si aggiungono quelle con una cifra scambiata: pesano poco e servono solo dove c'è un conto che le conferma. */
    private fun scambi(l: List<Pair<Double, Double>>): List<Pair<Double, Double>> {
        val v = LinkedHashMap<Double, Double>(); l.forEach { v[it.first] = it.second }
        for ((n, w) in l) { val c = centesimi(n); for (i in c.indices) for (d in '0'..'9') if (d != c[i]) { val m = c.replaceRange(i, i + 1, d.toString()).toLong() / 100.0; v[m] = (v[m] ?: 0.0) + w * 0.2 * if (d in SIMILI[c[i] - '0']) 1.0 else 0.3 } }
        return v.toList()
    }
    /** Ferie e permessi maturano a dodicesimi dell'anno: i decimali possibili sono pochi (,33 sì, ,38 no). */
    private fun dodicesimi(n: Double) = abs(n * 12 - (n * 12).roundToLong()) < 0.07

    /** Anni precedenti + maturato − goduto = residuo: tra le letture possibili, quella che somiglia di più al residuo stampato. */
    private fun ferie(v: Map<String, List<Voto>>, q: String): ParserCedolino.Mgr? {
        val mat = conta(v.getValue(q + "MAT"), ::numero).take(8).toMutableList(); val god = conta(v.getValue(q + "GOD"), ::ore).take(4).toMutableList(); val ap = conta(v.getValue(q + "AP"), ::ore).take(4).toMutableList()
        val res = v.getValue(q + "RES").map { cifre(it.testo) to it.peso }.filter { it.first.isNotEmpty() }
        if (mat.isEmpty() && ap.isEmpty() || res.isEmpty()) return null
        if (mat.isEmpty()) mat += 0.0 to 0.0
        god += 0.0 to if (god.isEmpty()) 0.5 else 0.0; ap += 0.0 to if (ap.isEmpty()) 0.5 else 0.0
        val peso = res.sumOf { it.second }; val letti = mat.map { it.first }
        val viste = v.getValue(q + "MAT").map { cifre(it.testo) to it.peso }.filter { it.first.isNotEmpty() }; val pv = viste.sumOf { it.second }
        val meno = v.getValue(q + "RES").let { l -> l.sumOf { if (RE_MENO.containsMatchIn(it.testo)) it.peso else 0.0 } / l.sumOf { it.peso } }
        // il maturato si ricava anche dal residuo (residuo + goduto): se la sua casella è sfocata, è l'altra a dire qual è
        val possibili = LinkedHashMap<Double, Double>(); scambi(mat).forEach { possibili[it.first] = it.second }
        val residui = scambi(conta(v.getValue(q + "RES")) { numero(it.replace(RE_MENO, "")) }.take(6))
        for ((r, _) in residui) for ((c, _) in god) for (b in listOf(r2(c - r), r2(c + r))) if (b > 0 && b !in possibili) possibili[b] = 0.0
        fun simile(d: String, l: List<Pair<String, Double>>, tot: Double) = if (tot == 0.0) 0.0 else l.sumOf { (t, w) -> w * comuni(d, t) / max(3, t.length) } / tot
        var top = Double.NEGATIVE_INFINITY; var simile = 0.0; var quota = 0.0; var out: ParserCedolino.Mgr? = null
        for ((a, pa) in ap) for ((b, pb) in possibili) for ((c, pc) in god) {
            val r = r2(a + b - c); val d = centesimi(r); val vero = b in letti; val dod = dodicesimi(b)
            if (!vero && !dod) continue
            val s = simile(d, res, peso) + res.sumOf { (t, w) -> if (d[0] == t[0] && (t.length > 1 || t == "0")) 0.35 * w else 0.0 } / peso
            val p = pa + pb + pc + (if (dod) 0.6 else 0.0) - (if (vero) 0.0 else 0.3) + 3 * s + 1.5 * simile(centesimi(b), viste, pv) + if (r < 0) 0.8 * meno else 0.0
            if (p > top) { top = p; simile = s; quota = pb; out = ParserCedolino.Mgr(r2(a + b), c, r, Cedolino.UNITA_ORE) }
        }
        return out.takeIf { simile >= 0.5 || quota >= 0.3 } // letture troppo diverse: meglio un campo da controllare che un numero inventato
    }

    /** Il testo più simile a tutte le altre letture della casella. */
    private fun testo(l: List<Voto>): String? = l.filter { it.testo.isNotEmpty() }.maxByOrNull { t -> l.sumOf { it.peso * somiglia(t.testo, it.testo) } }?.testo
    /** Il nome dell'azienda, senza l'indirizzo sulla stessa riga; le letture con le parole attaccate valgono meno. */
    private fun nome(l: List<Voto>): String? {
        val t = testo(l)?.replace(" ", "") ?: return null
        return l.map { it.testo }.filter { somiglia(it.replace(" ", ""), t) > 0.9 }.maxByOrNull { x -> x.count { it == ' ' } }
            ?.replace(RE_INDIRIZZO, "")?.replace(Regex("""\bAZIEN[O0]A\b"""), "AZIENDA")?.trim()
    }

    private class Conti(val punti: Double, val lordo: Double, val netto: Double, val irpef: Double, val contributi: Double, val trattenute: Double)

    /** I campi del cedolino dalle caselle rilette (i pezzi con una [Pezzo.casella]); null se i conti non tornano: allora non è questo modulo. */
    fun leggi(pezzi: List<Pezzo>): LettoreGriglia.Letto? {
        val (riletti, prima) = pezzi.partition { it.casella != null }
        if (riletti.isEmpty()) return null
        val m = trova(prima) ?: return null
        val v = CASELLE.mapValues { mutableListOf<Voto>() }
        for ((id, l) in riletti.groupBy { it.casella!! }) v[id.substringBefore('|')]?.add(Voto(l.sortedBy { it.x0 }.joinToString(" ") { it.testo }, 1.0))
        for ((id, q) in CASELLE) { // anche la prima lettura, che vedeva la casella intera, conta
            val l = prima.filter { val x = (it.cx - m.x0) / m.kx; val y = (it.cy - m.y0) / m.ky; x > q.a - 3 && x < q.b + 3 && abs(y - q.c) < 4 }.sortedBy { it.x0 }
            if (l.isNotEmpty()) v.getValue(id) += Voto(l.joinToString(" ") { it.testo }, if (id == "livello") 4.5 else 2.0) // una cifra sola si legge meglio nella casella intera
        }
        fun n(vararg k: String) = conta(k.flatMap { v.getValue(it) }, ::numero).take(5)
        val lordi = n("lordo"); val letto = lordi.map { it.first }; val totali = n("tratt"); var s: Conti? = null
        for ((l, pl) in scambi(lordi)) for ((e, pe) in n("netto")) for ((i, pi) in n("irpef1", "irpef2")) for ((c, pc) in n("contributi")) {
            if (l <= e || e <= 0) continue
            val mia = r2(i + c); val p = pl + pe + pi + pc - if (l in letto) 0 else 2
            // il netto è spesso arrotondato all'euro; il totale letto male per una cifra si ricostruisce da contributi + IRPEF
            for ((t, pt) in totali) {
                val esatto = abs(l - t - e) <= 1 && t >= mia - 0.02
                val rifatto = abs(l - mia - e) <= 1 && centesimi(t).length == centesimi(mia).length && somiglia(centesimi(mia), centesimi(t)) >= 0.75
                val q = p + (if (esatto) 1 + pt else 0.0) + (if (abs(t - mia) < 0.02) 1 else 0) + (if (rifatto) 1 else 0)
                if ((esatto || rifatto) && (s == null || q > s.punti)) s = Conti(q, l, e, i, c, if (esatto) t else mia)
            }
        }
        val k = s ?: return null
        // imponibile fiscale = imponibile dei contributi − contributi: tra le letture vale quella che lo conferma
        val meno = n("inps").map { it.first } + k.contributi + n("altro").map { r2(k.contributi - it.first) }
        val atteso = n("previdenziale").flatMap { (a, _) -> meno.map { r2(a - it) } }; val fisc = n("imponibile")
        val fiscale = (fisc.map { (x, p) -> x to p + if (x in atteso) 1 else 0 } + scambi(fisc).map { (x, p) -> x to p + if (x in atteso) 1 else -1 }).maxByOrNull { it.second }?.first
        // "2925": le prime cifre dell'anno sono note
        val mese = conta(v.getValue("periodo")) { t -> RE_PERIODO.find(t)?.let { r -> MESI.map { it to somiglia(it, r.groupValues[1].lowercase()) }.maxByOrNull { it.second }!!.takeIf { it.second >= 0.7 }?.let { it.first + " 20" + r.groupValues[2] } } }
        val livello = conta(v.getValue("livello")) { t -> t.trim().takeIf { RE_LIVELLO.matches(it) } }
        fun data(q: String) = conta(v.getValue(q)) { RE_DATA.find(it)?.value }.firstOrNull()?.first
        fun pieno(q: String) = v.getValue(q).count { cifre(it.testo).length > 1 } > 1
        return LettoreGriglia.Letto(
            lordo = k.lordo, trattenute = k.trattenute, netto = k.netto, quadra = true, imponibile = fiscale, irpef = k.irpef, contributi = k.contributi,
            ferie = ferie(v, "f"), rol = ferie(v, "p"), azienda = nome(v.getValue("azienda")), livello = livello.firstOrNull()?.first,
            contratto = testo(v.getValue("contratto"))?.replace(RE_ORARIO, "")?.trim()?.takeIf { it.isNotEmpty() }, scadenza = data("scadenza") ?: data("fine"), periodo = mese.firstOrNull()?.first,
            // il modulo ha le caselle "scadenza contratto" e "fine rapporto": se sono vuote il contratto non ha un termine
            tipo = if (data("scadenza") != null) "Tempo determinato" else if (pieno("scadenza") || pieno("fine")) null else "Tempo indeterminato (nessuna scadenza)",
        )
    }

    private val RE_MENO = Regex("""-\s*$""")
    private val RE_IMPORTO = Regex("""\d[.,]\d{2}$""")
    private val RE_INDIRIZZO = Regex("""\s(VIA|VIALE|V\.LE|PIAZZA|P\.ZA|CORSO|STRADA|LOC\.?)\s.*$""", RegexOption.IGNORE_CASE)
    private val RE_ORARIO = Regex("""[\s.,-]+[5-7S][a-z]\S{4,}$|[\s.,-]+[5-7]\s?gg.*$""")
    private val RE_PERIODO = Regex("""([a-z]{4,})\W*2\d(\d{2})\b""", RegexOption.IGNORE_CASE)
    private val RE_LIVELLO = Regex("""\d{1,2}\s?[°A-Z]{0,2}|[A-F]\d?|Q""")
    private val RE_DATA = Regex("""\d{1,2}[/.]\d{1,2}[/.]\d{4}""")
    private val MESI = listOf("gennaio", "febbraio", "marzo", "aprile", "maggio", "giugno", "luglio", "agosto", "settembre", "ottobre", "novembre", "dicembre")
}
