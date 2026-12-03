// Copyright © Roberto Di Flumeri
package com.techgalaxy.tilefusion.game

import kotlin.math.abs
import kotlin.random.Random

/** Lato del tabellone: 5×5 tile, sempre pieno. */
const val SIZE = 5
const val CELLS = SIZE * SIZE

/** Aiuti a disposizione all'inizio di ogni partita (oltre a quelli vinti con la sfida del giorno). */
const val START_POWERUPS = 3

enum class PowerUp { BOMB, SHUFFLE, HAMMER }

/**
 * Stato completo di una partita. [cells] contiene il valore di ogni casella (sempre una potenza
 * di 2), riga per riga. Immutabile: ogni mossa restituisce un nuovo stato.
 */
data class GameState(
    val cells: List<Long>,
    val score: Long = 0,
    val moves: Int = 0,
    /** Seme della partita: con la sfida del giorno è la data, quindi la stessa per tutti. */
    val seed: Long,
    val bombs: Int = START_POWERUPS,
    val shuffles: Int = START_POWERUPS,
    val hammers: Int = START_POWERUPS,
    val daily: Boolean = false,
    /** Sfida del giorno: tile da raggiungere (0 nella partita classica). */
    val target: Long = 0,
    val targetReached: Boolean = false,
) {
    fun at(i: Int) = cells[i]
    val maxTile: Long get() = cells.max()
    fun count(p: PowerUp) = when (p) {
        PowerUp.BOMB -> bombs
        PowerUp.SHUFFLE -> shuffles
        PowerUp.HAMMER -> hammers
    }
}

/** Risultato di una mossa: nuovo stato, di quante righe è caduta ogni casella (per l'animazione),
 *  la casella in cui è nata la tile fusa (-1 se nessuna) e i punti guadagnati. */
data class MoveResult(val state: GameState, val drops: List<Int>, val mergedAt: Int, val gained: Long)

object Engine {

    fun row(i: Int) = i / SIZE
    fun col(i: Int) = i % SIZE

    /** Vicine in orizzontale, verticale e diagonale. */
    fun adjacent(a: Int, b: Int): Boolean =
        a != b && abs(row(a) - row(b)) <= 1 && abs(col(a) - col(b)) <= 1

    /** Valore della tile che nasce unendo [n] tile da [value]: la somma arrotondata alla potenza di 2
     *  inferiore. 2+2 = 4, tre 2 = 4, quattro 2 = 8: le catene lunghe valgono di più. */
    fun chainResult(value: Long, n: Int): Long = value * Integer.highestOneBit(n)

    /** Si può allungare la catena [chain] con la casella [next]? */
    fun canExtend(state: GameState, chain: List<Int>, next: Int): Boolean {
        if (next !in 0 until CELLS) return false
        if (chain.isEmpty()) return true
        if (next in chain) return false
        val last = chain.last()
        return adjacent(last, next) && state.at(next) == state.at(last)
    }

    fun newGame(seed: Long, daily: Boolean = false, target: Long = 0, bonus: Int = 0): GameState {
        val rng = Random(seed)
        var cells: List<Long>
        do {
            cells = List(CELLS) { spawnValue(rng, 0) }
        } while (!hasMoves(cells))
        return GameState(
            cells = cells, seed = seed, daily = daily, target = target,
            bombs = START_POWERUPS + bonus, shuffles = START_POWERUPS + bonus, hammers = START_POWERUPS + bonus,
        )
    }

    /** Unisce la catena: la tile nuova nasce nell'ultima casella toccata, le altre spariscono,
     *  quelle sopra cadono e ne entrano di nuove dall'alto. */
    fun merge(state: GameState, chain: List<Int>): MoveResult? {
        if (chain.size < 2) return null
        for (k in 1 until chain.size) if (!canExtend(state, chain.subList(0, k), chain[k])) return null
        val value = chainResult(state.at(chain[0]), chain.size)
        val cells = state.cells.toMutableList()
        chain.dropLast(1).forEach { cells[it] = 0 }
        val last = chain.last()
        cells[last] = value
        val (filled, drops, newIndex) = collapse(cells, rngFor(state), last)
        val gained = value
        val next = state.copy(
            cells = filled,
            score = state.score + gained,
            moves = state.moves + 1,
            targetReached = state.targetReached || (state.target > 0 && filled.max() >= state.target),
        )
        return MoveResult(next, drops, newIndex, gained)
    }

