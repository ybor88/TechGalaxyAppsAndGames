// Copyright © Roberto Di Flumeri
package com.scouttable.app

import com.scouttable.app.data.lookup.ClubNames
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClubNamesTest {
    @org.junit.Before fun lingua() { com.scouttable.app.i18n.L10n.lang = "it" }

    @Test fun stessoClubScrittoDaFontiDiverse() {
        assertTrue(ClubNames.same("Barcellona", "Barcelona"))
        assertTrue(ClubNames.same("FC Barcelona", "Barcellona"))
        assertTrue(ClubNames.same("PSG", "Paris Saint-Germain"))
        assertTrue(ClubNames.same("Paris Saint-Germain FC", "Paris SG"))
        assertTrue(ClubNames.same("Inter", "FC Internazionale Milano"))
        assertTrue(ClubNames.same("Bayern Monaco", "FC Bayern München"))
        assertTrue(ClubNames.same("SSC Napoli", "Napoli"))
        assertTrue(ClubNames.same("Atlético de Madrid", "Atletico Madrid"))
        assertTrue(ClubNames.same("Lilla", "Lille OSC"))
        assertTrue(ClubNames.same("Club Bruges", "Club Brugge KV"))
    }

    @Test fun clubDiversiRestanoDiversi() {
        assertFalse(ClubNames.same("Manchester United", "Manchester City"))
        assertFalse(ClubNames.same("Real Madrid", "Atletico Madrid"))
        assertFalse(ClubNames.same("Inter", "Milan"))
        assertFalse(ClubNames.same("Paris FC", "Paris Saint-Germain"))
        assertFalse(ClubNames.same("", ""))
    }

    @Test fun settoreFemminileTraParentesiTolto() {
        for (n in listOf("Juventus (W)", "Juventus (women)", "Juventus [F]", "Juventus (Femminile)", "Juventus JUV (W)"))
            org.junit.Assert.assertEquals("Juventus", ClubNames.clean(n))
        org.junit.Assert.assertEquals("Arsenal Women", ClubNames.clean("Arsenal Women"))
        org.junit.Assert.assertEquals("(W)", ClubNames.clean("(W)"))
    }
}
