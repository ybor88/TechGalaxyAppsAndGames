// PayRecap — © Roberto Di Flumeri
package com.payrecap.app.dominio

import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Una parola con la sua posizione sulla pagina (stessa unità per x e y; y cresce verso il basso). [casella]: riletta da vicino in una casella di un [ModuloNoto]. */
data class Pezzo(val testo: String, val x0: Float, val y0: Float, val x1: Float, val y1: Float, val casella: String? = null) {
    val cx: Float get() = (x0 + x1) / 2
    val cy: Float get() = (y0 + y1) / 2
    val h: Float get() = (y1 - y0).coerceAtLeast(0.1f)
}

/**
 * Legge il cedolino come lo legge una persona: guardando dove stanno le cose sulla pagina.
 *
 * Molti programmi paghe stampano una griglia di caselle con l'etichetta in piccolo e il valore sotto, a volte
 * non allineato, e tabelle ferie/permessi con le colonne raggruppate o girate (voci in alto, maturato/goduto di
 * lato). Riga per riga quel testo si mescola; con la posizione ogni valore torna alla sua etichetta.
 * Quando i conti tornano (competenze − trattenute = netto) si scelgono i tre importi coerenti tra loro.
 */
class LettoreGriglia(pezzi: List<Pezzo>) {

    data class Letto(
        val lordo: Double? = null, val trattenute: Double? = null, val netto: Double? = null, val quadra: Boolean = false,
        val imponibile: Double? = null, val irpef: Double? = null, val regionale: Double? = null, val comunale: Double? = null,
        val contributi: Double? = null, val ferie: ParserCedolino.Mgr? = null, val rol: ParserCedolino.Mgr? = null,
        val azienda: String? = null, val contratto: String? = null, val livello: String? = null, val scadenza: String? = null, val periodo: String? = null, val tipo: String? = null,
    )

    /** Parole vicine sulla stessa riga: un'etichetta, una frase oppure un solo numero. */
    private class Blocco(val parole: List<Pezzo>, val riga: Int) {
        val testo = parole.joinToString(" ") { it.testo }
        val x0 = parole.first().x0
        val x1 = parole.maxOf { it.x1 }
        val y0 = parole.minOf { it.y0 }
        val y1 = parole.maxOf { it.y1 }
        val cx get() = (x0 + x1) / 2
        val cy get() = (y0 + y1) / 2
        val lettere = lettere(testo)
        val numero: Double? = if (parole.size == 1) numeroDi(parole[0].testo) else null
        val importo = numero != null && RE_IMPORTO.containsMatchIn(parole[0].testo)
        val etichetta get() = numero == null && lettere.length >= 2
    }

    private val altezza: Float
    private val righe: List<List<Blocco>>
    private val blocchi: List<Blocco>
    private val larghezza: Float

    init {
        val puliti = pezzi.flatMap(::dividi).map { it.copy(testo = it.testo.replace("€", "").trim()) }.filter { it.testo.isNotEmpty() }.flatMap(::staccaCaselle)
        val hh = puliti.map { it.h }.sorted()
        // nei moduli metà delle parole sono etichette minuscole: conta un'altezza verso quella dei valori
        altezza = if (hh.isEmpty()) 10f else max(hh[hh.size / 2], hh.average().toFloat())
        larghezza = (puliti.maxOfOrNull { it.x1 } ?: 1f) - (puliti.minOfOrNull { it.x0 } ?: 0f)
        val gruppi = mutableListOf<MutableList<Pezzo>>()
        for (p in puliti.sortedBy { it.cy }) {
            val g = gruppi.lastOrNull()
            if (g != null && abs(p.cy - g.map { it.cy }.average().toFloat()) <= altezza * 0.45f) g += p else gruppi += mutableListOf(p)
        }
        righe = gruppi.mapIndexed { i, g -> componi(unisciNumeri(unisciSpaziate(g.sortedBy { it.x0 })), i) }
        blocchi = righe.flatten()
    }

    /** "01/03/2028|1", "01/03/20281", "3.536,56|1.737,00": valori di caselle vicine letti come una parola sola. */
    private fun dividi(p: Pezzo): List<Pezzo> {
        val parti = p.testo.split('|').flatMap { t -> RE_DATA_E_ALTRO.matchEntire(t)?.let { listOf(it.groupValues[1], it.groupValues[2]) } ?: RE_DUE_IMPORTI.matchEntire(t)?.let { listOf(it.groupValues[1], it.groupValues[2]) } ?: listOf(t) }
        if (parti.size == 1) return listOf(p)
        val passo = (p.x1 - p.x0) / p.testo.length; var da = 0
        return parti.mapNotNull { t -> val i = p.testo.indexOf(t, da).coerceAtLeast(da); da = i + t.length; if (t.isBlank()) null else p.copy(testo = t, x0 = p.x0 + i * passo, x1 = p.x0 + (i + t.length) * passo) }
    }

    /** "PREC.MATURATI": etichette di due caselle che si toccano, unite in una parola sola. */
    private fun staccaCaselle(p: Pezzo): List<Pezzo> {
        val m = RE_DUE_CASELLE.matchEntire(p.testo) ?: return listOf(p)
        if (colonna(lettere(m.groupValues[2])) == null) return listOf(p)
        val x = p.x0 + (p.x1 - p.x0) * m.groupValues[1].length / p.testo.length
        return listOf(p.copy(testo = m.groupValues[1], x1 = x), p.copy(testo = m.groupValues[2], x0 = x))
    }

