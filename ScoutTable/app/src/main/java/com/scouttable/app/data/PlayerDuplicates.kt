// Copyright © Roberto Di Flumeri
package com.scouttable.app.data

import java.text.Normalizer

/**
 * Un gruppo di schede che sembrano lo stesso giocatore: [keep] resta (la più completa, salvo
 * scelta diversa dell'utente), [remove] vengono eliminate. [reasons] spiega perché sono simili.
 * [possible] = possibile duplicato (nomi simili ma dati uguali, o stesso nome senza anno): non è
 * certo, quindi nel dialogo parte non spuntato e si elimina solo se l'utente lo approva.
 */
data class DuplicateGroup(
    val players: List<Player>,
    val keepId: String,
    val reasons: List<String>,
    val possible: Boolean = false,
) {
    val keep: Player get() = players.first { it.id == keepId }
    val remove: List<Player> get() = players.filter { it.id != keepId }
}

/** Esito della correzione: gruppi di duplicati (certi e possibili) e omonimi lasciati separati. */
data class DuplicateReport(
    val groups: List<DuplicateGroup>,
    /** Schede con lo stesso nome ma persone diverse (anni o nazioni diversi): non si toccano. */
    val homonyms: List<List<Player>>,
) {
    val sure: List<DuplicateGroup> get() = groups.filter { !it.possible }
    val possible: List<DuplicateGroup> get() = groups.filter { it.possible }
}

/**
 * Ricerca dei giocatori duplicati nella lista di uno sport.
 *
 * Duplicati certi (proposti già spuntati):
 *  - stesso link della fonte (Proballers, Wikipedia, FBref...), oppure
 *  - stesso nome (senza accenti, maiuscole e punteggiatura) e stesso anno di nascita.
 *
 * Possibili duplicati (da approvare a mano, partono non spuntati):
 *  - stesso nome, a una delle due manca l'anno e la nazione coincide (o manca): può essere un omonimo;
 *  - nomi simili (parole invertite, nome puntato "L. Doncic", nome incompleto, errore di battitura)
 *    ma dati uguali: stesso anno di nascita, oppure stesse presenze e stessi punti/gol, oppure
 *    stessa nazione e stesso club. Dati in contrasto (anni o nazioni diversi) escludono la coppia.
 *
 * Omonimi: stesso nome ma anni (o nazioni) diversi, es. padre e figlio. NON sono duplicati e
 * vengono solo elencati.
 */
object PlayerDuplicates {

    private val MARKS = Regex("\\p{M}+")
    private val NON_ALNUM = Regex("[^a-z0-9]+")

    fun normalizeName(nome: String): String =
        Normalizer.normalize(nome, Normalizer.Form.NFD)
            .replace(MARKS, "")
            .lowercase()
            .replace(NON_ALNUM, " ")
            .trim()

    fun normalizeUrl(url: String?): String? = url?.trim()?.lowercase()
        ?.removePrefix("https://")?.removePrefix("http://")?.removePrefix("www.")
        ?.substringBefore('#')?.trimEnd('/')
        ?.takeIf { it.isNotBlank() }

    private fun normalizeNation(n: String) = normalizeName(n)

    /** Perché [a] e [b] sono lo stesso giocatore, o null se non lo sono. */
    fun reason(a: Player, b: Player): String? = reason(Key(a), Key(b))

    /** Nome, link e nazione già normalizzati una volta sola per scheda (prima si rifaceva per ogni coppia). */
    private class Key(val p: Player) {
        val name = normalizeName(p.nome)
        val url = normalizeUrl(p.proballersUrl)
        val nation by lazy { normalizeNation(p.nazione) }
        val club by lazy { normalizeName(p.carrieraMigliore) }
    }

    private fun reason(a: Key, b: Key): String? {
        if (a.url != null && a.url == b.url) return "stesso link della fonte"
        if (a.name.isEmpty() || a.name != b.name) return null
        if (a.p.anno != 0 && a.p.anno == b.p.anno) return "stesso nome e anno di nascita"
        return null
    }