    /** Bomba: elimina la casella scelta e le 8 intorno. */
    fun bomb(state: GameState, center: Int): MoveResult? {
        if (state.bombs <= 0) return null
        val cells = state.cells.toMutableList()
        for (i in 0 until CELLS) if (i == center || adjacent(i, center)) cells[i] = 0
        val (filled, drops) = collapse(cells, rngFor(state), -1)
        return MoveResult(state.copy(cells = filled, moves = state.moves + 1, bombs = state.bombs - 1), drops, -1, 0)
    }

    /** Martello: elimina una sola tile. */
    fun hammer(state: GameState, index: Int): MoveResult? {
        if (state.hammers <= 0) return null
        val cells = state.cells.toMutableList()
        cells[index] = 0
        val (filled, drops) = collapse(cells, rngFor(state), -1)
        return MoveResult(state.copy(cells = filled, moves = state.moves + 1, hammers = state.hammers - 1), drops, -1, 0)
    }

    /** Mescola: rimescola le tile del tabellone garantendo almeno una mossa possibile. */
    fun shuffle(state: GameState): MoveResult? {
        if (state.shuffles <= 0) return null
        val rng = rngFor(state)
        var cells = state.cells.shuffled(rng)
        var tries = 0
        while (!hasMoves(cells) && tries++ < 60) cells = cells.shuffled(rng)
        if (!hasMoves(cells)) {
            // Valori tutti diversi: si copia un valore sulla casella accanto per creare una coppia.
            val m = cells.toMutableList()
            m[1] = m[0]
            cells = m
        }
        return MoveResult(
            state.copy(cells = cells, moves = state.moves + 1, shuffles = state.shuffles - 1),
            List(CELLS) { 0 }, -1, 0,
        )
    }

    fun hasMoves(cells: List<Long>): Boolean {
        for (i in 0 until CELLS) for (j in i + 1 until CELLS) {
            if (adjacent(i, j) && cells[i] == cells[j]) return true
        }
        return false
    }

    fun canContinue(state: GameState): Boolean =
        hasMoves(state.cells) || state.bombs > 0 || state.shuffles > 0 || state.hammers > 0

    /**
     * Tile nuova: valori bassi più probabili. Quando sul tabellone c'è una tile grande, il valore
     * minimo sale (oltre 1024 non nascono più i 2), così la partita resta giocabile.
     */
    fun spawnValue(rng: Random, maxTile: Long): Long {
        val level = if (maxTile <= 0) 0 else (63 - java.lang.Long.numberOfLeadingZeros(maxTile)) - 9
        val base = 2L shl level.coerceAtLeast(0)
        val roll = rng.nextInt(100)
        val mult = when {
            roll < 40 -> 1
            roll < 70 -> 2
            roll < 90 -> 4
            else -> 8
        }
        return base * mult
    }

    /** Generatore della mossa successiva: dipende solo da seme e numero di mosse, così una partita
     *  salvata riprende identica e la sfida del giorno è uguale per tutti. */
    private fun rngFor(state: GameState) = Random(state.seed * 1_000_003L + state.moves)

    private data class Collapsed(val cells: List<Long>, val drops: List<Int>, val tracked: Int)

    /** Gravità: le tile cadono negli spazi vuoti (valore 0), quelle nuove entrano dall'alto. */
    private fun collapse(cells: MutableList<Long>, rng: Random, tracked: Int): Collapsed {
        val max = cells.max()
        val out = MutableList(CELLS) { 0L }
        val drops = MutableList(CELLS) { 0 }
        var newTracked = -1
        for (c in 0 until SIZE) {
            var write = SIZE - 1
            for (r in SIZE - 1 downTo 0) {
                val i = r * SIZE + c
                if (cells[i] != 0L) {
                    val dest = write * SIZE + c
                    out[dest] = cells[i]
                    drops[dest] = write - r
                    if (i == tracked) newTracked = dest
                    write--
                }
            }
            val missing = write + 1
            for (r in write downTo 0) {
                val dest = r * SIZE + c
                out[dest] = spawnValue(rng, max)
                drops[dest] = missing
            }
        }
        return Collapsed(out, drops, newTracked)
    }
}