    /** "1.681" + ",02", "- 15,00": pezzi dello stesso numero separati dall'OCR o dalla stampa. */
    private fun unisciNumeri(riga: List<Pezzo>): List<Pezzo> {
        val out = mutableListOf<Pezzo>()
        for (p in riga) {
            val u = out.lastOrNull()
            if (u != null && p.x0 - u.x1 < u.h * (if (u.testo.last() in ".," && RE_CODA.matches(p.testo)) 1.1f else 0.42f) && RE_PEZZO_NUM.matches(u.testo) && RE_PEZZO_NUM.matches(p.testo)) {
                val t = u.testo + p.testo
                val spezzato = (!RE_IMPORTO.containsMatchIn(u.testo) || p.testo.first() in ".," && !Regex("[.,]\\d{2}$").containsMatchIn(u.testo)) && (RE_NUMERO_INTERO.matches(t)) && (u.testo.last() in ".,-" || p.testo.first() in ".,-" || Regex("""^\d{1,3}\d{3}[.,]\d{2}$""").matches(t))
                if (spezzato) { out[out.size - 1] = u.copy(testo = t, x1 = p.x1, y0 = min(u.y0, p.y0), y1 = max(u.y1, p.y1)); continue }
            }
            out += p
        }
        return out
    }

    /** "N ET T O  A PA G AR E": titoli stampati con le lettere staccate, che l'OCR divide in pezzetti. */
    private fun unisciSpaziate(riga: List<Pezzo>): List<Pezzo> {
        val out = mutableListOf<Pezzo>(); val c = mutableListOf<Pezzo>()
        fun chiudi() {
            if (c.size > 3) out += Pezzo(c.joinToString("") { it.testo }, c.first().x0, c.minOf { it.y0 }, c.last().x1, c.maxOf { it.y1 }) else out += c
            c.clear()
        }
        for (p in riga) if (Regex("\\p{Lu}{1,2}").matches(p.testo)) { if (c.isNotEmpty() && p.x0 - c.last().x1 > p.h * 1.8f) chiudi(); c += p } else { chiudi(); out += p }
        chiudi()
        return out
    }

    private fun componi(riga: List<Pezzo>, indice: Int): List<Blocco> {
        val out = mutableListOf<Blocco>()
        var corrente = mutableListOf<Pezzo>()
        fun chiudi() { if (corrente.isNotEmpty()) out += Blocco(corrente, indice); corrente = mutableListOf() }
        for (p in riga) {
            val u = corrente.lastOrNull()
            val num = numeroDi(p.testo) != null && RE_IMPORTO.containsMatchIn(p.testo)
            // lettere staccate ("N E T T O") restano insieme anche con spazi larghi
            val sola = u != null && u.testo.length == 1 && p.testo.length == 1 && u.testo[0].isLetter() && p.testo[0].isLetter()
            // una data riempie da sola la sua casella: il numero accanto è di un'altra
            if (u != null && (num || RE_DATA.matches(u.testo) || RE_DATA.matches(p.testo) || p.x0 - u.x1 > max(u.h, p.h) * (if (sola) 1.6f else 0.75f) || nuovaCasella(corrente, u, p))) chiudi()
            corrente += p
            if (num) chiudi()
        }
        chiudi()
        return out
    }

    /** Caselle strette: "RES. ANNI PREC.|MATURATI|GODUTI" quasi si toccano, ma sono etichette diverse. */
    private fun nuovaCasella(prima: List<Pezzo>, u: Pezzo, p: Pezzo): Boolean {
        val l = lettere(p.testo)
        if (l.length < 3) return false
        val c = colonna(l)
        if (c != null && c != Col.AP) { val k = colonna(prima.joinToString("") { lettere(it.testo) }); if (k != null && (k != c || prima.size >= 2 && lettere(prima.last().testo) != "da")) return true }
        return p.x0 - u.x1 > max(u.h, p.h) * 0.45f && INIZI.any(l::startsWith) && prima.sumOf { lettere(it.testo).length } >= 6
    }

    // ------------------------------------------------------------ ricerca delle etichette

    private class Trovata(val b: Blocco, val dopo: List<Pezzo>, val x0: Float, val x1: Float)

    private fun cerca(chiavi: List<String>, vietate: List<String> = emptyList(), ancheAnnui: Boolean = false): Sequence<Trovata> = sequence {
        for (k in chiavi) for (b in blocchi) {
            if (!b.etichetta) continue
            val t = posizione(b, k) ?: continue
            if (vietate.any { b.lettere.contains(it) } || !ancheAnnui && progressivo(b)) continue
            yield(t)
        }
    }

    /** L'etichetta deve iniziare all'inizio di una parola; nelle più lunghe si perdona qualche lettera letta male. */
    private fun posizione(b: Blocco, chiave: String): Trovata? {
        val w = b.parole.map { lettere(it.testo) }
        for (i in w.indices) {
            if (w[i].isEmpty()) continue
            val s = StringBuilder()
            for (j in i until w.size) {
                s.append(w[j])
                val ok = s.startsWith(chiave) ||
                    (chiave.length >= 9 && abs(s.length - chiave.length) <= chiave.length / 7 && distanza(s.toString(), chiave) <= chiave.length / 7)
                if (ok) return Trovata(b, b.parole.drop(j + 1), b.parole[i].x0, b.parole[j].x1)
                if (s.length > chiave.length + 2) break
            }
        }
        return null
    }

