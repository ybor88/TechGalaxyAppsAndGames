// Copyright © Roberto Di Flumeri
package com.scouttable.app

import com.scouttable.app.ui.common.PaeseClub
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class PaeseClubTest {
    @Test fun paeseGiustoOppureNessuno() {
        File("../../AIForge/pwa/ScoutTable/avatar/club.txt").useLines { PaeseClub.leggi(it) }
        mapOf(
            "Milan" to "IT", "Barcellona" to "ES", "FC Barcelona" to "ES", "Barcelona SC" to "EC", "PSG" to "FR", "Brøndby" to "DK",
            "Malmö FF" to "SE", "Bayern Monaco" to "DE", "Ajax" to "NL", "AS Monaco" to "MC", "Nacional" to "", "Squadra Sconosciuta" to "",
        ).forEach { (club, paese) -> assertEquals(club, paese, PaeseClub.codice(club, basket = false)) }
        mapOf("Dallas Mavericks" to "US", "Toronto Raptors" to "CA", "Olimpia Milano OLI" to "IT", "Fenerbahce FEN" to "TR", "Partizan" to "RS")
            .forEach { (club, paese) -> assertEquals(club, paese, PaeseClub.codice(club, basket = true)) }
        assertEquals("🇮🇹 Milan", PaeseClub.conBandiera("Milan", basket = false))
    }
}
