// Copyright © Roberto Di Flumeri
package com.scouttable.app.data

import java.text.Normalizer

/**
 * Un gruppo di schede che sembrano lo stesso giocatore: [keep] resta (la più completa, salvo
 * scelta diversa dell'utente), [remove] vengono eliminate. [reasons] spiega perché sono simili.
 */
data class DuplicateGroup(
    val players: List<Player>,
    val keepId: String,
    val reasons: List<String>,
) {
    val keep: Player get() = players.first { it.id == keepId }
    val remove: List<Player> get() = players.filter { it.id != keepId }
}

/**
 * Ricerca dei giocatori duplicati nella lista di uno sport. Due schede sono lo stesso giocatore se:
 *  - hanno lo stesso link della fonte (Proballers, Wikipedia, FBref...), oppure
 *  - hanno lo stesso nome (senza accenti, maiuscole e punteggiatura) e lo stesso anno di nascita, oppure
 *  - hanno lo stesso nome, a una delle due manca l'anno e la nazione coincide (o manca).
 * Stesso nome ma anni diversi (es. padre e figlio) NON sono duplicati.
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
    }

    private fun reason(a: Key, b: Key): String? {
        if (a.url != null && a.url == b.url) return "stesso link della fonte"
        if (a.name.isEmpty() || a.name != b.name) return null
        if (a.p.anno != 0 && a.p.anno == b.p.anno) return "stesso nome e anno di nascita"
        if (a.p.anno == 0 || b.p.anno == 0) {
            if (a.nation.isEmpty() || b.nation.isEmpty() || a.nation == b.nation) return "stesso nome (anno di nascita mancante)"
        }
        return null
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
    fun find(players: List<Player>): List<DuplicateGroup> {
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

    /** La scheda tenuta eredita i segni manuali (stella, scouting, visionato) delle schede eliminate. */
    fun merged(group: DuplicateGroup): Player {
        val k = group.keep
        return k.copy(
            star = group.players.any { it.star },
            scouting = group.players.any { it.scouting },
            visionato = group.players.any { it.visionato },
        )
    }
}