    /** Vero per le caselle dei progressivi dell'anno, da non scambiare con quelle del mese. */
    private fun progressivo(b: Blocco): Boolean {
        fun Blocco.annuo() = RE_PROGR.containsMatchIn(lettere)
        if (b.annuo()) return true
        if (righe[b.riga].any { it.x1 <= b.x0 && it.annuo() }) return true
        return blocchi.any { it.riga < b.riga && b.y0 - it.y1 < altezza * 4 && it.annuo() && it.x0 - altezza * 2 <= b.x1 && b.x0 <= it.x1 + altezza * 14 }
    }

    /** Numeri a destra dell'etichetta, fino all'etichetta successiva. */
    private fun aDestra(t: Trovata): List<Blocco> {
        val out = mutableListOf<Blocco>()
        for (b in righe[t.b.riga]) {
            if (b.x0 < t.x1 - 0.5f || b === t.b) continue
            if (b.numero != null) { out += b; continue }
            if (b.lettere.length >= 3 && b.lettere !in UNITA) break
        }
        return out
    }

    /** Il primo valore sotto l'etichetta, dentro i confini della sua casella (fino alle etichette vicine). */
    private fun sotto(t: Trovata, righeMax: Float = 6f, vuole: (Blocco) -> Boolean): Blocco? {
        val r = righe[t.b.riga]
        val destra = r.filter { it !== t.b && it.x0 >= t.x1 - 0.5f && it.etichetta }.minOfOrNull { it.x0 } ?: Float.MAX_VALUE
        val sinistra = r.filter { it !== t.b && it.x1 <= t.x0 + 0.5f && it.etichetta }.maxOfOrNull { it.x1 } ?: -Float.MAX_VALUE
        val a = max(sinistra, t.x0 - altezza * 7)
        val z = min(destra + altezza * 0.6f, t.x1 + altezza * 14)
        for (i in t.b.riga + 1 until righe.size) {
            val dentro = righe[i].filter { min(it.x1, z) - max(it.x0, a) > (it.x1 - it.x0) * 0.55f }
            if (dentro.isEmpty()) { if (righe[i].first().y0 - t.b.y1 > altezza * righeMax) return null; continue }
            if (dentro.first().y0 - t.b.y1 > altezza * righeMax) return null
            // un valore tutto a sinistra dell'etichetta appartiene alla casella accanto
            val validi = dentro.filter(vuole).filter { it.x1 >= t.x0 || sinistra == -Float.MAX_VALUE || t.x0 - it.x1 < altezza * 0.4f }
            // allineato all'etichetta: prima chi la tocca in orizzontale, poi il più vicino
            if (validi.isNotEmpty()) return validi.minBy { if (it.x1 >= t.x0 && it.x0 <= t.x1) 0f else min(abs(it.x0 - t.x1), abs(t.x0 - it.x1)) }
            if (dentro.any { it.etichetta && it.lettere.length >= 3 && it.x0 <= t.x1 && it.x1 >= t.x0 }) return null // un'altra casella: la nostra è vuota
        }
        return null
    }

    private fun importi(chiavi: List<String>, vietate: List<String> = emptyList()): List<Double> = cerca(chiavi, vietate).mapNotNull { t ->
        val d = aDestra(t).filter { it.importo }
        d.lastOrNull()?.numero ?: sotto(t) { it.importo }?.numero
    }.toList()

    /** Somma le righe diverse con la stessa etichetta (addizionale a saldo + acconto). */
    private fun somma(chiavi: List<String>, vietate: List<String>): Double? {
        val visti = mutableMapOf<Blocco, Double>()
        for (t in cerca(chiavi, vietate)) {
            if (t.b in visti) continue
            val v = aDestra(t).lastOrNull { it.importo } ?: sotto(t) { it.importo } ?: continue
            if (v.numero != null) visti[t.b] = v.numero
        }
        return if (visti.isEmpty()) null else Math.round(visti.values.sum() * 100) / 100.0
    }

    // ------------------------------------------------------------ ferie e permessi

    private enum class Col { AP, MAT, GOD, RES }

    private fun colonna(l: String): Col? = when {
        // più intestazioni lette come una sola: non si sa di chi è il numero sotto
        l.contains("prec") && (l.contains("god") || l.contains("mat")) && l.length > 14 || l.contains("god") && l.contains("res") && !l.startsWith("res") -> null
        l.contains("prec") || l == "ap" || l.startsWith("resap") || l.startsWith("residuoap") || l.startsWith("residuiap") || l.startsWith("residueap") -> Col.AP
        l.contains("matur") || l.contains("spett") || l.startsWith("mat") && l.length <= 4 -> Col.MAT
        l.contains("godut") || l.contains("goduto") || l.contains("fruit") || l.contains("usufr") || l.startsWith("god") -> Col.GOD
        l.contains("resid") || l.contains("saldo") || l.contains("dagod") || l.startsWith("res") && l.length <= 5 -> Col.RES
        else -> null
    }

    /** Maturato (più gli anni precedenti) − goduto = residuo, con il residuo per ultimo: un solo modo di far tornare il conto. */
    private fun contoFerie(numeri: List<Blocco>): Map<Col, Double>? {
        val n = numeri.map { it.numero!! }
        if (n.size !in 3..6 || n.last() == 0.0) return null
        val altri = n.dropLast(1); val tot = altri.sum()
        val g = altri.filterIndexed { i, x -> i > 0 && x > 0 && abs(tot - 2 * x - n.last()) < 0.02 }.singleOrNull() ?: return null
        return mapOf(Col.MAT to tot - g, Col.GOD to g, Col.RES to n.last())
    }

