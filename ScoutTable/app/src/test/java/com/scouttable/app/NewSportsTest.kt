// Copyright © Roberto Di Flumeri
package com.scouttable.app

import com.scouttable.app.data.Player
import com.scouttable.app.data.Sport
import com.scouttable.app.data.athlete.AthleteData
import com.scouttable.app.data.athlete.AthleteMetric
import com.scouttable.app.data.athlete.TeamRole
import com.scouttable.app.data.athlete.TeamRoles
import com.scouttable.app.data.athlete.TeamSportStats
import com.scouttable.app.data.athlete.WikipediaAthleteStats
import com.scouttable.app.data.ocr.OcrLine
import com.scouttable.app.data.ocr.OcrWord
import com.scouttable.app.data.ocr.StatsOcr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Baseball, Calcio a 5, Pallavolo, Ciclismo (voci reali in test/resources/wiki), totali hockey inglesi e OCR delle statistiche. */
class NewSportsTest {

    private fun wikitext(name: String): String =
        javaClass.classLoader!!.getResource("wiki/$name.txt")!!.readText()

    private fun found(sport: Sport, page: String): AthleteData {
        val result = WikipediaAthleteStats.parse(sport, wikitext(page), page.replace('_', ' '))
        assertTrue("$page: $result", result is WikipediaAthleteStats.Result.Found)
        return (result as WikipediaAthleteStats.Result.Found).data
    }

    @Test
    fun nibali_cyclingPalmares() {
        val d = found(Sport.CICLISMO, "Vincenzo_Nibali")
        assertEquals("Vincenzo Nibali", d.nome)
        assertEquals("Liquigas", d.team)
        assertEquals(20, d.partite) // stagioni 2003-2022
        assertEquals(4, d.tackleFb) // Grandi Giri: Vuelta 2010, Giro 2013 e 2016, Tour 2014
        assertEquals(3, d.sack) // monumento: Lombardia 2015 e 2017, Sanremo 2018
        assertEquals(0, d.titoli) // nessun mondiale
        assertTrue("vittorie ${d.segnati}", d.segnati in 45..70)
        assertTrue("tappe ${d.assistTeam}", d.assistTeam in 8..20)
        assertTrue(d.retired)
    }

    @Test
    fun zaytsev_volleyballTitlesAndSeasons() {
        val d = found(Sport.PALLAVOLO, "Ivan_Zaytsev")
        assertEquals("Schiacciatore", d.ruolo)
        assertTrue("titoli ${d.titoli}", d.titoli >= 10) // 3 scudetti, coppe, supercoppe, CEV...
        assertTrue("stagioni ${d.partite}", d.partite >= 20)
        val p = player(Sport.PALLAVOLO, ruolo = d.ruolo)
        assertEquals(TeamRole.PV_ATTACCANTI, TeamRoles.roleOf(p))
    }

    @Test
    fun liddi_baseballTeamsFromTemplates() {
        val d = found(Sport.BASEBALL, "Alex_Liddi")
        assertEquals("Leones de Yucatán", d.team)
        assertEquals("Terza base", d.ruolo)
        assertEquals("Seattle Mariners", TeamSportStats.teamName("{{Baseball Seattle Mariners|G}}"))
        assertEquals("Liquigas", TeamSportStats.teamName("{{Ciclismo Liquigas 05-12}}"))
    }

    @Test
    fun jeter_englishBaseballInfobox() {
        val b = TeamSportStats.englishBaseball(wikitext("en_Derek_Jeter"))!!
        assertEquals(260, b.homeRun)
        assertEquals(1311, b.rbi)
        assertEquals(3465, b.valide)
        assertEquals(14, b.allStar)
        assertEquals(5, b.worldSeries)
        assertEquals(20, b.stagioni)
        assertEquals("Shortstop", b.ruolo)
    }