    /** Stesso nome ma un anno mancante: forse la stessa persona, forse un omonimo. */
    private fun sameNameNoYear(a: Key, b: Key): String? {
        if (a.name.isEmpty() || a.name != b.name) return null
        if (a.p.anno != 0 && b.p.anno != 0) return null
        if (a.nation.isNotEmpty() && b.nation.isNotEmpty() && a.nation != b.nation) return null
        return "stesso nome, anno di nascita mancante (può essere un omonimo)"
    }

    /** Perché i nomi [a] e [b] (diversi) sembrano la stessa persona, o null. */
    internal fun similarNames(a: String, b: String): String? {
        if (a == b || a.isEmpty() || b.isEmpty()) return null
        val ta = a.split(' ').filter { it.isNotEmpty() }
        val tb = b.split(' ').filter { it.isNotEmpty() }
        if (ta.sorted() == tb.sorted()) return "nome con le parole invertite"
        if (ta.size == tb.size && ta.size > 1 && ta.indices.all { i ->
                ta[i] == tb[i] || (ta[i].length == 1 && tb[i].startsWith(ta[i])) || (tb[i].length == 1 && ta[i].startsWith(tb[i]))
            }) return "nome puntato"
        val (small, big) = if (ta.size <= tb.size) ta to tb else tb to ta
        if (small.size < big.size && big.size - small.size <= 2 && small.sumOf { it.length } >= 4 &&
            big.containsAll(small)) return "nome incompleto"
        val ca = a.replace(" ", ""); val cb = b.replace(" ", "")
        if (minOf(ca.length, cb.length) >= 5) {
            val max = if (maxOf(ca.length, cb.length) >= 10) 2 else 1
            if (kotlin.math.abs(ca.length - cb.length) <= max && levenshtein(ca, cb, max) <= max) return "nome quasi uguale"
        }
        return null
    }

