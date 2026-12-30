// Copyright © Roberto Di Flumeri
package com.scouttable.app

import com.scouttable.app.data.Player
import com.scouttable.app.data.Sport
import com.scouttable.app.ui.list.ScoutingStats
import org.junit.Assert.assertEquals
import org.junit.Test

class ScoutingStatsTest {
    private fun p(id: String, live: Boolean = false, video: Boolean = false, scouting: Boolean = false) = Player(
        id = id, sport = Sport.BASKET, nome = id, anno = 2000, carrieraMigliore = "", stato = "", nazione = "", logoPath = null,
        visionato = live, visionatoVideo = video, scouting = scouting, updatedAt = 0,
    )

    @Test
    fun `percentuali sul totale della lista`() {
        val s = ScoutingStats.of(listOf(p("a", live = true, video = true), p("b", video = true), p("c", scouting = true)))
        assertEquals(33, s.percent(s.live))
        assertEquals(67, s.percent(s.video))
        assertEquals(33, s.percent(s.scouting))
        assertEquals(1, s.never)
    }

    @Test
    fun `lista vuota senza divisioni per zero`() {
        val s = ScoutingStats.of(emptyList())
        assertEquals(0, s.percent(s.live))
    }
}
