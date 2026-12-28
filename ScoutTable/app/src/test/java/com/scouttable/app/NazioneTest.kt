// Copyright © Roberto Di Flumeri
package com.scouttable.app

import com.scouttable.app.data.lookup.normalizeBirthCountry
import org.junit.Assert.assertEquals
import org.junit.Test

class NazioneTest {
    @Test fun statoUsaDiventaNazione() {
        listOf("Texas", "texas ", "California", "New York", "Carolina del Nord", "Houston, Texas", "Houston, TX", "Texas, U.S.",
            "Texas (USA)", "Atlanta, Georgia, USA", "Washington, D.C.", "USA", "United States")
            .forEach { assertEquals(it, "United States", normalizeBirthCountry(it)) }
        assertEquals("United States", normalizeBirthCountry("Georgia", "us"))
    }

    @Test fun leAltreNazioniRestano() {
        listOf("Italy", "Georgia", "Tbilisi, Georgia", "Canada", "Puerto Rico", "Bosnia and Herzegovina", "Stati Uniti", "Italy / USA", "")
            .forEach { assertEquals(it, normalizeBirthCountry(it)) }
    }
}
