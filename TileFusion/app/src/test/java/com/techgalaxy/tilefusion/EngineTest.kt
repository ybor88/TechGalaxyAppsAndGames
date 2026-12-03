// Copyright © Roberto Di Flumeri
package com.techgalaxy.tilefusion

import com.techgalaxy.tilefusion.game.CELLS
import com.techgalaxy.tilefusion.game.Engine
import com.techgalaxy.tilefusion.game.GameState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineTest {
    private fun board(vararg v: Long) = GameState(cells = v.toList(), seed = 42)

    @Test fun chainValues() {
        assertEquals(4L, Engine.chainResult(2, 2))
        assertEquals(4L, Engine.chainResult(2, 3))
        assertEquals(8L, Engine.chainResult(2, 4))
        assertEquals(16L, Engine.chainResult(2, 8))
        assertEquals(64L, Engine.chainResult(32, 2))
    }

    @Test fun adjacency() {
        assertTrue(Engine.adjacent(0, 1))
        assertTrue(Engine.adjacent(0, 6)) // diagonale
        assertTrue(!Engine.adjacent(4, 5)) // fine riga -> inizio riga successiva
        assertTrue(!Engine.adjacent(0, 2))
    }

    @Test fun mergeDropsAndRefills() {
        // Colonna 0: 2 in alto (riga 0) e 2 sotto (riga 1): unendo verso la riga 1 nasce un 4 lì.
        val cells = LongArray(CELLS) { (it % 2 + 1) * 8L }.toMutableList()
        cells[0] = 2; cells[5] = 2
        val s = GameState(cells = cells, seed = 1)
        val res = Engine.merge(s, listOf(0, 5))
        assertNotNull(res)
        res!!
        assertEquals(4L, res.state.at(5))
        assertEquals(5, res.mergedAt)
        assertEquals(4L, res.state.score)
        assertEquals(1, res.drops[0]) // la casella svuotata viene riempita dall'alto
        assertTrue(res.state.cells.all { it > 0 })
    }

    @Test fun invalidChains() {
        val cells = MutableList(CELLS) { if (it % 2 == 0) 2L else 4L }
        val s = GameState(cells = cells, seed = 1)
        assertNull(Engine.merge(s, listOf(0)))
        assertNull(Engine.merge(s, listOf(0, 1))) // valori diversi
        assertNull(Engine.merge(s, listOf(0, 2))) // non vicine
        assertNotNull(Engine.merge(s, listOf(0, 6))) // diagonale con stesso valore
    }

    @Test fun newGameAlwaysPlayable() {
        repeat(200) { seed ->
            val g = Engine.newGame(seed.toLong())
            assertTrue(Engine.hasMoves(g.cells))
            assertTrue(g.cells.all { it in setOf(2L, 4L, 8L, 16L) })
        }
    }

    @Test fun powerUps() {
        val g = Engine.newGame(7)
        val b = Engine.bomb(g, 12)!!
        assertEquals(g.bombs - 1, b.state.bombs)
        val h = Engine.hammer(g, 0)!!
        assertEquals(g.hammers - 1, h.state.hammers)
        val sh = Engine.shuffle(g)!!
        assertEquals(g.cells.sorted(), sh.state.cells.sorted())
        assertTrue(Engine.hasMoves(sh.state.cells))
    }

    @Test fun deterministicDaily() {
        assertEquals(Engine.newGame(20261203, daily = true).cells, Engine.newGame(20261203, daily = true).cells)
    }
}