    private fun ferie(diChi: (String) -> Boolean, altri: (String) -> Boolean): ParserCedolino.Mgr? {
        val v = mutableMapOf<Col, Double>()
        var unita: String? = null
        var sommaAp = false // "Residue AP" e "Residue AP2": due anni precedenti nella stessa riga
        fun segna(c: Col, n: Double?, titolo: String) {
            if (n == null || abs(n) > 3000) return
            if (c in v) { if (c == Col.AP && sommaAp) v[c] = v[c]!! + n; return }
            v[c] = n
            if (unita == null) unita = when {
                RE_ORE.containsMatchIn(titolo.lowercase()) -> Cedolino.UNITA_ORE
                RE_GIORNI.containsMatchIn(titolo.lowercase()) -> Cedolino.UNITA_GIORNI
                else -> null
            }
        }
        val teste = blocchi.filter { it.etichetta && colonna(it.lettere) != null && it.lettere.length <= 26 }
        // A) riga "Ferie" con le intestazioni maturato/goduto/residuo in una riga sopra
        for (b in blocchi.filter { it.etichetta && it.lettere.length <= 30 && diChi(it.lettere) && !it.lettere.contains("indennit") }) {
            val numeri = righe[b.riga].filter { it.numero != null && it.x0 > b.x1 - 1 }
            if (numeri.size < 2) continue
            val r = teste.filter { it.riga < b.riga && b.y0 - it.y1 < altezza * 12 }.groupBy { it.riga }.filter { g -> g.value.mapNotNull { colonna(it.lettere) }.distinct().size >= 2 }.maxByOrNull { it.key }?.value
            if (r == null) {
                val q = contoFerie(numeri) ?: continue
                v += q; if (RE_ORE.containsMatchIn(b.testo.lowercase())) unita = Cedolino.UNITA_ORE
                break
            }
            sommaAp = true
            val decimali = numeri.count { it.importo } * 2 >= numeri.size
            for (n in numeri) {
                val c = r.minBy { if (n.x1 >= it.x0 && n.x0 <= it.x1) abs(n.cx - it.cx) * 0.2f else abs(n.cx - it.cx) }
                if (abs(n.cx - c.cx) < max(altezza * 6, (c.x1 - c.x0))) segna(colonna(c.lettere)!!, if (decimali && RE_SENZA_VIRGOLA.matches(n.testo)) n.numero!! / 100 else n.numero, b.testo + " " + righe[b.riga].joinToString(" ") { it.testo } + " " + c.testo)
            }
            sommaAp = false
            // intestazione "Maturato" illeggibile: è il numero della riga che fa tornare il conto
            val g0 = v[Col.GOD]; val r0 = v[Col.RES]
            if (Col.MAT !in v && g0 != null && r0 != null) numeri.firstOrNull { it.numero!! > 0 && it.numero != r0 && abs(it.numero + (v[Col.AP] ?: 0.0) - g0 - r0) < 0.02 }?.let { v[Col.MAT] = it.numero!! }
            // intestazioni lette male: se i numeri della riga fanno un conto esatto, vale quello
            val m = v[Col.MAT]
            if (m == null || g0 == null || r0 == null || abs(m + (v[Col.AP] ?: 0.0) - g0 - r0) > 0.02 && abs(m - g0 - r0) > 0.02) contoFerie(numeri)?.let { v.remove(Col.AP); v += it }
            if (v.isNotEmpty()) break
        }
        // B) caselle: "FERIE" come titolo sopra, sotto le intestazioni e i valori; C) tabella girata: "Ferie" in alto, "Maturato" a sinistra
        if (v.isEmpty()) {
            val titoli = blocchi.filter { it.etichetta && (diChi(it.lettere) || altri(it.lettere)) && it.lettere.length <= 40 }
            for (t in teste) {
                val col = colonna(t.lettere)!!
                if (diChi(t.lettere)) { // "Ferie maturate" in una casella sola
                    val tr = Trovata(t, emptyList(), t.x0, t.x1)
                    segna(col, (aDestra(tr).firstOrNull() ?: sotto(tr, 4f) { it.numero != null })?.numero, t.testo); continue
                }
                if (altri(t.lettere)) continue
                val destra = righe[t.riga].filter { it.numero != null && it.x0 > t.x1 - 1 }
                val sopra = titoli.filter { it.riga < t.riga && t.y0 - it.y1 < altezza * 9 }
                val riga = sopra.maxOfOrNull { it.riga } ?: continue
                val gruppo = sopra.filter { abs(it.cy - righe[riga].first().cy) < altezza * 1.2f }
                if (destra.isNotEmpty() && gruppo.all { it.cx > t.cx }) {
                    val mio = gruppo.firstOrNull { diChi(it.lettere) } ?: continue
                    val n = destra.minBy { abs(it.cx - mio.cx) }
                    if (gruppo.minBy { abs(it.cx - n.cx) } === mio) segna(col, n.numero, mio.testo + " " + t.testo)
                } else if (gruppo.minBy { abs(it.cx - t.cx) }.let { diChi(it.lettere) }) {
                    segna(col, sotto(Trovata(t, emptyList(), t.x0, t.x1), 4f) { it.numero != null }?.numero, righe[riga].filter { abs(it.cx - t.cx) < larghezza / 3 }.joinToString(" ") { it.testo })
                }
            }
        }
        if (v.size < 2 && Col.RES !in v) return null
        // se maturato − goduto fa già il residuo, l'anno precedente è solo informativo
        val soloAnno = v[Col.MAT] != null && v[Col.GOD] != null && v[Col.RES] != null && abs(v[Col.MAT]!! - v[Col.GOD]!! - v[Col.RES]!!) < 0.02
        val mat = v[Col.MAT]?.let { if (soloAnno) it else it + (v[Col.AP] ?: 0.0) } ?: v[Col.AP]
        val god = v[Col.GOD] ?: if (mat != null && v[Col.RES] != null) (mat - v[Col.RES]!!).takeIf { it >= 0 } else null
        fun r2(x: Double?) = x?.let { Math.round(it * 100) / 100.0 }
        return ParserCedolino.Mgr(r2(mat), r2(god), r2(v[Col.RES] ?: if (mat != null && god != null) mat - god else null), unita)
    }

