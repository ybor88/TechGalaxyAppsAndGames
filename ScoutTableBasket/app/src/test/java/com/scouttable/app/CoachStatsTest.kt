// Copyright © Roberto Di Flumeri
package com.scouttable.app

import com.scouttable.app.data.coach.CoachRecord
import com.scouttable.app.data.coach.CoachStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Statistiche da allenatore lette dalle voci Wikipedia reali (scaricate in test/resources/coach). */
class CoachStatsTest {
    @org.junit.Before fun lingua() { com.scouttable.app.i18n.L10n.lang = "it" }


    private fun text(name: String) = javaClass.classLoader!!.getResource("coach/$name.txt")!!.readText()

    private fun gvnp(r: CoachRecord?) = r?.let { listOf(it.partite, it.vinte, it.pareggiate, it.perse) }

    private fun show(name: String, p: CoachStats.Parsed) =
        println("$name -> ${gvnp(p.total)} | " + p.records.joinToString("; ") { "${it.label} ${gvnp(it)}" })

    @Test fun calcioTotaleCarrieraPiuNazionale() {
        val p = CoachStats.parseCalcio(text("it_ancelotti")).also { show("Ancelotti", it) }
        // Totale carriera club 1405-837-308-260 + Brasile 22-13-4-5.
        assertEquals(listOf(1427, 850, 312, 265), gvnp(p.total))
        assertTrue(p.records.any { it.label == "Real Madrid" && it.partite == 353 && it.vinte == 250 })
        assertTrue(p.records.any { it.label == "Nazionale Brazil" && it.partite == 22 })
    }

    @Test fun calcioConteConItalia() {
        val p = CoachStats.parseCalcio(text("it_conte")).also { show("Conte", it) }
        assertEquals(listOf(679 + 25, 394 + 14, 158 + 7, 127 + 4), gvnp(p.total))
    }

    @Test fun calcioAltreVoci() {
        assertEquals(listOf(1260, 780, 262, 218), gvnp(CoachStats.parseCalcio(text("it_mourinho")).also { show("Mourinho", it) }.total))
        assertEquals(listOf(955, 448, 223, 284), gvnp(CoachStats.parseCalcio(text("it_gasperini")).also { show("Gasperini", it) }.total))
        assertEquals(listOf(1132, 431, 306, 395), gvnp(CoachStats.parseCalcio(text("it_zeman")).also { show("Zeman", it) }.total))
        // Guardiola: la tabella "Totale carriera" da giocatore (senza WDL) non va confusa con quella da allenatore.
        assertEquals(listOf(1042, 744, 163, 135), gvnp(CoachStats.parseCalcio(text("it_guardiola")).also { show("Guardiola", it) }.total))
    }

    @Test fun calcioSquadreSenzaWdlRicavateDalleCompetizioni() {
        // Mourinho: le prime stagioni (Benfica, Leiria) non hanno {{WDL}}: si sommano campionato e coppe.
        val p = CoachStats.parseCalcio(text("it_mourinho"))
        assertTrue(p.records.any { it.label == "Uniao Leiria" && it.partite == 20 })
    }

    @Test fun basketNbaConPlayoffNazionaleECollege() {
        val p = CoachStats.parseBasketEn(text("en_popovich")).also { show("Popovich", it) }
        assertTrue(p.records.any { it.label == "NBA stagione regolare" && it.vinte == 1390 && it.perse == 824 })
        assertTrue(p.records.any { it.label == "NBA playoff" && it.vinte == 170 && it.perse == 114 })
        assertTrue(p.records.any { it.label == "Nazionale" && it.vinte == 16 && it.perse == 6 })
        assertTrue(p.records.any { it.label == "College (NCAA)" && it.vinte == 76 && it.perse == 129 })
        assertEquals(0, p.total!!.pareggiate)
    }

    @Test fun basketEuroleaguePiuCampionati() {
        val p = CoachStats.parseBasketEn(text("en_obradovic")).also { show("Obradovic", it) }
        assertTrue(p.records.any { it.label == "Eurolega" && it.vinte == 476 && it.perse == 242 })
        assertTrue(p.records.any { it.label == "Campionati nazionali" && it.vinte == 815 && it.perse == 208 })
        assertTrue(p.records.any { it.label == "Leghe regionali" && it.vinte == 119 && it.perse == 31 })
        show("Messina", CoachStats.parseBasketEn(text("en_messina")))
        show("Kerr", CoachStats.parseBasketEn(text("en_kerr")))
        assertTrue(CoachStats.parseBasketEn(text("en_kerr")).records.any { it.label == "NBA stagione regolare" && it.vinte > 400 })
    }

    @Test fun basketRipiegoItaliano() {
        val pop = CoachStats.parseBasketIt(text("it_popovich")).also { show("Popovich it", it) }
        assertTrue(pop.records.any { it.vinte == 1390 && it.perse == 824 })
        val mes = CoachStats.parseBasketIt(text("it_messina")).also { show("Messina it", it) }
        assertTrue(mes.records.any { it.vinte == 343 && it.perse == 116 })
    }
}
