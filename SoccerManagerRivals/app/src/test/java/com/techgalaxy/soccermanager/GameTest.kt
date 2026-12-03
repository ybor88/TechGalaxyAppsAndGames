// Copyright © Roberto Di Flumeri
package com.techgalaxy.soccermanager

import com.techgalaxy.soccermanager.data.Career
import com.techgalaxy.soccermanager.game.Game
import com.techgalaxy.soccermanager.game.MatchEngine
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameTest {
    private fun career(seed: Int = 7) = Game.newCareer("Test FC", "TST", 0xFF1E5BD8, 0xFFFFFFFF, 1, Random(seed))

    @Test fun roundRobinEveryPairTwice() {
        val f = Game.roundRobin((0..9).toList())
        assertEquals(90, f.size)
        for (r in 1..18) {
            val teams = f.filter { it.round == r }.flatMap { listOf(it.home, it.away) }
            assertEquals(10, teams.toSet().size)
        }
        val pairs = f.groupBy { setOf(it.home, it.away) }
        assertEquals(45, pairs.size)
        pairs.values.forEach { assertEquals(2, it.size); assertTrue(it[0].home == it[1].away) }
    }

    @Test fun newCareerHasValidSquadsAndLineup() {
        val c = career()
        assertEquals(16, c.clubs.size)
        assertEquals(18, c.squad().size)
        assertEquals(11, Game.validLineup(c).toSet().size)
        assertEquals(8, c.cup.size)
        assertEquals(12, Game.market(c).size)
    }

    @Test fun fullSeasonCompletes() {
        val c = career()
        val rnd = Random(3)
        var played = 0
        while (Game.nextMatch(c, rnd) != null) { assertNotNull(Game.playNext(c, rnd)); played++ }
        assertTrue(c.seasonOver)
        assertTrue(Game.cupWinner(c) >= 0)
        assertEquals(18, c.fixtures.count { it.home == 0 || it.away == 0 })
        assertTrue(played in 18..22)
        assertEquals(c.matches, c.wins + c.draws + c.losses)
        Game.standings(c).forEach { assertEquals(18, it.p) }
        Game.newSeason(c, rnd)
        assertEquals(2, c.season)
        assertNotNull(Game.nextMatch(c, rnd))
    }

    @Test fun strongerTeamWinsMoreOften() {
        val c = career()
        val strong = Game.side(c, 0).copy(attack = 85.0, defense = 85.0)
        val weak = strong.copy(attack = 60.0, defense = 60.0)
        val rnd = Random(1)
        var wins = 0; var goals = 0
        repeat(500) { val r = MatchEngine.play(strong, weak, rnd); if (r.homeWins) wins++; goals += r.homeGoals + r.awayGoals }
        assertTrue("wins=$wins", wins > 330)
        assertTrue("goals=$goals", goals / 500.0 in 2.0..6.0)
    }

    @Test fun marketTrainingAndSave() {
        val c = career()
        c.coins = 50_000_000
        val p = Game.market(c).first()
        assertNull(Game.buy(c, p.id))
        assertEquals(c.userClubId, c.player(p.id)!!.clubId)
        assertNull(Game.sell(c, p.id))
        Game.train(c, c.squad().first().id, Random(1))
        assertEquals(2, c.trainingLeft)
        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
        val back = json.decodeFromString(Career.serializer(), json.encodeToString(Career.serializer(), c))
        assertEquals(c.players.size, back.players.size)
        assertEquals(c.coins, back.coins)
    }
}
