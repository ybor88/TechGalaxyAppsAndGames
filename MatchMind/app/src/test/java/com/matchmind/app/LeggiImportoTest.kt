// Copyright © Roberto Di Flumeri
package com.matchmind.app

import com.matchmind.app.ui.leggiImporto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LeggiImportoTest {
    @Test fun importi() {
        assertEquals(1000.0, leggiImporto("1.000")!!, 0.0)
        assertEquals(1000.5, leggiImporto("1.000,50")!!, 0.0)
        assertEquals(1250000.0, leggiImporto("1.250.000")!!, 0.0)
        assertEquals(1000.5, leggiImporto("1000.5")!!, 0.0)
        assertEquals(20.0, leggiImporto("€ 20")!!, 0.0)
        assertEquals(1.5, leggiImporto("1,5")!!, 0.0)
        assertNull(leggiImporto("abc"))
        assertNull(leggiImporto("0"))
        assertNull(leggiImporto("-5"))
    }
}
