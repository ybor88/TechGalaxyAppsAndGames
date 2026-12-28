// Copyright © Roberto Di Flumeri
package com.scouttable.app

import com.scouttable.app.data.HiddenSports
import com.scouttable.app.data.Sport
import org.junit.Assert.assertEquals
import org.junit.Test

class HiddenSportsTest {
    @Test
    fun salvaERilegge() {
        val s = setOf(Sport.CALCIO, Sport.BASKET_REGIONALE)
        assertEquals(s, HiddenSports.parse(HiddenSports.format(s)))
        assertEquals(emptySet<Sport>(), HiddenSports.parse(HiddenSports.format(emptySet())))
    }

    @Test
    fun ignoraValoriSconosciuti() {
        assertEquals(emptySet<Sport>(), HiddenSports.parse(null))
        assertEquals(setOf(Sport.BASKET), HiddenSports.parse("LOTTA, BASKET,,"))
    }
}