    // ------------------------------------------------------------ testi

    private fun testoDi(chiavi: List<String>, vietate: List<String> = emptyList(), buono: (String) -> Boolean): String? {
        for (t in cerca(chiavi, vietate)) {
            val dentro = t.dopo.joinToString(" ") { it.testo }.trim(' ', ':', '-', '.')
            if (buono(dentro)) return dentro
            val lato = righe[t.b.riga].firstOrNull { it.x0 >= t.b.x1 - 0.5f }
            if (lato != null && lato.x0 - t.b.x1 < altezza * (if (t.b.testo.trimEnd().endsWith(":")) 12f else 2.2f)) lato.testo.trim(' ', ':', '-').let { if (buono(it)) return it }
            sotto(t, 3f) { buono(it.testo.trim(' ', ':', '-')) }?.let { return it.testo.trim(' ', ':', '-') }
        }
        return null
    }

    /** Il nome con la forma giuridica (S.r.l., S.p.A.…) in cima al foglio, quando nessuna etichetta lo indica. */
    private fun intestazione(): String? {
        val alto = blocchi.minOf { it.y0 }; val limite = alto + (blocchi.maxOf { it.y1 } - alto) * 0.3f
        for (r in righe) {
            if (r.first().y0 > limite) return null
            for ((i, b) in r.withIndex()) {
                if (!b.etichetta && !RE_FORMA.containsMatchIn(b.testo)) continue
                val m = RE_FORMA.find(b.testo) ?: continue
                val solo = lettere(b.testo.take(m.range.first)).length < 2
                var nome = if (solo) b.testo else b.testo.take(m.range.last + 1); var k = i - 1; var x = b
                fun conForma(q: Blocco) = Regex("(srl|spa|snc|sas)$").containsMatchIn(q.lettere)
                if (solo) {
                    val q = r.getOrNull(k) ?: continue
                    if (!q.etichetta || conForma(q) || b.x0 - q.x1 > altezza * 2.5f) continue
                    x = q; k--; nome = q.testo + " " + nome
                }
                // "MACSA   IMPIANTI SRL": spazi larghi dentro lo stesso nome
                while (k >= 0 && r[k].etichetta && !conForma(r[k]) && x.x0 - r[k].x1 < altezza * 1.6f && r[k].testo == r[k].testo.uppercase()) { x = r[k--]; nome = x.testo + " " + nome }
                if (NON_NOMI.none(lettere(nome)::startsWith)) return nome.trim()
            }
        }
        return null
    }

    /** "Descrizione imponibile fiscale | Imponibili | Lordo": l'importo sta nella casella accanto. */
    private fun imponibileAccanto(): Double? {
        for (b in blocchi) if (b.lettere.startsWith("descrizioneimponibile") || posizione(b, "imponibilefiscale") != null) {
            val c = righe[b.riga].firstOrNull { it.x0 > b.x1 && it.lettere.startsWith("imponib") && it.lettere.length < 13 } ?: continue
            sotto(Trovata(c, emptyList(), c.x0, c.x1)) { it.importo }?.numero?.let { return it }
        }
        return null
    }

    /** Etichette illeggibili: lordo, trattenute e netto sono i tre importi per cui lordo − trattenute = netto. */
    private fun ternaDaiConti(lordi: List<Double>, tratt: List<Double>, nette: List<Double>): Triple<Double, Double, Double>? {
        val imp = blocchi.filter { it.importo && it.numero!! > 0 }; val t2 = tratt.map { abs(it) }
        for (sicuri in listOf(true, false)) for (n in nette) for (l in imp) {
            val lo = l.numero!!
            if (lo <= n || n <= 0 || n in t2 || n < lo * 0.35) continue // il netto non è il totale trattenute
            val t = imp.firstOrNull { it !== l && it.numero!! >= 1 && abs(lo - it.numero - n) < 0.006 && (if (sicuri) lo in lordi || it.numero in t2 else abs(it.cy - l.cy) < altezza * 1.5f) }
            if (t != null) return Triple(lo, t.numero!!, n)
        }
        for (l in lordi) for (t in t2) if (l > t && t >= 1 && imp.any { abs(l - t - it.numero!!) < 0.006 }) return Triple(l, t, Math.round((l - t) * 100) / 100.0)
        return null
    }

