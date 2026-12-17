// Copyright © Roberto Di Flumeri
package com.scouttable.app

import com.scouttable.app.data.Player
import com.scouttable.app.data.PlayerDuplicates
import com.scouttable.app.data.Sport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerDuplicatesTest {
    @org.junit.Before fun lingua() { com.scouttable.app.i18n.L10n.lang = "it" }


    private fun p(
        id: String, nome: String, anno: Int = 1990, nazione: String = "Italia", url: String? = null,
        presenze: Int = 0, star: Boolean = false,
    ) = Player(
        id = id, sport = Sport.CALCIO, nome = nome, anno = anno, carrieraMigliore = "", stato = "Attivo",
        nazione = nazione, logoPath = null, presenze = presenze, proballersUrl = url, updatedAt = 0, star = star,
    )

    @Test fun stessoNomeEAnnoSenzaAccentiEMaiuscole() {
        val g = PlayerDuplicates.find(listOf(p("1", "Luka Dončić"), p("2", "luka doncic "), p("3", "Altro")))
        assertEquals(1, g.size)
        assertEquals(setOf("1", "2"), g.single().players.map { it.id }.toSet())
    }

    @Test fun stessoLinkAncheConNomeDiverso() {
        val g = PlayerDuplicates.find(listOf(
            p("1", "Mario Rossi", url = "https://it.wikipedia.org/wiki/Mario_Rossi/"),
            p("2", "M. Rossi", anno = 0, url = "http://www.it.wikipedia.org/wiki/Mario_Rossi"),
        ))
        assertEquals("stesso link della fonte", g.single().reasons.single())
    }

    @Test fun omonimiConAnniDiversiNonSonoDuplicati() {
        assertTrue(PlayerDuplicates.find(listOf(p("1", "Paolo Maldini", 1968), p("2", "Paolo Maldini", 2001))).isEmpty())
        // anno mancante ma nazioni diverse: due persone diverse
        assertTrue(PlayerDuplicates.find(listOf(p("1", "Juan Lopez", 0, "Spagna"), p("2", "Juan Lopez", 1995, "Messico"))).isEmpty())
    }

    @Test fun restaLaSchedaPiuCompletaEEreditaLaStella() {
        val g = PlayerDuplicates.find(listOf(p("1", "Rossi", star = true), p("2", "Rossi", presenze = 300))).single()
        assertEquals("2", g.keepId)
        assertEquals(listOf("1"), g.remove.map { it.id })
        assertTrue(PlayerDuplicates.merged(g).star)
    }

    @Test fun treSchedeNelloStessoGruppo() {
        val g = PlayerDuplicates.find(listOf(
            p("1", "Rossi", url = "a.com/x"), p("2", "Rossi"), p("3", "Bianchi", url = "a.com/x"),
        ))
        assertEquals(3, g.single().players.size)
    }

    @Test fun milleOttocentoSessantaGiocatoriInPocoTempo() {
        // 1860 schede (come una lista calcio reale) con 300 doppioni: la ricerca deve finire subito.
        val base = (0 until 1560).map { p("$it", "Giocatore Numero $it", 1980 + it % 25, url = "it.wikipedia.org/wiki/G$it") }
        val doppi = (0 until 300).map { p("d$it", "Giocatore Numero ${it * 5}", 1980 + (it * 5) % 25) }
        val t0 = System.nanoTime()
        val g = PlayerDuplicates.find(base + doppi)
        val ms = (System.nanoTime() - t0) / 1_000_000
        println("1860 giocatori: ${g.size} gruppi in $ms ms")
        assertEquals(300, g.size)
        assertTrue("troppo lento: $ms ms", ms < 1500)
    }

    @Test fun schedaSenzaAnnoNonUnisceOmonimiDiAnniDiversi() {
        val g = PlayerDuplicates.find(listOf(
            p("1", "Paolo Maldini", 0), p("2", "Paolo Maldini", 1968), p("3", "Paolo Maldini", 2001),
        ))
        assertTrue(g.none { gr -> gr.players.map { it.id }.containsAll(listOf("2", "3")) })
    }

    @Test fun nomiSimiliConDatiUgualiSonoPossibiliDuplicati() {
        val r = PlayerDuplicates.report(listOf(
            p("1", "Luka Doncic", 1999, "Slovenia"), p("2", "L. Doncic", 1999, "Slovenia"),
            p("3", "Doncic Luka", 0, "Slovenia", presenze = 0),
            p("4", "Lebron Jmaes", 1984, "USA"), p("5", "LeBron James", 1984, "USA"),
        ))
        assertTrue(r.sure.isEmpty())
        assertEquals(2, r.possible.size)
        assertTrue(r.possible.all { it.possible })
    }

    @Test fun nomiSimiliConDatiDiversiNonSonoDuplicati() {
        val r = PlayerDuplicates.report(listOf(p("1", "Marco Rossi", 1990), p("2", "Mario Rossi", 1995)))
        assertTrue(r.groups.isEmpty())
    }

    @Test fun stessoNomeSenzaAnnoEPossibileEOmonimiElencati() {
        val r = PlayerDuplicates.report(listOf(
            p("1", "Rossi", 0), p("2", "Rossi", 1990),
            p("3", "Paolo Maldini", 1968), p("4", "Paolo Maldini", 2001),
        ))
        assertTrue(r.possible.single().players.map { it.id }.toSet() == setOf("1", "2"))
        assertEquals(listOf("3", "4"), r.homonyms.single().map { it.id })
    }
}
