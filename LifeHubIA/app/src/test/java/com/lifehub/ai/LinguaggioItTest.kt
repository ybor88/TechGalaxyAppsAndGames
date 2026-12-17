// LifeHub AI — test: date, orari e importi scritti in italiano. © Roberto Di Flumeri
package com.lifehub.ai

import com.lifehub.ai.dominio.CategoriaSpesa
import com.lifehub.ai.dominio.Formati
import com.lifehub.ai.dominio.LinguaggioIt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class LinguaggioItTest {

    /** I testi attesi sono quelli italiani. */
    @Before fun lingua() { com.lifehub.ai.i18n.L10n.lang = "it" }
    private val oggi = LocalDate.of(2026, 12, 4) // venerdì

    private fun dt(s: String) = LinguaggioIt.estraiDataOra(s, oggi)

    @Test fun oggiEPrimoGiornoSonoVenerdi() = assertEquals(java.time.DayOfWeek.FRIDAY, oggi.dayOfWeek)

    @Test fun domaniAlleDieci() {
        val r = dt("Riunione domani alle 10")
        assertEquals(oggi.plusDays(1), r.giorno)
        assertEquals(600, r.minuti)
        assertEquals("Riunione", r.resto)
    }

    @Test fun orarioConMinutiEPunto() {
        assertEquals(18 * 60 + 30, dt("Allenamento alle 18:30").minuti)
        assertEquals(18 * 60 + 30, dt("Allenamento alle 18.30").minuti)
        assertEquals(9 * 60 + 30, dt("call alle 9 e mezza").minuti)
        assertEquals(12 * 60 + 15, dt("pranzo 12:15").minuti)
    }

    @Test fun pomeriggioESeraSpostanoLOra() {
        assertEquals(15 * 60, dt("dentista alle 3 del pomeriggio").minuti)
        assertEquals(21 * 60, dt("cena alle 9 di sera").minuti)
        assertEquals(8 * 60, dt("colazione alle 8 di mattina").minuti)
        // "alle 5" senza indicazione: per un appuntamento sono le 17
        assertEquals(17 * 60, dt("aperitivo alle 5").minuti)
    }

    @Test fun mezzogiornoEStasera() {
        assertEquals(12 * 60, dt("pranzo con Anna a mezzogiorno").minuti)
        val s = dt("cinema stasera")
        assertEquals(oggi, s.giorno)
        assertEquals(20 * 60, s.minuti)
        assertEquals("cinema", s.resto)
    }

    @Test fun giorniDellaSettimana() {
        assertEquals(LocalDate.of(2026, 12, 7), dt("lunedì palestra").giorno)
        assertEquals(LocalDate.of(2026, 12, 7), dt("lunedi palestra").giorno)
        // venerdì detto di venerdì = il prossimo
        assertEquals(LocalDate.of(2026, 12, 11), dt("pagare bolletta venerdì").giorno)
        assertEquals(LocalDate.of(2026, 12, 9), dt("mercoledì prossimo alle 15 colloquio").giorno)
        assertEquals("colloquio", dt("mercoledì prossimo alle 15 colloquio").resto)
    }

    @Test fun dopodomaniETraNGiorni() {
        assertEquals(oggi.plusDays(2), dt("dopodomani visita").giorno)
        assertEquals(oggi.plusDays(3), dt("tra 3 giorni consegna").giorno)
        assertEquals(oggi.plusWeeks(2), dt("fra due settimane esame").giorno)
        assertEquals(oggi.plusMonths(1), dt("tra un mese tagliando").giorno)
    }

    @Test fun dateEsplicite() {
        assertEquals(LocalDate.of(2026, 12, 25), dt("Natale il 25 dicembre").giorno)
        assertEquals(LocalDate.of(2027, 3, 10), dt("revisione 10/03/2027").giorno)
        // data senza anno già passata → anno prossimo
        assertEquals(LocalDate.of(2027, 1, 15), dt("il 15 gennaio rinnovo").giorno)
        assertEquals(LocalDate.of(2027, 2, 1), dt("1/2 bollo").giorno)
        // "il 20" = questo mese; "il 2" = mese prossimo perché è già passato
        assertEquals(LocalDate.of(2026, 12, 20), dt("affitto il 20").giorno)
        assertEquals(LocalDate.of(2027, 1, 2), dt("affitto il 2").giorno)
    }

    @Test fun settimanaProssimaEFineMese() {
        assertEquals(LocalDate.of(2026, 12, 7), dt("la settimana prossima chiamare Luca").giorno)
        assertEquals(LocalDate.of(2026, 12, 31), dt("a fine mese bonifico").giorno)
    }

    @Test fun senzaDataNienteDate() {
        val r = dt("comprare il latte")
        assertNull(r.giorno)
        assertNull(r.minuti)
        assertEquals("comprare il latte", r.resto)
    }

    @Test fun importi() {
        assertEquals(3500L, LinguaggioIt.estraiImporto("ho speso 35 euro")?.first)
        assertEquals(3550L, LinguaggioIt.estraiImporto("35,50 €")?.first)
        assertEquals(1250L, LinguaggioIt.estraiImporto("€ 12.5 caffè")?.first)
        assertEquals(120000L, LinguaggioIt.estraiImporto("affitto 1.200€")?.first)
        assertEquals(999L, LinguaggioIt.estraiImporto("netflix 9.99 euro")?.first)
        assertNull(LinguaggioIt.estraiImporto("ho speso 35 al bar"))
        assertEquals(3500L, LinguaggioIt.estraiImporto("ho speso 35 al bar", almenoNumero = true)?.first)
        // non scambia orari o "tra 3 giorni" per importi
        assertNull(LinguaggioIt.estraiImporto("alle 10 riunione", almenoNumero = true))
        assertNull(LinguaggioIt.estraiImporto("tra 3 giorni", almenoNumero = true))
    }

    @Test fun categorieSpesa() {
        assertEquals(CategoriaSpesa.SPESA, LinguaggioIt.categoriaSpesa("supermercato Esselunga"))
        assertEquals(CategoriaSpesa.TRASPORTI, LinguaggioIt.categoriaSpesa("benzina"))
        assertEquals(CategoriaSpesa.ABBONAMENTI, LinguaggioIt.categoriaSpesa("Netflix"))
        assertEquals(CategoriaSpesa.BOLLETTE, LinguaggioIt.categoriaSpesa("bolletta della luce"))
        assertEquals(CategoriaSpesa.RISTORANTI, LinguaggioIt.categoriaSpesa("pizza con amici"))
        assertEquals(CategoriaSpesa.SALUTE, LinguaggioIt.categoriaSpesa("farmacia"))
        assertEquals(CategoriaSpesa.ALTRO, LinguaggioIt.categoriaSpesa("varie"))
    }

    @Test fun formatiEuro() {
        assertEquals("1.234,56 €", Formati.euro(123456))
        assertEquals("0,05 €", Formati.euro(5))
        assertEquals("-12,00 €", Formati.euro(-1200))
        assertEquals("1.235 €", Formati.euro(123456, intero = true))
        assertEquals("1.000.000,00 €", Formati.euro(100_000_000))
    }

    @Test fun formatiDate() {
        assertEquals("Ven 4 Dic 2026", Formati.dataBreve(oggi))
        assertEquals("domani", Formati.relativo(oggi.plusDays(1), oggi))
        assertEquals("tra 3 giorni", Formati.relativo(oggi.plusDays(3), oggi))
        assertEquals("il 25 dicembre", Formati.relativo(LocalDate.of(2026, 12, 25), oggi))
        assertEquals("il 3 gennaio 2027", Formati.relativo(LocalDate.of(2027, 1, 3), oggi))
        assertEquals("09:05", Formati.ora(9 * 60 + 5))
    }
}