    /** Riga delle imposte con le etichette illeggibili: imposta lorda − detrazioni = imposta netta, dentro le trattenute del mese. */
    private fun irpefDaiConti(terna: Triple<Double, Double, Double>?): Double? {
        if (terna == null) return null
        for (r in righe) {
            val n = r.filter { it.importo && it.numero!! > 0 }; val sopra = righe.getOrNull(r.first().riga - 1)
            if (n.size < 3 || sopra == null || r.any { Regex("ferie|permess|rol|tfr").containsMatchIn(it.lettere) } || sopra.none { Regex("^imp|irpef").containsMatchIn(it.lettere) } || sopra.any { Regex("matur|god").containsMatchIn(it.lettere) }) continue
            for (k in n.lastIndex downTo 2) {
                val netta = n[k].numero!!; val d = n[k - 1].numero!!
                val lorda = n.take(k - 1).firstOrNull { abs(it.numero!! - d - netta) < 0.006 }?.numero ?: continue
                if (netta < terna.second && lorda < terna.first * 0.5) return netta
            }
        }
        return null
    }

    /** "INPS … 3.434,00 9,190 315,58": righe dei contributi riconosciute dal conto imponibile × aliquota. */
    private fun contributiDalleRighe(): Double? {
        var tot = 0.0
        for (r in righe) {
            val l = r.joinToString(" ") { it.lettere }
            if (!Regex("""inps|ivs|fpld|cigs?\b|fondo|previd|contrib|fis\b""").containsMatchIn(l) || Regex("addiz|irpef|tfr|imposta|azienda|progr").containsMatchIn(l)) continue
            val n = r.filter { it.importo }.map { it.numero!! }
            for (i in 0 until n.size - 2) {
                val q = if (n[i + 1] >= 100) n[i + 1] / 1000 else n[i + 1] // "9,190" è un'aliquota a tre decimali, non novemila
                if (n[i] > 100 && q > 0 && q < 15 && abs(n[i] * q / 100 - n[i + 2]) < 0.06) { tot += n[i + 2]; break }
            }
        }
        return if (tot > 0) Math.round(tot * 100) / 100.0 else null
    }

    /** Il contratto più comune nominato da solo in una casella, quando l'etichetta non si legge. */
    private fun settore(): String? = blocchi.firstOrNull { b ->
        b.etichetta && !RE_FORMA.containsMatchIn(b.testo) && b.lettere.length < 45 && b.parole.any { p -> lettere(p.testo).let { it.length in 12..16 && distanza(it.take(11), "metalmeccan") <= 1 } }
    }?.testo

    /** "Luglio" e "2026" stampati lontani: l'anno si prende dalla stessa riga. */
    private fun conAnno(p: String?): String? {
        if (p == null || Regex("20\\d{2}").containsMatchIn(p)) return p
        val r = righe.firstOrNull { r -> r.any { it.testo.trim(' ', ':', '-') == p } } ?: return p
        return r.firstOrNull { Regex("20\\d{2}").matches(it.testo) }?.let { p + " " + it.testo } ?: p
    }

    // ------------------------------------------------------------ risultato

    fun leggi(): Letto {
        if (blocchi.isEmpty()) return Letto()
        val lordi = importi(LORDO, listOf("imponibil", "contribut"))
        val nette = importi(NETTO, listOf("irpef", "arrot", "imponib", "impon", "imposta"))
        val tratt = importi(TRATTENUTE, listOf("previdenz", "social", "fiscal", "irpef", "inps", "contribut"))
        var terna: Triple<Double, Double, Double>? = null
        cerca@ for (n in nette) for (l in lordi) for (t in tratt) {
            // gli arrotondamenti all'euro spostano il netto di pochi centesimi
            if (l > 0 && n > 0 && abs(l - abs(t) - n) <= 1.0) { terna = Triple(l, abs(t), n); break@cerca }
        }
        if (terna == null) terna = ternaDaiConti(lordi, tratt, nette)
        fun una(chiavi: List<String>, vietate: List<String> = emptyList()) = importi(chiavi, vietate).firstOrNull()
        return Letto(
            lordo = terna?.first ?: lordi.firstOrNull(), trattenute = terna?.second ?: tratt.firstOrNull(), netto = terna?.third ?: nette.firstOrNull(),
            quadra = terna != null,
            imponibile = imponibileAccanto() ?: una(IMPONIBILE, listOf("prev", "inps", "contribut", "inail", "tfr")),
            irpef = una(IRPEF, listOf("imponib", "impon", "lorda", "lordo", "detraz", "addiz", "addle", "addreg", "addcom", "credito", "rimborso", "tfr", "anticipo", "impsost")) ?: irpefDaiConti(terna),
            regionale = somma(REGIONALE, listOf("imponib", "resid", "datratt")), comunale = somma(COMUNALE, listOf("imponib", "resid", "datratt")),
            contributi = cerca(listOf("ctrdipinps", "ctrinpsdip", "contrdipinps"), ancheAnnui = true).firstNotNullOfOrNull { t -> (aDestra(t).firstOrNull { it.importo } ?: sotto(t) { it.importo })?.numero }
                ?: una(CONTRIBUTI, listOf("imponib", "azienda", "ditta", "caz", "descrizione", "entebil")) ?: contributiDalleRighe(),
            ferie = ferie({ it.contains("ferie") }, { it.contains("permess") || it.contains("rol") || it.contains("festiv") || it.contains("riduz") || it.contains("bancaore") }),
            rol = ferie(
                { (it == "rol" || it.startsWith("rol") && it.length < 12 || it.contains("permessirol") || it.contains("permess") || it.contains("riduzioneorario") || it.contains("ridorario") || it == "par") && !it.contains("festiv") && !it.contains("ferie") && !it.contains("studio") },
                { it.contains("ferie") || it.contains("festiv") || it.contains("bancaore") },
            ),
            azienda = testoDi(listOf("codiceditta", "codditta", "codazienda", "codiceazienda")) { it.count(Char::isLetter) >= 5 && lettere(it).let { l -> NON_NOMI.none(l::startsWith) } }
                ?: testoDi(AZIENDA, listOf("codice", "carico", "contrib")) { it.count(Char::isLetter) >= 3 && lettere(it).let { l -> NON_NOMI.none(l::startsWith) } }
                ?: intestazione(),
            contratto = testoDi(listOf("ccnl", "contrattocollettivo", "contrattodilavoro", "contrattoapplicato", "contratto", "contr"), listOf("scad", "ore", "tipo", "contrib", "contribu", "fine", "data")) {
                it.count(Char::isLetter) >= 4 && !it.lowercase().contains("determinato") && lettere(it).let { l -> NON_NOMI.none(l::startsWith) } } ?: settore(),
            livello = testoDi(listOf("livello", "lvello", "livelo", "livetlo", "livretr", "liv", "categoria", "inquadramento"), listOf("reddito", "anf")) { RE_LIVELLO.matches(it.trim()) },
            scadenza = testoDi(listOf("scadenzacontr", "datascadenza", "finecontratto", "datafinerapporto", "finerapporto", "terminecontratto", "datatermine", "scadenza"), listOf("pagam", "sogg")) { RE_DATA.matches(it) },
            periodo = conAnno(testoDi(listOf("periodocompetenza", "periododicompetenza", "mesediretribuzione", "periododiretribuzione", "periodoretribuzione", "periododipaga", "periodopaga", "meseretribuito", "mesedicompetenza", "competenza", "mensilita", "periodo", "mese", "rata")) { lettere(it).let { l -> MESI.any(l::startsWith) } || RE_MESE.containsMatchIn(it) }),
        )
    }

