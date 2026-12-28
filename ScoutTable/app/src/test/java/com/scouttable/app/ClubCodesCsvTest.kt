// Copyright © Roberto Di Flumeri
package com.scouttable.app

import com.scouttable.app.data.Player
import com.scouttable.app.data.Sport
import com.scouttable.app.data.importexport.PlayerCsvExport
import com.scouttable.app.data.lookup.ClubNames
import com.scouttable.app.i18n.L10n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClubCodesCsvTest {

    @Test
    fun siglaFinaleTolta() {
        // 3 maiuscole finali: si tolgono SEMPRE, qualunque siano
        assertEquals("Fenerbahce", ClubNames.clean("Fenerbahce FEN"))
        assertEquals("Fenerbahçe", ClubNames.clean("Fenerbahçe FEN"))
        assertEquals("Olimpia Milano", ClubNames.clean("Olimpia Milano OLI"))
        assertEquals("Real Madrid", ClubNames.clean("Real Madrid (REA)"))
        assertEquals("Chicago", ClubNames.clean("Chicago BNJ"))
        assertEquals("Partizan", ClubNames.clean("Partizan NIS"))
        assertEquals("Pink Sport Time", ClubNames.clean("Pink Sport Time PST"))
        assertEquals("Olimpia Milano", ClubNames.clean("Olimpia MilanoOLI"))
        // 2 lettere o 4+ maiuscole non sono la sigla: restano
        assertEquals("Esposito Gennaro EG", ClubNames.clean("Esposito Gennaro EG"))
        assertEquals("Bayern UCAM", ClubNames.clean("Bayern UCAM"))
        assertEquals("ASVEL", ClubNames.clean("ASVEL"))
        assertEquals("Virtus Bologna", ClubNames.clean("Virtus Bologna"))
        // nomi tutti maiuscoli o sigle vere restano
        assertEquals("AEK", ClubNames.clean("AEK"))
        assertEquals("CSKA Moscow", ClubNames.clean("CSKA Moscow"))
        assertEquals("", ClubNames.clean(null))
        // tutto maiuscolo: via solo la sigla che ripete l'inizio del nome
        assertEquals("ASVEL", ClubNames.clean("ASVEL ASV"))
        assertEquals("PAOK", ClubNames.clean("PAOK (PAO)"))
        assertEquals("REAL MADRID", ClubNames.clean("REAL MADRID REA"))
        assertEquals("AEK BC", ClubNames.clean("AEK BC"))
        assertEquals("LDLC ASVEL", ClubNames.clean("LDLC ASVEL"))
    }

    @Test
    fun csvBasketECalcio() {
        L10n.lang = "it"
        val p = Player(id = "1", sport = Sport.BASKET, nome = "Rossi; Mario", anno = 2001, carrieraMigliore = "Varese", stato = "Attivo",
            nazione = "Italia", logoPath = null, punteggio = 812, rimbalzi = 300, updatedAt = 0)
        val csv = PlayerCsvExport.build(Sport.BASKET, listOf(p))
        val righe = csv.removePrefix("﻿").trimEnd().split("\r\n")
        assertEquals(2, righe.size)
        assertTrue(righe[0].startsWith("Nome;Anno;Nazione;Ruolo"))
        assertTrue(righe[0].contains(";Punti;") && righe[0].contains(";Rimbalzi;"))
        assertTrue(righe[1].startsWith("\"Rossi; Mario\";2001;Italia;"))
        val calcio = PlayerCsvExport.build(Sport.CALCIO, listOf(p.copy(sport = Sport.CALCIO)))
        assertTrue(calcio.contains(";Gol;") && calcio.contains(";Gol subiti;") && !calcio.contains("Rimbalzi"))
        assertTrue(PlayerCsvExport.fileName(Sport.CALCIO).matches(Regex("scouttable_calcio_\\d{4}-\\d{2}-\\d{2}\\.csv")))
    }
}
