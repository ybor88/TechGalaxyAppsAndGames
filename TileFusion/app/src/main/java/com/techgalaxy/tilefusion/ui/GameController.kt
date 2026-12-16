// Copyright © Roberto Di Flumeri
package com.techgalaxy.tilefusion.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.techgalaxy.tilefusion.data.Store
import com.techgalaxy.tilefusion.game.CELLS
import com.techgalaxy.tilefusion.game.Engine
import com.techgalaxy.tilefusion.game.GameState
import com.techgalaxy.tilefusion.game.MoveResult
import com.techgalaxy.tilefusion.game.PowerUp
import com.techgalaxy.tilefusion.game.SIZE

/** Riepilogo di fine partita. */
data class GameOver(
    val score: Long,
    val maxTile: Long,
    val newRecord: Boolean,
    val rank: Int,
    val daily: Boolean,
    val target: Long,
    val reached: Boolean,
)

/** Stato dell'interfaccia di gioco: partita, catena che il dito sta tracciando, aiuto scelto. */
class GameController(private val store: Store) {
    var state by mutableStateOf<GameState?>(null)
        private set
    var chain by mutableStateOf<List<Int>>(emptyList())
        private set
    /** Righe di caduta di ogni casella nell'ultima mossa; [tick] cambia a ogni mossa e fa partire
     *  l'animazione. */
    var drops by mutableStateOf(List(CELLS) { 0 })
        private set
    var tick by mutableIntStateOf(0)
        private set
    var popAt by mutableIntStateOf(-1)
        private set
    var lastGain by mutableStateOf(0L)
        private set
    var armed by mutableStateOf<PowerUp?>(null)
        private set
    var best by mutableStateOf(store.best)
        private set
    var hint by mutableStateOf<String?>(null)
        private set
    var over by mutableStateOf<GameOver?>(null)
        private set
    /** Sfida del giorno appena completata: si mostra il premio una volta. */
    var dailyWon by mutableStateOf(false)
    var paused by mutableStateOf(false)

    private var bestAtStart = 0L

    fun hasSaved(daily: Boolean) = store.loadGame(daily) != null

    fun start(daily: Boolean, resume: Boolean) {
        val saved = if (resume) store.loadGame(daily) else null
        val s = saved ?: if (daily) {
            Engine.newGame(Store.todaySeed(), daily = true, target = Store.todayTarget())
        } else {
            val bonus = store.bonus
            store.bonus = 0
            Engine.newGame(System.nanoTime(), bonus = bonus)
        }
        state = s
        store.saveGame(s)
        bestAtStart = store.best
        best = store.best
        chain = emptyList()
        armed = null
        over = null
        paused = false
        dailyWon = false
        popAt = -1
        lastGain = 0
        // Ingresso: tutte le tile scendono dall'alto.
        drops = List(CELLS) { SIZE }
        tick++
        hint = if (s.daily && !s.targetReached) tr("Challenge: reach the ${formatTile(s.target)} tile", "Sfida: raggiungi la tile ${formatTile(s.target)}") else null
        checkStuck()
    }

    // ----- catena tracciata con il dito -----

    fun dragStart(i: Int) {
        if (armed != null || over != null) return
        chain = listOf(i)
    }

    /** Il dito passa su [i]: allunga la catena, o torna indietro se ripassa sulla penultima tile. */
    fun dragTo(i: Int): Boolean {
        val s = state ?: return false
        if (chain.isEmpty() || i == chain.last()) return false
        if (chain.size >= 2 && i == chain[chain.size - 2]) {
            chain = chain.dropLast(1)
            return true
        }
        if (Engine.canExtend(s, chain, i)) {
            chain = chain + i
            return true
        }
        return false
    }

    fun dragEnd(): Boolean {
        val s = state ?: return false
        val c = chain
        chain = emptyList()
        val res = Engine.merge(s, c) ?: return false
        apply(res)
        return true
    }

    fun cancelDrag() {
        chain = emptyList()
    }

    /** Valore che nascerebbe chiudendo ora la catena (null con una sola tile). */
    fun preview(): Long? {
        val s = state ?: return null
        if (chain.size < 2) return null
        return Engine.chainResult(s.at(chain[0]), chain.size)
    }

    // ----- aiuti -----

    fun choosePowerUp(p: PowerUp) {
        val s = state ?: return
        if (over != null || s.count(p) <= 0) return
        if (p == PowerUp.SHUFFLE) {
            armed = null
            Engine.shuffle(s)?.let { apply(it, shuffled = true) }
            return
        }
        armed = if (armed == p) null else p
        hint = when (armed) {
            PowerUp.BOMB -> tr("Tap a tile: it explodes with the 8 around it", "Tocca una tile: esplode insieme alle 8 intorno")
            PowerUp.HAMMER -> tr("Tap the tile to break", "Tocca la tile da rompere")
            else -> null
        }
    }

    fun tapCell(i: Int) {
        val s = state ?: return
        val res = when (armed) {
            PowerUp.BOMB -> Engine.bomb(s, i)
            PowerUp.HAMMER -> Engine.hammer(s, i)
            else -> null
        } ?: return
        armed = null
        hint = null
        apply(res)
    }

    // ----- partita -----

    private fun apply(res: MoveResult, shuffled: Boolean = false) {
        val wasReached = state?.targetReached == true
        state = res.state
        drops = res.drops
        popAt = res.mergedAt
        lastGain = res.gained
        tick++
        store.updateBest(res.state.score)
        best = store.best
        store.saveGame(res.state)
        hint = if (shuffled) tr("Board shuffled", "Tabellone mescolato") else null
        if (res.state.daily && res.state.targetReached && !wasReached) {
            store.completeDaily()
            dailyWon = true
        }
        if (res.state.daily && !res.state.targetReached && hint == null) {
            hint = tr("Challenge: reach the ${formatTile(res.state.target)} tile", "Sfida: raggiungi la tile ${formatTile(res.state.target)}")
        }
        checkStuck()
    }

    private fun checkStuck() {
        val s = state ?: return
        if (Engine.hasMoves(s.cells)) return
        if (Engine.canContinue(s)) {
            hint = tr("No merge possible: use a power-up!", "Nessuna unione possibile: usa un aiuto!")
        } else {
            finish()
        }
    }

    /** Chiude la partita: punteggio in classifica e riepilogo. */
    fun finish() {
        val s = state ?: return
        val rank = store.addScore(s)
        store.clearGame(s.daily)
        best = store.best
        over = GameOver(
            score = s.score, maxTile = s.maxTile, newRecord = s.score > bestAtStart && s.score > 0,
            rank = rank, daily = s.daily, target = s.target, reached = s.targetReached,
        )
        paused = false
    }

    /** App in background: partita salvata e in pausa al ritorno. */
    fun pauseForBackground() {
        val s = state ?: return
        if (over != null) return
        store.saveGame(s)
        chain = emptyList()
        paused = true
    }

    /** Uscita al menu senza chiudere la partita: resta salvata e si può continuare. */
    fun leave() {
        state?.let { store.saveGame(it) }
        paused = false
        armed = null
        chain = emptyList()
    }
}