    companion object {
        private val LORDO = listOf(
            "totalecompetenze", "totcompetenze", "totalelordo", "totlordo", "competenzelorde", "totalespettanze", "totalespettante", "totaleretribuzionelorda",
            "retribuzionelorda", "lordomensile", "lordobusta", "importolordo", "totaleassegni", "totaleacredito", "vociacredito", "totaleretribuzione", "totalecomp", "lordo",
        )
        private val NETTO = listOf(
            "nettoinbusta", "nettoapagare", "nettodelmese", "nettodapagare", "nettobusta", "nettopaga", "nettomese", "nettomensile", "nettoretribuzione", "nettoapercepire",
            "nettodaaccreditare", "nettocorrisposto", "nettoerogato", "nettodovuto", "nettospettante", "nettoliquidato", "nettodapercepire", "nettodacorrispondere", "totalenetto", "totnetto",
            "importonetto", "retribuzionenetta", "pagamentonetto", "netto",
        )
        private val TRATTENUTE = listOf("totaletrattenute", "tottrattenute", "tottratten", "totaleritenute", "totritenute", "totaleadebito", "vociadebito", "totaletratt", "trattenute", "ritenute")
        private val IMPONIBILE = listOf("imponibilefiscale", "imponibileirpef", "impfiscale", "impirpef", "imponfiscale", "imponirpef", "imponibilefisc", "imponibileaifiniirpef", "redditoimponibile", "impfisc")
        private val IRPEF = listOf("irpefnetta", "ritenuteirpef", "ritenutairpef", "irpeftrattenuta", "trattenuteirpef", "trattenutairpef", "irpefadebito", "irpefpagata", "irpefmese", "impostanetta", "ritenutefiscali", "ritenutafiscale", "irpefnettamese", "irpef")
        private val REGIONALE = listOf("addizionaleregionale", "addizionalereg", "addleregionale", "addlereg", "addizregionale", "addizreg", "addregionale", "addreg", "addirpefreg", "addizionaleirpefreg", "rataaddreg", "rataaddizreg", "ratadizionaleregionale", "trattaddreg")
        private val COMUNALE = listOf("addizionalecomunale", "addizionalecom", "addlecomunale", "addlecom", "addizcomunale", "addizcom", "addcomunale", "addcom", "addirpefcom", "addizionaleirpefcom", "rataaddcom", "rataaddizcom", "trattaddcom", "accontoaddcom", "accontoaddizcom")
        private val CONTRIBUTI = listOf(
            "totalecontributi", "totctrprevid", "totcontributi", "totcontrprevid", "contributiprevidenziali", "ritenuteprevidenziali", "ritenutesociali", "contributisociali", "ritenuteprevass", "totaleritenutesociali", "ritenuteinps",
            "contributiinps", "contributoinps", "contributoivs", "contribivs", "contributiivs", "contrivs", "ctrivs", "contributicdip", "inpscdip", "inpsdipendente", "fapivs", "contributofap", "ivs", "contributi",
        )
        private val AZIENDA = listOf("ragionesociale", "datoredilavoro", "denominazioneazienda", "azienda", "ditta", "impresa")
        private val NON_NOMI = listOf("via", "viale", "piazza", "corso", "codice", "cod", "pos", "matricola", "sede", "indirizzo", "cognome", "nome", "livello", "liv", "qualifica", "mansione", "data", "periodo", "mese", "part", "scad", "assunzione", "partita", "piva", "cedolino", "foglio", "pag", "inps", "inail", "descrizione", "centro", "reparto", "filiale")
        private val INIZI = listOf("totale", "netto", "imponibile", "irpef", "addiz", "livello", "retribuzionenetta")
        private val UNITA = setOf("ore", "giorni", "eur", "euro", "ggg")
        private val MESI = listOf("gennaio", "febbraio", "marzo", "aprile", "maggio", "giugno", "luglio", "agosto", "settembre", "ottobre", "novembre", "dicembre", "tredicesima", "quattordicesima")
        private val RE_PROGR = Regex("progress|^progr|annuo$|annui$|annuale|annoprec|dainizioanno")
        private val RE_IMPORTO = Regex("""\d[.,]\d{2,5}[-+]?$""")
        private val RE_PEZZO_NUM = Regex("""[-+]?[\d.,]+[-+]?|[-]""")
        private val RE_NUMERO_INTERO = Regex("""-?\d{1,3}(?:[.,]?\d{3})*[.,]\d{1,5}-?""")
        private val RE_ORE = Regex("""\b(ore|hh?|h\.)\b""")
        private val RE_GIORNI = Regex("""\b(gg|giorni|gior)\b""")
        private val RE_LIVELLO = Regex("""(?i)\d{1,2}\s*[°ª^º]?\s*(s|super|q|[a-z]\d?|bis|livello)?|[a-f]\s?\d?|[ivx]{1,4}|q|quadro|dir\.?|\d[a-z]{1,2}\d?""")
        private val RE_MESE = Regex("""\b(0?[1-9]|1[0-4])\s*[/\-. ]\s*(20\d{2})\b""")
        private val RE_DATA = Regex("""\d{1,2}[/.\-]\d{1,2}[/.\-]\d{2,4}""")
        private val RE_DUE_CASELLE = Regex("""([A-Za-z]{2,}\.|prec|PREC)([A-Za-z]{4,})""")
        private val RE_DATA_E_ALTRO = Regex("""(\d{2}/\d{2}/20\d{2})(\S{1,3})""")
        private val RE_DUE_IMPORTI = Regex("""(\d{1,3}(?:\.\d{3})*,\d{2})(\d{1,3}(?:\.\d{3})*,\d{0,2})""")
        private val RE_CODA = Regex("""\d{2}[-+]?""")
        private val RE_SENZA_VIRGOLA = Regex("""-?\d{3,5}""")
        private val RE_FORMA = Regex("""(?i)(?<![\p{L}\d])(s\.?\s?r\.?\s?l\.?\s?s?|s\.?\s?p\.?\s?a|s\.?\s?n\.?\s?c|s\.?\s?a\.?\s?s|soc\.?\s?coop\w*|societ[aà] cooperativa|onlus)\.?(?![\p{L}\d])""")
        private val RE_NUM = Regex("""^[-+]?\d[\d.,]*[-+]?$""")

        fun lettere(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFD).lowercase().filter { it in 'a'..'z' }

        /** Numero, correggendo le lettere che l'OCR scambia per cifre ("1.68l,O2"). */
        fun numeroDi(t: String): Double? {
            var s = t.trim(' ', ':', ';', '=', '*', '(', ')')
            if (s.isEmpty() || s.none { it.isDigit() } || s.contains('/') || s.contains('%')) return null
            if (s.any { it.isLetter() }) {
                val c = s.map { when (it) { 'O', 'o', 'Q', 'D' -> '0'; 'l', 'I', 'i', 'L' -> '1'; 'S', 's' -> '5'; 'B' -> '8'; 'Z', 'z' -> '2'; else -> it } }.joinToString("")
                // si accetta solo se il risultato è un importo vero e proprio, altrimenti è una sigla (C2, 4S)
                if (s.count { it.isDigit() } < 2 || !Regex("""^-?(\d{1,3}([.,]\d{3})*|\d{4,6})[.,]\d{2}-?$""").matches(c)) return null
                s = c
            }
            // "3.434.00": la virgola letta come punto
            if (Regex("""-?\d{1,3}(\.\d{3})+\.\d{2}-?""").matches(s)) s = s.replace(Regex("""\.(\d{2}-?)$"""), ",$1")
            if (!RE_NUM.matches(s)) return null
            return ParserCedolino.parseNumero(s.trimEnd('+').trimStart('+'))
        }

        private fun distanza(a: String, b: String): Int {
            var p = IntArray(b.length + 1) { it }
            for (i in 1..a.length) {
                val c = IntArray(b.length + 1); c[0] = i
                for (j in 1..b.length) c[j] = minOf(c[j - 1] + 1, p[j] + 1, p[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
                p = c
            }
            return p[b.length]
        }

        /** Le righe di testo ricostruite dalle posizioni: colonne separate da due spazi. */
        fun righeDiTesto(tutti: List<Pezzo>): String {
            val pezzi = tutti.filter { it.casella == null }
            if (pezzi.isEmpty()) return ""
            val h = pezzi.map { it.h }.sorted()[pezzi.size / 2]
            val g = mutableListOf<MutableList<Pezzo>>()
            for (p in pezzi.sortedBy { it.cy }) {
                val u = g.lastOrNull()
                if (u != null && abs(p.cy - u.map { it.cy }.average().toFloat()) <= h * 0.45f) u += p else g += mutableListOf(p)
            }
            return g.joinToString("\n") { r ->
                val s = StringBuilder(); var prec: Pezzo? = null
                for (p in r.sortedBy { it.x0 }) { prec?.let { s.append(if (p.x0 - it.x1 > it.h * 0.75f) "  " else " ") }; s.append(p.testo); prec = p }
                s.toString()
            }
        }
    }
}