    /** Distanza di modifica fra [a] e [b], fermandosi appena supera [limit]. */
    private fun levenshtein(a: String, b: String, limit: Int): Int {
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            var rowMin = cur[0]
            for (j in 1..b.length) {
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
                rowMin = minOf(rowMin, cur[j])
            }
            if (rowMin > limit) return limit + 1
            prev = cur
        }
        return prev[b.length]
    }

    /** Quali dati uguali hanno [a] e [b], o null se i dati non bastano o sono in contrasto. */
    private fun sameData(a: Key, b: Key): String? {
        if (a.p.anno != 0 && b.p.anno != 0 && a.p.anno != b.p.anno) return null
        if (a.nation.isNotEmpty() && b.nation.isNotEmpty() && a.nation != b.nation) return null
        val sameYear = a.p.anno != 0 && a.p.anno == b.p.anno
        val sameStats = a.p.presenze > 0 && a.p.presenze == b.p.presenze && a.p.punteggio == b.p.punteggio
        val sameClub = a.club.isNotEmpty() && a.club == b.club && a.nation.isNotEmpty() && a.nation == b.nation
        val what = listOfNotNull(
            "anno".takeIf { sameYear },
            "statistiche".takeIf { sameStats },
            "nazione e club".takeIf { sameClub },
        )
        return if (what.isEmpty()) null else "stessi dati (${what.joinToString(", ")})"
    }

    /** Quanti dati ha la scheda: si tiene la più completa. */
    fun completeness(p: Player): Int = listOf(
        p.anno != 0, p.nazione.isNotBlank(), p.ruolo.isNotBlank(), p.carrieraMigliore.isNotBlank(),
        !p.logoPath.isNullOrBlank(), !p.secondLogoPath.isNullOrBlank(), !p.proballersUrl.isNullOrBlank(),
        p.competizione.isNotBlank(), p.presenze > 0, p.punteggio > 0, p.assist > 0, p.rimbalzi > 0,
        p.presenzeNazionale > 0, p.punteggioNazionale > 0, p.golSubiti > 0, p.tackle > 0,
        p.effMedio > 0, p.minutiCarriera > 0, !p.giovanili.isNullOrBlank(), p.college.isNotBlank(),
    ).count { it }

    /** La scheda da tenere: la più completa, poi la revisionata più di recente, poi l'ultima aggiornata. */
    fun best(players: List<Player>): Player = players.maxWith(
        compareBy<Player> { completeness(it) }.thenBy { it.lastReviewedAt }.thenBy { it.updatedAt },
    )

    /**
     * Si confrontano solo le schede con lo stesso link o lo stesso nome normalizzato (a gruppi),
     * non ogni scheda con tutte le altre: con 1860 giocatori erano 1,7 milioni di confronti e la
     * ricerca non finiva più. Una scheda senza anno non unisce due omonimi con anni diversi.
     */
    fun find(players: List<Player>): List<DuplicateGroup> = report(players).groups

    /** Duplicati certi, possibili duplicati e omonimi di [players]. */
    fun report(players: List<Player>): DuplicateReport {
        val sure = findSure(players)
        val possible = findPossible(players, sure)
        val groups = sure + possible
        return DuplicateReport(groups, homonyms(players, groups))
    }

    private fun findSure(players: List<Player>): List<DuplicateGroup> {
        val keys = players.map(::Key)
        val n = keys.size
        val parent = IntArray(n) { it }
        // Anni di nascita noti di ogni gruppo: due gruppi con anni diversi restano separati.
        val years = Array(n) { i -> if (keys[i].p.anno != 0) mutableSetOf(keys[i].p.anno) else mutableSetOf() }
        val reasons = mutableMapOf<Int, MutableSet<String>>()
        fun root(i: Int): Int {
            var r = i
            while (parent[r] != r) r = parent[r]
            var c = i
            while (parent[c] != r) { val next = parent[c]; parent[c] = r; c = next }
            return r
        }
        fun union(i: Int, j: Int, why: String, force: Boolean) {
            val ri = root(i); val rj = root(j)
            if (ri == rj) { reasons.getOrPut(ri) { mutableSetOf() }.add(why); return }
            if (!force && years[ri].isNotEmpty() && years[rj].isNotEmpty() && years[ri] != years[rj]) return
            parent[rj] = ri
            years[ri].addAll(years[rj])
            val merged = reasons.getOrPut(ri) { mutableSetOf() }
            reasons.remove(rj)?.let(merged::addAll)
            merged.add(why)
        }
        // 1) stesso link della fonte
        keys.indices.filter { keys[it].url != null }.groupBy { keys[it].url }.values.forEach { idx ->
            for (k in 1 until idx.size) union(idx[0], idx[k], "stesso link della fonte", force = true)
        }
        // 2) stesso nome: prima le coppie con lo stesso anno, poi quelle con l'anno mancante
        keys.indices.filter { keys[it].name.isNotEmpty() }.groupBy { keys[it].name }.values
            .filter { it.size > 1 }
            .forEach { idx ->
                val ordered = idx.sortedBy { if (keys[it].p.anno != 0) 0 else 1 }
                for (x in ordered.indices) for (y in x + 1 until ordered.size) {
                    val i = ordered[x]; val j = ordered[y]
                    val why = reason(keys[i], keys[j]) ?: continue
                    union(i, j, why, force = false)
                }
            }
        return (0 until n).groupBy { root(it) }
            .filter { it.value.size > 1 }
            .map { (r, idx) ->
                val group = idx.map { players[it] }.sortedBy { it.nome.lowercase() }
                DuplicateGroup(group, best(group).id, reasons[r].orEmpty().toList())
            }
            .sortedBy { it.keep.nome.lowercase() }
    }

    /**
     * Possibili duplicati fra le schede rimaste dopo i duplicati certi (di ogni gruppo certo
     * conta solo la scheda tenuta). Per non confrontare ogni scheda con tutte le altre si
     * confrontano solo le schede che hanno in comune una parola del nome, l'inizio o la fine del
     * nome: le parole troppo comuni (più di 300 schede) non fanno da gruppo.
     */
    private fun findPossible(players: List<Player>, sure: List<DuplicateGroup>): List<DuplicateGroup> {
        val removed = sure.flatMap { g -> g.remove.map { it.id } }.toSet()
        val keys = players.filter { it.id !in removed }.map(::Key)
        val n = keys.size
        val blocks = HashMap<String, MutableList<Int>>()
        keys.forEachIndexed { i, k ->
            if (k.name.isEmpty()) return@forEachIndexed
            val compact = k.name.replace(" ", "")
            val bk = k.name.split(' ').filter { it.length >= 3 }.map { "t:$it" }.toMutableSet()
            bk += "p:" + compact.take(4)
            bk += "s:" + compact.takeLast(4)
            bk.forEach { blocks.getOrPut(it) { mutableListOf() }.add(i) }
        }
        val parent = IntArray(n) { it }
        val years = Array(n) { i -> if (keys[i].p.anno != 0) mutableSetOf(keys[i].p.anno) else mutableSetOf() }
        val reasons = mutableMapOf<Int, MutableSet<String>>()
        fun root(i: Int): Int {
            var r = i
            while (parent[r] != r) r = parent[r]
            var c = i
            while (parent[c] != r) { val next = parent[c]; parent[c] = r; c = next }
            return r
        }
        val seen = HashSet<Long>()
        blocks.values.filter { it.size in 2..300 }.forEach { idx ->
            for (x in idx.indices) for (y in x + 1 until idx.size) {
                val i = idx[x]; val j = idx[y]
                if (!seen.add(minOf(i, j).toLong() * n + maxOf(i, j))) continue
                val a = keys[i]; val b = keys[j]
                val why = if (a.name == b.name) sameNameNoYear(a, b)
                else similarNames(a.name, b.name)?.let { nm -> sameData(a, b)?.let { "$nm, $it" } }
                if (why == null) continue
                val ri = root(i); val rj = root(j)
                if (ri != rj) {
                    if (years[ri].isNotEmpty() && years[rj].isNotEmpty() && years[ri] != years[rj]) continue
                    parent[rj] = ri
                    years[ri].addAll(years[rj])
                    reasons.remove(rj)?.let { reasons.getOrPut(ri) { mutableSetOf() }.addAll(it) }
                }
                reasons.getOrPut(ri) { mutableSetOf() }.add(why)
            }
        }
        return (0 until n).groupBy { root(it) }
            .filter { it.value.size > 1 }
            .map { (r, idx) ->
                val group = idx.map { keys[it].p }.sortedBy { it.nome.lowercase() }
                DuplicateGroup(group, best(group).id, reasons[r].orEmpty().toList(), possible = true)
            }
            .sortedBy { it.keep.nome.lowercase() }
    }

    /** Schede con lo stesso nome che non finiscono tutte nello stesso gruppo: persone diverse. */
    private fun homonyms(players: List<Player>, groups: List<DuplicateGroup>): List<List<Player>> {
        val groupOf = HashMap<String, Int>()
        groups.forEachIndexed { gi, g -> g.players.forEach { groupOf[it.id] = gi } }
        return players.groupBy { normalizeName(it.nome) }
            .filter { (name, list) -> name.isNotEmpty() && list.size > 1 }
            .values
            .filter { list -> list.map { groupOf[it.id] ?: -1 - list.indexOf(it) }.toSet().size > 1 }
            .map { list -> list.sortedBy { it.anno } }
            .sortedBy { it.first().nome.lowercase() }
    }

    /** La scheda tenuta eredita i segni manuali (stella, scouting, visionato) delle schede eliminate. */
    fun merged(group: DuplicateGroup): Player {
        val k = group.keep
        return k.copy(
            star = group.players.any { it.star },
            scouting = group.players.any { it.scouting },
            visionato = group.players.any { it.visionato },
            visionatoVideo = group.players.any { it.visionatoVideo },
            aspetto = k.aspetto ?: group.players.firstNotNullOfOrNull { it.aspetto },
        )
    }
}