    @Test
    fun foglia_futsalNationalTeam() {
        val d = found(Sport.CALCIO_A_5, "Adriano_Foglia")
        assertEquals(101, d.partiteNaz)
        assertEquals(66, d.segnatiNaz)
        assertTrue("titoli ${d.titoli}", d.titoli >= 1) // oro europeo 2003
        assertEquals(TeamRole.C5_MOVIMENTO, TeamRoles.roleOf(player(Sport.CALCIO_A_5, ruolo = d.ruolo)))
    }

    @Test
    fun gretzky_englishHockeyTotals() {
        val spells = TeamSportStats.englishHockeySpells(wikitext("en_Wayne_Gretzky"))
        assertEquals(1487, spells.sumOf { it.partite })
        assertEquals(894, spells.sumOf { it.punti })
        assertEquals(1963, spells.sumOf { it.assist })
    }

    @Test
    fun wrestlingHasNoTitlesRanking() {
        assertFalse(AthleteMetric.TITOLI in AthleteMetric.forSport(Sport.WRESTLING))
        assertTrue(AthleteMetric.TITOLI in AthleteMetric.forSport(Sport.PUGILATO))
    }

    // ---------------------------------------------------------------- OCR

    /** Riga di testo con le parole affiancate a partire da [x], alta 20 px a quota [y]. */
    private fun line(y: Int, vararg cells: Pair<Int, String>) =
        OcrLine(cells.joinToString(" ") { it.second }, cells.map { (x, t) -> OcrWord(t, x, y, x + t.length * 10, y + 20) })

    @Test
    fun ocr_tableWithTotalRow() {
        val lines = listOf(
            line(0, 0 to "Season", 120 to "Team", 300 to "GP", 360 to "G", 420 to "A", 480 to "PTS"),
            line(30, 0 to "1979–80", 120 to "Edmonton", 300 to "79", 360 to "51", 420 to "86", 480 to "137"),
            line(60, 0 to "1980–81", 120 to "Edmonton", 300 to "80", 360 to "55", 420 to "109", 480 to "164"),
            line(90, 0 to "Totale", 300 to "1,487", 360 to "894", 420 to "1,963", 480 to "2,857"),
        )
        val labels = listOf("Partite nei club", "Gol nei club", "Assist nei club")
        val values = StatsOcr.extract(lines, labels.map { StatsOcr.specFor(Sport.HOCKEY, it) })
        assertEquals(mapOf(0 to 1487, 1 to 894, 2 to 1963), values)
    }

    @Test
    fun ocr_labelValueLines() {
        val lines = listOf(
            line(0, 0 to "Presenze", 200 to "512"),
            line(30, 0 to "Gol: 1.234"),
            line(60, 0 to "Presenze in Nazionale 80"),
            line(90, 0 to "Media 30.1"),
        )
        val labels = listOf("Partite nei club", "Gol nei club", "Partite in Nazionale")
        val values = StatsOcr.extract(lines, labels.map { StatsOcr.specFor(Sport.CALCIO_A_5, it) })
        assertEquals(mapOf(0 to 512, 1 to 1234, 2 to 80), values)
    }

    @Test
    fun ocr_valueOnLineBelowAndDecimalsIgnored() {
        val lines = listOf(
            line(0, 0 to "Touchdown"),
            line(25, 0 to "64"),
            line(60, 0 to "Batting average .310"),
        )
        val values = StatsOcr.extract(lines, listOf("Touchdown", "Valide").map { StatsOcr.specFor(Sport.FOOTBALL, it) })
        assertEquals(mapOf(0 to 64), values)
        assertEquals(3465, StatsOcr.parseInt("3,465"))
        assertEquals(null, StatsOcr.parseInt("30.1"))
    }

    private fun player(sport: Sport, ruolo: String = "") = Player(
        id = "x", sport = sport, nome = "Test", anno = 0, carrieraMigliore = "", stato = "", nazione = "",
        logoPath = null, ruolo = ruolo, updatedAt = 0,
    )
}
